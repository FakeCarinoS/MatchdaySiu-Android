@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.animation.ExperimentalSharedTransitionApi::class,
)

package com.fctools.matchdaysiu.ui

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.fctools.matchdaysiu.common.colorOf
import com.fctools.matchdaysiu.common.compLabel
import com.fctools.matchdaysiu.common.money
import com.fctools.matchdaysiu.common.posLabel
import com.fctools.matchdaysiu.common.t
import com.fctools.matchdaysiu.data.McExploreClub
import com.fctools.matchdaysiu.data.McExploreCoach
import com.fctools.matchdaysiu.data.McExplorePlayer
import com.fctools.matchdaysiu.data.McHonor
import com.fctools.matchdaysiu.data.McMatch
import com.fctools.matchdaysiu.data.McTransfer
import com.fctools.matchdaysiu.data.NameCatalog
import com.fctools.matchdaysiu.data.footSearchText
import com.fctools.matchdaysiu.data.jerseySearchText
import com.fctools.matchdaysiu.data.leagueSearchText
import com.fctools.matchdaysiu.data.positionSearchText
import com.fctools.matchdaysiu.data.queryMatchScore
import com.fctools.matchdaysiu.model.AppStore
import kotlinx.coroutines.delay
import java.util.Locale

private const val EX_ALL = "all"
private const val EX_PLAYER = "player"
private const val EX_COACH = "coach"
private const val EX_CLUB = "club"
private const val EX_FOLLOW = "follow"
private val EX_TABS = listOf(EX_ALL, EX_PLAYER, EX_COACH, EX_CLUB, EX_FOLLOW)
private val EX_LEAGUES = listOf("", "laliga", "epl", "seriea", "bundesliga", "ligue1", "eng2")
private val EX_POSITIONS = listOf("", "gk", "df", "mf", "fw")
private val EX_SORTS = listOf("value", "goals", "age")

private data class ExploreNav(val kind: String, val id: String)
private data class ExploreTransferHit(val transfer: McTransfer, val clubId: String, val clubName: String)
private class ExploreTransferIndex(
    val byClub: Map<String, List<McTransfer>>,
    val byPlayerId: Map<String, List<ExploreTransferHit>>,
    val byPlayerName: Map<String, List<ExploreTransferHit>>,
)
private data class ExploreResults(
    val players: List<McExplorePlayer>,
    val coaches: List<McExploreCoach>,
    val clubs: List<McExploreClub>,
)
private data class ExploreSearchOutcome(val results: ExploreResults, val fuzzy: Boolean)

private fun exTabLabel(key: String): String = when (key) {
    EX_PLAYER -> t("球员", "Players")
    EX_COACH -> t("教练", "Coaches")
    EX_CLUB -> t("俱乐部", "Clubs")
    EX_FOLLOW -> t("关注", "Following")
    else -> t("全部", "All")
}

private fun exKindLabel(kind: String): String = when (kind) {
    EX_PLAYER -> t("球员", "Player")
    EX_COACH -> t("教练", "Coach")
    else -> t("俱乐部", "Club")
}

private fun exPositionLabel(group: String): String = when (group) {
    "gk" -> t("门将", "GK")
    "df" -> t("后卫", "DEF")
    "mf" -> t("中场", "MID")
    "fw" -> t("前锋", "FWD")
    else -> t("全部位置", "All")
}

private fun exSortLabel(key: String): String = when (key) {
    "goals" -> t("进球", "Goals")
    "age" -> t("年龄", "Age")
    else -> t("身价", "Value")
}

private fun exFootLabel(raw: String): String = when (raw) {
    "left" -> t("左脚", "Left")
    "right" -> t("右脚", "Right")
    "both" -> t("双脚", "Both")
    else -> "—"
}

private fun exAgeText(value: Double): String =
    if (value > 0) "${String.format(Locale.US, "%.1f", value)} ${t("岁", "yrs")}" else "—"

private fun exInitials(text: String): String = if (text.isNotEmpty()) text.substring(0, 1) else "?"

private fun exCapacityText(value: Int?): String {
    if (value == null || value <= 0) return "—"
    return value.toString().reversed().chunked(3).joinToString(",").reversed()
}

private fun exClubAlt(s: AppStore, teamId: String): String {
    val ref = s.team(teamId) ?: return ""
    return "${ref.name ?: ""} ${ref.name_en ?: ""} ${ref.abbr ?: ""}"
}

private fun exPlayerHay(s: AppStore, item: McExplorePlayer): String {
    val raw = listOf(
        item.name, item.rawName, item.subName, item.clubName, exClubAlt(s, item.clubId),
        positionSearchText(item.position, item.positionGroup, item.slotName),
        leagueSearchText(item.league),
        footSearchText(item.foot),
        jerseySearchText(item.jersey),
    ).joinToString(" ")
    return NameCatalog.nameKey(raw)
}

private fun exCoachHay(s: AppStore, item: McExploreCoach): String {
    val raw = listOf(
        item.name, item.rawName, item.subName, item.clubName, exClubAlt(s, item.clubId),
        leagueSearchText(item.league),
    ).joinToString(" ")
    return NameCatalog.nameKey(raw)
}

private fun exClubHay(s: AppStore, item: McExploreClub): String {
    val club = s.club(item.id)
    val team = club?.name ?: ""
    val profile = club?.profile
    val raw = listOf(
        item.name, item.rawName, item.officialName, item.city, item.country, item.stadium,
        team, profile?.short_name ?: "", profile?.abbreviation ?: "", profile?.name ?: "",
        profile?.official_name ?: "", exClubAlt(s, item.id), leagueSearchText(item.league),
    ).joinToString(" ")
    return NameCatalog.nameKey(raw)
}

private fun exAgeCompare(a: McExplorePlayer, b: McExplorePlayer): Int {
    if (a.age == 0 && b.age == 0) return b.value.compareTo(a.value)
    if (a.age == 0) return 1
    if (b.age == 0) return -1
    if (a.age != b.age) return a.age.compareTo(b.age)
    return b.value.compareTo(a.value)
}

private fun exPlayerSort(a: McExplorePlayer, b: McExplorePlayer, sort: String): Int = when (sort) {
    "goals" -> if (a.goals != b.goals) b.goals.compareTo(a.goals) else b.value.compareTo(a.value)
    "age" -> exAgeCompare(a, b)
    else -> b.value.compareTo(a.value)
}

/** Mirrors harmony applyFilters/applyFiltersPass: exact/substring/alias first, fuzzy only if nothing matched. */
private fun exFilter(
    players: List<McExplorePlayer>,
    coaches: List<McExploreCoach>,
    clubs: List<McExploreClub>,
    hay: Map<String, String>,
    query: String,
    posFilter: String,
    subPosFilter: String,
    leagueFilter: String,
    playerSort: String,
    allowFuzzy: Boolean,
): ExploreResults {
    val q = query.trim()
    val pScored = ArrayList<Pair<McExplorePlayer, Double>>()
    for (item in players) {
        if (leagueFilter.isNotEmpty() && item.league != leagueFilter) continue
        if (posFilter.isNotEmpty() && item.positionGroup != posFilter) continue
        if (subPosFilter.isNotEmpty() && item.position != subPosFilter) continue
        val score = queryMatchScore(q, hay["player:${item.id}"] ?: "", allowFuzzy)
        if (score <= 0.0) continue
        pScored.add(item to score)
    }
    pScored.sortWith(Comparator { a, b ->
        val c = b.second.compareTo(a.second)
        if (c != 0) c else exPlayerSort(a.first, b.first, playerSort)
    })
    val pList = pScored.map { it.first }
    val cScored = ArrayList<Pair<McExploreCoach, Double>>()
    for (item in coaches) {
        if (leagueFilter.isNotEmpty() && item.league != leagueFilter) continue
        val score = queryMatchScore(q, hay["coach:${item.id}"] ?: "", allowFuzzy)
        if (score <= 0.0) continue
        cScored.add(item to score)
    }
    cScored.sortWith(Comparator { a, b ->
        val c = b.second.compareTo(a.second)
        if (c != 0) c else b.first.clubValue.compareTo(a.first.clubValue)
    })
    val cList = cScored.map { it.first }
    val clubScored = ArrayList<Pair<McExploreClub, Double>>()
    for (item in clubs) {
        if (leagueFilter.isNotEmpty() && item.league != leagueFilter) continue
        val score = queryMatchScore(q, hay["club:${item.id}"] ?: "", allowFuzzy)
        if (score <= 0.0) continue
        clubScored.add(item to score)
    }
    clubScored.sortWith(Comparator { a, b ->
        val c = b.second.compareTo(a.second)
        if (c != 0) c else b.first.marketValue.compareTo(a.first.marketValue)
    })
    val clubList = clubScored.map { it.first }
    return ExploreResults(pList, cList, clubList)
}

private fun exResultsEmpty(r: ExploreResults): Boolean =
    r.players.isEmpty() && r.coaches.isEmpty() && r.clubs.isEmpty()

private fun exSubPosOptions(group: String): List<String> = when (group) {
    "gk" -> listOf("Goalkeeper")
    "df" -> listOf("Centre-Back", "Left-Back", "Right-Back")
    "mf" -> listOf("Central Midfield", "Defensive Midfield", "Attacking Midfield", "Left Midfield", "Right Midfield")
    "fw" -> listOf("Centre-Forward", "Left Winger", "Right Winger", "Second Striker")
    else -> emptyList()
}

private fun exTransferFeeText(tr: McTransfer): String {
    val fee = tr.fee ?: 0.0
    if (fee > 0) return money(fee)
    return when (tr.type ?: "") {
        "loan" -> t("租借", "Loan")
        "freeTransfer" -> t("自由身", "Free")
        "endOfLoan" -> t("租借结束", "Loan end")
        "internal" -> t("内部调整", "Internal")
        else -> t("未披露", "Undisclosed")
    }
}

private fun exTransferDirectionText(tr: McTransfer): String =
    if ((tr.direction ?: "") == "in") t("转入", "In") else t("转出", "Out")

