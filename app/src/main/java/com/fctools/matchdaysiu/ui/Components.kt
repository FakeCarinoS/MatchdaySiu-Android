package com.fctools.matchdaysiu.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.InsertChart
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.fctools.matchdaysiu.common.colorOf
import com.fctools.matchdaysiu.common.compLabel
import com.fctools.matchdaysiu.common.t
import com.fctools.matchdaysiu.common.withAlpha
import com.fctools.matchdaysiu.data.McPlayer
import com.fctools.matchdaysiu.model.AppStore
import com.fctools.matchdaysiu.service.IcsExport
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------------------
// Small helpers
// ---------------------------------------------------------------------------

fun Modifier.clickableNoIndication(onClick: () -> Unit): Modifier = composed {
    clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onClick,
    )
}

/** Rounded card with the store's adaptive surface / edge colours. */
fun Modifier.cardSurface(s: AppStore, radius: Dp = 16.dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return this
        .clip(shape)
        .background(colorOf(s.surface()), shape)
        .border(1.dp, colorOf(s.edgeColor()), shape)
}

/** Flat soft panel (no border) using the store's soft surface. */
fun Modifier.softSurface(s: AppStore, radius: Dp = 12.dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return this.clip(shape).background(colorOf(s.surfaceSoft()), shape)
}

fun copyToClipboard(context: Context, text: String) {
    try {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("matchday", text))
    } catch (_: Exception) {
    }
}

fun showToast(context: Context, message: String) {
    try {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    } catch (_: Exception) {
    }
}

@Composable
fun rememberToast(): (String) -> Unit {
    val ctx = LocalContext.current
    return remember(ctx) { { msg: String -> showToast(ctx, msg) } }
}

