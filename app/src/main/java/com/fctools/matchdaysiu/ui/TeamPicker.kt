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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fctools.matchdaysiu.common.colorOf
import com.fctools.matchdaysiu.common.compLabel
import com.fctools.matchdaysiu.common.t
import com.fctools.matchdaysiu.common.teamName
import com.fctools.matchdaysiu.data.McTeamRef
import com.fctools.matchdaysiu.model.AppStore

/** Team picker sheet content, mirroring `view/TeamPicker.ets`. */
@Composable
fun TeamPickerContent(onClose: () -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    var query by remember { mutableStateOf("") }
    var league by remember { mutableStateOf("all") }

    val all = s.teams()
    val leagueKeys = remember(all) {
        val out = ArrayList<String>()
        for (team in all) {
            val key = team.league ?: ""
            if (key.isNotEmpty() && !out.contains(key)) out.add(key)
        }
        out
    }
    val q = query.trim().lowercase()
    val list = remember(all, q, league) {
        all.filter { team ->
            if (league != "all" && (team.league ?: "") != league) return@filter false
            if (q.isEmpty()) return@filter true
            val zh = (team.name ?: "").lowercase()
            val en = (team.name_en ?: "").lowercase()
            val abbr = (team.abbr ?: "").lowercase()
            zh.contains(q) || en.contains(q) || abbr.contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(t("切换主队", "Switch club"), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
            Spacer(Modifier.weight(1f))
            Text(
                "${list.size} ${t("支球队", "clubs")}",
                fontSize = 11.sp,
                color = colorOf(p.muted),
                modifier = Modifier.padding(end = 34.dp),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colorOf(p.cardSoft))
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = TextStyle(fontSize = 13.sp, color = colorOf(p.ink)),
                cursorBrush = SolidColor(colorOf(p.accent)),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                t("搜索球队（中文 / English / 缩写）", "Search club (CN / EN / ABBR)"),
                                fontSize = 13.sp,
                                color = colorOf(p.muted),
                            )
                        }
                        inner()
                    }
                },
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            McChip(label = t("全部", "All"), active = league == "all", compact = true) { league = "all" }
            for (key in leagueKeys) {
                McChip(label = compLabel(key), active = league == key, compact = true) { league = key }
            }
        }

        if (list.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().height(220.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(t("没有匹配的球队", "No club found"), fontSize = 13.sp, color = colorOf(p.inkSoft))
                Spacer(Modifier.height(4.dp))
                Text(
                    t("试试中文名、英文名或缩写", "Try a Chinese name, English name or abbreviation"),
                    fontSize = 11.sp,
                    color = colorOf(p.muted),
                )
            }
        } else {
            val lanes = if (s.layout == "compact") 1 else 2
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val rows = list.chunked(lanes)
                items(rows.size, key = { rows[it].joinToString("|") { team -> s.teamIdOf(team) } }) { index ->
                    val row = rows[index]
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (team in row) {
                            TeamPickerRow(team, Modifier.weight(1f), onPick = {
                                s.setHome(s.teamIdOf(team))
                                onClose()
                            })
                        }
                        for (i in row.size until lanes) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamPickerRow(team: McTeamRef, modifier: Modifier = Modifier, onPick: () -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    val tapHaptic = rememberTapHaptic()
    val shape = RoundedCornerShape(10.dp)
    val id = s.teamIdOf(team)
    Row(
        modifier = modifier
            .clip(shape)
            .background(colorOf(s.surface()), shape)
            .border(1.dp, colorOf(p.line), shape)
            .clickable { tapHaptic(); onPick() }
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Logo(id, 30.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(teamName(team), fontSize = 14.sp, color = colorOf(p.ink), maxLines = 1)
            Text(
                "${compLabel(team.league ?: "")} · ${t("第", "Rank ")}${team.rank ?: 0} · ${team.pts ?: 0}${t("分", " pts")}",
                fontSize = 11.sp,
                color = colorOf(p.muted),
                maxLines = 1,
            )
        }
        if (s.homeId == id) {
            Text(
                t("当前", "Current"),
                fontSize = 11.sp,
                color = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(colorOf(p.accent))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}
