package com.fctools.matchdaysiu.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.fctools.matchdaysiu.common.compLabel
import com.fctools.matchdaysiu.common.t
import com.fctools.matchdaysiu.common.teamName
import com.fctools.matchdaysiu.data.McMatch
import com.fctools.matchdaysiu.model.AppStore

/**
 * Android counterpart of harmony `service/LiveView.ets` (Live View Kit score capsule):
 * while a home-team match is in progress, show an ongoing, silent notification with the live score.
 * It is rebuilt whenever live data / club / setting changes and cancelled when the match ends.
 */
object LiveWatch {
    const val CHANNEL = "matchday_live"
    const val NOTIFICATION_ID = 8801

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL) == null) {
                val ch = NotificationChannel(CHANNEL, "Live match", NotificationManager.IMPORTANCE_LOW)
                ch.description = "Ongoing score while a followed match is in progress"
                ch.setShowBadge(false)
                nm.createNotificationChannel(ch)
            }
        }
    }

    private fun liveHomeMatch(s: AppStore): McMatch? =
        s.homeMatches.firstOrNull { s.matchIsLive(it) }

    fun stop(context: Context) {
        try {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        } catch (_: Exception) {
        }
    }

    fun sync(context: Context, s: AppStore) {
        val m = liveHomeMatch(s)
        if (!s.notifyLiveView || m == null) {
            stop(context)
            return
        }
        if (!Notify.hasPostPermission(context)) return
        ensureChannel(context)
        val home = teamName(m.home)
        val away = teamName(m.away)
        val score = m.score_text ?: "${m.home_score ?: 0} - ${m.away_score ?: 0}"
        val comp = compLabel(m.competition ?: "")
        val title = "${t("比赛进行中", "Match live")} · $comp"
        val text = "$home $score $away"
        val detail = buildString {
            append(text)
            val time = m.time_cst ?: ""
            if (time.isNotEmpty()) append(" · ").append(time)
        }
        try {
            val notification = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(com.fctools.matchdaysiu.R.drawable.ic_stat_matchday)
                .setContentTitle(title)
                .setContentText(detail)
                .setStyle(NotificationCompat.BigTextStyle().bigText(detail))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setShowWhen(false)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setContentIntent(Notify.matchIntent(context, m.id ?: ""))
                .build()
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: Exception) {
        }
    }
}
