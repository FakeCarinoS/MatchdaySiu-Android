package com.fctools.matchdaysiu.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fctools.matchdaysiu.LoadingOrError
import com.fctools.matchdaysiu.common.blobSecond
import com.fctools.matchdaysiu.common.blobThird
import com.fctools.matchdaysiu.common.AppInfo
import com.fctools.matchdaysiu.common.colorOf
import com.fctools.matchdaysiu.common.compLabel
import com.fctools.matchdaysiu.common.t
import com.fctools.matchdaysiu.common.withAlpha
import com.fctools.matchdaysiu.model.AppStore
import com.fctools.matchdaysiu.model.MODULES
import com.fctools.matchdaysiu.common.moduleLabel
import com.fctools.matchdaysiu.common.moduleShort
import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

fun isRail(layout: String): Boolean = layout != "compact"

fun isExpanded(layout: String): Boolean = layout == "expanded"

private fun frostedOn(s: AppStore): Boolean = s.frosted && s.glass > 0

/** Root shell: background layer, loading gate, rail/dock navigation, page host and team picker sheet. Mirrors `pages/Index.ets`. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchdayRoot() {
    val s = AppStore.get()
    val p = s.themePalette()
    val context = LocalContext.current
    val rail = s.useRail()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    Box(Modifier.fillMaxSize().background(colorOf(p.bg))) {
        BackgroundLayer()

        if (!s.ready) {
            LoadingOrError(s) { s.init(context.applicationContext) }
        } else if (rail) {
            Row(Modifier.fillMaxSize()) {
                SideRail()
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                    ContentArea()
                }
            }
        } else {
            Box(Modifier.fillMaxSize()) {
                ContentArea()
            }
        }

        if (s.ready) {
            StatusScrim()
            BottomScrim()
        }

        if (s.ready && !rail && !s.newsReaderOpen) {
            FloatingDock()
        }
    }

    if (s.teamPicker) {
        ModalBottomSheet(
            onDismissRequest = { s.teamPicker = false },
            sheetState = sheetState,
            containerColor = colorOf(p.bg),
            contentColor = colorOf(p.ink),
            dragHandle = { BottomSheetDefaults.DragHandle(color = colorOf(p.muted)) },
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
                    TeamPickerContent(onClose = { s.teamPicker = false })
                }
            }
        }
    }

    // Browser share (ACTION_SEND) -> pick the match this live-stream link belongs to.
    if (s.ready && s.pendingStreamUrl.isNotEmpty()) {
        StreamImportSheet()
    }

    // Full-screen in-app live stream player (drawn last so it covers every page/sheet).
    if (s.playingStreamUrl.isNotEmpty()) {
        StreamPlayerOverlay()
    }

    // Follow/favourite success confetti (03).
    if (s.celebration > 0) ConfettiOverlay(s.celebration)
}

// ---------------------------------------------------------------------------
// Background
// ---------------------------------------------------------------------------

@Composable
private fun BackgroundLayer() {
    val s = AppStore.get()
    val p = s.themePalette()
    val uri = s.bgUri

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = maxWidth
        if (uri.isNotEmpty()) {
            val bmp = rememberFileBitmap(uri)
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Box(Modifier.fillMaxSize().background(colorOf(p.bg)))
            }
            if (frostedOn(s)) {
                val veil = s.bgVeil()
                if (veil > 0.0) {
                    Box(Modifier.fillMaxSize().background(colorOf(withAlpha(p.bg, veil))))
                }
            }
        } else {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0f to colorOf(withAlpha(p.heroBg, 0.2)),
                        0.5f to colorOf(p.bg),
                        1f to colorOf(p.bg),
                    )
                )
            )
        }

        if (frostedOn(s) && (uri.isEmpty() || s.glow)) {
            AmbientBlob(p.accent, 520.dp, width * -0.18f, (-150).dp, blobAlpha(0.42, 0.14))
            AmbientBlob(blobSecond(s.theme, s.wallAccent), 460.dp, width * 0.52f, 380.dp, blobAlpha(0.34, 0.10))
            AmbientBlob(blobThird(s.theme), 420.dp, width * -0.12f, 760.dp, blobAlpha(0.30, 0.08))
            AmbientBlob(p.accent, 380.dp, width * 0.58f, 1240.dp, blobAlpha(0.26, 0.07))
        }
    }
}

private fun blobAlpha(gain: Double, base: Double): Double {
    val s = AppStore.get()
    val dim = if (s.bgUri.isNotEmpty()) 0.45 else 1.0
    return (gain * s.strengthRatio() + base) * dim
}

@Composable
private fun AmbientBlob(color: String, size: Dp, x: Dp, y: Dp, opacity: Double) {
    val c = colorOf(color)
    val brush = remember(color, opacity) {
        Brush.radialGradient(
            0f to c.copy(alpha = opacity.toFloat().coerceIn(0f, 1f)),
            0.55f to c.copy(alpha = (opacity * 0.55).toFloat().coerceIn(0f, 1f)),
            1f to c.copy(alpha = 0f),
        )
    }
    Box(
        Modifier
            .offset(x = x, y = y)
            .size(size)
            .clip(CircleShape)
            .background(brush)
    )
}

@Composable
private fun StatusScrim() {
    val s = AppStore.get()
    val p = s.themePalette()
    val bg = colorOf(p.bg)
    Box(
        Modifier
            .fillMaxWidth()
            .height((s.contentTop + 26).dp)
            .background(
                Brush.verticalGradient(
                    0f to bg.copy(alpha = 1f),
                    0.58f to bg.copy(alpha = 0.96f),
                    0.82f to bg.copy(alpha = 0.55f),
                    1f to bg.copy(alpha = 0f),
                )
            )
    )
}

@Composable
private fun BottomScrim() {
    val s = AppStore.get()
    val p = s.themePalette()
    val bg = colorOf(p.bg)
    val insetBottom = if (s.contentBottom > 92) s.contentBottom - 92 else 0
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Box(
            Modifier
                .fillMaxWidth()
                .height((insetBottom + 116).dp)
                .background(
                    Brush.verticalGradient(
                        0f to bg.copy(alpha = 0f),
                        0.3f to bg.copy(alpha = 0.52f),
                        0.7f to bg.copy(alpha = 0.92f),
                        1f to bg.copy(alpha = 1f),
                    )
                )
        )
    }
}

// ---------------------------------------------------------------------------
// Navigation: rail + floating dock
// ---------------------------------------------------------------------------

@Composable
private fun SideRail() {
    val s = AppStore.get()
    val p = s.themePalette()
    val expanded = isExpanded(s.layout)
    val insetTop = if (s.contentTop > 6) s.contentTop - 6 else 0
    val railWidth by animateDpAsState(if (expanded) 196.dp else 76.dp, label = "railW")
    Column(
        modifier = Modifier
            .width(railWidth)
            .fillMaxHeight()
            .background(colorOf(withAlpha(p.navBg, if (frostedOn(s)) 0.8 else 0.96)))
            .padding(
                start = if (expanded) 10.dp else 8.dp,
                end = if (expanded) 10.dp else 8.dp,
                top = (10 + insetTop).dp,
            ),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (expanded) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colorOf(withAlpha(p.heroBg, if (frostedOn(s)) 0.84 else 1.0)))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Logo(s.homeId, 38.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        s.homeLabel(),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorOf(p.heroInk),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        if (s.homeId.isEmpty()) t("选择主队", "Choose a team") else "${compLabel(s.leagueOfHome())} · ${t("第", "Rank ")}${s.homeTeam()?.rank ?: 0}",
                        fontSize = 11.sp,
                        color = colorOf(withAlpha(p.heroInk, 0.75)),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Logo(s.homeId, 34.dp, Modifier.padding(vertical = 6.dp))
            }
        }

        for (key in MODULES) {
            RailItem(key, expanded)
        }
        Spacer(Modifier.weight(1f))
        if (expanded) {
            Text(
                "v${AppInfo.APP_VERSION}-android",
                fontSize = 11.sp,
                color = colorOf(p.muted),
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
    }
}

@Composable
private fun RailItem(key: String, full: Boolean) {
    val s = AppStore.get()
    val p = s.themePalette()
    val selected = s.module == key
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) colorOf(p.accent) else Color.Transparent)
            .clickable { if (s.module != key) s.module = key }
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (full) Arrangement.spacedBy(10.dp) else Arrangement.Center,
    ) {
        Text(
            moduleShort(key),
            fontSize = 11.sp,
            color = if (selected) Color.White else colorOf(p.inkSoft),
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.width(if (full) 30.dp else 44.dp),
        )
        if (full) {
            Text(
                moduleLabel(key),
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                color = if (selected) Color.White else colorOf(p.ink),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (key == "news") {
                val unread = s.unreadCount()
                if (unread > 0) {
                    Text(
                        "$unread",
                        fontSize = 11.sp,
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colorOf(p.accent))
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                    )
                }
            }
        }
    }
}

/**
 * Floating navigation host. Mirrors harmony `FloatingDock.ets` dock modes:
 *  - smart: full dock; scrolling collapses it into an orb, tapping the orb restores the dock
 *  - orb:   only a floating orb; tapping fans out the other sections as an arc of bubbles
 *  - dock:  the complete dock stays visible at all times
 */