private fun exTransferPlayerName(s: AppStore, tr: McTransfer): String {
    val pid = tr.player_id ?: ""
    val raw = tr.player ?: ""
    return if (pid.isNotEmpty()) s.playerName(pid, raw) else raw
}

private fun exBuildTransferIndex(s: AppStore, clubs: List<McExploreClub>): ExploreTransferIndex {
    val byClub = HashMap<String, List<McTransfer>>()
    val byId = HashMap<String, MutableList<ExploreTransferHit>>()
    val byName = HashMap<String, MutableList<ExploreTransferHit>>()
    for (club in clubs) {
        val sorted = (s.transferTeam(club.id)?.transfers ?: emptyList()).sortedByDescending { it.date ?: "" }
        byClub[club.id] = sorted
        for (tr in sorted) {
            val hit = ExploreTransferHit(tr, club.id, club.name)
            val pid = tr.player_id ?: ""
            if (pid.isNotEmpty()) byId.getOrPut(pid) { ArrayList() }.add(hit)
            val key = NameCatalog.nameKey(tr.player ?: "")
            if (key.isNotEmpty()) byName.getOrPut(key) { ArrayList() }.add(hit)
        }
    }
    return ExploreTransferIndex(byClub, byId, byName)
}

private fun exPlayerTransfers(item: McExplorePlayer, idx: ExploreTransferIndex): List<ExploreTransferHit> {
    val candidates = ArrayList<ExploreTransferHit>()
    idx.byPlayerId[item.id]?.let { candidates.addAll(it) }
    for (key in listOf(NameCatalog.nameKey(item.rawName), NameCatalog.nameKey(item.subName))) {
        if (key.isEmpty()) continue
        idx.byPlayerName[key]?.let { candidates.addAll(it) }
    }
    val out = ArrayList<ExploreTransferHit>()
    val seen = HashSet<String>()
    for (hit in candidates) {
        val key = "${hit.clubId}|${hit.transfer.date ?: ""}|${hit.transfer.direction ?: ""}|" +
            "${hit.transfer.player_id ?: ""}|${hit.transfer.other_club ?: ""}"
        if (!seen.add(key)) continue
        out.add(hit)
    }
    out.sortByDescending { it.transfer.date ?: "" }
    return out
}

private fun exShareText(context: Context, text: String) {
    try {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(send, t("分享", "Share")))
    } catch (_: Exception) {
    }
}

// ---------------------------------------------------------------------------
// Small shared pieces
// ---------------------------------------------------------------------------

private fun Modifier.exCard(s: AppStore): Modifier {
    val shape = RoundedCornerShape(McTokens.RadiusCard)
    return clip(shape).background(colorOf(s.surface())).border(1.dp, colorOf(s.edgeColor()), shape)
}

private fun exHighlightMarks(text: String, rawQuery: String): BooleanArray? {
    val tokens = NameCatalog.nameKey(rawQuery).split(' ').filter { it.isNotEmpty() }
    if (tokens.isEmpty()) return null
    val hay = text.lowercase()
    if (hay.length != text.length) return null
    val marks = BooleanArray(text.length)
    for (token in tokens) {
        var from = 0
        while (from < hay.length) {
            val at = hay.indexOf(token, from)
            if (at < 0) break
            for (k in at until minOf(at + token.length, marks.size)) marks[k] = true
            from = at + token.length
        }
    }
    return marks
}

@Composable
private fun ExploreHighlightText(
    text: String,
    query: String,
    fontSize: TextUnit,
    weight: FontWeight,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
) {
    val accent = colorOf(AppStore.get().themePalette().accent)
    val marks = remember(text, query) { exHighlightMarks(text, query) }
    val rendered: AnnotatedString = remember(text, query, marks, accent) {
        if (marks == null) {
            AnnotatedString(text)
        } else {
            buildAnnotatedString {
                var i = 0
                while (i < text.length) {
                    val hit = marks[i]
                    var j = i + 1
                    while (j < text.length && marks[j] == hit) j++
                    if (hit) {
                        withStyle(SpanStyle(color = accent, fontWeight = FontWeight.Bold)) {
                            append(text.substring(i, j))
                        }
                    } else {
                        append(text.substring(i, j))
                    }
                    i = j
                }
            }
        }
    }
    Text(
        text = rendered,
        fontSize = fontSize,
        fontWeight = weight,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
private fun ExploreSectionHead(title: String, action: String = "", onAction: () -> Unit = {}) {
    val p = AppStore.get().themePalette()
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink), modifier = Modifier.weight(1f))
        if (action.isNotEmpty()) {
            Text(action, fontSize = 11.sp, color = colorOf(p.accent), modifier = Modifier.clickable(onClick = onAction).padding(6.dp))
        }
    }
}

@Composable
private fun ExploreActionButton(
    label: String,
    active: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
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
                onClick = { tapHaptic(); onClick() },
            )
            .minimumInteractiveComponentSize()
            .height(McTokens.ButtonHeight)
            .background(colorOf(if (active) p.accent else s.surface()))
            .border(1.dp, colorOf(if (active) p.accent else p.line), shape)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            fontSize = McTokens.FontLabel,
            fontWeight = FontWeight.Medium,
            color = if (active) Color.White else colorOf(p.ink),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ExploreStatBox(value: String, label: String, modifier: Modifier = Modifier) {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(
        modifier = modifier.exCard(s).padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink), maxLines = 1)
        Text(label, fontSize = 11.sp, color = colorOf(p.muted), maxLines = 1)
    }
}

@Composable
private fun ExploreInfoRow(label: String, value: String) {
    val p = AppStore.get().themePalette()
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 11.sp, color = colorOf(p.muted), modifier = Modifier.width(72.dp))
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink), modifier = Modifier.weight(1f))
    }
}

@Composable
private fun ExplorePlayerAvatar(item: McExplorePlayer, size: Dp, modifier: Modifier = Modifier) {
    val s = AppStore.get()
    val p = s.themePalette()
    val hasBundled = item.photoId.isNotEmpty() && s.photoUrl(item.photoId).isNotEmpty()
    when {
        hasBundled -> PlayerPhoto(id = item.photoId, name = item.name, size = size, modifier = modifier)
        item.image.isNotEmpty() -> AsyncImage(
            model = item.image,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier.size(size).clip(CircleShape).background(colorOf(p.accentSoft)),
        )
        else -> Box(
            modifier.size(size).clip(CircleShape).background(colorOf(p.accentSoft)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                exInitials(item.name),
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.Bold,
                color = colorOf(p.accent),
            )
        }
    }
}

/** 08 — shared-element header expansion inside player detail (tap header to expand/collapse). */
@Composable
private fun SharedPlayerHeader(value: McExplorePlayer) {
    val s = AppStore.get()
    val p = s.themePalette()
    var expanded by remember(value.id) { mutableStateOf(false) }
    SharedTransitionLayout(Modifier.fillMaxWidth()) {
        AnimatedContent(
            targetState = expanded,
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(160)) },
            label = "explorePlayerHeader",
        ) { open ->
            val avs = this
            val avatarKey = "exploreHeadAvatar:${value.id}"
            val nameKey = "exploreHeadName:${value.id}"
            if (!open) {
                Row(
                    Modifier.fillMaxWidth().clickable { expanded = true }.padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ExplorePlayerAvatar(
                        value, 64.dp,
                        Modifier.sharedElement(rememberSharedContentState(avatarKey), animatedVisibilityScope = avs),
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            s.playerName(value.id, value.rawName),
                            fontSize = 19.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink),
                            modifier = Modifier.sharedElement(rememberSharedContentState(nameKey), animatedVisibilityScope = avs),
                        )
                        if (value.subName.isNotEmpty()) Text(value.subName, fontSize = 11.sp, color = colorOf(p.muted))
                        Text(
                            "${value.clubName} · ${posLabel(value.position)}${if (value.value > 0) " · ${money(value.value)}" else ""}",
                            fontSize = 11.sp, color = colorOf(p.inkSoft),
                        )
                    }
                }
            } else {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(McTokens.RadiusCard))
                        .background(colorOf(s.surfaceSoft()))
                        .clickable { expanded = false }
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ExplorePlayerAvatar(
                            value, 88.dp,
                            Modifier.sharedElement(rememberSharedContentState(avatarKey), animatedVisibilityScope = avs),
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                s.playerName(value.id, value.rawName),
                                fontSize = 21.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink),
                                modifier = Modifier.sharedElement(rememberSharedContentState(nameKey), animatedVisibilityScope = avs),
                            )
                            if (value.subName.isNotEmpty()) Text(value.subName, fontSize = 11.sp, color = colorOf(p.muted))
                            Text(
                                "${value.clubName} · ${posLabel(value.position)}",
                                fontSize = 11.sp, color = colorOf(p.inkSoft),
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(if (value.value > 0) money(value.value) else "—", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colorOf(p.accent))
                        if (value.hasSeason) {
                            Text("${value.goals} ${t("球", "G")} · ${value.assists} ${t("助", "A")}", fontSize = 11.sp, color = colorOf(p.inkSoft))
                        }
                        Text(t("再点一下收起", "Tap to collapse"), fontSize = 11.sp, color = colorOf(p.muted))
                    }
                }
            }
        }
    }
}

