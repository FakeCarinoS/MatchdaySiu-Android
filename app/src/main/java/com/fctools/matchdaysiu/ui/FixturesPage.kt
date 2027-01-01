package com.fctools.matchdaysiu.ui

import android.content.Intent
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fctools.matchdaysiu.common.colorOf
import com.fctools.matchdaysiu.common.compLabel
import com.fctools.matchdaysiu.common.isEn
import com.fctools.matchdaysiu.common.t
import com.fctools.matchdaysiu.common.teamName
import com.fctools.matchdaysiu.common.weekLabel
import com.fctools.matchdaysiu.common.withAlpha
import com.fctools.matchdaysiu.data.McEvent
import com.fctools.matchdaysiu.data.McMatch
import com.fctools.matchdaysiu.model.AppStore
import com.fctools.matchdaysiu.service.CalendarHelper
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

private data class McDateGroup(val date: String, val label: String, val matches: List<McMatch>)
private data class McCalCell(val date: String, val day: Int, val count: Int, val mine: Int, val outcome: String)
private data class McFilterStats(val win: Int, val draw: Int, val loss: Int, val tbd: Int)
private data class McCalRow(val key: String, val cells: List<McCalCell>)
private data class McMonthGroup(val month: String, val title: String, val total: Int, val mineTotal: Int, val rows: List<McCalRow>)

private val EMPTY_MATCH = McMatch(
    id = "",
    competition = "",
    home = com.fctools.matchdaysiu.data.McTeamRef(id = "", name = ""),
    away = com.fctools.matchdaysiu.data.McTeamRef(id = "", name = ""),
)
private val MONTH_EN = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

private fun monthKeyOfMatch(m: McMatch): String {
    val direct = m.month_cst ?: ""
    if (direct.length >= 7) return direct.substring(0, 7)
    val date = m.date_cst ?: ""
    return if (date.length >= 7) date.substring(0, 7) else ""
}

private fun monthTitleOf(key: String): String {
    val parts = key.split("-")
    if (parts.size < 2) return key
    val year = parts[0]
    val month = parts[1].toIntOrNull() ?: return key
    if (month < 1 || month > 12) return key
    if (isEn()) return "${MONTH_EN[month - 1]} $year"
    return "${year}年${month}月"
}

private fun weekdayOffset(year: Int, month: Int, day: Int): Int {
    val cal = Calendar.getInstance()
    cal.set(year, month - 1, day)
    val dow = cal.get(Calendar.DAY_OF_WEEK)
    return (dow + 5) % 7
}

private fun outcomeColor(kind: String): String = when (kind) {
    "win" -> "#1C674D"
    "draw" -> "#8A8F98"
    "loss" -> "#C0392B"
    else -> ""
}

