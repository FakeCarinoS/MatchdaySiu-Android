package com.fctools.matchdaysiu.ui

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.fctools.matchdaysiu.common.colorOf
import com.fctools.matchdaysiu.common.compLabel
import com.fctools.matchdaysiu.common.t
import com.fctools.matchdaysiu.common.teamName
import com.fctools.matchdaysiu.data.McMatch
import com.fctools.matchdaysiu.model.AppStore
import kotlin.math.abs

/** First http(s) link in arbitrary shared/pasted text. */
private fun firstHttpUrl(text: String): String {
    val m = Regex("https?://[^\\s]+").find(text) ?: return ""
    return m.value.trimEnd('.', ',', ')', ']', '，', '。', '；', ';')
}

private fun hostOf(url: String): String = try {
    Uri.parse(url).host ?: ""
} catch (_: Exception) {
    ""
}

/** Chrome-like mobile UA (no "; wv" WebView marker) so sports sites don't reject the in-app player. */
private const val MOBILE_CHROME_UA =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Mobile Safari/537.36"

/**
 * Platform adaptations for the in-app player.
 * haixing4abc.com serves a desktop SPA that JS-redirects phones to m.haixing4abc.com;
 * go straight to the verified mobile live room (it plays the signed HLS stream with hls.js).
 */
private fun normalizedStreamUrl(url: String): String {
    val host = hostOf(url).lowercase()
    if (host == "haixing4abc.com" || host == "www.haixing4abc.com" || host == "m.haixing4abc.com") {
        val uid = Regex("/live/(\\w+)").find(url)?.groupValues?.get(1) ?: return url
        return "https://m.haixing4abc.com/live/$uid"
    }
    return url
}

/**
 * Import sheet: shown after the user shares a live-stream page from any browser (ACTION_SEND).
 * Picks a match, stores the link locally and opens the in-app player.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreamImportSheet() {
    val s = AppStore.get()
    val p = s.themePalette()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val now = System.currentTimeMillis()
    val candidates = s.homeMatches.sortedBy { m -> abs((AppStore.parseIso(m.start_utc) ?: now) - now) }
    val q = query.trim().lowercase()
    val filtered = candidates.filter { m ->
        q.isEmpty() ||
            teamName(m.home).lowercase().contains(q) ||
            teamName(m.away).lowercase().contains(q) ||
            (m.date_cst ?: "").contains(q) ||
            compLabel(m.competition ?: "").lowercase().contains(q)
    }

    fun dismiss() {
        s.pendingStreamUrl = ""
        s.pendingStreamTitle = ""
    }

    fun importFor(m: McMatch) {
        val url = s.pendingStreamUrl
        val title = s.pendingStreamTitle.ifBlank { hostOf(url) }
        val mid = m.id ?: ""
        if (mid.isEmpty() || url.isEmpty()) return
        s.setStream(mid, url, title)
        s.pendingStreamUrl = ""
        s.pendingStreamTitle = ""
        s.module = "fixtures"
        s.pendingMatchId = mid
        s.playStream(url, title)
    }

    ModalBottomSheet(
        onDismissRequest = { dismiss() },
        sheetState = sheetState,
        containerColor = colorOf(p.bg),
        contentColor = colorOf(p.ink),
        dragHandle = { BottomSheetDefaults.DragHandle(color = colorOf(p.muted)) },
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 560.dp).fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(t("导入直播链接", "Import stream link"), fontSize = 19.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(colorOf(s.surfaceSoft())).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        hostOf(s.pendingStreamUrl).ifEmpty { s.pendingStreamUrl },
                        fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        s.pendingStreamUrl,
                        fontSize = 11.sp, color = colorOf(p.muted), maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    t("选择要关联的比赛，点选后保存并在应用内打开直播。之后也可在比赛详情里观看或更换链接。",
                        "Pick the match this stream is for. It is saved and opened in the in-app player; you can replay or change it from the match details later."),
                    fontSize = 11.sp, color = colorOf(p.muted),
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(t("搜索主队 / 对手 / 日期", "Search team or date"), fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (filtered.isEmpty()) {
                    Text(
                        if (candidates.isEmpty()) t("暂无可选比赛，请稍后再试", "No matches available, try again shortly")
                        else t("没有匹配的比赛", "No matching matches"),
                        fontSize = 12.sp, color = colorOf(p.muted),
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                } else {
                    LazyColumn(
                        Modifier.fillMaxWidth().heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(filtered) { m ->
                            val mid = m.id ?: ""
                            val has = s.streamLinks.containsKey(mid)
                            Row(
                                Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colorOf(s.surface()))
                                    .border(1.dp, colorOf(s.edgeColor()), RoundedCornerShape(12.dp))
                                    .clickable { importFor(m) }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        "${teamName(m.home)} vs ${teamName(m.away)}",
                                        fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink),
                                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        "${m.date_cst ?: ""} ${m.time_cst ?: ""} · ${compLabel(m.competition ?: "")}",
                                        fontSize = 11.sp, color = colorOf(p.muted),
                                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    if (has) t("替换并观看", "Replace & watch") else t("导入并观看", "Import & watch"),
                                    fontSize = 11.sp, color = colorOf(p.accent),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(colorOf(p.accentSoft))
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }
                if (s.pendingStreamTitle.isNotBlank()) {
                    Text(
                        "${t("分享标题", "Shared title")}: ${s.pendingStreamTitle}",
                        fontSize = 11.sp, color = colorOf(p.muted), maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Add / edit / remove the live-stream link attached to one match. */
