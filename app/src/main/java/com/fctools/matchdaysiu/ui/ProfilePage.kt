package com.fctools.matchdaysiu.ui

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fctools.matchdaysiu.common.colorOf
import com.fctools.matchdaysiu.common.compLabel
import com.fctools.matchdaysiu.common.t
import com.fctools.matchdaysiu.common.withAlpha
import com.fctools.matchdaysiu.data.McMatch
import com.fctools.matchdaysiu.data.McNewsItem
import com.fctools.matchdaysiu.model.AppStore
import java.io.File
import java.io.FileOutputStream

private data class AvatarPreset(val key: String, val from: String, val to: String)

private val AVATAR_PRESETS = listOf(
    AvatarPreset("p1", "#F06292", "#AD1457"),
    AvatarPreset("p2", "#4FC3F7", "#1565C0"),
    AvatarPreset("p3", "#81C784", "#1B5E20"),
    AvatarPreset("p4", "#FFB74D", "#E65100"),
    AvatarPreset("p5", "#B39DDB", "#4527A0"),
    AvatarPreset("p6", "#90A4AE", "#263238"),
)

private fun presetOf(key: String): AvatarPreset? = AVATAR_PRESETS.firstOrNull { it.key == key }

private fun cropSquare(context: android.content.Context, uri: Uri, dest: String): Boolean {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val w0 = bounds.outWidth
        val h0 = bounds.outHeight
        if (w0 <= 0 || h0 <= 0) return false
        var sample = 1
        while (w0 / (sample * 2) >= 480 && h0 / (sample * 2) >= 480) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return false
        val w = bmp.width
        val h = bmp.height
        val side = minOf(w, h)
        val x = (w - side) / 2
        val y = (h - side) / 2
        val square = Bitmap.createBitmap(bmp, x, y, side, side)
        val scaled = Bitmap.createScaledBitmap(square, 480, 480, true)
        FileOutputStream(dest).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        if (square !== bmp) square.recycle()
        if (scaled !== square && scaled !== bmp) scaled.recycle()
        bmp.recycle()
        true
    } catch (_: Exception) {
        false
    }
}

private fun copyFile(srcPath: String, destPath: String): Boolean {
    return try {
        File(srcPath).inputStream().use { input ->
            FileOutputStream(destPath).use { out -> input.copyTo(out) }
        }
        true
    } catch (_: Exception) {
        false
    }
}

