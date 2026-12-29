package cn.konghaomin.neorss.push

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import cn.konghaomin.neorss.MainActivity
import cn.konghaomin.neorss.R

object Notifier {
    const val CHANNEL_ENTRIES = "neorss_entries"
    const val CHANNEL_SYNC = "neorss_sync_progress"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val entries = NotificationChannel(
            CHANNEL_ENTRIES,
            "新文章",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "订阅源出现新文章时提醒"
            setShowBadge(true)
        }
        val sync = NotificationChannel(
            CHANNEL_SYNC,
            "刷新进度",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "手动刷新订阅源时的实时进度（Live Updates）"
            setShowBadge(false)
        }
        manager.createNotificationChannel(entries)
        manager.createNotificationChannel(sync)
    }

    fun canPostNotifications(context: Context): Boolean {
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun showEntryNotification(
        context: Context,
        title: String,
        body: String,
        entryId: Long?,
        feedId: Long?,
    ) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)
        val intent = MainActivity.entryIntent(context, entryId, feedId)
        val requestCode = ((entryId ?: System.currentTimeMillis()) % Int.MAX_VALUE).toInt()
        val pending = PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ENTRIES)
            .setSmallIcon(R.drawable.ic_stat_neorss)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pending)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(requestCode, notification)
        }
    }
}
