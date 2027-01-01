@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.fctools.matchdaysiu.ui

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.fctools.matchdaysiu.model.AppStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Normalizer
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Lazy, in-memory cache for upstream-imported stats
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
// Small shared building blocks
// ---------------------------------------------------------------------------

@Composable
private fun StatBox(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val s = AppStore.get()
    Box(modifier.clip(RoundedCornerShape(16.dp)).background(colorOf(s.themePalette().card))) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), content = content)
    }
}

@Composable
private fun PanelHead(title: String, badge: String = "", modifier: Modifier = Modifier) {
    val s = AppStore.get()
    val p = s.themePalette()
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink), modifier = Modifier.weight(1f))
        if (badge.isNotEmpty()) {
            Text(
                badge,
                fontSize = 11.sp, color = colorOf(p.muted),
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(colorOf(p.chip)).padding(horizontal = 7.dp, vertical = 3.dp),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun Footnote(text: String) {
    val s = AppStore.get()
    Text(text, fontSize = 11.sp, color = colorOf(s.themePalette().muted), lineHeight = 15.sp)
}

@Composable
private fun MetricTile(label: String, value: String, highlight: Boolean = false, modifier: Modifier = Modifier) {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).background(colorOf(p.cardSoft)).padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            value, fontSize = 15.sp, fontWeight = FontWeight.Bold,
            color = if (highlight) colorOf(p.accent) else colorOf(p.ink), maxLines = 1,
        )
        Text(label, fontSize = 11.sp, color = colorOf(p.muted), maxLines = 1)
    }
}

