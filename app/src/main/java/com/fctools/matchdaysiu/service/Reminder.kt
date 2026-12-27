package com.fctools.matchdaysiu.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.fctools.matchdaysiu.data.McMatch
import com.fctools.matchdaysiu.model.AppStore
import java.util.Calendar

/** AlarmManager-backed match reminders (30 minutes before kickoff), mirroring `service/Reminder.ets`. */
object ReminderService {
    const val MAX_REMINDERS = 8
    const val LEAD_MS = 30 * 60 * 1000L
    private const val REQ_BASE = 2000

    fun clearAll(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        for (i in 0 until MAX_REMINDERS) {
            val intent = Intent(context, ReminderReceiver::class.java).apply {
                action = "com.fctools.matchdaysiu.REMINDER"
                putExtra("index", i)
            }
            val flags = PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            val pi = PendingIntent.getBroadcast(context, REQ_BASE + i, intent, flags)
            if (pi != null) {
                am.cancel(pi)
                pi.cancel()
            }
        }
    }

    fun syncMatchReminders(context: Context) {
        val app = context.applicationContext
        val s = AppStore.get()
        clearAll(app)
        if (!s.notifyMatch) return
        val am = app.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val now = System.currentTimeMillis()
        val picked = ArrayList<McMatch>()
        for (m in s.homeMatches) {
            if (picked.size >= MAX_REMINDERS) break
            if (s.matchIsFinal(m)) continue
            val start = AppStore.parseIso(m.start_utc) ?: continue
            if (start - LEAD_MS <= now) continue
            picked.add(m)
        }
        for (i in picked.indices) {
            val m = picked[i]
            val home = m.home?.name ?: ""
            val away = m.away?.name ?: ""
            if (home.isEmpty() || away.isEmpty()) continue
            val start = AppStore.parseIso(m.start_utc) ?: continue
            val triggerAt = start - LEAD_MS
            val title = "赛前提醒"
            val text = "$home vs $away 30 分钟后开始"
            val pi = PendingIntent.getBroadcast(
                app, REQ_BASE + i, Intent(app, ReminderReceiver::class.java).apply {
                    action = "com.fctools.matchdaysiu.REMINDER"
                    putExtra("index", i)
                    putExtra("title", title)
                    putExtra("text", text)
                    putExtra("matchId", m.id ?: "")
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                } else {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                }
            } catch (e: Exception) {
                try {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
                } catch (e2: Exception) {
                }
            }
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val index = intent.getIntExtra("index", 0)
        val title = intent.getStringExtra("title") ?: "赛前提醒"
        val text = intent.getStringExtra("text") ?: ""
        val matchId = intent.getStringExtra("matchId") ?: ""
        val s = AppStore.get()
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        // Read persisted settings when process was cold-started by the alarm.
        val prefs = context.getSharedPreferences("matchday", Context.MODE_PRIVATE)
        var quietStart = s.quietStart
        var quietEnd = s.quietEnd
        val raw = prefs.getString("settings", null)
        if (raw != null) {
            try {
                val map = com.fctools.matchdaysiu.data.DataRepository.gson.fromJson(raw, Map::class.java)
                val qs = map["quietStart"]
                val qe = map["quietEnd"]
                if (qs != null) quietStart = (qs as Number).toInt()
                if (qe != null) quietEnd = (qe as Number).toInt()
            } catch (e: Exception) {
            }
        }
        if (Notify.inQuietHours(quietStart, quietEnd, hour)) return
        Notify.post(context, 2000 + index, Notify.CHANNEL_MATCH, title, text, matchId)
    }
}