@Composable
fun StreamLinkDialog(match: McMatch, onDismiss: () -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    val mid = match.id ?: ""
    val existing = s.streamOf(mid)
    var url by remember(mid) { mutableStateOf(existing?.url ?: "") }
    var error by remember(mid) { mutableStateOf("") }

    fun save(): Boolean {
        val clean = firstHttpUrl(url.trim())
        if (clean.isEmpty()) {
            error = t("请输入 http(s) 开头的直播链接", "Enter a live-stream link starting with http(s)")
            return false
        }
        s.setStream(mid, clean, existing?.title?.ifBlank { hostOf(clean) } ?: hostOf(clean))
        error = ""
        return true
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("直播链接", "Live stream link"), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "${teamName(match.home)} vs ${teamName(match.away)}",
                    fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colorOf(p.inkSoft),
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it.take(2000); error = "" },
                    placeholder = { Text(t("粘贴直播页链接（http/https）", "Paste a stream page link (http/https)"), fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                )
                if (error.isNotEmpty()) Text(error, fontSize = 11.sp, color = colorOf("#C0392B"))
                Text(
                    t("支持在网页内可播放的公开直播页；需要登录或专用客户端的平台若无法内嵌，可点“浏览器”外跳观看。",
                        "Works for public live pages that play in a browser; if a platform needs an app/login and fails to embed, use the Browser fallback."),
                    fontSize = 11.sp, color = colorOf(p.muted),
                )
                if (existing != null) {
                    Text(
                        t("移除这个直播链接", "Remove this stream link"),
                        fontSize = 11.sp, color = colorOf("#C0392B"),
                        modifier = Modifier.clickable {
                            s.removeStream(mid)
                            onDismiss()
                        },
                    )
                }
            }
        },
        confirmButton = {
            Row {
                if (existing != null && existing.url.isNotEmpty()) {
                    TextButton(onClick = {
                        if (save()) {
                            s.playStream(existing.url.ifBlank { firstHttpUrl(url) }, existing.title)
                            onDismiss()
                        }
                    }) { Text(t("观看", "Watch")) }
                }
                TextButton(onClick = {
                    if (save()) onDismiss()
                }) { Text(t("保存", "Save")) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t("取消", "Cancel")) } },
    )
}

/**
 * Full-screen in-app stream player. WebView with media autoplay allowed, DOM storage and
 * third-party cookies (many sports pages need them). Supports HTML5 fullscreen video through
 * WebChromeClient's custom view and falls back to the system browser at any time.
 */
@Composable
fun StreamPlayerOverlay() {
    val s = AppStore.get()
    val context = LocalContext.current
    val url = s.playingStreamUrl
    val target = remember(url) { normalizedStreamUrl(url) }
    var loading by remember(url) { mutableStateOf(true) }
    var fullView by remember(url) { mutableStateOf<View?>(null) }
    val webView = remember(url) {
        WebView(context).apply {
            setBackgroundColor(android.graphics.Color.BLACK)
            settings.userAgentString = MOBILE_CHROME_UA
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.javaScriptCanOpenWindowsAutomatically = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            webChromeClient = object : WebChromeClient() {
                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    if (view == null) return
                    (view.parent as? ViewGroup)?.removeView(view)
                    fullView = view
                }
                override fun onHideCustomView() {
                    fullView = null
                }
            }
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    loading = true
                }
                override fun onPageFinished(view: WebView?, url: String?) {
                    loading = false
                }
                override fun onReceivedError(view: WebView?, request: android.webkit.WebResourceRequest?, error: android.webkit.WebResourceError?) {
                    loading = false
                }
            }
            loadUrl(target)
        }
    }
    BackHandler {
        if (fullView != null) fullView = null else s.stopStream()
    }
    DisposableEffect(webView) {
        onDispose {
            try {
                webView.stopLoading()
                webView.destroy()
            } catch (_: Exception) {
            }
        }
    }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(factory = { webView }, modifier = Modifier.fillMaxSize())
        if (loading) {
            CircularProgressIndicator(
                Modifier.align(Alignment.Center),
                color = Color.White,
            )
        }
        val fv = fullView
        if (fv != null) {
            AndroidView(factory = { fv }, modifier = Modifier.fillMaxSize().background(Color.Black))
        } else {
            Row(
                Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(start = 14.dp, end = 14.dp, top = (s.contentTop + 4).dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "‹",
                    fontSize = 24.sp, color = Color.White,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { s.stopStream() }
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        s.playingStreamTitle.ifBlank { t("直播", "Live stream") },
                        fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color.White,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        hostOf(url),
                        fontSize = 11.sp, color = Color(0xFFB8C2CC),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    t("浏览器", "Browser"),
                    fontSize = 11.sp, color = Color.White,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .clickable {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            } catch (_: Exception) {
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                )
            }
        }
    }
}