/** Fixtures page: header, filters, list/calendar views, favorites, match detail sheet. Mirrors `view/FixturesPage.ets`. */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FixturesPage() {
    val s = AppStore.get()
    val p = s.themePalette()
    val context = LocalContext.current
    val toast = rememberToast()
    val density = LocalDensity.current
    val ics = rememberIcsExport()
    IcsExportDialogHost(ics)

    var comp by remember { mutableStateOf("all") }
    var status by remember { mutableStateOf("all") }
    var focus by remember { mutableStateOf("all") }
    var monthPicked by remember { mutableStateOf("") }
    var confirmedOnly by remember { mutableStateOf(false) }
    var shown by remember { mutableIntStateOf(24) }
    var viewMode by remember { mutableStateOf("list") }
    var pickedDate by remember { mutableStateOf("") }
    var detailOpen by remember { mutableStateOf(false) }
    var detailMatch by remember { mutableStateOf<McMatch?>(null) }
    var query by remember { mutableStateOf("") }
    var queryDebounced by remember { mutableStateOf("") }
    LaunchedEffect(query) {
        kotlinx.coroutines.delay(180)
        queryDebounced = query
    }
    var filterOpen by remember { mutableStateOf(false) }
    var swipeKey by remember { mutableStateOf("") }
    var swipeX by remember { mutableFloatStateOf(0f) }
    var menuKey by remember { mutableStateOf("") }
    var cdText by remember { mutableStateOf("") }
    var topRequest by remember { mutableIntStateOf(0) }

    val listState = rememberLazyListState()

    // Countdown ticker.
    LaunchedEffect(Unit) {
        while (true) {
            cdText = computeCdText(s)
            delay(1000)
        }
    }

    // Scroll to top whenever filters change.
    var filterSig by remember { mutableStateOf("") }
    val sig = "$query|$comp|$status|$viewMode|$pickedDate|$focus|$monthPicked|$confirmedOnly"
    LaunchedEffect(sig) {
        if (filterSig.isNotEmpty()) {
            try {
                listState.scrollToItem(0)
            } catch (_: Exception) {
            }
        }
        filterSig = sig
    }

    // Collapse dock while scrolling.
    LaunchedEffect(listState) {
        androidx.compose.runtime.snapshotFlow { listState.isScrollInProgress }.collect { moving ->
            if (moving) s.noteScrollStart() else s.noteScrollStop()
        }
    }

    // Open pending match detail (e.g. from reminder notification).
    LaunchedEffect(s.pendingMatchId) {
        val id = s.pendingMatchId
        if (id.isNotEmpty()) {
            s.pendingMatchId = ""
            val found = s.matchById(id)
            if (found != null) {
                detailMatch = found
                detailOpen = true
                s.ensureTimelines()
            }
        }
    }

    fun resetFilters() {
        comp = "all"
        status = "all"
        focus = "all"
        monthPicked = ""
        confirmedOnly = false
        pickedDate = ""
        query = ""
    }

    fun hasActiveFilters(): Boolean {
        return comp != "all" || status != "all" || focus != "all" || monthPicked.isNotEmpty() ||
            confirmedOnly || pickedDate.isNotEmpty() || query.isNotEmpty()
    }

    fun openDetail(m: McMatch) {
        detailMatch = m
        detailOpen = true
        s.ensureTimelines()
    }

    // ---- filtering ----
    val filtered = remember(
        comp, status, focus, monthPicked, confirmedOnly, pickedDate, queryDebounced,
        s.homeId, s.matches().size, s.liveAt, s.monthsVersion,
    ) {
        val all = s.matches()
        val q = queryDebounced.trim().lowercase(Locale.ROOT)
        all.filter { m ->
            if (q.isNotEmpty()) {
                val home = "${m.home?.name ?: ""} ${m.home?.name_en ?: ""}".lowercase(Locale.ROOT)
                val away = "${m.away?.name ?: ""} ${m.away?.name_en ?: ""}".lowercase(Locale.ROOT)
                if (!home.contains(q) && !away.contains(q)) return@filter false
            }
            if (pickedDate.isNotEmpty() && (m.date_cst ?: "") != pickedDate) return@filter false
            if (monthPicked.isNotEmpty() && monthKeyOfMatch(m) != monthPicked) return@filter false
            if (confirmedOnly && !(m.time_confirmed ?: false)) return@filter false
            when (focus) {
                "home" -> {
                    val h = m.home?.id ?: ""
                    val a = m.away?.id ?: ""
                    if (h != s.homeId && a != s.homeId) return@filter false
                }
                "big6" -> if (!(m.is_big6_derby ?: false)) return@filter false
                "follow" -> {
                    val h = m.home?.id ?: ""
                    val a = m.away?.id ?: ""
                    if (!s.followIds.contains(h) && !s.followIds.contains(a)) return@filter false
                }
            }
            if (comp != "all" && (m.competition ?: "") != comp) return@filter false
            if (status == "upcoming" && s.matchIsFinal(m)) return@filter false
            if (status == "past" && !s.matchIsFinal(m)) return@filter false
            if (status == "home") {
                val h = m.home?.id ?: ""
                val a = m.away?.id ?: ""
                if (h != s.homeId && a != s.homeId) return@filter false
            }
            true
        }
    }

    fun outcomeOf(m: McMatch): String {
        if (!s.matchIsFinal(m)) return ""
        val h = m.home?.id ?: ""
        val a = m.away?.id ?: ""
        var mine = -1
        var theirs = -1
        if (h == s.homeId) {
            mine = m.home_score ?: -1
            theirs = m.away_score ?: -1
        } else if (a == s.homeId) {
            mine = m.away_score ?: -1
            theirs = m.home_score ?: -1
        } else {
            return ""
        }
        if (mine < 0 || theirs < 0) return ""
        if (mine > theirs) return "win"
        return if (mine == theirs) "draw" else "loss"
    }

    val stats = remember(filtered, s.homeId) {
        var win = 0
        var draw = 0
        var loss = 0
        var tbd = 0
        for (m in filtered) {
            when (outcomeOf(m)) {
                "win" -> win++
                "draw" -> draw++
                "loss" -> loss++
            }
            if (!s.matchIsFinal(m) && !(m.time_confirmed ?: false)) tbd++
        }
        McFilterStats(win, draw, loss, tbd)
    }

    val groups = remember(filtered, shown) {
        val list = filtered.take(shown)
        val result = ArrayList<McDateGroup>()
        var current: McDateGroup? = null
        for (m in list) {
            val date = m.date_cst ?: ""
            if (current == null || current.date != date) {
                current = McDateGroup(
                    date = date,
                    label = "$date · ${weekLabel(m.weekday_cst ?: 1)}",
                    matches = ArrayList(),
                )
                result.add(current)
            }
            (current.matches as ArrayList<McMatch>).add(m)
        }
        result
    }

    val monthGroups: List<McMonthGroup> = remember(filtered, s.homeId) {
        val byDate = LinkedHashMap<String, MutableList<McMatch>>()
        val keys = ArrayList<String>()
        for (m in filtered) {
            val mk = monthKeyOfMatch(m)
            if (mk.isEmpty()) continue
            if (!keys.contains(mk)) keys.add(mk)
            val date = m.date_cst ?: ""
            byDate.getOrPut(date) { ArrayList() }.add(m)
        }
        keys.sortWith { a, b -> a.compareTo(b) }
        val result = ArrayList<McMonthGroup>()
        for (month in keys) {
            val parts = month.split("-")
            if (parts.size < 2) continue
            val year = parts[0].toIntOrNull() ?: continue
            val monthNum = parts[1].toIntOrNull() ?: continue
            val cal = Calendar.getInstance()
            cal.set(year, monthNum, 1)
            cal.add(Calendar.DAY_OF_MONTH, -1)
            val daysInMonth = cal.get(Calendar.DAY_OF_MONTH)
            val cells = ArrayList<McCalCell>()
            val blanks = weekdayOffset(year, monthNum, 1)
            repeat(blanks) { cells.add(McCalCell("", 0, 0, 0, "")) }
            var total = 0
            var mineTotal = 0
            for (d in 1..daysInMonth) {
                val dayStr = if (d < 10) "0$d" else "$d"
                val date = "$month-$dayStr"
                val bucket = byDate[date]
                val count = bucket?.size ?: 0
                var mine = 0
                if (bucket != null) {
                    for (b in bucket) {
                        val home = b.home?.id ?: ""
                        val away = b.away?.id ?: ""
                        if (home == s.homeId || away == s.homeId) mine += 1
                    }
                }
                var outcome = ""
                if (bucket != null) {
                    for (b in bucket) {
                        val o = outcomeOf(b)
                        if (o.isNotEmpty()) {
                            outcome = o
                            break
                        }
                    }
                }
                total += count
                mineTotal += mine
                cells.add(McCalCell(date, d, count, mine, outcome))
            }
            while (cells.size % 7 != 0) cells.add(McCalCell("", 0, 0, 0, ""))
            val rows = ArrayList<McCalRow>()
            var r = 0
            while (r < cells.size) {
                rows.add(McCalRow("$month-r$r", cells.subList(r, r + 7)))
                r += 7
            }
            result.add(McMonthGroup(month, monthTitleOf(month), total, mineTotal, rows))
        }
        result
    }

    // ---- calendar add with permission ----
    var pendingAdd by remember { mutableStateOf<Pair<McMatch, Int>?>(null) }
    fun runAdd(m: McMatch, remindMinutes: Int) {
        val start = AppStore.parseIso(m.start_utc)
        if (start == null) {
            toast(t("开球时间待定，无法加入日历", "Kickoff time unknown"))
            return
        }
        val venue = (m.venue ?: "").trim()
        val title = "${teamName(m.home)} vs ${teamName(m.away)}"
        val desc = compLabel(m.competition ?: "") + if (venue.isNotEmpty()) " · $venue" else ""
        val result = CalendarHelper.addEvent(context, title, desc, start, start + 7200000L, remindMinutes)
        val message = when (result) {
            "ok" -> t("已加入系统日历", "Added to calendar")
            "permission" -> t("未获得日历读写权限", "Calendar permission denied")
            else -> t("加入日历失败", "Calendar failed")
        }
        toast(message)
    }
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val req = pendingAdd
        pendingAdd = null
        if (req != null) {
            val ok = grants.values.all { it } || CalendarHelper.hasPermission(context)
            if (ok) {
                runAdd(req.first, req.second)
            } else {
                toast(t("未获得日历读写权限", "Calendar permission denied"))
            }
        }
    }
    fun addToCalendar(m: McMatch, remindMinutes: Int) {
        if (CalendarHelper.hasPermission(context)) {
            runAdd(m, remindMinutes)
        } else {
            pendingAdd = Pair(m, remindMinutes)
            permLauncher.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR))
        }
    }
    var remindFor by remember { mutableStateOf<McMatch?>(null) }
    val remindMatch = remindFor
    if (remindMatch != null) {
        McAlert(
            title = t("开赛提醒", "Match reminder"),
            message = t("通过系统日历在开赛前提醒你（需要日历读写权限）", "Remind through the system calendar (needs calendar permission)"),
            buttons = listOf(
                t("提前 1 小时", "1 hour before") to {
                    remindFor = null
                    addToCalendar(remindMatch, 60)
                },
                t("提前 1 天", "1 day before") to {
                    remindFor = null
                    addToCalendar(remindMatch, 1440)
                },
                t("取消", "Cancel") to { remindFor = null },
            ),
            onDismiss = { remindFor = null },
        )
    }

    fun copyMatch(m: McMatch) {
        val line = "${teamName(m.home)} ${m.score_text ?: "VS"} ${teamName(m.away)} · ${m.date_cst ?: ""} ${m.time_cst ?: ""}"
        copyToClipboard(context, line)
        toast(t("已复制", "Copied"))
    }

    fun matchKey(m: McMatch): String {
        val id = m.id ?: ""
        if (id.isNotEmpty()) return "m-$id"
        val ev = m.event_id ?: ""
        if (ev.isNotEmpty()) return "e-$ev"
        return "${m.date_cst ?: ""}-${m.time_cst ?: ""}-${m.home?.id ?: ""}-${m.away?.id ?: ""}"
    }
    fun favId(m: McMatch): String = (m.id ?: "").ifEmpty { (m.event_id ?: "").ifEmpty { matchKey(m) } }
    fun isFav(m: McMatch): Boolean = s.favMatchIds().contains(favId(m))

    fun stateLabel(m: McMatch): String = when {
        s.matchIsLive(m) -> t("进行中", "LIVE")
        s.matchIsFinal(m) -> t("已结束", "FT")
        (m.time_confirmed ?: false) -> t("已确认", "Confirmed")
        else -> t("待定", "TBD")
    }

    val rail = isRail(s.layout)
    val expanded = isExpanded(s.layout)
    val stuck by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 1 ||
                (listState.firstVisibleItemIndex == 1 && listState.firstVisibleItemScrollOffset > 170) ||
                (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset > 170)
        }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = (s.contentTop + 12).dp,
                bottom = (s.contentBottom + 16).dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "hero") {
                ClubHero()
            }
            item(key = "header") {
                FixturesHeader(
                    viewMode = viewMode,
                    onViewMode = { mode ->
                        viewMode = mode
                        if (mode == "calendar") s.ensureAllMonths()
                    },
                    onExport = { ics.ask() },
                    s = s,
                    comp = comp, status = status, focus = focus, monthPicked = monthPicked,
                    confirmedOnly = confirmedOnly, query = query, filterOpen = filterOpen,
                    pickedDate = pickedDate, stats = stats, filteredCount = filtered.size,
                    hasFilters = hasActiveFilters(),
                    onComp = { comp = it },
                    onStatus = { status = it },
                    onFocus = { focus = it },
                    onMonth = { monthPicked = it },
                    onConfirmedOnly = { confirmedOnly = it },
                    onQuery = { query = it },
                    onToggleFilter = { filterOpen = !filterOpen },
                    onReset = { resetFilters() },
                    onClearDate = { pickedDate = "" },
                )
            }
            item(key = "heroCard") {
                val next = s.homeUpcoming()
                val last = s.homeLastResult()
                if (next != null) {
                    NextHeroCard(
                        m = next, s = s, cdText = cdText,
                        onOpen = { openDetail(next) },
                        onRemind = { remindFor = next },
                        onCalendar = { addToCalendar(next, 0) },
                        onCopy = { copyMatch(next) },
                    )
                } else if (last != null) {
                    LastHeroCard(
                        m = last, s = s,
                        onOpen = { openDetail(last) },
                        onCopy = { copyMatch(last) },
                    )
                }
            }

            if (viewMode == "list") {
                if (filtered.isEmpty()) {
                    item(key = "empty") {
                        EmptyMatches(hasFilters = hasActiveFilters(), onClear = { resetFilters() })
                    }
                } else {
                    for (group in groups) {
                        stickyHeader(key = "hdr-${group.date}") {
                            GroupHeader(group)
                        }
                        items(group.matches, key = { matchKey(it) }) { m ->
                            Box {
                                MatchRow(
                                    m = m, s = s, p = p,
                                    outcome = outcomeOf(m),
                                    stateLabel = stateLabel(m),
                                    favored = isFav(m),
                                    revealed = swipeKey == matchKey(m),
                                    swipeShift = if (swipeKey == matchKey(m)) swipeX else 0f,
                                    onSwipe = { drag ->
                                        val key = matchKey(m)
                                        if (drag < 0f) {
                                            swipeKey = key
                                            swipeX = (-drag).coerceIn(0f, 54f)
                                        } else if (swipeKey == key) {
                                            swipeX = (swipeX - drag).coerceIn(0f, 54f)
                                        }
                                    },
                                    onSwipeEnd = {
                                        val key = matchKey(m)
                                        val keep = swipeX >= 26f
                                        swipeX = 0f
                                        swipeKey = if (keep) key else ""
                                    },
                                    onToggleFav = {
                                        s.favMatchToggle(favId(m))
                                        swipeKey = ""
                                        toast(if (isFav(m)) t("已收藏", "Saved") else t("已取消收藏", "Removed"))
                                    },
                                    onOpen = {
                                        if (swipeKey == matchKey(m)) {
                                            swipeKey = ""
                                            swipeX = 0f
                                        } else {
                                            openDetail(m)
                                        }
                                    },
                                    onLongPress = { menuKey = matchKey(m) },
                                )
                                MatchMenu(
                                    expanded = menuKey == matchKey(m),
                                    s = s,
                                    favored = isFav(m),
                                    onDismiss = { menuKey = "" },
                                    onToggleFav = {
                                        s.favMatchToggle(favId(m))
                                        menuKey = ""
                                    },
                                    onDetails = {
                                        menuKey = ""
                                        openDetail(m)
                                    },
                                    onSetHome = {
                                        menuKey = ""
                                        val id = m.home?.id ?: ""
                                        if (id.isNotEmpty()) s.setHome(id)
                                    },
                                    onCopy = {
                                        menuKey = ""
                                        copyMatch(m)
                                    },
                                )
                            }
                        }
                    }
                }
                if (filtered.size > shown || s.months().size > s.monthsLoaded()) {
                    item(key = "more") {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickableNoIndication {
                                    if (filtered.size > shown) shown += 60 else s.ensureNextMonth()
                                }
                                .padding(12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(t("加载更多", "Load more"), fontSize = 13.sp, color = colorOf(p.accent))
                        }
                    }
                }
            } else {
                item(key = "calendar") {
                    if (filtered.isEmpty()) {
                        EmptyMatches(hasFilters = hasActiveFilters(), onClear = { resetFilters() })
                    } else {
                        CalendarMonths(monthGroups, expanded, pickedDate) { date ->
                            pickedDate = date
                            viewMode = "list"
                        }
                    }
                }
            }
        }

        if (stuck) {
            StickyFilterHost(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = (s.contentTop + 2).dp),
                s = s,
                comp = comp, status = status, focus = focus,
                monthPicked = monthPicked, confirmedOnly = confirmedOnly,
                query = query, filterOpen = filterOpen,
                pickedDate = pickedDate,
                stats = stats,
                filteredCount = filtered.size,
                hasFilters = hasActiveFilters(),
                months = s.months(),
                onComp = { comp = it },
                onStatus = { status = it },
                onFocus = { focus = it },
                onMonth = { monthPicked = it },
                onConfirmedOnly = { confirmedOnly = it },
                onQuery = { query = it },
                onToggleFilter = { filterOpen = !filterOpen },
                onReset = { resetFilters() },
                onClearDate = { pickedDate = "" },
                p = p,
            )
        }

        if (stuck) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = (s.contentBottom + 92).dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.End) {
                    if (viewMode == "list") {
                        RoundTool(t("近", "N"), t("最近一场", "Next")) {
                            resetFilters()
                            status = "upcoming"
                            focus = "home"
                        }
                    }
                    RoundTool("↑", t("顶部", "Top")) {
                        // handled by coroutine below
                        topRequest += 1
                    }
                }
            }
        }
    }

    // Scroll-to-top requests.
    LaunchedEffect(topRequest) {
        if (topRequest > 0) {
            try {
                listState.scrollToItem(0)
            } catch (_: Exception) {
            }
        }
    }

    if (detailOpen) {
        val dm = detailMatch
        if (dm != null) {
            MatchDetailSheet(dm, onDismiss = { detailOpen = false })
        }
    }
}

