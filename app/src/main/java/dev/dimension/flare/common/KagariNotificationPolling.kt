package dev.dimension.flare.common

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dev.dimension.flare.MainActivity
import dev.dimension.flare.R
import dev.dimension.flare.data.datasource.microblog.capabilities
import dev.dimension.flare.data.repository.AccountService
import dev.dimension.flare.di.koinGet
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

internal object KagariNotificationPolling {
    fun enabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ENABLED, false)

    fun setEnabled(
        context: Context,
        enabled: Boolean,
    ) {
        prefs(context).edit { putBoolean(KEY_ENABLED, enabled) }
        schedule(context)
    }

    fun schedule(context: Context) {
        val workManager = WorkManager.getInstance(context)
        if (enabled(context)) {
            workManager.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<KagariNotificationWorker>(INTERVAL_MINUTES, TimeUnit.MINUTES)
                    .setConstraints(
                        Constraints
                            .Builder()
                            .setRequiredNetworkType(NetworkType.CONNECTED)
                            .build(),
                    ).build(),
            )
        } else {
            workManager.cancelUniqueWork(WORK_NAME)
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }

    internal fun prefs(context: Context): SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    internal fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    internal fun show(
        context: Context,
        total: Int,
    ) {
        if (!canPost(context)) {
            return
        }
        val manager = NotificationManagerCompat.from(context)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.kagari_notification_polling_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val intent =
            PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        val notification =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(context.getString(R.string.kagari_notification_polling_title, total))
                .setContentIntent(intent)
                .setAutoCancel(true)
                .build()
        try {
            manager.notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
        }
    }

    internal fun cancel(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    private const val PREFS_NAME = "kagari_notification_polling"
    private const val KEY_ENABLED = "enabled"
    private const val WORK_NAME = "kagari_notification_polling"
    private const val CHANNEL_ID = "kagari_notifications"
    private const val NOTIFICATION_ID = 7301
    private const val INTERVAL_MINUTES = 15L
}

internal class KagariNotificationWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val context = applicationContext
        if (!KagariNotificationPolling.enabled(context)) {
            return Result.success()
        }
        val prefs = KagariNotificationPolling.prefs(context)
        val accounts = koinGet<AccountService>().allAccountServicesFlow().first()
        var added = 0
        var total = 0
        accounts.forEach { account ->
            val loader =
                account.dataSource.capabilities.notification
                    ?.events
                    ?.notificationHandler
                    ?.loader ?: return@forEach
            val count =
                try {
                    loader.notificationBadgeCount()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    return@forEach
                }
            val key = "count_${account.accountKey}"
            val previous = prefs.getInt(key, 0)
            if (count > previous) {
                added += count - previous
            }
            total += count
            prefs.edit { putInt(key, count) }
        }
        when {
            added > 0 -> KagariNotificationPolling.show(context, total)
            total == 0 -> KagariNotificationPolling.cancel(context)
        }
        return Result.success()
    }
}
