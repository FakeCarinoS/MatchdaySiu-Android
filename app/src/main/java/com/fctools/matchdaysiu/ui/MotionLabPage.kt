@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)

package com.fctools.matchdaysiu.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fctools.matchdaysiu.common.colorOf
import com.fctools.matchdaysiu.common.t
import com.fctools.matchdaysiu.common.withAlpha
import com.fctools.matchdaysiu.model.AppStore
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 动效实验室：把候选动效集中在一个临时页面供用户挑选。
 * 所有演示均为纯 Compose 动画 API 复刻，不新增第三方依赖，也不接入正式页面。
 * 灵感来源（开源）：Material Motion for Compose、Lottie Compose、Konfetti、
 * Facebook Shimmer、Orbital、ConfettiKit；选定后再移植到正式组件。
 */
@Composable
fun MotionLabPage(onClose: () -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    BackHandler { onClose() }
    Column(
        Modifier
            .fillMaxSize()
            .background(colorOf(p.bg))
            .verticalScroll(rememberScrollState())
            .padding(
                start = McTokens.PageGutter,
                end = McTokens.PageGutter,
                top = (s.contentTop + 10).dp,
                bottom = (s.contentBottom + 16).dp,
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                t("‹ 返回", "‹ Back"),
                fontSize = 12.sp,
                color = colorOf(p.accent),
                modifier = Modifier.clickable(onClick = onClose).padding(horizontal = 4.dp, vertical = 8.dp),
            )
            Spacer(Modifier.weight(1f))
            Text("MOTION LAB", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colorOf(p.muted))
        }
        Text(t("动效实验室", "Motion lab"), fontSize = 26.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
        Text(
            t(
                "候选动效 · 纯 Compose 复刻，无新增依赖。点一点每个卡片体验，选中哪几个告诉我，我再移植到正式界面。",
                "Candidates in pure Compose, no new dependencies. Tap each card to try it; tell me which ones to ship.",
            ),
            fontSize = 11.sp,
            color = colorOf(p.muted),
        )

        SpringPressDemo()
        ShimmerDemo()
        KonfettiDemo()
        CountUpDemo()
        LivePulseDemo()
        ElasticToggleDemo()
        StaggeredDemo()
        SharedElementDemo()
        AuroraDemo()

        Spacer(Modifier.height(4.dp))
        Text(
            t(
                "灵感开源库：Material Motion for Compose · Lottie Compose · Konfetti · Facebook Shimmer · Orbital · ConfettiKit",
                "Open-source inspiration: Material Motion for Compose · Lottie Compose · Konfetti · Facebook Shimmer · Orbital · ConfettiKit",
            ),
            fontSize = 11.sp,
            color = colorOf(p.muted),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun LabCard(
    index: String,
    title: String,
    inspiration: String,
    hint: String,
    content: @Composable () -> Unit,
) {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(McTokens.RadiusCard))
            .background(colorOf(s.surface()))
            .border(1.dp, colorOf(s.edgeColor()), RoundedCornerShape(McTokens.RadiusCard))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("$index", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colorOf(p.accent))
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink), modifier = Modifier.weight(1f))
            Text(inspiration, fontSize = 11.sp, color = colorOf(p.muted), maxLines = 1)
        }
        Text(hint, fontSize = 11.sp, color = colorOf(p.muted))
        Box(Modifier.fillMaxWidth().padding(top = 2.dp)) { content() }
    }
}

// 01 — Material 3 Expressive / Material Motion: spring press
@Composable
private fun SpringPressDemo() {
    val p = AppStore.get().themePalette()
    var pressed by remember { mutableStateOf(false) }
    var taps by remember { mutableIntStateOf(0) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow),
        label = "labPressScale",
    )
    LabCard("01", t("弹性按压", "Spring press"), "Material Motion", t("按住会轻轻缩下去，松手回弹；下面数字记录点击次数。", "Press and hold to squish, release to bounce.")) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .graphicsLayer { scaleX = scale; scaleY = scale }
                    .clip(RoundedCornerShape(14.dp))
                    .background(colorOf(p.accent))
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                pressed = true
                                tryAwaitRelease()
                                pressed = false
                            },
                            onTap = { taps++ },
                        )
                    }
                    .padding(horizontal = 22.dp, vertical = 12.dp),
            ) {
                Text(
                    "${t("按住我", "Press me")} · $taps",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                )
            }
        }
    }
}

