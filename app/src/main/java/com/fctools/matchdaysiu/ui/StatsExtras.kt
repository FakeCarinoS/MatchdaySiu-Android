@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.fctools.matchdaysiu.ui

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fctools.matchdaysiu.common.colorOf
import com.fctools.matchdaysiu.common.t
import com.fctools.matchdaysiu.common.withAlpha
import com.fctools.matchdaysiu.data.DataRepository
import com.fctools.matchdaysiu.data.McCareerFile
import com.fctools.matchdaysiu.data.McCareerPlayer
import com.fctools.matchdaysiu.data.McClubRadarFile
import com.fctools.matchdaysiu.data.McClubRadarTeam
import com.fctools.matchdaysiu.data.McExplorePlayer
import com.fctools.matchdaysiu.data.McPlayerRadar
import com.fctools.matchdaysiu.data.McPlayerRadarFile
import com.fctools.matchdaysiu.data.McRadarGkLayer
import com.fctools.matchdaysiu.data.McClubRadarScope
import com.fctools.matchdaysiu.model.AppStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Normalizer
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lazy, in-memory cache for the upstream-imported stats datasets
 * (HyperPML/MatchdaySiuuu: club_radar.json / player_careers.json / player_radar.json).
 * Call members from Dispatchers.IO only.
 */
private object UpstreamStats {
    private var careers: McCareerFile? = null
    private var radar: McPlayerRadarFile? = null
    private var clubRadar: McClubRadarFile? = null
    private var careersLoaded = false
    private var radarLoaded = false
    private var clubRadarLoaded = false

    @Synchronized
    fun careers(ctx: Context): McCareerFile? {
        if (!careersLoaded) {
            careers = DataRepository.readPlayerCareers(ctx)
            careersLoaded = true
        }
        return careers
    }

    @Synchronized
    fun radar(ctx: Context): McPlayerRadarFile? {
        if (!radarLoaded) {
            radar = DataRepository.readPlayerRadar(ctx)
            radarLoaded = true
        }
        return radar
    }

    @Synchronized
    fun clubRadar(ctx: Context): McClubRadarFile? {
        if (!clubRadarLoaded) {
            clubRadar = DataRepository.readClubRadar(ctx)
            clubRadarLoaded = true
        }
        return clubRadar
    }
}

