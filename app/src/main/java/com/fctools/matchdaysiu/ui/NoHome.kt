package com.fctools.matchdaysiu.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fctools.matchdaysiu.common.colorOf
import com.fctools.matchdaysiu.common.t
import com.fctools.matchdaysiu.model.AppStore

/** Shown by home-team-only pages when no home team has been chosen yet. */
@Composable
fun NoHomeBlock(text: String) {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(
        Modifier.fillMaxSize().padding(horizontal = 28.dp).padding(top = (s.contentTop + 56).dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier.size(64.dp).clip(CircleShape).background(colorOf(p.accentSoft)),
            contentAlignment = Alignment.Center,
        ) {
            Text("⚽", fontSize = 26.sp)
        }
        Text(t("暂无主队", "No home team yet"), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
        Text(text, fontSize = 12.sp, color = colorOf(p.muted), textAlign = TextAlign.Center, lineHeight = 18.sp)
        Box(
            Modifier.clip(RoundedCornerShape(14.dp)).background(colorOf(p.accent))
                .clickable { s.teamPicker = true }
                .padding(horizontal = 22.dp, vertical = 11.dp),
        ) {
            Text(t("选择主队", "Choose a team"), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color.White)
        }
    }
}

/** Welcome card on the home page when no team is selected. */
@Composable
fun NoHomeWelcome() {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(Modifier.fillMaxWidth().cardSurface(s).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            t("先选一支主队，再开始看球", "Pick your team to get started"),
            fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink),
        )
        Text(
            t(
                "选择后首页会显示下一场比赛、积分摘要、射手榜与阵容；也可以在「我的」里随时切换。",
                "Your home page will show the next match, table summary, leaders and squad. Switch anytime in Profile.",
            ),
            fontSize = 12.sp, color = colorOf(p.muted), lineHeight = 18.sp,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier.clip(RoundedCornerShape(12.dp)).background(colorOf(p.accent))
                    .clickable { s.teamPicker = true }
                    .padding(horizontal = 16.dp, vertical = 9.dp),
            ) {
                Text(t("选择主队", "Choose a team"), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color.White)
            }
            Box(
                Modifier.clip(RoundedCornerShape(12.dp)).background(colorOf(p.chip))
                    .clickable { s.module = "explore" }
                    .padding(horizontal = 16.dp, vertical = 9.dp),
            ) {
                Text(t("随便逛逛", "Explore first"), fontSize = 12.sp, color = colorOf(p.inkSoft))
            }
        }
    }
}