/** 3-per-row tile grid; items are (label, value, highlight). */
@Composable
private fun MetricGrid(items: List<Triple<String, String, Boolean>>) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (row in items.chunked(3)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { (label, value, hi) -> MetricTile(label, value, hi, Modifier.weight(1f)) }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun EmptyNote(text: String, sub: String = "") {
    val p = AppStore.get().themePalette()
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("—", fontSize = 22.sp, color = colorOf(p.muted))
        Text(text, fontSize = 12.sp, color = colorOf(p.inkSoft), modifier = Modifier.padding(top = 4.dp))
        if (sub.isNotEmpty()) {
            Text(sub, fontSize = 11.sp, color = colorOf(p.muted), modifier = Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
private fun StatsSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ShimmerBox(Modifier.fillMaxWidth().height(180.dp), RoundedCornerShape(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(3) {
                ShimmerBox(Modifier.weight(1f).height(42.dp), RoundedCornerShape(12.dp))
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Radar chart (Canvas, no third-party dependency)
// ---------------------------------------------------------------------------

@Composable
private fun RadarChart(values: List<Double?>, modifier: Modifier = Modifier) {
    val s = AppStore.get()
    val p = s.themePalette()
    val accent = colorOf(p.accent)
    val grid = colorOf(withAlpha(p.ink, 0.14))
    val n = values.size
    Canvas(modifier) {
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

        val path = Path()
        for (i in 0 until n) {
            val raw = values.getOrNull(i)
            val frac = ((raw ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f)
            val q = pt(i, frac)
            if (i == 0) path.moveTo(q.x, q.y) else path.lineTo(q.x, q.y)
        }
        path.close()
        drawPath(path, color = accent.copy(alpha = 0.20f))
        drawPath(path, color = accent, style = Stroke(2.dp.toPx()))
        for (i in 0 until n) {
            val raw = values.getOrNull(i) ?: continue
            val q = pt(i, (raw / 100.0).toFloat().coerceIn(0f, 1f))
            drawCircle(color = Color.White, radius = 4.dp.toPx(), center = q)
            drawCircle(color = accent, radius = 2.6.dp.toPx(), center = q)
        }
        drawCircle(color = accent.copy(alpha = 0.7f), radius = 2.dp.toPx(), center = Offset(cx, cy))
    }
}

@Composable
private fun RadarTileGrid(labels: List<String>, percentiles: List<Double?>) {
    val items = labels.mapIndexed { i, label ->
        val v = percentiles.getOrNull(i)
        Triple(label, if (v == null) "—" else "P${formatPct(v)}", v != null && v >= 80.0)
    }
    MetricGrid(items)
}

// ---------------------------------------------------------------------------
// Player stats: tabbed radar / career card (placed in Explore player detail)
// ---------------------------------------------------------------------------

private val OUTFIELD_AXES = listOf("finish", "create", "break", "defend", "discipline", "attendance")
private val OUTFIELD_LABELS_ZH = listOf("射门", "机会创造", "突破", "防守", "纪律", "出勤")

private val GK_LATEST_AXES = listOf("save_pct", "goal_control", "clean_sheet_pct", "saves_per90", "penalty_save_pct", "unbeaten_pct")
private val GK_LATEST_ZH = listOf("扑救率", "失球控制", "零封率", "每90扑救", "点球扑救率", "不败率")

private val GK_ACTIONS_AXES = listOf("shot_stopping_volume", "goals_prevented", "aerial_command", "sweeping", "distribution", "error_control")
private val GK_ACTIONS_ZH = listOf("扑救量", "阻止进球", "高空控制", "出击", "出球", "失误控制")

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
private fun RadarPanel(radarPlayer: McPlayerRadar?, gkLayer: String, onLayer: (String) -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    if (radarPlayer == null) {
        StatBox {
            EmptyNote(
                t("暂缺这名球员的雷达数据", "No radar data for this player"),
                t("RADAR6 覆盖五大联赛 2376 名球员（外场 + 门将）", "RADAR6 covers 2,376 top-five-league players"),
            )
        }
        return
    }
    if (!(radarPlayer.radarEligible ?: false)) {
        StatBox {
            EmptyNote(
                t("样本不足以计算雷达", "Not enough data for a radar estimate"),
                t("出场分钟不足或数据缺失", "Insufficient minutes or missing data"),
            )
        }
        return
    }
    val isGk = radarPlayer.isGoalkeeper == true
    var layer: McRadarGkLayer? = null
    val labels: List<String>
    val vals: List<Double?>
    if (isGk) {
        layer = radarPlayer.gkLayers?.get(gkLayer)
        val layerAxes = layer?.axes ?: emptyMap()
        labels = if (gkLayer == "actions") GK_ACTIONS_ZH else GK_LATEST_ZH
        vals = (if (gkLayer == "actions") GK_ACTIONS_AXES else GK_LATEST_AXES).map { layerAxes[it]?.percentile }
    } else {
        val ax = radarPlayer.axes ?: emptyMap()
        labels = OUTFIELD_LABELS_ZH
        vals = OUTFIELD_AXES.map { ax[it]?.value }
    }
    StatBox {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PanelHead(
                t("球员雷达 · RADAR6", "Player radar · RADAR6"),
                t("FBref 截至 12-14", "FBref to Dec 14"),
            )
            Footnote(
                t(
                    "匹配：${radarPlayer.name ?: ""} · ${radarPlayer.team?.nameZh ?: radarPlayer.team?.name ?: ""} · ${radarPlayer.leagueName ?: ""}",
                    "Matched: ${radarPlayer.name ?: ""} · ${radarPlayer.team?.name ?: radarPlayer.team?.nameZh ?: ""} · ${radarPlayer.leagueName ?: ""}",
                ),
            )
            if (isGk) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    McChip(t("赛季基础", "Season basics"), active = gkLayer == "latest", variant = "segment", compact = true) { onLayer("latest") }
                    McChip(t("动作细分", "Action detail"), active = gkLayer == "actions", variant = "segment", compact = true) { onLayer("actions") }
                }
                layer?.let {
                    Footnote("${it.label ?: ""} · ${it.subtitle ?: ""}")
                }
            }
            RadarChart(
                values = vals,
                modifier = Modifier.fillMaxWidth().height(216.dp).padding(horizontal = 6.dp),
            )
            RadarTileGrid(labels, vals)
            if (!isGk) {
                radarPlayer.radarMean?.let {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            t("六轴均值", "Six-axis mean"),
                            fontSize = 11.sp, color = colorOf(p.muted), modifier = Modifier.weight(1f),
                        )
                        Text("P${formatPct(it)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colorOf(p.accent))
                    }
                }
            }
            Footnote(
                t(
                    "同位置百分位，越靠外越高；2026/27 阶段样本（截至 2026-12-14），非赛季终评。",
                    "Percentile within position; larger = higher. Partial 2026/27 sample to 2026-12-14, not a final verdict.",
                ),
            )
        }
    }
}

@Composable
private fun CareerPanel(cm: McCareerPlayer?) {
    val s = AppStore.get()
    val p = s.themePalette()
    val ctx = LocalContext.current
    var selectedPoint by remember(cm) { mutableStateOf<Int?>(null) }
    if (cm == null) {
        StatBox {
            EmptyNote(
                t("暂缺这名球员的生涯数据", "No career data for this player"),
                t("上游生涯库收录 2084 名球员", "The upstream career database covers 2,084 players"),
            )
        }
        return
    }
    val clubs = UpstreamStats.careers(ctx.applicationContext)?.clubs ?: emptyMap()
    val values = (cm.values ?: emptyList()).filter { (it.value_eur ?: 0L) > 0L }
    val seasons = cm.seasons ?: emptyList()

    StatBox {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PanelHead(t("生涯身价 · 原始欧元", "Career value · raw EUR"), t("Transfermarkt", "Transfermarkt"))

            if (values.isNotEmpty()) {
                val last = values.last()
                val lastEur = last.value_eur ?: 0L
                val peakEur = values.maxOf { it.value_eur ?: 0L }
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Text(t("最新身价", "Latest value"), fontSize = 11.sp, color = colorOf(p.muted))
                        Text(euroLabel(lastEur), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = colorOf(p.accent))
                        Text(
                            "${last.season ?: ""}${if (last.date?.isNotEmpty() == true) " · ${last.date}" else ""}",
                            fontSize = 11.sp, color = colorOf(p.muted),
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(t("生涯峰值", "Peak"), fontSize = 11.sp, color = colorOf(p.muted))
                        Text(euroLabel(peakEur), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink))
                    }
                }
                CareerValueChart(values, selectedPoint) { selectedPoint = it }
                selectedPoint?.let { idx ->
                    val sv = values.getOrNull(idx)
                    if (sv != null) {
                        Text(
                            "${sv.season ?: ""} · ${sv.date ?: ""} · ${euroLabel(sv.value_eur ?: 0L)}${if (sv.club_name?.isNotEmpty() == true) " · ${sv.club_name}" else ""}",
                            fontSize = 11.sp, fontWeight = FontWeight.Medium, color = colorOf(p.accent),
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${values.first().season ?: ""} → ${values.last().season ?: ""}",
                        fontSize = 11.sp, color = colorOf(p.muted), modifier = Modifier.weight(1f),
                    )
                    Text(t("逐季一点 · 不插值", "One point per season · no interpolation"), fontSize = 11.sp, color = colorOf(p.muted))
                }
            } else {
                Footnote(t("暂无身价快照。", "No valuation snapshot."))
            }

            if (seasons.isNotEmpty()) {
                Text(t("赛季明细", "Season breakdown"), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(t("赛季", "Season"), fontSize = 11.sp, color = colorOf(p.muted), modifier = Modifier.weight(1.0f))
                    Text(t("俱乐部", "Club"), fontSize = 11.sp, color = colorOf(p.muted), modifier = Modifier.weight(1.9f))
                    Text(t("场", "A"), fontSize = 11.sp, color = colorOf(p.muted), modifier = Modifier.weight(0.5f))
                    Text(t("球", "G"), fontSize = 11.sp, color = colorOf(p.muted), modifier = Modifier.weight(0.5f))
                    Text(t("助", "As"), fontSize = 11.sp, color = colorOf(p.muted), modifier = Modifier.weight(0.5f))
                }
                seasons.forEach { row ->
                    val clubName = row.club_id?.let { clubs[it]?.name } ?: "—"
                    val isCurrent = row.current == true
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Row(Modifier.weight(1.0f), verticalAlignment = Alignment.CenterVertically) {
                            if (isCurrent) {
                                Box(Modifier.size(5.dp).clip(CircleShape).background(colorOf(p.accent)))
                                Spacer(Modifier.size(3.dp))
                            }
                            Text(
                                row.season ?: "—", fontSize = 11.sp,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                color = if (isCurrent) colorOf(p.accent) else colorOf(p.ink),
                                maxLines = 1,
                            )
                        }
                        Text(clubName, fontSize = 11.sp, color = colorOf(p.inkSoft), modifier = Modifier.weight(1.9f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${row.apps ?: 0}", fontSize = 11.sp, color = colorOf(p.ink), modifier = Modifier.weight(0.5f))
                        Text("${row.goals ?: 0}", fontSize = 11.sp, color = colorOf(p.ink), modifier = Modifier.weight(0.5f))
                        Text("${row.assists ?: 0}", fontSize = 11.sp, color = colorOf(p.ink), modifier = Modifier.weight(0.5f))
                    }
                }
            }

            cm.totals?.let { totals ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MetricTile(t("生涯出场", "Career apps"), "${totals.apps ?: 0}", modifier = Modifier.weight(1f))
                    MetricTile(t("生涯进球", "Career goals"), "${totals.goals ?: 0}", modifier = Modifier.weight(1f))
                    MetricTile(t("生涯助攻", "Career assists"), "${totals.assists ?: 0}", modifier = Modifier.weight(1f))
                }
            }
            Footnote(
                t(
                    "来源：Transfermarkt player-scores Kaggle 快照（上游 2026-12-30 导入）；身价与赛季出场为联赛口径，不换算人民币。",
                    "Source: Transfermarkt player-scores Kaggle snapshot (imported from upstream 2026-12-30); league-only stats, EUR not converted.",
                ),
            )
        }
    }
}

@Composable
private fun CareerValueChart(
    pts: List<com.fctools.matchdaysiu.data.McCareerValue>,
    selected: Int?,
    onSelect: (Int) -> Unit,
) {
    val s = AppStore.get()
    val p = s.themePalette()
    val accent = colorOf(p.accent)
    val grid = colorOf(withAlpha(p.ink, 0.12))
    val vals = pts.map { (it.value_eur ?: 0L).toDouble() }
    val minV = vals.min()
    val maxV = vals.max()
    Canvas(
        Modifier.fillMaxWidth().height(124.dp).pointerInput(pts) {
            detectTapGestures { off ->
                if (pts.isEmpty()) return@detectTapGestures
                val padL = 4.dp.toPx()
                val padR = 4.dp.toPx()
                val w = size.width - padL - padR
                if (w <= 0f) return@detectTapGestures
                val i = ((off.x - padL) / w * (pts.size - 1)).roundToInt().coerceIn(0, pts.size - 1)
                onSelect(i)
            }
        },
    ) {
        val padL = 4.dp.toPx()
        val padR = 4.dp.toPx()
        val padT = 12.dp.toPx()
        val padB = 10.dp.toPx()
        val w = size.width - padL - padR
        val h = size.height - padT - padB
        if (w <= 0f || h <= 0f) return@Canvas
        for (lvl in 0..2) {
            val y = padT + h * lvl / 2f
            drawLine(color = grid, start = Offset(padL, y), end = Offset(padL + w, y), strokeWidth = 1.dp.toPx())
        }
        val span = (maxV - minV).takeIf { it > 0 } ?: 1.0
        fun xAt(i: Int): Float = padL + w * (if (pts.size == 1) 0.5f else i.toFloat() / (pts.size - 1))
        fun yAt(v: Double): Float = padT + h * (1f - ((v - minV) / span).toFloat())
        val line = Path()
        val area = Path()
        for (i in pts.indices) {
            val x = xAt(i)
            val y = yAt(vals[i])
            if (i == 0) {
                line.moveTo(x, y)
                area.moveTo(x, padT + h)
                area.lineTo(x, y)
            } else {
                line.lineTo(x, y)
                area.lineTo(x, y)
            }
        }
        area.lineTo(xAt(pts.size - 1), padT + h)
        area.close()
        drawPath(area, brush = Brush.verticalGradient(listOf(accent.copy(alpha = 0.26f), accent.copy(alpha = 0f))))
        drawPath(line, color = accent, style = Stroke(2.dp.toPx()))
        for (i in pts.indices) {
            val c = Offset(xAt(i), yAt(vals[i]))
            if (selected == i) drawCircle(color = accent.copy(alpha = 0.22f), radius = 8.dp.toPx(), center = c)
            drawCircle(color = Color.White, radius = 3.4.dp.toPx(), center = c)
            drawCircle(color = accent, radius = 2.2.dp.toPx(), center = c)
        }
    }
}

/**
 * Player data panel in Explore detail: segmented tabs [雷达 | 生涯] to keep the
 * mobile scroll short instead of stacking two long sections.
 */
@Composable
fun PlayerStatsSection(player: McExplorePlayer) {
    val s = AppStore.get()
    val ctx = LocalContext.current
    val tab = s.playerStatsTab
    val gkLayer = s.playerStatsGkLayer
    val state by produceState<Triple<Boolean, McPlayerRadar?, McCareerPlayer?>>(
        initialValue = Triple(false, null, null), player.id,
    ) {
        value = withContext(Dispatchers.IO) {
            val rf = UpstreamStats.radar(ctx.applicationContext)
            val cf = UpstreamStats.careers(ctx.applicationContext)
            val display = s.playerName(player.id, player.rawName)
            Triple(
                rf != null || cf != null,
                matchRadarPlayer(rf, player.rawName, display, player.clubName),
                cf?.players?.get(player.id),
            )
        }
    }
    val loaded = state.first
    val radarPlayer = state.second
    val career = state.third

    Column(Modifier.fillMaxWidth().padding(top = 2.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            McChip(t("雷达", "Radar"), active = tab == "radar", variant = "segment", compact = true) { s.playerStatsTab = "radar" }
            McChip(t("生涯", "Career"), active = tab == "career", variant = "segment", compact = true) { s.playerStatsTab = "career" }
            Spacer(Modifier.weight(1f))
            Text(
                t("数据面板", "Stats panel"),
                fontSize = 11.sp, color = colorOf(s.themePalette().muted),
            )
        }
        if (!loaded) {
            StatBox { StatsSkeleton() }
        } else if (tab == "radar") {
            RadarPanel(radarPlayer, gkLayer) { s.playerStatsGkLayer = it }
        } else {
            CareerPanel(career)
        }
    }
}

// ---------------------------------------------------------------------------
// Club radar (upstream club_radar.json / ESPN Core team stats)
// ---------------------------------------------------------------------------

private val CLUB_METRIC_KEYS = listOf("goals", "assists", "shots_pg", "shots_on_target_pg", "possession_pct", "fouls_pg")
private val CLUB_METRIC_ZH = listOf("总进球", "总助攻", "场均射门", "场均射正", "控球率", "场均犯规")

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
    val ctx = LocalContext.current
    val radar by produceState<Pair<Boolean, McClubRadarFile?>>(initialValue = false to null, clubId) {
        value = withContext(Dispatchers.IO) {
            val f = UpstreamStats.clubRadar(ctx.applicationContext)
            (f != null) to f
        }
    }
    val loaded = radar.first
    val file = radar.second
    var scope by remember(clubId) { mutableStateOf("league") }

    StatBox {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PanelHead(t("俱乐部雷达 · 六项画像", "Club radar · six metrics"), t("ESPN Core", "ESPN Core"))
            if (!loaded) {
                StatsSkeleton()
            } else if (file == null) {
                EmptyNote(t("暂缺俱乐部雷达数据", "No club radar data"))
            } else {
                val scopes = file.scopes ?: emptyMap()
                val currentScope = scopes[scope] ?: scopes[file.default_scope ?: "league"]
                val teams = currentScope?.teams ?: file.teams ?: emptyMap()
                val mine = teams[clubId]

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    for ((k, sc) in scopes) {
                        val hasData = sc.teams?.containsKey(clubId) == true
                        McChip(
                            (sc.short_label ?: sc.label ?: k) + if (!hasData) " ·" else "",
                            active = scope == k, variant = "segment", compact = true,
                        ) { if (hasData) scope = k }
                    }
                }
                if (mine == null) {
                    EmptyNote(
                        t("该球队在「${currentScope?.label ?: scope}」暂无雷达数据", "No radar data in this scope"),
                        t("可切换其他范围查看", "Try another scope"),
                    )
                } else {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Logo(clubId, 36.dp)
                        Column(Modifier.weight(1f)) {
                            Text(mine.name ?: clubName, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${mine.league_name ?: ""}${if ((mine.rank ?: 0) > 0) " · ${t("第", "#")}${mine.rank}${t("名", "")}" else ""} · ${mine.gp ?: 0} ${t("场", "GP")}",
                                fontSize = 11.sp, color = colorOf(p.muted), maxLines = 1,
                            )
                        }
                        if ((mine.rank ?: 0) > 0) {
                            Text(
                                "#${mine.rank}",
                                fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colorOf(p.accent),
                                modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(colorOf(p.accentSoft)).padding(horizontal = 7.dp, vertical = 3.dp),
                            )
                        }
                    }

                    val pct: List<Double?> = CLUB_METRIC_KEYS.map { key ->
                        val myV = clubMetricRaw(mine, key)
                        if (myV == null) return@map null
                        val others = teams.values.mapNotNull { clubMetricRaw(it, key) }
                        if (others.isEmpty()) return@map null
                        val below = others.count { it <= myV }
                        val equal = others.count { it == myV }
                        ((below - equal / 2.0) / others.size * 100.0).coerceIn(0.0, 100.0)
                    }

                    RadarChart(
                        values = pct,
                        modifier = Modifier.fillMaxWidth().height(212.dp).padding(horizontal = 6.dp),
                    )
                    RadarTileGrid(CLUB_METRIC_ZH, pct)

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        CLUB_METRIC_KEYS.forEachIndexed { i, key ->
                            val raw = clubMetricRaw(mine, key)
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(CLUB_METRIC_ZH[i], fontSize = 11.sp, color = colorOf(p.muted), modifier = Modifier.weight(1f))
                                Text(
                                    if (raw == null) t("暂缺", "n/a") else formatValue(raw) + (if (key == "possession_pct") "%" else ""),
                                    fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                    Footnote(
                        t(
                            "截至 ${currentScope?.generated_local ?: file.generated_local ?: ""} · 在「${currentScope?.label ?: scope}」${currentScope?.team_count ?: teams.size} 队内百分位归一化；越靠外越高（犯规多也靠外，非防守评价）。",
                            "As of ${currentScope?.generated_local ?: file.generated_local ?: ""} · percentile within ${currentScope?.label ?: scope} (${currentScope?.team_count ?: teams.size} teams); larger = higher, more fouls = farther out (not a defensive verdict).",
                        ),
                    )
                }
            }
        }
    }
}