/**
 * Global "live stream links" manager, opened from the Me page.
 * Paste a link to start importing, or replay / delete links already attached to matches.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreamManagerSheet(onDismiss: () -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var urlText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val entries = s.streamLinks.entries.sortedByDescending { it.value.addedAt }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colorOf(p.bg),
        contentColor = colorOf(p.ink),
        dragHandle = { BottomSheetDefaults.DragHandle(color = colorOf(p.muted)) },
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 560.dp).fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(t("直播链接", "Live stream links"), fontSize = 19.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
                Text(
                    t("在浏览器里分享直播页链接到 MatchdaySiu，或在这里粘贴链接后选择比赛。",
                        "Share a live page from your browser to MatchdaySiu, or paste a link here and pick the match."),
                    fontSize = 11.sp, color = colorOf(p.muted),
                )
                OutlinedTextField(
                    value = urlText,
                    onValueChange = { urlText = it.take(2000); error = "" },
                    placeholder = { Text(t("粘贴直播链接（http/https）", "Paste a stream link (http/https)"), fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                )
                if (error.isNotEmpty()) Text(error, fontSize = 11.sp, color = colorOf("#C0392B"))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = {
                        val clean = firstHttpUrl(urlText.trim())
                        if (clean.isEmpty()) {
                            error = t("请输入 http(s) 开头的直播链接", "Enter a live-stream link starting with http(s)")
                        } else {
                            s.pendingStreamUrl = clean
                            s.pendingStreamTitle = hostOf(clean)
                            urlText = ""
                            onDismiss()
                        }
                    }) { Text(t("选择比赛并导入…", "Pick a match and import…")) }
                }
                Text(
                    t("已保存 ${entries.size} 条", "${entries.size} saved"),
                    fontSize = 11.sp, fontWeight = FontWeight.Medium, color = colorOf(p.inkSoft),
                    modifier = Modifier.padding(top = 4.dp),
                )
                if (entries.isEmpty()) {
                    Text(
                        t("还没有直播链接。可以点击某场比赛的详情面板，在「导入直播链接」里添加。",
                            "No stream links yet. Open any match detail and use Import live stream link."),
                        fontSize = 11.sp, color = colorOf(p.muted),
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                } else {
                    LazyColumn(
                        Modifier.fillMaxWidth().heightIn(max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(entries, key = { it.key }) { entry ->
                            val id = entry.key
                            val link = entry.value
                            val m = s.matchById(id)
                            Row(
                                Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colorOf(s.surface()))
                                    .border(1.dp, colorOf(s.edgeColor()), RoundedCornerShape(12.dp))
                                    .clickable {
                                        onDismiss()
                                        s.playStream(link.url, link.title)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        if (m != null) "${teamName(m.home)} vs ${teamName(m.away)}" else id,
                                        fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink),
                                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        listOfNotNull(
                                            m?.date_cst, m?.time_cst,
                                            hostOf(link.url).ifEmpty { link.url },
                                        ).joinToString(" · "),
                                        fontSize = 11.sp, color = colorOf(p.muted),
                                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    t("播放", "Play"),
                                    fontSize = 11.sp, color = colorOf(p.accent),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(colorOf(p.accentSoft))
                                        .clickable {
                                            onDismiss()
                                            s.playStream(link.url, link.title)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                )
                                Text(
                                    t("删除", "Delete"),
                                    fontSize = 11.sp, color = colorOf("#C0392B"),
                                    modifier = Modifier
                                        .clickable { s.removeStream(id) }
                                        .padding(horizontal = 6.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
