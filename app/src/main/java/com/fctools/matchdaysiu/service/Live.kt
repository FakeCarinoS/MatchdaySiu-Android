package com.fctools.matchdaysiu.service

import com.fctools.matchdaysiu.data.McLiveCache
import com.fctools.matchdaysiu.data.McMatch
import com.fctools.matchdaysiu.data.McNewsItem
import com.fctools.matchdaysiu.data.McStandingRow
import com.fctools.matchdaysiu.data.McTeamRef
import com.fctools.matchdaysiu.model.AppStore
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.URL
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Live scores / standings / news refresh from ESPN, ported from harmony-app `service/Live.ets`.
 */
object Live {
    private const val UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Safari/537.36"
    private const val SITE_BASE = "https://site.web.api.espn.com/apis/site/v2/sports/soccer"
    private const val TABLE_BASE = "https://site.web.api.espn.com/apis/v2/sports/soccer"
    private const val NEWS_BASE = "https://site.api.espn.com/apis/site/v2/sports/soccer"

    data class League(val key: String, val slug: String)

    val LEAGUES = listOf(
        League("laliga", "esp.1"),
        League("epl", "eng.1"),
        League("bundesliga", "ger.1"),
        League("seriea", "ita.1"),
        League("ligue1", "fra.1"),
        League("eng2", "eng.2"),
        League("ucl", "uefa.champions"),
    )

    private data class LeagueFetch(
        val key: String,
        val ok: Boolean = false,
        val patches: Map<String, McMatch> = emptyMap(),
        val table: List<McStandingRow> = emptyList(),
    )

    private val lock = Any()
    private val active = HashSet<HttpURLConnection>()
    private var refreshToken = 0
    private var job: Job? = null

    private fun abortActive() {
        val list: List<HttpURLConnection>
        synchronized(lock) {
            list = active.toList()
            active.clear()
        }
        for (c in list) {
            try {
                c.disconnect()
            } catch (e: Exception) {
            }
        }
    }

    private fun proxyOf(s: AppStore): Proxy? {
        val raw = s.proxy.trim()
        if (raw.isEmpty()) return null
        return try {
            val body = raw.removePrefix("http://").removePrefix("https://").trimEnd('/')
            val host = body.substringBefore(":")
            val port = body.substringAfter(":", "8080").substringBefore("/").toIntOrNull() ?: 8080
            Proxy(Proxy.Type.HTTP, InetSocketAddress(host, port))
        } catch (e: Exception) {
            null
        }
    }

