package com.fctools.matchdaysiu.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fctools.matchdaysiu.data.AppData
import com.fctools.matchdaysiu.data.StandingRow

@Composable
fun StandingsScreen(data: AppData) {
    val leagueKeys = remember(data.meta.competitions) { data.meta.competitions.map { it.key }.filter { it in data.standings } }
    var league by remember { mutableStateOf(leagueKeys.firstOrNull() ?: "laliga") }
    val rows = data.standings[league] ?: emptyList()
    val homeId = data.meta.defaultHomeId

    Column(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                text = "赛事排名",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "完整积分榜 · 主队行高亮",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            data.meta.competitions.filter { it.key in data.standings }.forEach { comp ->
                val selected = comp.key == league
                Surface(
                    modifier = Modifier.clickable { league = comp.key },
                    shape = RoundedCornerShape(50),
                    color = if (selected) Color(parseHex(comp.accent)) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (selected) Color(parseHex(comp.accent)) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                    ),
                ) {
                    Text(
                        text = comp.name,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(rows, key = { it.teamId }) { row ->
                StandingRowItem(row, highlighted = row.teamId == homeId)
            }
        }
    }
}

@Composable
private fun StandingRowItem(row: StandingRow, highlighted: Boolean) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (highlighted) colors.primaryContainer else colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = if (highlighted) 0.7f else 0.3f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = row.rank.toString(),
                modifier = Modifier.width(22.dp),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            AssetIcon("logos/${row.teamId}.png", 26.dp)
            Text(
                text = row.name,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
            )
            Text(row.gp.toString(), modifier = Modifier.width(24.dp), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
            Text(
                "${row.w}/${row.d}/${row.l}",
                modifier = Modifier.width(52.dp),
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
            )
            Text(
                if (row.gd > 0) "+${row.gd}" else row.gd.toString(),
                modifier = Modifier.width(32.dp),
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.width(2.dp))
            Text(
                row.pts.toString(),
                modifier = Modifier.width(28.dp),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End,
            )
        }
    }
}
