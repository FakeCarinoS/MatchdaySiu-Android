package com.fctools.matchdaysiu.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.fctools.matchdaysiu.common.colorOf
import com.fctools.matchdaysiu.common.t
import com.fctools.matchdaysiu.common.withAlpha
import com.fctools.matchdaysiu.model.AppStore
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Light tap haptic (Harmony's tapFeedback equivalent, API 26+ via platform haptics). */
@Composable
fun rememberTapHaptic(): () -> Unit {
    val view = LocalView.current
    return remember(view) { { view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) } }
}

// Production motion primitives adopted from the motion lab (01/02/03/05/06/07/09).

/** 01 — Material-style spring press, wired through the same interaction source as clickable ripple. */
@Composable
fun rememberSpringPressScale(interactionSource: MutableInteractionSource, pressedScale: Float = 0.94f): Float {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow),
        label = "springPressScale",
    )
    return scale
}

/** 02 — Reusable shimmer placeholder (replace spinner loading screens with skeleton cards). */
@Composable
fun ShimmerBox(modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(8.dp)) {
    val p = AppStore.get().themePalette()
    val transition = rememberInfiniteTransition(label = "shimmer")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing)),
        label = "shimmerPhase",
    )
    val base = colorOf(p.cardSoft)
    val highlight = colorOf(withAlpha(p.ink, 0.14))
    Box(
        modifier.clip(shape).drawBehind {
            val w = size.width.coerceAtLeast(1f)
            val h = size.height.coerceAtLeast(1f)
            val center = (phase * 2f - 0.5f) * w
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(base, highlight, base),
                    start = Offset(center - w * 0.45f, 0f),
                    end = Offset(center + w * 0.45f, h),
                )
            )
        }
    )
}

/** Startup skeleton shown while the bundled snapshot is parsed. */
@Composable
fun LoadingSkeleton(s: AppStore) {
    val p = s.themePalette()
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ShimmerBox(Modifier.size(44.dp), CircleShape)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                ShimmerBox(Modifier.fillMaxWidth(0.55f).height(16.dp))
                ShimmerBox(Modifier.fillMaxWidth(0.35f).height(11.dp))
            }
            ShimmerBox(Modifier.width(66.dp).height(30.dp), RoundedCornerShape(12.dp))
        }
        ShimmerBox(Modifier.fillMaxWidth().height(118.dp), RoundedCornerShape(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(4) { ShimmerBox(Modifier.weight(1f).height(56.dp), RoundedCornerShape(12.dp)) }
        }
        repeat(3) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ShimmerBox(Modifier.size(38.dp), CircleShape)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    ShimmerBox(Modifier.fillMaxWidth(0.64f).height(12.dp))
                    ShimmerBox(Modifier.fillMaxWidth(0.40f).height(10.dp))
                }
                ShimmerBox(Modifier.width(48.dp).height(14.dp))
            }
        }
        Spacer(Modifier.weight(1f))
        Text(
            t("正在加载内嵌数据…", "Loading bundled data…"),
            fontSize = 11.sp,
            color = colorOf(p.muted),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** 03 — Confetti burst overlay for favourite/follow successes. Trigger is an incrementing token. */
@Composable
fun ConfettiOverlay(trigger: Int, modifier: Modifier = Modifier) {
    val p = AppStore.get().themePalette()
    val progress = remember { Animatable(0f) }
    val colors = listOf(
        colorOf(p.accent), colorOf("#FFC857"), colorOf("#2D7DD2"),
        colorOf("#FF6B6B"), colorOf("#4ECDC4"),
    )
    LaunchedEffect(trigger) {
        if (trigger > 0) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(950, easing = FastOutSlowInEasing))
        }
    }
    Canvas(modifier.fillMaxSize()) {
        val t = progress.value
        if (trigger > 0 && t < 1f) {
            val cx = size.width / 2f
            val cy = size.height * 0.40f
            val count = 32
            val base = minOf(size.width, size.height)
            for (i in 0 until count) {
                val angle = -PI + i * (PI / (count - 1))
                val speed = base * (0.34f + (i % 4) * 0.11f)
                val px = cx + cos(angle).toFloat() * speed * t
                val py = cy + sin(angle).toFloat() * speed * t + base * 0.52f * t * t
                rotate(i * 47f + t * 260f, Offset(px, py)) {
                    drawRoundRect(
                        color = colors[i % colors.size].copy(alpha = (1f - t * 0.65f).coerceIn(0f, 1f)),
                        topLeft = Offset(px - 4.dp.toPx(), py - 7.dp.toPx()),
                        size = Size(8.dp.toPx(), 14.dp.toPx()),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    )
                }
            }
        }
    }
}