// 02 — Facebook Shimmer / compose-shimmer: skeleton loading
@Composable
private fun ShimmerDemo() {
    val s = AppStore.get()
    val p = s.themePalette()
    val transition = rememberInfiniteTransition(label = "labShimmer")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing)),
        label = "labShimmerPhase",
    )
    LabCard("02", t("流光骨架屏", "Shimmer skeleton"), "Shimmer", t("列表加载时的占位骨架：两条渐变扫过，比转圈更不打断阅读。", "Gradient sweep over placeholder rows.")) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val widthPx = constraints.maxWidth.toFloat()
            val base = colorOf(p.cardSoft)
            val highlight = colorOf(withAlpha(p.ink, 0.14))
            val center = (phase * 2f - 0.5f) * widthPx
            val brush = Brush.linearGradient(
                colors = listOf(base, highlight, base),
                start = Offset(center - widthPx * 0.45f, 0f),
                end = Offset(center + widthPx * 0.45f, 120f),
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) { i ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(Modifier.size(38.dp).clip(CircleShape).background(brush))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.fillMaxWidth(if (i == 1) 0.55f else 0.72f).height(11.dp).clip(RoundedCornerShape(5.dp)).background(brush))
                            Box(Modifier.fillMaxWidth(0.42f).height(9.dp).clip(RoundedCornerShape(4.dp)).background(brush))
                        }
                    }
                }
            }
        }
    }
}

// 03 — Konfetti / ConfettiKit: physics-ish confetti burst
@Composable
private fun KonfettiDemo() {
    val s = AppStore.get()
    val p = s.themePalette()
    var burst by remember { mutableIntStateOf(0) }
    val progress = remember { Animatable(0f) }
    val colors = listOf(colorOf(p.accent), colorOf("#FFC857"), colorOf("#2D7DD2"), colorOf("#FF6B6B"), colorOf("#4ECDC4"))
    LaunchedEffect(burst) {
        if (burst > 0) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(950, easing = FastOutSlowInEasing))
        }
    }
    LabCard("03", t("礼花粒子", "Konfetti burst"), "Konfetti", t("点一下炸出彩色纸屑——适合收藏成功、预测命中、达成里程碑时用。", "Tap for a confetti burst on success moments.")) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(130.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colorOf(p.cardSoft))
                .clickable { burst++ },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val t = progress.value
                if (burst > 0 && t < 1f) {
                    val cx = size.width / 2f
                    val cy = size.height * 0.58f
                    val count = 26
                    for (i in 0 until count) {
                        val angle = -PI + i * (PI / (count - 1))
                        val speed = size.height * (0.45f + (i % 4) * 0.12f)
                        val px = cx + cos(angle).toFloat() * speed * t
                        val py = cy + sin(angle).toFloat() * speed * t + size.height * 0.7f * t * t
                        rotate(i * 47f + t * 260f, Offset(px, py)) {
                            drawRoundRect(
                                color = colors[i % colors.size].copy(alpha = (1f - t * 0.6f).coerceIn(0f, 1f)),
                                topLeft = Offset(px - 4.dp.toPx(), py - 7.dp.toPx()),
                                size = Size(8.dp.toPx(), 14.dp.toPx()),
                                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                            )
                        }
                    }
                }
            }
            Text(
                if (burst == 0) t("点一下放礼花", "Tap for confetti") else t("第 $burst 次", "Burst #$burst"),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = colorOf(p.inkSoft),
            )
        }
    }
}