private fun normName(s: String): String {
    val n = Normalizer.normalize(s, Normalizer.Form.NFD)
    return n.replace(Regex("\\p{Mn}+"), "")
        .lowercase(Locale.ROOT)
        .replace(Regex("[^a-z0-9 ]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
}

private fun formatPct(v: Double?): String =
    if (v == null || v.isNaN()) "—" else String.format(Locale.US, "%.0f", v)

private fun formatValue(v: Double?): String {
    if (v == null || v.isNaN()) return "—"
    val r = Math.round(v * 100.0) / 100.0
    return if (r == Math.floor(r)) r.toLong().toString() else r.toString()
}

/** Raw EUR display in Chinese 亿/万 style (no currency conversion, per product rule). */
private fun euroLabel(eur: Long): String {
    if (eur >= 100_000_000L) return String.format(Locale.US, "%.2f%s", eur / 100_000_000.0, t("亿欧", "B €"))
    if (eur >= 10_000L) return String.format(Locale.US, "%.0f%s", eur / 10_000.0, t("万欧", "万€"))
    return "€$eur"
}

// ---------------------------------------------------------------------------
// Radar chart (Canvas, no third-party dependency)
// ---------------------------------------------------------------------------

@Composable
fun McRadarChart(
    values: List<Double?>,
    modifier: Modifier = Modifier,
    second: List<Double?>? = null,
    secondColor: Color? = null,
) {
    val s = AppStore.get()
    val p = s.themePalette()
    val accent = colorOf(p.accent)
    val grid = colorOf(withAlpha(p.ink, 0.16))
    val secondC = secondColor ?: colorOf(withAlpha(p.ink, 0.55))
    val n = values.size
    Canvas(modifier.fillMaxWidth().aspectRatio(1f)) {
        if (n < 3) return@Canvas
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = minOf(size.width, size.height) * 0.36f

        fun pt(i: Int, frac: Float): Offset {
            val ang = -PI / 2.0 + i * 2.0 * PI / n
            return Offset(cx + cos(ang).toFloat() * r * frac, cy + sin(ang).toFloat() * r * frac)
        }

        // concentric grid rings (25/50/75/100%)
        for (lvl in 1..4) {
            val path = Path()
            for (i in 0 until n) {
                val q = pt(i, lvl / 4f)
                if (i == 0) path.moveTo(q.x, q.y) else path.lineTo(q.x, q.y)
            }
            path.close()
            drawPath(path, color = grid, style = Stroke(1.dp.toPx()))
        }
        // spokes
        for (i in 0 until n) {
            val q = pt(i, 1f)
            drawLine(color = grid, start = Offset(cx, cy), end = q, strokeWidth = 1.dp.toPx())
        }

        fun polygon(vals: List<Double?>, color: Color, fillAlpha: Float) {
            val path = Path()
            for (i in 0 until n) {
                val raw = vals.getOrNull(i)
                val frac = ((raw ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f)
                val q = pt(i, frac)
                if (i == 0) path.moveTo(q.x, q.y) else path.lineTo(q.x, q.y)
            }
            path.close()
            drawPath(path, color = color.copy(alpha = fillAlpha))
            drawPath(path, color = color, style = Stroke(2.dp.toPx()))
            for (i in 0 until n) {
                val raw = vals.getOrNull(i)
                if (raw != null) {
                    val q = pt(i, (raw / 100.0).toFloat().coerceIn(0f, 1f))
                    drawCircle(color = color, radius = 2.5.dp.toPx(), center = q)
                }
            }
        }

        polygon(values, accent, 0.18f)
        second?.let { polygon(it, secondC, 0.12f) }
    }
}

/** A row of "label .. percentile" values under a radar chart. */
@Composable
private fun RadarLegend(labels: List<String>, values: List<Double?>) {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        labels.forEachIndexed { i, label ->
            val v = values.getOrNull(i)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(label, fontSize = 11.sp, color = colorOf(p.inkSoft), modifier = Modifier.weight(1f))
                Text(
                    if (v == null) t("暂缺", "n/a") else "P${formatPct(v)}",
                    fontSize = 11.sp, fontWeight = FontWeight.Medium, color = colorOf(p.accent),
                )
            }
        }
    }
}

@Composable
private fun ExtraSectionHead(title: String, trailing: String = "") {
    val s = AppStore.get()
    val p = s.themePalette()
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink), modifier = Modifier.weight(1f))
        if (trailing.isNotEmpty()) {
            Text(trailing, fontSize = 11.sp, color = colorOf(p.muted), maxLines = 1)
        }
    }
}

@Composable
private fun ExtraCard(content: @Composable () -> Unit) {
    val s = AppStore.get()
    Box(Modifier.fillMaxWidth().cardSurface(s, 16.dp)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) { content() }
    }
}

// ---------------------------------------------------------------------------
// Player career + market value line
// ---------------------------------------------------------------------------

