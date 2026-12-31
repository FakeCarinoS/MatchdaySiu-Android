package com.fctools.matchdaysiu.service

import android.content.Context
import android.net.Uri
import com.fctools.matchdaysiu.common.compLabel
import com.fctools.matchdaysiu.common.t
import com.fctools.matchdaysiu.data.DataRepository
import com.fctools.matchdaysiu.data.McMatch
import com.fctools.matchdaysiu.model.AppStore

object IcsExport {
    fun suggestedName(s: AppStore, scope: String = "home", includePast: Boolean = false): String {
        val suffix = buildString {
            if (scope == "all") append("-all")
            if (includePast) append("-full")
        }
        return "MatchdaySiu-${s.homeId}$suffix.ics"
    }

    /**
     * Read every month file for the full-season export. Called from IO only.
     * Falls back to whatever the store has loaded if a month file cannot be read.
     */
    private fun readAllMatches(context: Context, s: AppStore): List<McMatch> {
        val months = s.months()
        val out = ArrayList<McMatch>()
        for (month in months) {
            try {
                out.addAll(DataRepository.readMonth(context, month))
            } catch (_: Exception) {
            }
        }
        if (out.isEmpty()) return s.matches()
        out.sortWith(compareBy { it.start_utc ?: "" })
        return out
    }

    /**
     * @param matches fixtures to export; null uses the current home team's fixtures.
     * @param remind adds a VALARM to upcoming confirmed kick-offs (same rule as before).
     */
    fun buildIcsBody(
        s: AppStore,
        includePast: Boolean,
        matches: List<McMatch>? = null,
        remind: Boolean = true,
    ): String {
        val lines = ArrayList<String>()
        lines.add("BEGIN:VCALENDAR")
        lines.add("VERSION:2.0")
        lines.add("PRODID:-//MatchdaySiu//Android//CN")
        lines.add("CALSCALE:GREGORIAN")
        val name = s.displayName(s.homeId)
        val list = matches ?: s.homeMatches
        for (i in list.indices) {
            val m = list[i]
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
            if (remind && !past && confirmed) {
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
    fun writeToUri(
        context: Context,
        s: AppStore,
        uri: Uri,
        includePast: Boolean,
        scope: String = "home",
        remind: Boolean = true,
    ): String {
        return try {
            val matches = if (scope == "all") readAllMatches(context, s) else s.homeMatches
            val body = buildIcsBody(s, includePast, matches, remind)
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
