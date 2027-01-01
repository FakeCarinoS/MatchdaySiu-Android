package com.fctools.matchdaysiu

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.OnApplyWindowInsetsListener
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.fctools.matchdaysiu.common.colorOf
import com.fctools.matchdaysiu.common.t
import com.fctools.matchdaysiu.model.AppStore
import com.fctools.matchdaysiu.service.Live
import com.fctools.matchdaysiu.service.LiveWatch
import com.fctools.matchdaysiu.service.ReminderService
import com.fctools.matchdaysiu.ui.MatchdayRoot
import com.fctools.matchdaysiu.ui.LoadingSkeleton
import com.fctools.matchdaysiu.ui.clickableNoIndication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT) { false },
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT) { false },
        )
        window.isNavigationBarContrastEnforced = false
        setContent {
            MatchdayHost()
        }
        handleDeepLink(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDeepLink(intent)
    }

    override fun onResume() {
        super.onResume()
        val s = AppStore.get()
        s.uiActive = true
        if (s.ready && s.netRefresh) Live.refreshLive()
    }

    override fun onPause() {
        AppStore.get().uiActive = false
        super.onPause()
    }

    override fun onDestroy() {
        if (isFinishing) LiveWatch.stop(this)
        super.onDestroy()
    }

    /** `matchdaysiu://match/<id>` -> open that match's detail sheet (mirrors harmony EntryAbility). */
    private fun handleDeepLink(intent: Intent?) {
        if (intent == null) return
        val s = AppStore.get()
        // Share a live-stream page from a browser: ACTION_SEND text -> pending import sheet.
        if (intent.action == Intent.ACTION_SEND) {
            val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: intent.getStringExtra(Intent.EXTRA_SUBJECT) ?: ""
            val url = extractHttpUrl(text)
            if (url.isEmpty()) return
            s.pendingStreamUrl = url
            s.pendingStreamTitle = intent.getStringExtra(Intent.EXTRA_SUBJECT) ?: ""
            return
        }
        val data = intent.data ?: return
        // Explore deep links: matchdaysiu://player?id=.. / club / coach / explore?kind=players&id=..
        if (data.host == "explore" || data.host == "player" || data.host == "club" || data.host == "coach") {
            var kind = if (data.host == "explore") (data.getQueryParameter("kind") ?: "") else data.host
            kind = when (kind) {
                "players" -> "player"
                "clubs" -> "club"
                "coaches" -> "coach"
                else -> kind
            }
            val id = data.getQueryParameter("id") ?: ""
            if ((kind == "player" || kind == "club" || kind == "coach") && id.isNotEmpty()) {
                s.pendingExploreKind = kind
                s.pendingExploreId = id
                s.module = "explore"
            }
            return
        }
        when (data.host) {
            "match" -> {
                val id = data.lastPathSegment ?: return
                if (id.isEmpty()) return
                s.pendingMatchId = id
                s.module = "fixtures"
            }
            "tab" -> {
                val target = data.lastPathSegment ?: return
                if (com.fctools.matchdaysiu.model.MODULES.contains(target)) s.module = target
            }
            "stream" -> {
                val url = data.getQueryParameter("url") ?: return
                if (url.startsWith("http")) {
                    s.pendingStreamUrl = url
                    s.pendingStreamTitle = ""
                }
            }
        }
    }
}

/** Pull the first http(s) URL out of shared text (browsers often add a title around it). */
private fun extractHttpUrl(text: String): String {
    val m = Regex("https?://[^\\s]+").find(text) ?: return ""
    return m.value.trimEnd('.', ',', ')', ']', '，', '。', '；', ';')
}

/** Layout breakpoints mirroring harmony `common/Responsive.ets`. */
fun layoutOf(widthVp: Int): String = when {
    widthVp >= 1000 -> "expanded"
    widthVp >= 600 -> "medium"
    else -> "compact"
}