@Composable
private fun CareerValueChart(cm: McCareerPlayer) {
    val s = AppStore.get()
    val p = s.themePalette()
    val pts = (cm.values ?: emptyList()).filter { (it.value_eur ?: 0L) > 0L }
    if (pts.size < 2) return
    val accent = colorOf(p.accent)
    val grid = colorOf(withAlpha(p.ink, 0.14))
    val vals = pts.map { (it.value_eur ?: 0L).toDouble() }
    val minV = vals.min()
    val maxV = vals.max()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(Modifier.fillMaxWidth().height(128.dp)) {
            val padL = 6.dp.toPx()
            val padR = 6.dp.toPx()
            val padT = 10.dp.toPx()
            val padB = 10.dp.toPx()
            val w = size.width - padL - padR
            val h = size.height - padT - padB
            if (w <= 0f || h <= 0f) return@Canvas
            for (lvl in 0..2) {
                val y = padT + h * lvl / 2f
                drawLine(color = grid, start = Offset(padL, y), end = Offset(padL + w, y), strokeWidth = 1.dp.toPx())
            }
            val span = (maxV - minV).takeIf { it > 0 } ?: 1.0
            fun xAt(i: Int): Float = padL + w * (if (pts.size == 1) 0f else i.toFloat() / (pts.size - 1))
            fun yAt(v: Double): Float = padT + h * (1f - ((v - minV) / span).toFloat())
            val path = Path()
            pts.forEachIndexed { i, _ ->
                val x = xAt(i)
                val y = yAt(vals[i])
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color = accent, style = Stroke(2.dp.toPx()))
            pts.forEachIndexed { i, _ ->
                drawCircle(color = accent, radius = 3.dp.toPx(), center = Offset(xAt(i), yAt(vals[i])))
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(pts.first().season ?: "", fontSize = 10.sp, color = colorOf(p.muted))
            Text(" → ", fontSize = 10.sp, color = colorOf(p.muted))
            Text(pts.last().season ?: "", fontSize = 10.sp, color = colorOf(p.muted))
            Text(
                "  ·  ${t("最高", "Peak")} ${euroLabel(vals.max().toLong())}  ·  ${t("原始欧元（不换算）", "raw EUR, no conversion")}",
                fontSize = 10.sp, color = colorOf(p.muted),
            )
        }
    }
}

