package com.fctools.matchdaysiu.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.fctools.matchdaysiu.MainActivity
import com.fctools.matchdaysiu.model.AppStore

object Notify {
    const val NOTICE_ID = 1001
    const val CHANNEL_NOTICE = "matchday_notice"
    const val CHANNEL_MATCH = "matchday_match"

    fun inQuietHours(start: Int, end: Int, hour: Int): Boolean {
        if (start == end) return false
        if (start < end) return hour >= start && hour < end
        return hour >= start || hour < end
    }

    fun inQuietHours(s: AppStore, hour: Int): Boolean = inQuietHours(s.quietStart, s.quietEnd, hour)

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_NOTICE) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL_NOTICE, "MatchdaySiu", NotificationManager.IMPORTANCE_DEFAULT)
                )
            }
            if (nm.getNotificationChannel(CHANNEL_MATCH) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL_MATCH, "Match reminders", NotificationManager.IMPORTANCE_HIGH)
                )
            }
        }
    }

    fun hasPostPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun contentIntent(context: Context, matchId: String): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (matchId.isNotEmpty()) data = Uri.parse("matchdaysiu://match/$matchId")
        }
        return PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** PendingIntent opening a match's detail sheet via the `matchdaysiu://match/<id>` deep link. */
    fun matchIntent(context: Context, matchId: String): PendingIntent = contentIntent(context, matchId)

    fun post(context: Context, id: Int, channel: String, title: String, text: String, matchId: String = ""): Boolean {
        ensureChannels(context)
        if (!hasPostPermission(context)) return false
        return try {
            val notification = NotificationCompat.Builder(context, channel)
                .setSmallIcon(com.fctools.matchdaysiu.R.drawable.ic_stat_matchday)
                .setContentTitle(title)
                .setContentText(text)
                .setAutoCancel(true)
                .setContentIntent(contentIntent(context, matchId))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
            NotificationManagerCompat.from(context).notify(id, notification)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun postQuietAware(context: Context, id: Int, channel: String, title: String, text: String, matchId: String = ""): Boolean {
        val s = AppStore.get()
        if (inQuietHours(s, java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY))) return false
        return post(context, id, channel, title, text, matchId)
    }

    fun cancelAll(context: Context) {
        try {
            NotificationManagerCompat.from(context).cancelAll()
        } catch (e: Exception) {
        }
    }
}