@Composable
private fun ExplorePlayerRow(item: McExplorePlayer, query: String, onClick: () -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.fillMaxWidth().exCard(s)
                .combinedClickable(onClick = onClick, onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    menuOpen = true
                })
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ExplorePlayerAvatar(item, 42.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ExploreHighlightText(item.name, query, 13.sp, FontWeight.Medium, colorOf(p.ink), Modifier.weight(1f))
                    if (s.isFavPlayer(item.id)) {
                        Icon(Icons.Filled.Star, contentDescription = t("已关注", "Following"), tint = colorOf(p.accent), modifier = Modifier.size(13.dp))
                    }
                }
                if (item.subName.isNotEmpty()) {
                    Text(item.subName, fontSize = 11.sp, color = colorOf(p.muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                val line = buildString {
                    append(item.clubName)
                    if (item.position.isNotEmpty()) append(" · ${posLabel(item.position)}")
                }
                Text(line, fontSize = 11.sp, color = colorOf(p.inkSoft), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(if (item.value > 0) money(item.value) else "—", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colorOf(p.accent))
                if (item.hasSeason) {
                    Text("${item.goals} ${t("球", "G")} · ${item.assists} ${t("助", "A")}", fontSize = 11.sp, color = colorOf(p.muted))
                } else {
                    Text(t("暂无明细", "No stats"), fontSize = 11.sp, color = colorOf(p.muted))
                }
            }
        }
        val actions = ArrayList<Pair<String, () -> Unit>>()
        actions.add(
            (if (s.isFavPlayer(item.id)) t("取消关注", "Unfollow") else t("关注", "Follow")) to {
                s.toggleFavPlayer(item.id)
            }
        )
        actions.add(t("复制名字", "Copy name") to { copyToClipboard(context, item.name) })
        actions.add(t("分享", "Share") to {
            exShareText(context, "${t("球员", "Player")} · ${item.name}\n${item.clubName}\nmatchdaysiu://player?id=${item.id}\nMatchdaySiu")
        })
        ExploreRowMenu(menuOpen, { menuOpen = false }, actions)
    }
}

