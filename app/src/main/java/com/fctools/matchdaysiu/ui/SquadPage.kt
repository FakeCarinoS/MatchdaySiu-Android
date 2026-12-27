package com.fctools.matchdaysiu.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fctools.matchdaysiu.common.colorOf
import com.fctools.matchdaysiu.common.money
import com.fctools.matchdaysiu.common.posLabel
import com.fctools.matchdaysiu.common.t
import com.fctools.matchdaysiu.common.withAlpha
import com.fctools.matchdaysiu.data.McPlayer
import com.fctools.matchdaysiu.model.AppStore
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

private const val CARD_W = 214f
private const val CARD_H = 190f
private val EMPTY_PLAYER = McPlayer()

/** Squad page: formation pitch (common XI / last match XI), player popover card and bench. Mirrors `view/SquadPage.ets`. */
@Composable
fun SquadPage() {
    val s = AppStore.get()
    val p = s.themePalette()
    var tab by remember { mutableStateOf("common") }
    var pinnedId by remember { mutableStateOf("") }
    var pinnedBench by remember { mutableStateOf(false) }

    val squad = s.squad(s.homeId)
    val players: List<McPlayer> = if (tab == "last") (squad?.last_match?.starters ?: emptyList()) else (squad?.common_starters ?: emptyList())
    val subs: List<McPlayer> = squad?.last_match?.subs ?: emptyList()
    val formation = if (tab == "last") (squad?.last_match?.formation ?: "") else (squad?.common_formation ?: "")

    LaunchedEffect(s.homeId) {
        val ids = ArrayList<String>()
        for (group in listOfNotNull(squad?.common_starters, squad?.last_match?.starters, squad?.last_match?.subs)) {
            for (pl in group) {
                val pid = pl.photo_id ?: ""
                if (pid.isNotEmpty()) ids.add(pid)
            }
        }
        if (ids.isNotEmpty()) s.prefetchPhotos(ids) else s.loadPhotos()
    }
    LaunchedEffect(s.homeId) { pinnedId = ""; pinnedBench = false }

    fun clearPopover() {
        pinnedId = ""
        pinnedBench = false
    }

    fun togglePin(player: McPlayer, fromBench: Boolean) {
        val id = player.id ?: ""
        val same = pinnedId == id && pinnedBench == fromBench
        pinnedId = if (same) "" else id
        pinnedBench = if (pinnedId.isNotEmpty()) fromBench else false
    }

    val activeId = pinnedId
    val active: McPlayer? = if (activeId.isEmpty()) null else (players.firstOrNull { (it.id ?: "") == activeId } ?: subs.firstOrNull { (it.id ?: "") == activeId })
    val benchIndex = subs.indexOfFirst { (it.id ?: "") == pinnedId }
    val benchActive = pinnedId.isNotEmpty() && pinnedBench && benchIndex >= 0

    val scroll = rememberScrollState()
    LaunchedEffect(scroll) {
        snapshotFlow { scroll.isScrollInProgress }.distinctUntilChanged().collect { moving ->
            if (moving) {
                clearPopover()
                s.noteScrollStart()
            } else {
                s.noteScrollStop()
            }
        }
    }

    fun subLine(): String {
        if (squad == null) return ""
        if (tab == "last") {
            val meta = squad.last_match?.meta ?: return ""
            val day = (meta.date_cst ?: "").split(" ")[0]
            val venue = if (meta.is_home ?: false) t("主场", "home") else t("客场", "away")
            val subCount = subs.size
            return "$day · ${meta.comp_name ?: ""} · $venue · ${t("11 名首发 + ", "11 starters + ")}$subCount${t(" 名替补", " subs")}"
        }
        val matches = squad.common_matches ?: 0
        if (matches <= 0) return t("每个位置取本季出场分钟最多的一人", "One player per role, picked by season minutes")
        return t(
            "按本季 $matches 场已完赛（联赛 + 杯赛 + 欧冠）· 每个位置取该位置出场分钟最多的一人",
            "From $matches finished matches (league + cup + UCL) · one player per role by minutes",
        )
    }

    fun seasonOf(player: McPlayer): McPlayer {
        val sq = squad ?: return EMPTY_PLAYER
        val id = player.id ?: ""
        return (sq.common_starters ?: emptyList()).firstOrNull { (it.id ?: "") == id } ?: EMPTY_PLAYER
    }

    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val wide = maxWidth >= 720.dp
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scroll)
                .padding(
                    start = 16.dp, end = 16.dp,
                    top = (s.contentTop + 12).dp, bottom = (s.contentBottom + 12).dp,
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ClubHero()

            // Header card
            Column(
                modifier = Modifier.fillMaxWidth().cardSurface(s).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(t("主队阵容", "Squad & formation"), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
                    Text(formation, fontSize = 11.sp, color = colorOf(p.muted))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    McChip(t("常规首发", "Common XI"), active = tab == "common", variant = "segment") {
                        clearPopover()
                        tab = "common"
                    }
                    McChip(t("上一场首发", "Last match XI"), active = tab == "last", variant = "segment") {
                        clearPopover()
                        tab = "last"
                    }
                }
                Text(
                    subLine(),
                    fontSize = 10.sp, color = colorOf(p.muted), maxLines = 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Pitch + hint (+ bench on "last match"): stacked on phones, side-by-side on wide screens.
            if (wide) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                        PitchView(
                            players = players,
                            active = active,
                            activeOnPitch = active != null && !benchActive,
                            season = ::seasonOf,
                            onChip = { togglePin(it, false) },
                            onClear = { clearPopover() },
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SquadHint()
                        if (tab == "last" && subs.isNotEmpty()) {
                            BenchSection(
                                subs = subs,
                                active = active,
                                activeIndex = if (benchActive) benchIndex else -1,
                                season = ::seasonOf,
                                onChip = { togglePin(it, true) },
                            )
                        }
                    }
                }
            } else {
                PitchView(
                    players = players,
                    active = active,
                    activeOnPitch = active != null && !benchActive,
                    season = ::seasonOf,
                    onChip = { togglePin(it, false) },
                    onClear = { clearPopover() },
                )
                SquadHint()
                if (tab == "last" && subs.isNotEmpty()) {
                    BenchSection(
                        subs = subs,
                        active = active,
                        activeIndex = if (benchActive) benchIndex else -1,
                        season = ::seasonOf,
                        onChip = { togglePin(it, true) },
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SquadHint() {
    val p = AppStore.get().themePalette()
    Text(
        t(
            "点按球员圆圈：年龄 · 惯用脚 · 本季该位置分钟 · 出场/进球/助攻",
            "Tap a circle: age · foot · role minutes · apps/goals/assists",
        ),
        fontSize = 10.sp, color = colorOf(p.inkSoft), textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(colorOf(withAlpha("#04170F", 0.34)))
            .padding(horizontal = 12.dp, vertical = 5.dp),
    )
}

// ---------------------------------------------------------------------------
// Pitch
// ---------------------------------------------------------------------------

private fun anchorX(pitchW: Float, player: McPlayer): Float {
    val x = min(96f, max(4f, (player.x ?: 50.0).toFloat()))
    return pitchW * (20f + 6.8f * x) / 720f
}

private fun anchorY(pitchH: Float, player: McPlayer): Float {
    val y = min(94f, max(6f, (player.y ?: 50.0).toFloat()))
    return pitchH * (55f + 10.5f * y) / 1160f
}

private fun clampLeft(width: Float, value: Float): Float {
    val w = if (width > 0f) width else 328f
    val mx = max(8f, w - CARD_W - 8f)
    return min(mx, max(8f, value))
}

private fun clampTop(height: Float, value: Float): Float {
    val h = if (height > 0f) height else 528f
    val mx = max(8f, h - CARD_H - 8f)
    return min(mx, max(8f, value))
}

private fun bestPosition(players: List<McPlayer>, player: McPlayer, pitchW: Float, pitchH: Float): Pair<Float, Float> {
    val w = CARD_W
    val h = CARD_H
    val width = if (pitchW > 0f) pitchW else 328f
    val height = if (pitchH > 0f) pitchH else 528f
    val ax = anchorX(width, player)
    val ay = anchorY(height, player)
    val gap = 30f
    val selfId = player.id ?: ""
    val candidates = listOf(
        floatArrayOf(ax - w / 2f, ay - gap - h),
        floatArrayOf(ax - w / 2f, ay + gap),
        floatArrayOf(ax - gap - w, ay - h / 2f),
        floatArrayOf(ax + gap, ay - h / 2f),
    )
    var bestLeft = clampLeft(width, ax - w / 2f)
    var bestTop = clampTop(height, ay + gap)
    var bestScore = Int.MAX_VALUE
    var bestDistance = Float.MAX_VALUE
    for (c in candidates) {
        val rawLeft = c[0]
        val rawTop = c[1]
        val fits = rawLeft >= 6f && rawLeft + w <= width - 6f && rawTop >= 6f && rawTop + h <= height - 6f
        if (!fits) continue
        var score = 0
        val right = rawLeft + w
        val bottom = rawTop + h
        for (other in players) {
            if ((other.id ?: "") == selfId) continue
            val cx = anchorX(width, other)
            val cy = anchorY(height, other)
            val hitX = cx + 34f > rawLeft && cx - 34f < right
            val hitY = cy + 36f > rawTop && cy - 36f < bottom
            if (hitX && hitY) score += 1
        }
        val cx = rawLeft + w / 2f
        val cy = rawTop + h / 2f
        val distance = abs(cx - ax) + abs(cy - ay)
        if (score < bestScore || (score == bestScore && distance < bestDistance)) {
            bestLeft = rawLeft
            bestTop = rawTop
            bestScore = score
            bestDistance = distance
        }
    }
    if (bestScore == Int.MAX_VALUE) {
        val fallbackTop = if (ay > height * 0.5f) ay - gap - h else ay + gap
        bestLeft = clampLeft(width, ax - w / 2f)
        bestTop = clampTop(height, fallbackTop)
    }
    return Pair(bestLeft, bestTop)
}

@Composable
private fun PitchView(
    players: List<McPlayer>,
    active: McPlayer?,
    activeOnPitch: Boolean,
    season: (McPlayer) -> McPlayer,
    onChip: (McPlayer) -> Unit,
    onClear: () -> Unit,
) {
    val s = AppStore.get()
    val p = s.themePalette()
    val shape = RoundedCornerShape(16.dp)
    BoxWithConstraints(
        modifier = Modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .aspectRatio(720f / 1160f)
            .clip(shape)
            .border(1.dp, colorOf(s.edgeColor()), shape),
        contentAlignment = Alignment.TopStart,
    ) {
        val pw = maxWidth.value
        val ph = maxHeight.value
        val density = androidx.compose.ui.platform.LocalDensity.current

        Canvas(Modifier.fillMaxSize().clickableNoIndication(onClear)) {
            drawPitch()
        }
        if (s.theme == "night") {
            Box(Modifier.fillMaxSize().background(colorOf(withAlpha("#000000", 0.3))).clickableNoIndication(onClear))
        }

        for (player in players) {
            val xf = (20f + 6.8f * min(96f, max(4f, (player.x ?: 50.0).toFloat()))) / 720f
            val yf = (55f + 10.5f * min(94f, max(6f, (player.y ?: 50.0).toFloat()))) / 1160f
            with(density) {
                PlayerChip(
                    player = player,
                    modifier = Modifier
                        .offset(x = (pw * xf).dp - 32.dp, y = (ph * yf).dp - 28.dp)
                        .width(64.dp),
                    onTap = { onChip(player) },
                )
            }
        }

        if (active != null && activeOnPitch) {
            val pos = bestPosition(players, active, pw, ph)
            Box(
                Modifier
                    .offset(x = pos.first.dp, y = pos.second.dp)
                    .width(CARD_W.dp),
            ) {
                PlayerCard(player = active, season = season(active))
            }
        }
    }
}

@Composable
private fun PlayerChip(player: McPlayer, modifier: Modifier = Modifier, onTap: () -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(
        modifier = modifier.clickableNoIndication(onTap),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            val photoUrl = s.photoUrl(player.photo_id ?: "")
            if (photoUrl.isNotEmpty()) {
                PlayerPhoto(
                    id = player.photo_id ?: "",
                    name = player.name ?: "",
                    size = 38.dp,
                    borderColor = colorOf(withAlpha("#FFFFFF", 0.9)),
                )
            } else {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(colorOf(p.accent))
                        .border(2.dp, colorOf(withAlpha("#FFFFFF", 0.9)), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        s.playerShort(player.id ?: "", player.name ?: "").take(1),
                        fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.White, textAlign = TextAlign.Center,
                    )
                }
            }
            Text(
                player.jersey ?: "",
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                modifier = Modifier
                    .offset(x = 1.dp, y = 1.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(colorOf(withAlpha("#000000", 0.7)))
                    .padding(horizontal = 3.dp, vertical = 0.dp),
            )
        }
        Text(
            s.playerShort(player.id ?: "", player.name ?: ""),
            fontSize = 9.sp,
            color = colorOf(withAlpha("#FFFFFF", 0.96)),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .width(62.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(colorOf(withAlpha("#000000", 0.34)))
                .padding(horizontal = 4.dp, vertical = 1.dp),
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPitch() {
    val sx = size.width / 720f
    val sy = size.height / 1160f
    fun X(v: Float) = v * sx
    fun Y(v: Float) = v * sy

    // Outside grass
    drawRect(color = Color(0xFF17563A))
    // Turf
    val r = CornerRadius(6f * sx, 6f * sy)
    drawRoundRect(
        brush = Brush.verticalGradient(
            0f to Color(0xFF23734B), 0.5f to Color(0xFF1D6541), 1f to Color(0xFF18583A),
            startY = Y(55f), endY = Y(1105f),
        ),
        topLeft = Offset(X(20f), Y(55f)),
        size = Size(X(680f), Y(1050f)),
        cornerRadius = r,
    )
    // Mowing stripes
    val clip = Path().apply {
        addRoundRect(RoundRect(Rect(Offset(X(20f), Y(55f)), Size(X(680f), Y(1050f))), r))
    }
    clipPath(clip) {
        val stripe = Color.White.copy(alpha = 0.0175f)
        for (yy in listOf(55f, 265f, 475f, 685f, 895f)) {
            drawRect(color = stripe, topLeft = Offset(X(20f), Y(yy)), size = Size(X(680f), Y(105f)))
        }
    }

    val line = Color.White.copy(alpha = 0.82f)
    val sw = 3f * sx
    val stroke = Stroke(width = sw)
    // Boundary + halfway line
    drawRoundRect(color = line, topLeft = Offset(X(20f), Y(55f)), size = Size(X(680f), Y(1050f)), cornerRadius = r, style = stroke)
    drawLine(line, Offset(X(20f), Y(580f)), Offset(X(700f), Y(580f)), strokeWidth = sw)
    // Centre circle + spot
    drawCircle(line, radius = 91.5f * sx, center = Offset(X(360f), Y(580f)), style = stroke)
    drawCircle(line, radius = 5f * sx, center = Offset(X(360f), Y(580f)))
    // Top penalty area / goal area / spot / arc
    drawRect(line, Offset(X(158.4f), Y(55f)), Size(X(403.2f), Y(165f)), style = stroke)
    drawRect(line, Offset(X(268.4f), Y(55f)), Size(X(183.2f), Y(55f)), style = stroke)
    drawCircle(line, radius = 5f * sx, center = Offset(X(360f), Y(165f)))
    drawArc(line, startAngle = 36.95f, sweepAngle = 106.1f, useCenter = false, topLeft = Offset(X(360f - 91.5f), Y(165f - 91.5f)), size = Size(183f * sx, 183f * sy), style = stroke)
    // Bottom penalty area / goal area / spot / arc
    drawRect(line, Offset(X(158.4f), Y(940f)), Size(X(403.2f), Y(165f)), style = stroke)
    drawRect(line, Offset(X(268.4f), Y(1050f)), Size(X(183.2f), Y(55f)), style = stroke)
    drawCircle(line, radius = 5f * sx, center = Offset(X(360f), Y(995f)))
    drawArc(line, startAngle = 216.95f, sweepAngle = 106.1f, useCenter = false, topLeft = Offset(X(360f - 91.5f), Y(995f - 91.5f)), size = Size(183f * sx, 183f * sy), style = stroke)
    // Corner arcs
    drawArc(line, 0f, 90f, false, Offset(X(20f), Y(55f)), Size(10f * sx, 10f * sy), style = stroke)
    drawArc(line, 90f, 90f, false, Offset(X(690f), Y(55f)), Size(10f * sx, 10f * sy), style = stroke)
    drawArc(line, 270f, 90f, false, Offset(X(20f), Y(1095f)), Size(10f * sx, 10f * sy), style = stroke)
    drawArc(line, 180f, 90f, false, Offset(X(690f), Y(1095f)), Size(10f * sx, 10f * sy), style = stroke)
    // Goals
    val net = Brush.verticalGradient(
        0f to Color.White.copy(alpha = 0.28f), 1f to Color.White.copy(alpha = 0.10f),
        startY = Y(35f), endY = Y(55f),
    )
    drawRect(net, Offset(X(323.4f), Y(35f)), Size(X(73.2f), Y(20f)))
    drawRect(Color.White.copy(alpha = 0.85f), Offset(X(323.4f), Y(35f)), Size(X(73.2f), Y(20f)), style = stroke)
    val net2 = Brush.verticalGradient(
        0f to Color.White.copy(alpha = 0.28f), 1f to Color.White.copy(alpha = 0.10f),
        startY = Y(1105f), endY = Y(1125f),
    )
    drawRect(net2, Offset(X(323.4f), Y(1105f)), Size(X(73.2f), Y(20f)))
    drawRect(Color.White.copy(alpha = 0.85f), Offset(X(323.4f), Y(1105f)), Size(X(73.2f), Y(20f)), style = stroke)
}

// ---------------------------------------------------------------------------
// Bench
// ---------------------------------------------------------------------------

@Composable
private fun BenchSection(
    subs: List<McPlayer>,
    active: McPlayer?,
    activeIndex: Int,
    season: (McPlayer) -> McPlayer,
    onChip: (McPlayer) -> Unit,
) {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(
        modifier = Modifier.fillMaxWidth().cardSurface(s).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${t("替补席", "Bench")} · ${subs.size} ${t("人", "players")}",
                fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink),
            )
            Spacer(Modifier.weight(1f))
            Text(t("↑ 本场替补登场", "↑ came on"), fontSize = 9.sp, color = colorOf(p.muted))
        }
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopStart) {
            val bw = maxWidth.value
            val cols = if (bw >= 380f) 5 else 4
            val rows = subs.chunked(cols)
            val bh = rows.size * 62f
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                for (row in rows) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                        for (player in row) {
                            BenchChip(player, Modifier.weight(1f), onTap = { onChip(player) })
                        }
                        for (i in row.size until cols) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            if (active != null && activeIndex >= 0) {
                val cell = bw / cols
                val colIdx = activeIndex % cols
                val centerX = colIdx * cell + cell / 2f
                val maxLeft = max(6f, bw - CARD_W - 6f)
                val left = min(maxLeft, max(6f, centerX - CARD_W / 2f))
                val rowIdx = activeIndex / cols
                val topOfRow = rowIdx * 74f
                val bottomOfRow = topOfRow + 74f
                val below = bottomOfRow + 6f
                val above = topOfRow - CARD_H - 6f
                val top = if (below + CARD_H <= bh) below else if (above >= 0f) above else max(0f, bh - CARD_H - 4f)
                Box(
                    Modifier
                        .offset(x = left.dp, y = top.dp)
                        .width(CARD_W.dp),
                ) {
                    PlayerCard(player = active, season = season(active))
                }
            }
        }
    }
}

@Composable
private fun BenchChip(player: McPlayer, modifier: Modifier = Modifier, onTap: () -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(
        modifier = modifier.clickableNoIndication(onTap).padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colorOf(p.accent))
                    .border(2.dp, colorOf(withAlpha("#FFFFFF", 0.9)), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    player.jersey ?: "",
                    fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center,
                )
            }
            if (player.came_on ?: false) {
                Box(
                    Modifier
                        .offset(x = 1.dp, y = 1.dp)
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(colorOf("#1C674D")),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("↑", fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center)
                }
            }
        }
        Text(
            s.playerShort(player.id ?: "", player.name ?: ""),
            fontSize = 9.5.sp, color = colorOf(p.ink), maxLines = 1, overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center, modifier = Modifier.width(66.dp),
        )
    }
}

