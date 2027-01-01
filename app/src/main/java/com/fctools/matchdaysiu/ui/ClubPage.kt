package com.fctools.matchdaysiu.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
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
import com.fctools.matchdaysiu.common.money
import com.fctools.matchdaysiu.common.t
import com.fctools.matchdaysiu.common.teamName
import com.fctools.matchdaysiu.common.withAlpha
import com.fctools.matchdaysiu.data.McHonor
import com.fctools.matchdaysiu.model.AppStore

/** Club page, mirroring `view/ClubPage.ets`. */
@Composable
fun ClubPage() {
    val s = AppStore.get()
    val p = s.themePalette()
    if (s.homeId.isEmpty()) { NoHomeBlock(t("选择主队后查看俱乐部资料与荣誉。", "Choose a home team to see club info and honours.")); return }
    var showAll by remember { mutableStateOf(false) }
    val club = s.club(s.homeId)
    val profile = club?.profile
    val honors = club?.honors ?: emptyList()

    ScreenLazyColumn(horizontalPadding = 0.dp, topExtra = 0.dp, bottomExtra = 0.dp, spacing = 0.dp) {
        item(key = "club") {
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

                    // Identity card
                    Row(
                        modifier = Modifier.fillMaxWidth().cardSurface(s).padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Logo(s.homeId, 58.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                s.homeTeam()?.let { teamName(it) } ?: "",
                                fontSize = 22.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink),
                            )
                            Text(profile?.official_name ?: "", fontSize = 11.sp, color = colorOf(p.muted), maxLines = 1)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (color in profile?.colors ?: emptyList()) {
                                    Box(Modifier.size(12.dp).clip(CircleShape).background(colorOf(color)))
                                }
                            }
                        }
                    }

                    // Profile card
                    Column(
                        modifier = Modifier.fillMaxWidth().cardSurface(s).padding(14.dp),
                    ) {
                        Text(
                            t("俱乐部资料", "Club profile"),
                            fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                        )
                        ClubInfoRow(t("全称", "Official name"), profile?.official_name ?: "-")
                        ClubInfoRow(
                            t("国家 / 城市", "Country / city"),
                            "${profile?.country ?: "-"} · ${profile?.city ?: "-"}",
                        )
                        ClubInfoRow(t("主场", "Stadium"), "${profile?.stadium ?: "-"} (${profile?.capacity ?: 0})")
                        ClubInfoRow(t("主教练", "Coach"), profile?.coach?.name ?: "-")
                        ClubInfoRow(
                            t("阵容", "Squad"),
                            "${profile?.squad?.size ?: 0} · ${t("平均年龄", "Avg age")} ${profile?.squad?.averageAge ?: 0}",
                        )
                        ClubInfoRow(t("总身价", "Market value"), money(profile?.market_value ?: 0.0))
                        ClubInfoRow(t("官网", "Website"), profile?.website ?: "-", divider = false)
                    }

                    // Honours card
                    Column(
                        modifier = Modifier.fillMaxWidth().cardSurface(s).padding(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(t("荣誉室", "Honours"), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink))
                            Spacer(Modifier.weight(1f))
                            if (honors.size > 8) {
                                Text(
                                    if (showAll) t("收起", "Less") else t("展开", "All"),
                                    fontSize = 11.sp,
                                    color = colorOf(p.accent),
                                    modifier = Modifier
                                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                                        .clickable { showAll = !showAll }
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        val list = honors.take(if (showAll) 100 else 8)
                        for ((index, item) in list.withIndex()) {
                            HonorRow(item, index, showDivider = index < list.size - 1)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun ClubInfoRow(label: String, value: String, divider: Boolean = true) {
    val p = AppStore.get().themePalette()
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, fontSize = 11.sp, color = colorOf(p.muted), modifier = Modifier.width(96.dp), maxLines = 1)
            Text(
                value,
                fontSize = 12.sp,
                color = colorOf(p.ink),
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        if (divider) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(colorOf(withAlpha(p.line, 0.6))))
        }
    }
}

@Composable
private fun HonorRow(item: McHonor, index: Int, showDivider: Boolean) {
    val p = AppStore.get().themePalette()
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "${index + 1}",
                fontSize = 11.sp, color = colorOf(p.muted), textAlign = TextAlign.Center,
                modifier = Modifier.width(20.dp),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.title ?: "", fontSize = 12.sp, color = colorOf(p.ink), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    (item.years ?: emptyList()).take(8).joinToString(" · "),
                    fontSize = 11.sp, color = colorOf(p.muted), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Text("${item.count ?: 0}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colorOf(p.accent))
        }
        if (showDivider) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(colorOf(withAlpha(p.line, 0.6))))
        }
    }
}