object TeamLogos {
    // Bound the cache by bytes rather than bitmap count.
    private val cache = object : LruCache<String, Bitmap>(6 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun peek(teamId: String): Bitmap? = if (teamId.isEmpty()) null else cache.get(teamId)

    suspend fun load(context: Context, teamId: String): Bitmap? {
        if (teamId.isEmpty()) return null
        cache.get(teamId)?.let { return it }
        val bmp = withContext(Dispatchers.IO) {
            try {
                context.applicationContext.assets.open("logos_small/$teamId.png").use {
                    BitmapFactory.decodeStream(it)
                }
            } catch (_: Exception) {
                null
            }
        } ?: return null
        cache.put(teamId, bmp)
        return bmp
    }
}

/** Decode a local image file off the main thread; returns null until it lands. */
@Composable
fun rememberFileBitmap(path: String): Bitmap? {
    val file = path.removePrefix("file://")
    val bmp by produceState<Bitmap?>(initialValue = null, file) {
        value = null
        if (file.isNotEmpty()) {
            value = withContext(Dispatchers.IO) {
                runCatching { BitmapFactory.decodeFile(file) }.getOrNull()
            }
        }
    }
    return bmp
}

@Composable
fun Logo(id: String, size: Dp, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val bmp by produceState<Bitmap?>(initialValue = TeamLogos.peek(id), id, ctx) {
        value = TeamLogos.peek(id)
        value = TeamLogos.load(ctx, id)
    }
    val logo = bmp
    if (logo != null) {
        Image(
            bitmap = logo.asImageBitmap(),
            contentDescription = null,
            modifier = modifier.size(size),
            contentScale = ContentScale.Fit,
        )
    } else {
        Spacer(modifier.size(size))
    }
}

/** Decodes base64 `data:image/...` photo URIs bundled in the photo shards. */
object PlayerPhotos {
    // Photos are much larger than team crests; cap the decoded pixels at 12 MB.
    private val cache = object : LruCache<String, Bitmap>(12 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun peek(dataUri: String): Bitmap? {
        if (!dataUri.startsWith("data:image")) return null
        return cache.get(dataUri)
    }

    suspend fun decode(dataUri: String): Bitmap? {
        if (!dataUri.startsWith("data:image")) return null
        cache.get(dataUri)?.let { return it }
        val idx = dataUri.indexOf("base64,")
        if (idx < 0) return null
        val bmp = withContext(Dispatchers.Default) {
            try {
                val bytes = android.util.Base64.decode(dataUri.substring(idx + 7), android.util.Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } catch (_: Exception) {
                null
            }
        } ?: return null
        cache.put(dataUri, bmp)
        return bmp
    }
}

/** Circular player photo from the live photo map (keyed by photo id), falling back to the short-name initial. */
@Composable
fun PlayerPhoto(
    id: String,
    name: String,
    size: Dp,
    modifier: Modifier = Modifier,
    borderColor: Color = Color.Transparent,
    initialColor: Color = colorOf("#1E2B24"),
    initialBg: Color = Color.White.copy(alpha = 0.92f),
) {
    val s = AppStore.get()
    val url = s.photoUrl(id)
    val shape = CircleShape
    val base = modifier.size(size).clip(shape)
    val withBorder = if (borderColor != Color.Transparent) base.border(1.5.dp, borderColor, shape) else base
    val isData = url.startsWith("data:")
    val bmp by produceState<Bitmap?>(
        initialValue = if (isData) PlayerPhotos.peek(url) else null,
        url,
    ) {
        value = if (isData) PlayerPhotos.peek(url) else null
        if (isData) value = PlayerPhotos.decode(url)
    }
    val photo = bmp
    if (photo != null) {
        Image(
            bitmap = photo.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = withBorder,
        )
    } else if (url.isNotEmpty() && !isData) {
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = withBorder,
        )
    } else {
        Box(withBorder.background(initialBg), contentAlignment = Alignment.Center) {
            Text(
                s.playerShort(id, name).take(1),
                fontSize = (size.value * 0.38f).sp,
                color = initialColor,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Module icons (filled for active, outlined otherwise)
// ---------------------------------------------------------------------------

fun moduleIcon(key: String, filled: Boolean): ImageVector = when (key) {
    "home" -> if (filled) Icons.Filled.Home else Icons.Outlined.Home
    "fixtures" -> if (filled) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
    "standings" -> if (filled) Icons.Filled.Leaderboard else Icons.Outlined.Leaderboard
    "squad" -> if (filled) Icons.Filled.Groups else Icons.Outlined.Groups
    "teamdata" -> if (filled) Icons.Filled.InsertChart else Icons.Outlined.InsertChart
    "club" -> if (filled) Icons.Filled.EmojiEvents else Icons.Outlined.EmojiEvents
    "news" -> if (filled) Icons.Filled.RssFeed else Icons.Outlined.RssFeed
    "explore" -> if (filled) Icons.Filled.Search else Icons.Outlined.Search
    else -> if (filled) Icons.Filled.Person else Icons.Outlined.Person
}

// ---------------------------------------------------------------------------
// Shared UI pieces (ClubHero / McChip)
// ---------------------------------------------------------------------------

@Composable
fun ClubHero() {
    val s = AppStore.get()
    val p = s.themePalette()
    if (s.homeId.isEmpty()) {
        Column(
            Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(t("暂无主队", "No home team"), fontSize = 26.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
            Text(
                t("从五大联赛 96 支球队中选择一支作为主队", "Pick a home team from 96 clubs in the top five leagues"),
                fontSize = 11.sp, color = colorOf(p.muted),
            )
        }
        return
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Logo(s.homeId, 40.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                s.displayName(s.homeId),
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = colorOf(p.ink),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${compLabel(s.leagueOfHome())} · ${t("第", "Rank ")}${s.homeTeam()?.rank ?: 0} · ${s.homeTeam()?.pts ?: 0}${t("分", " pts")}",
                fontSize = 11.sp,
                color = colorOf(p.muted),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(colorOf(p.chip))
                .border(1.dp, colorOf(s.edgeColor()), RoundedCornerShape(10.dp))
                .clickable { s.teamPicker = true }
                .padding(horizontal = 12.dp, vertical = 7.dp),
        ) {
            Text(t("切换主队", "Switch club"), fontSize = 11.sp, color = colorOf(p.inkSoft))
        }
    }
}

@Composable
fun McChip(
    label: String,
    active: Boolean = false,
    variant: String = "pill",
    tone: String = "",
    compact: Boolean = false,
    modifier: Modifier = Modifier,
    onTap: () -> Unit = {},
) {
    val s = AppStore.get()
    val p = s.themePalette()
    val toneColor = if (tone.isNotEmpty()) tone else p.accent
    val radius = if (variant == "segment") McTokens.RadiusChipSegment else McTokens.RadiusChip
    val shape = RoundedCornerShape(radius)
    val bg by animateColorAsState(
        targetValue = if (active) colorOf(toneColor) else colorOf(p.chip), label = "chipBg",
    )
    val fg by animateColorAsState(
        targetValue = if (active) Color.White else colorOf(p.inkSoft), label = "chipFg",
    )
    val borderColor = if (active) colorOf(withAlpha("#FFFFFF", 0.34)) else colorOf(withAlpha(p.ink, 0.06))
    val interactionSource = remember { MutableInteractionSource() }
    val pressScale = rememberSpringPressScale(interactionSource)
    val tapHaptic = rememberTapHaptic()
    Box(
        modifier
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = { tapHaptic(); onTap() },
            )
            .minimumInteractiveComponentSize()
            .height(if (compact) McTokens.ChipHeightCompact else McTokens.ChipHeight)
            .background(bg, shape)
            .border(1.dp, borderColor, shape)
            .padding(
                horizontal = if (compact) 10.dp else 13.dp,
                vertical = 0.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            fontSize = if (compact) 11.sp else 12.sp,
            fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
            color = fg,
            maxLines = 1,
        )
    }
}

/** Small jersey-number badge shown at the bottom-right of mini-pitch player avatars. */
@Composable
fun JerseyBadge(jersey: String, compact: Boolean = true, modifier: Modifier = Modifier) {
    if (jersey.isEmpty()) return
    val shape = RoundedCornerShape(if (compact) 7.dp else 8.dp)
    Box(
        modifier = modifier
            .defaultMinSize(
                minWidth = if (compact) 15.dp else 18.dp,
                minHeight = if (compact) 13.dp else 15.dp,
            )
            .clip(shape)
            .background(colorOf(withAlpha("#000000", 0.68)))
            .padding(horizontal = if (compact) 3.dp else 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            jersey,
            fontSize = if (compact) 7.5.sp else 9.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
        )
    }
}

@Composable
fun McChipRow(
    labels: List<String>,
    actives: List<Boolean>,
    variant: String = "pill",
    scrollable: Boolean = true,
    onPick: (Int) -> Unit,
) {
    val rowMod = if (scrollable) Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()) else Modifier.fillMaxWidth()
    Row(modifier = rowMod, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        labels.forEachIndexed { index, label ->
            McChip(label = label, active = actives.getOrElse(index) { false }, variant = variant) {
                onPick(index)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Scroll + list helpers
// ---------------------------------------------------------------------------

/** Notifies the store while a list is being scrolled so the floating dock can collapse. */
@Composable
fun CollapseOnScroll(state: LazyListState) {
    val s = AppStore.get()
    LaunchedEffect(state) {
        snapshotFlowOf { state.isScrollInProgress }.distinctUntilChanged().collect { scrolling ->
            if (scrolling) s.noteScrollStart() else s.noteScrollStop()
        }
    }
}

private fun <T> snapshotFlowOf(block: () -> T) = androidx.compose.runtime.snapshotFlow(block)

/** Standard page LazyColumn using the store's top/bottom content insets (12 + contentTop / contentBottom). */
@Composable
fun ScreenLazyColumn(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    horizontalPadding: Dp = 16.dp,
    topExtra: Dp = 12.dp,
    bottomExtra: Dp = 12.dp,
    spacing: Dp = 10.dp,
    content: LazyListScope.() -> Unit,
) {
    val s = AppStore.get()
    CollapseOnScroll(state)
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = state,
        contentPadding = PaddingValues(
            start = horizontalPadding,
            end = horizontalPadding,
            top = (s.contentTop + topExtra.value).dp,
            bottom = (s.contentBottom + bottomExtra.value).dp,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}

// ---------------------------------------------------------------------------
// Dialogs
// ---------------------------------------------------------------------------

/** Simple stacked-button alert dialog (title + message + action buttons). */
@Composable
fun McAlert(
    title: String,
    message: String,
    buttons: List<Pair<String, () -> Unit>>,
    onDismiss: () -> Unit,
) {
    val s = AppStore.get()
    val p = s.themePalette()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colorOf(p.card),
        title = { Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink)) },
        text = {
            if (message.isNotEmpty()) {
                Text(message, fontSize = 13.sp, color = colorOf(p.inkSoft), lineHeight = 19.sp)
            }
        },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                buttons.forEach { (label, action) ->
                    TextButton(onClick = action) {
                        Text(label, fontSize = 13.sp, color = colorOf(p.accent), fontWeight = FontWeight.Medium)
                    }
                }
            }
        },
    )
}

// ---------------------------------------------------------------------------
// .ics export (SAF)
// ---------------------------------------------------------------------------

data class IcsOptions(
    val includePast: Boolean = false,
    val scope: String = "home",
    val remind: Boolean = true,
)

class IcsExportUi(
    val showDialog: State<Boolean>,
    val ask: () -> Unit,
    val pick: (IcsOptions) -> Unit,
    val dismiss: () -> Unit,
    val options: State<IcsOptions>,
    val update: (IcsOptions) -> Unit,
)

@Composable
fun rememberIcsExport(): IcsExportUi {
    val context = LocalContext.current
    val s = AppStore.get()
    val options = remember { mutableStateOf(IcsOptions()) }
    val showDialog = remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/calendar")) { uri ->
        if (uri == null) {
            showToast(context, IcsExport.resultMessage("cancel"))
        } else {
            CoroutineScope(Dispatchers.Main.immediate).launch {
                val opt = options.value
                val result = withContext(Dispatchers.IO) {
                    IcsExport.writeToUri(context, s, uri, opt.includePast, opt.scope, opt.remind)
                }
                showToast(context, IcsExport.resultMessage(result))
            }
        }
    }
    return remember {
        IcsExportUi(
            showDialog = showDialog,
            ask = { showDialog.value = true },
            pick = { opt ->
                options.value = opt
                showDialog.value = false
                try {
                    launcher.launch(IcsExport.suggestedName(s, opt.scope, opt.includePast))
                } catch (_: Exception) {
                    showToast(context, IcsExport.resultMessage("fail"))
                }
            },
            dismiss = { showDialog.value = false },
            options = options,
            update = { options.value = it },
        )
    }
}

/** Export options dialog: remembers the last scope/range/reminder choice for this page. */
@Composable
fun IcsExportDialogHost(ui: IcsExportUi) {
    if (!ui.showDialog.value) return
    val s = AppStore.get()
    val p = s.themePalette()
    val opt = ui.options.value
    AlertDialog(
        onDismissRequest = { ui.dismiss() },
        containerColor = colorOf(p.card),
        title = {
            Text(t("导出日历", "Export calendar"), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(t("赛程范围", "Matches"), fontSize = 12.sp, color = colorOf(p.muted))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    McChip(t("主队赛程", "My team"), active = opt.scope == "home", compact = true) { ui.update(opt.copy(scope = "home")) }
                    McChip(t("全部赛事", "All leagues"), active = opt.scope == "all", compact = true) { ui.update(opt.copy(scope = "all")) }
                }
                Text(t("时间范围", "Time range"), fontSize = 12.sp, color = colorOf(p.muted))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    McChip(t("仅未开赛", "Upcoming only"), active = !opt.includePast, compact = true) { ui.update(opt.copy(includePast = false)) }
                    McChip(t("全部（含已结束）", "All (with results)"), active = opt.includePast, compact = true) { ui.update(opt.copy(includePast = true)) }
                }
                Text(t("开球提醒", "Reminder"), fontSize = 12.sp, color = colorOf(p.muted))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    McChip(t("带提醒", "With reminders"), active = opt.remind, compact = true) { ui.update(opt.copy(remind = true)) }
                    McChip(t("不带提醒", "No reminders"), active = !opt.remind, compact = true) { ui.update(opt.copy(remind = false)) }
                }
                if (opt.scope == "all") {
                    Text(
                        t(
                            "将导出七项赛事的全部场次（含英冠 552 场），文件会更大。",
                            "Exports all fixtures across seven competitions (including 552 Championship matches); the file will be larger.",
                        ),
                        fontSize = 11.sp, color = colorOf(p.muted), lineHeight = 15.sp,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { ui.pick(opt) }) {
                Text(t("导出", "Export"), fontSize = 13.sp, color = colorOf(p.accent), fontWeight = FontWeight.Medium)
            }
        },
        dismissButton = {
            TextButton(onClick = { ui.dismiss() }) {
                Text(t("取消", "Cancel"), fontSize = 13.sp, color = colorOf(p.muted))
            }
        },
    )
}

/**
 * Custom display-name editor for one player. Mirrors harmony `view/PlayerRenamePanel.ets`:
 * prefills the currently displayed name, saves a local override, offers restore-to-default.
 */
@Composable
fun PlayerRenameDialog(player: McPlayer, onDismiss: () -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    val id = player.id ?: ""
    val fallback = player.name ?: ""
    val current = s.customNameFor(id, fallback)
    var draft by remember(id) { mutableStateOf(s.playerName(id, fallback)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(t("自定义叫法", "Custom display name"), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "${t("原英文名", "English name")} · $fallback",
                    fontSize = 11.sp, color = colorOf(p.muted),
                )
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(24) },
                    placeholder = { Text(t("输入显示名称", "Enter display name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    t(
                        "仅保存在本机，中英文界面都会使用该叫法；留空保存会恢复默认名称。",
                        "Saved locally and used in both Chinese and English UI; save empty to restore the default name.",
                    ),
                    fontSize = 11.sp, color = colorOf(p.muted),
                )
                if (current.isNotEmpty()) {
                    Text(
                        t("恢复默认叫法", "Use default name"),
                        fontSize = 11.sp, color = colorOf(p.accent),
                        modifier = Modifier.clickable {
                            s.clearCustomPlayerName(id, fallback)
                            onDismiss()
                        },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                s.setCustomPlayerName(id, fallback, draft)
                onDismiss()
            }) { Text(t("保存", "Save")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t("取消", "Cancel")) } },
    )
}
