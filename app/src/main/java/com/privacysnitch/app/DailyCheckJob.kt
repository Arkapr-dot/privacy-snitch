package com.privacysnitch.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val CHANNEL_CHANGES = "changes"
private const val DAILY_JOB = 1
private const val APPS_IN_NOTIFICATION = 5

/** Optional scan about once a day. It notifies only about apps that gained sensitive access. */
class DailyCheckJob : JobService() {
    private val scope: CoroutineScope = MainScope()
    private var work: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val store = ChangeStore.get(this)
        if (!store.dailyCheck) return false
        work = scope.launch {
            try {
                val gained = withContext(Dispatchers.IO) {
                    store.update(findAppReviews { _, _ -> }, System.currentTimeMillis()).filter { it.gainedAccess }
                }
                // The user may have turned the check off while it ran.
                if (gained.isNotEmpty() && store.dailyCheck) showChanges(gained)
            } catch (_: RuntimeException) {
                // The next check tries again and still compares with the last successful one.
            }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        work?.cancel()
        return true
    }

    private fun showChanges(changes: List<AppChange>) {
        val manager = NotificationManagerCompat.from(this)
        if (!manager.areNotificationsEnabled()) return
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_CHANGES, getString(R.string.channel_changes), NotificationManager.IMPORTANCE_DEFAULT)
        )
        val lines = changes.take(APPS_IN_NOTIFICATION).map { change ->
            getString(R.string.changes_line, change.label, change.marks.mapNotNull(::markTitle).joinToString { getString(it) })
        } + listOfNotNull(
            (changes.size - APPS_IN_NOTIFICATION).takeIf { it > 0 }?.let { getString(R.string.changes_more, it) }
        )
        val open = PendingIntent.getActivity(
            this, 1,
            Intent(this, MainActivity::class.java).setAction(MainActivity.ACTION_CHANGES)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_CHANGES)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.changes_notification_title))
            .setContentText(lines.first())
            .setStyle(NotificationCompat.BigTextStyle().bigText((lines + getString(R.string.changes_notification_note)).joinToString("\n")))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            manager.notify("changes", DAILY_JOB, notification)
        } catch (_: SecurityException) {
            // The permission was withdrawn meanwhile. The screen with changes still lists them.
        }
    }

    companion object {
        /** Android keeps the job across restarts, but drops it when the user force-stops the app. */
        fun schedule(context: Context) {
            val scheduler = context.getSystemService(JobScheduler::class.java)
            if (scheduler.getPendingJob(DAILY_JOB) != null) return
            scheduler.schedule(
                JobInfo.Builder(DAILY_JOB, ComponentName(context, DailyCheckJob::class.java))
                    .setPeriodic(Duration.ofDays(1).toMillis())
                    .setRequiresBatteryNotLow(true)
                    .setPersisted(true)
                    .build()
            )
        }

        fun cancel(context: Context) = context.getSystemService(JobScheduler::class.java).cancel(DAILY_JOB)
    }
}
