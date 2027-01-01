package com.fctools.matchdaysiu.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fctools.matchdaysiu.common.colorOf
import com.fctools.matchdaysiu.common.compLabel
import com.fctools.matchdaysiu.common.fmtNum
import com.fctools.matchdaysiu.common.moduleLabel
import com.fctools.matchdaysiu.common.t
import com.fctools.matchdaysiu.common.teamName
import com.fctools.matchdaysiu.common.weekLabel
import com.fctools.matchdaysiu.common.withAlpha
import com.fctools.matchdaysiu.data.McLeader
import com.fctools.matchdaysiu.data.McMatch
import com.fctools.matchdaysiu.data.McPlayer
import com.fctools.matchdaysiu.data.McStandingRow
import com.fctools.matchdaysiu.model.AppStore
import com.fctools.matchdaysiu.model.HOME_CARDS
import kotlinx.coroutines.delay
import java.util.Locale

/** Home page: ClubHero + customizable card list + edit mode. Mirrors `view/HomePage.ets`. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomePage() {
    val s = AppStore.get()
    val p = s.themePalette()
    val ics = rememberIcsExport()
    val toast = rememberToast()
    var edit by remember { mutableStateOf(false) }
    var cdText by remember { mutableStateOf(computeCdText(s)) }

    IcsExportDialogHost(ics)

    LaunchedEffect(Unit) {
        while (true) {
            cdText = computeCdText(s)
            delay(1000)
        }
    }

    val cards = if (s.homeId.isEmpty()) emptyList() else s.homeCardList()
    var revealed by remember { mutableStateOf(0) }
    LaunchedEffect(cards) {
        revealed = 0
        for (i in cards.indices) {
            delay(55)
            revealed = i + 1
        }
    }

    ScreenLazyColumn(spacing = 10.dp) {
        item(key = "hero") { ClubHero() }
        if (s.homeId.isEmpty()) {
            item(key = "noHome") { NoHomeWelcome() }
        }
        if (s.favPlayers.isNotEmpty() || s.favCoaches.isNotEmpty() || s.followIds.isNotEmpty()) {
            item(key = "home-follow") { FollowStrip() }
        }
        if (s.homeId.isNotEmpty()) item(key = "editHeader") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (edit) t("编辑主页卡片", "Editing home cards") else t("定制你的主页", "Your home"),
                    fontSize = 11.sp,
                    color = if (edit) colorOf(p.accent) else colorOf(p.muted),
                    modifier = Modifier.weight(1f),
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(colorOf(p.accentSoft))
                        .clickable { edit = !edit }
                        .padding(start = 10.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (edit) Icons.Filled.Check else Icons.Filled.Edit,
                        contentDescription = null,
                        tint = colorOf(p.accent),
                        modifier = Modifier.size(12.dp),
                    )
                    Text(if (edit) t("完成", "Done") else t("编辑", "Edit"), fontSize = 11.sp, color = colorOf(p.accent))
                }
            }
        }

        items(cards.size, key = { "home-${cards[it]}" }) { index ->
            val key = cards[index]
            AnimatedVisibility(
                visible = edit || index < revealed,
                enter = fadeIn(tween(220)) + slideInVertically(tween(260)) { it / 8 },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (edit) {
                                Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(1.dp, colorOf(withAlpha(p.accent, 0.45)), RoundedCornerShape(18.dp))
                                    .padding(8.dp)
                            } else Modifier
                        ),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (edit) {
                        EditBar(key, onMove = { step ->
                            val list = s.homeCardList()
                            val at = list.indexOf(key)
                            if (at >= 0) s.homeCardMove(at, at + step)
                        }, onRemove = { s.homeCardToggle(key, false) })
                    }
                    when (key) {
                        "next" -> NextCard(cdText, onExport = { ics.ask() })
                        "last" -> LastCard()
                        "standing" -> StandingCard()
                        "scorers" -> ScorersCard()
                        "squad" -> SquadCard()
                        else -> QuickCard(edit, s)
                    }
                }
            }
        }

        if (edit) {
            item(key = "library") { LibraryCard() }
        }
        item(key = "bottomSpace") { Spacer(Modifier.height(if (edit) 40.dp else 12.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FollowStrip() {
    val s = AppStore.get()
    val p = s.themePalette()
    val players = s.explorePlayers()
    val coaches = s.exploreCoaches()
    val clubs = s.exploreClubs()
    val favPlayers = s.favPlayers.mapNotNull { id -> players.firstOrNull { it.id == id } }
    val favCoaches = s.favCoaches.mapNotNull { id -> coaches.firstOrNull { it.id == id } }
    val followClubs = s.followList().mapNotNull { id -> clubs.firstOrNull { it.id == id } }
    if (favPlayers.isEmpty() && favCoaches.isEmpty() && followClubs.isEmpty()) return

    fun openEntity(kind: String, id: String) {
        s.pendingExploreKind = kind
        s.pendingExploreId = id
        s.module = "explore"
    }

    Column(
        Modifier.fillMaxWidth().cardSurface(s).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                t("我的关注", "Following"),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = colorOf(p.ink),
                modifier = Modifier.weight(1f),
            )
            Text(
                t("探索", "Explore"),
                fontSize = 11.sp,
                color = colorOf(p.accent),
                modifier = Modifier.clickable {
                    s.exploreTab = "follow"
                    s.module = "explore"
                }.padding(horizontal = 4.dp, vertical = 4.dp),
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            var shown = 0
            for (item in favPlayers) {
                if (shown >= 9) break
                McChip(
                    label = "${t("球员", "Player")} · ${item.name}",
                    compact = true,
                    onTap = { openEntity("player", item.id) },
                )
                shown++
            }
            for (item in favCoaches) {
                if (shown >= 9) break
                McChip(
                    label = "${t("教练", "Coach")} · ${item.name}",
                    compact = true,
                    onTap = { openEntity("coach", item.id) },
                )
                shown++
            }
            for (item in followClubs) {
                if (shown >= 9) break
                McChip(
                    label = "${t("俱乐部", "Club")} · ${item.name}",
                    compact = true,
                    onTap = { openEntity("club", item.id) },
                )
                shown++
            }
        }
    }
}

private fun computeCdText(s: AppStore): String {
    val m = s.homeFocus() ?: return ""
    if (s.matchIsLive(m)) return t("进行中", "LIVE")
    if (m.is_past == true) return t("已结束", "FT")
    val start = AppStore.parseIso(m.start_utc) ?: return t("时间待确认", "TBD")
    val diff = start - System.currentTimeMillis()
    if (diff <= 0) return t("即将开始", "Starting")
    val minutes = diff / 60000
    val days = minutes / 1440
    val hours = (minutes % 1440) / 60
    if (days >= 1) return "$days${t(" 天 ", "d ")}$hours${t(" 小时", "h")}"
    val mins = minutes % 60
    val secs = (diff % 60000) / 1000
    return String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
}

private fun cardTitle(key: String): String = when (key) {
    "next" -> t("下一场", "Next match")
    "last" -> t("最近战报", "Last result")
    "standing" -> t("积分摘要", "Table")
    "scorers" -> t("射手 / 助攻", "Leaders")
    "squad" -> t("阵容迷你图", "Mini squad")
    else -> t("快捷入口", "Shortcuts")
}

@Composable
private fun CardHead(icon: String, title: String, trailing: String, tint: String) {
    val s = AppStore.get()
    val p = s.themePalette()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(moduleIcon(icon, true), contentDescription = null, tint = colorOf(p.accent), modifier = Modifier.size(14.dp))
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink), maxLines = 1)
        Spacer(Modifier.weight(1f))
        if (trailing.isNotEmpty()) {
            Text(
                trailing,
                fontSize = 11.sp,
                color = if (tint.isNotEmpty()) Color.White else colorOf(p.accent),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (tint.isNotEmpty()) colorOf(tint) else colorOf(p.accentSoft))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun CardBlank(text: String) {
    val p = AppStore.get().themePalette()
    Box(Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
        Text(text, fontSize = 12.sp, color = colorOf(p.muted), textAlign = TextAlign.Center)
    }
}

@Composable
private fun NextCard(cdText: String, onExport: () -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    val m = s.homeFocus()
    Column(
        modifier = Modifier.fillMaxWidth().cardSurface(s).clickable {
            val id = m?.id ?: ""
            if (id.isNotEmpty()) {
                s.pendingMatchId = id
                s.module = "fixtures"
            }
        }.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CardHead(
            "fixtures",
            if (m != null && s.matchIsLive(m)) t("比赛进行中 · 主队", "Live · My team")
            else if (m != null && m.is_past == true) t("上一场 · 主队", "Last match · My team")
            else t("下一场 · 主队", "Next match"),
            compLabel(s.leagueOfHome()), "",
        )
        if (m != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(m.date_cst ?: "", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
                    Text("${weekLabel(m.weekday_cst ?: 0)} · ${m.time_cst ?: ""}", fontSize = 11.sp, color = colorOf(p.muted))
                }
                Text(
                    cdText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colorOf(p.accent))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Logo(m.home?.id ?: "", 30.dp)
                    Text(
                        m.home?.let { teamName(it) } ?: "",
                        fontSize = 11.sp, color = colorOf(p.ink), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (m != null && (s.matchIsLive(m) || m.is_past == true)) {
                        val score = m.score_text ?: "${m.home_score ?: 0} - ${m.away_score ?: 0}"
                        Text(
                            score,
                            fontSize = 18.sp, fontWeight = FontWeight.Bold,
                            color = if (s.matchIsLive(m)) colorOf(p.accent) else colorOf(p.ink),
                        )
                        if (s.matchIsLive(m)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(6.dp).clip(CircleShape).background(colorOf(p.accent)))
                                Text(t("进行中", "LIVE"), fontSize = 11.sp, color = colorOf(p.accent))
                            }
                        }
                    } else {
                        Text("VS", fontSize = 11.sp, color = colorOf(p.muted))
                    }
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Logo(m.away?.id ?: "", 30.dp)
                    Text(
                        m.away?.let { teamName(it) } ?: "",
                        fontSize = 11.sp, color = colorOf(p.ink), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    t("查看完整赛程 →", "Open fixtures →"),
                    fontSize = 11.sp, color = colorOf(p.accent),
                    modifier = Modifier.clickable { s.module = "fixtures" },
                )
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colorOf(p.accentSoft))
                        .clickable { onExport() }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(t("导出日历", "Export .ics"), fontSize = 11.sp, color = colorOf(p.accent))
                }
            }
        } else {
            CardBlank(t("暂无未开赛的比赛", "No upcoming matches"))
        }
    }
}

@Composable
private fun LastCard() {
    val s = AppStore.get()
    val p = s.themePalette()
    val m = s.homeLastResult()
    val result = m?.let { resultOf(s, it) } ?: 0
    val tint = if (m == null) "" else if (result > 0) "#2E9E6B" else if (result < 0) "#C0392B" else "#8A8F98"
    val text = if (m == null) "" else if (result > 0) t("胜", "W") else if (result < 0) t("负", "L") else t("平", "D")
    Column(
        modifier = Modifier.fillMaxWidth().cardSurface(s).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CardHead("standings", t("最近战报", "Last result"), text, tint)
        if (m != null) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    m.home?.let { teamName(it) } ?: "",
                    fontSize = 11.sp, color = colorOf(p.inkSoft), textAlign = TextAlign.End, maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                Text("${m.home_score ?: 0} : ${m.away_score ?: 0}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
                Text(
                    m.away?.let { teamName(it) } ?: "",
                    fontSize = 11.sp, color = colorOf(p.inkSoft), maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            }
            val comp = if ((m.competition_name ?: "").isNotEmpty()) m.competition_name ?: "" else compLabel(m.competition ?: "")
            val venue = if (m.home?.id == s.homeId) t("主场", "Home") else t("客场", "Away")
            Text("${m.date_cst ?: ""} · $comp · $venue", fontSize = 11.sp, color = colorOf(p.muted))
        } else {
            CardBlank(t("暂无已结束的比赛", "No finished matches yet"))
        }
    }
}

private fun resultOf(s: AppStore, m: McMatch): Int {
    val mine = if (m.home?.id == s.homeId) (m.home_score ?: 0) else (m.away_score ?: 0)
    val other = if (m.home?.id == s.homeId) (m.away_score ?: 0) else (m.home_score ?: 0)
    return if (mine > other) 1 else if (mine < other) -1 else 0
}

private fun tableRows(s: AppStore): List<McStandingRow> {
    val rows = s.standings(s.leagueOfHome())
    val out = ArrayList<McStandingRow>()
    var i = 0
    while (i < rows.size && i < 5) {
        out.add(rows[i])
        i += 1
    }
    for (row in rows) {
        if ((row.team_id ?: "") == s.homeId) {
            if (!out.contains(row)) out.add(row)
            break
        }
    }
    return out
}

@Composable
private fun StandingCard() {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(
        modifier = Modifier.fillMaxWidth().cardSurface(s).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        CardHead("standings", t("积分摘要", "Table"), compLabel(s.leagueOfHome()), "")
        for (row in tableRows(s)) {
            val mine = (row.team_id ?: "") == s.homeId
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (mine) colorOf(withAlpha(p.accent, 0.1)) else Color.Transparent)
                    .padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "${row.rank ?: "-"}",
                    fontSize = 11.sp,
                    color = if (mine) colorOf(p.accent) else colorOf(p.muted),
                    modifier = Modifier.width(16.dp),
                )
                Text(
                    s.displayName(row.team_id ?: ""),
                    fontSize = 12.sp,
                    fontWeight = if (mine) FontWeight.Bold else FontWeight.Normal,
                    color = colorOf(p.ink),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text("${row.pts ?: 0}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
            }
        }
        Text(
            t("查看完整积分榜 →", "Open standings →"),
            fontSize = 11.sp, color = colorOf(p.accent),
            modifier = Modifier.clickable { s.module = "standings" },
        )
    }
}

private fun leadersOf(s: AppStore, category: String): List<McLeader> {
    val stats = s.teamStats(s.homeId) ?: return emptyList()
    val list = (stats.leaders ?: emptyMap())[category] ?: return emptyList()
    return list.take(3)
}

@Composable
private fun RowScope.LeaderList(title: String, rows: List<McLeader>) {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, fontSize = 11.sp, color = colorOf(p.muted))
        if (rows.isEmpty()) {
            Text("-", fontSize = 11.sp, color = colorOf(p.muted))
        }
        for (item in rows) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    item.jersey ?: "",
                    fontSize = 11.sp, color = colorOf(p.accent),
                    modifier = Modifier.width(18.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    s.playerName(item.id ?: "", item.name ?: ""),
                    fontSize = 11.sp, color = colorOf(p.ink), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(fmtNum(item.value ?: 0.0), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colorOf(p.accent))
            }
        }
    }
}

@Composable
private fun ScorersCard() {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(
        modifier = Modifier.fillMaxWidth().cardSurface(s).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CardHead("teamdata", t("射手 / 助攻 Top3", "Goals / assists leaders"), "", "")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            LeaderList(t("进球", "Goals"), leadersOf(s, "goals"))
            Box(Modifier.width(1.dp).height(56.dp).background(colorOf(s.edgeColor())))
            LeaderList(t("助攻", "Assists"), leadersOf(s, "assists"))
        }
    }
}

@Composable
private fun SquadCard() {
    val s = AppStore.get()
    val p = s.themePalette()
    val squad = s.squad(s.homeId)
    val starters = squad?.common_starters ?: emptyList()
    Column(
        modifier = Modifier.fillMaxWidth().cardSurface(s).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CardHead("squad", t("阵容迷你图", "Mini squad"), squad?.common_formation ?: "", "")
        if (starters.isEmpty()) {
            CardBlank(t("暂无阵容数据", "No squad data"))
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.verticalGradient(listOf(colorOf("#1F6B45"), colorOf("#14432F"))))
                    .clickable { s.module = "squad" },
            ) {
                val w = maxWidth
                Box(
                    Modifier
                        .offset(x = w * 0.07f, y = 13.dp)
                        .width(w * 0.86f)
                        .height(150.dp)
                        .border(1.dp, colorOf(withAlpha("#FFFFFF", 0.18)), RoundedCornerShape(6.dp))
                )
                Box(
                    Modifier
                        .offset(x = w * 0.07f, y = 88.dp)
                        .width(w * 0.86f)
                        .height(1.dp)
                        .background(colorOf(withAlpha("#FFFFFF", 0.16)))
                )
                for (pl in starters) {
                    val px = (pl.x ?: 50.0).coerceIn(8.0, 92.0)
                    val py = (pl.y ?: 50.0).coerceIn(14.0, 88.0)
                    Column(
                        modifier = Modifier
                            .offset(x = w * (px / 100.0).toFloat() - 17.dp, y = 176.dp * (py / 100.0).toFloat() - 14.dp)
                            .width(34.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(Modifier.size(26.dp)) {
                            PlayerPhoto(
                                id = pl.photo_id ?: "",
                                name = pl.name ?: "",
                                size = 26.dp,
                                borderColor = colorOf(withAlpha("#FFFFFF", 0.85)),
                            )
                            JerseyBadge(
                                jersey = pl.jersey ?: "",
                                compact = true,
                                modifier = Modifier.align(Alignment.BottomEnd),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickItem(s: AppStore, key: String, edit: Boolean, modifier: Modifier = Modifier) {
    val p = s.themePalette()
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(colorOf(withAlpha(p.card, 0.5)))
            .then(if (edit) Modifier.border(1.dp, colorOf(p.line), shape) else Modifier)
            .clickable {
                if (edit) {
                    s.quickToggle(key)
                } else {
                    s.module = key
                }
            }
            .padding(top = 10.dp, bottom = if (edit) 6.dp else 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(moduleIcon(key, true), contentDescription = null, tint = colorOf(p.accent), modifier = Modifier.size(18.dp))
        Text(moduleLabel(key), fontSize = 11.sp, color = colorOf(p.inkSoft), maxLines = 1)
        if (edit) {
            Text(t("隐藏", "Hide"), fontSize = 11.sp, color = colorOf(p.muted))
        }
    }
}

private fun quickRows(s: AppStore): List<List<String>> {
    val keys = s.quickVisible()
    return keys.chunked(3)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickCard(edit: Boolean, s: AppStore) {
    val p = s.themePalette()
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colorOf(s.surface()), shape)
            .border(1.dp, colorOf(if (edit) withAlpha(p.accent, 0.45) else s.edgeColor()), shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CardHead("home", t("快捷入口", "Shortcuts"), if (edit) t("点选可隐藏", "Tap to hide") else "", "")
        for (row in quickRows(s)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (key in row) {
                    QuickItem(s, key, edit, Modifier.weight(1f))
                }
                if (row.size < 3) {
                    Spacer(Modifier.weight((3 - row.size).toFloat()))
                }
            }
        }
        if (edit) {
            val hidden = s.quickHiddenKeys()
            if (hidden.isNotEmpty()) {
                Text(t("已隐藏", "Hidden"), fontSize = 11.sp, color = colorOf(p.muted), modifier = Modifier.fillMaxWidth())
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (key in hidden) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(colorOf(p.chip))
                                .clickable { s.quickToggle(key) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(moduleIcon(key, true), contentDescription = null, tint = colorOf(p.muted), modifier = Modifier.size(11.dp))
                            Text(moduleLabel(key), fontSize = 11.sp, color = colorOf(p.muted))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditBar(key: String, onMove: (Int) -> Unit, onRemove: () -> Unit) {
    val p = AppStore.get().themePalette()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Spacer(Modifier.weight(1f))
        Box(
            Modifier
                .size(30.dp, 24.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colorOf(withAlpha("#000000", 0.55)))
                .clickable { onMove(-1) },
            contentAlignment = Alignment.Center,
        ) { Text("↑", fontSize = 13.sp, color = Color.White) }
        Box(
            Modifier
                .size(30.dp, 24.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colorOf(withAlpha("#000000", 0.55)))
                .clickable { onMove(1) },
            contentAlignment = Alignment.Center,
        ) { Text("↓", fontSize = 13.sp, color = Color.White) }
        Text(
            t("移除", "Remove"),
            fontSize = 11.sp,
            color = colorOf(p.accent),
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(colorOf(p.accentSoft))
                .clickable { onRemove() }
                .padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LibraryCard() {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(
        modifier = Modifier.fillMaxWidth().cardSurface(s).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(t("卡片库", "Card library"), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink))
            Spacer(Modifier.weight(1f))
            Text(
                t("恢复默认", "Reset"),
                fontSize = 11.sp,
                color = colorOf(p.accent),
                modifier = Modifier.clickable { s.homeCardReset() },
            )
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (key in HOME_CARDS) {
                val has = s.homeCardHas(key)
                Text(
                    "${if (has) "✓ " else "+ "}${cardTitle(key)}",
                    fontSize = 11.sp,
                    color = if (has) colorOf(p.muted) else colorOf(p.accent),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(colorOf(if (has) p.chip else p.accentSoft))
                        .clickable { s.homeCardToggle(key, !has) }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }
}
