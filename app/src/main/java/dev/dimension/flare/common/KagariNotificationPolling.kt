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
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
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
                    .setConstraints(networkConstraints())
                    .build(),
            )
        } else {
            workManager.cancelUniqueWork(WORK_NAME)
            if (!KagariPush.enabled(context)) {
                NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
            }
        }
    }

    fun checkNow(context: Context) {
        WorkManager.getInstance(context).enqueueUniqueWork(
            NOW_WORK_NAME,
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            OneTimeWorkRequestBuilder<KagariNotificationWorker>()
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .setConstraints(networkConstraints())
                .build(),
        )
    }

    internal fun active(context: Context): Boolean = enabled(context) || KagariPush.enabled(context)

    private fun networkConstraints(): Constraints =
        Constraints
            .Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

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

    internal fun foregroundInfo(context: Context): ForegroundInfo {
        NotificationManagerCompat.from(context).createNotificationChannel(
            NotificationChannel(
                CHECK_CHANNEL_ID,
                context.getString(R.string.kagari_notification_check_channel),
                NotificationManager.IMPORTANCE_MIN,
            ),
        )
        return ForegroundInfo(
            CHECK_NOTIFICATION_ID,
            NotificationCompat
                .Builder(context, CHECK_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(context.getString(R.string.kagari_notification_check_title))
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .build(),
        )
    }

    private const val PREFS_NAME = "kagari_notification_polling"
    private const val KEY_ENABLED = "enabled"
    private const val WORK_NAME = "kagari_notification_polling"
    private const val NOW_WORK_NAME = "kagari_notification_now"
    private const val CHANNEL_ID = "kagari_notifications"
    private const val NOTIFICATION_ID = 7301
    private const val CHECK_CHANNEL_ID = "kagari_notification_check"
    private const val CHECK_NOTIFICATION_ID = 7302
    private const val INTERVAL_MINUTES = 15L
}

internal class KagariNotificationWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun getForegroundInfo(): ForegroundInfo = KagariNotificationPolling.foregroundInfo(applicationContext)

    override suspend fun doWork(): Result {
        val context = applicationContext
        if (!KagariNotificationPolling.active(context)) {
            return Result.success()
        }
        val prefs = KagariNotificationPolling.prefs(context)
        val accounts = koinGet<AccountService>().allAccountServicesFlow().first()
        var added = 0
        var total = 0
        var failed = false
        accounts.forEach { account ->
            val loader =
                account.dataSource.capabilities.notification
                    ?.events
                    ?.notificationHandler
                    ?.loader ?: return@forEach
            val key = "count_${account.accountKey}"
            val previous = prefs.getInt(key, 0)
            val count =
                try {
                    loader.notificationBadgeCount()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                    failed = true
                    total += previous
                    return@forEach
                }
            if (count > previous) {
                added += count - previous
            }
            total += count
            prefs.edit { putInt(key, count) }
        }
        when {
            added > 0 -> KagariNotificationPolling.show(context, total)
            total == 0 && !failed -> KagariNotificationPolling.cancel(context)
        }
        return Result.success()
    }
}