// 04 — Animated numeral / count-up
@Composable
private fun CountUpDemo() {
    val p = AppStore.get().themePalette()
    var target by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        delay(160)
        target = 80
    }
    val shown by animateIntAsState(
        targetValue = target,
        animationSpec = tween(1000, easing = FastOutSlowInEasing),
        label = "labCountUp",
    )
    LabCard("04", t("数字滚动", "Count-up"), "Material Motion", t("身价/积分/排名变化时，让数字滚动到新值；点一下再涨 17。", "Animate numbers to their new value.")) {
        Row(
            Modifier.fillMaxWidth().clickable { target += 17 }.padding(vertical = 4.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("€", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colorOf(p.accent))
            Text("$shown", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = colorOf(p.accent))
            Text("M", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colorOf(p.accent), modifier = Modifier.padding(bottom = 3.dp))
            Spacer(Modifier.weight(1f))
            Text(t("点我 +17", "Tap +17"), fontSize = 11.sp, color = colorOf(p.muted))
        }
    }
}

// 05 — Live pulse rings
@Composable
private fun LivePulseDemo() {
    val p = AppStore.get().themePalette()
    val transition = rememberInfiniteTransition(label = "labLive")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "labLivePhase",
    )
    LabCard("05", t("LIVE 呼吸圈", "Live pulse rings"), "Material Motion", t("直播进行中的红点/呼吸圈；适合赛程行、直播入口与实况通知。", "Breathing rings for live matches.")) {
        Box(Modifier.fillMaxWidth().height(88.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val c = center
                val dot = size.minDimension * 0.12f
                for (k in 0..1) {
                    val t = (phase + k * 0.5f) % 1f
                    drawCircle(
                        color = colorOf(p.accent).copy(alpha = (1f - t) * 0.42f),
                        radius = dot + t * size.minDimension * 0.40f,
                        center = c,
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                }
                drawCircle(color = colorOf(p.accent), radius = dot, center = c)
            }
            Text("LIVE", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

// 06 — Elastic toggle (spring thumb)
@Composable
private fun ElasticToggleDemo() {
    val s = AppStore.get()
    val p = s.themePalette()
    var on by remember { mutableStateOf(false) }
    val thumb by animateDpAsState(
        targetValue = if (on) 24.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow),
        label = "labToggleThumb",
    )
    LabCard("06", t("弹性开关", "Elastic toggle"), "Compose spring", t("给设置页的开关加一点过冲回弹，手感更“有生命”。", "A springy thumb for settings switches.")) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier
                    .width(58.dp)
                    .height(34.dp)
                    .clip(CircleShape)
                    .background(colorOf(if (on) p.accent else p.chip))
                    .clickable { on = !on }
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
            Text(if (on) t("已开启", "On") else t("已关闭", "Off"), fontSize = 12.sp, color = colorOf(p.inkSoft))
        }
    }
}

// 07 — Staggered list entrance
@Composable
private fun StaggeredDemo() {
    val p = AppStore.get().themePalette()
    var run by remember { mutableIntStateOf(0) }
    val shown = remember { mutableStateListOf<Boolean>() }
    val rows = listOf(
        "拉明·亚马尔 · €250M",
        "贝林厄姆 · €180M",
        "哈兰德 · €200M",
        "姆巴佩 · €180M",
    )
    LaunchedEffect(run) {
        shown.clear()
        for (i in rows.indices) {
            delay(85)
            shown.add(true)
        }
    }
    LabCard("07", t("列表错峰入场", "Staggered list"), "Orbital", t("卡片逐条淡入+上滑；适合搜索结果、发现榜与首页卡片首次出现。", "Rows fade and slide in one after another.")) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEachIndexed { i, row ->
                AnimatedVisibility(
                    visible = shown.getOrNull(i) == true,
                    enter = fadeIn(tween(220)) + slideInVertically(tween(260)) { -it / 2 },
                ) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(colorOf(p.cardSoft)).padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(row, fontSize = 12.sp, color = colorOf(p.ink), modifier = Modifier.weight(1f))
                        Text("›", fontSize = 16.sp, color = colorOf(p.muted))
                    }
                }
            }
            Text(
                t("点我重播", "Replay"),
                fontSize = 11.sp,
                color = colorOf(p.accent),
                modifier = Modifier.clickable { run++ }.padding(vertical = 4.dp),
            )
        }
    }
}

