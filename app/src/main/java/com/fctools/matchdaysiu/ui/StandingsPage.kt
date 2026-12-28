package com.fctools.matchdaysiu.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fctools.matchdaysiu.common.colorOf
import com.fctools.matchdaysiu.common.compLabel
import com.fctools.matchdaysiu.common.t
import com.fctools.matchdaysiu.common.rowTeamName
import com.fctools.matchdaysiu.common.withAlpha
import com.fctools.matchdaysiu.data.McStandingRow
import com.fctools.matchdaysiu.model.AppStore

/** Standings page, mirroring `view/StandingsPage.ets`. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StandingsPage() {
    val s = AppStore.get()
    val p = s.themePalette()
    val league = s.leagueOfHome()
    var comp by remember { mutableStateOf(if (league.isNotEmpty()) league else "laliga") }
    var nearOnly by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf("") }
    val stateA = rememberLazyListState()
    val stateB = rememberLazyListState()

    CollapseOnScroll(stateA)
    CollapseOnScroll(stateB)

    val rows = s.standings(comp)
    val homeIndex = rows.indexOfFirst { (it.team_id ?: "") == s.homeId }
    val canNear = rows.size > 8 && homeIndex >= 0
    val split = if (nearOnly && canNear) false else (isExpanded(s.layout) && rows.size > 12)
    val isUcl = comp == "ucl"
    val isChampionship = comp == "eng2"

    fun chunk(part: Int): List<McStandingRow> {
        if (nearOnly && canNear) {
            if (part != 0) return emptyList()
            val size = minOf(5, rows.size)
            val start = maxOf(0, minOf(homeIndex - 2, rows.size - size))
            return rows.subList(start, start + size)
        }
        if (!split) return if (part == 0) rows else emptyList()
        val mid = (rows.size + 1) / 2
        return if (part == 0) rows.subList(0, mid) else rows.subList(mid, rows.size)
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1280.dp)
                .padding(
                    start = 16.dp, end = 16.dp,
                    top = (s.contentTop + 12).dp, bottom = (s.contentBottom + 12).dp,
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ClubHero()

            // Header card
            Column(
                modifier = Modifier.fillMaxWidth().cardSurface(s).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(t("赛事排名", "Standings"), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
                        Text(
                            if (isUcl) t("联赛阶段 · 36 队同榜 · 8 轮", "League phase · 36 clubs · 8 rounds")
                            else if (isChampionship) t("24 队 · 2 直接升级 · 3-6 升级附加赛 · 22-24 降级", "24 clubs · top 2 promoted · 3-6 play-offs · 22-24 relegated")
                            else t("完整积分榜 · 主队行高亮", "Full tables · your club highlighted"),
                            fontSize = 11.sp, color = colorOf(p.muted),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (isUcl) {
                                Text(
                                    t("排序规则", "Rules"),
                                    fontSize = 11.sp,
                                    color = colorOf(p.accent),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colorOf(p.accentSoft))
                                        .clickable { dialog = "rules" }
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                            if (!isUcl && rows.size >= 18) {
                                Text(
                                    t("分区说明", "Zones"),
                                    fontSize = 11.sp,
                                    color = colorOf(p.inkSoft),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colorOf(p.cardSoft))
                                        .clickable { dialog = "zones" }
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    if (canNear) {
                        Text(
                            if (nearOnly) t("完整榜", "Full table") else t("主队附近", "Near club"),
                            fontSize = 11.sp,
                            color = if (nearOnly) colorOf(p.accent) else colorOf(p.inkSoft),
                            modifier = Modifier
                                .clip(RoundedCornerShape(11.dp))
                                .background(colorOf(if (nearOnly) withAlpha(p.accent, 0.14) else p.cardSoft))
                                .clickable { nearOnly = !nearOnly }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (key in s.competitionKeys()) {
                        McChip(label = compLabel(key), active = comp == key) { comp = key }
                    }
                }
            }

            // Table(s)
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                StandingsColumn(chunk(0), comp, isUcl, stateA, rows.size, Modifier.weight(1f))
                if (split) {
                    StandingsColumn(chunk(1), comp, isUcl, stateB, rows.size, Modifier.weight(1f))
                }
            }

            if (nearOnly && canNear) {
                Text(
                    t(
                        "仅显示主队附近 5 队 · 点击展开完整 ${rows.size} 队积分榜",
                        "Showing 5 clubs near yours · tap for the full ${rows.size}",
                    ),
                    fontSize = 11.sp,
                    color = colorOf(p.accent),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { nearOnly = false }
                        .padding(vertical = 6.dp),
                )
            }

            // Legend
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (isUcl) {
                    Legend("● ${t("1-8 直接晋级16强", "1-8 direct to R16")}", p.accent)
                    Legend("● ${t("9-24 附加赛", "9-24 play-off")}", "#2D7DD2")
                    Legend("● ${t("25-36 出局", "25-36 out")}", "#C0392B")
                } else if (isChampionship) {
                    Legend("● ${t("1-2 直接升级", "1-2 automatic promotion")}", p.accent)
                    Legend("● ${t("3-6 升级附加赛", "3-6 promotion play-offs")}", "#2D7DD2")
                    Legend("● ${t("22-24 降级", "22-24 relegation")}", "#C0392B")
                } else {
                    Legend("● ${t("欧冠区", "UCL")}", p.accent)
                    Legend("● ${t("欧联区", "UEL")}", "#2D7DD2")
                    Legend("● ${t("欧会杯", "UECL")}", "#0F766E")
                    if (rows.size >= 18) {
                        Legend("● ${t("保级附加赛", "Play-off")}", "#B26B00")
                    }
                    Legend("● ${t("降级区", "Relegation")}", "#C0392B")
                }
                Legend(t("数据为编译期快照", "Bundled snapshot"), p.muted)
            }
        }
    }

    if (dialog == "rules") {
        McAlert(
            title = t("欧冠联赛阶段排序规则", "UCL league phase tiebreakers"),
            message = t(
                "依次比较：①积分 ②净胜球 ③进球数 ④客场进球 ⑤胜场数 ⑥客场胜场数 ⑦纪律分 ⑧俱乐部系数。\n\n前 8 名直接晋级 16 强，9-24 名进入淘汰赛附加赛（9-16 为种子队），25-36 名淘汰。",
                "Order: 1) points 2) goal difference 3) goals scored 4) away goals 5) wins 6) away wins 7) disciplinary 8) club coefficient.\n\nTop 8 go straight to the round of 16, 9-24 enter the knockout play-offs (9-16 seeded), 25-36 are eliminated.",
            ),
            buttons = listOf(t("知道了", "Got it") to { dialog = "" }),
            onDismiss = { dialog = "" },
        )
    } else if (dialog == "zones") {
        McAlert(
            title = t("分区说明", "Zone legend"),
            message = if (isChampionship) {
                t(
                    "1-2 名：直接升级\n3-6 名：升级附加赛\n22-24 名：降级",
                    "1-2: automatic promotion\n3-6: promotion play-offs\n22-24: relegation",
                )
            } else {
                t(
                    "1-4 名：欧冠正赛\n5 名：欧联杯\n6 名：欧会杯资格赛\n倒数第 3 名：保级附加赛\n最后两名：直接降级",
                    "1-4: UCL group stage\n5: Europa League\n6: Conference League qualifier\n3rd from bottom: relegation play-off\nBottom two: direct relegation",
                )
            },
            buttons = listOf(t("知道了", "Got it") to { dialog = "" }),
            onDismiss = { dialog = "" },
        )
    }
}

@Composable
private fun Legend(text: String, colorHex: String) {
    Text(text, fontSize = 11.sp, color = colorOf(colorHex))
}

@Composable
private fun StandingsColumn(
    rows: List<McStandingRow>,
    comp: String,
    isUcl: Boolean,
    state: LazyListState,
    total: Int,
    modifier: Modifier = Modifier,
) {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(modifier = modifier.fillMaxHeight().cardSurface(s)) {
        StandingsHeaderRow()
        LazyColumn(state = state, modifier = Modifier.fillMaxWidth().weight(1f)) {
            items(rows.size, key = { "${comp}-${rows[it].rank ?: 0}-${rows[it].team_id ?: ""}" }) { index ->
                if (index > 0) {
                    HorizontalDivider(thickness = 1.dp, color = colorOf(withAlpha(p.line, 0.7)))
                }
                StandingsRow(rows[index], comp, total)
            }
        }
    }
}

@Composable
private fun StandingsHeaderRow() {
    val p = AppStore.get().themePalette()
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("#", Modifier.width(28.dp), fontSize = 11.sp, color = colorOf(p.muted))
        Text(t("球队", "Club"), Modifier.weight(1f), fontSize = 11.sp, color = colorOf(p.muted))
        Text(t("场", "P"), Modifier.width(28.dp), fontSize = 11.sp, color = colorOf(p.muted), textAlign = TextAlign.Center)
        Text(t("胜/平/负", "W/D/L"), Modifier.width(54.dp), fontSize = 11.sp, color = colorOf(p.muted), textAlign = TextAlign.Center)
        Text(t("净", "GD"), Modifier.width(36.dp), fontSize = 11.sp, color = colorOf(p.muted), textAlign = TextAlign.Center)
        Text(t("分", "Pts"), Modifier.width(36.dp), fontSize = 11.sp, color = colorOf(p.muted), textAlign = TextAlign.End)
    }
}

private fun zoneColor(rank: Int, comp: String, total: Int, accent: String, ink: String): String {
    val isUcl = comp == "ucl"
    if (isUcl) {
        if (rank <= 8) return accent
        if (rank <= 24) return "#2D7DD2"
        return "#C0392B"
    }
    if (comp == "eng2") {
        if (rank <= 2) return accent
        if (rank <= 6) return "#2D7DD2"
        if (total >= 18 && rank > total - 3) return "#C0392B"
        return withAlpha(ink, 0.35)
    }
    if (rank <= 4) return accent
    if (rank == 5) return "#2D7DD2"
    if (rank == 6) return "#0F766E"
    if (total >= 18 && rank == total - 2) return "#B26B00"
    if (total >= 18 && rank > total - 2) return "#C0392B"
    return withAlpha(ink, 0.35)
}

@Composable
private fun StandingsRow(item: McStandingRow, comp: String, total: Int) {
    val s = AppStore.get()
    val p = s.themePalette()
    val isUcl = comp == "ucl"
    val rank = item.rank ?: 0
    val mine = s.homeId == (item.team_id ?: "")
    val showTop = isUcl && (rank == 9 || rank == 25)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(if (mine) colorOf(p.accentSoft) else Color.Transparent),
    ) {
        if (showTop) {
            Box(Modifier.fillMaxWidth().height(2.dp).background(colorOf(withAlpha(p.ink, 0.28))))
        }
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(start = 10.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.width(28.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .width(3.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(colorOf(zoneColor(rank, comp, total, p.accent, p.ink)))
                )
                Text(
                    "$rank",
                    modifier = Modifier.width(24.dp),
                    fontSize = 12.sp,
                    color = colorOf(p.ink),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Logo(item.team_id ?: "", 22.dp)
                Text(
                    rowTeamName(item),
                    fontSize = 13.sp,
                    color = if (mine) colorOf(p.accent) else colorOf(p.ink),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text("${item.gp ?: 0}", Modifier.width(28.dp), fontSize = 11.sp, color = colorOf(p.inkSoft), textAlign = TextAlign.Center, maxLines = 1)
            Text(
                "${item.w ?: 0}/${item.d ?: 0}/${item.l ?: 0}",
                Modifier.width(54.dp), fontSize = 11.sp, color = colorOf(p.inkSoft), textAlign = TextAlign.Center, maxLines = 1,
            )
            Text(
                "${if ((item.gd ?: 0) > 0) "+" else ""}${item.gd ?: 0}",
                Modifier.width(36.dp), fontSize = 11.sp, color = colorOf(p.inkSoft), textAlign = TextAlign.Center, maxLines = 1,
            )
            Text(
                "${item.pts ?: 0}",
                Modifier.width(36.dp), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink), textAlign = TextAlign.End, maxLines = 1,
            )
        }
    }
}