@Composable
private fun ExploreCoachRow(item: McExploreCoach, query: String, onClick: () -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.fillMaxWidth().exCard(s)
                .combinedClickable(onClick = onClick, onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    menuOpen = true
                })
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(colorOf(p.accentSoft)),
                contentAlignment = Alignment.Center,
            ) {
                Text(exInitials(item.name), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = colorOf(p.accent))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ExploreHighlightText(item.name, query, 13.sp, FontWeight.Medium, colorOf(p.ink), Modifier.weight(1f))
                    if (s.isFavCoach(item.id)) {
                        Icon(Icons.Filled.Star, contentDescription = t("已关注", "Following"), tint = colorOf(p.accent), modifier = Modifier.size(13.dp))
                    }
                }
                if (item.subName.isNotEmpty()) {
                    Text(item.subName, fontSize = 11.sp, color = colorOf(p.muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(
                    "${item.clubName}${if (item.since.isNotEmpty()) " · ${t("自", "since")} ${item.since}" else if (item.league.isNotEmpty()) " · ${compLabel(item.league)}" else ""}",
                    fontSize = 11.sp, color = colorOf(p.inkSoft), maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (item.clubValue > 0) {
                Text(money(item.clubValue), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colorOf(p.accent))
            }
        }
        val actions = ArrayList<Pair<String, () -> Unit>>()
        actions.add(
            (if (s.isFavCoach(item.id)) t("取消关注", "Unfollow") else t("关注", "Follow")) to {
                s.toggleFavCoach(item.id)
            }
        )
        actions.add(t("复制名字", "Copy name") to { copyToClipboard(context, item.name) })
        actions.add(t("分享", "Share") to {
            exShareText(context, "${t("教练", "Coach")} · ${item.name}\n${item.clubName}\nmatchdaysiu://coach?id=${item.id}\nMatchdaySiu")
        })
        ExploreRowMenu(menuOpen, { menuOpen = false }, actions)
    }
}

@Composable
private fun ExploreClubRow(item: McExploreClub, query: String, onClick: () -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.fillMaxWidth().exCard(s)
                .combinedClickable(onClick = onClick, onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    menuOpen = true
                })
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Logo(item.id, 40.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ExploreHighlightText(item.name, query, 13.sp, FontWeight.Medium, colorOf(p.ink))
                val sub = when {
                    item.officialName.isNotEmpty() && item.officialName != item.name -> item.officialName
                    item.rawName.isNotEmpty() && item.rawName != item.name -> item.rawName
                    else -> ""
                }
                if (sub.isNotEmpty()) {
                    Text(sub, fontSize = 11.sp, color = colorOf(p.muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                val line = buildString {
                    if (item.league.isNotEmpty()) append(compLabel(item.league))
                    if (item.city.isNotEmpty()) append(" · ${item.city}")
                    if (item.marketValue > 0) append(" · ${money(item.marketValue)}")
                }
                Text(line, fontSize = 11.sp, color = colorOf(p.inkSoft), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        val actions = ArrayList<Pair<String, () -> Unit>>()
        if (item.id != s.homeId) {
            actions.add(
                (if (s.clubFollowed(item.id)) t("取消关注", "Unfollow") else t("关注", "Follow")) to {
                    s.toggleClubFollow(item.id)
                }
            )
        }
        actions.add(t("复制名字", "Copy name") to { copyToClipboard(context, item.name) })
        actions.add(t("分享", "Share") to {
            exShareText(context, "${t("俱乐部", "Club")} · ${item.name}\nmatchdaysiu://club?id=${item.id}\nMatchdaySiu")
        })
        ExploreRowMenu(menuOpen, { menuOpen = false }, actions)
    }
}

@Composable
private fun ExploreRowMenu(expanded: Boolean, onDismiss: () -> Unit, actions: List<Pair<String, () -> Unit>>) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        for (entry in actions) {
            DropdownMenuItem(
                text = { Text(entry.first, fontSize = 13.sp) },
                onClick = {
                    entry.second()
                    onDismiss()
                },
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Main page
// ---------------------------------------------------------------------------

@Composable
fun ExplorePage() {
    val s = AppStore.get()
    val p = s.themePalette()
    val context = LocalContext.current
    val toast = rememberToast()

    val players = s.explorePlayers()
    val coaches = s.exploreCoaches()
    val clubs = s.exploreClubs()
    val playerMap = remember(players) { players.associateBy { it.id } }
    val coachMap = remember(coaches) { coaches.associateBy { it.id } }
    val clubMap = remember(clubs) { clubs.associateBy { it.id } }

    val hay = remember(players, coaches, clubs, s.lang, s.homeId, s.dataVersion) {
        val m = HashMap<String, String>()
        for (item in players) m["player:${item.id}"] = exPlayerHay(s, item)
        for (item in coaches) m["coach:${item.id}"] = exCoachHay(s, item)
        for (item in clubs) m["club:${item.id}"] = exClubHay(s, item)
        m
    }

    var tab by remember { mutableStateOf(s.exploreTab.ifEmpty { EX_ALL }) }
    var query by remember { mutableStateOf(s.exploreQuery) }
    var appliedQuery by remember { mutableStateOf(s.exploreAppliedQuery) }
    var posFilter by remember { mutableStateOf(s.explorePosFilter) }
    var subPosFilter by remember { mutableStateOf(s.exploreSubPosFilter) }
    var leagueFilter by remember { mutableStateOf(s.exploreLeagueFilter) }
    var playerSort by remember { mutableStateOf(s.explorePlayerSort.ifEmpty { "value" }) }
    var visibleCount by remember { mutableStateOf(s.exploreVisibleCount.coerceAtLeast(30)) }

    // Keep the Explore list state while switching modules.
    SideEffect {
        s.exploreTab = tab
        s.exploreQuery = query
        s.exploreAppliedQuery = appliedQuery
        s.explorePosFilter = posFilter
        s.exploreSubPosFilter = subPosFilter
        s.exploreLeagueFilter = leagueFilter
        s.explorePlayerSort = playerSort
        s.exploreVisibleCount = visibleCount
    }
    val listState = remember { LazyListState(s.exploreScrollIndex, s.exploreScrollOffset) }
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (index, offset) ->
                s.exploreScrollIndex = index
                s.exploreScrollOffset = offset
            }
    }

    var detailKind by remember { mutableStateOf("") }
    var detailId by remember { mutableStateOf("") }
    var detailStack by remember { mutableStateOf<List<ExploreNav>>(emptyList()) }
    var compareOpen by remember { mutableStateOf(false) }
    var compareBaseId by remember { mutableStateOf("") }

    LaunchedEffect(query) {
        if (query.isEmpty()) {
            appliedQuery = ""
        } else {
            delay(160)
            appliedQuery = query
        }
    }

    val outcome: ExploreSearchOutcome = remember(
        players, coaches, clubs, hay, appliedQuery, posFilter, subPosFilter, leagueFilter, playerSort,
    ) {
        val strict = exFilter(players, coaches, clubs, hay, appliedQuery, posFilter, subPosFilter, leagueFilter, playerSort, false)
        if (appliedQuery.trim().isNotEmpty() && exResultsEmpty(strict)) {
            val fuzzy = exFilter(players, coaches, clubs, hay, appliedQuery, posFilter, subPosFilter, leagueFilter, playerSort, true)
            ExploreSearchOutcome(fuzzy, !exResultsEmpty(fuzzy))
        } else {
            ExploreSearchOutcome(strict, false)
        }
    }
    val results: ExploreResults = outcome.results
    val fuzzyActive = outcome.fuzzy

    fun hasEntity(kind: String, id: String): Boolean = when (kind) {
        EX_PLAYER -> playerMap.containsKey(id)
        EX_COACH -> coachMap.containsKey(id)
        EX_CLUB -> clubMap.containsKey(id)
        else -> false
    }

    fun closeAllDetail() {
        detailKind = ""
        detailId = ""
        detailStack = emptyList()
        compareOpen = false
        compareBaseId = ""
    }

    fun openEntity(kind: String, id: String, push: Boolean) {
        if (!hasEntity(kind, id)) return
        if (detailKind.isEmpty()) {
            detailStack = emptyList()
        } else if (push && !(detailKind == kind && detailId == id)) {
            detailStack = detailStack + ExploreNav(detailKind, detailId)
        }
        detailKind = kind
        detailId = id
        compareOpen = false
        s.pushRecent(kind, id)
        if (appliedQuery.trim().isNotEmpty()) s.addSearchHistory(appliedQuery.trim())
    }

    fun detailBack() {
        if (detailStack.isNotEmpty()) {
            val prev = detailStack.last()
            detailStack = detailStack.dropLast(1)
            detailKind = prev.kind
            detailId = prev.id
            compareOpen = false
        } else {
            closeAllDetail()
        }
    }

    // Deep link: consume once the entity data is available.
    LaunchedEffect(s.pendingExploreId, s.dataVersion) {
        val id = s.pendingExploreId
        if (id.isNotEmpty()) {
            val kind = s.pendingExploreKind
            s.clearPendingExplore()
            if (hasEntity(kind, id)) openEntity(kind, id, false)
        }
    }

    BackHandler(enabled = detailKind.isNotEmpty() && !compareOpen) { detailBack() }
    BackHandler(enabled = compareOpen) { compareOpen = false }

    if (compareOpen) {
        ExploreComparePane(
            initialBaseId = compareBaseId,
            players = players,
            hay = hay,
            onBack = { compareOpen = false },
            onCloseAll = { closeAllDetail() },
        )
        return
    }

    if (detailKind.isNotEmpty() && hasEntity(detailKind, detailId)) {
        ExploreDetailPane(
            kind = detailKind,
            id = detailId,
            players = players,
            coaches = coaches,
            clubs = clubs,
            onOpen = { kind, id -> openEntity(kind, id, true) },
            onBack = { detailBack() },
            onClose = { closeAllDetail() },
            onCompare = { playerId ->
                compareBaseId = playerId
                compareOpen = true
            },
        )
        return
    }

    fun switchTab(key: String) {
        if (tab == key) return
        tab = key
        visibleCount = 30
    }

    fun goTabQuery(key: String, q: String) {
        tab = key
        query = q
        appliedQuery = q
        visibleCount = 30
    }

    fun browseAll(target: String) {
        tab = target
        query = ""
        appliedQuery = ""
        posFilter = ""
        subPosFilter = ""
        leagueFilter = ""
        visibleCount = 30
    }

    val totalLine = "${t("收录", "Indexed")} ${clubs.size} ${t("家俱乐部", "clubs")} · " +
        "${players.size} ${t("名球员", "players")} · ${coaches.size} ${t("位教练", "coaches")}"
    val hotQueries = remember(players, coaches, clubs, s.lang) {
        val out = ArrayList<String>()
        for (p in players.take(3)) out.add(s.playerShort(p.id, p.rawName))
        for (c in clubs.take(2)) out.add(c.name)
        for (c in coaches.take(1)) out.add(c.name)
        out.filter { it.isNotBlank() }.distinct().take(6)
    }

    ScreenLazyColumn(state = listState, spacing = 10.dp) {
        item(key = "ex-title") {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(t("探索", "Explore"), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
                Text(totalLine, fontSize = 11.sp, color = colorOf(p.muted))
            }
        }
        item(key = "ex-search") {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it; visibleCount = 30 },
                placeholder = { Text(t("搜球员/教练/俱乐部，支持昵称与模糊拼写", "Search players, coaches, clubs — nicknames & fuzzy"), fontSize = 12.sp) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    appliedQuery = query
                    visibleCount = 30
                    if (query.trim().isNotEmpty()) s.addSearchHistory(query.trim())
                }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item(key = "ex-tabs") {
            McChipRow(
                labels = EX_TABS.map { exTabLabel(it) },
                actives = EX_TABS.map { it == tab },
                onPick = { switchTab(EX_TABS[it]) },
            )
        }
        if (query.isEmpty() && tab != EX_FOLLOW) {
            item(key = "ex-search-hints") {
                ExploreSearchHints(
                    history = s.searchHistory,
                    hot = hotQueries,
                    onPick = { term ->
                        query = term
                        appliedQuery = term
                        visibleCount = 30
                        s.addSearchHistory(term)
                    },
                    onClearHistory = { s.clearSearchHistory() },
                )
            }
        }

        if (tab == EX_PLAYER) {
            item(key = "ex-player-filters") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    McChipRow(
                        labels = EX_POSITIONS.map { exPositionLabel(it) },
                        actives = EX_POSITIONS.map { it == posFilter },
                        onPick = { idx ->
                            posFilter = EX_POSITIONS[idx]
                            subPosFilter = ""
                            visibleCount = 30
                        },
                    )
                    if (posFilter.isNotEmpty()) {
                        val opts = exSubPosOptions(posFilter)
                        McChipRow(
                            labels = listOf(t("全部细分", "All")) + opts.map { posLabel(it) },
                            actives = listOf(subPosFilter == "") + opts.map { it == subPosFilter },
                            onPick = { idx ->
                                subPosFilter = if (idx == 0) "" else opts[idx - 1]
                                visibleCount = 30
                            },
                        )
                    }
                    McChipRow(
                        labels = EX_SORTS.map { "${t("按", "By")} ${exSortLabel(it)}" },
                        actives = EX_SORTS.map { it == playerSort },
                        onPick = { playerSort = EX_SORTS[it]; visibleCount = 30 },
                    )
                }
            }
        }

        if (tab != EX_FOLLOW) {
            item(key = "ex-leagues") {
                McChipRow(
                    labels = EX_LEAGUES.map { if (it.isEmpty()) t("全部联赛", "All leagues") else compLabel(it) },
                    actives = EX_LEAGUES.map { it == leagueFilter },
                    onPick = { leagueFilter = EX_LEAGUES[it]; visibleCount = 30 },
                )
            }
        }
        if (fuzzyActive && tab != EX_FOLLOW) {
            item(key = "ex-fuzzy-hint") {
                Text(
                    t("已按模糊匹配显示", "Showing fuzzy matches"),
                    fontSize = 11.sp,
                    color = colorOf(p.accent),
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
            }
        }

        when (tab) {
            EX_PLAYER -> {
                item(key = "ex-player-count") {
                    Text("${results.players.size} ${t("条结果", "results")}", fontSize = 11.sp, color = colorOf(p.muted))
                }
                val rows = results.players.take(visibleCount)
                if (rows.isEmpty()) {
                    item(key = "ex-player-empty") {
                        ExploreEmpty(EX_PLAYER, { browseAll(EX_PLAYER) }, { browseAll(EX_CLUB) })
                    }
                }
                items(rows, key = { "ex-p-${it.id}" }) { item ->
                    ExplorePlayerRow(item, query) { openEntity(EX_PLAYER, item.id, false) }
                }
                if (results.players.size > visibleCount) {
                    item(key = "ex-player-more") {
                        ExploreMoreButton(results.players.size - visibleCount) { visibleCount += 40 }
                    }
                }
            }

            EX_COACH -> {
                item(key = "ex-coach-count") {
                    Text("${results.coaches.size} ${t("条结果", "results")}", fontSize = 11.sp, color = colorOf(p.muted))
                }
                val rows = results.coaches.take(visibleCount)
                if (rows.isEmpty()) {
                    item(key = "ex-coach-empty") {
                        ExploreEmpty(EX_COACH, { browseAll(EX_PLAYER) }, { browseAll(EX_CLUB) })
                    }
                }
                items(rows, key = { "ex-c-${it.id}" }) { item ->
                    ExploreCoachRow(item, query) { openEntity(EX_COACH, item.id, false) }
                }
                if (results.coaches.size > visibleCount) {
                    item(key = "ex-coach-more") {
                        ExploreMoreButton(results.coaches.size - visibleCount) { visibleCount += 40 }
                    }
                }
            }

            EX_CLUB -> {
                item(key = "ex-club-count") {
                    Text("${results.clubs.size} ${t("条结果", "results")}", fontSize = 11.sp, color = colorOf(p.muted))
                }
                val rows = results.clubs.take(visibleCount)
                if (rows.isEmpty()) {
                    item(key = "ex-club-empty") {
                        ExploreEmpty(EX_CLUB, { browseAll(EX_PLAYER) }, { browseAll(EX_CLUB) })
                    }
                }
                items(rows, key = { "ex-cl-${it.id}" }) { item ->
                    ExploreClubRow(item, query) { openEntity(EX_CLUB, item.id, false) }
                }
                if (results.clubs.size > visibleCount) {
                    item(key = "ex-club-more") {
                        ExploreMoreButton(results.clubs.size - visibleCount) { visibleCount += 40 }
                    }
                }
            }

            EX_FOLLOW -> {
                val favP = s.favPlayers.mapNotNull { playerMap[it] }
                val favC = s.favCoaches.mapNotNull { coachMap[it] }
                val followClubs = s.followList().mapNotNull { clubMap[it] }
                if (favP.isEmpty() && favC.isEmpty() && followClubs.isEmpty()) {
                    item(key = "ex-follow-empty") {
                        Text(
                            t("还没有收藏球员或教练，在详情页点「关注」即可收藏", "No saved players or coaches yet. Tap Follow in a profile to save"),
                            fontSize = 12.sp, color = colorOf(p.muted), modifier = Modifier.padding(vertical = 16.dp),
                        )
                    }
                }
                if (favP.isNotEmpty()) {
                    item(key = "ex-follow-ph") { ExploreSectionHead("${t("关注的球员", "Followed players")} · ${favP.size}") }
                    items(favP, key = { "ex-fp-${it.id}" }) { item ->
                        ExplorePlayerRow(item, "") { openEntity(EX_PLAYER, item.id, false) }
                    }
                }
                if (favC.isNotEmpty()) {
                    item(key = "ex-follow-ch") { ExploreSectionHead("${t("关注的教练", "Followed coaches")} · ${favC.size}") }
                    items(favC, key = { "ex-fc-${it.id}" }) { item ->
                        ExploreCoachRow(item, "") { openEntity(EX_COACH, item.id, false) }
                    }
                }
                if (followClubs.isNotEmpty()) {
                    item(key = "ex-follow-clh") { ExploreSectionHead("${t("关注的俱乐部", "Followed clubs")} · ${followClubs.size}") }
                    items(followClubs, key = { "ex-fcl-${it.id}" }) { item ->
                        ExploreClubRow(item, "") { openEntity(EX_CLUB, item.id, false) }
                    }
                }
            }

            else -> {
                // all: aggregate search results + discovery
                val hasQuery = appliedQuery.trim().isNotEmpty()
                if (hasQuery) {
                    item(key = "ex-all-line") {
                        Text(
                            "${results.players.size + results.coaches.size + results.clubs.size} ${t("条结果", "results")}",
                            fontSize = 11.sp, color = colorOf(p.muted),
                        )
                    }
                    if (results.players.isNotEmpty()) {
                        item(key = "ex-all-ph") { ExploreSectionHead("${t("球员", "Players")} · ${results.players.size}", t("查看全部", "See all")) { goTabQuery(EX_PLAYER, query) } }
                        items(results.players.take(5), key = { "ex-ap-${it.id}" }) { item ->
                            ExplorePlayerRow(item, query) { openEntity(EX_PLAYER, item.id, false) }
                        }
                    }
                    if (results.coaches.isNotEmpty()) {
                        item(key = "ex-all-ch") { ExploreSectionHead("${t("教练", "Coaches")} · ${results.coaches.size}", t("查看全部", "See all")) { goTabQuery(EX_COACH, query) } }
                        items(results.coaches.take(5), key = { "ex-ac-${it.id}" }) { item ->
                            ExploreCoachRow(item, query) { openEntity(EX_COACH, item.id, false) }
                        }
                    }
                    if (results.clubs.isNotEmpty()) {
                        item(key = "ex-all-clh") { ExploreSectionHead("${t("俱乐部", "Clubs")} · ${results.clubs.size}", t("查看全部", "See all")) { goTabQuery(EX_CLUB, query) } }
                        items(results.clubs.take(5), key = { "ex-acl-${it.id}" }) { item ->
                            ExploreClubRow(item, query) { openEntity(EX_CLUB, item.id, false) }
                        }
                    }
                    if (exResultsEmpty(results)) {
                        item(key = "ex-all-empty") {
                            ExploreEmpty(EX_ALL, { browseAll(EX_PLAYER) }, { browseAll(EX_CLUB) })
                        }
                    }
                } else {
                    item(key = "ex-all-empty-query") {
                        if (exResultsEmpty(results)) {
                            ExploreEmpty(EX_ALL, { browseAll(EX_PLAYER) }, { browseAll(EX_CLUB) })
                        }
                    }
                    item(key = "ex-home-club") { ExploreHomeClubCard { openEntity(EX_CLUB, s.homeId, false) } }
                    val recents = s.recentItems().filter { hasEntity(it.kind, it.id) }
                    if (recents.isNotEmpty()) {
                        item(key = "ex-recent") {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ExploreSectionHead(t("最近查看", "Recently viewed"))
                                Row(
                                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    for (recent in recents) {
                                        val title = when (recent.kind) {
                                            EX_PLAYER -> playerMap[recent.id]?.name ?: ""
                                            EX_COACH -> coachMap[recent.id]?.name ?: ""
                                            else -> clubMap[recent.id]?.name ?: ""
                                        }
                                        McChip(label = title, compact = true) { openEntity(recent.kind, recent.id, false) }
                                    }
                                }
                            }
                        }
                    }
                    item(key = "ex-hot-ph") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ExploreSectionHead("${t("身价榜 · 球员", "Top players by value")} · ${players.take(5).size}", t("查看全部", "See all")) { switchTab(EX_PLAYER) }
                            players.take(5).forEach { item ->
                                ExplorePlayerRow(item, "") { openEntity(EX_PLAYER, item.id, false) }
                            }
                        }
                    }
                    item(key = "ex-hot-clh") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ExploreSectionHead("${t("豪门 · 俱乐部", "Top clubs by value")} · ${clubs.take(5).size}", t("查看全部", "See all")) { switchTab(EX_CLUB) }
                            clubs.take(5).forEach { item ->
                                ExploreClubRow(item, "") { openEntity(EX_CLUB, item.id, false) }
                            }
                        }
                    }
                    item(key = "ex-hot-ch") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ExploreSectionHead("${t("名帅 · 教练", "Coaches")} · ${coaches.take(3).size}", t("查看全部", "See all")) { switchTab(EX_COACH) }
                            coaches.take(3).forEach { item ->
                                ExploreCoachRow(item, "") { openEntity(EX_COACH, item.id, false) }
                            }
                        }
                    }
                    val hotKeywords = ArrayList<String>()
                    for (item in players.take(5)) hotKeywords.add(item.name)
                    for (item in clubs.take(5)) hotKeywords.add(item.name)
                    for (item in coaches.take(3)) hotKeywords.add(item.name)
                    if (hotKeywords.isNotEmpty()) {
                        item(key = "ex-try-these") {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ExploreSectionHead(t("试试这些", "Try these"))
                                Row(
                                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    hotKeywords.forEach { kw ->
                                        McChip(label = kw, compact = true) { goTabQuery(EX_ALL, kw) }
                                    }
                                }
                            }
                        }
                    }
                    item(key = "ex-bottom") { Spacer(Modifier.height(4.dp)) }
                }
            }
        }
    }
}

