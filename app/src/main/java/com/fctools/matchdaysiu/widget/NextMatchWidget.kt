package com.fctools.matchdaysiu.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import com.fctools.matchdaysiu.R
import com.fctools.matchdaysiu.MainActivity
import com.fctools.matchdaysiu.common.compLabel
import com.fctools.matchdaysiu.model.AppStore

/**
 * Home-screen widget: your club's next kickoff with a live countdown.
 * Android-exclusive divergence (harmony has no widget counterpart).
 * Updates when the app opens / data refreshes, plus a 30-minute system cycle.
 */
class NextMatchWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val s = AppStore.get()
        if (!s.ready) {
            // Cold start from the system cycle: boot data loading; the init
            // completion path pushes a real update once the core set is parsed.
            AppStore.get().init(context)
            return
        }
        pushAll(context)
    }

    companion object {
        fun pushAll(context: Context) {
            val s = AppStore.get()
            if (!s.ready) return
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, NextMatchWidget::class.java))
            if (ids == null || ids.isEmpty()) return
            val zh = s.lang == "zh"
            val views = RemoteViews(context.packageName, R.layout.widget_next)
            val m = s.homeFocus()
            if (s.homeId.isEmpty()) {
                views.setTextViewText(R.id.widget_title, if (zh) "暂无主队" else "No home team")
                views.setTextViewText(R.id.widget_teams, if (zh) "打开应用选择主队" else "Open app to choose a team")
                views.setTextViewText(R.id.widget_time, "")
                views.setTextViewText(R.id.widget_countdown, "")
            } else if (m == null) {
                views.setTextViewText(R.id.widget_title, if (zh) "下一场" else "Next match")
                views.setTextViewText(R.id.widget_teams, if (zh) "暂无即将开始的比赛" else "No upcoming match")
                views.setTextViewText(R.id.widget_time, "")
                views.setTextViewText(R.id.widget_countdown, "")
            } else {
                val club = s.homeTeam()?.name ?: ""
                val score = if (m.is_past ?: false) (m.score_text ?: "-") else "VS"
                val titlePrefix = if (s.matchIsLive(m)) (if (zh) "进行中 · " else "Live · ")
                    else if (m.is_past == true) (if (zh) "上一场 · " else "Last · ")
                    else (if (zh) "下一场 · " else "Next · ")
                views.setTextViewText(
                    R.id.widget_title,
                    titlePrefix + club,
                )
                views.setTextViewText(
                    R.id.widget_teams,
                    "${m.home?.name ?: ""} $score ${m.away?.name ?: ""}",
                )
                val whenText = "${m.date_cst ?: ""} ${m.time_cst ?: ""}".trim()
                val comp = compLabel(m.competition ?: "")
                views.setTextViewText(
                    R.id.widget_time,
                    listOf(whenText, comp).filter { it.isNotEmpty() }.joinToString(" · "),
                )
                views.setTextViewText(R.id.widget_countdown, countdownText(s, m, zh))
            }
            // Tap the widget: open this match's detail (or home when there is nothing upcoming).
            val target = if (m != null && !(m.id ?: "").isEmpty()) {
                "matchdaysiu://match/${m.id}"
            } else {
                "matchdaysiu://tab/home"
            }
            val intent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                data = Uri.parse(target)
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pending = PendingIntent.getActivity(
                context, 8770, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            for (id in ids) manager.updateAppWidget(id, views)
        }

        private fun countdownText(s: AppStore, m: com.fctools.matchdaysiu.data.McMatch, zh: Boolean): String {
            if (s.matchIsLive(m)) return if (zh) "进行中" else "Live"
            val start = AppStore.parseIso(m.start_utc) ?: return if (zh) "时间待定" else "TBD"
            val diff = start - System.currentTimeMillis()
            if (diff <= 0) return if (zh) "已开始" else "Started"
            val minutes = diff / 60000
            return when {
                minutes < 60 -> if (zh) "${minutes} 分钟后开球" else "in ${minutes} min"
                minutes < 1440 -> if (zh) "${minutes / 60} 小时后开球" else "in ${minutes / 60} h"
                else -> if (zh) "${minutes / 1440} 天后开球" else "in ${minutes / 1440} d"
            }
        }
    }
}
