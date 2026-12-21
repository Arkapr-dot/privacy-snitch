package com.privacysnitch.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.DnsResolver
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.Process
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import android.system.StructPollfd
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.Semaphore
import kotlin.concurrent.thread
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor

private const val CHANNEL = "domains"
private const val NOTIFICATION = 2
private const val ACTION_STOP = "com.privacysnitch.app.STOP_DOMAINS"
private const val TUNNEL_ADDRESS = "10.111.222.1"
private const val TUNNEL_DNS = "10.111.222.2"
private const val PACKET_SIZE = 9000 // Leaves room for large DNS answers.
private const val POLL_MS = 1000
private const val FLUSH_MS = 5000L
private const val MAX_PENDING = 128
private const val DNS_UID = 1051 // Android's own resolver; the asking app is not known.

/**
 * A local "VPN" that carries nothing but DNS questions. Every question goes on to Android's own
 * resolver, which keeps Private DNS working. Only the domain, its owner and a count are stored.
 *
 * It deliberately does not restart with the phone, so a restart always restores normal networking.
 */
@RequiresApi(Build.VERSION_CODES.Q)
class DomainMonitorService : VpnService() {
    private val store by lazy { DomainStore.get(this) }
    /** Shared and never shut down, because answers may still arrive after the service ends. */
    private val answers = Dispatchers.IO.asExecutor()
    private val pending = Semaphore(MAX_PENDING)
    private val lookups = LookupBuffer()

    @Volatile
    private var tunnel: ParcelFileDescriptor? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // A foreground service must show its notification even when it stops right away.
        ServiceCompat.startForeground(
            this, NOTIFICATION, notification(),
            if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        )
        if (intent?.action == ACTION_STOP) {
            shutDown()
        } else if (tunnel == null) {
            val established = openTunnel()
            if (established == null) shutDown() else {
                tunnel = established
                store.runningSince = System.currentTimeMillis()
                thread(name = "dns-monitor") { run(established) }
            }
        }
        return START_NOT_STICKY
    }

    private fun openTunnel(): ParcelFileDescriptor? = try {
        Builder()
            .setSession(getString(R.string.app_name))
            .addAddress(TUNNEL_ADDRESS, 32)
            .addDnsServer(TUNNEL_DNS)
            .addRoute(TUNNEL_DNS, 32) // Nothing else enters the tunnel.
            .allowFamily(OsConstants.AF_INET)
            .allowFamily(OsConstants.AF_INET6)
            .addDisallowedApplication(packageName) // Forwarded questions must not come back here.
            .setMtu(PACKET_SIZE)
            .setMetered(false)
            .establish()
    } catch (_: IllegalStateException) {
        null
    } catch (_: SecurityException) {
        null
    }

    private fun run(descriptor: ParcelFileDescriptor) {
        val input = FileInputStream(descriptor.fileDescriptor)
        val output = FileOutputStream(descriptor.fileDescriptor)
        val packet = ByteArray(PACKET_SIZE)
        var flushedAt = System.currentTimeMillis()
        val poll = StructPollfd().apply {
            fd = descriptor.fileDescriptor
            events = OsConstants.POLLIN.toShort()
        }
        try {
            while (tunnel === descriptor) {
                // Closing the descriptor does not interrupt a blocked read, so wait in short steps.
                if (Os.poll(arrayOf(poll), POLL_MS) > 0) {
                    if (poll.revents.toInt() and OsConstants.POLLIN == 0) break // Android closed the tunnel.
                    val length = input.read(packet)
                    if (length > 0) parseDnsQuery(packet, length)?.let { handle(it, output) }
                }
                val now = System.currentTimeMillis()
                if (now - flushedAt >= FLUSH_MS) {
                    store.add(lookups.drain())
                    flushedAt = now
                }
            }
        } catch (_: ErrnoException) {
            // The tunnel is gone. The finally block restores normal networking.
        } catch (_: IOException) {
        } finally {
            store.add(lookups.drain())
            ContextCompat.getMainExecutor(this).execute { if (tunnel === descriptor) shutDown() }
        }
    }

    private fun handle(query: DnsQuery, output: FileOutputStream) {
        query.domain?.let { lookups.add(ownerOf(query), it, System.currentTimeMillis()) }
        if (!pending.tryAcquire()) {
            output.send(query.failure())
            return
        }
        val callback = object : DnsResolver.Callback<ByteArray> {
            override fun onAnswer(answer: ByteArray, rcode: Int) {
                pending.release()
                output.send(if (answer.size < 12) query.failure() else query.reply(answer))
            }

            override fun onError(error: DnsResolver.DnsException) {
                pending.release()
                output.send(query.failure())
            }
        }
        @Suppress("DEPRECATION") // The replacement needs Android 17.
        DnsResolver.getInstance().rawQuery(null, query.payload, DnsResolver.FLAG_EMPTY, answers, null, callback)
    }

    private fun FileOutputStream.send(packet: ByteArray) = synchronized(this) {
        try {
            write(packet)
        } catch (_: IOException) {
            // The tunnel closed while the answer was on its way.
        }
    }

    /** Null when Android does not name a single app. That is stored as unknown, never guessed. */
    private fun ownerOf(query: DnsQuery): String? {
        val uid = try {
            getSystemService(ConnectivityManager::class.java)
                .getConnectionOwnerUid(OsConstants.IPPROTO_UDP, query.source, query.destination)
        } catch (_: SecurityException) {
            return null
        }
        if (uid == Process.INVALID_UID || uid == Process.ROOT_UID || uid == DNS_UID) return null
        return packageManager.ownerKey(uid)
    }

    private fun shutDown() {
        val open = tunnel
        tunnel = null
        store.runningSince = null
        try {
            open?.close()
        } catch (_: IOException) {
            // Already closed.
        }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onRevoke() {
        // Another VPN took over or the user disconnected this one. May arrive on a binder thread.
        ContextCompat.getMainExecutor(this).execute { shutDown() }
    }

    override fun onDestroy() {
        shutDown()
        super.onDestroy()
    }

    private fun notification(): Notification {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.channel_domains), NotificationManager.IMPORTANCE_LOW)
        )
        val stop = PendingIntent.getService(
            this, 0, Intent(this, DomainMonitorService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE
        )
        val open = PendingIntent.getActivity(
            this, 1, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.domains_notification_title))
            .setContentText(getString(R.string.monitor_notification_text))
            .setContentIntent(open)
            .setOngoing(true)
            .setSilent(true)
            .addAction(0, getString(R.string.monitor_stop), stop)
            .build()
    }

    companion object {
        fun start(context: Context) =
            ContextCompat.startForegroundService(context, Intent(context, DomainMonitorService::class.java))

        fun stop(context: Context) {
            context.startService(Intent(context, DomainMonitorService::class.java).setAction(ACTION_STOP))
        }
    }
}