@Composable
private fun ExploreMoreButton(remaining: Int, onClick: () -> Unit) {
    val p = AppStore.get().themePalette()
    Box(
        Modifier.fillMaxWidth().exCard(AppStore.get()).clickable(onClick = onClick)
            .minimumInteractiveComponentSize().padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "${t("显示更多", "Show more")} · ${t("剩余", "left")} $remaining",
            fontSize = 12.sp, color = colorOf(p.accent),
        )
    }
}

@Composable
private fun ExploreEmpty(tab: String, onBrowsePlayers: () -> Unit, onBrowseClubs: () -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(
        Modifier.fillMaxWidth().exCard(s).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BouncingBall(ballSize = 56.dp)
        Text(
            when (tab) {
                EX_PLAYER -> t("没有找到球员，换个关键字或筛选条件试试", "No players found, try another keyword or filter")
                EX_COACH -> t("没有找到教练，换个关键字或筛选条件试试", "No coaches found, try another keyword or filter")
                EX_CLUB -> t("没有找到俱乐部，换个关键字或联赛试试", "No clubs found, try another keyword or league")
                else -> t("没有找到匹配的球员、教练或俱乐部", "No matching players, coaches or clubs")
            },
            fontSize = 12.sp, color = colorOf(p.inkSoft), textAlign = TextAlign.Center,
        )
        Text(
            t("试试球队名、位置、常用昵称（如“姆总”“魔笛”），或只输入姓名的一部分", "Try a club, position, nickname (e.g. “KDB”), or part of a name"),
            fontSize = 11.sp, color = colorOf(p.muted), textAlign = TextAlign.Center,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(McTokens.Space8)) {
            ExploreActionButton(t("浏览全部球员", "Browse players"), false, Modifier.weight(1f), onBrowsePlayers)
            ExploreActionButton(t("浏览俱乐部", "Browse clubs"), false, Modifier.weight(1f), onBrowseClubs)
        }
    }
}

@Composable
private fun ExploreSearchHints(
    history: List<String>,
    hot: List<String>,
    onPick: (String) -> Unit,
    onClearHistory: () -> Unit,
) {
    if (history.isEmpty() && hot.isEmpty()) return
    val p = AppStore.get().themePalette()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (history.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t("最近搜索", "Recent searches"), fontSize = 11.sp, color = colorOf(p.muted), modifier = Modifier.weight(1f))
                Text(
                    t("清空", "Clear"),
                    fontSize = 11.sp,
                    color = colorOf(p.accent),
                    modifier = Modifier.clickable(onClick = onClearHistory).padding(horizontal = 4.dp, vertical = 4.dp),
                )
            }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (term in history) {
                    McChip(label = term, compact = true, onTap = { onPick(term) })
                }
            }
        }
        if (hot.isNotEmpty()) {
            Text(t("热门搜索", "Popular"), fontSize = 11.sp, color = colorOf(p.muted))
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (term in hot) {
                    McChip(label = term, compact = true, onTap = { onPick(term) })
                }
            }
        }
    }
}

@Composable
private fun ExploreHomeClubCard(onOpen: () -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    val ref = s.homeTeam()
    val shape = RoundedCornerShape(McTokens.RadiusCard)
    val aurora = rememberAuroraBrush()
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(aurora)
            .border(1.dp, colorOf(s.edgeColor()), shape)
            .clickable(onClick = onOpen)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Logo(s.homeId, 40.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("${t("我的主队", "Your club")} · ${s.displayName(s.homeId)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
            Text(
                "${compLabel(ref?.league ?: "")} · ${t("第", "Rank ")}${ref?.rank ?: 0} · ${ref?.pts ?: 0}${t("分", " pts")}",
                fontSize = 11.sp, color = colorOf(p.muted),
            )
        }
        Text(t("查看资料", "View club"), fontSize = 11.sp, color = colorOf(p.accent))
    }
}

// ---------------------------------------------------------------------------
// Detail pane
// ---------------------------------------------------------------------------

