package com.fctools.matchdaysiu.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fctools.matchdaysiu.common.AppInfo
import com.fctools.matchdaysiu.common.colorOf
import com.fctools.matchdaysiu.common.moduleLabel
import com.fctools.matchdaysiu.common.t
import com.fctools.matchdaysiu.common.withAlpha
import com.fctools.matchdaysiu.model.AppStore
import com.fctools.matchdaysiu.model.MODULES
import com.fctools.matchdaysiu.service.Live
import com.fctools.matchdaysiu.service.LiveWatch
import com.fctools.matchdaysiu.service.Notify
import com.fctools.matchdaysiu.service.ReminderService
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

private fun fmtSize(bytes: Long): String {
    if (bytes <= 0) return "0 KB"
    if (bytes < 1024 * 1024) return "${maxOf(1L, Math.round(bytes / 1024.0))} KB"
    return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
}

private fun pageTitle(page: String): String = when (page) {
    "look", "theme" -> t("主题与语言", "Theme & language")
    "wallpaper" -> t("壁纸与主队", "Wallpaper")
    "material" -> t("磨砂与材质", "Frosted glass")
    "notify" -> t("通知与提醒", "Notifications")
    "dock" -> t("导航与底栏", "Navigation & dock")
    "names" -> t("球员叫法", "Player names")
    "data" -> t("数据与存储", "Data & storage")
    "live" -> t("数据更新", "Data updates")
    "about" -> t("关于", "About")
    else -> t("设置中心", "Settings")
}

private fun navSummary(s: AppStore): String {
    val mode = when (s.navMode) {
        "rail" -> t("侧边栏", "Side bar")
        "dock" -> t("底栏", "Dock")
        else -> t("自动", "Auto")
    }
    val dockMode = when (s.dockMode) {
        "orb" -> t("仅悬浮球", "Orb")
        "dock" -> t("仅底栏", "Dock")
        else -> t("智能收纳", "Smart")
    }
    return if (s.navMode == "rail") mode else "$mode · $dockMode · ${s.dockList().size}${t(" 项", " items")}"
}