// 08 — Shared element transition (Orbital-style)
@Composable
private fun SharedElementDemo() {
    val p = AppStore.get().themePalette()
    var open by remember { mutableStateOf(false) }
    LabCard("08", t("共享元素展开", "Shared element"), "Orbital", t("点球员行，头像和名字会飞进详情头；适合探索列表 → 详情。", "Avatar and name fly into the detail header.")) {
        SharedTransitionLayout(Modifier.fillMaxWidth()) {
            AnimatedContent(
                targetState = open,
                transitionSpec = { fadeIn(tween(280)) togetherWith fadeOut(tween(180)) },
                label = "labShared",
            ) { expanded ->
                val avs = this
                if (!expanded) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { open = true }.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            Modifier
                                .size(42.dp)
                                .sharedElement(rememberSharedContentState("lab-avatar"), animatedVisibilityScope = avs)
                                .clip(CircleShape)
                                .background(colorOf(p.accentSoft)),
                            contentAlignment = Alignment.Center,
                        ) { Text("亚", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = colorOf(p.accent)) }
                        Column {
                            Text(
                                "拉明·亚马尔",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = colorOf(p.ink),
                                modifier = Modifier.sharedElement(rememberSharedContentState("lab-name"), animatedVisibilityScope = avs),
                            )
                            Text("巴塞罗那 · 右边锋 · €250M", fontSize = 11.sp, color = colorOf(p.muted))
                        }
                    }
                } else {
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(colorOf(p.cardSoft)).clickable { open = false }.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                Modifier
                                    .size(64.dp)
                                    .sharedElement(rememberSharedContentState("lab-avatar"), animatedVisibilityScope = avs)
                                    .clip(CircleShape)
                                    .background(colorOf(p.accentSoft)),
                                contentAlignment = Alignment.Center,
                            ) { Text("亚", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = colorOf(p.accent)) }
                            Column {
                                Text(
                                    "拉明·亚马尔",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colorOf(p.ink),
                                    modifier = Modifier.sharedElement(rememberSharedContentState("lab-name"), animatedVisibilityScope = avs),
                                )
                                Text("巴塞罗那 · 右边锋", fontSize = 11.sp, color = colorOf(p.inkSoft))
                                Text("€250M · 18 球 · 15 助", fontSize = 11.sp, color = colorOf(p.accent))
                            }
                        }
                        Text(t("再点一下收起", "Tap again to collapse"), fontSize = 11.sp, color = colorOf(p.muted))
                    }
                }
            }
        }
    }
}

// 09 — Aurora animated gradient
@Composable
private fun AuroraDemo() {
    val p = AppStore.get().themePalette()
    val transition = rememberInfiniteTransition(label = "labAurora")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing)),
        label = "labAuroraPhase",
    )
    LabCard("09", t("流光渐变", "Aurora gradient"), t("自研 / Compose", "original"), t("慢速流动的渐变；用在 hero 卡、空态插画或特殊标题背景，不要全页铺。", "Slow gradient wash for hero cards and empty states.")) {
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(16.dp)),
        ) {
            val w = constraints.maxWidth.toFloat()
            val h = constraints.maxHeight.toFloat()
            val x = phase * w * 1.6f - w * 0.3f
            Box(
                Modifier.fillMaxSize().background(
                    Brush.linearGradient(
                        colors = listOf(colorOf("#0F766E"), colorOf(p.accent), colorOf("#F59E0B")),
                        start = Offset(x - w, 0f),
                        end = Offset(x, h),
                    )
                ),
                contentAlignment = Alignment.Center,
            ) {
                Text("AURORA · 2026", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}
