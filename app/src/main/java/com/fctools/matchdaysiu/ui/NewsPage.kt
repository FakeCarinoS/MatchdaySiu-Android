package com.fctools.matchdaysiu.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fctools.matchdaysiu.common.colorOf
import com.fctools.matchdaysiu.common.t
import com.fctools.matchdaysiu.data.McNewsItem
import com.fctools.matchdaysiu.model.AppStore
import java.util.Locale

/** Team news page, mirroring `view/NewsPage.ets`. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewsPage() {
    val s = AppStore.get()
    val p = s.themePalette()
    val context = LocalContext.current
    val toast = rememberToast()
    var filter by remember { mutableStateOf("all") }
    var menuId by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    CollapseOnScroll(listState)

    val expanded = isExpanded(s.layout)
    val all = s.newsItems
    val list = all.filter { filter == "all" || (it.type ?: "") == filter }

    fun open(item: McNewsItem) {
        s.markRead("${item.id ?: "0"}")
        val url = item.url ?: ""
        if (url.isEmpty()) return
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            toast(t("无法打开链接", "Cannot open link"))
        }
    }

    fun favId(item: McNewsItem): String = "${item.id ?: "0"}"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = 16.dp, end = 16.dp,
                top = (s.contentTop + 10).dp, bottom = 10.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ClubHero()

        // Header + filter card
        Column(
            modifier = Modifier.fillMaxWidth().cardSurface(s).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(t("主队动态", "Team news"), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
                    Text(
                        "${s.displayName(s.homeId)} · ${list.size} ${t("条", "articles")}",
                        fontSize = 10.sp, color = colorOf(p.muted), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                val unread = s.unreadCount()
                if (unread > 0) {
                    Text(
                        "$unread ${t("未读", "unread")}",
                        fontSize = 9.sp,
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(colorOf(p.accent))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                McChip(label = t("全部", "All"), active = filter == "all", compact = true) { filter = "all" }
                McChip(label = t("报道", "Story"), active = filter == "Story", compact = true) { filter = "Story" }
                McChip(label = t("视频", "Media"), active = filter == "Media", compact = true) { filter = "Media" }
                McChip(label = t("复盘", "Recap"), active = filter == "Recap", compact = true) { filter = "Recap" }
            }
        }

        if (list.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().cardSurface(s, 14.dp).padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(t("暂无新闻", "No news yet"), fontSize = 13.sp, color = colorOf(p.inkSoft))
                Text(
                    t("可在设置中开启联网更新，或切换有新闻的主队。", "Enable live updates in settings or switch to a covered club."),
                    fontSize = 10.sp, color = colorOf(p.muted), textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (expanded) {
                    val rows = list.chunked(2)
                    items(rows.size, key = { "row-${rows[it].joinToString("|") { n -> "${n.id ?: "0"}" }}" }) { index ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (item in rows[index]) {
                                NewsRow(
                                    item = item,
                                    modifier = Modifier.weight(1f),
                                    menuOpen = menuId == favId(item),
                                    onMenuOpen = { menuId = favId(item) },
                                    onMenuDismiss = { if (menuId == favId(item)) menuId = null },
                                    onOpen = { open(item) },
                                )
                            }
                            if (rows[index].size < 2) Spacer(Modifier.weight(1f))
                        }
                    }
                } else {
                    items(list.size, key = { "${list[it].id ?: "0"}" }) { index ->
                        val item = list[index]
                        NewsRow(
                            item = item,
                            modifier = Modifier.fillMaxWidth(),
                            menuOpen = menuId == favId(item),
                            onMenuOpen = { menuId = favId(item) },
                            onMenuDismiss = { if (menuId == favId(item)) menuId = null },
                            onOpen = { open(item) },
                        )
                    }
                }
                item(key = "bottomPad") {
                    Spacer(Modifier.fillMaxWidth().height((s.contentBottom - 48).coerceAtLeast(0).dp))
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun NewsRow(
    item: McNewsItem,
    modifier: Modifier = Modifier,
    menuOpen: Boolean,
    onMenuOpen: () -> Unit,
    onMenuDismiss: () -> Unit,
    onOpen: () -> Unit,
) {
    val s = AppStore.get()
    val p = s.themePalette()
    val id = "${item.id ?: "0"}"
    val read = s.isRead(id)
    val fav = s.favNewsIds().contains(id)
    val shape = RoundedCornerShape(10.dp)

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(colorOf(s.surface()), shape)
                .border(1.dp, colorOf(p.line), shape)
                .combinedClickable(onClick = onOpen, onLongClick = onMenuOpen)
                .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.width(8.dp).height(18.dp), contentAlignment = Alignment.TopStart) {
                if (!read) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(colorOf(p.accent)))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        (item.type ?: "Story").uppercase(Locale.ROOT),
                        fontSize = 10.sp,
                        color = colorOf(p.accent),
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(colorOf(p.accentSoft))
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                    Text(
                        item.label ?: "",
                        fontSize = 10.sp, color = colorOf(p.muted), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(dayOf(item.published ?: ""), fontSize = 10.sp, color = colorOf(p.muted), maxLines = 1)
                    if (fav) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = colorOf("#E0B23C"), modifier = Modifier.size(10.dp))
                    }
                }
                Text(
                    item.headline ?: "",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (read) colorOf(p.muted) else colorOf(p.ink),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val desc = item.description ?: ""
                if (desc.isNotEmpty()) {
                    Text(desc, fontSize = 10.sp, color = colorOf(p.muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = onMenuDismiss,
            containerColor = colorOf(p.card),
        ) {
            DropdownMenuItem(
                text = { Text(if (fav) t("取消收藏", "Remove from saved") else t("收藏动态", "Save this story"), fontSize = 13.sp, color = colorOf(p.ink)) },
                onClick = {
                    s.favNewsToggle(id)
                    onMenuDismiss()
                },
            )
            DropdownMenuItem(
                text = { Text(t("打开原文", "Open article"), fontSize = 13.sp, color = colorOf(p.ink)) },
                onClick = {
                    onMenuDismiss()
                    onOpen()
                },
            )
        }
    }
}

private fun dayOf(value: String): String = if (value.length >= 10) value.substring(5, 10) else value
