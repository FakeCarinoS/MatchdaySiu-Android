package com.fctools.matchdaysiu.service

import java.util.Calendar
import java.util.TimeZone

/** Pure iCalendar helpers ported from harmony-app `service/IcsFormat.ets`. */
object IcsFormat {
    private fun utc(): Calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))

    fun icsEscape(text: String): String {
        return text.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,")
            .replace(Regex("\\r?\\n"), "\\n")
    }

    private fun p2(v: Int): String = if (v < 10) "0$v" else "$v"

    fun icsStamp(ms: Long): String {
        val c = utc()
        c.timeInMillis = ms
        return "${c.get(Calendar.YEAR)}${p2(c.get(Calendar.MONTH) + 1)}${p2(c.get(Calendar.DAY_OF_MONTH))}" +
            "T${p2(c.get(Calendar.HOUR_OF_DAY))}${p2(c.get(Calendar.MINUTE))}${p2(c.get(Calendar.SECOND))}Z"
    }

    fun icsParse(stamp: String): Long {
        if (stamp.length < 16) return 0
        val y = stamp.substring(0, 4).toIntOrNull() ?: return 0
        val mo = (stamp.substring(4, 6).toIntOrNull() ?: return 0) - 1
        val d = stamp.substring(6, 8).toIntOrNull() ?: return 0
        val h = stamp.substring(9, 11).toIntOrNull() ?: return 0
        val mi = stamp.substring(11, 13).toIntOrNull() ?: return 0
        val s = stamp.substring(13, 15).toIntOrNull() ?: return 0
        val c = utc()
        c.clear()
        c.isLenient = true
        c.set(y, mo, d, h, mi, s)
        return c.timeInMillis
    }

    fun icsPlus(stamp: String, hours: Int): String {
        val base = icsParse(stamp)
        return if (base > 0) icsStamp(base + hours * 3_600_000L) else stamp
    }

    fun icsDayAfter(day: String): String {
        if (day.length != 8) return day
        val y = day.substring(0, 4).toIntOrNull() ?: return day
        val mo = (day.substring(4, 6).toIntOrNull() ?: return day) - 1
        val d = day.substring(6, 8).toIntOrNull() ?: return day
        val c = utc()
        c.clear()
        c.isLenient = true
        c.set(y, mo, d + 1, 0, 0, 0)
        return icsStamp(c.timeInMillis).substring(0, 8)
    }

    fun icsAlarm(stamp: String): String {
        val base = icsParse(stamp)
        if (base <= 0) return ""
        // Beijing date of kickoff (UTC+8), alarm at 01:00 UTC the day before (09:00 UTC+8).
        val bj = utc()
        bj.timeInMillis = base + 8 * 3_600_000L
        val c = utc()
        c.clear()
        c.isLenient = true
        c.set(
            bj.get(Calendar.YEAR), bj.get(Calendar.MONTH), bj.get(Calendar.DAY_OF_MONTH) - 1,
            1, 0, 0,
        )
        val alarmMs = c.timeInMillis
        if (alarmMs <= System.currentTimeMillis()) return ""
        return icsStamp(alarmMs)
    }

    fun icsFold(line: String): String {
        if (line.length <= 73) return line
        var out = line.substring(0, 73)
        var rest = line.substring(73)
        while (rest.length > 72) {
            out += "\r\n ${rest.substring(0, 72)}"
            rest = rest.substring(72)
        }
        return "$out\r\n $rest"
    }
}
