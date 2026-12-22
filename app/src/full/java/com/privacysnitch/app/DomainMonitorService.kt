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
import android.net.LinkProperties
import android.net.Network
import android.net.VpnService
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.os.Process
import android.os.SystemClock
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
private const val FLUSH_MS = 5000L
private const val MAX_PENDING = 128
private const val DNS_UID = 1051 // Android's own resolver; the asking app is not known.

/**
 * A local "VPN" that carries nothing but DNS questions. Every question goes on to Android's own
 * resolver, so automatic Private DNS keeps working. Only the domain, its owner and a count are stored.
 *
 * With a chosen Private DNS provider, Android looks for that provider inside the tunnel and the phone
 * loses internet access. The service therefore does not run then.
 *
 * It deliberately does not restart with the phone, so a restart always restores normal networking.
 */
@RequiresApi(Build.VERSION_CODES.Q)
class DomainMonitorService : VpnService() {
    private val store by lazy { DomainStore.get(this) }
    /** Shared and never shut down, because answers may still arrive after the service ends. */
    private val answers = Dispatchers.IO.asExecutor()
    private val pending = Semaphore(MAX_PENDING)

    @Volatile
    private var tunnel: Tunnel? = null

    private var watching = false

    /** Privacy Snitch stays outside its own tunnel, so this follows the real network, not the VPN. */
    private val privateDnsWatch = object : ConnectivityManager.NetworkCallback() {
        override fun onLinkPropertiesChanged(network: Network, properties: LinkProperties) {
            if (properties.privateDnsServerName != null) shutDown()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // A foreground service must show its notification even when it stops right away.
        ServiceCompat.startForeground(
            this, NOTIFICATION, notification(),
            if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        )
        if (intent?.action == ACTION_STOP) {
            shutDown()
        } else if (tunnel == null) {
            val established = if (usesPrivateDnsProvider()) null else openTunnel()
            if (established == null) shutDown() else {
                tunnel = established
                store.runningSince = System.currentTimeMillis()
                getSystemService(ConnectivityManager::class.java)
                    .registerDefaultNetworkCallback(privateDnsWatch, Handler(Looper.getMainLooper()))
                watching = true
                thread(name = "dns-monitor") { run(established) }
            }
        }
        return START_NOT_STICKY
    }

    private fun openTunnel(): Tunnel? = try {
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
            .establish()?.let(::Tunnel)
    } catch (_: IllegalStateException) {
        null
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        null
    }

    /** Runs until the tunnel fails or the other end of [tunnel]'s pipe is closed. Owns the descriptors. */
    private fun run(tunnel: Tunnel) {
        val input = FileInputStream(tunnel.descriptor.fileDescriptor)
        val packet = ByteArray(PACKET_SIZE)
        val packets = pollFor(tunnel.descriptor)
        val stop = pollFor(tunnel.stopped)
        var flushAt: Long? = null
        try {
            while (true) {
                // Sleeps without a limit while no app asks anything.
                val wait = flushAt?.let { (it - SystemClock.elapsedRealtime()).coerceAtLeast(0).toInt() } ?: -1
                poll(packets, stop, timeout = wait)
                if (stop.revents.toInt() != 0) break
                if (packets.revents.toInt() and OsConstants.POLLIN != 0) {
                    val length = input.read(packet)
                    if (length > 0) parseDnsQuery(packet, length)?.let { handle(it, tunnel) }
                    if (flushAt == null) flushAt = SystemClock.elapsedRealtime() + FLUSH_MS
                } else if (packets.revents.toInt() != 0) {
                    break // Android closed the tunnel.
                }
                if (flushAt != null && SystemClock.elapsedRealtime() >= flushAt) {
                    store.flush()
                    flushAt = null
                }
            }
        } catch (_: ErrnoException) {
            // The tunnel is gone. Closing it below restores normal networking.
        } catch (_: IOException) {
        } finally {
            tunnel.close()
            ContextCompat.getMainExecutor(this).execute { if (this.tunnel === tunnel) shutDown() }
            store.flush()
        }
    }

    private fun pollFor(descriptor: ParcelFileDescriptor) = StructPollfd().apply {
        fd = descriptor.fileDescriptor
        events = OsConstants.POLLIN.toShort()
    }

    private fun poll(vararg descriptors: StructPollfd, timeout: Int) {
        try {
            Os.poll(descriptors, timeout)
        } catch (error: ErrnoException) {
            if (error.errno != OsConstants.EINTR) throw error
            for (descriptor in descriptors) descriptor.revents = 0 // Interrupted by a signal, so ask again.
        }
    }

    /** The VPN interface with a pipe that wakes its thread when monitoring stops. */
    private class Tunnel(val descriptor: ParcelFileDescriptor) {
        private val pipe = ParcelFileDescriptor.createPipe()
        private val output = FileOutputStream(descriptor.fileDescriptor)
        val stopped: ParcelFileDescriptor = pipe[0]

        fun stop() = pipe[1].close()

        fun send(query: DnsQuery, answer: ByteArray?) {
            val reply = answer?.takeIf { it.size >= DNS_HEADER }?.let(query::reply)
            // An answer that does not fit would be lost and the app would wait for nothing.
            write(reply?.takeIf { it.size <= PACKET_SIZE } ?: query.failure())
        }

        @Synchronized
        private fun write(packet: ByteArray) = try {
            output.write(packet)
        } catch (_: IOException) {
            // The tunnel closed while the answer was on its way.
        }

        @Synchronized
        fun close() {
            descriptor.close()
            stopped.close()
        }
    }

    private fun handle(query: DnsQuery, tunnel: Tunnel) {
        query.domain?.let { store.record(ownerOf(query), it) }
        if (!pending.tryAcquire()) {
            tunnel.send(query, null)
            return
        }
        val callback = object : DnsResolver.Callback<ByteArray> {
            override fun onAnswer(answer: ByteArray, rcode: Int) {
                pending.release()
                tunnel.send(query, answer)
            }

            override fun onError(error: DnsResolver.DnsException) {
                pending.release()
                tunnel.send(query, null)
            }
        }
        @Suppress("DEPRECATION") // The replacement needs Android 17.
        DnsResolver.getInstance().rawQuery(null, query.payload, DnsResolver.FLAG_EMPTY, answers, null, callback)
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
        if (watching) getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(privateDnsWatch)
        watching = false
        tunnel?.stop()
        tunnel = null
        store.runningSince = null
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