/** Settings center: root index + look / wallpaper / material / notify / dock / live / data / about sub-pages. Mirrors `view/SettingsPage.ets`. */
@Composable
fun SettingsPage(
    page: String,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onNavigate: (String) -> Unit,
) {
    val s = AppStore.get()
    val p = s.themePalette()
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .padding(
                    start = 16.dp, end = 16.dp,
                    top = (s.contentTop + 8).dp,
                    bottom = (s.contentBottom + 12).dp,
                ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colorOf(p.chip))
                        .clickableNoIndication(onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("←", fontSize = 16.sp, color = colorOf(p.ink))
                }
                Text(
                    pageTitle(page),
                    fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink),
                    modifier = Modifier.weight(1f),
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (page) {
                    "look", "theme" -> LookSettings(s)
                    "wallpaper" -> WallpaperSettings(s)
                    "material" -> MaterialSettings(s)
                    "notify" -> NotifySettings(s)
                    "dock" -> DockSettings(s)
                    "names" -> NamesSettings(s)
                    "live" -> LiveSettings(s)
                    "data" -> DataSettings(s)
                    "about" -> AboutSettings()
                    else -> SettingsRoot(s, onNavigate)
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Shared building blocks
// ---------------------------------------------------------------------------

@Composable
private fun NamesSettings(s: AppStore) {
    val toast = rememberToast()
    var confirmAll by remember { mutableStateOf(false) }
    SectionTitle(t("球员叫法", "Player names"), t("仅保存在本机", "Local only"))
    val list = s.customNameList()
    if (list.isEmpty()) {
        SettingsCard {
            Text(
                t(
                    "还没有自定义叫法。打开球员卡片，点名字旁的“改叫法”即可添加。",
                    "No custom names yet. Open a player card and tap Rename to add one.",
                ),
                fontSize = 12.sp, color = colorOf(s.themePalette().muted),
            )
        }
    } else {
        SettingsCard {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                list.forEach { item ->
                    Row(
                        Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                item.display,
                                fontSize = 13.sp, fontWeight = FontWeight.Medium,
                                color = colorOf(s.themePalette().ink),
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                if (item.source.isNotEmpty()) item.source else item.aliasKey,
                                fontSize = 11.sp, color = colorOf(s.themePalette().muted),
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            t("恢复默认", "Use default"),
                            fontSize = 11.sp, color = colorOf(s.themePalette().accent),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(colorOf(s.themePalette().accentSoft))
                                .clickable {
                                    s.clearCustomPlayerName(item.id, item.source)
                                    toast(t("已恢复默认叫法", "Default name restored"))
                                }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }
        Text(
            t("恢复全部默认叫法", "Restore all default names"),
            fontSize = 11.sp, color = colorOf(s.themePalette().accent),
            modifier = Modifier
                .clickable { confirmAll = true }
                .padding(horizontal = 4.dp, vertical = 6.dp),
        )
    }
    if (confirmAll) {
        AlertDialog(
            onDismissRequest = { confirmAll = false },
            title = { Text(t("恢复全部默认叫法", "Restore all default names")) },
            text = {
                Text(t("将清除所有自定义球员叫法，操作不可撤销。", "All custom player display names will be removed. This cannot be undone."))
            },
            confirmButton = {
                TextButton(onClick = {
                    s.clearAllCustomNames()
                    confirmAll = false
                    toast(t("已恢复全部默认叫法", "All default names restored"))
                }) { Text(t("确认", "Confirm")) }
            },
            dismissButton = { TextButton(onClick = { confirmAll = false }) { Text(t("取消", "Cancel")) } },
        )
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    // (shared card container)
    val s = AppStore.get()
    Box(Modifier.fillMaxWidth().cardSurface(s, 18.dp)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) { content() }
    }
}

@Composable
private fun SectionTitle(title: String, trailing: String = "") {
    val s = AppStore.get()
    val p = s.themePalette()
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colorOf(p.muted), modifier = Modifier.weight(1f))
        if (trailing.isNotEmpty()) {
            Text(trailing, fontSize = 11.sp, color = colorOf(p.muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SettingsSwitchRow(title: String, desc: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 13.sp, color = colorOf(p.ink))
            if (desc.isNotEmpty()) {
                Text(desc, fontSize = 11.sp, color = colorOf(p.muted), lineHeight = 14.sp)
            }
        }
        ElasticSwitch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun EntryRow(key: String, title: String, desc: String, onTap: () -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    Row(
        modifier = Modifier.fillMaxWidth().clickableNoIndication(onTap).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, fontSize = 13.sp, color = colorOf(p.ink), modifier = Modifier.weight(1f))
        Text(desc, fontSize = 11.sp, color = colorOf(p.muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("›", fontSize = 15.sp, color = colorOf(p.muted))
    }
}

@Composable
private fun ActionButton(label: String, primary: Boolean = false, modifier: Modifier = Modifier, enabled: Boolean = true, onTap: () -> Unit) {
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
                enabled = enabled,
                onClick = { tapHaptic(); onTap() },
            )
            .minimumInteractiveComponentSize()
            .height(McTokens.ButtonHeight)
            .background(colorOf(if (primary) p.accent else p.cardSoft))
            .border(1.dp, colorOf(if (primary) p.accent else p.line), shape)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            fontSize = McTokens.FontLabel,
            fontWeight = FontWeight.Medium,
            color = if (primary) Color.White else colorOf(p.ink),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

@Composable
private fun GlassSlider(value: Float, min: Float, max: Float, onChange: (Float) -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    Slider(
        value = value.coerceIn(min, max),
        onValueChange = onChange,
        valueRange = min..max,
        colors = SliderDefaults.colors(
            thumbColor = colorOf(p.accent),
            activeTrackColor = colorOf(p.accent),
            inactiveTrackColor = colorOf(withAlpha(p.muted, 0.25)),
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

// ---------------------------------------------------------------------------
// Root
// ---------------------------------------------------------------------------

@Composable
private fun SettingsRoot(s: AppStore, onNavigate: (String) -> Unit) {
    val cacheTotal = remember { fmtSize(s.cacheTotal()) }
    val provider = s.provider
    val providerLabel = when (provider) {
        "espn" -> t("仅 ESPN", "ESPN only")
        "mirror" -> t("镜像优先", "Mirror first")
        else -> t("自动降级", "Auto fallback")
    }
    val liveSummary = if (!s.netRefresh) "${t("已关闭", "Off")} · $providerLabel" else "$providerLabel · ${s.refreshMinutes}${t(" 分钟", " min")}"
    var onCount = 0
    if (s.notifyMatch) onCount += 1
    if (s.notifyScore) onCount += 1
    if (s.notifyNews) onCount += 1

    SectionTitle(t("外观", "Appearance"))
    SettingsCard {
        EntryRow("look", t("主题与语言", "Theme & language"), t("配色、语言、字体", "Palette, language, text")) { onNavigate("look") }
        EntryRow("wallpaper", t("壁纸与主队", "Wallpaper & club"), if (s.bgUri.isNotEmpty()) t("已设壁纸", "Custom photo") else t("默认渐变", "Default")) { onNavigate("wallpaper") }
        EntryRow("material", t("磨砂与材质", "Frosted glass"), "${s.glassStrength}%") { onNavigate("material") }
        EntryRow("names", t("球员叫法", "Player names"), t("自定义显示名称", "Custom display names")) { onNavigate("names") }
    }
    SectionTitle(t("导航与通知", "Navigation & alerts"))
    SettingsCard {
        EntryRow("dock", t("导航与底栏", "Navigation & dock"), navSummary(s)) { onNavigate("dock") }
        EntryRow("notify", t("通知与提醒", "Notifications & alerts"), "$onCount/3 ${t("开启", "on")}") { onNavigate("notify") }
    }
    SectionTitle(t("数据", "Data"))
    SettingsCard {
        EntryRow("live", t("数据更新", "Data updates"), liveSummary) { onNavigate("live") }
        EntryRow("data", t("数据与存储", "Data & storage"), cacheTotal) { onNavigate("data") }
    }
    SectionTitle(t("关于", "About"))
    SettingsCard {
        EntryRow("about", t("关于 MatchdaySiu", "About MatchdaySiu"), "v${AppInfo.APP_VERSION}") { onNavigate("about") }
    }
    Text(
        t("所有修改即时生效并自动保存", "Changes apply instantly and are saved"),
        fontSize = 11.sp, color = colorOf(s.themePalette().muted), textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    )
}

// ---------------------------------------------------------------------------
// Look / theme / language / font
// ---------------------------------------------------------------------------

@Composable
private fun LookSettings(s: AppStore) {
    val p = s.themePalette()
    SectionTitle(t("语言", "Language"), t("当前生效：", "Active: ") + if (s.lang == "en") "English" else "简体中文")
    SettingsCard {
        ChipRow {
            McChip("简体中文", active = s.lang != "en", compact = true) {
                s.lang = "zh"; s.saveSettings()
            }
            McChip("English", active = s.lang == "en", compact = true) {
                s.lang = "en"; s.saveSettings()
            }
        }
    }

    SectionTitle(t("配色", "Palette"), t("深色主题下自动切换状态栏图标颜色", "Status bar icons follow the theme"))
    val themes = listOf(
        Triple("paper", t("云白 · 蓝", "Cloud"), arrayOf("#F1F3F5", "#FFFFFF", "#0A59F7")),
        Triple("dynyou", t("系统取色 · You", "Material You"), arrayOf("#E8F0FE", "#FFFFFF", "#0A59F7")),
        Triple("mist", t("青碧 · 绿", "Teal"), arrayOf("#EDF3F2", "#FFFFFF", "#0F766E")),
        Triple("night", t("夜幕 · 深", "Night"), arrayOf("#000000", "#1C1C1E", "#4C8DFF")),
        Triple("sand", t("米黄 · 暖", "Sand"), arrayOf("#F6F1E4", "#FFFCF4", "#A8761E")),
        Triple("fog", t("雾灰 · 冷", "Fog"), arrayOf("#EEF0F2", "#FFFFFF", "#4A6B8A")),
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (row in themes.chunked(2)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (item in row) {
                    val active = s.theme == item.first
                    val colors = item.third
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colorOf(colors[1]))
                            .border(if (active) 2.dp else 1.dp, colorOf(if (active) p.accent else s.edgeColor()), RoundedCornerShape(14.dp))
                            .clickableNoIndication {
                                s.theme = item.first
                                s.saveSettings()
                            }
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.size(18.dp).clip(CircleShape).background(colorOf(colors[0])).border(1.dp, colorOf(withAlpha("#000000", 0.08)), CircleShape))
                            Box(Modifier.size(18.dp).clip(CircleShape).background(colorOf(colors[1])).border(1.dp, colorOf(withAlpha("#000000", 0.12)), CircleShape))
                            Box(Modifier.size(18.dp).clip(CircleShape).background(colorOf(colors[2])))
                        }
                        Text(item.second, fontSize = 11.sp, color = colorOf(if (item.first == "night") "#FFFFFF" else "#1B1F24"))
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }

    SectionTitle(t("字号", "Text size"), t("整页文字等比缩放，立即生效", "Scales all text in the app instantly"))
    SettingsCard {
        ChipRow {
            McChip(t("小", "Small"), active = Math.abs(s.fontScale - 0.9f) < 0.001f, compact = true) { s.applyFontScale(0.9f) }
            McChip(t("标准", "Default"), active = Math.abs(s.fontScale - 1f) < 0.001f, compact = true) { s.applyFontScale(1f) }
            McChip(t("大", "Large"), active = Math.abs(s.fontScale - 1.1f) < 0.001f, compact = true) { s.applyFontScale(1.1f) }
            McChip(t("特大", "Largest"), active = Math.abs(s.fontScale - 1.2f) < 0.001f, compact = true) { s.applyFontScale(1.2f) }
        }
        SettingsSwitchRow(t("主题跟随系统", "Follow system theme"), "", s.autoTheme) { value ->
            s.autoTheme = value
            if (value) {
                s.theme = "paper"
            }
            s.saveSettings()
        }
    }
}

// ---------------------------------------------------------------------------
// Wallpaper & club
// ---------------------------------------------------------------------------

@Composable
private fun WallpaperSettings(s: AppStore) {
    val p = s.themePalette()
    val context = LocalContext.current
    val toast = rememberToast()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                val dest = "${context.filesDir.absolutePath}/background.img"
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { out -> input.copyTo(out) }
                }
                s.setBackground(dest)
                s.saveSettings()
                toast(t("壁纸已更新", "Wallpaper updated"))
            } catch (_: Exception) {
                toast(t("选择图片失败", "Failed to pick image"))
            }
        }
    }

    SectionTitle(t("自定义底色", "Custom background"), if (s.bgUri.isNotEmpty()) t("使用中", "Active") else "")
    SettingsCard {
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionButton(
                if (s.bgUri.isNotEmpty()) t("更换壁纸", "Change wallpaper") else t("选择壁纸", "Pick wallpaper"),
                primary = true, modifier = Modifier.weight(1f),
            ) {
                try {
                    picker.launch("image/*")
                } catch (_: Exception) {
                    toast(t("选择图片失败", "Failed to pick image"))
                }
            }
            if (s.bgUri.isNotEmpty()) {
                ActionButton(t("清除壁纸", "Clear"), modifier = Modifier.weight(1f)) {
                    s.bgUri = ""
                    if (s.theme == "wall") s.refreshWallAccent("")
                    s.saveSettings()
                    toast(t("壁纸已清除", "Wallpaper cleared"))
                }
            }
        }
        SettingsSwitchRow(
            t("壁纸取色", "Color from wallpaper"),
            if (s.bgUri.isEmpty()) t("未设壁纸", "No wallpaper") else t("从壁纸提取主色生成配色", "Derive the palette from your wallpaper"),
            s.theme == "wall",
        ) { value ->
            if (value) {
                if (s.bgUri.isEmpty()) {
                    toast(t("请先选择一张壁纸", "Pick a wallpaper first"))
                } else {
                    s.theme = "wall"
                    s.refreshWallAccent(s.bgUri)
                    s.saveSettings()
                }
            } else {
                if (s.theme == "wall") {
                    s.theme = "paper"
                    s.saveSettings()
                }
            }
        }
    }

    if (s.bgUri.isNotEmpty()) {
        SectionTitle(t("壁纸遮罩", "Wallpaper veil"), t("遮罩越强，文字越清晰，照片越淡", "Stronger veil = clearer text, softer photo"))
        SettingsCard {
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${s.bgVeilStrength}%", fontSize = 11.sp, color = colorOf(p.inkSoft), modifier = Modifier.width(38.dp))
                GlassSlider(s.bgVeilStrength.toFloat(), 20f, 100f) { v ->
                    s.bgVeilStrength = Math.round(v)
                    s.saveSettings()
                }
            }
            SettingsSwitchRow(t("光晕", "Ambient glow"), t("壁纸上叠加柔和圆形光斑；默认关闭以保持画面干净", "Soft circular glow over the wallpaper; off by default"), s.glow) { value ->
                s.glow = value
                s.saveSettings()
            }
        }
    }

    SectionTitle(t("主队", "Club"))
    SettingsCard {
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Logo(s.homeId, 34.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(s.homeLabel(), fontSize = 13.sp, color = colorOf(p.ink))
                Text(t("当前主队", "Current club"), fontSize = 11.sp, color = colorOf(p.muted))
            }
            ActionButton(t("切换主队", "Switch"), modifier = Modifier.width(96.dp)) { s.teamPicker = true }
        }
        if (s.homeId.isNotEmpty()) {
            ActionButton(t("清除主队", "Clear home team"), modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) { s.clearHome() }
        }
    }
}

// ---------------------------------------------------------------------------
// Material / frosted glass
// ---------------------------------------------------------------------------

@Composable
private fun MaterialSettings(s: AppStore) {
    val p = s.themePalette()
    SectionTitle(t("磨砂与材质", "Frosted glass"))
    SettingsCard {
        SettingsSwitchRow(t("磨玻璃界面", "Frosted glass"), "", s.frosted) { value ->
            s.frosted = value
            s.saveSettings()
        }
        ChipRow {
            McChip(t("细腻", "Fine"), active = s.glassStrength in 1..35, compact = true) { applyStrength(s, 28) }
            McChip(t("标准", "Standard"), active = s.glassStrength in 36..75, compact = true) { applyStrength(s, 62) }
            McChip(t("强烈", "Intense"), active = s.glassStrength > 75, compact = true) { applyStrength(s, 88) }
            McChip(t("关闭", "Off"), active = s.glass == 0, compact = true) { applyStrength(s, 0) }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(t("强度", "Strength"), fontSize = 11.sp, color = colorOf(p.inkSoft), modifier = Modifier.width(48.dp))
            GlassSlider(s.glassStrength.toFloat(), 0f, 100f) { v -> applyStrength(s, Math.round(v)) }
            Text("${s.glassStrength}%", fontSize = 11.sp, color = colorOf(p.inkSoft), modifier = Modifier.width(38.dp), textAlign = TextAlign.End)
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(t("卡片透明", "Card alpha"), fontSize = 11.sp, color = colorOf(p.inkSoft), modifier = Modifier.width(68.dp))
            GlassSlider(s.cardOpacity.toFloat(), 50f, 100f) { v ->
                s.cardOpacity = Math.round(v)
                s.saveSettings()
            }
            Text("${s.cardOpacity}%", fontSize = 11.sp, color = colorOf(p.inkSoft), modifier = Modifier.width(38.dp), textAlign = TextAlign.End)
        }
        ChipRow {
            McChip(t("合成层", "Layered"), active = s.effectMode != "native", compact = true) {
                s.effectMode = "synthetic"; s.saveSettings()
            }
            McChip(t("原生材质", "Native"), active = s.effectMode == "native", compact = true) {
                s.effectMode = "native"; s.saveSettings()
            }
        }
        ChipRow {
            McChip(t("超薄", "Ultra thin"), active = s.imStyle == 0, compact = true) { s.imStyle = 0; s.saveSettings() }
            McChip(t("薄", "Thin"), active = s.imStyle == 1, compact = true) { s.imStyle = 1; s.saveSettings() }
            McChip(t("厚", "Thick"), active = s.imStyle == 2, compact = true) { s.imStyle = 2; s.saveSettings() }
            McChip(t("超厚", "Ultra thick"), active = s.imStyle == 3, compact = true) { s.imStyle = 3; s.saveSettings() }
        }
        Text(
            t("超薄 / 薄 适合悬浮导航；厚 / 超厚 适合弹窗与半模态。", "Ultra thin / thin suit floating navigation; thick / ultra thick suit sheets."),
            fontSize = 11.sp, color = colorOf(p.muted), modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
        )
    }
}

private fun applyStrength(s: AppStore, value: Int) {
    val v = value.coerceIn(0, 100)
    s.glassStrength = v
    s.glass = if (v <= 0) 0 else if (v <= 35) 1 else if (v <= 75) 2 else 3
    s.saveSettings()
}

// ---------------------------------------------------------------------------
// Notifications
// ---------------------------------------------------------------------------

@Composable
private fun NotifySettings(s: AppStore) {
    val p = s.themePalette()
    val context = LocalContext.current
    val toast = rememberToast()
    SectionTitle(t("提醒", "Alerts"))
    SettingsCard {
        SettingsSwitchRow(
            t("主队赛程写入系统日历提醒", "Home fixtures in system calendar"),
            t("同步主队赛程到系统日历并设置开球提醒，需要日历权限", "Syncs home fixtures to the system calendar with kick-off reminders; needs calendar permission"),
            s.notifyMatch,
        ) { value ->
            s.notifyMatch = value
            s.saveSettings()
            try {
                if (value) ReminderService.syncMatchReminders(context) else ReminderService.clearAll(context)
            } catch (_: Exception) {
            }
        }
        SettingsSwitchRow(
            t("比分变化通知", "Score change alerts"),
            t("应用在前台刷新时，主队比分或比赛状态变化会发送通知", "When refreshing in the foreground, alerts on home-team score or status changes"),
            s.notifyScore,
        ) { value ->
            s.notifyScore = value
            s.saveSettings()
        }
        SettingsSwitchRow(
            t("比赛实况窗", "Live match notice"),
            t("主队比赛进行中时显示常驻比分通知，点击直达比赛详情；比赛结束自动移除",
              "Ongoing score notification while a home match is live; tap to open the match; removed when it ends"),
            s.notifyLiveView,
        ) { value ->
            s.notifyLiveView = value
            s.saveSettings()
            if (!value) LiveWatch.stop(context)
        }
        SettingsSwitchRow(
            t("新闻推送", "News alerts"),
            t("应用在前台刷新时，发现新的主队动态会发送通知", "When refreshing in the foreground, alerts on new home-team stories"),
            s.notifyNews,
        ) { value ->
            s.notifyNews = value
            s.saveSettings()
        }
    }

    SectionTitle(t("免打扰", "Quiet hours"), t("免打扰仅对应用内通知生效，不影响系统日历提醒", "Quiet hours only affect in-app notifications, not system calendar reminders"))
    SettingsCard {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(t("开始", "From"), fontSize = 12.sp, color = colorOf(p.ink), modifier = Modifier.width(40.dp))
            HourStepper(s.quietStart) { h -> s.quietStart = h; s.saveSettings() }
            Spacer(Modifier.weight(1f))
            Text(t("结束", "To"), fontSize = 12.sp, color = colorOf(p.ink))
            HourStepper(s.quietEnd) { h -> s.quietEnd = h; s.saveSettings() }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionButton(
                if (s.refreshing) t("更新中…", "Updating…") else t("发送测试通知", "Send test"),
                primary = true, modifier = Modifier.weight(1f),
            ) {
                try {
                    Notify.ensureChannels(context)
                    val ok = Notify.postQuietAware(
                        context,
                        9001,
                        "matchday_test",
                        t("FC_tools 测试通知", "FC_tools test notice"),
                        t("这是一条来自 MatchdaySiu 的示例提醒。", "A sample alert from MatchdaySiu."),
                    )
                    toast(if (ok) t("通知已发送", "Notice sent") else t("未发送（权限未授予或处于免打扰）", "Not sent (permission or quiet hours)"))
                } catch (_: Exception) {
                    toast(t("未发送（权限未授予或处于免打扰）", "Not sent (permission or quiet hours)"))
                }
            }
        }
        Text(t("通知权限需在系统弹窗中允许", "Allow the system prompt"), fontSize = 11.sp, color = colorOf(p.muted))
    }
}

@Composable
private fun HourStepper(hour: Int, onChange: (Int) -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(colorOf(p.chip)).clickableNoIndication { onChange((hour + 23) % 24) },
            contentAlignment = Alignment.Center,
        ) { Text("−", fontSize = 14.sp, color = colorOf(p.ink)) }
        Text(String.format(Locale.US, "%02d:00", hour), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink), modifier = Modifier.width(48.dp), textAlign = TextAlign.Center)
        Box(
            Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(colorOf(p.chip)).clickableNoIndication { onChange((hour + 1) % 24) },
            contentAlignment = Alignment.Center,
        ) { Text("+", fontSize = 14.sp, color = colorOf(p.ink)) }
    }
}