@Composable
private fun MatchdayHost() {
    val s = AppStore.get()
    val context = LocalContext.current
    val view = LocalView.current
    val dark = isSystemInDarkTheme()
    val cfg = LocalConfiguration.current
    val baseDensity = LocalDensity.current
    val p = s.themePalette()

    // Window insets -> store content insets (same math as Index.ets).
    var insetTop by remember { mutableIntStateOf(0) }
    var insetBottom by remember { mutableIntStateOf(0) }
    DisposableEffect(view) {
        val listener = OnApplyWindowInsetsListener { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            insetTop = bars.top
            insetBottom = bars.bottom
            insets
        }
        ViewCompat.setOnApplyWindowInsetsListener(view, listener)
        ViewCompat.requestApplyInsets(view)
        onDispose { ViewCompat.setOnApplyWindowInsetsListener(view, null) }
    }

    // System bar icon appearance follows the app theme (night -> light icons).
    SideEffect {
        WindowCompat.getInsetsController(window(view), view).isAppearanceLightStatusBars = s.theme != "night"
        WindowCompat.getInsetsController(window(view), view).isAppearanceLightNavigationBars = s.theme != "night"
    }

    // Breakpoint + content insets.
    SideEffect {
        val widthDp = if (cfg.screenWidthDp > 0) cfg.screenWidthDp else s.widthVp
        if (widthDp > 0) {
            s.widthVp = widthDp
            s.heightVp = cfg.screenHeightDp
            val next = layoutOf(widthDp)
            if (s.layout != next) s.layout = next
        }
        val topDp = with(baseDensity) { insetTop.toDp().value }.toInt()
        val bottomDp = with(baseDensity) { insetBottom.toDp().value }.toInt()
        s.contentTop = topDp + 6
        s.contentBottom = 92 + bottomDp
    }

    // Auto theme (paper <-> night) following system dark mode, like bindAutoTheme().
    var lastDark by remember { mutableStateOf(dark) }
    LaunchedEffect(dark) {
        val changed = dark != lastDark
        lastDark = dark
        if (!changed || !s.autoTheme) return@LaunchedEffect
        if (s.theme != "paper" && s.theme != "night") return@LaunchedEffect
        val next = if (dark) "night" else "paper"
        if (s.theme != next) {
            s.theme = next
            s.saveSettings()
        }
    }

    // One-shot init of bundled data.
    LaunchedEffect(Unit) {
        s.init(context.applicationContext)
    }
    // After ready -> refresh live data + schedule reminders.
    LaunchedEffect(s.ready) {
        if (s.ready) {
            if (s.netRefresh) Live.refreshLive()
            try {
                ReminderService.syncMatchReminders(context.applicationContext)
            } catch (_: Exception) {
            }
        }
    }

    // Live polling: every 15s while a home match is live or near kickoff (cheap, one league),
    // otherwise check every 60s and do the full refresh when the TTL has expired.
    LaunchedEffect(s.ready, s.netRefresh, s.homeId) {
        if (!s.ready) return@LaunchedEffect
        var wasLive = false
        while (true) {
            // Pause all network ticking while the app is in the background.
            if (!s.uiActive) {
                kotlinx.coroutines.delay(1_000L)
                continue
            }
            val liveNow = Live.shouldLivePoll(s)
            // Live window just ended: refresh standings/news/stats right away instead of waiting for TTL.
            if (wasLive && !liveNow) Live.refreshLive(force = true)
            wasLive = liveNow
            kotlinx.coroutines.delay(Live.nextInterval(s))
            if (!s.uiActive || !s.netRefresh) continue
            if (Live.shouldLivePoll(s)) {
                Live.pollLive()
            } else if (!s.hasFreshLive()) {
                Live.refreshLive()
            }
        }
    }

    // Keep the home-screen widget in sync (data load, live refresh, club switch).
    LaunchedEffect(s.ready, s.dataVersion, s.homeId, s.lang, s.liveAtMs) {
        com.fctools.matchdaysiu.widget.NextMatchWidget.pushAll(context)
    }

    // Ongoing live-score notification while a home match is in progress (harmony Live View counterpart).
    LaunchedEffect(s.ready, s.liveAtMs, s.dataVersion, s.homeId, s.notifyLiveView, s.lang) {
        if (s.ready) LiveWatch.sync(context, s)
    }

    // Font scale from settings (0.9 .. 1.2) via LocalDensity.fontScale.
    val scaledDensity = Density(baseDensity.density, baseDensity.fontScale * s.fontScale)

    // Back handling: first close picker, then return to home module.
    BackHandler(enabled = s.teamPicker || s.module != "home") {
        if (s.teamPicker) {
            s.teamPicker = false
        } else if (s.module != "home") {
            s.module = "home"
        }
    }

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        MaterialTheme(
            colorScheme = lightColorScheme(
                primary = colorOf(p.accent),
                onPrimary = Color.White,
                background = colorOf(p.bg),
                onBackground = colorOf(p.ink),
                surface = colorOf(p.card),
                onSurface = colorOf(p.ink),
                surfaceVariant = colorOf(p.cardSoft),
                onSurfaceVariant = colorOf(p.inkSoft),
                outline = colorOf(p.line),
            ),
        ) {
            MatchdayRoot()
        }
    }
}

private fun window(view: android.view.View): android.view.Window {
    val activity = view.context as? android.app.Activity
    return activity?.window ?: (view.context as android.content.ContextWrapper).let {
        var c: android.content.Context = it
        while (c is android.content.ContextWrapper) {
            if (c is android.app.Activity) return c.window
            c = c.baseContext
        }
        throw IllegalStateException("No window")
    }
}

@Composable
fun LoadingOrError(s: AppStore, onRetry: () -> Unit) {
    val p = s.themePalette()
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (s.failed.isNotEmpty()) {
            Column(Modifier.widthIn(max = 560.dp).padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    t("数据加载失败", "Failed to load data"),
                    fontSize = 14.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink),
                )
                Spacer(Modifier.height(8.dp))
                Text(s.failed, fontSize = 12.sp, color = colorOf(p.muted), textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .background(colorOf(p.accent), RoundedCornerShape(18.dp))
                        .clickableNoIndication(onRetry)
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                ) {
                    Text(t("重试", "Retry"), fontSize = 12.sp, color = Color.White)
                }
            }
        } else {
            LoadingSkeleton(s)
        }
    }
}