@Composable
private fun FixturesHeader(
    viewMode: String,
    onViewMode: (String) -> Unit,
    onExport: () -> Unit,
    s: AppStore,
    comp: String, status: String, focus: String, monthPicked: String,
    confirmedOnly: Boolean, query: String, filterOpen: Boolean, pickedDate: String,
    stats: McFilterStats, filteredCount: Int, hasFilters: Boolean,
    onComp: (String) -> Unit, onStatus: (String) -> Unit, onFocus: (String) -> Unit,
    onMonth: (String) -> Unit, onConfirmedOnly: (Boolean) -> Unit, onQuery: (String) -> Unit,
    onToggleFilter: () -> Unit, onReset: () -> Unit, onClearDate: () -> Unit,
) {
    val p = s.themePalette()
    Column(
        modifier = Modifier.fillMaxWidth().cardSurface(s).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(t("完整赛程日历", "Fixtures & calendar"), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
                Text(t("${s.totalMatches()} 场比赛 · 时间均为北京时间", "${s.totalMatches()} matches · Beijing time"), fontSize = 11.sp, color = colorOf(p.muted))
                Text(s.dataStampText(), fontSize = 11.sp, color = colorOf(p.muted))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                McChip(t("列表", "List"), active = viewMode == "list", variant = "segment") { onViewMode("list") }
                McChip(t("月历", "Calendar"), active = viewMode == "calendar", variant = "segment") { onViewMode("calendar") }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(11.dp))
                        .background(colorOf(p.accentSoft))
                        .clickableNoIndication(onExport)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    Text(t("导出", ".ics"), fontSize = 11.sp, color = colorOf(p.accent))
                }
            }
        }
        FilterSummaryRow(s, comp, status, query, filterOpen, filteredCount, hasFilters, onToggleFilter, onReset)
        if (filterOpen) {
            FilterPanel(
                s, comp, status, focus, monthPicked, confirmedOnly, query, pickedDate, stats,
                onComp, onStatus, onFocus, onMonth, onConfirmedOnly, onQuery, onClearDate,
            )
        }
    }
}