/** Profile page ("Me"): avatar/nickname, follows, favorites, settings entry and sub-page host. Mirrors `view/ProfilePage.ets`. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ProfilePage() {
    val s = AppStore.get()
    val p = s.themePalette()
    val context = LocalContext.current
    val toast = rememberToast()
    val uiScope = rememberCoroutineScope()

    var settingsPage by remember { mutableStateOf("") }
    var avatarOpen by remember { mutableStateOf(false) }
    var sheetMode by remember { mutableStateOf("avatar") }
    var pendingAvatar by remember { mutableStateOf("") }
    var nickDraft by remember { mutableStateOf("") }
    var favTab by remember { mutableStateOf("match") }
    var followOpen by remember { mutableStateOf(false) }
    var streamSheetOpen by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            uiScope.launch {
                val dest = "${context.filesDir.absolutePath}/avatar_pending.img"
                val ok = withContext(Dispatchers.IO) { cropSquare(context, uri, dest) }
                if (ok) {
                    pendingAvatar = dest
                } else {
                    toast(t("图片处理失败", "Failed to process image"))
                }
            }
        }
    }

    fun openSettings(target: String) {
        settingsPage = when (target) {
            "theme", "look" -> "look"
            "wallpaper" -> "wallpaper"
            "material" -> "material"
            else -> if (target.isEmpty()) "root" else target
        }
    }

    if (settingsPage.isNotEmpty()) {
        BackHandler { settingsPage = "" }
        SettingsPage(
            page = settingsPage,
            onBack = { settingsPage = "" },
            onClose = { settingsPage = "" },
            onNavigate = { next -> openSettings(next) },
        )
        return
    }

    fun commitAvatar() {
        if (pendingAvatar.isEmpty()) return
        val from = pendingAvatar
        uiScope.launch {
            val dest = "${context.filesDir.absolutePath}/avatar.img"
            val ok = withContext(Dispatchers.IO) { copyFile(from, dest) }
            if (ok) {
                s.avatarUri = dest
                s.avatarPreset = ""
                s.saveSettings()
                pendingAvatar = ""
                avatarOpen = false
                toast(t("头像已更新", "Avatar updated"))
            } else {
                toast(t("保存失败", "Failed to save"))
            }
        }
    }

    fun saveNick() {
        s.nickname = nickDraft.trim()
        s.saveSettings()
        avatarOpen = false
        toast(t("昵称已保存", "Nickname saved"))
    }

    fun favMatches(): List<McMatch> {
        val out = ArrayList<McMatch>()
        for (id in s.favMatchIds()) {
            val m = s.matchById(id)
            if (m != null) out.add(m)
        }
        return out
    }

    fun favNews(): List<McNewsItem> {
        val out = ArrayList<McNewsItem>()
        for (id in s.favNewsIds()) {
            val item = s.newsById(id)
            if (item != null) out.add(item)
        }
        return out
    }

    fun openUrl(url: String) {
        if (url.isEmpty()) return
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            toast(t("无法打开链接", "Cannot open link"))
        }
    }

    val profileScroll = rememberScrollState()
    LaunchedEffect(profileScroll) {
        snapshotFlow { profileScroll.isScrollInProgress }.distinctUntilChanged().collect { moving ->
            if (moving) s.noteScrollStart() else s.noteScrollStop()
        }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .verticalScroll(profileScroll)
                .padding(
                    start = 16.dp, end = 16.dp,
                    top = (s.contentTop + 8).dp,
                    bottom = (s.contentBottom + 12).dp,
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(t("我的", "Me"), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink), modifier = Modifier.weight(1f))
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(colorOf(withAlpha(p.card, 0.55)))
                        .border(1.dp, colorOf(withAlpha("#FFFFFF", 0.35)), CircleShape)
                        .clickableNoIndication { openSettings("root") },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = t("设置", "Settings"), tint = colorOf(p.ink), modifier = Modifier.size(18.dp))
                }
            }

            ProfileCard(
                avatarSize = 62.dp,
                avatarModifier = Modifier.clickableNoIndication {
                    pendingAvatar = ""
                    sheetMode = "avatar"
                    avatarOpen = true
                },
                onAvatar = {
                    pendingAvatar = ""
                    sheetMode = "avatar"
                    avatarOpen = true
                },
                onNick = {
                    nickDraft = s.nickname
                    sheetMode = "nick"
                    avatarOpen = true
                },
                onSwitchClub = { s.teamPicker = true },
            )

            ProfileFollowSection(
                followOpen = followOpen,
                onToggleManage = { followOpen = !followOpen },
                onFollowToggle = { id ->
                    if (id == s.homeId) toast(t("主队默认关注", "Your club is always followed")) else s.followToggle(id)
                },
            )

            if (s.favPlayers.isNotEmpty() || s.favCoaches.isNotEmpty()) {
                ProfileExploreFollowSection()
            }

            ProfileFavSection(
                favTab = favTab,
                onFavTab = { favTab = it },
                matches = favMatches(),
                news = favNews(),
                onOpenMatch = { m ->
                    s.pendingMatchId = m.id ?: ""
                    s.module = "fixtures"
                },
                onRemoveMatch = { m -> s.favMatchToggle(m.id ?: "") },
                onOpenNews = { item -> openUrl(item.url ?: "") },
                onRemoveNews = { item, index -> s.favNewsToggle(item.id ?: index.toString()) },
            )

            ProfileMenuSection(onNavigate = { openSettings(it) }, onStreams = { streamSheetOpen = true })

            Text(
                t("数据为编译期快照，联网可更新", "Bundled snapshot, refreshable online"),
                fontSize = 11.sp, color = colorOf(p.muted), textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            )
            Spacer(Modifier.height(16.dp))
        }
    }

    if (avatarOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { avatarOpen = false },
            sheetState = sheetState,
            containerColor = colorOf(p.card),
            contentColor = colorOf(p.ink),
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
                    if (sheetMode == "nick") {
                        NicknameSheet(
                            draft = nickDraft,
                            onChange = { nickDraft = it.take(16) },
                            onCancel = { avatarOpen = false },
                            onSave = { saveNick() },
                        )
                    } else {
                        AvatarSheet(
                            pendingAvatar = pendingAvatar,
                            onPick = {
                                try {
                                    picker.launch("image/*")
                                } catch (_: Exception) {
                                    toast(t("选择图片失败", "Failed to pick image"))
                                }
                            },
                            onCommit = { commitAvatar() },
                            onClose = { avatarOpen = false },
                            onPreset = { key ->
                                s.avatarPreset = key
                                s.avatarUri = ""
                                s.saveSettings()
                                avatarOpen = false
                            },
                            onDefault = {
                                s.avatarPreset = ""
                                s.avatarUri = ""
                                s.saveSettings()
                                avatarOpen = false
                            },
                        )
                    }
                }
            }
        }
    }

    if (streamSheetOpen) {
        StreamManagerSheet(onDismiss = { streamSheetOpen = false })
    }
}

@Composable
private fun ProfileAvatar(size: Dp, modifier: Modifier = Modifier) {
    val s = AppStore.get()
    val p = s.themePalette()
    val preset = if (s.avatarPreset.isNotEmpty()) presetOf(s.avatarPreset) else null
    val shape = CircleShape
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .border(2.dp, colorOf(withAlpha("#FFFFFF", 0.5)), shape),
        contentAlignment = Alignment.Center,
    ) {
        when {
            preset != null -> Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(colorOf(preset.from), colorOf(preset.to)))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(size * 0.5f))
            }
            s.avatarUri.isNotEmpty() -> {
                val bmp = rememberFileBitmap(s.avatarUri)
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(Modifier.fillMaxSize().background(colorOf(p.accentSoft)))
                }
            }
            else -> Box(Modifier.fillMaxSize().background(colorOf(p.accentSoft)), contentAlignment = Alignment.Center) {
                Logo(s.homeId, size * 0.62f)
            }
        }
    }
}

@Composable
private fun ProfileCard(
    avatarSize: Dp,
    avatarModifier: Modifier = Modifier,
    onAvatar: () -> Unit,
    onNick: () -> Unit,
    onSwitchClub: () -> Unit,
) {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(
        modifier = Modifier.fillMaxWidth().cardSurface(s, 18.dp).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ProfileAvatar(avatarSize, avatarModifier)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(s.displayNickname(), fontSize = 19.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (s.homeId.isEmpty()) t("尚未选择主队", "No home team selected") else "${compLabel(s.leagueOfHome())} · ${t("第", "#")}${s.rankOf(s.leagueOfHome(), s.homeId)} · ${s.displayName(s.homeId)}",
                    fontSize = 11.sp, color = colorOf(p.inkSoft), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallAction(t("换头像", "Change avatar"), onAvatar)
            SmallAction(t("改昵称", "Edit name"), onNick)
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(colorOf(withAlpha(p.card, 0.4)))
                    .clickableNoIndication(onSwitchClub)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Logo(s.homeId, 22.dp)
                Text(t("主队", "Club"), fontSize = 11.sp, color = colorOf(p.inkSoft))
            }
        }
    }
}

@Composable
private fun ProfileExploreFollowSection() {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(
        Modifier
            .fillMaxWidth()
            .cardSurface(s, 18.dp)
            .clickable {
                s.exploreTab = "follow"
                s.module = "explore"
            }
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                t("探索关注", "Explore follows"),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = colorOf(p.ink),
                modifier = Modifier.weight(1f),
            )
            Text(t("查看", "View"), fontSize = 11.sp, color = colorOf(p.accent))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProfileFollowCount("${s.favPlayers.size}", t("球员", "Players"), Modifier.weight(1f))
            ProfileFollowCount("${s.favCoaches.size}", t("教练", "Coaches"), Modifier.weight(1f))
            ProfileFollowCount("${s.followList().size}", t("俱乐部", "Clubs"), Modifier.weight(1f))
        }
    }
}

@Composable
private fun ProfileFollowCount(value: String, label: String, modifier: Modifier = Modifier) {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colorOf(s.surfaceSoft()))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
        Text(label, fontSize = 11.sp, color = colorOf(p.muted))
    }
}

@Composable
private fun SmallAction(label: String, onTap: () -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    val interactionSource = remember { MutableInteractionSource() }
    val pressScale = rememberSpringPressScale(interactionSource)
    val tapHaptic = rememberTapHaptic()
    Box(
        Modifier
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .clip(RoundedCornerShape(McTokens.RadiusButton))
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = { tapHaptic(); onTap() },
            )
            .minimumInteractiveComponentSize()
            .height(McTokens.CompactButtonHeight)
            .background(colorOf(p.accentSoft))
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = colorOf(p.accent), maxLines = 1)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileFollowSection(followOpen: Boolean, onToggleManage: () -> Unit, onFollowToggle: (String) -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(
        modifier = Modifier.fillMaxWidth().cardSurface(s, 18.dp).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(t("我的关注 · 球队", "Following · clubs"), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink), modifier = Modifier.weight(1f))
            Text(t("管理", "Manage"), fontSize = 11.sp, color = colorOf(p.accent), modifier = Modifier.clickableNoIndication(onToggleManage))
        }
        Row(
            Modifier.fillMaxWidth().height(64.dp).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (id in s.followList()) {
                val isHome = id == s.homeId
                Column(
                    modifier = Modifier
                        .height(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colorOf(if (isHome) p.accentSoft else withAlpha(p.card, 0.35)))
                        .padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                ) {
                    Logo(id, 28.dp)
                    Text(
                        s.displayName(id), fontSize = 11.sp,
                        color = colorOf(if (isHome) p.accent else p.inkSoft),
                        maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                        modifier = Modifier.width(52.dp),
                    )
                }
            }
        }
        if (followOpen) {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (team in s.teams()) {
                    val id = s.teamIdOf(team)
                    if (id.isEmpty()) continue
                    McChip(
                        label = s.displayName(id),
                        active = s.followList().contains(id),
                        compact = true,
                        onTap = { onFollowToggle(id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileFavSection(
    favTab: String,
    onFavTab: (String) -> Unit,
    matches: List<McMatch>,
    news: List<McNewsItem>,
    onOpenMatch: (McMatch) -> Unit,
    onRemoveMatch: (McMatch) -> Unit,
    onOpenNews: (McNewsItem) -> Unit,
    onRemoveNews: (McNewsItem, Int) -> Unit,
) {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(
        modifier = Modifier.fillMaxWidth().cardSurface(s, 18.dp).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(t("我的收藏", "Saved"), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            McChip(t("比赛场次", "Matches"), active = favTab == "match", compact = true) { onFavTab("match") }
            McChip(t("动态", "News"), active = favTab == "news", compact = true) { onFavTab("news") }
        }
        if (favTab == "match") {
            if (matches.isEmpty()) {
                Text(
                    t("在赛程里左滑任意一场，或长按选择「收藏本场」", "Swipe left on any fixture, or long-press to save it"),
                    fontSize = 11.sp, color = colorOf(p.muted),
                )
            } else {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (m in matches) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickableNoIndication { onOpenMatch(m) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                if (m.is_past ?: false) t("已结束", "FT") else (m.time_cst ?: ""),
                                fontSize = 11.sp, color = colorOf(p.muted), modifier = Modifier.width(52.dp),
                            )
                            Text(
                                "${s.teamLabel(m.home ?: com.fctools.matchdaysiu.data.McTeamRef(id = "", name = ""))} ${m.home_score ?: ""}:${m.away_score ?: ""} ${s.teamLabel(m.away ?: com.fctools.matchdaysiu.data.McTeamRef(id = "", name = ""))}",
                                fontSize = 11.sp, color = colorOf(p.ink), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "×", fontSize = 12.sp, color = colorOf(p.muted),
                                modifier = Modifier.clickableNoIndication { onRemoveMatch(m) }.padding(horizontal = 6.dp),
                            )
                        }
                    }
                }
            }
        } else {
            if (news.isEmpty()) {
                Text(t("在动态页长按一条新闻即可收藏", "Long-press a headline in News to save it"), fontSize = 11.sp, color = colorOf(p.muted))
            } else {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    news.forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickableNoIndication { onOpenNews(item) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                item.headline ?: "", fontSize = 11.sp, color = colorOf(p.ink),
                                maxLines = 2, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "×", fontSize = 12.sp, color = colorOf(p.muted),
                                modifier = Modifier.clickableNoIndication { onRemoveNews(item, index) }.padding(horizontal = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileMenuSection(onNavigate: (String) -> Unit, onStreams: () -> Unit = {}) {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(
        modifier = Modifier.fillMaxWidth().cardSurface(s, 18.dp).padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        ProfileMenuRow("settings", t("设置中心", "Settings"), t("外观 · 通知 · 底栏 · 数据", "Look · alerts · dock · data")) { onNavigate("root") }
        ProfileMenuRow("stream", t("直播链接", "Live stream links"), t("已存 ${s.streamLinks.size} 条 · 粘贴或管理", "${s.streamLinks.size} saved · paste/manage")) { onStreams() }
        ProfileMenuRow("club", t("主队与背景", "Club & wallpaper"), t("壁纸、主队、光晕", "Wallpaper, club, glow")) { onNavigate("wallpaper") }
        ProfileMenuRow("teamdata", t("数据与缓存", "Data & cache"), t("缓存、导出、联网", "Cache, export, live")) { onNavigate("data") }
        ProfileMenuRow("news", t("通知与提醒", "Notifications"), t("开赛、比分、免打扰", "Kickoff, score, quiet")) { onNavigate("notify") }
    }
}

@Composable
private fun ProfileMenuRow(icon: String, title: String, desc: String, onTap: () -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    Row(
        modifier = Modifier.fillMaxWidth().clickableNoIndication(onTap).padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(colorOf(p.accentSoft)),
            contentAlignment = Alignment.Center,
        ) {
            if (icon == "settings") {
                Icon(Icons.Filled.Settings, contentDescription = null, tint = colorOf(p.accent), modifier = Modifier.size(16.dp))
            } else if (icon == "stream") {
                Text("📺", fontSize = 14.sp)
            } else {
                Icon(moduleIcon(icon, true), contentDescription = null, tint = colorOf(p.accent), modifier = Modifier.size(16.dp))
            }
        }
        Text(title, fontSize = 13.sp, color = colorOf(p.ink), modifier = Modifier.weight(1f))
        Text(desc, fontSize = 11.sp, color = colorOf(p.muted), maxLines = 1)
        Text("›", fontSize = 15.sp, color = colorOf(p.muted))
    }
}

@Composable
private fun NicknameSheet(draft: String, onChange: (String) -> Unit, onCancel: () -> Unit, onSave: () -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(t("修改昵称", "Edit nickname"), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
        Box(
            Modifier
                .fillMaxWidth()
                .height(42.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colorOf(p.cardSoft))
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicTextField(
                value = draft,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(fontSize = 13.sp, color = colorOf(p.ink)),
                cursorBrush = SolidColor(colorOf(p.accent)),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    if (draft.isEmpty()) Text(t("输入昵称", "Your nickname"), fontSize = 13.sp, color = colorOf(p.muted))
                    inner()
                },
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SheetButton(t("取消", "Cancel"), primary = false, modifier = Modifier.weight(1f), onTap = onCancel)
            SheetButton(t("保存", "Save"), primary = true, modifier = Modifier.weight(1f), onTap = onSave)
        }
    }
}

@Composable
private fun AvatarSheet(
    pendingAvatar: String,
    onPick: () -> Unit,
    onCommit: () -> Unit,
    onClose: () -> Unit,
    onPreset: (String) -> Unit,
    onDefault: () -> Unit,
) {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(t("头像", "Avatar"), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (pendingAvatar.isNotEmpty()) {
                val bmp = rememberFileBitmap(pendingAvatar)
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(96.dp).clip(CircleShape).border(2.dp, colorOf(withAlpha("#FFFFFF", 0.6)), CircleShape),
                    )
                }
                Text(t("圆形裁剪预览", "Circular crop preview"), fontSize = 11.sp, color = colorOf(p.muted))
            } else {
                ProfileAvatar(96.dp)
                Text(t("当前头像", "Current avatar"), fontSize = 11.sp, color = colorOf(p.muted))
            }
        }
        if (pendingAvatar.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SheetButton(t("重选", "Pick again"), primary = false, modifier = Modifier.weight(1f), onTap = onPick)
                SheetButton(t("保存头像", "Save avatar"), primary = true, modifier = Modifier.weight(1f), onTap = onCommit)
            }
        } else {
            Text(t("内置头像", "Built-in"), fontSize = 11.sp, color = colorOf(p.inkSoft), modifier = Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                for (preset in AVATAR_PRESETS) {
                    val selected = s.avatarPreset == preset.key
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(colorOf(preset.from), colorOf(preset.to))))
                            .then(if (selected) Modifier.border(2.dp, colorOf(withAlpha("#FFFFFF", 0.9)), CircleShape) else Modifier)
                            .clickableNoIndication { onPreset(preset.key) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
                val defaultSelected = s.avatarUri.isEmpty() && s.avatarPreset.isEmpty()
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colorOf(p.accentSoft))
                        .then(if (defaultSelected) Modifier.border(2.dp, colorOf(withAlpha("#FFFFFF", 0.9)), CircleShape) else Modifier)
                        .clickableNoIndication(onDefault),
                    contentAlignment = Alignment.Center,
                ) {
                    Logo(s.homeId, 28.dp)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SheetButton(t("从相册选择（圆形裁剪）", "Pick from gallery (circular crop)"), primary = false, modifier = Modifier.weight(1f), onTap = onPick)
                SheetButton(t("关闭", "Close"), primary = true, onTap = onClose)
            }
        }
    }
}

@Composable
private fun SheetButton(label: String, primary: Boolean, modifier: Modifier = Modifier, onTap: () -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    val shape = RoundedCornerShape(McTokens.RadiusButton)
    val interactionSource = remember { MutableInteractionSource() }
    val pressScale = rememberSpringPressScale(interactionSource)
    val tapHaptic = rememberTapHaptic()
    Box(
        modifier = modifier
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = { tapHaptic(); onTap() },
            )
            .minimumInteractiveComponentSize()
            .height(McTokens.ButtonHeight)
            .background(colorOf(if (primary) p.accent else p.cardSoft))
            .border(1.dp, colorOf(if (primary) p.accent else p.line), shape)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = McTokens.FontLabel, fontWeight = FontWeight.Medium, color = if (primary) Color.White else colorOf(p.ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