/** 05 — Compact pulsing LIVE badge for live match rows/details. */
@Composable
fun LivePulseBadge(label: String, modifier: Modifier = Modifier) {
    val p = AppStore.get().themePalette()
    val transition = rememberInfiniteTransition(label = "livePulse")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "livePulsePhase",
    )
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Canvas(Modifier.size(12.dp)) {
            val r = size.minDimension * 0.25f
            drawCircle(
                color = colorOf(p.accent).copy(alpha = (1f - phase) * 0.45f),
                radius = r + phase * size.minDimension * 0.42f,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )
            drawCircle(color = colorOf(p.accent), radius = r, center = center)
        }
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = colorOf(p.accent))
    }
}

/** 06 — Elastic switch with spring thumb + proper switch semantics. */
@Composable
fun ElasticSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val p = AppStore.get().themePalette()
    val track = colorOf(if (checked) p.accent else withAlpha(p.muted, 0.35))
    val thumb by animateDpAsState(
        targetValue = if (checked) 24.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow),
        label = "elasticSwitchThumb",
    )
    // Outer 58×48dp is the touch area; the visual track is a separate 34dp-high
    // fully-rounded pill (RoundedCornerShape(17.dp) = height / 2), so it keeps
    // pill ends even during the spring thumb overshoot.
    Box(
        modifier = modifier
            .width(58.dp)
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(17.dp))
                .background(track)
                .padding(4.dp),
        ) {
            Box(
                Modifier
                    .offset(x = thumb)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color.White),
            )
        }
    }
}

/** 09 — Subtle animated aurora brush for a single hero card (not a page-wide background). */
@Composable
fun rememberAuroraBrush(): Brush {
    val p = AppStore.get().themePalette()
    val transition = rememberInfiniteTransition(label = "aurora")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing)),
        label = "auroraPhase",
    )
    val widthPx = with(LocalDensity.current) { 360.dp.toPx() }
    val x = phase * widthPx * 1.6f - widthPx * 0.3f
    return Brush.linearGradient(
        colors = listOf(colorOf(p.accentSoft), colorOf(withAlpha(p.accent, 0.22)), colorOf(p.cardSoft)),
        start = Offset(x - widthPx, 0f),
        end = Offset(x, widthPx * 0.5f),
    )
}

/** Bouncing-ball empty-state illustration (Compose replica of Harmony's bouncing_ball Lottie). */
@Composable
fun BouncingBall(modifier: Modifier = Modifier, ballSize: Dp = 56.dp) {
    val p = AppStore.get().themePalette()
    val transition = rememberInfiniteTransition(label = "bouncingBall")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(760, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bouncingBallY",
    )
    Canvas(modifier.size(ballSize)) {
        val radius = size.minDimension * 0.19f
        val topY = radius + 2.dp.toPx()
        val floorY = size.height - radius - 2.dp.toPx()
        val cy = topY + (floorY - topY) * t
        drawOval(
            color = colorOf(p.ink).copy(alpha = 0.10f + 0.08f * t),
            topLeft = Offset(center.x - radius * 1.25f, size.height - radius * 0.55f),
            size = Size(radius * 2.5f, radius * 0.55f),
        )
        drawCircle(color = colorOf(p.accent), radius = radius, center = Offset(center.x, cy))
        drawCircle(
            color = Color.White.copy(alpha = 0.32f),
            radius = radius * 0.26f,
            center = Offset(center.x - radius * 0.30f, cy - radius * 0.30f),
        )
    }
}
