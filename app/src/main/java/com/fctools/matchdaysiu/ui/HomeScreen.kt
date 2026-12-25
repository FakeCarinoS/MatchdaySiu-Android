package com.fctools.matchdaysiu.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fctools.matchdaysiu.data.AppData
import com.fctools.matchdaysiu.data.Competition
import com.fctools.matchdaysiu.data.MatchItem
import com.fctools.matchdaysiu.data.TeamRef

@Composable
fun HomeScreen(
    data: AppData,
    onOpenFixtures: () -> Unit,
    onOpenStandings: () -> Unit,
) {
    val homeId = data.meta.defaultHomeId
    val homeTeam = data.meta.homeTeams.firstOrNull { it.id == homeId } ?: data.meta.homeTeams.firstOrNull()
    val teamMatches = remember(data.matches, homeId) {
        data.matches.filter { it.home.id == homeId || it.away.id == homeId }
    }
    val nextMatch = remember(teamMatches) {
        teamMatches.filter { !it.isPast }.minByOrNull { it.startUtc }
    }
    val lastMatch = remember(teamMatches) {
        teamMatches.filter { it.isPast }.maxByOrNull { it.startUtc }
    }
    val competitions = remember(data.meta.competitions) {
        data.meta.competitions.associateBy { it.key }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            TeamHeader(
                name = homeTeam?.name ?: "",
                league = homeTeam?.league ?: "",
                rank = homeTeam?.rank ?: 0,
                pts = homeTeam?.pts ?: 0,
                logoPath = "logos/${homeTeam?.id ?: homeId}.png",
            )
        }
        item { SectionTitle("下一场 · 主队") }
        item {
            if (nextMatch != null) {
                MatchCard(nextMatch, competitions[nextMatch.competition], showScore = false)
            } else {
                EmptyCard("暂无未开赛赛程")
            }
        }
        item { SectionTitle("最近战报") }
        item {
            if (lastMatch != null) {
                MatchCard(lastMatch, competitions[lastMatch.competition], showScore = true)
            } else {
                EmptyCard("暂无已结束比赛")
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickCard("赛程日历", "1896 场比赛", Modifier.weight(1f), onOpenFixtures)
                QuickCard("赛事排名", "六项赛事积分榜", Modifier.weight(1f), onOpenStandings)
            }
        }
        item {
            Text(
                "数据快照 ${data.meta.generatorVersion} · ${data.meta.season} · 来源 ESPN",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun TeamHeader(name: String, league: String, rank: Int, pts: Int, logoPath: String) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(colors.primaryContainer, colors.surface)
                )
            )
            .padding(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            AssetIcon(path = logoPath, size = 64.dp)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = name.ifEmpty { "MatchdaySiu" },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                )
                Text(
                    text = "${league.uppercase()} · 第${rank} · ${pts}分",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun MatchCard(match: MatchItem, competition: Competition?, showScore: Boolean) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.4f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = competition?.name ?: match.competition,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(parseHex(competition?.accent ?: "#1F6F4A")),
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${match.dateCst} ${match.timeCst}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TeamSide(match.home, Modifier.weight(1f))
                Text(
                    text = if (showScore && match.scoreText.isNotEmpty()) match.scoreText else "VS",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
                TeamSide(match.away, Modifier.weight(1f))
            }
            if (match.venue.isNotEmpty()) {
                Text(
                    text = "球场 · ${match.venue}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            if (!match.timeConfirmed) {
                Text(
                    text = "开球时间待定",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TeamSide(team: TeamRef, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AssetIcon(path = "logos/${team.id}.png", size = 44.dp)
        Text(
            text = team.name,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun QuickCard(title: String, subtitle: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.4f)),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun EmptyCard(text: String) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.4f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            textAlign = TextAlign.Center,
        )
    }
}

fun parseHex(hex: String): Long = runCatching {
    val clean = hex.trim().removePrefix("#")
    if (clean.length == 6) {
        0xFF000000L or clean.toLong(16)
    } else {
        0xFF1F6F4AL
    }
}.getOrDefault(0xFF1F6F4AL)