@Composable
private fun FilterSummaryRow(
    s: AppStore,
    comp: String,
    status: String,
    query: String,
    filterOpen: Boolean,
    filteredCount: Int,
    hasFilters: Boolean,
    onToggleFilter: () -> Unit,
    onReset: () -> Unit,
) {
    val p = s.themePalette()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        McChip(if (comp == "all") t("全部联赛", "All leagues") else compLabel(comp), active = comp != "all", compact = true, onTap = onToggleFilter)
        McChip(
            when (status) {
                "upcoming" -> t("未开赛", "Upcoming")
                "past" -> t("已结束", "Finished")
                "home" -> t("我的主队", "My club")
                else -> t("全部状态", "All status")
            },
            active = status != "all", compact = true, onTap = onToggleFilter,
        )
        if (query.isNotEmpty()) {
            Text(
                "“$query”", fontSize = 11.sp, color = colorOf(p.accent),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        } else {
            Text(
                t("$filteredCount 场", "$filteredCount games"),
                fontSize = 11.sp, color = colorOf(p.muted), modifier = Modifier.weight(1f),
            )
        }
        if (hasFilters) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(colorOf(withAlpha(p.accent, 0.12)))
                    .clickableNoIndication(onReset)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
            ) {
                Text(t("清空", "Clear"), fontSize = 11.sp, color = colorOf(p.accent))
            }
        }
        Box(
            Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(colorOf(p.chip))
                .clickableNoIndication(onToggleFilter)
                .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Text(if (filterOpen) t("收起", "Less") else t("筛选", "Filter"), fontSize = 11.sp, color = colorOf(p.inkSoft))
        }
    }
}

