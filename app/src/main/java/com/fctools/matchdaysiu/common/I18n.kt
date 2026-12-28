package com.fctools.matchdaysiu.common

import com.fctools.matchdaysiu.data.McStandingRow
import com.fctools.matchdaysiu.data.McTeamRef
import com.fctools.matchdaysiu.model.AppStore
import java.util.Locale

fun isEn(): Boolean = AppStore.get().lang == "en"

fun t(zh: String, en: String): String = if (isEn()) en else zh

fun teamName(team: McTeamRef?): String {
    if (team == null) return ""
    return if (isEn() && !(team.name_en ?: "").isEmpty()) team.name_en ?: "" else team.name ?: ""
}

fun rowTeamName(row: McStandingRow?): String {
    if (row == null) return ""
    return if (isEn() && !(row.name_en ?: "").isEmpty()) row.name_en ?: "" else row.name ?: ""
}

fun moduleLabel(key: String): String = when (key) {
    "home" -> t("主页", "Home")
    "fixtures" -> t("赛程日历", "Fixtures")
    "standings" -> t("赛事排名", "Standings")
    "squad" -> t("主队阵容", "Squad")
    "teamdata" -> t("主队数据", "Team data")
    "club" -> t("主队信息", "Club")
    "news" -> t("主队动态", "News")
    "explore" -> t("探索", "Explore")
    else -> t("我的", "Me")
}

fun moduleShort(key: String): String = when (key) {
    "home" -> t("主页", "Home")
    "fixtures" -> t("赛程", "Games")
    "standings" -> t("排名", "Table")
    "squad" -> t("阵容", "Squad")
    "teamdata" -> t("数据", "Stats")
    "club" -> t("主队", "Club")
    "news" -> t("动态", "News")
    "explore" -> t("探索", "Explore")
    else -> t("我的", "Me")
}

fun compLabel(key: String): String = when (key) {
    "laliga" -> t("西甲", "LaLiga")
    "epl" -> t("英超", "Premier League")
    "bundesliga" -> t("德甲", "Bundesliga")
    "seriea" -> t("意甲", "Serie A")
    "ligue1" -> t("法甲", "Ligue 1")
    "eng2" -> t("英冠", "Championship")
    "ucl" -> t("欧冠", "Champions League")
    else -> key
}

private val WEEK_ZH = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")
private val WEEK_EN = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

fun weekLabel(weekday: Int): String {
    val idx = if (weekday in 1..7) weekday - 1 else 0
    return if (isEn()) WEEK_EN[idx] else WEEK_ZH[idx]
}

fun money(value: Double): String {
    if (value >= 1_000_000_000) return "€${"%.2f".format(Locale.US, value / 1_000_000_000)}B"
    if (value >= 1_000_000) return "€${"%.1f".format(Locale.US, value / 1_000_000)}M"
    if (value >= 1000) return "€${"%.0f".format(Locale.US, value / 1000)}K"
    val rounded = kotlin.math.round(value).toLong()
    return if (value == rounded.toDouble()) "€$rounded" else "€$value"
}

fun fmtNum(value: Double): String {
    val rounded = kotlin.math.round(value)
    return if (kotlin.math.abs(value - rounded) < 1e-9) rounded.toLong().toString() else String.format(Locale.US, "%.1f", value)
}

fun fmtNum2(value: Double): String {
    val rounded = kotlin.math.round(value)
    return if (kotlin.math.abs(value - rounded) < 1e-9) rounded.toLong().toString() else String.format(Locale.US, "%.2f", value)
}

private val POS_ZH = mapOf(
    "Goalkeeper" to "门将", "Defender" to "后卫", "Midfielder" to "中场", "Forward" to "前锋",
    "Attacker" to "前锋", "Centre-Back" to "中后卫", "Center-Back" to "中后卫", "Right-Back" to "右后卫",
    "Left-Back" to "左后卫", "Defensive Midfield" to "后腰", "Central Midfield" to "中场",
    "Attacking Midfield" to "前腰", "Right Midfield" to "右中场", "Left Midfield" to "左中场",
    "Right Winger" to "右边锋", "Left Winger" to "左边锋", "Centre-Forward" to "中锋",
    "Center-Forward" to "中锋", "Second Striker" to "影锋", "Sweeper" to "清道夫",
)

fun posLabel(raw: String): String {
    if (raw.isEmpty()) return ""
    if (isEn()) return raw
    return POS_ZH[raw] ?: raw
}

private val TRANSFER_TYPE_ZH = mapOf(
    "transfer" to "转会", "loan" to "租借", "free" to "自由转会", "internal" to "内部流转",
    "loan_end" to "租借回归", "undisclosed" to "未公布",
)

fun transferTypeLabel(raw: String): String {
    if (raw.isEmpty()) return ""
    if (isEn()) return raw
    return TRANSFER_TYPE_ZH[raw] ?: raw
}