    private fun open(url: String, proxy: Proxy?): HttpURLConnection? {
        return try {
            val conn = if (proxy != null) URL(url).openConnection(proxy) as? HttpURLConnection else URL(url).openConnection() as? HttpURLConnection
            conn
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun fetchJson(url: String, proxy: Proxy?): String = withContext(Dispatchers.IO) {
        try {
            val opened = open(url, proxy) ?: return@withContext ""
            opened.connectTimeout = 8000
            opened.readTimeout = 20000
            opened.requestMethod = "GET"
            opened.setRequestProperty("User-Agent", UA)
            opened.setRequestProperty("Accept", "application/json")
            synchronized(lock) { active.add(opened) }
            try {
                if (opened.responseCode != 200) return@withContext ""
                opened.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } finally {
                synchronized(lock) { active.remove(opened) }
                try {
                    opened.disconnect()
                } catch (e: Exception) {
                }
            }
        } catch (e: Exception) {
            ""
        }
    }

    private fun jsonObj(text: String): JsonObject? {
        if (text.isEmpty()) return null
        return try {
            val el = JsonParser.parseString(text)
            if (el.isJsonObject) el.asJsonObject else null
        } catch (e: Exception) {
            null
        }
    }

    private fun JsonObject.obj(name: String): JsonObject? {
        val el = get(name) ?: return null
        return if (el.isJsonObject) el.asJsonObject else null
    }

    private fun JsonObject.arr(name: String): JsonArray? {
        val el = get(name) ?: return null
        return if (el.isJsonArray) el.asJsonArray else null
    }

    private fun JsonObject.str(name: String): String {
        val el = get(name) ?: return ""
        if (el.isJsonNull) return ""
        return try {
            if (el.isJsonPrimitive) el.asString else ""
        } catch (e: Exception) {
            ""
        }
    }

    private fun JsonObject.boolOr(name: String, fallback: Boolean): Boolean {
        val el = get(name) ?: return fallback
        if (el.isJsonNull) return fallback
        return try {
            if (el.isJsonPrimitive && el.asJsonPrimitive.isBoolean) el.asBoolean
            else if (el.isJsonPrimitive) el.asString == "true"
            else fallback
        } catch (e: Exception) {
            fallback
        }
    }

    private fun monthKeys(): List<String> {
        val out = ArrayList<String>()
        val now = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        for (offset in -1..1) {
            val c = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            c.clear()
            c.set(now.get(Calendar.YEAR), now.get(Calendar.MONTH) + offset, 1)
            val y = c.get(Calendar.YEAR)
            val m = (c.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
            out.add("$y$m")
        }
        return out
    }

    private fun monthOf(offset: Int): String = monthKeys()[offset + 1]

    private fun parseIsoMillis(iso: String): Long? {
        if (iso.isEmpty()) return null
        return try {
            Instant.parse(iso).toEpochMilli()
        } catch (e: Exception) {
            try {
                OffsetDateTime.parse(iso).toInstant().toEpochMilli()
            } catch (e2: Exception) {
                null
            }
        }
    }

    private data class CstParts(val date: String, val time: String, val month: String, val weekday: Int)

    private fun cstParts(iso: String): CstParts? {
        val ms = parseIsoMillis(iso) ?: return null
        val c = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        c.timeInMillis = ms + 8 * 3600 * 1000L
        val year = c.get(Calendar.YEAR)
        val month = (c.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
        val day = c.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        val hour = c.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
        val minute = c.get(Calendar.MINUTE).toString().padStart(2, '0')
        // Calendar.SUNDAY..SATURDAY -> 1..7 (Mon..Sun)
        val dow = when (c.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            else -> 7
        }
        return CstParts("$year-$month-$day", "$hour:$minute", "$year-$month", dow)
    }

    private fun scoreOf(value: String?): Int {
        if (value.isNullOrEmpty()) return 0
        val v = value.trim().toDoubleOrNull() ?: return 0
        return v.roundToInt()
    }

    private fun patchFrom(comp: String, event: JsonObject): McMatch? {
        val id = event.str("id")
        val contests = event.arr("competitions")
        if (id.isEmpty() || contests == null || contests.size() == 0) return null
        val contest = contests[0].takeIf { it.isJsonObject }?.asJsonObject ?: return null
        val state = contest.obj("status")?.obj("type")?.str("state") ?: ""
        if (state != "pre" && state != "in" && state != "post") return null
        val start = event.str("date").ifEmpty { contest.str("date") }
        if (start.isEmpty()) return null
        val parts = cstParts(start) ?: return null
        val competitors = contest.arr("competitors")
        var homeName = ""
        var awayName = ""
        var homeId = ""
        var awayId = ""
        var homeColor = ""
        var awayColor = ""
        var homeScore = 0
        var awayScore = 0
        var homeWinner = false
        var awayWinner = false
        if (competitors != null) {
            for (el in competitors) {
                if (!el.isJsonObject) continue
                val side = el.asJsonObject
                val team = side.obj("team")
                val ha = side.str("homeAway")
                if (ha == "home") {
                    homeName = team?.str("displayName") ?: ""
                    homeId = team?.str("id") ?: ""
                    homeColor = team?.str("color") ?: ""
                    homeScore = scoreOf(side.str("score"))
                    homeWinner = side.boolOr("winner", false)
                } else if (ha == "away") {
                    awayName = team?.str("displayName") ?: ""
                    awayId = team?.str("id") ?: ""
                    awayColor = team?.str("color") ?: ""
                    awayScore = scoreOf(side.str("score"))
                    awayWinner = side.boolOr("winner", false)
                }
            }
        }
        val isPast = state == "post"
        val live = state == "in"
        val hasScore = isPast || live
        val statusType = contest.obj("status")?.obj("type")
        val detail = statusType?.str("detail") ?: ""
        return McMatch(
            id = "$comp-$id",
            event_id = id,
            competition = comp,
            competition_name = "",
            start_utc = start,
            date_cst = parts.date,
            time_cst = parts.time,
            month_cst = parts.month,
            weekday_cst = parts.weekday,
            time_confirmed = isPast || contest.boolOr("timeValid", true),
            is_past = isPast,
            match_status = if (isPast) "final" else if (live) "live" else "scheduled",
            home_score = if (hasScore) homeScore else null,
            away_score = if (hasScore) awayScore else null,
            home_winner = homeWinner,
            away_winner = awayWinner,
            score_text = if (hasScore) "$homeScore:$awayScore" else null,
            source_detail = detail,
            venue = contest.obj("venue")?.str("fullName") ?: "",
            home = McTeamRef(id = homeId, name = homeName, name_en = homeName, abbr = "", color = homeColor, logo_path = ""),
            away = McTeamRef(id = awayId, name = awayName, name_en = awayName, abbr = "", color = awayColor, logo_path = ""),
            tags = emptyList(),
            timeline = emptyList(),
        )
    }

    private fun statValue(stats: JsonArray?, name: String): Int {
        if (stats == null) return 0
        for (el in stats) {
            if (!el.isJsonObject) continue
            val o = el.asJsonObject
            if (o.str("name") == name) {
                val v = try {
                    o.get("value")?.takeIf { it.isJsonPrimitive }?.asDouble ?: 0.0
                } catch (e: Exception) {
                    0.0
                }
                return v.roundToInt()
            }
        }
        return 0
    }

    private fun parseStandings(payload: String): List<McStandingRow> {
        val table = jsonObj(payload) ?: return emptyList()
        val children = table.arr("children") ?: return emptyList()
        if (children.size() == 0) return emptyList()
        val first = children[0].takeIf { it.isJsonObject }?.asJsonObject ?: return emptyList()
        val entries = first.obj("standings")?.arr("entries") ?: return emptyList()
        val rows = ArrayList<McStandingRow>()
        for ((i, el) in entries.withIndex()) {
            if (!el.isJsonObject) continue
            val entry = el.asJsonObject
            val team = entry.obj("team")
            val id = team?.str("id") ?: ""
            if (id.isEmpty()) continue
            val stats = entry.arr("stats")
            val noteRank = entry.obj("note")?.let { note ->
                try {
                    note.get("rank")?.takeIf { it.isJsonPrimitive }?.asInt ?: 0
                } catch (e: Exception) {
                    0
                }
            } ?: 0
            var rank = statValue(stats, "rank")
            if (rank == 0) rank = if (noteRank > 0) noteRank else i + 1
            val colorRaw = (team?.str("color") ?: "").trim()
            rows.add(
                McStandingRow(
                    rank = rank,
                    team_id = id,
                    name = team?.str("displayName")?.ifEmpty { team.str("name") } ?: id,
                    name_en = team?.str("displayName")?.ifEmpty { id } ?: id,
                    abbr = team?.str("abbreviation") ?: "",
                    color = if (colorRaw.isNotEmpty()) (if (colorRaw.startsWith("#")) colorRaw else "#$colorRaw") else "",
                    logo_path = "",
                    gp = statValue(stats, "gamesPlayed"),
                    w = statValue(stats, "wins"),
                    d = statValue(stats, "ties"),
                    l = statValue(stats, "losses"),
                    gf = statValue(stats, "pointsFor"),
                    ga = statValue(stats, "pointsAgainst"),
                    gd = statValue(stats, "pointDifferential"),
                    pts = statValue(stats, "points"),
                )
            )
        }
        rows.sortBy { it.rank ?: 0 }
        return rows
    }

    private fun stableId(seed: String): Int {
        var hash = 5381
        for (ch in seed) {
            hash = (hash shl 5) + hash + ch.code
        }
        return if (hash == Int.MIN_VALUE) Int.MAX_VALUE else abs(hash)
    }

    private fun parseNews(payload: String): List<McNewsItem> {
        val data = jsonObj(payload) ?: return emptyList()
        val articles = data.arr("articles") ?: return emptyList()
        val items = ArrayList<McNewsItem>()
        for (el in articles) {
            if (!el.isJsonObject) continue
            val a = el.asJsonObject
            val headline = a.str("headline")
            if (headline.isEmpty()) continue
            val url = a.obj("links")?.obj("web")?.str("href") ?: ""
            val seed = if (url.isNotEmpty()) url else headline
            items.add(
                McNewsItem(
                    id = stableId(seed).toString(),
                    headline = headline,
                    description = a.str("description"),
                    published = a.str("published"),
                    type = a.str("type").ifEmpty { "Story" },
                    label = "",
                    url = url,
                    byline = a.str("byline"),
                )
            )
        }
        return items
    }

    private suspend fun fetchLeague(s: AppStore, site: String, tableBase: String, league: League, proxy: Proxy?): LeagueFetch {
        var ok = false
        val patches = LinkedHashMap<String, McMatch>()
        for (m in -1..1) {
            val url = "$site/${league.slug}/scoreboard?dates=${monthOf(m)}&limit=400"
            val text = fetchJson(url, proxy)
            if (text.isEmpty()) continue
            val board = jsonObj(text) ?: continue
            val events = board.arr("events") ?: continue
            if (events.size() == 0) continue
            ok = true
            for (ev in events) {
                if (!ev.isJsonObject) continue
                val patch = patchFrom(league.key, ev.asJsonObject) ?: continue
                patches["${league.key}:${patch.event_id ?: ""}"] = patch
            }
        }
        val tableText = fetchJson("$tableBase/${league.slug}/standings", proxy)
        val rows = parseStandings(tableText)
        val base = s.snapshot.standings ?: emptyMap()
        val existing = base[league.key] ?: emptyList()
        val table = if (rows.size >= 10 && existing.size <= rows.size) rows else emptyList()
        return LeagueFetch(key = league.key, ok = ok, patches = patches, table = table)
    }

    // ---------------- 15s live polling (home match) ----------------

    /** True while a home match is live, or within the window before/after kickoff where status may flip. */
    fun shouldLivePoll(s: AppStore): Boolean {
        val now = System.currentTimeMillis()
        for (m in s.homeMatches) {
            if (s.matchIsLive(m)) return true
            if (m.is_past == true) continue
            val ms = AppStore.parseIso(m.start_utc) ?: continue
            if (ms in (now - 180 * 60_000L)..(now + 15 * 60_000L)) return true
        }
        return false
    }

    private var livePollJob: Job? = null
    private var pollFails = 0
    private val dayFmt = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US)

    private fun rangeDates(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val start = dayFmt.format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, 2)
        val end = dayFmt.format(cal.time)
        return "$start-$end"
    }

    /** Delay before the next poll tick: back off on failures, 15s only while live polling. */
    fun nextInterval(s: AppStore): Long {
        if (!shouldLivePoll(s)) return 60_000L
        return if (pollFails > 0) 15_000L * (1 shl minOf(pollFails, 2)) else 15_000L
    }

    /** Leagues needing a live poll now: live / kickoff-window home matches across all competitions. */
    private fun liveLeagues(s: AppStore): List<League> {
        val keys = LinkedHashSet<String>()
        val now = System.currentTimeMillis()
        for (m in s.homeMatches) {
            val c = m.competition ?: ""
            if (c.isEmpty()) continue
            val ms = AppStore.parseIso(m.start_utc)
            val inWindow = s.matchIsLive(m) || (m.is_past != true && ms != null && ms in (now - 180 * 60_000L)..(now + 15 * 60_000L))
            if (inWindow) keys.add(c)
        }
        if (keys.isEmpty()) keys.add(s.leagueOfHome())
        return LEAGUES.filter { keys.contains(it.key) }
    }

    /**
     * Lightweight live poll: for each league with a live / kickoff-window home match, fetch the
     * scoreboard for yesterday..tomorrow and merge patches. Usually one request per tick; a home
     * team with both a domestic and a UCL match polls two leagues concurrently.
     * On network failure nothing is cleared; a retry note is shown and the next tick backs off.
     */
    fun pollLive() {
        val s = AppStore.get()
        if (s.refreshing) return
        val leagues = liveLeagues(s)
        if (leagues.isEmpty()) return
        livePollJob?.cancel()
        livePollJob = s.scope.launch {
            val proxy = proxyOf(s)
            val mirror = s.mirror.trim().trimEnd('/')
            val site = if (mirror.isNotEmpty()) "$mirror/apis/site/v2/sports/soccer" else SITE_BASE
            val dates = rangeDates()
            val fetched = coroutineScope {
                leagues.map { league ->
                    async {
                        val text = fetchJson("$site/${league.slug}/scoreboard?dates=$dates&limit=400", proxy)
                        league to text
                    }
                }.awaitAll()
            }
            var anyOk = false
            val patches = LinkedHashMap<String, McMatch>()
            for ((league, text) in fetched) {
                if (text.isEmpty()) continue
                val board = jsonObj(text) ?: continue
                val events = board.arr("events") ?: continue
                anyOk = true
                for (ev in events) {
                    if (!ev.isJsonObject) continue
                    val patch = patchFrom(league.key, ev.asJsonObject) ?: continue
                    patches["${league.key}:${patch.event_id ?: ""}"] = patch
                }
            }
            if (!anyOk) {
                pollFails += 1
                s.liveNote = com.fctools.matchdaysiu.common.t(
                    "网络波动，仍显示上次数据（重试中）", "Network issue — showing last data (retrying)"
                )
                return@launch
            }
            pollFails = 0
            if (patches.isEmpty()) return@launch
            s.applyLive(patches, emptyMap(), emptyList())
            val now = Calendar.getInstance()
            s.liveAt = "${now.get(Calendar.YEAR)}-${(now.get(Calendar.MONTH) + 1).toString().padStart(2, '0')}-" +
                "${now.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')} " +
                "${now.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')}:${now.get(Calendar.MINUTE).toString().padStart(2, '0')}"
            s.liveAtMs = now.timeInMillis
            s.liveNote = com.fctools.matchdaysiu.common.t("实时比分更新中", "Live scores updating")
        }
    }

    fun refreshLive(force: Boolean = false, onDone: (() -> Unit)? = null) {
        val s = AppStore.get()
        if (!force && s.hasFreshLive()) {
            onDone?.invoke()
            return
        }
        val ctx = s.ctx
        if (ctx == null) {
            onDone?.invoke()
            return
        }
        refreshToken += 1
        val token = refreshToken
        job?.cancel()
        abortActive()
        job = s.scope.launch {
            s.refreshing = true
            s.liveNote = ""
            try {
                doRefresh(s, token)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (token == refreshToken) {
                    s.liveNote = com.fctools.matchdaysiu.common.t("无法连接 ESPN，继续使用内嵌数据", "ESPN unreachable, using bundled data")
                }
            } finally {
                if (token == refreshToken) s.refreshing = false
                onDone?.invoke()
            }
        }
    }

    private suspend fun doRefresh(s: AppStore, token: Int) {
        val proxy = proxyOf(s)
        val mirror = s.mirror.trim().trimEnd('/')
        val site = if (mirror.isNotEmpty()) "$mirror/apis/site/v2/sports/soccer" else SITE_BASE
        val tableBase = if (mirror.isNotEmpty()) "$mirror/apis/v2/sports/soccer" else TABLE_BASE
        val newsBase = if (mirror.isNotEmpty()) site else NEWS_BASE
        var okLeagues = 0

        val homeKey = s.leagueOfHome()
        val head = LEAGUES.firstOrNull { it.key == homeKey } ?: LEAGUES[0]
        val rest = LEAGUES.filter { it.key != head.key }

        val first = fetchLeague(s, site, tableBase, head, proxy)
        if (token != refreshToken) return
        if (first.ok) {
            okLeagues += 1
            s.replaceLeaguePatches(first.key, first.patches)
        }
        if (first.table.isNotEmpty()) {
            s.replaceStandings(first.key, first.table)
        }

        val newsPath = LEAGUES.firstOrNull { it.key == homeKey }?.slug ?: "all"
        val newsText = fetchJson("$newsBase/$newsPath/news?team=${s.homeId}&limit=20", proxy)
        if (token != refreshToken) return
        val news = parseNews(newsText)
        if (news.isNotEmpty()) {
            s.liveNews = news
            s.newsItems = news
        }

        for (chunk in rest.chunked(3)) {
            val results = coroutineScope {
                chunk.map { league -> async { fetchLeague(s, site, tableBase, league, proxy) } }.awaitAll()
            }
            if (token != refreshToken) return
            for (item in results) {
                if (item.ok) {
                    okLeagues += 1
                    s.replaceLeaguePatches(item.key, item.patches)
                }
                if (item.table.isNotEmpty()) {
                    s.replaceStandings(item.key, item.table)
                }
            }
        }

        val now = Calendar.getInstance()
        val stampMs = now.timeInMillis
        val stamp = "${now.get(Calendar.YEAR)}-${(now.get(Calendar.MONTH) + 1).toString().padStart(2, '0')}-" +
            "${now.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')} " +
            "${now.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')}:${now.get(Calendar.MINUTE).toString().padStart(2, '0')}"
        s.liveAt = stamp
        s.liveAtMs = stampMs
        val matchCount = s.liveMatches.size
        val tableCount = s.liveStandings.size
        s.liveNote = if (s.lang == "en") "$matchCount matches · $tableCount tables" else "$matchCount 场比赛 · $tableCount 张积分榜"
        if (okLeagues == 0) {
            s.liveNote = if (s.lang == "en") "ESPN unreachable, using bundled data" else "无法连接 ESPN，继续使用内嵌数据"
        }
        s.refreshing = false

        val ctx = s.ctx
        if (ctx != null && okLeagues > 0) {
            val cache = McLiveCache(
                at = stamp,
                at_ms = stampMs,
                provider = s.provider,
                matches = s.liveMatches,
                standings = s.liveStandings,
                news = s.liveNews,
            )
            val ok = withContext(Dispatchers.IO) { com.fctools.matchdaysiu.data.DataRepository.writeLiveCache(ctx, cache) }
            if (!ok) {
                s.liveNote = if (s.lang == "en") "Cache write failed" else "缓存写入失败"
            }
        }
        if (okLeagues > 0) {
            ReminderService.syncMatchReminders(ctx!!)
        }
    }
}