@Composable
private fun FilterPanel(
    s: AppStore,
    comp: String, status: String, focus: String, monthPicked: String,
    confirmedOnly: Boolean, query: String, pickedDate: String,
    stats: McFilterStats,
    onComp: (String) -> Unit,
    onStatus: (String) -> Unit,
    onFocus: (String) -> Unit,
    onMonth: (String) -> Unit,
    onConfirmedOnly: (Boolean) -> Unit,
    onQuery: (String) -> Unit,
    onClearDate: () -> Unit,
) {
    val p = s.themePalette()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Competition row
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            McChip(t("全部", "All"), active = comp == "all", compact = true) { onComp("all") }
            for (key in s.competitionKeys()) {
                McChip(compLabel(key), active = comp == key, compact = true) { onComp(key) }
            }
        }
        // Status row
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            McChip(t("全部", "All"), active = status == "all", compact = true) { onStatus("all") }
            McChip(t("未开赛", "Upcoming"), active = status == "upcoming", compact = true) { onStatus("upcoming") }
            McChip(t("已结束", "Finished"), active = status == "past", compact = true) { onStatus("past") }
        }
        // Focus row
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            McChip(t("全部比赛", "All games"), active = focus == "all", compact = true) { onFocus("all") }
            McChip(t("我的主队", "My club"), active = focus == "home", compact = true) { onFocus("home") }
            McChip(t("Big6 内战", "Big6 derbies"), active = focus == "big6", compact = true) { onFocus("big6") }
            if (s.followIds.isNotEmpty()) {
                McChip(t("我的关注", "Following"), active = focus == "follow", compact = true) { onFocus("follow") }
            }
            McChip(t("只看已确认", "Confirmed only"), active = confirmedOnly, compact = true) { onConfirmedOnly(!confirmedOnly) }
        }
        // Month row
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            McChip(t("全部月份", "All months"), active = monthPicked.isEmpty(), compact = true) { onMonth("") }
            for (key in s.months()) {
                McChip(monthTitleOf(key), active = monthPicked == key, compact = true) { onMonth(key) }
            }
        }
        // Search
        Box(
            Modifier
                .fillMaxWidth()
                .height(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colorOf(p.chip))
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicTextField(
                value = query,
                onValueChange = onQuery,
                singleLine = true,
                textStyle = TextStyle(fontSize = 12.sp, color = colorOf(p.ink)),
                cursorBrush = SolidColor(colorOf(p.accent)),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text(
                            t("搜索球队名称或缩写", "Search club name or abbreviation"),
                            fontSize = 12.sp, color = colorOf(p.muted),
                        )
                    }
                    inner()
                },
            )
        }
        if (pickedDate.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(t("只看 $pickedDate", "Only $pickedDate"), fontSize = 11.sp, color = colorOf(p.accent), modifier = Modifier.weight(1f))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colorOf(p.chip))
                        .clickableNoIndication(onClearDate)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(t("清除", "Clear"), fontSize = 11.sp, color = colorOf(p.inkSoft))
                }
            }
        }
        if (stats.tbd > 0) {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("⏱", fontSize = 11.sp, color = colorOf(p.muted))
                Text(
                    t("${stats.tbd} 场开球时间待定，不写入提醒", "${stats.tbd} games with TBD kickoff, no reminder"),
                    fontSize = 11.sp, color = colorOf(p.muted), modifier = Modifier.weight(1f),
                )
                Text(
                    t("只看已确认", "Confirmed"), fontSize = 11.sp, color = colorOf(p.accent),
                    modifier = Modifier.clickableNoIndication { onConfirmedOnly(true) },
                )
            }
        }
        if (stats.win + stats.draw + stats.loss > 0) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(t("主队赛果", "Club results"), fontSize = 11.sp, color = colorOf(p.muted))
                LegendDot("#1C674D", "${t("胜", "W")} ${stats.win}", p.inkSoft)
                LegendDot("#8A8F98", "${t("平", "D")} ${stats.draw}", p.inkSoft)
                LegendDot("#C0392B", "${t("负", "L")} ${stats.loss}", p.inkSoft)
            }
        }
    }
}

@Composable
private fun LegendDot(colorHex: String, label: String, ink: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(colorOf(colorHex)))
        Text(label, fontSize = 11.sp, color = colorOf(ink))
    }
}

@Composable
private fun StickyFilterHost(
    modifier: Modifier = Modifier,
    s: AppStore,
    comp: String, status: String, focus: String,
    monthPicked: String, confirmedOnly: Boolean, query: String,
    filterOpen: Boolean, pickedDate: String, stats: McFilterStats,
    filteredCount: Int, hasFilters: Boolean, months: List<String>,
    onComp: (String) -> Unit, onStatus: (String) -> Unit, onFocus: (String) -> Unit,
    onMonth: (String) -> Unit, onConfirmedOnly: (Boolean) -> Unit, onQuery: (String) -> Unit,
    onToggleFilter: () -> Unit, onReset: () -> Unit, onClearDate: () -> Unit,
    p: com.fctools.matchdaysiu.common.McPalette,
) {
    Box(modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(14.dp, RoundedCornerShape(16.dp), clip = false)
                .clip(RoundedCornerShape(16.dp))
                .background(colorOf(p.card))
                .border(1.dp, colorOf(s.edgeColor()), RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterSummaryRow(s, comp, status, query, filterOpen, filteredCount, hasFilters, onToggleFilter, onReset)
            if (!filterOpen) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (key in months) {
                        val active = monthPicked == key
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(colorOf(if (active) p.accent else p.chip))
                                .clickableNoIndication { onMonth(if (active) "" else key) }
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                        ) {
                            Text(monthTitleOf(key), fontSize = 11.sp, color = if (active) Color.White else colorOf(p.inkSoft))
                        }
                    }
                }
            } else {
                FilterPanel(
                    s, comp, status, focus, monthPicked, confirmedOnly, query, pickedDate, stats,
                    onComp, onStatus, onFocus, onMonth, onConfirmedOnly, onQuery, onClearDate,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Hero cards
// ---------------------------------------------------------------------------

private fun computeCdText(s: AppStore): String {
    val m = s.homeUpcoming() ?: return ""
    if (!(m.time_confirmed ?: true)) return t("TBD · 待确认", "TBD · pending")
    val start = AppStore.parseIso(m.start_utc) ?: return ""
    val diff = start - System.currentTimeMillis()
    if (diff <= 0) return t("已开赛", "Kicked off")
    val day = diff / 86400000
    val hour = (diff % 86400000) / 3600000
    val min = (diff % 3600000) / 60000
    val sec = (diff % 60000) / 1000
    if (day >= 1) return "$day${t(" 天 ", "d ")}$hour${t(" 小时", "h")}"
    return String.format(Locale.US, "%02d:%02d:%02d", hour, min, sec)
}

private fun kickoffLine(m: McMatch): String {
    val parts = (m.date_cst ?: "").split("-")
    val month = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val day = parts.getOrNull(2)?.toIntOrNull() ?: 0
    val week = weekLabel(m.weekday_cst ?: 1)
    val time = if (m.time_confirmed ?: true) (m.time_cst ?: "") else t("时间待定", "TBD")
    return t("${month}月${day}日 $week · $time", "$month/$day $week · $time")
}

private fun venueLine(m: McMatch): String {
    val venue = (m.venue ?: "").trim()
    if (venue.isEmpty()) return ""
    return t("球场 · $venue", "Venue · $venue")
}

private fun rankLine(s: AppStore, m: McMatch, id: String): String {
    val rank = s.rankOf(m.competition ?: "", id)
    return if (rank > 0) t("第 $rank 名", "#$rank") else ""
}

@Composable
private fun HeroTeams(m: McMatch, s: AppStore, score: Boolean) {
    val p = s.themePalette()
    Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp)) {
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Logo(m.home?.id ?: "", 38.dp)
            Text(teamName(m.home), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(rankLine(s, m, m.home?.id ?: ""), fontSize = 11.sp, color = colorOf(p.muted))
        }
        Column(Modifier.width(56.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                if (score) "${m.home_score ?: 0} : ${m.away_score ?: 0}" else "VS",
                fontSize = if (score) 17.sp else 12.sp,
                fontWeight = FontWeight.Bold,
                color = colorOf(if (score) p.ink else p.muted),
            )
            Text(m.time_cst ?: "", fontSize = 11.sp, color = colorOf(p.muted))
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Logo(m.away?.id ?: "", 38.dp)
            Text(teamName(m.away), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(rankLine(s, m, m.away?.id ?: ""), fontSize = 11.sp, color = colorOf(p.muted))
        }
    }
}

@Composable
private fun NextHeroCard(
    m: McMatch, s: AppStore, cdText: String,
    onOpen: () -> Unit, onRemind: () -> Unit, onCalendar: () -> Unit, onCopy: () -> Unit,
) {
    val p = s.themePalette()
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colorOf(s.surface()), shape)
            .border(1.dp, colorOf(withAlpha(p.accent, 0.32)), shape)
            .clickableNoIndication(onOpen)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("●", fontSize = 7.sp, color = colorOf(p.accent))
            Text(if (s.homeId.isEmpty()) t("即将开始", "Next up") else t("下一场 · ", "Next up · ") + s.displayName(s.homeId), fontSize = 11.sp, fontWeight = FontWeight.Medium, color = colorOf(p.inkSoft), modifier = Modifier.weight(1f))
            Box(
                Modifier.clip(RoundedCornerShape(8.dp)).background(colorOf(withAlpha(p.accent, 0.14))).padding(horizontal = 7.dp, vertical = 3.dp),
            ) {
                Text(compLabel(m.competition ?: ""), fontSize = 11.sp, color = colorOf(p.accent))
            }
        }
        Text(kickoffLine(m), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
        if (venueLine(m).isNotEmpty()) {
            Text(venueLine(m), fontSize = 11.sp, color = colorOf(p.muted))
        }
        HeroTeams(m, s, score = false)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(colorOf(if (cdText.contains("TBD")) "#B77A1E" else p.accent))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(cdText.ifEmpty { "—" }, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
            Spacer(Modifier.weight(1f))
            McChip(t("提醒", "Remind"), compact = true, onTap = onRemind)
            McChip(t("日历", "Calendar"), compact = true, onTap = onCalendar)
            McChip(t("复制", "Copy"), compact = true, onTap = onCopy)
        }
    }
}