// ---------------------------------------------------------------------------
// Player card (mirrors `view/PlayerCard.ets`)
// ---------------------------------------------------------------------------

@Composable
fun PlayerCard(player: McPlayer, season: McPlayer) {
    val s = AppStore.get()
    val p = s.themePalette()
    val shape = RoundedCornerShape(14.dp)
    val source = if (player.slot_minutes != null) player else season

    fun positionLabel(): String {
        val slot = source.slot_name ?: ""
        if (slot.isNotEmpty()) return slot
        return posLabel(player.position_name ?: "")
    }

    fun footLabel(): String = when (player.foot) {
        "left" -> t("左脚", "Left")
        "right" -> t("右脚", "Right")
        else -> t("待补充", "n/a")
    }

    val hasSlot = !(source.slot_name ?: "").isEmpty() && source.slot_minutes != null
    val minutesText: String = source.slot_minutes?.let { minutes ->
        val prefix = if (source.slot_minutes_est ?: false) "≈" else ""
        "$prefix${"%,d".format(minutes)} ${t("分钟", "min")}"
    } ?: ""
    val starts = source.slot_starts ?: source.starts ?: player.starts ?: 0
    val isEstimated = source.slot_minutes_est ?: false
    val value = s.playerValue(player.id ?: "")
    val valueText = if (value > 0) money(value) else ""
    val card = s.cardOf(player.id ?: "")
    val hasCards = card != null
    val yellow = card?.yellow ?: 0
    val red = card?.red ?: 0
    val id = player.id ?: ""
    var nameOpen by remember { mutableStateOf(false) }
    if (nameOpen) PlayerRenameDialog(player = player, onDismiss = { nameOpen = false })

    Column(
        modifier = Modifier
            .width(CARD_W.dp)
            .shadow(8.dp, shape)
            .clip(shape)
            .background(colorOf(s.surfaceStrong()), shape)
            .border(1.dp, colorOf(s.edgeColor()), shape)
            .padding(start = 11.dp, end = 11.dp, top = 9.dp, bottom = 8.dp),
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "${positionLabel()} · ${footLabel()}",
                    fontSize = 8.5.sp, color = colorOf(p.muted), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        s.playerName(id, player.name ?: ""),
                        fontSize = 15.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        t("改叫法", "Rename"),
                        fontSize = 9.sp, color = colorOf(p.accent),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colorOf(p.accentSoft))
                            .clickable { nameOpen = true }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
            }
            Text(
                "#${player.jersey ?: "—"}",
                fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(colorOf(p.accent))
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            )
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colorOf(p.line)))

        // Age + foot pills
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("${player.age ?: "—"} ${t("岁", "yrs")}", fontSize = 10.sp, color = colorOf(p.inkSoft))
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                FootPill(t("左脚", "L"), player.foot == "left")
                FootPill(t("右脚", "R"), player.foot == "right")
            }
        }

        if (valueText.isNotEmpty() || hasCards) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (valueText.isNotEmpty()) {
                    Text(valueText, fontSize = 10.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink))
                    Text(t("身价", "value"), fontSize = 8.5.sp, color = colorOf(p.muted))
                }
                Spacer(Modifier.weight(1f))
                if (hasCards) {
                    Text(
                        "$yellow",
                        fontSize = 9.sp, fontWeight = FontWeight.Medium,
                        color = colorOf(if (yellow > 0) "#3B3020" else p.muted),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colorOf(if (yellow > 0) "#F3C445" else s.surfaceSoft()))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                    Text(t("黄", "Y"), fontSize = 8.5.sp, color = colorOf(p.muted))
                    Text(
                        "$red",
                        fontSize = 9.sp, fontWeight = FontWeight.Medium, color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colorOf(if (red > 0) "#CF3D3D" else withAlpha("#000000", 0.18)))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                    Text(t("红", "R"), fontSize = 8.5.sp, color = colorOf(p.muted))
                }
            }
        }

        if (hasSlot) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(colorOf(s.surfaceSoft()))
                    .border(1.dp, colorOf(p.line), RoundedCornerShape(9.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(t("本季该位置", "Season role"), fontSize = 9.sp, color = colorOf(p.muted))
                Spacer(Modifier.weight(1f))
                Text(minutesText, fontSize = 9.5.sp, fontWeight = FontWeight.Medium, color = colorOf(p.accent), maxLines = 1)
                Text("/ $starts ${t("次首发", "starts")}", fontSize = 9.sp, color = colorOf(p.inkSoft), maxLines = 1)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            StatCell("${player.appearances ?: 0}", t("出场", "Apps"))
            StatCell("${player.goals ?: 0}", t("进球", "Goals"))
            StatCell("${player.assists ?: 0}", t("助攻", "Assists"))
        }

        Text(
            if (isEstimated) t("赛季累计 · 联赛 + 杯赛 + 欧冠 · ≈ 按出场估算", "Season totals · league + cup + UCL · ≈ estimated")
            else t("赛季累计 · 联赛 + 杯赛 + 欧冠", "Season totals · league + cup + UCL"),
            fontSize = 8.5.sp, color = colorOf(p.muted), textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 7.dp),
        )
    }
}

@Composable
private fun FootPill(label: String, active: Boolean) {
    val s = AppStore.get()
    val p = s.themePalette()
    val shape = RoundedCornerShape(8.dp)
    Text(
        label,
        fontSize = 9.sp,
        color = if (active) Color.White else colorOf(p.muted),
        modifier = Modifier
            .clip(shape)
            .background(colorOf(if (active) p.accent else s.surfaceSoft()))
            .border(1.dp, colorOf(if (active) p.accent else p.line), shape)
            .padding(horizontal = 7.dp, vertical = 3.dp),
    )
}

@Composable
private fun RowScope.StatCell(value: String, label: String) {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(
        modifier = Modifier
            .weight(1f)
            .padding(top = 7.dp, bottom = 6.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colorOf(s.surfaceSoft())),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
        Text(label, fontSize = 9.sp, color = colorOf(p.muted))
    }
}