@Composable
private fun FloatingDock() {
    val s = AppStore.get()
    val p = s.themePalette()
    val items = s.dockList()
    val bottomPad = if (s.contentBottom > 92) (s.contentBottom - 98).dp else 6.dp
    // After a module switch, keep the dock open through the scroll that may still be settling.
    LaunchedEffect(s.module) {
        if (s.dockMode == "smart" && !s.dockCollapsed) s.guardDock()
    }
    Box(Modifier.fillMaxSize()) {
        when (s.dockMode) {
            "orb" -> OrbNav(items, s, p, bottomPad)
            "smart" -> if (s.dockCollapsed) {
                OrbNav(items, s, p, bottomPad, smartRestore = true)
            } else {
                DockCapsule(s, p, items, Modifier.align(Alignment.BottomCenter).padding(bottom = bottomPad))
            }
            else -> DockCapsule(s, p, items, Modifier.align(Alignment.BottomCenter).padding(bottom = bottomPad))
        }
    }
}

@Composable
private fun DockCapsule(s: AppStore, p: com.fctools.matchdaysiu.common.McPalette, items: List<String>, modifier: Modifier = Modifier) {
    val dockWidth = 58 * items.size + 16
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .width(dockWidth.dp)
            .height(62.dp)
            .clip(RoundedCornerShape(31.dp))
            .background(colorOf(withAlpha(p.card, if (frostedOn(s)) 0.8 else 0.96)))
            .border(1.dp, colorOf(s.edgeColor()), RoundedCornerShape(31.dp))
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        for (key in items) {
            val selected = s.module == key
            Column(
                modifier = Modifier
                    .width(58.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (selected) colorOf(withAlpha(p.accent, 0.6)) else Color.Transparent)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (s.dockMode == "smart") s.guardDock()
                        if (s.module != key) s.module = key
                    },
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = moduleIcon(key, selected),
                    contentDescription = moduleLabel(key),
                    tint = if (selected) Color.White else colorOf(p.inkSoft),
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    moduleShort(key),
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) Color.White else colorOf(p.inkSoft),
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun OrbButton(
    s: AppStore,
    p: com.fctools.matchdaysiu.common.McPalette,
    open: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(colorOf(withAlpha(p.card, if (frostedOn(s)) 0.9 else 0.98)))
            .border(1.2.dp, colorOf(withAlpha(p.accent, if (open) 0.72 else 0.42)), CircleShape)
            .clickableNoIndication(onTap),
        contentAlignment = Alignment.Center,
    ) {
        if (open) {
            Text("×", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = colorOf(p.accent))
        } else {
            Icon(
                imageVector = moduleIcon(s.module, true),
                contentDescription = if (s.dockMode == "smart") t("恢复底部导航", "Restore dock") else t("展开导航", "Open navigation"),
                tint = colorOf(p.accent),
                modifier = Modifier.size(23.dp),
            )
        }
    }
}