@Composable
private fun LastHeroCard(m: McMatch, s: AppStore, onOpen: () -> Unit, onCopy: () -> Unit) {
    val p = s.themePalette()
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colorOf(s.surface()), shape)
            .border(1.dp, colorOf(s.edgeColor()), shape)
            .clickableNoIndication(onOpen)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("●", fontSize = 7.sp, color = colorOf(p.muted))
            Text(if (s.homeId.isEmpty()) t("上一场", "Last match") else t("上一场 · ", "Last match · ") + s.displayName(s.homeId), fontSize = 11.sp, fontWeight = FontWeight.Medium, color = colorOf(p.inkSoft), modifier = Modifier.weight(1f))
            Box(
                Modifier.clip(RoundedCornerShape(8.dp)).background(colorOf(p.chip)).padding(horizontal = 7.dp, vertical = 3.dp),
            ) {
                Text(t("已结束", "Finished"), fontSize = 11.sp, color = colorOf(p.muted))
            }
        }
        Text(kickoffLine(m), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colorOf(p.muted))
        HeroTeams(m, s, score = true)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(t("本赛季已无后续比赛", "No more matches this season"), fontSize = 11.sp, color = colorOf(p.muted), modifier = Modifier.weight(1f))
            McChip(t("复制", "Copy"), compact = true, onTap = onCopy)
        }
    }
}

// ---------------------------------------------------------------------------
// List rows
// ---------------------------------------------------------------------------

@Composable
private fun GroupHeader(group: McDateGroup) {
    val s = AppStore.get()
    val p = s.themePalette()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colorOf(withAlpha(p.card, 0.94)))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(group.label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colorOf(p.inkSoft), modifier = Modifier.weight(1f))
        Text(t("${group.matches.size} 场", "${group.matches.size} games"), fontSize = 11.sp, color = colorOf(p.muted))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MatchRow(
    m: McMatch,
    s: AppStore,
    p: com.fctools.matchdaysiu.common.McPalette,
    outcome: String,
    stateLabel: String,
    favored: Boolean,
    revealed: Boolean,
    swipeShift: Float,
    onSwipe: (Float) -> Unit,
    onSwipeEnd: () -> Unit,
    onToggleFav: () -> Unit,
    onOpen: () -> Unit,
    onLongPress: () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    val shiftPx = with(LocalDensity.current) { swipeShift.dp.roundToPx() }
    Box(Modifier.fillMaxWidth()) {
        // Revealed favorite button behind the row.
        if (revealed || swipeShift > 0f) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(54.dp)
                    .height(61.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colorOf(if (favored) withAlpha("#E0B23C", 0.18) else withAlpha(p.card, 0.96)))
                    .border(1.dp, colorOf(if (favored) withAlpha("#E0B23C", 0.45) else s.edgeColor()), RoundedCornerShape(12.dp))
                    .clickableNoIndication(onToggleFav),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Icon(
                        imageVector = if (favored) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = null,
                        tint = colorOf(if (favored) "#E0B23C" else p.inkSoft),
                        modifier = Modifier.size(18.dp),
                    )
                    Text(if (favored) t("已收藏", "Saved") else t("收藏", "Save"), fontSize = 11.sp, color = colorOf(p.muted))
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(-shiftPx, 0) }
                .height(IntrinsicSize.Min)
                .clip(shape)
                .background(colorOf(s.surface()), shape)
                .border(1.dp, colorOf(s.edgeColor()), shape)
                .pointerInput(m.id, m.event_id) {
                    detectHorizontalDragGestures(
                        onDragEnd = onSwipeEnd,
                        onDragCancel = onSwipeEnd,
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            onSwipe(dragAmount)
                        },
                    )
                }
                .combinedClickable(onClick = onOpen, onLongClick = onLongPress)
                .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (outcome.isNotEmpty()) {
                Box(
                    Modifier
                        .width(3.dp)
                        .fillMaxHeight()
                        .background(colorOf(outcomeColor(outcome))),
                )
            }
            Column(Modifier.width(52.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(m.time_cst ?: "--:--", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink))
                if (s.matchIsLive(m)) {
                    LivePulseBadge(stateLabel)
                } else {
                    Text(stateLabel, fontSize = 11.sp, color = colorOf(p.muted))
                }
                Text(compLabel(m.competition ?: ""), fontSize = 11.sp, color = colorOf(p.muted), maxLines = 1)
            }
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    teamName(m.home), fontSize = 13.sp, color = colorOf(p.ink),
                    maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f),
                )
                Logo(m.home?.id ?: "", 22.dp)
            }
            val scored = s.matchIsLive(m) || s.matchIsFinal(m)
            Text(
                if (scored) (m.score_text ?: "-") else "VS",
                fontSize = 13.sp, fontWeight = FontWeight.Bold,
                color = colorOf(if (scored) p.ink else p.accent),
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.width(44.dp),
            )
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Logo(m.away?.id ?: "", 22.dp)
                Text(
                    teamName(m.away), fontSize = 13.sp, color = colorOf(p.ink),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            if (favored) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = colorOf("#E0B23C"),
                    modifier = Modifier.size(12.dp),
                )
            }
        }
    }
}