@Composable
fun PlayerCareerSection(player: McExplorePlayer) {
    val s = AppStore.get()
    val p = s.themePalette()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val state by produceState<Pair<Boolean, McCareerPlayer?>>(initialValue = false to null, player.id) {
        value = withContext(Dispatchers.IO) {
            val f = UpstreamStats.careers(ctx.applicationContext)
            (f != null) to f?.players?.get(player.id)
        }
    }
    val loaded = state.first
    val cm = state.second

    ExtraSectionHead(t("生涯数据 · Transfermarkt 原始欧元", "Career · Transfermarkt raw EUR"))
    if (!loaded) {
        ExtraCard {
            Text(t("正在加载生涯数据…", "Loading career data…"), fontSize = 11.sp, color = colorOf(p.muted))
        }
        return
    }
    if (cm == null) {
        ExtraCard {
            Text(
                t("暂缺这名球员的生涯数据（上游仅收录 2084 名球员）。", "No career record for this player yet (upstream covers 2,084 players)."),
                fontSize = 11.sp, color = colorOf(p.muted),
            )
        }
        return
    }
    val clubs = UpstreamStats.careers(ctx.applicationContext)?.clubs ?: emptyMap()
    ExtraCard {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            CareerValueChart(cm)
            val seasons = cm.seasons ?: emptyList()
            if (seasons.isEmpty()) {
                Text(t("暂无赛季出场记录。", "No season appearance records."), fontSize = 11.sp, color = colorOf(p.muted))
            } else {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(t("赛季", "Season"), fontSize = 10.sp, color = colorOf(p.muted), modifier = Modifier.weight(0.9f))
                    Text(t("俱乐部", "Club"), fontSize = 10.sp, color = colorOf(p.muted), modifier = Modifier.weight(1.6f))
                    Text(t("出场", "Apps"), fontSize = 10.sp, color = colorOf(p.muted), modifier = Modifier.weight(0.55f))
                    Text(t("进", "G"), fontSize = 10.sp, color = colorOf(p.muted), modifier = Modifier.weight(0.45f))
                    Text(t("助", "A"), fontSize = 10.sp, color = colorOf(p.muted), modifier = Modifier.weight(0.45f))
                }
                seasons.forEach { row ->
                    val clubName = row.club_id?.let { clubs[it]?.name } ?: "—"
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(row.season ?: "—", fontSize = 11.sp, color = colorOf(p.ink), modifier = Modifier.weight(0.9f), maxLines = 1)
                        Text(clubName, fontSize = 11.sp, color = colorOf(p.inkSoft), modifier = Modifier.weight(1.6f), maxLines = 1)
                        Text("${row.apps ?: 0}", fontSize = 11.sp, color = colorOf(p.ink), modifier = Modifier.weight(0.55f))
                        Text("${row.goals ?: 0}", fontSize = 11.sp, color = colorOf(p.ink), modifier = Modifier.weight(0.45f))
                        Text("${row.assists ?: 0}", fontSize = 11.sp, color = colorOf(p.ink), modifier = Modifier.weight(0.45f))
                    }
                }
            }
            val careerTotals = cm.totals
            if (careerTotals != null) {
                Text(
                    t(
                        "生涯合计：${careerTotals.apps ?: 0} 场 · ${careerTotals.goals ?: 0} 球 · ${careerTotals.assists ?: 0} 助（联赛累计，不含杯赛）",
                        "Career totals: ${careerTotals.apps ?: 0} apps · ${careerTotals.goals ?: 0} goals · ${careerTotals.assists ?: 0} assists (league only)",
                    ),
                    fontSize = 10.sp, color = colorOf(p.muted),
                )
            }
            Text(
                t("来源：Transfermarkt player-scores Kaggle 快照（上游 2026-12-30 导入）；身价按赛季逐点展示，不插值。", "Source: Transfermarkt player-scores Kaggle snapshot (imported from upstream 2026-12-30); one point per season, no interpolation."),
                fontSize = 10.sp, color = colorOf(p.muted), lineHeight = 14.sp,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Player radar (RADAR6 from upstream radar_single.html / FBref)
// ---------------------------------------------------------------------------

private val OUTFIELD_AXES = listOf("finish", "create", "break", "defend", "discipline", "attendance")
private val OUTFIELD_LABELS_ZH = listOf("射门", "机会创造", "突破", "防守", "纪律", "出勤")
private val OUTFIELD_LABELS_EN = listOf("Finish", "Creation", "Break", "Defense", "Discipline", "Availability")

private val GK_LATEST_AXES = listOf("save_pct", "goal_control", "clean_sheet_pct", "saves_per90", "penalty_save_pct", "unbeaten_pct")
private val GK_LATEST_ZH = listOf("扑救率", "失球控制", "零封率", "每90扑救", "点球扑救率", "不败率")
private val GK_LATEST_EN = listOf("Save %", "Goal control", "Clean sheet %", "Saves/90", "Penalty save %", "Unbeaten %")

private val GK_ACTIONS_AXES = listOf("shot_stopping_volume", "goals_prevented", "aerial_command", "sweeping", "distribution", "error_control")
private val GK_ACTIONS_ZH = listOf("扑救量", "阻止进球", "高空控制", "出击", "出球", "失误控制")
private val GK_ACTIONS_EN = listOf("Shot stopping", "Goals prevented", "Aerial command", "Sweeping", "Distribution", "Error control")

private fun matchRadarPlayer(
    radar: McPlayerRadarFile?,
    rawName: String,
    displayName: String,
    clubName: String,
): McPlayerRadar? {
    val players = radar?.players ?: return null
    val keys = listOf(normName(rawName), normName(displayName)).filter { it.length >= 2 }.toSet()
    if (keys.isEmpty()) return null
    val cands = players.filter { normName(it.name ?: "") in keys || normName(it.shortName ?: "") in keys }
    if (cands.isEmpty()) return null
    if (cands.size == 1) return cands[0]
    val clubKey = normName(clubName)
    if (clubKey.isNotEmpty()) {
        cands.firstOrNull {
            normName(it.team?.name ?: "") == clubKey || normName(it.team?.nameZh ?: "") == clubKey
        }?.let { return it }
    }
    return cands[0]
}

@Composable
fun PlayerRadarSection(player: McExplorePlayer) {
    val s = AppStore.get()
    val p = s.themePalette()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val state by produceState<Pair<Boolean, McPlayerRadar?>>(initialValue = false to null, player.id) {
        value = withContext(Dispatchers.IO) {
            val f = UpstreamStats.radar(ctx.applicationContext)
            (f != null) to matchRadarPlayer(
                f, player.rawName, s.playerName(player.id, player.rawName), player.clubName,
            )
        }
    }
    val loaded = state.first
    val radarPlayer = state.second
    var gkLayer by remember(player.id) { mutableStateOf("latest") }

    ExtraSectionHead(t("球员雷达 · RADAR6", "Player radar · RADAR6"))
    if (!loaded) {
        ExtraCard { Text(t("正在加载雷达数据…", "Loading radar data…"), fontSize = 11.sp, color = colorOf(p.muted)) }
        return
    }
    if (radarPlayer == null) {
        ExtraCard {
            Text(
                t("暂缺这名球员的雷达数据（上游 RADAR6 仅覆盖五大联赛外场 + 门将，共 2376 人）。", "No radar data for this player (upstream RADAR6 covers 2,376 outfield/goalkeeper players in the top five leagues)."),
                fontSize = 11.sp, color = colorOf(p.muted),
            )
        }
        return
    }
    val isGk = radarPlayer?.isGoalkeeper == true
    if (!(radarPlayer?.radarEligible ?: false)) {
        ExtraCard {
            Text(
                t("该球员当前样本不足以计算雷达（分钟数不足或数据缺失）。", "Not enough minutes/data for a radar estimate yet."),
                fontSize = 11.sp, color = colorOf(p.muted),
            )
        }
        return
    }
    val labels: List<String>
    val vals: List<Double?>
    var layer: McRadarGkLayer? = null
    if (isGk) {
        layer = radarPlayer?.gkLayers?.get(gkLayer)
        val layerAxes = layer?.axes ?: emptyMap()
        labels = if (gkLayer == "actions") GK_ACTIONS_ZH else GK_LATEST_ZH
        vals = (if (gkLayer == "actions") GK_ACTIONS_AXES else GK_LATEST_AXES).map { layerAxes[it]?.percentile }
    } else {
        val ax = radarPlayer?.axes ?: emptyMap()
        labels = OUTFIELD_LABELS_ZH
        vals = OUTFIELD_AXES.map { ax[it]?.value }
    }
    ExtraCard {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (isGk) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    McChip(t("赛季基础", "Season basics"), active = gkLayer == "latest", compact = true) { gkLayer = "latest" }
                    McChip(t("动作细分", "Action detail"), active = gkLayer == "actions", compact = true) { gkLayer = "actions" }
                }
                layer?.let {
                    Text("${it.label ?: ""} · ${it.subtitle ?: ""}", fontSize = 10.sp, color = colorOf(p.muted), lineHeight = 14.sp)
                }
            }
            McRadarChart(values = vals)
            RadarLegend(labels, vals)
            if (!isGk) {
                radarPlayer?.radarMean?.let {
                    Text(t("六轴均值：P${formatPct(it)}", "Six-axis mean: P${formatPct(it)}"), fontSize = 11.sp, color = colorOf(p.accent))
                }
            }
            Text(
                t(
                    "来源：FBref 2026/27 累计（截至 2026-12-14，阶段样本，非赛季终评）；同位置百分位，越靠外越高。",
                    "Source: FBref 2026/27 to 2026-12-14 (partial-season sample); percentile within position, larger = higher.",
                ),
                fontSize = 10.sp, color = colorOf(p.muted), lineHeight = 14.sp,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Club radar (upstream club_radar.json / ESPN Core team stats)
// ---------------------------------------------------------------------------

private val CLUB_METRIC_KEYS = listOf("goals", "assists", "shots_pg", "shots_on_target_pg", "possession_pct", "fouls_pg")
private val CLUB_METRIC_ZH = listOf("总进球", "总助攻", "场均射门", "场均射正", "场均控球率", "场均犯规")
private val CLUB_METRIC_EN = listOf("Goals", "Assists", "Shots/g", "On target/g", "Possession %", "Fouls/g")

private fun clubMetricRaw(t: McClubRadarTeam, key: String): Double? {
    val v = t.values ?: return null
    return when (key) {
        "goals" -> v.goals
        "assists" -> v.assists
        "shots_pg" -> v.shots_pg
        "shots_on_target_pg" -> v.shots_on_target_pg
        "possession_pct" -> v.possession_pct
        "fouls_pg" -> v.fouls_pg
        else -> null
    }
}

@Composable
fun ClubRadarSection(clubId: String, clubName: String) {
    val s = AppStore.get()
    val p = s.themePalette()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val radar by produceState<Pair<Boolean, McClubRadarFile?>>(initialValue = false to null, clubId) {
        value = withContext(Dispatchers.IO) {
            val f = UpstreamStats.clubRadar(ctx.applicationContext)
            (f != null) to f
        }
    }
    val loaded = radar.first
    val file = radar.second
    var scope by remember(clubId) { mutableStateOf("league") }

    ExtraSectionHead(t("俱乐部雷达 · 六项画像", "Club radar · six metrics"))
    if (!loaded) {
        ExtraCard { Text(t("正在加载俱乐部雷达…", "Loading club radar…"), fontSize = 11.sp, color = colorOf(p.muted)) }
        return
    }
    if (file == null) {
        ExtraCard { Text(t("暂缺俱乐部雷达数据。", "No club radar data."), fontSize = 11.sp, color = colorOf(p.muted)) }
        return
    }
    val scopes: Map<String, McClubRadarScope> = file.scopes ?: emptyMap()
    val currentScope = scopes[scope] ?: scopes[file.default_scope ?: "league"]
    val teams = currentScope?.teams ?: file.teams ?: emptyMap()
    val mine = teams[clubId]
    if (mine == null) {
        ExtraCard {
            Text(t("该球队在此范围（${currentScope?.label ?: scope}）暂无雷达数据。", "No radar data for this club in this scope (${currentScope?.short_label ?: scope})."), fontSize = 11.sp, color = colorOf(p.muted))
        }
        return
    }
    // Percentile rank within the scope for each metric (higher = farther out; fouls not inverted, matching upstream).
    val pct: List<Double?> = CLUB_METRIC_KEYS.map { key ->
        val myV = clubMetricRaw(mine, key)
        if (myV == null) return@map null
        val others = teams.values.mapNotNull { clubMetricRaw(it, key) }
        if (others.isEmpty()) return@map null
        val below = others.count { it <= myV }
        val equal = others.count { it == myV }
        // midrank percentile
        ((below - equal / 2.0) / others.size * 100.0).coerceIn(0.0, 100.0)
    }
    ExtraCard {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for ((k, sc) in scopes) {
                    McChip(sc.short_label ?: sc.label ?: k, active = scope == k, compact = true) { scope = k }
                }
            }
            Text("${mine.name ?: clubName} · ${currentScope?.label ?: ""} · ${currentScope?.team_count ?: teams.size} ${t("队", "teams")}", fontSize = 11.sp, color = colorOf(p.muted))
            McRadarChart(values = pct)
            RadarLegend(CLUB_METRIC_ZH, pct)
            // raw values
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                CLUB_METRIC_KEYS.forEachIndexed { i, key ->
                    val raw = clubMetricRaw(mine, key)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(CLUB_METRIC_ZH[i], fontSize = 11.sp, color = colorOf(p.inkSoft), modifier = Modifier.weight(1f))
                        Text(
                            if (raw == null) t("暂缺", "n/a") else formatValue(raw) + (if (key == "possession_pct") "%" else ""),
                            fontSize = 11.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink),
                        )
                    }
                }
            }
            Text(
                t(
                    "每项在「${currentScope?.label ?: scope}」范围内做百分位归一化（越高越靠外；犯规越多也越靠外，并非防守好坏评价）。",
                    "Each metric is percentile-normalized within the scope; higher is farther out (more fouls also = farther out, not a quality verdict).",
                ),
                fontSize = 10.sp, color = colorOf(p.muted), lineHeight = 14.sp,
            )
            Text(
                t("来源：ESPN Core 球队赛季统计（上游 ${file.generated_local ?: ""} 生成）。", "Source: ESPN Core team season stats (upstream generated ${file.generated_local ?: ""})."),
                fontSize = 10.sp, color = colorOf(p.muted), lineHeight = 14.sp,
            )
        }
    }
}
