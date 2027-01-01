package com.fctools.matchdaysiu.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fctools.matchdaysiu.common.colorOf
import com.fctools.matchdaysiu.common.compLabel
import com.fctools.matchdaysiu.common.money
import com.fctools.matchdaysiu.common.posLabel
import com.fctools.matchdaysiu.common.t
import com.fctools.matchdaysiu.common.teamName
import com.fctools.matchdaysiu.common.transferTypeLabel
import com.fctools.matchdaysiu.data.McLeader
import com.fctools.matchdaysiu.data.McTeamStanding
import com.fctools.matchdaysiu.data.McTransfer
import com.fctools.matchdaysiu.model.AppStore
import java.util.Locale

/** Team data page: standings summary, leaders, transfers. Mirrors `view/TeamDataPage.ets`. */
@Composable
fun TeamDataPage() {
    val s = AppStore.get()
    val p = s.themePalette()
    if (s.homeId.isEmpty()) { NoHomeBlock(t("选择主队后查看队内数据、身价与转会。", "Choose a home team to see squad stats, values and transfers.")); return }
    val expanded = isExpanded(s.layout)
    var category by remember { mutableStateOf("goals") }
    var showAllIn by remember { mutableStateOf(false) }
    var showAllOut by remember { mutableStateOf(false) }

    LaunchedEffect(s.homeId) { s.loadPhotos() }

    val stats = s.teamStats(s.homeId)
    val marketValue = s.club(s.homeId)?.profile?.market_value ?: 0.0
    val leaders = (stats?.leaders ?: emptyMap())[category] ?: emptyList()
    val incoming = transfersOf(s, "in")
    val outgoing = transfersOf(s, "out")

    ScreenLazyColumn(horizontalPadding = 0.dp, topExtra = 0.dp, bottomExtra = 0.dp, spacing = 0.dp) {
        item(key = "teamdata") {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 960.dp)
                        .fillMaxWidth()
                        .padding(
                            start = 16.dp, end = 16.dp,
                            top = (s.contentTop + 12).dp, bottom = (s.contentBottom + 12).dp,
                        ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ClubHero()

                    // Title card
                    Column(
                        modifier = Modifier.fillMaxWidth().cardSurface(s).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(t("主队数据", "Team data"), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
                        Text(
                            "${teamName(s.homeTeam())} · ${t("总身价", "Squad value")} ${money(marketValue)}",
                            fontSize = 11.sp, color = colorOf(p.muted),
                        )
                    }

                    StandingCard(
                        standing = (stats?.standings ?: emptyMap())["domestic"],
                        key = "domestic",
                        title = t("国内联赛", "Domestic league"),
                        tint = p.accent,
                    )
                    StandingCard(
                        standing = (stats?.standings ?: emptyMap())["ucl"],
                        key = "ucl",
                        title = t("欧冠联赛阶段", "Champions League"),
                        tint = "#2D7DD2",
                    )

                    // Leaders card
                    Column(
                        modifier = Modifier.fillMaxWidth().cardSurface(s).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                t("队内前三", "Team leaders"),
                                fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink),
                            )
                            Spacer(Modifier.weight(1f))
                            Text(money(marketValue), fontSize = 11.sp, color = colorOf(p.accent))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            McChip(t("进球", "Goals"), active = category == "goals", compact = true) { category = "goals" }
                            McChip(t("助攻", "Assists"), active = category == "assists", compact = true) { category = "assists" }
                            McChip(t("黄牌", "Yellow"), active = category == "yellow", compact = true) { category = "yellow" }
                            McChip(t("红牌", "Red"), active = category == "red", compact = true) { category = "red" }
                            McChip(t("身价", "Value"), active = category == "value", compact = true) { category = "value" }
                        }
                        for (item in leaders) {
                            LeaderRow(item, category, p.accent)
                        }
                    }

                    // Transfers: side-by-side when expanded, stacked on narrow layouts.
                    if (expanded) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                            TransferColumn(
                                title = "${t("转入", "Transfers in")} · ${incoming.size}",
                                titleTint = "#2D7DD2",
                                items = incoming.take(if (showAllIn) 100 else 8),
                                incoming = true,
                                showToggle = incoming.size > 8,
                                showAll = showAllIn,
                                onToggle = { showAllIn = !showAllIn },
                                modifier = Modifier.weight(1f),
                            )
                            TransferColumn(
                                title = "${t("转出", "Transfers out")} · ${outgoing.size}",
                                titleTint = p.muted,
                                items = outgoing.take(if (showAllOut) 100 else 8),
                                incoming = false,
                                showToggle = outgoing.size > 8,
                                showAll = showAllOut,
                                onToggle = { showAllOut = !showAllOut },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    } else {
                        TransferColumn(
                            title = "${t("转入", "Transfers in")} · ${incoming.size}",
                            titleTint = "#2D7DD2",
                            items = incoming.take(if (showAllIn) 100 else 8),
                            incoming = true,
                            showToggle = incoming.size > 8,
                            showAll = showAllIn,
                            onToggle = { showAllIn = !showAllIn },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(4.dp))
                        TransferColumn(
                            title = "${t("转出", "Transfers out")} · ${outgoing.size}",
                            titleTint = p.muted,
                            items = outgoing.take(if (showAllOut) 100 else 8),
                            incoming = false,
                            showToggle = outgoing.size > 8,
                            showAll = showAllOut,
                            onToggle = { showAllOut = !showAllOut },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

private fun transfersOf(s: AppStore, direction: String): List<McTransfer> {
    val team = s.transferTeam(s.homeId) ?: return emptyList()
    return (team.transfers ?: emptyList()).filter { (it.direction ?: "") == direction }
}

@Composable
private fun StandingCard(standing: McTeamStanding?, key: String, title: String, tint: String) {
    val s = AppStore.get()
    val p = s.themePalette()
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colorOf(s.surfaceSoft()), shape)
            .border(1.dp, colorOf(s.edgeColor()), shape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colorOf(tint))
            Spacer(Modifier.weight(1f))
            Text(compLabel(standing?.comp ?: key), fontSize = 11.sp, color = colorOf(p.muted))
        }
        if (standing != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Column(Modifier.width(52.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${standing.rank ?: 0}", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
                    Text(t("排名", "Rank"), fontSize = 11.sp, color = colorOf(p.muted))
                }
                Column(Modifier.width(52.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${fmtInt(standing.pts ?: 0.0)}", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = colorOf(tint))
                    Text(t("积分", "Points"), fontSize = 11.sp, color = colorOf(p.muted))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        "${fmtInt(standing.gp ?: 0.0)}${t(" 场", " games")}",
                        fontSize = 12.sp, color = colorOf(p.ink),
                    )
                    Text(
                        "${fmtInt(standing.w ?: 0.0)}${t("胜", "W")} ${fmtInt(standing.d ?: 0.0)}${t("平", "D")} ${fmtInt(standing.l ?: 0.0)}${t("负", "L")}",
                        fontSize = 11.sp, color = colorOf(p.inkSoft),
                    )
                    val gd = standing.gd ?: 0.0
                    Text(
                        "${fmtInt(standing.gf ?: 0.0)}:${fmtInt(standing.ga ?: 0.0)} · ${t("净", "GD")} ${if (gd > 0) "+" else ""}${fmtInt(gd)}",
                        fontSize = 11.sp, color = colorOf(p.muted),
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${t("场均进球", "Goals/game")} ${fixed2(standing.gf90 ?: 0.0)}",
                    fontSize = 11.sp, color = colorOf(p.inkSoft),
                )
                Text(
                    "${t("场均失球", "Conceded")} ${fixed2(standing.ga90 ?: 0.0)}",
                    fontSize = 11.sp, color = colorOf(p.inkSoft),
                )
                Text(
                    "${t("胜率", "Win rate")} ${fixed0(standing.winRate ?: 0.0)}%",
                    fontSize = 11.sp, color = colorOf(p.inkSoft),
                )
            }
            val avg = standing.avg
            Text(
                t(
                    "联赛均值：场均进球 ${fixed2(avg?.gf90 ?: 0.0)} · 失球 ${fixed2(avg?.ga90 ?: 0.0)} · 胜率 ${fixed0(avg?.winRate ?: 0.0)}%",
                    "League avg: ${fixed2(avg?.gf90 ?: 0.0)} gf · ${fixed2(avg?.ga90 ?: 0.0)} ga · ${fixed0(avg?.winRate ?: 0.0)}% win",
                ),
                fontSize = 11.sp, color = colorOf(p.muted), modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Text(t("暂无该赛事数据", "No data for this competition"), fontSize = 11.sp, color = colorOf(p.muted))
        }
    }
}

private fun fmtInt(v: Double): String {
    val r = kotlin.math.round(v)
    return if (kotlin.math.abs(v - r) < 1e-9) r.toLong().toString() else fixed2(v)
}

private fun fixed2(v: Double): String = String.format(Locale.US, "%.2f", v)

private fun fixed0(v: Double): String = String.format(Locale.US, "%.0f", v)

@Composable
private fun LeaderRow(item: McLeader, category: String, tint: String) {
    val s = AppStore.get()
    val p = s.themePalette()
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PlayerPhoto(
            id = item.photo_id ?: "",
            name = item.name ?: "",
            size = 30.dp,
            initialColor = Color.White,
            initialBg = colorOf(tint),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(s.playerName(item.id ?: "", item.name ?: ""), fontSize = 13.sp, color = colorOf(p.ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${posLabel(item.position_name ?: "")} · #${item.jersey ?: ""}",
                fontSize = 11.sp, color = colorOf(p.muted), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (category == "value") {
            Text(money(item.market ?: 0.0), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colorOf(tint))
        } else {
            Text("${fmtInt(item.value ?: 0.0)}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colorOf(tint))
        }
    }
}

@Composable
private fun TransferColumn(
    title: String,
    titleTint: String,
    items: List<McTransfer>,
    incoming: Boolean,
    showToggle: Boolean,
    showAll: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(
        modifier = modifier.cardSurface(s).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colorOf(titleTint))
            Spacer(Modifier.weight(1f))
            if (showToggle) {
                Text(
                    if (showAll) t("收起", "Less") else t("全部", "All"),
                    fontSize = 11.sp,
                    color = colorOf(p.accent),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onToggle)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
        for (item in items) {
            TransferRow(item, incoming)
        }
    }
}

@Composable
private fun TransferRow(item: McTransfer, incoming: Boolean) {
    val s = AppStore.get()
    val p = s.themePalette()
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                s.canonicalName(item.player ?: ""),
                fontSize = 12.sp, color = colorOf(p.ink), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${posLabel(item.position ?: "")} · ${s.canonicalName(item.other_club ?: "")}",
                fontSize = 11.sp, color = colorOf(p.muted), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        val type = item.type ?: ""
        Text(
            if (type.isNotEmpty()) transferTypeLabel(type) else if (incoming) t("转入", "In") else t("转出", "Out"),
            fontSize = 11.sp, color = colorOf(if (incoming) "#2D7DD2" else p.muted), maxLines = 1,
        )
        if (item.fee != null) {
            Text(money(item.fee ?: 0.0), fontSize = 11.sp, color = colorOf(p.inkSoft), maxLines = 1)
        } else if ((item.market_value ?: 0.0) > 0) {
            Text(money(item.market_value ?: 0.0), fontSize = 11.sp, color = colorOf(p.muted), maxLines = 1)
        }
    }
}
