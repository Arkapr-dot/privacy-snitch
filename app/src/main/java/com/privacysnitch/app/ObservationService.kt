package com.privacysnitch.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.AudioRecordingConfiguration
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import java.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal const val CHANNEL_STATUS = "monitoring"
private const val CHANNEL_ALERTS = "alerts"
private const val STATUS_NOTIFICATION = 1
private const val ACTION_STOP = "com.privacysnitch.app.STOP_MONITORING"
private const val SETTLE_MS = 700L // Lets related camera callbacks and usage events arrive.
private val SCREEN_LOOKBACK: Duration = Duration.ofHours(12)
private val ALERT_INTERVAL: Duration = Duration.ofDays(1)
private val CLEANUP_INTERVAL: Duration = Duration.ofHours(1)

/**
 * Optional monitoring of when a camera or the microphone is in use. It listens to public Android
 * callbacks only: it opens no camera, records no sound and reads no content.
 */
class ObservationService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val store by lazy { ObservationStore.get(this) }
    private val cameras by lazy { getSystemService(CameraManager::class.java) }
    private val audio by lazy { getSystemService(AudioManager::class.java) }
    private val sessions = CameraSessions()
    private var cameraRow: Deferred<Long?>? = null
    private var microphoneRow: Deferred<Long?>? = null
    private var listening = false

    private val cameraCallback = object : CameraManager.AvailabilityCallback() {
        override fun onCameraUnavailable(cameraId: String) {
            if (sessions.onUnavailable(cameraId) && cameraRow == null) {
                // Kept for this session, because another lens may already be open when the record is written.
                val opened = sessions.openedIds
                cameraRow = record { sensorFor(opened.map(::lens)) }
            }
        }

        override fun onCameraAvailable(cameraId: String) {
            if (sessions.onAvailable(cameraId)) {
                finish(cameraRow)
                cameraRow = null
            }
        }
    }

    private val microphoneCallback = object : AudioManager.AudioRecordingCallback() {
        override fun onRecordingConfigChanged(configs: List<AudioRecordingConfiguration>) = onRecordings(configs)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) store.enabled = false
        // A foreground service must show its notification even when it stops right away.
        try {
            ServiceCompat.startForeground(
                this, STATUS_NOTIFICATION, statusNotification(),
                if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
            )
        } catch (_: IllegalStateException) {
            // Android may refuse when it restarts the service itself. Opening the app resumes monitoring.
            stopSelf()
            return START_NOT_STICKY
        }
        if (!store.enabled) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        if (!listening) startListening()
        return START_STICKY
    }

    private fun startListening() {
        listening = true
        scope.launch {
            // Finish old rows first, so a new one cannot be closed by mistake.
            scope.async(Dispatchers.IO) { store.closeInterrupted() }.await()
            store.runningSince = System.currentTimeMillis()
            val handler = Handler(Looper.getMainLooper())
            cameras.registerAvailabilityCallback(cameraCallback, handler)
            audio.registerAudioRecordingCallback(microphoneCallback, handler)
            onRecordings(audio.activeRecordingConfigurations)
        }
        // New records delete the old ones, but a camera and a microphone can stay unused for weeks.
        scope.launch {
            while (true) {
                withContext(Dispatchers.IO) { store.deleteExpired(System.currentTimeMillis()) }
                delay(CLEANUP_INTERVAL.toMillis())
            }
        }
    }

    private fun onRecordings(configs: List<AudioRecordingConfiguration>) {
        if (configs.isNotEmpty() && microphoneRow == null) {
            microphoneRow = record { ObservedSensor.MICROPHONE }
        } else if (configs.isEmpty()) {
            finish(microphoneRow)
            microphoneRow = null
        }
    }

    private fun record(sensor: () -> ObservedSensor): Deferred<Long?> {
        val startedAt = System.currentTimeMillis()
        return scope.async {
            delay(SETTLE_MS)
            val observed = sensor()
            scope.async(Dispatchers.IO) { save(observed, startedAt) }.await()
        }
    }

    private fun finish(row: Deferred<Long?>?) {
        val endedAt = System.currentTimeMillis()
        if (row != null) scope.launch {
            val id = row.await() ?: return@launch
            scope.launch(Dispatchers.IO) { store.end(id, endedAt) }
        }
    }

    private fun save(sensor: ObservedSensor, startedAt: Long): Long? {
        val screen = screenApp()
        val packageName = (screen as? ScreenApp.One)?.packageName
        val note = when (screen) {
            ScreenApp.Unknown -> ObservationNote.SCREEN_UNKNOWN
            ScreenApp.None -> ObservationNote.NOTHING_ON_SCREEN
            ScreenApp.Several -> ObservationNote.SEVERAL_APPS
            is ScreenApp.One -> observationNote(sensor, facts(screen.packageName, sensor))
        }
        val alert = note == ObservationNote.WORTH_A_LOOK && packageName != null && ignoringDatabaseErrors {
            store.accepted()?.contains(packageName to sensor) == false &&
                !store.wasAlertedSince(packageName, sensor, startedAt - ALERT_INTERVAL.toMillis())
        } == true
        // An alert without a record would repeat and have nothing to show.
        val id = store.begin(sensor, startedAt, packageName, note) ?: return null
        if (alert) showAlert(id, sensor, checkNotNull(packageName))
        return id
    }

    private fun screenApp(): ScreenApp {
        if (!hasUsageAccess()) return ScreenApp.Unknown
        val now = System.currentTimeMillis()
        val events = getSystemService(UsageStatsManager::class.java)
            .queryEvents(now - SCREEN_LOOKBACK.toMillis(), now) ?: return ScreenApp.Unknown
        val event = UsageEvents.Event()
        return screenAppAfter(
            buildList {
                while (events.getNextEvent(event)) {
                    val name = event.packageName ?: continue
                    add(ScreenEvent(event.eventType, name, event.className))
                }
            }
        )
    }

    private fun facts(packageName: String, sensor: ObservedSensor): ScreenAppFacts {
        val type = AppTypeReader(this).typeOf(packageName)
        val permission = packageManager.checkPermission(sensor.permission, packageName) == PackageManager.PERMISSION_GRANTED
        // A denial is certain only for an app that Android shows to Privacy Snitch.
        return ScreenAppFacts(permission.takeIf { it || isVisible(packageName) }, type)
    }

    private fun isVisible(packageName: String): Boolean = try {
        packageManager.getApplicationInfo(packageName, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    private fun lens(cameraId: String): Lens = try {
        when (cameras.getCameraCharacteristics(cameraId).get(CameraCharacteristics.LENS_FACING)) {
            CameraCharacteristics.LENS_FACING_FRONT -> Lens.FRONT
            CameraCharacteristics.LENS_FACING_BACK -> Lens.BACK
            else -> Lens.OTHER
        }
    } catch (_: CameraAccessException) {
        Lens.OTHER
    } catch (_: IllegalArgumentException) {
        Lens.OTHER
    }

    private fun statusNotification(): Notification {
        createChannels()
        val stop = PendingIntent.getService(
            this, 0, Intent(this, ObservationService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_STATUS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.monitor_notification_title))
            .setContentText(getString(R.string.monitor_notification_text))
            .setContentIntent(openTimeline())
            .setOngoing(true)
            .setSilent(true)
            .addAction(0, getString(R.string.monitor_stop), stop)
            .build()
    }

    private fun showAlert(id: Long, sensor: ObservedSensor, packageName: String) {
        val manager = NotificationManagerCompat.from(this)
        if (!manager.areNotificationsEnabled()) return
        val text = getString(R.string.alert_text, getString(sensor.title), packageManager.appLabel(packageName))
        val why = sensorContext(AppTypeReader(this).typeOf(packageName), sensor)?.let { getString(it.reason) }
        val notification = NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.alert_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(listOfNotNull(text, why, getString(R.string.alert_limits)).joinToString(" ")))
            .setContentIntent(openTimeline())
            .setAutoCancel(true)
            .build()
        try {
            manager.notify("observation", id.toInt(), notification)
        } catch (_: SecurityException) {
            // The permission was withdrawn meanwhile. The timeline still holds the record.
        }
    }

    private fun openTimeline(): PendingIntent = PendingIntent.getActivity(
        this, 0,
        Intent(this, MainActivity::class.java).setAction(MainActivity.ACTION_TIMELINE)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    private fun createChannels() {
        getSystemService(NotificationManager::class.java).createNotificationChannels(
            listOf(
                NotificationChannel(CHANNEL_STATUS, getString(R.string.channel_status), NotificationManager.IMPORTANCE_LOW),
                NotificationChannel(CHANNEL_ALERTS, getString(R.string.channel_alerts), NotificationManager.IMPORTANCE_DEFAULT)
            )
        )
    }

    override fun onDestroy() {
        if (listening) {
            cameras.unregisterAvailabilityCallback(cameraCallback)
            audio.unregisterAudioRecordingCallback(microphoneCallback)
        }
        store.runningSince = null
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        /** False when Android hides the notification that says monitoring is running. */
        fun notificationVisible(context: Context): Boolean {
            val manager = NotificationManagerCompat.from(context)
            return manager.areNotificationsEnabled() &&
                manager.getNotificationChannelCompat(CHANNEL_STATUS)?.importance != NotificationManagerCompat.IMPORTANCE_NONE
        }

        /** Call from a visible screen, or from a broadcast that may start foreground services. */
        fun start(context: Context) =
            ContextCompat.startForegroundService(context, Intent(context, ObservationService::class.java))

        fun stop(context: Context) {
            context.stopService(Intent(context, ObservationService::class.java))
        }
    }
}

/** Resumes monitoring after a restart or an update, only if the user left it on. */
class ObservationRestartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        if (!ObservationStore.get(context).enabled) return
        try {
            ObservationService.start(context)
        } catch (_: IllegalStateException) {
            // Android refused a background start. Opening the app resumes monitoring.
        }
    }
}

internal fun PackageManager.appLabel(packageName: String): String = try {
    getApplicationInfo(packageName, 0).loadLabel(this).toString()
} catch (_: PackageManager.NameNotFoundException) {
    packageName
}