@Composable
private fun ExploreDetailPane(
    kind: String,
    id: String,
    players: List<McExplorePlayer>,
    coaches: List<McExploreCoach>,
    clubs: List<McExploreClub>,
    onOpen: (String, String) -> Unit,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onCompare: (String) -> Unit,
) {
    val s = AppStore.get()
    val p = s.themePalette()
    val context = LocalContext.current

    val player = if (kind == EX_PLAYER) players.firstOrNull { it.id == id } else null
    val coach = if (kind == EX_COACH) coaches.firstOrNull { it.id == id } else null
    val club = if (kind == EX_CLUB) clubs.firstOrNull { it.id == id } else null
    val index = remember(clubs, s.dataVersion) { exBuildTransferIndex(s, clubs) }

    var renameOpen by remember(kind, id) { mutableStateOf(false) }
    var renameDraft by remember(kind, id) { mutableStateOf("") }
    var honorsOpen by remember(kind, id) { mutableStateOf(false) }
    var clubTransfersOpen by remember(kind, id) { mutableStateOf(false) }

    fun shareEntity() {
        val name = when (kind) {
            EX_PLAYER -> player?.let { s.playerName(it.id, it.rawName) } ?: ""
            EX_COACH -> coach?.let { s.coachName(it.id, it.rawName) } ?: ""
            else -> club?.name ?: ""
        }
        if (name.isEmpty()) return
        val sub = when (kind) {
            EX_PLAYER -> player?.let {
                "${it.clubName} · ${posLabel(it.position)}${if (it.value > 0) " · ${money(it.value)}" else ""}"
            } ?: ""
            EX_COACH -> coach?.clubName ?: ""
            else -> club?.let { "${compLabel(it.league)}${if (it.city.isNotEmpty()) " · ${it.city}" else ""}" } ?: ""
        }
        val lines = ArrayList<String>()
        lines.add("${exKindLabel(kind)} · $name")
        if (sub.isNotEmpty()) lines.add(sub)
        lines.add("matchdaysiu://$kind?id=$id")
        lines.add("MatchdaySiu")
        exShareText(context, lines.joinToString("\n"))
    }

    Column(
        Modifier.fillMaxSize().background(colorOf(p.bg)).padding(horizontal = 16.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(top = (s.contentTop + 6).dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                t("‹ 返回", "‹ Back"),
                fontSize = 12.sp,
                color = colorOf(p.accent),
                modifier = Modifier.clickable(onClick = onBack).padding(horizontal = 4.dp, vertical = 8.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "${exKindLabel(kind)} · ${t("详情", "Profile")}",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = colorOf(p.ink),
                modifier = Modifier.weight(1f),
            )
            Text(
                "×",
                fontSize = 20.sp,
                color = colorOf(p.muted),
                modifier = Modifier.clickable(onClick = onClose).padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(bottom = (s.contentBottom + 14).dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (kind) {
                EX_PLAYER -> if (player != null) {
                    val value = player
                    SharedPlayerHeader(value)
                    if (value.hasSeason) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ExploreStatBox(if (value.value > 0) money(value.value) else "—", t("身价", "Value"), Modifier.weight(1f))
                            ExploreStatBox("${value.appearances}", t("出场", "Apps"), Modifier.weight(1f))
                            ExploreStatBox("${value.goals}", t("进球", "Goals"), Modifier.weight(1f))
                            ExploreStatBox("${value.assists}", t("助攻", "Assists"), Modifier.weight(1f))
                        }
                    }
                    Column(Modifier.fillMaxWidth().exCard(s).padding(horizontal = 12.dp, vertical = 4.dp)) {
                        ExploreInfoRow(t("位置", "Position"), "${posLabel(value.position)}${if (value.slotName.isNotEmpty() && value.slotName != posLabel(value.position)) " · ${value.slotName}" else ""}")
                        if (value.jersey.isNotEmpty()) ExploreInfoRow(t("号码", "Number"), "#${value.jersey}")
                        ExploreInfoRow(t("年龄", "Age"), if (value.age > 0) "${value.age}" else "—")
                        ExploreInfoRow(t("惯用脚", "Foot"), exFootLabel(value.foot))
                        ExploreInfoRow(t("首发", "Starts"), "${value.starts} ${t("次", "starts")}")
                    }
                    if (!value.hasSeason) {
                        Text(
                            t("暂无本季详细数据，仅展示身价与基础资料。", "Detailed season stats are not available for this player yet."),
                            fontSize = 11.sp, color = colorOf(p.muted),
                        )
                    }
                    PlayerRadarSection(value)
                    PlayerCareerSection(value)
                    if (renameOpen) {
                        Column(Modifier.fillMaxWidth().exCard(s).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = renameDraft,
                                onValueChange = { renameDraft = it.take(24) },
                                placeholder = { Text(t("输入自定义叫法", "Custom display name"), fontSize = 12.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ExploreActionButton(t("恢复默认", "Reset"), false, Modifier.weight(1f)) {
                                    s.clearCustomPlayerName(value.id, value.rawName)
                                    renameOpen = false
                                }
                                ExploreActionButton(t("取消", "Cancel"), false, Modifier.weight(1f)) { renameOpen = false }
                                ExploreActionButton(t("保存", "Save"), true, Modifier.weight(1f)) {
                                    if (renameDraft.trim().isNotEmpty()) s.setCustomPlayerName(value.id, value.rawName, renameDraft)
                                    renameOpen = false
                                }
                            }
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ExploreActionButton(if (s.isFavPlayer(value.id)) t("已关注", "Following") else t("关注", "Follow"), s.isFavPlayer(value.id), Modifier.weight(1f)) {
                            s.toggleFavPlayer(value.id)
                        }
                        ExploreActionButton(t("改叫法", "Rename"), false, Modifier.weight(1f)) {
                            renameDraft = s.playerName(value.id, value.rawName)
                            renameOpen = true
                        }
                        ExploreActionButton(t("对比", "Compare"), false, Modifier.weight(1f)) { onCompare(value.id) }
                        ExploreActionButton(t("分享", "Share"), false, Modifier.weight(1f)) { shareEntity() }
                    }
                    val transfers = exPlayerTransfers(value, index)
                    if (transfers.isNotEmpty()) {
                        ExploreSectionHead("${t("转会记录", "Transfer history")} · ${transfers.size}")
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            transfers.forEach { hit ->
                                ExploreTransferRow(hit.transfer, hit.clubName) { onOpen(EX_CLUB, hit.clubId) }
                            }
                        }
                    }
                    val mates = players.filter { it.clubId == value.clubId && it.id != value.id }.take(6)
                    if (mates.isNotEmpty()) {
                        ExploreSectionHead("${t("同队球员", "Squad mates")}${if (value.clubName.isNotEmpty()) " · ${value.clubName}" else ""}", t("俱乐部资料", "Club")) {
                            if (value.clubId.isNotEmpty()) onOpen(EX_CLUB, value.clubId)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            mates.forEach { mate ->
                                ExplorePlayerRow(mate, "") { onOpen(EX_PLAYER, mate.id) }
                            }
                        }
                    }
                }

                EX_COACH -> if (coach != null) {
                    val value = coach
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            Modifier.size(64.dp).clip(CircleShape).background(colorOf(p.accentSoft)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(exInitials(s.coachName(value.id, value.rawName)), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = colorOf(p.accent))
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(s.coachName(value.id, value.rawName), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
                            if (value.subName.isNotEmpty()) Text(value.subName, fontSize = 11.sp, color = colorOf(p.muted))
                            Text(
                                if (value.since.isNotEmpty()) "${t("执教自", "In charge since")} ${value.since}" else t("上任时间待补充", "Tenure n/a"),
                                fontSize = 11.sp, color = colorOf(p.inkSoft),
                            )
                        }
                    }
                    val profile = s.club(value.clubId)?.profile
                    val honors = s.club(value.clubId)?.honors ?: emptyList()
                    val honorsCount = honors.sumOf { it.count ?: 0 }
                    if (value.clubId.isNotEmpty()) {
                        Row(
                            Modifier.fillMaxWidth().exCard(s).clickable { onOpen(EX_CLUB, value.clubId) }.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Logo(value.clubId, 38.dp)
                            Column(Modifier.weight(1f)) {
                                Text(value.clubName, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink))
                                Text(
                                    "${compLabel(value.league)}${if (!profile?.stadium.isNullOrEmpty()) " · ${profile?.stadium}" else ""}",
                                    fontSize = 11.sp, color = colorOf(p.muted),
                                )
                            }
                            Text("›", fontSize = 20.sp, color = colorOf(p.muted))
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExploreStatBox(if (value.clubValue > 0) money(value.clubValue) else "—", t("球队身价", "Squad value"), Modifier.weight(1f))
                        ExploreStatBox(exAgeText(profile?.squad?.averageAge ?: 0.0), t("平均年龄", "Avg age"), Modifier.weight(1f))
                        ExploreStatBox("${profile?.squad?.size ?: 0}", t("阵容人数", "Squad"), Modifier.weight(1f))
                        ExploreStatBox("$honorsCount", t("荣誉次数", "Trophies"), Modifier.weight(1f))
                    }
                    if (honors.isNotEmpty()) {
                        ExploreSectionHead(t("俱乐部荣誉", "Club honours"))
                        Column(Modifier.fillMaxWidth().exCard(s).padding(horizontal = 12.dp, vertical = 4.dp)) {
                            honors.take(4).forEach { honor ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(honor.title ?: "", fontSize = 11.sp, color = colorOf(p.ink), modifier = Modifier.weight(1f))
                                    Text("${honor.count ?: 0}×", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colorOf(p.accent))
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExploreActionButton(if (s.isFavCoach(value.id)) t("已关注", "Following") else t("关注", "Follow"), s.isFavCoach(value.id), Modifier.weight(1f)) {
                            s.toggleFavCoach(value.id)
                        }
                        ExploreActionButton(t("分享", "Share"), false, Modifier.weight(1f)) { shareEntity() }
                    }
                    val top = players.filter { it.clubId == value.clubId }.take(6)
                    if (top.isNotEmpty()) {
                        ExploreSectionHead(t("队内身价前列", "Top squad players"))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            top.forEach { mate -> ExplorePlayerRow(mate, "") { onOpen(EX_PLAYER, mate.id) } }
                        }
                    }
                }

                EX_CLUB -> if (club != null) {
                    val value = club
                    val clubTeam = s.club(value.id)
                    val profile = clubTeam?.profile
                    val honors = clubTeam?.honors ?: emptyList()
                    val honorsCount = honors.sumOf { it.count ?: 0 }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Logo(value.id, 64.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(value.name, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
                            if (value.officialName.isNotEmpty() && value.officialName != value.name) {
                                Text(value.officialName, fontSize = 11.sp, color = colorOf(p.muted), maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            Text(
                                "${compLabel(value.league)}${if (value.city.isNotEmpty()) " · ${value.city}" else ""}",
                                fontSize = 11.sp, color = colorOf(p.inkSoft),
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExploreStatBox(if (value.marketValue > 0) money(value.marketValue) else "—", t("身价", "Market value"), Modifier.weight(1f))
                        ExploreStatBox(exAgeText(value.avgAge), t("平均年龄", "Avg age"), Modifier.weight(1f))
                        ExploreStatBox("${value.squadSize}", t("阵容人数", "Squad"), Modifier.weight(1f))
                        ExploreStatBox("$honorsCount", t("荣誉次数", "Trophies"), Modifier.weight(1f))
                    }
                    ClubRadarSection(value.id, value.name)
                    Column(Modifier.fillMaxWidth().exCard(s).padding(horizontal = 12.dp, vertical = 4.dp)) {
                        if (value.stadium.isNotEmpty()) ExploreInfoRow(t("主场", "Stadium"), value.stadium)
                        ExploreInfoRow(t("主场容量", "Capacity"), exCapacityText(profile?.capacity))
                        if (value.country.isNotEmpty()) ExploreInfoRow(t("国家/地区", "Country"), value.country)
                        if (value.city.isNotEmpty()) ExploreInfoRow(t("城市", "City"), value.city)
                        val coachId = profile?.coach?.id ?: ""
                        val coachName = if (coachId.isNotEmpty()) coaches.firstOrNull { it.id == coachId }?.name ?: s.coachName(coachId, profile?.coach?.name ?: "") else ""
                        if (coachName.isNotEmpty()) ExploreInfoRow(t("主教练", "Coach"), coachName)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExploreActionButton(if (s.clubFollowed(value.id)) t("已关注", "Following") else t("关注", "Follow"), s.clubFollowed(value.id), Modifier.weight(1f)) {
                            s.toggleClubFollow(value.id)
                        }
                        ExploreActionButton(t("分享", "Share"), false, Modifier.weight(1f)) { shareEntity() }
                    }
                    val coachId = profile?.coach?.id ?: ""
                    if (coachId.isNotEmpty()) {
                        val coachRow = coaches.firstOrNull { it.id == coachId }
                        if (coachRow != null) {
                            ExploreSectionHead(t("主教练", "Coach"))
                            ExploreCoachRow(coachRow, "") { onOpen(EX_COACH, coachRow.id) }
                        }
                    }
                    if (honors.isNotEmpty()) {
                        ExploreSectionHead(t("俱乐部荣誉", "Club honours"), if (honors.size > 4) (if (honorsOpen) t("收起", "Less") else t("展开", "More")) else "", {
                            honorsOpen = !honorsOpen
                        })
                        val shown = if (honorsOpen) honors else honors.take(4)
                        Column(Modifier.fillMaxWidth().exCard(s).padding(horizontal = 12.dp, vertical = 4.dp)) {
                            shown.forEach { honor ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(honor.title ?: "", fontSize = 11.sp, color = colorOf(p.ink), modifier = Modifier.weight(1f))
                                    Text("${honor.count ?: 0}×", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colorOf(p.accent))
                                }
                            }
                        }
                    }
                    val top = players.filter { it.clubId == value.id }.take(6)
                    if (top.isNotEmpty()) {
                        ExploreSectionHead(t("队内身价前列", "Top squad players"))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            top.forEach { mate -> ExplorePlayerRow(mate, "") { onOpen(EX_PLAYER, mate.id) } }
                        }
                    }
                    if (value.id != s.homeId) {
                        val homeRef = s.team(s.homeId)
                        val homeClub = clubs.firstOrNull { it.id == s.homeId }
                        val homeHonors = s.club(s.homeId)?.honors?.sumOf { it.count ?: 0 } ?: 0
                        val meetings = exMeetings(s, value.id)
                        if (meetings.isNotEmpty()) {
                            ExploreSectionHead(t("与主队交手", "Meetings with your club"))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                meetings.forEach { m ->
                                    val homeName = m.home?.let { s.teamLabel(it) } ?: ""
                                    val awayName = m.away?.let { s.teamLabel(it) } ?: ""
                                    val line = if (m.is_past == true) "$homeName ${m.home_score ?: 0} : ${m.away_score ?: 0} $awayName" else "$homeName vs $awayName"
                                    Column(
                                        Modifier.fillMaxWidth().exCard(s).clickable {
                                            val mid = m.id ?: m.event_id ?: ""
                                            if (mid.isNotEmpty()) {
                                                onClose()
                                                s.module = "fixtures"
                                                s.pendingMatchId = mid
                                            }
                                        }.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(line, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink))
                                        Text("${m.date_cst ?: ""} ${m.time_cst ?: ""}".trim(), fontSize = 11.sp, color = colorOf(p.muted))
                                    }
                                }
                            }
                        }
                        ExploreSectionHead(t("与主队对比", "Compared with your club"))
                        Column(Modifier.fillMaxWidth().exCard(s).padding(horizontal = 12.dp, vertical = 4.dp)) {
                            ExploreVsRow(t("联赛排名", "Rank"), "${exRankLine(s.team(value.id))}", "${exRankLine(homeRef)}")
                            ExploreVsRow(t("身价", "Value"), if (value.marketValue > 0) money(value.marketValue) else "—", if ((homeClub?.marketValue ?: 0.0) > 0) money(homeClub?.marketValue ?: 0.0) else "—")
                            ExploreVsRow(t("平均年龄", "Avg age"), exAgeText(value.avgAge), exAgeText(homeClub?.avgAge ?: 0.0))
                            ExploreVsRow(t("阵容人数", "Squad size"), "${value.squadSize}", "${homeClub?.squadSize ?: 0}")
                            ExploreVsRow(t("荣誉次数", "Trophies"), "$honorsCount", "$homeHonors")
                        }
                    }
                    val clubTransfers = index.byClub[value.id] ?: emptyList()
                    if (clubTransfers.isNotEmpty()) {
                        ExploreSectionHead("${t("转会动态", "Transfers")} · ${clubTransfers.size}", if (clubTransfers.size > 5) (if (clubTransfersOpen) t("收起", "Less") else t("展开", "More")) else "", {
                            clubTransfersOpen = !clubTransfersOpen
                        })
                        val shown = if (clubTransfersOpen) clubTransfers else clubTransfers.take(5)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            shown.forEach { tr ->
                                ExploreClubTransferRow(tr)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

private fun exRankLine(ref: com.fctools.matchdaysiu.data.McTeamRef?): String {
    if (ref == null) return "—"
    return "${t("第", "Rank ")}${ref.rank ?: 0} · ${ref.pts ?: 0}${t("分", " pts")}"
}

private fun exMeetings(s: AppStore, clubId: String): List<McMatch> {
    if (clubId.isEmpty() || clubId == s.homeId) return emptyList()
    var past: McMatch? = null
    var next: McMatch? = null
    for (m in s.matches()) {
        val homeId = m.home?.id ?: m.home?.team_id ?: ""
        val awayId = m.away?.id ?: m.away?.team_id ?: ""
        val hit = (homeId == clubId && awayId == s.homeId) || (awayId == clubId && homeId == s.homeId)
        if (!hit) continue
        if (m.is_past == true) {
            past = m
        } else if (next == null) {
            next = m
        }
    }
    val out = ArrayList<McMatch>()
    if (past != null) out.add(past)
    if (next != null) out.add(next)
    return out
}

@Composable
private fun ExploreVsRow(label: String, clubValue: String, homeValue: String) {
    val p = AppStore.get().themePalette()
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 11.sp, color = colorOf(p.muted), modifier = Modifier.width(72.dp))
        Text(clubValue, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink), modifier = Modifier.weight(1f))
        Text(homeValue, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = colorOf(p.inkSoft), modifier = Modifier.weight(1f), textAlign = TextAlign.End)
    }
}

@Composable
private fun ExploreTransferRow(tr: McTransfer, clubName: String, onClick: () -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(
        Modifier.fillMaxWidth().exCard(s).clickable(onClick = onClick).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${exTransferDirectionText(tr)} · ${tr.player ?: ""}",
                fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink),
                modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(exTransferFeeText(tr), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colorOf(p.accent))
        }
        Text(
            "$clubName${if (!tr.other_club.isNullOrEmpty()) " ↔ ${tr.other_club}" else ""} · ${tr.date ?: ""}",
            fontSize = 11.sp, color = colorOf(p.muted), maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ExploreClubTransferRow(tr: McTransfer) {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(Modifier.fillMaxWidth().exCard(s).padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${exTransferDirectionText(tr)} · ${exTransferPlayerName(s, tr)}",
                fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink),
                modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(exTransferFeeText(tr), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colorOf(p.accent))
        }
        val sub = buildString {
            if (!tr.other_club.isNullOrEmpty()) append(tr.other_club)
            if (!tr.position.isNullOrEmpty()) append(" · ${posLabel(tr.position ?: "")}")
            if (!tr.date.isNullOrEmpty()) append(" · ${tr.date}")
        }
        if (sub.isNotEmpty()) Text(sub, fontSize = 11.sp, color = colorOf(p.muted), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

// ---------------------------------------------------------------------------
// Compare pane
// ---------------------------------------------------------------------------

@Composable
private fun ExploreComparePane(
    initialBaseId: String,
    players: List<McExplorePlayer>,
    hay: Map<String, String>,
    onBack: () -> Unit,
    onCloseAll: () -> Unit,
) {
    val s = AppStore.get()
    val p = s.themePalette()
    val context = LocalContext.current
    var baseId by remember(initialBaseId) { mutableStateOf(initialBaseId) }
    var otherId by remember(initialBaseId) { mutableStateOf("") }
    var pickOpen by remember(initialBaseId) { mutableStateOf(true) }
    var pickQuery by remember(initialBaseId) { mutableStateOf("") }

    val base = players.firstOrNull { it.id == baseId }
    val other = players.firstOrNull { it.id == otherId }

    val candidates: List<McExplorePlayer> = remember(players, hay, pickQuery, baseId, otherId) {
        fun score(raw: String, allowFuzzy: Boolean): List<Pair<McExplorePlayer, Double>> {
            val out = ArrayList<Pair<McExplorePlayer, Double>>()
            for (item in players) {
                if (item.id == baseId || item.id == otherId) continue
                val sc = queryMatchScore(raw, hay["player:${item.id}"] ?: "", allowFuzzy)
                if (sc <= 0.0) continue
                out.add(item to sc)
            }
            return out
        }
        val raw = pickQuery.trim()
        var scored = score(raw, false).toMutableList()
        if (raw.isNotEmpty() && scored.isEmpty()) scored = score(raw, true).toMutableList()
        val baseGroup = base?.positionGroup ?: ""
        scored.sortWith(Comparator { a, b ->
            val c = b.second.compareTo(a.second)
            if (c != 0) return@Comparator c
            val aSame = baseGroup.isNotEmpty() && a.first.positionGroup == baseGroup
            val bSame = baseGroup.isNotEmpty() && b.first.positionGroup == baseGroup
            if (aSame != bSame) return@Comparator if (aSame) -1 else 1
            b.first.value.compareTo(a.first.value)
        })
        scored.take(40).map { it.first }
    }

    fun shareCompare() {
        val a = base ?: return
        val b = other ?: return
        val lines = ArrayList<String>()
        lines.add("${t("球员对比", "Player comparison")} · MatchdaySiu")
        lines.add("${s.playerName(a.id, a.rawName)} (${a.clubName})")
        lines.add("${s.playerName(b.id, b.rawName)} (${b.clubName})")
        lines.add("${t("身价", "Value")}: ${if (a.value > 0) money(a.value) else "—"} vs ${if (b.value > 0) money(b.value) else "—"}")
        lines.add("${t("年龄", "Age")}: ${if (a.age > 0) a.age.toString() else "—"} vs ${if (b.age > 0) b.age.toString() else "—"}")
        lines.add("${t("出场", "Apps")}: ${if (a.hasSeason) "${a.appearances}" else "—"} vs ${if (b.hasSeason) "${b.appearances}" else "—"}")
        lines.add("${t("进球", "Goals")}: ${if (a.hasSeason) "${a.goals}" else "—"} vs ${if (b.hasSeason) "${b.goals}" else "—"}")
        lines.add("${t("助攻", "Assists")}: ${if (a.hasSeason) "${a.assists}" else "—"} vs ${if (b.hasSeason) "${b.assists}" else "—"}")
        lines.add("${t("位置", "Position")}: ${posLabel(a.position)} vs ${posLabel(b.position)}")
        lines.add("MatchdaySiu")
        exShareText(context, lines.joinToString("\n"))
    }

    Column(Modifier.fillMaxSize().background(colorOf(p.bg)).padding(horizontal = 16.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(top = (s.contentTop + 6).dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                t("‹ 返回", "‹ Back"), fontSize = 12.sp, color = colorOf(p.accent),
                modifier = Modifier.clickable(onClick = onBack).padding(horizontal = 4.dp, vertical = 8.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(t("球员对比", "Player comparison"), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink), modifier = Modifier.weight(1f))
            Text(
                "×", fontSize = 20.sp, color = colorOf(p.muted),
                modifier = Modifier.clickable(onClick = onCloseAll).padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(bottom = (s.contentBottom + 14).dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (base == null) {
                Text(t("选择对比球员", "Pick a player"), fontSize = 12.sp, color = colorOf(p.muted))
                return@Column
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExploreCompareSide(base, accent = true, modifier = Modifier.weight(1f))
                Text("VS", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colorOf(p.muted))
                if (other != null) {
                    ExploreCompareSide(other, accent = false, modifier = Modifier.weight(1f))
                } else {
                    Column(
                        Modifier.weight(1f).exCard(s).clickable { pickQuery = ""; pickOpen = true }.padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            Modifier.size(52.dp).clip(CircleShape).background(colorOf(s.surfaceSoft())),
                            contentAlignment = Alignment.Center,
                        ) { Text("?", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colorOf(p.muted)) }
                        Text(t("选择对手", "Pick a rival"), fontSize = 11.sp, color = colorOf(p.muted))
                    }
                }
            }
            if (pickOpen) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = pickQuery,
                            onValueChange = { pickQuery = it },
                            placeholder = { Text(t("搜球员姓名或俱乐部", "Search player or club"), fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            t("取消", "Cancel"), fontSize = 11.sp, color = colorOf(p.muted),
                            modifier = Modifier.clickable { pickOpen = false; pickQuery = "" }.padding(8.dp),
                        )
                    }
                    Text(
                        if (candidates.isNotEmpty()) t("优先显示同位置球员", "Same position shown first") else t("没有找到可对比的球员", "No players to compare"),
                        fontSize = 11.sp, color = colorOf(p.muted),
                    )
                    candidates.forEach { item ->
                        Row(
                            Modifier.fillMaxWidth().exCard(s).clickable {
                                otherId = item.id
                                pickOpen = false
                                pickQuery = ""
                            }.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ExplorePlayerAvatar(item, 34.dp)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(item.name, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${item.clubName}${if (item.position.isNotEmpty()) " · ${posLabel(item.position)}" else ""}",
                                    fontSize = 11.sp, color = colorOf(p.muted), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(if (item.value > 0) money(item.value) else "—", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colorOf(p.accent))
                        }
                    }
                    if (candidates.isEmpty() && pickQuery.isBlank()) {
                        // no query: still list the first 40 candidates (the loop above already shows them)
                    }
                }
            } else if (other != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExploreActionButton(t("换人", "Change"), false, Modifier.weight(1f)) { pickQuery = ""; pickOpen = true }
                    ExploreActionButton(t("交换", "Swap"), false, Modifier.weight(1f)) {
                        val a = baseId
                        val b = otherId
                        if (a.isNotEmpty() && b.isNotEmpty()) {
                            baseId = b
                            otherId = a
                        }
                    }
                    ExploreActionButton(t("分享对比", "Share"), false, Modifier.weight(1f)) { shareCompare() }
                }
                Column(Modifier.fillMaxWidth().exCard(s).padding(horizontal = 12.dp, vertical = 4.dp)) {
                    CompareStatRow(
                        t("身价", "Value"),
                        if (base.value > 0) money(base.value) else "—",
                        if (other.value > 0) money(other.value) else "—",
                        betterHigh(base.value, other.value), betterHigh(other.value, base.value),
                    )
                    CompareStatRow(
                        t("年龄", "Age"), if (base.age > 0) "${base.age}" else "—", if (other.age > 0) "${other.age}" else "—",
                        betterLow(base.age.toDouble(), other.age.toDouble()), betterLow(other.age.toDouble(), base.age.toDouble()),
                    )
                    CompareStatRow(
                        t("出场", "Apps"),
                        if (base.hasSeason) "${base.appearances}" else "—",
                        if (other.hasSeason) "${other.appearances}" else "—",
                        betterHigh((if (base.hasSeason) base.appearances else 0).toDouble(), (if (other.hasSeason) other.appearances else 0).toDouble()),
                        betterHigh((if (other.hasSeason) other.appearances else 0).toDouble(), (if (base.hasSeason) base.appearances else 0).toDouble()),
                    )
                    CompareStatRow(
                        t("进球", "Goals"),
                        if (base.hasSeason) "${base.goals}" else "—",
                        if (other.hasSeason) "${other.goals}" else "—",
                        betterHigh((if (base.hasSeason) base.goals else 0).toDouble(), (if (other.hasSeason) other.goals else 0).toDouble()),
                        betterHigh((if (other.hasSeason) other.goals else 0).toDouble(), (if (base.hasSeason) base.goals else 0).toDouble()),
                    )
                    CompareStatRow(
                        t("助攻", "Assists"),
                        if (base.hasSeason) "${base.assists}" else "—",
                        if (other.hasSeason) "${other.assists}" else "—",
                        betterHigh((if (base.hasSeason) base.assists else 0).toDouble(), (if (other.hasSeason) other.assists else 0).toDouble()),
                        betterHigh((if (other.hasSeason) other.assists else 0).toDouble(), (if (base.hasSeason) base.assists else 0).toDouble()),
                    )
                    CompareStatRow(
                        t("首发", "Starts"),
                        if (base.hasSeason) "${base.starts}" else "—",
                        if (other.hasSeason) "${other.starts}" else "—",
                        betterHigh((if (base.hasSeason) base.starts else 0).toDouble(), (if (other.hasSeason) other.starts else 0).toDouble()),
                        betterHigh((if (other.hasSeason) other.starts else 0).toDouble(), (if (base.hasSeason) base.starts else 0).toDouble()),
                    )
                    CompareStatRow(t("位置", "Position"), base.position.ifEmpty { "—" }.let { posLabel(it) }, other.position.ifEmpty { "—" }.let { posLabel(it) }, false, false)
                    CompareStatRow(t("惯用脚", "Foot"), if (base.foot.isNotEmpty()) exFootLabel(base.foot) else "—", if (other.foot.isNotEmpty()) exFootLabel(other.foot) else "—", false, false)
                    CompareStatRow(t("号码", "Number"), if (base.jersey.isNotEmpty()) "#${base.jersey}" else "—", if (other.jersey.isNotEmpty()) "#${other.jersey}" else "—", false, false)
                    CompareStatRow(t("俱乐部", "Club"), base.clubName.ifEmpty { "—" }, other.clubName.ifEmpty { "—" }, false, false)
                }
            } else {
                ExploreActionButton(t("选择对比球员", "Pick a player"), true, Modifier.fillMaxWidth()) { pickQuery = ""; pickOpen = true }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun ExploreCompareSide(item: McExplorePlayer, accent: Boolean, modifier: Modifier = Modifier) {
    val s = AppStore.get()
    val p = s.themePalette()
    Column(
        modifier.exCard(s).then(if (accent) Modifier.border(1.dp, colorOf(p.accent), RoundedCornerShape(14.dp)) else Modifier).padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        ExplorePlayerAvatar(item, 46.dp)
        Text(item.name, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        Text(item.clubName, fontSize = 11.sp, color = colorOf(p.muted), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun betterHigh(a: Double, b: Double): Boolean {
    if (a == b) return false
    if (b <= 0) return a > 0
    return a > b
}

private fun betterLow(a: Double, b: Double): Boolean {
    if (a == b || a <= 0) return false
    if (b <= 0) return true
    return a < b
}

@Composable
private fun CompareStatRow(label: String, aText: String, bText: String, aBetter: Boolean, bBetter: Boolean) {
    val p = AppStore.get().themePalette()
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 11.sp, color = colorOf(p.muted), modifier = Modifier.width(60.dp))
        Text(
            aText, fontSize = 11.sp,
            fontWeight = if (aBetter) FontWeight.Bold else FontWeight.Medium,
            color = if (aBetter) colorOf(p.accent) else colorOf(p.ink),
            textAlign = TextAlign.Center, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Text(
            bText, fontSize = 11.sp,
            fontWeight = if (bBetter) FontWeight.Bold else FontWeight.Medium,
            color = if (bBetter) colorOf(p.accent) else colorOf(p.ink),
            textAlign = TextAlign.Center, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}