@Composable
private fun MatchMenu(
    expanded: Boolean,
    s: AppStore,
    favored: Boolean,
    onDismiss: () -> Unit,
    onToggleFav: () -> Unit,
    onDetails: () -> Unit,
    onSetHome: () -> Unit,
    onCopy: () -> Unit,
) {
    val p = s.themePalette()
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss, containerColor = colorOf(p.card)) {
        val itemStyle = TextStyle(fontSize = 13.sp, color = colorOf(p.ink))
        DropdownMenuItem(
            text = { Text(if (favored) t("取消收藏", "Remove from saved") else t("收藏本场", "Save this match"), style = itemStyle) },
            onClick = onToggleFav,
        )
        DropdownMenuItem(text = { Text(t("查看详情", "Details"), style = itemStyle) }, onClick = onDetails)
        DropdownMenuItem(text = { Text(t("设为我的主队", "Set as my club"), style = itemStyle) }, onClick = onSetHome)
        DropdownMenuItem(text = { Text(t("复制对阵", "Copy fixture"), style = itemStyle) }, onClick = onCopy)
    }
}

@Composable
private fun EmptyMatches(hasFilters: Boolean, onClear: () -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colorOf(s.surface()), shape)
            .border(1.dp, colorOf(s.edgeColor()), shape)
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(t("没有符合条件的比赛", "No matches found"), fontSize = 13.sp, color = colorOf(p.inkSoft))
        Text(
            t("试试清除日期、搜索关键词或切换联赛筛选", "Clear the date, search keyword or competition filter"),
            fontSize = 11.sp, color = colorOf(p.muted), textAlign = TextAlign.Center,
        )
        if (hasFilters) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(colorOf(p.accent))
                    .clickableNoIndication(onClear)
                    .padding(horizontal = 16.dp, vertical = 7.dp),
            ) {
                Text(t("清空筛选", "Clear filters"), fontSize = 12.sp, color = Color.White)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Calendar view
// ---------------------------------------------------------------------------

@Composable
private fun CalendarMonths(
    months: List<McMonthGroup>,
    expanded: Boolean,
    pickedDate: String,
    onPickDate: (String) -> Unit,
) {
    if (expanded) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (pair in months.chunked(2)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (group in pair) {
                        Box(Modifier.weight(1f)) {
                            MonthCard(group, pickedDate, onPickDate)
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (group in months) {
                MonthCard(group, pickedDate, onPickDate)
            }
        }
    }
}

@Composable
private fun MonthCard(group: McMonthGroup, pickedDate: String, onPickDate: (String) -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colorOf(s.surface()), shape)
            .border(1.dp, colorOf(s.edgeColor()), shape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(group.title, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink), modifier = Modifier.weight(1f))
            Text(
                if (group.mineTotal > 0) t("${group.total} 场 · 主队 ${group.mineTotal} 场", "${group.total} games · ${group.mineTotal} for you")
                else t("${group.total} 场", "${group.total} games"),
                fontSize = 11.sp, color = colorOf(p.muted),
            )
        }
        Row(Modifier.fillMaxWidth()) {
            for (w in 1..7) {
                Text(
                    weekLabel(w), fontSize = 11.sp, color = colorOf(p.muted),
                    textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
                )
            }
        }
        for (row in group.rows) {
            Row(Modifier.fillMaxWidth()) {
                for (cell in row.cells) {
                    CalCell(cell, pickedDate, p, onPickDate)
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.CalCell(
    cell: McCalCell,
    pickedDate: String,
    p: com.fctools.matchdaysiu.common.McPalette,
    onPickDate: (String) -> Unit,
) {
    val selected = cell.day > 0 && cell.date == pickedDate
    Column(
        modifier = Modifier
            .weight(1f)
            .height(46.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(colorOf(if (selected) p.accentSoft else "#00000000"))
            .clickableNoIndication { if (cell.day > 0) onPickDate(cell.date) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (cell.day > 0) {
            Text(
                "${cell.day}", fontSize = 12.sp,
                fontWeight = if (cell.count > 0) FontWeight.Medium else FontWeight.Normal,
                color = colorOf(if (cell.count > 0) p.ink else p.muted),
            )
            if (cell.count > 0) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 3.dp, vertical = 1.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(colorOf(if (cell.mine > 0) p.accentSoft else p.chip))
                        .padding(horizontal = 3.dp, vertical = 1.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (cell.outcome.isNotEmpty()) {
                        Box(Modifier.size(5.dp).clip(CircleShape).background(colorOf(outcomeColor(cell.outcome))))
                    } else if (cell.mine > 0) {
                        Box(Modifier.size(4.dp).clip(CircleShape).background(colorOf(p.accent)))
                    }
                    Text("${cell.count}", fontSize = 11.sp, color = colorOf(p.inkSoft))
                }
            } else {
                Spacer(Modifier.height(11.dp))
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Floating tools + detail sheet
// ---------------------------------------------------------------------------

@Composable
private fun RoundTool(label: String, hint: String, onTap: () -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    val shape = CircleShape
    Column(
        modifier = Modifier
            .size(42.dp)
            .shadow(8.dp, shape)
            .clip(shape)
            .background(colorOf(withAlpha(p.card, 0.86)), shape)
            .border(1.dp, colorOf(s.edgeColor()), shape)
            .clickableNoIndication(onTap),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink))
        Text(hint, fontSize = 11.sp, color = colorOf(p.muted), maxLines = 1)
    }
}

private fun kindLabel(e: McEvent): String {
    val kind = e.kind ?: ""
    return when (kind) {
        "goal" -> t("进球", "Goal")
        "own_goal" -> t("乌龙球", "Own goal")
        "header_goal" -> t("头球破门", "Header")
        "penalty_goal" -> t("点球破门", "Penalty goal")
        "volley_goal" -> t("凌空抽射", "Volley")
        "free_kick_goal" -> t("任意球破门", "Free kick")
        "yellow_card" -> t("黄牌", "Yellow card")
        "red_card" -> t("红牌", "Red card")
        "penalty_saved" -> t("点球被扑", "Penalty saved")
        "penalty_missed" -> t("点球射失", "Penalty missed")
        "penalty_woodwork" -> t("点球中框", "Penalty off woodwork")
        else -> if ((e.raw_type ?: "").isNotEmpty()) (e.raw_type ?: "") else kind
    }
}

private fun kindColor(e: McEvent, accent: String, muted: String): String {
    val kind = e.kind ?: ""
    if (kind == "yellow_card") return "#E3B300"
    if (kind == "red_card") return "#D93A3A"
    if (kind.indexOf("goal") >= 0) return accent
    return muted
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MatchDetailSheet(m: McMatch, onDismiss: () -> Unit) {
    val s = AppStore.get()
    val p = s.themePalette()
    val context = LocalContext.current
    var streamDialogOpen by remember { mutableStateOf(false) }
    val streamLink = s.streamOf(m.id ?: "")
    if (streamDialogOpen) StreamLinkDialog(match = m, onDismiss = { streamDialogOpen = false })
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val events = s.timelineOf(m)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colorOf(p.card),
        contentColor = colorOf(p.ink),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(compLabel(m.competition ?: ""), fontSize = 11.sp, color = colorOf(p.accent))
                Text("${m.date_cst ?: ""} ${m.time_cst ?: ""}", fontSize = 11.sp, color = colorOf(p.muted))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colorOf(s.surfaceSoft()))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Logo(m.home?.id ?: "", 44.dp)
                    Text(teamName(m.home), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink), textAlign = TextAlign.Center, maxLines = 2)
                }
                Column(Modifier.width(96.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        if (m.is_past ?: false) (m.score_text ?: "-") else "VS",
                        fontSize = 26.sp, fontWeight = FontWeight.Bold, color = colorOf(p.ink),
                    )
                    if (s.matchIsLive(m)) {
                        LivePulseBadge(t("进行中", "Live"))
                    } else {
                        Text(
                            when {
                                s.matchIsFinal(m) -> t("已结束", "Full time")
                                (m.time_confirmed ?: false) -> t("已确认", "Confirmed")
                                else -> t("时间待定", "Time TBD")
                            },
                            fontSize = 11.sp, color = colorOf(p.muted),
                        )
                    }
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Logo(m.away?.id ?: "", 44.dp)
                    Text(teamName(m.away), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colorOf(p.ink), textAlign = TextAlign.Center, maxLines = 2)
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(t("场地", "Venue"), fontSize = 11.sp, color = colorOf(p.muted))
                Text(
                    if ((m.venue ?: "").isNotEmpty()) (m.venue ?: "") else t("待定", "TBD"),
                    fontSize = 11.sp, color = colorOf(p.inkSoft), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (m.home?.id == s.homeId || m.away?.id == s.homeId) {
                    Text(t("我的主队", "My club"), fontSize = 11.sp, color = colorOf(p.accent))
                }
                Text(
                    t("分享", "Share"),
                    fontSize = 11.sp, color = colorOf(p.accent),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colorOf(p.accentSoft))
                        .clickable {
                            val score = if (m.is_past ?: false) (m.score_text ?: "-") else "VS"
                            val sb = StringBuilder()
                            sb.append("${teamName(m.home)} $score ${teamName(m.away)}")
                            val whenText = "${m.date_cst ?: ""} ${m.time_cst ?: ""}".trim()
                            if (whenText.isNotEmpty()) sb.append(" · ").append(whenText)
                            val mid = m.id ?: ""
                            if (mid.isNotEmpty()) sb.append("\nmatchdaysiu://match/").append(mid)
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, sb.toString())
                            }
                            context.startActivity(Intent.createChooser(send, t("分享比赛", "Share match")))
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                )
            }
            // Live stream action (prominent): watch the saved link or import one
            if (streamLink != null) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colorOf(p.accent))
                            .clickable { s.playStream(streamLink.url, streamLink.title) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text("▶", fontSize = 12.sp, color = Color.White)
                        Spacer(Modifier.width(6.dp))
                        Text(t("观看直播", "Watch live"), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Text(
                        t("编辑", "Edit"),
                        fontSize = 11.sp, color = colorOf(p.accent),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(colorOf(p.accentSoft))
                            .clickable { streamDialogOpen = true }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                    )
                }
            } else {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colorOf(p.accentSoft))
                        .border(1.dp, colorOf(p.accent), RoundedCornerShape(12.dp))
                        .clickable { streamDialogOpen = true }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text("📺", fontSize = 13.sp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        t("导入直播链接 · 粘贴观看地址", "Import live stream link · paste a URL"),
                        fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colorOf(p.accent),
                    )
                }
            }
            Text(t("比赛事件", "Match events"), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colorOf(p.inkSoft), modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp))
            if (events.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colorOf(s.surface()))
                        .border(1.dp, colorOf(s.edgeColor()), RoundedCornerShape(12.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(t("暂无事件数据", "No event data"), fontSize = 12.sp, color = colorOf(p.muted))
                    Text(t("赛前或数据源未提供关键时刻", "Not started yet or unavailable from the source"), fontSize = 11.sp, color = colorOf(p.muted))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    events.forEachIndexed { index, e ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colorOf(s.surface()))
                                .border(1.dp, colorOf(p.line), RoundedCornerShape(10.dp))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                e.minute ?: "", fontSize = 11.sp, fontWeight = FontWeight.Medium,
                                color = colorOf(p.inkSoft), textAlign = TextAlign.End,
                                modifier = Modifier.width(42.dp),
                            )
                            Box(Modifier.size(7.dp).clip(CircleShape).background(colorOf(kindColor(e, p.accent, p.muted))))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        if ((e.player ?: "").isNotEmpty()) s.canonicalName(e.player ?: "") else t("未知球员", "Unknown"),
                                        fontSize = 13.sp, color = colorOf(p.ink), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    )
                                    if ((e.score_after ?: "").isNotEmpty() && (e.kind ?: "").contains("goal")) {
                                        Box(
                                            Modifier.clip(RoundedCornerShape(6.dp)).background(colorOf(p.accentSoft)).padding(horizontal = 5.dp),
                                        ) {
                                            Text(e.score_after ?: "", fontSize = 11.sp, color = colorOf(p.accent))
                                        }
                                    }
                                }
                                val team = if (e.side == "home") teamName(m.home) else teamName(m.away)
                                val assist = if ((e.assist ?: "").isNotEmpty()) " · ${t("助攻", "Assist")} ${s.canonicalName(e.assist ?: "")}" else ""
                                Text(
                                    "${kindLabel(e)} · $team$assist",
                                    fontSize = 11.sp, color = colorOf(p.muted), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