// ---------------------------------------------------------------------------
// Dock
// ---------------------------------------------------------------------------

@Composable
private fun DockSettings(s: AppStore) {
    val p = s.themePalette()
    val toast = rememberToast()
    SectionTitle(t("导航方式", "Navigation style"), t("随时切换侧边栏或底部导航栏，不再只由屏幕宽度决定", "Switch between side bar and bottom dock any time — no longer width-only"))
    SettingsCard {
        ChipRow {
            McChip(t("自动", "Auto"), active = s.navMode == "auto", compact = true) {
                s.navMode = "auto"; s.saveSettings()
            }
            McChip(t("底部导航栏", "Bottom dock"), active = s.navMode == "dock", compact = true) {
                s.navMode = "dock"; s.saveSettings()
            }
            McChip(t("侧边栏", "Side bar"), active = s.navMode == "rail", compact = true) {
                s.navMode = "rail"; s.saveSettings()
            }
        }
        Text(
            when (s.navMode) {
                "rail" -> t("固定使用左侧边栏（窄屏为紧凑图标栏）", "Always use the left side rail (a compact icon rail on narrow screens)")
                "dock" -> t("固定使用底部导航栏，宽屏也不切换为侧边栏", "Always use the bottom dock, even on wide screens")
                else -> t("按屏幕宽度自动选择：手机用底栏、宽屏用侧边栏", "Choose by screen width: dock on phones, side rail on wide screens")
            },
            fontSize = 11.sp, color = colorOf(p.muted),
        )
    }
    if (s.navMode == "rail") {
        SettingsCard {
            Text(
                t("当前使用侧边栏，底栏形态与顺序设置暂时隐藏；切回“底部导航栏”或“自动”即可调整。",
                    "The side bar is active, so dock look and order settings are hidden. Switch back to Bottom dock or Auto to edit them."),
                fontSize = 11.sp, color = colorOf(p.muted),
            )
        }
        return
    }
    SectionTitle(t("导航栏形态", "Navigation style"), t("选择底栏、悬浮球或随滚动自动切换", "Choose dock only, floating ball only, or auto switch on scroll"))
    SettingsCard {
        ChipRow {
            McChip(t("智能收纳", "Smart"), active = s.dockMode == "smart", compact = true) {
                s.dockMode = "smart"; s.dockCollapsed = false; s.saveSettings()
            }
            McChip(t("仅悬浮球", "Orb only"), active = s.dockMode == "orb", compact = true) {
                s.dockMode = "orb"; s.dockCollapsed = false; s.saveSettings()
            }
            McChip(t("仅底栏", "Dock only"), active = s.dockMode == "dock", compact = true) {
                s.dockMode = "dock"; s.dockCollapsed = false; s.saveSettings()
            }
        }
        Text(
            when (s.dockMode) {
                "orb" -> t("仅显示悬浮球，点击悬浮球在右上方展开板块菜单", "Only the floating ball is shown; tap it to fan out sections above-right")
                "dock" -> t("始终显示底部完整导航栏，滚动时不会隐藏", "The full dock stays visible and never hides while scrolling")
                else -> t("上下滑动时底栏收起为悬浮球，点击悬浮球恢复底栏", "Scroll to hide the dock into a floating ball; tap the ball to restore the dock")
            },
            fontSize = 11.sp, color = colorOf(p.muted),
        )
    }
    SectionTitle(t("底栏顺序", "Dock order"), t("主页固定首位不可移除，其余顺序即底栏顺序", "Home stays pinned first; the rest keep this order"))
    SettingsCard {
        val list = s.dockList()
        list.forEachIndexed { index, key ->
            val pinned = key == "home" || key == "settings"
            Row(
                Modifier.fillMaxWidth().padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(moduleLabel(key), fontSize = 13.sp, color = colorOf(p.ink), modifier = Modifier.weight(1f))
                if (!pinned) {
                    DockIconButton("↑", enabled = index > 1) { s.dockMove(index, index - 1) }
                    DockIconButton("↓", enabled = index < list.size - 2) { s.dockMove(index, index + 1) }
                    DockIconButton("×", enabled = s.dockCanRemove()) {
                        if (!s.dockToggle(key)) toast(t("底栏至少保留 2 个板块", "Keep at least 2 sections"))
                    }
                } else {
                    Text(t("固定", "Pinned"), fontSize = 11.sp, color = colorOf(p.muted))
                }
            }
        }
    }
    SectionTitle(t("其他板块", "Other sections"))
    SettingsCard {
        val extras = MODULES.filter { it != "home" && it != "settings" && !s.dockList().contains(it) }
        if (extras.isEmpty()) {
            Text(t("全部板块已在底栏中", "All sections are in the dock"), fontSize = 11.sp, color = colorOf(p.muted), modifier = Modifier.padding(vertical = 8.dp))
        } else {
            ChipRow {
                for (key in extras) {
                    McChip(moduleLabel(key), active = false, compact = true) {
                        if (!s.dockToggle(key)) {
                            toast(t("底栏最多 5 个板块，请先移除一个", "Dock holds up to 5 sections"))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockIconButton(label: String, enabled: Boolean, onTap: () -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    Box(
        Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(colorOf(p.chip))
            .clickableNoIndication { if (enabled) onTap() },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 13.sp, color = colorOf(if (enabled) p.ink else withAlpha(p.muted, 0.5)))
    }
}

// ---------------------------------------------------------------------------
// Live updates
// ---------------------------------------------------------------------------

@Composable
private fun LiveSettings(s: AppStore) {
    val p = s.themePalette()
    SectionTitle(t("联网更新", "Network updates"))
    SettingsCard {
        SettingsSwitchRow(
            t("启动时自动更新", "Update on launch"),
            t("仅在前台启动/手动刷新时请求数据，失败自动保留内嵌快照", "Requests data on foreground launch or manual refresh; falls back to the snapshot on failure"),
            s.netRefresh,
        ) { value ->
            s.netRefresh = value
            s.saveSettings()
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(t("刷新间隔", "Interval"), fontSize = 12.sp, color = colorOf(p.ink), modifier = Modifier.weight(1f))
            Text("${s.refreshMinutes}${t(" 分钟", " min")}", fontSize = 11.sp, color = colorOf(p.inkSoft))
        }
        ChipRow {
            for (m in listOf(5, 10, 15, 30, 60)) {
                McChip("$m ${t("分钟", "min")}", active = s.refreshMinutes == m, compact = true) {
                    s.refreshMinutes = m
                    s.saveSettings()
                }
            }
        }
    }

    SectionTitle(t("数据源", "Source"), t("切换数据源会清除实时缓存；自动与镜像优先会在失败时切换候选地址", "Switching source clears the live cache; auto and mirror-first fall back on failure"))
    SettingsCard {
        ChipRow {
            McChip(t("自动降级", "Auto fallback"), active = s.provider == "auto", compact = true) { switchProvider(s, "auto") }
            McChip(t("仅 ESPN", "ESPN only"), active = s.provider == "espn", compact = true) { switchProvider(s, "espn") }
            McChip(t("镜像优先", "Mirror first"), active = s.provider == "mirror", compact = true) { switchProvider(s, "mirror") }
        }
        if (s.provider == "mirror") {
            Text(t("镜像根地址", "Mirror root"), fontSize = 11.sp, color = colorOf(p.muted), modifier = Modifier.padding(top = 4.dp, bottom = 6.dp))
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionButton(
                if (s.refreshing) t("更新中…", "Updating…") else t("立即刷新", "Refresh now"),
                primary = true, modifier = Modifier.weight(1f), enabled = !s.refreshing,
            ) {
                Live.refreshLive(true)
            }
        }
        Text(
            if (s.liveNote.isNotEmpty()) s.liveNote else t("使用内嵌快照", "Bundled snapshot"),
            fontSize = 11.sp, color = colorOf(p.muted), modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
        )
    }
}

private fun switchProvider(s: AppStore, value: String) {
    if (s.provider == value) return
    s.provider = value
    s.clearCache("live")
    s.saveSettings()
}

// ---------------------------------------------------------------------------
// Data & storage
// ---------------------------------------------------------------------------

@Composable
private fun DataSettings(s: AppStore) {
    val p = s.themePalette()
    val toast = rememberToast()
    val ics = rememberIcsExport()
    IcsExportDialogHost(ics)
    var tick by remember { mutableIntStateOf(0) }
    var confirmScope by remember { mutableStateOf("") }
    val entries = remember(tick) { s.cacheEntries() }
    val total = remember(tick) { fmtSize(s.cacheTotal()) }

    val scope = confirmScope
    if (scope.isNotEmpty()) {
        val (title, message) = when (scope) {
            "appearance" -> t("恢复默认外观", "Reset appearance") to t(
                "将重置主题、字体、玻璃材质、壁纸与底栏/首页布局，不会改动主队、收藏、已读与缓存。",
                "Resets theme, font size, glass, wallpaper and dock/home layout. Club, saves, read state and cache are kept.",
            )
            "settings" -> t("重置所有设置", "Reset all settings") to t(
                "将重置外观及语言、通知、联网配置、主队、昵称头像、关注与收藏，不会删除缓存。",
                "Resets appearance plus language, notifications, live config, home team, profile, following and saves. Cache is kept.",
            )
            else -> t("清除全部数据", "Clear all data") to t(
                "将重置所有设置并删除缓存、已读记录与自定义壁纸，操作不可撤销。",
                "Resets all settings and deletes cache, read state and custom wallpaper. This cannot be undone.",
            )
        }
        McAlert(
            title = title,
            message = message,
            buttons = listOf(
                t("取消", "Cancel") to { confirmScope = "" },
                t("确认", "Confirm") to {
                    when (scope) {
                        "appearance" -> s.resetAppearance()
                        "settings" -> s.resetAllSettings()
                        else -> s.clearAllData()
                    }
                    confirmScope = ""
                    tick += 1
                    toast(t("已重置", "Reset done"))
                },
            ),
            onDismiss = { confirmScope = "" },
        )
    }

    SectionTitle(t("存储与缓存", "Storage"), "${t("当前占用", "In use")} $total")
    SettingsCard {
        for (e in entries) {
            val label = when (e.key) {
                "live" -> t("联网缓存 live.json", "Live cache (live.json)")
                "background" -> t("自定义背景图", "Custom background")
                "export" -> t("导出文件 .ics", "Exported .ics")
                "photos" -> t("球员照片缓存", "Player photo cache")
                else -> e.label
            }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(label, fontSize = 12.sp, color = colorOf(p.ink))
                    Text(fmtSize(e.size), fontSize = 11.sp, color = colorOf(p.muted))
                }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(colorOf(p.chip))
                        .clickableNoIndication {
                            s.clearCache(e.key)
                            tick += 1
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(t("清理", "Clear"), fontSize = 11.sp, color = colorOf(p.inkSoft))
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionButton(t("清除联网缓存", "Clear live cache"), modifier = Modifier.weight(1f)) {
                s.clearCache("live")
                tick += 1
                toast(t("联网缓存已清理", "Live cache cleared"))
            }
        }
    }

    SectionTitle(t("导出", "Export"))
    SettingsCard {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(t("导出赛程 .ics", "Export .ics"), fontSize = 13.sp, color = colorOf(p.ink), modifier = Modifier.weight(1f))
            ActionButton(t("导出", "Export"), primary = true, modifier = Modifier.width(84.dp)) { ics.ask() }
        }
    }

    SectionTitle(t("重置", "Reset"))
    SettingsCard {
        ActionButton(t("恢复默认外观", "Reset appearance"), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) { confirmScope = "appearance" }
        ActionButton(t("重置所有设置", "Reset all settings"), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) { confirmScope = "settings" }
        ActionButton(t("清除全部数据", "Clear all data"), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) { confirmScope = "data" }
    }
}

// ---------------------------------------------------------------------------
// About
// ---------------------------------------------------------------------------

@Composable
private fun AboutSettings() {
    val s = AppStore.get()
    val p = s.themePalette()
    val context = LocalContext.current
    val toast = rememberToast()
    fun open(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            toast(t("无法打开链接", "Cannot open link"))
        }
    }
    SettingsCard {
        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(AppInfo.APP_NAME, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
            Text("v${AppInfo.APP_VERSION} (${AppInfo.APP_BUILD})", fontSize = 11.sp, color = colorOf(p.muted))
            Text(
                "${s.snapshot.generator_version ?: ""} · ${s.snapshot.season ?: ""}",
                fontSize = 11.sp, color = colorOf(p.muted),
            )
        }
        EntryRow("repo", t("项目仓库", "Repository"), "GitHub") { open(AppInfo.APP_REPO_URL) }
        EntryRow("design", t("设计参考", "Design reference"), AppInfo.APP_DESIGN_PROJECT) { open(AppInfo.APP_DESIGN_URL) }
        EntryRow("license", t("开源许可证", "License"), AppInfo.APP_LICENSE) { open(AppInfo.APP_LICENSE_URL) }
        EntryRow("issues", t("问题反馈", "Issues"), "GitHub") { open(AppInfo.APP_ISSUES_URL) }
        Text(
            t(
                "内嵌数据为 2026/27 赛季快照；联网更新使用公开 ESPN 接口并保存在本地。",
                "Bundled data is a 2026/27 season snapshot; live updates use public ESPN endpoints and stay in local storage.",
            ),
            fontSize = 11.sp, color = colorOf(p.muted), lineHeight = 15.sp,
            modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
        )
        Text(
            t(
                "学习与个人使用项目；数据可能随赛季进程变化。",
                "A learning and personal-use project; data may change as the season progresses.",
            ),
            fontSize = 11.sp, color = colorOf(p.muted), lineHeight = 15.sp,
            modifier = Modifier.padding(bottom = 6.dp),
        )
    }
}