@Composable
private fun OrbNav(
    items: List<String>,
    s: AppStore,
    p: com.fctools.matchdaysiu.common.McPalette,
    bottomPad: Dp,
    smartRestore: Boolean = false,
) {
    var open by remember { mutableStateOf(false) }
    var orbX by remember { mutableStateOf<Float?>(null) }
    var orbY by remember { mutableStateOf<Float?>(null) }
    var dragging by remember { mutableStateOf(false) }
    var lastDragEnd by remember { mutableStateOf(0L) }
    var flingTarget by remember { mutableStateOf<Offset?>(null) }
    val haptic = LocalHapticFeedback.current
    val satellites = items.filter { it != s.module }
    LaunchedEffect(s.dockMode) {
        open = false
        orbX = null
        orbY = null
        dragging = false
        flingTarget = null
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val w = with(density) { maxWidth.toPx() }
        val h = with(density) { maxHeight.toPx() }
        val minX = with(density) { 34.dp.toPx() }
        val maxX = (w - minX).coerceAtLeast(minX)
        val minY = with(density) { (s.contentTop + 48).dp.toPx() }
        val maxY = (h - with(density) { (s.contentBottom + 48).dp.toPx() }).coerceAtLeast(minY)
        val defX = w - with(density) { 40.dp.toPx() }
        val defY = h - with(density) { (bottomPad + 32.dp).toPx() }
        val half = with(density) { 26.dp.toPx() }
        fun clampX(v: Float) = v.coerceIn(minX, maxX)
        fun clampY(v: Float) = v.coerceIn(minY, maxY)
        val cx = clampX(orbX ?: defX)
        val cy = clampY(orbY ?: defY)
        val onRight = cx >= w / 2f
        val topHalf = cy < h * 0.46f

        LaunchedEffect(flingTarget) {
            val target = flingTarget ?: return@LaunchedEffect
            val startX = orbX ?: defX
            val startY = orbY ?: defY
            animate(0f, 1f, animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = 0.72f)) { value, _ ->
                orbX = startX + (target.x - startX) * value
                orbY = startY + (target.y - startY) * value
            }
            orbX = target.x
            orbY = target.y
            flingTarget = null
        }

        if (open) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(colorOf(withAlpha("#04170F", 0.14)))
                    .clickableNoIndication { open = false }
            )
            val count = satellites.size
            val radius = with(density) { (if (count >= 5) 104.dp else 90.dp).toPx() }
            val dir = if (onRight) -1f else 1f
            val ydir = if (topHalf) 1f else -1f
            satellites.forEachIndexed { index, key ->
                val angle = (if (count <= 1) 45f else 6f + (84f - 6f) * index / (count - 1)) * PI / 180.0
                val sx = cx + dir * cos(angle).toFloat() * radius - with(density) { 27.dp.toPx() }
                val sy = cy + ydir * sin(angle).toFloat() * radius - with(density) { 29.dp.toPx() }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .offset { IntOffset(sx.roundToInt(), sy.roundToInt()) }
                        .width(58.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickableNoIndication {
                            open = false
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (s.module != key) s.module = key
                        }
                        .padding(2.dp),
                ) {
                    Box(
                        Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(colorOf(withAlpha(p.card, if (frostedOn(s)) 0.88 else 0.98)))
                            .border(1.dp, colorOf(s.edgeColor()), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = moduleIcon(key, false),
                            contentDescription = moduleLabel(key),
                            tint = colorOf(p.accent),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(
                        moduleShort(key),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = colorOf(p.ink),
                        maxLines = 1,
                    )
                }
            }
        }

        if (dragging) {
            val halo = with(density) { 37.dp.toPx() }
            Box(
                Modifier
                    .offset { IntOffset((cx - halo).roundToInt(), (cy - halo).roundToInt()) }
                    .size(74.dp)
                    .clip(CircleShape)
                    .background(colorOf(withAlpha(p.accent, 0.08)))
                    .border(1.5.dp, colorOf(withAlpha(p.accent, 0.45)), CircleShape),
            )
        }

        OrbButton(
            s, p, open = open,
            onTap = {
                if (System.currentTimeMillis() - lastDragEnd >= 260) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (smartRestore) {
                        open = false
                        s.restoreDock()
                    } else {
                        open = !open
                    }
                }
            },
            modifier = Modifier
                .offset { IntOffset((cx - half).roundToInt(), (cy - half).roundToInt()) }
                .graphicsLayer {
                    val scale = if (dragging) 1.10f else if (open) 1.06f else 1f
                    scaleX = scale
                    scaleY = scale
                }
                .pointerInput(s.dockMode, w, h) {
                    var vx = 0f
                    var vy = 0f
                    var lastMove = 0L
                    detectDragGestures(
                        onDragStart = {
                            dragging = true
                            open = false
                            vx = 0f
                            vy = 0f
                            lastMove = 0L
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        onDrag = { change, drag ->
                            change.consume()
                            orbX = clampX((orbX ?: defX) + drag.x)
                            orbY = clampY((orbY ?: defY) + drag.y)
                            val now = change.uptimeMillis
                            val dt = if (lastMove == 0L) 1f else (now - lastMove).coerceAtLeast(1L).toFloat()
                            vx = drag.x / dt
                            vy = drag.y / dt
                            lastMove = now
                        },
                        onDragEnd = {
                            dragging = false
                            lastDragEnd = System.currentTimeMillis()
                            flingTarget = Offset(
                                clampX((orbX ?: defX) + vx * 110f),
                                clampY((orbY ?: defY) + vy * 110f),
                            )
                        },
                        onDragCancel = {
                            dragging = false
                            lastDragEnd = System.currentTimeMillis()
                        },
                    )
                },
        )
    }
}

// ---------------------------------------------------------------------------
// Page host
// ---------------------------------------------------------------------------

@Composable
private fun ContentArea() {
    Box(Modifier.fillMaxWidth().widthIn(max = 1280.dp).fillMaxHeight()) {
        PageHost()
    }
}

@Composable
private fun PageHost() {
    val s = AppStore.get()
    AnimatedContent(
        targetState = s.module,
        transitionSpec = {
            (fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 10 }) togetherWith fadeOut(tween(150))
        },
        label = "page",
    ) { mod ->
        when (mod) {
            "home" -> HomePage()
            "fixtures" -> FixturesPage()
            "standings" -> StandingsPage()
            "squad" -> SquadPage()
            "teamdata" -> TeamDataPage()
            "club" -> ClubPage()
            "news" -> NewsPage()
            "explore" -> ExplorePage()
            else -> ProfilePage()
        }
    }
}
