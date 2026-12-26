package com.fctools.matchdaysiu.service

import android.content.Context
import android.net.Uri
import com.fctools.matchdaysiu.common.compLabel
import com.fctools.matchdaysiu.common.t
import com.fctools.matchdaysiu.model.AppStore

object IcsExport {
    fun suggestedName(s: AppStore): String = "MatchdaySiu-${s.homeId}.ics"

    fun buildIcsBody(s: AppStore, includePast: Boolean): String {
        val lines = ArrayList<String>()
        lines.add("BEGIN:VCALENDAR")
        lines.add("VERSION:2.0")
        lines.add("PRODID:-//MatchdaySiu//HarmonyOS//CN")
        lines.add("CALSCALE:GREGORIAN")
        val name = s.displayName(s.homeId)
        val matches = s.homeMatches
        for (i in matches.indices) {
            val m = matches[i]
            val home = m.home?.name ?: ""
            val away = m.away?.name ?: ""
            val rawStart = (m.start_utc ?: "").replace(Regex("[-:]"), "").replace(".000Z", "Z")
            val day = (m.date_cst ?: "").replace("-", "")
            val confirmed = (m.time_confirmed ?: true) && rawStart.isNotEmpty() && day.length == 8
            val past = m.is_past ?: false
            if (past && !includePast) continue
            val score = if (!(m.score_text ?: "").isEmpty()) " ${m.score_text}" else ""
            val tag = if (past) t("[已结束]", "[Finished]") else if (confirmed) "" else t("[时间待定]", "[TBD]")
            val title = "${compLabel(m.competition ?: "")} $home vs $away$score"
            lines.add("BEGIN:VEVENT")
            lines.add("UID:${m.id ?: m.event_id ?: i}@matchday")
            lines.add("DTSTAMP:${if (confirmed) rawStart else "${day}T000000Z"}")
            if (confirmed) {
                lines.add("DTSTART:$rawStart")
                lines.add("DTEND:${IcsFormat.icsPlus(rawStart, 2)}")
            } else {
                lines.add("DTSTART;VALUE=DATE:$day")
                lines.add("DTEND;VALUE=DATE:${IcsFormat.icsDayAfter(day)}")
            }
            lines.add("SUMMARY:${IcsFormat.icsEscape("${if (tag.isNotEmpty()) "$tag " else ""}$title")}")
            if (!(m.venue ?: "").isEmpty()) {
                lines.add("LOCATION:${IcsFormat.icsEscape(m.venue ?: "")}")
            }
            val kickoff = if (confirmed) (m.time_cst ?: "") else t("时间待定", "TBD")
            lines.add("DESCRIPTION:${IcsFormat.icsEscape("$name · ${m.date_cst ?: ""} $kickoff (UTC+8)")}")
            if (!past && confirmed) {
                val alarm = IcsFormat.icsAlarm(rawStart)
                if (alarm.isNotEmpty()) {
                    lines.add("BEGIN:VALARM")
                    lines.add("ACTION:DISPLAY")
                    lines.add("DESCRIPTION:${IcsFormat.icsEscape("$home vs $away · ${t("明天开球", "kicks off tomorrow")}")}")
                    lines.add("TRIGGER;VALUE=DATE-TIME:$alarm")
                    lines.add("END:VALARM")
                }
            }
            lines.add("END:VEVENT")
        }
        lines.add("END:VCALENDAR")
        return lines.joinToString("\r\n") { IcsFormat.icsFold(it) } + "\r\n"
    }

    /** Writes the generated calendar to the SAF document the user picked. */
    fun writeToUri(context: Context, s: AppStore, uri: Uri, includePast: Boolean): String {
        return try {
            val body = buildIcsBody(s, includePast)
            val out = context.contentResolver.openOutputStream(uri, "wt") ?: return "fail"
            out.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            "ok"
        } catch (e: Exception) {
            "fail"
        }
    }

    fun resultMessage(result: String): String = when (result) {
        "ok" -> t("日历已导出", "Calendar exported")
        "cancel" -> t("导出已取消", "Export cancelled")
        else -> t("导出失败", "Export failed")
    }
}
