package cn.konghaomin.neorss.push

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import android.os.Bundle
import cn.konghaomin.neorss.MainActivity
import cn.konghaomin.neorss.R

/**
 * Android 16+ Live Updates (progress-centric, promoted ongoing notification).
 *
 * HyperOS 3+ (Android 16) maps Android 16 Live Updates onto its Super Island
 * ("小米超级岛"); on Pixel and other OEMs it surfaces as the status-bar chip and
 * expanded progress card. We only use it for the short, user-initiated
 * "refresh all feeds" operation and always clear it when the work finishes.
 */
object LiveUpdates {
    private const val NOTIFICATION_ID = 0x4E52

    fun supported(): Boolean = Build.VERSION.SDK_INT >= 36

    fun startSync(context: Context, done: Int = 0, total: Int = 0) {
        if (!supported() || !Notifier.canPostNotifications(context)) return
        Notifier.ensureChannels(context)
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val intent = MainActivity.entryIntent(context, null, null)
        val pending = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = Notification.Builder(context, Notifier.CHANNEL_SYNC)
            .setSmallIcon(R.drawable.ic_stat_neorss)
            .setContentTitle("正在刷新订阅")
            .setContentText(if (total > 0) "已刷新 $done / $total 个订阅源" else "正在准备刷新订阅源")
            .setShortCriticalText(if (total > 0) "$done/$total" else "同步中")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pending)
            .addExtras(Bundle().apply { putBoolean("android.requestPromotedOngoing", true) })
        if (Build.VERSION.SDK_INT >= 36) {
            val style = Notification.ProgressStyle()
                .setProgressIndeterminate(total <= 0)
                .setProgress(if (total > 0) (done * 100 / total).coerceIn(0, 100) else 0)
            builder.setStyle(style)
        }
        runCatching { manager.notify(NOTIFICATION_ID, builder.build()) }
    }

    fun stopSync(context: Context) {
        if (!supported()) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        runCatching { manager.cancel(NOTIFICATION_ID) }
    }
}
