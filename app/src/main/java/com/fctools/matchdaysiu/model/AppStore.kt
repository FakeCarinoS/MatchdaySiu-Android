package com.fctools.matchdaysiu.model

import android.content.Context
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import com.fctools.matchdaysiu.common.blobSecond
import com.fctools.matchdaysiu.common.blobThird
import com.fctools.matchdaysiu.common.mixToward
import com.fctools.matchdaysiu.common.palette
import com.fctools.matchdaysiu.common.setWallpaperAccent
import com.fctools.matchdaysiu.common.t
import com.fctools.matchdaysiu.common.tintedPalette
import com.fctools.matchdaysiu.common.wallPalette
import com.fctools.matchdaysiu.common.withAlpha
import com.fctools.matchdaysiu.data.DataRepository
import com.fctools.matchdaysiu.data.*
import com.fctools.matchdaysiu.data.McCacheEntry
import com.fctools.matchdaysiu.data.McCardEntry
import com.fctools.matchdaysiu.data.McCustomNameOverrides
import com.fctools.matchdaysiu.data.McCustomNameView
import com.fctools.matchdaysiu.data.McClubFile
import com.fctools.matchdaysiu.data.McClubTeam
import com.fctools.matchdaysiu.data.McExploreClub
import com.fctools.matchdaysiu.data.McExploreCoach
import com.fctools.matchdaysiu.data.McExplorePlayer
import com.fctools.matchdaysiu.data.McExploreRecent
import com.fctools.matchdaysiu.data.McEvent
import com.fctools.matchdaysiu.data.McLiveCache
import com.fctools.matchdaysiu.data.McMarketFile
import com.fctools.matchdaysiu.data.McMarketPlayer
import com.fctools.matchdaysiu.data.McMatch
import com.fctools.matchdaysiu.data.McNamesFile
import com.fctools.matchdaysiu.data.McNewsFile
import com.fctools.matchdaysiu.data.McNewsItem
import com.fctools.matchdaysiu.data.McSnapshot
import com.fctools.matchdaysiu.data.McSquadTeam
import com.fctools.matchdaysiu.data.McSquadsFile
import com.fctools.matchdaysiu.data.McStandingRow
import com.fctools.matchdaysiu.data.McStreamLink
import com.fctools.matchdaysiu.data.McTeamNews
import com.fctools.matchdaysiu.data.McTeamRef
import com.fctools.matchdaysiu.data.McTeamStats
import com.fctools.matchdaysiu.data.McTeamStatsFile
import com.fctools.matchdaysiu.data.McTransferTeam
import com.fctools.matchdaysiu.data.McTransfersFile
import com.fctools.matchdaysiu.data.McZhNamesFile
import com.fctools.matchdaysiu.data.NameCatalog
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

const val HOME_CARDS_KEY = "homeCards"
val HOME_CARDS: List<String> = listOf("next", "last", "standing", "scorers", "squad", "quick")
val MODULES: List<String> = listOf("home", "fixtures", "standings", "squad", "teamdata", "club", "news", "explore", "settings")
const val DOCK_MIN = 2
const val DOCK_MAX = 5

class AppStore private constructor() {
    companion object {
        private val INSTANCE = AppStore()
        fun get(): AppStore = INSTANCE

        fun parseIso(s: String?): Long? {
            if (s.isNullOrEmpty()) return null
            return try {
                Instant.parse(s).toEpochMilli()
            } catch (e: Exception) {
                try {
                    OffsetDateTime.parse(s).toInstant().toEpochMilli()
                } catch (e2: Exception) {
                    null
                }
            }
        }
    }

    // ---------- reactive state ----------
    var ready by mutableStateOf(false)
    var failed by mutableStateOf("")
    var module by mutableStateOf("home")
    var contentTop by mutableStateOf(0)
    var contentBottom by mutableStateOf(0)
    var homeId by mutableStateOf("")
    var lang by mutableStateOf("zh")
    var theme by mutableStateOf("paper")
    var customBg by mutableStateOf("#EEF3E8")
    var frosted by mutableStateOf(true)
    var glass by mutableStateOf(2)
    var glassStrength by mutableStateOf(62)
    var cardOpacity by mutableStateOf(100)
    var effectMode by mutableStateOf("synthetic")
    var imStyle by mutableStateOf(1)
    var homeCards by mutableStateOf<List<String>>(emptyList())
    var dockModules by mutableStateOf<List<String>>(emptyList())
    var dockStyle by mutableStateOf("float")
    var dockCollapsed by mutableStateOf(false)
    /** Dock look: smart (auto-collapse to orb while scrolling) / orb (floating ball only) / dock (always full). Mirrors harmony dockMode. */
    var dockMode by mutableStateOf("smart")
    /** Navigation chrome: auto (width breakpoint) / dock (bottom bar) / rail (side bar). User can switch any time. */
    var navMode by mutableStateOf("auto")
    var notifyMatch by mutableStateOf(true)
    var notifyScore by mutableStateOf(true)
    var notifyNews by mutableStateOf(false)
    /** Ongoing "live watch" notification while a home match is in progress (Android counterpart of harmony Live View). */
    var notifyLiveView by mutableStateOf(true)
    /** In-app news reader overlay (hides dock; mirrors harmony newsReaderOpen). */
    var newsReaderOpen by mutableStateOf(false)
    /** Live-stream import / playback state (Android-only extension). */
    var pendingStreamUrl by mutableStateOf("")
    var pendingStreamTitle by mutableStateOf("")
    var streamLinks by mutableStateOf<Map<String, McStreamLink>>(emptyMap())
    var playingStreamUrl by mutableStateOf("")
    var playingStreamTitle by mutableStateOf("")
    var quietStart by mutableStateOf(23)
    var quietEnd by mutableStateOf(7)
    var autoTheme by mutableStateOf(false)
    var netRefresh by mutableStateOf(true)
    var refreshMinutes by mutableStateOf(10)
    var proxy by mutableStateOf("")
    var provider by mutableStateOf("espn")
    var mirror by mutableStateOf("")
    var fdToken by mutableStateOf("")
    var tsdbKey by mutableStateOf("123")
    var bgUri by mutableStateOf("")
    var fontScale by mutableStateOf(1f)
    var bgVeilStrength by mutableStateOf(62)
    var glow by mutableStateOf(false)
    var nickname by mutableStateOf("")
    var avatarUri by mutableStateOf("")
    var avatarPreset by mutableStateOf("")
    var quickHidden by mutableStateOf<List<String>>(emptyList())
    var pendingMatchId by mutableStateOf("")
    var pendingExploreKind by mutableStateOf("")
    var pendingExploreId by mutableStateOf("")
    var settingsPage by mutableStateOf("")
    var overlayDepth by mutableStateOf(0)
    var wallAccent by mutableStateOf("#0A59F7")
    var wallSoft by mutableStateOf("#E8F0FE")
    var wallHero by mutableStateOf("#0B2B5B")
    var followIds by mutableStateOf<List<String>>(emptyList())
    var favMatches by mutableStateOf<List<String>>(emptyList())
    var favNews by mutableStateOf<List<String>>(emptyList())
    var favPlayers by mutableStateOf<List<String>>(emptyList())
    var favCoaches by mutableStateOf<List<String>>(emptyList())
    var recentViews by mutableStateOf<List<String>>(emptyList())
    var searchHistory by mutableStateOf<List<String>>(emptyList())
    // Explore UI state survives module switches (not persisted to disk; readings are saveSettings keys).
    var exploreTab by mutableStateOf("all")
    var exploreQuery by mutableStateOf("")
    var exploreAppliedQuery by mutableStateOf("")
    var explorePosFilter by mutableStateOf("")
    var exploreSubPosFilter by mutableStateOf("")
    var exploreLeagueFilter by mutableStateOf("")
    var explorePlayerSort by mutableStateOf("value")
    var exploreVisibleCount by mutableStateOf(30)
    var exploreScrollIndex: Int = 0
    var exploreScrollOffset: Int = 0
    var celebration by mutableStateOf(0)
    var liveAt by mutableStateOf("")
    var liveAtMs by mutableStateOf(0L)
    var liveNote by mutableStateOf("")
    var refreshing by mutableStateOf(false)
    var teamPicker by mutableStateOf(false)
    /** True while the Activity is resumed; used to pause live polling in the background. */
    var uiActive by mutableStateOf(true)
    /** Last chosen stats tab / goalkeeper radar layer (kept across player navigation). */
    var playerStatsTab by mutableStateOf("radar")
    var playerStatsGkLayer by mutableStateOf("latest")
    var layout by mutableStateOf("compact")
    var widthVp by mutableStateOf(360)
    var heightVp by mutableStateOf(780)
    var readNews by mutableStateOf<List<String>>(emptyList())
    var homeMatches by mutableStateOf<List<McMatch>>(emptyList())
    var liveMatches by mutableStateOf<Map<String, McMatch>>(emptyMap())
    var liveStandings by mutableStateOf<Map<String, List<McStandingRow>>>(emptyMap())
    var liveNews by mutableStateOf<List<McNewsItem>>(emptyList())
    var newsItems by mutableStateOf<List<McNewsItem>>(emptyList())
    var photos by mutableStateOf<Map<String, String>>(emptyMap())
    var monthsVersion by mutableStateOf(0)
    var customNames by mutableStateOf(McCustomNameOverrides())
    var dataVersion by mutableStateOf(0)

    // ---------- plain data ----------
    var snapshot: McSnapshot = McSnapshot()
    var squads: McSquadsFile = McSquadsFile()
    var clubs: McClubFile = McClubFile()
    var transfers: McTransfersFile = McTransfersFile()
    var stats: McTeamStatsFile = McTeamStatsFile()
    var newsFile: McNewsFile = McNewsFile()
    var market: McMarketFile = McMarketFile()
    var cardIndex: Map<String, McCardEntry> = emptyMap()
    var names: McNamesFile = McNamesFile()
    var zhNames: McZhNamesFile = McZhNamesFile()

    var ctx: Context? = null
        private set
    private var prefs: android.content.SharedPreferences? = null
    private var settingsLoaded = false
    private var initJob: Job? = null
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val teamIndex = HashMap<String, McTeamRef>()
    private var matchCache: List<McMatch> = emptyList()
    private var matchDirty = true
    private val loadedMonths = HashMap<String, Boolean>()
    private var monthMatches by mutableStateOf<List<McMatch>>(emptyList())
    private var timelineData by mutableStateOf<Map<String, List<McEvent>>?>(null)
    private var timelineLoading = false
    private var slimData = false
    private val photoLoadedShards = HashSet<Int>()
    private val photoPendingShards = HashSet<Int>()
    private val monthsPending = HashSet<String>()
    private var wallAccentGeneration = 0
    private var exploreCacheKey = ""
    private var explorePlayerList: List<McExplorePlayer> = emptyList()
    private var exploreCoachList: List<McExploreCoach> = emptyList()
    private var exploreClubList: List<McExploreClub> = emptyList()
    private val noCustomNames = McCustomNameOverrides()

    private var customCache: com.fctools.matchdaysiu.common.McPalette? = null
    private var customCacheKey = ""
    private var wallPaletteCache: com.fctools.matchdaysiu.common.McPalette? = null

    private var homeUpCache: McMatch? = null
    private var homeUpKey = ""
    private var homeLastCache: McMatch? = null
    private var homeLastKey = ""
    private var standingsCache = HashMap<String, List<McStandingRow>>()
    private var standingsVersion = 0
    private var matchVersion by mutableStateOf(0)

    private val handler = Handler(Looper.getMainLooper())
    private val uncollapse = Runnable { dockCollapsed = false }
    private val monthFmt = DateTimeFormatter.ofPattern("yyyy-MM")

    // ---------- init ----------
    fun init(context: Context) {
        val app = context.applicationContext
        ctx = app
        if (prefs == null) {
            prefs = app.getSharedPreferences("matchday", Context.MODE_PRIVATE)
        }
        if (initJob?.isActive == true) return
        // Data already loaded: an Activity recreation (e.g. rotation) must not show the
        // loading gate again or wipe live patches. Only failed/unloaded states reload.
        if (ready) return
        initJob = scope.launch {
            failed = ""
            ready = false
            try {
                val loaded = withContext(Dispatchers.IO) { loadAll(app) }
                snapshot = loaded.snapshot
                snapshot.standings = loaded.standings
                slimData = true
                loadedMonths.clear()
                loadedMonths.putAll(loaded.initialLoaded)
                monthsPending.clear()
                monthMatches = loaded.initialMonthMatches
                timelineData = null
                photoLoadedShards.clear()
                photoPendingShards.clear()
                photos = emptyMap()
                liveMatches = emptyMap()
                liveStandings = emptyMap()
                liveNews = emptyList()
                liveAt = ""
                liveAtMs = 0L
                liveAt = ""
                timelineLoading = false
                matchDirty = true
                homeUpKey = ""
                homeLastKey = ""
                standingsCache = HashMap()
                ready = true
                rebuildIndex()
                try {
                    File(app.filesDir, "background.img").let { if (it.exists()) bgUri = it.absolutePath }
                } catch (e: Exception) {
                    bgUri = ""
                }
                settingsLoaded = true
                loadLiveCache()
                loadNews()
                loadSettings()
                recomputeHome()
                loadNews()
                loadCustomNames()
                loadStreamLinks()
                // Heavy datasets (squads/club/transfers/market/names/cards/stats/news) load after
                // the first frame; accessors read `dataVersion` so views refresh when they land.
                scope.launch {
                    val heavy = withContext(Dispatchers.IO) { loadHeavy(app) }
                    squads = heavy.squads
                    clubs = heavy.clubs
                    transfers = heavy.transfers
                    market = heavy.market
                    names = heavy.names
                    zhNames = heavy.zhNames
                    cardIndex = heavy.cards
                    stats = heavy.stats
                    newsFile = heavy.newsFile
                    loadNews()
                    dataVersion++
                }
            } catch (e: Exception) {
                failed = e.message ?: "load failed"
                ready = false
            }
        }
    }

    private data class Loaded(
        val snapshot: McSnapshot,
        val standings: Map<String, List<McStandingRow>>,
        val initialLoaded: Map<String, Boolean>,
        val initialMonthMatches: List<McMatch>,
    )

    private fun safeRead(name: String, block: () -> Unit): Unit {
        try {
            block()
        } catch (e: Exception) {
            // ignore optional blocks like harmony does
        }
    }

    private fun loadAll(context: Context): Loaded {
        val meta = DataRepository.readMeta(context)
        val standings = DataRepository.readStandings(context)
        val all = meta.months ?: emptyList()
        val counts = meta.month_counts ?: emptyMap()
        val now = LocalDate.now()
        val current = YearMonth.from(now).format(monthFmt)
        val prev = YearMonth.from(now).minusMonths(1).format(monthFmt)
        val next = YearMonth.from(now).plusMonths(1).format(monthFmt)
        val wanted = ArrayList<String>()
        if (all.contains(current)) wanted.add(current)
        if (all.contains(next)) wanted.add(next)
        if (all.contains(prev)) wanted.add(prev)
        if (wanted.isEmpty() && all.isNotEmpty()) wanted.add(all[0])
        val loaded = LinkedHashMap<String, Boolean>()
        val rows = ArrayList<McMatch>()
        for (month in wanted) {
            if (counts.containsKey(month) && !loaded.containsKey(month)) {
                try {
                    rows.addAll(DataRepository.readMonth(context, month))
                    loaded[month] = true
                } catch (e: Exception) {
                    // ignore broken month
                }
            }
        }
        rows.sortWith(compareBy { it.start_utc ?: "" })
        return Loaded(meta, standings, loaded, rows)
    }

    /** Heavy optional datasets (mirrors harmony's post-ready framed loading). */
    private data class HeavyLoaded(
        val squads: McSquadsFile,
        val clubs: McClubFile,
        val transfers: McTransfersFile,
        val market: McMarketFile,
        val names: McNamesFile,
        val zhNames: McZhNamesFile,
        val cards: Map<String, McCardEntry>,
        val stats: McTeamStatsFile,
        val newsFile: McNewsFile,
    )

    private fun loadHeavy(context: Context): HeavyLoaded {
        var squads = McSquadsFile()
        safeRead("squads") { squads = DataRepository.readSquads(context) }
        var clubs = McClubFile()
        safeRead("clubs") { clubs = DataRepository.readClubs(context) }
        var transfers = McTransfersFile()
        safeRead("transfers") { transfers = DataRepository.readTransfers(context) }
        var market = McMarketFile()
        safeRead("market") { market = DataRepository.readMarket(context) }
        var names = McNamesFile()
        safeRead("names") { names = DataRepository.readNames(context) }
        var zhNames = McZhNamesFile()
        safeRead("zhNames") { zhNames = DataRepository.readZhNames(context) }
        var cards: Map<String, McCardEntry> = emptyMap()
        safeRead("cards") { cards = DataRepository.readCards(context) }
        var stats = McTeamStatsFile()
        safeRead("stats") { stats = DataRepository.readTeamStats(context) }
        var newsFile = McNewsFile()
        safeRead("news") { newsFile = DataRepository.readNews(context) }
        return HeavyLoaded(squads, clubs, transfers, market, names, zhNames, cards, stats, newsFile)
    }

    // ---------- months / matches ----------
    private fun monthKeyOf(date: LocalDate): String = YearMonth.from(date).format(monthFmt)

    fun months(): List<String> = snapshot.months ?: emptyList()

    fun monthCount(month: String): Int = (snapshot.month_counts ?: emptyMap())[month] ?: 0

    fun totalMatches(): Int {
        if (slimData) return snapshot.total_matches ?: monthMatches.size
        return (snapshot.matches ?: emptyList()).size
    }

    fun dataStampText(): String {
        if (liveAtMs > 0 && liveAt.isNotEmpty()) {
            return "${t("实时数据 · 截至", "Live data · updated")} $liveAt"
        }
        val snap = snapshot.generated_local ?: ""
        if (snap.isNotEmpty()) {
            return "${t("内嵌快照 ·", "Bundled snapshot ·")} $snap"
        }
        return t("内嵌快照", "Bundled snapshot")
    }

    fun hasMonth(month: String): Boolean = loadedMonths[month] == true

    fun monthsLoaded(): Int = loadedMonths.size

    /**
     * Load extra month files off the main thread. Parsing several months of JSON is
     * far too heavy for a click handler; callers may spam this while a load is in
     * flight, so `monthsPending` both deduplicates work and reserves the month.
     */
    fun ensureMonths(list: List<String>) {
        if (!slimData) return
        val c = ctx ?: return
        val counts = snapshot.month_counts ?: return
        val todo = list.filter {
            loadedMonths[it] != true && counts.containsKey(it) && !monthsPending.contains(it)
        }.distinct()
        if (todo.isEmpty()) return
        monthsPending.addAll(todo)
        scope.launch {
            val parsed = withContext(Dispatchers.IO) {
                ArrayList<Pair<String, List<McMatch>>>().apply {
                    for (month in todo) {
                        try {
                            add(month to DataRepository.readMonth(c, month))
                        } catch (_: Exception) {
                            // ignore a broken month; it stays loadable for a retry
                        }
                    }
                }
            }
            monthsPending.removeAll(todo.toSet())
            if (parsed.isEmpty()) return@launch
            // Back on the main thread: merge into whatever has landed meanwhile.
            var added = 0
            var current = monthMatches
            for ((month, rows) in parsed) {
                if (loadedMonths[month] == true) continue
                loadedMonths[month] = true
                current = current + rows
                added += rows.size
            }
            if (added > 0) {
                monthMatches = current.sortedBy { it.start_utc ?: "" }
                invalidateMatches()
                recomputeHome()
                monthsVersion += 1
            }
        }
    }

    fun ensureAllMonths() {
        if (!slimData) return
        ensureMonths(months())
    }

    fun ensureNextMonth() {
        if (!slimData) return
        val all = months()
        val current = monthKeyOf(LocalDate.now())
        val next = all.firstOrNull {
            it > current && loadedMonths[it] != true && !monthsPending.contains(it)
        } ?: all.firstOrNull { loadedMonths[it] != true && !monthsPending.contains(it) }
        if (next != null) ensureMonths(listOf(next))
    }

    fun timelineOf(m: McMatch): List<McEvent> {
        val data = timelineData
        if (data != null) {
            val key = "${m.competition ?: ""}:${m.event_id ?: ""}"
            return data[key] ?: (m.timeline ?: emptyList())
        }
        return m.timeline ?: emptyList()
    }

    fun ensureTimelines() {
        if (timelineData != null || timelineLoading) return
        val c = ctx ?: return
        timelineLoading = true
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                try {
                    DataRepository.readTimelines(c)
                } catch (_: Exception) {
                    emptyMap()
                }
            }
            timelineData = loaded
            timelineLoading = false
            monthsVersion += 1
        }
    }

    private fun parseStamp(stamp: String): Long {
        val norm = stamp.trim().replace(' ', 'T')
        if (norm.isEmpty()) return 0
        return try {
            LocalDateTime.parse(norm).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        } catch (e: Exception) {
            try {
                Instant.parse(norm).toEpochMilli()
            } catch (e2: Exception) {
                0L
            }
        }
    }

    private suspend fun loadLiveCache() {
        val c = ctx ?: return
        val cache: McLiveCache = withContext(Dispatchers.IO) { DataRepository.readLiveCache(c) } ?: return
        val cachedProvider = cache.provider ?: "espn"
        val same = cachedProvider == provider ||
            (cachedProvider == "espn" && provider == "espn_mirror") ||
            (cachedProvider == "espn_mirror" && provider == "espn")
        if (!same) return
        liveAt = cache.at ?: ""
        val atMs = cache.at_ms
        liveAtMs = atMs ?: parseStamp(cache.at ?: "")
        applyLive(cache.matches ?: emptyMap(), cache.standings ?: emptyMap(), cache.news ?: emptyList())
    }

    fun loadPhotos() {
        requestPhotoShards((0 until 16).toList())
    }

    fun prefetchPhotos(ids: List<String>) {
        requestPhotoShards(ids.map { photoBucket(it) }.distinct())
    }

    private fun photoBucket(id: String): Int {
        val m = Regex("^[+-]?\\d+").find(id)
        if (m != null) {
            val n = m.value.toLongOrNull()
            if (n != null) return (abs(n) % 16).toInt()
        }
        var sum = 0
        for (ch in id) sum += ch.code
        return sum % 16
    }

    /** Decode the base64 photo shards off the main thread; dedupe per bucket. */
    private fun requestPhotoShards(buckets: List<Int>) {
        val c = ctx ?: return
        val todo = buckets.filter {
            !photoLoadedShards.contains(it) && !photoPendingShards.contains(it)
        }.distinct()
        if (todo.isEmpty()) return
        photoPendingShards.addAll(todo)
        scope.launch {
            val parsed = withContext(Dispatchers.IO) {
                ArrayList<Pair<Int, Map<String, String>>>().apply {
                    for (bucket in todo) {
                        try {
                            add(bucket to DataRepository.readPhotosShard(c, bucket))
                        } catch (_: Exception) {
                            // ignore; the bucket remains eligible for a retry
                        }
                    }
                }
            }
            photoPendingShards.removeAll(todo.toSet())
            if (parsed.isEmpty()) return@launch
            var merged: HashMap<String, String>? = null
            for ((bucket, part) in parsed) {
                if (!photoLoadedShards.add(bucket)) continue
                if (merged == null) merged = HashMap(part) else merged.putAll(part)
            }
            val add = merged ?: return@launch
            photos = photos + add
        }
    }

    fun photoUrl(id: String): String {
        if (id.isEmpty()) return ""
        return photos[id] ?: ""
    }

    // ---------- teams ----------
    fun rebuildIndex() {
        teamIndex.clear()
        for (team in snapshot.home_teams ?: emptyList()) {
            val id = if (!(team.team_id ?: "").isEmpty()) team.team_id ?: "" else team.id
            if (id == null) continue
            teamIndex[id] = team
        }
    }

    fun teams(): List<McTeamRef> = snapshot.home_teams ?: emptyList()

    fun teamIdOf(team: McTeamRef): String =
        if (!(team.team_id ?: "").isEmpty()) team.team_id ?: "" else team.id ?: ""

    fun team(id: String): McTeamRef? = teamIndex[id]

    fun homeTeam(): McTeamRef? = team(homeId)

    /** Display name for the chosen home team; falls back to a readable label when none is chosen. */
    fun homeLabel(): String = if (homeId.isEmpty()) t("未选择主队", "No team selected") else displayName(homeId)

    /** Back to the "no home team" state (keeps follows/favourites; user can pick again). */
    fun clearHome() {
        if (homeId.isEmpty()) return
        homeId = ""
        recomputeHome()
        loadNews()
        saveSettings()
        flushSettings()
    }

    fun displayName(id: String): String {
        val team = team(id) ?: return id
        return teamLabel(team)
    }

    fun themePalette(): com.fctools.matchdaysiu.common.McPalette {
        if (theme == "custom") {
            if (customCache == null || customCacheKey != customBg) {
                customCache = tintedPalette(customBg)
                customCacheKey = customBg
            }
            return customCache!!
        }
        if (theme == "wall") {
            if (wallPaletteCache == null) {
                wallPaletteCache = wallPalette(wallAccent, wallSoft, wallHero)
            }
            return wallPaletteCache!!
        }
        if (theme == "dynyou") {
            // Android-exclusive: accent follows the system Material You palette (API 31+).
            val c = ctx
            if (c == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return palette("paper")
            val cacheKey = "dynyou|${System.currentTimeMillis() / 60000}"
            if (customCache == null || customCacheKey != cacheKey) {
                val scheme = androidx.compose.material3.dynamicLightColorScheme(c)
                val accent = "%06X".format(0xFFFFFF and scheme.primary.toArgb())
                val soft = "%06X".format(0xFFFFFF and scheme.primaryContainer.copy(alpha = 0.55f).toArgb())
                customCache = palette("paper").copy(accent = accent, accentSoft = soft, navActive = accent)
                customCacheKey = cacheKey
            }
            return customCache ?: palette("paper")
        }
        return palette(theme)
    }

    fun teamLabel(team: McTeamRef): String {
        if (lang == "en" && !(team.name_en ?: "").isEmpty()) return team.name_en ?: ""
        return team.name ?: ""
    }

    fun logoPath(teamId: String): String = "logos_small/$teamId.png"

    fun competitionName(key: String): String {
        val comp = (snapshot.competitions ?: emptyMap())[key] ?: return key
        return comp.name ?: key
    }

    fun competitionKeys(): List<String> {
        val order = snapshot.league_order ?: emptyList()
        if (order.isNotEmpty()) return order
        return listOf("laliga", "epl", "bundesliga", "seriea", "ligue1", "eng2", "ucl")
    }

    fun standings(key: String): List<McStandingRow> {
        val cacheKey = "$key|$standingsVersion|$lang"
        standingsCache[cacheKey]?.let { return it }
        val rows = computeStandings(key)
        standingsCache[cacheKey] = rows
        return rows
    }

    private fun bumpStandings() {
        standingsVersion += 1
        standingsCache = HashMap()
    }

    private fun computeStandings(key: String): List<McStandingRow> {
        val live = liveStandings[key]
        if (live != null && live.isNotEmpty()) {
            val localized = live.map { localizeRow(it) }
            return if (key == "ucl") rankLeaguePhase(localized) else localized
        }
        val all = snapshot.standings ?: emptyMap()
        val rows = all[key] ?: emptyList()
        return if (key == "ucl") rankLeaguePhase(rows) else rows
    }

    private fun rankLeaguePhase(rows: List<McStandingRow>): List<McStandingRow> {
        val copy = rows.toMutableList()
        copy.sortWith { a, b ->
            var cmp = (b.pts ?: 0).compareTo(a.pts ?: 0)
            if (cmp != 0) return@sortWith cmp
            cmp = (b.gd ?: 0).compareTo(a.gd ?: 0)
            if (cmp != 0) return@sortWith cmp
            cmp = (b.gf ?: 0).compareTo(a.gf ?: 0)
            if (cmp != 0) return@sortWith cmp
            cmp = (b.w ?: 0).compareTo(a.w ?: 0)
            if (cmp != 0) return@sortWith cmp
            cmp = (a.l ?: 0).compareTo(b.l ?: 0)
            if (cmp != 0) return@sortWith cmp
            (a.name ?: "").compareTo(b.name ?: "")
        }
        for (i in copy.indices) {
            copy[i].rank = i + 1
        }
        return copy
    }

    fun leagueOfHome(): String {
        val team = homeTeam() ?: return "laliga"
        return team.league ?: "laliga"
    }

    fun setHome(id: String) {
        homeId = id
        recomputeHome()
        loadNews()
        saveSettings()
    }

    fun recomputeHome() {
        if (homeId.isEmpty()) {
            homeMatches = emptyList()
            return
        }
        val all = baseMatches()
        val list = all.filter { it.home?.id == homeId || it.away?.id == homeId }
            .sortedBy { it.start_utc ?: "" }
        homeMatches = list
    }

    fun baseMatches(): List<McMatch> = if (slimData) monthMatches else (snapshot.matches ?: emptyList())

    fun matches(): List<McMatch> {
        if (!matchDirty) return matchCache
        val base = baseMatches()
        if (liveMatches.isEmpty()) {
            matchCache = base
            matchDirty = false
            return matchCache
        }
        val out = base.map { m ->
            val key = "${m.competition ?: ""}:${m.event_id ?: ""}"
            val patch = liveMatches[key]
            if (patch == null) m else localizeMatch(patch)
        }
        matchCache = out
        matchDirty = false
        return out
    }

    fun homeUpcoming(): McMatch? {
        if (homeId.isEmpty()) return null
        val key = "$homeId|$matchVersion|$liveAtMs|${System.currentTimeMillis() / 60000}"
        if (key == homeUpKey) return homeUpCache
        homeUpKey = key
        val all = matches()
        val now = System.currentTimeMillis()
        var best: McMatch? = null
        var bestMs = 0L
        for (m in all) {
            val mine = m.home?.id == homeId || m.away?.id == homeId
            if (!mine) continue
            val ms = parseIso(m.start_utc) ?: continue
            if (ms + 10_800_000L < now) continue
            if (best == null || ms < bestMs) {
                best = m
                bestMs = ms
            }
        }
        homeUpCache = best
        return best
    }

    /**
     * Focus match for the home page's "next match" card.
     * A match confirmed finished (is_past) within the last 24h stays highlighted with its
     * final score; otherwise the nearest upcoming/live match is used.
     */
    fun homeFocus(): McMatch? {
        if (homeId.isEmpty()) return null
        val all = matches()
        val now = System.currentTimeMillis()
        // A live home match always wins over the 24h-retained finished one.
        for (m in all) {
            if (m.home?.id != homeId && m.away?.id != homeId) continue
            if (matchIsLive(m)) return m
        }
        var recentFinal: McMatch? = null
        var recentMs = 0L
        for (m in all) {
            val mine = m.home?.id == homeId || m.away?.id == homeId
            if (!mine) continue
            if (m.is_past != true) continue
            val ms = parseIso(m.start_utc) ?: continue
            if (ms > now || ms + 24 * 3_600_000L < now) continue
            if (recentFinal == null || ms > recentMs) {
                recentFinal = m
                recentMs = ms
            }
        }
        return recentFinal ?: homeUpcoming()
    }

    fun homeLastResult(): McMatch? {
        if (homeId.isEmpty()) return null
        val key = "$homeId|$matchVersion|$liveAtMs|${System.currentTimeMillis() / 60000}"
        if (key == homeLastKey) return homeLastCache
        homeLastKey = key
        val all = matches()
        val now = System.currentTimeMillis()
        var best: McMatch? = null
        var bestMs = 0L
        for (m in all) {
            val mine = m.home?.id == homeId || m.away?.id == homeId
            if (!mine) continue
            val ms = parseIso(m.start_utc) ?: continue
            if (ms > now) continue
            if ((m.home_score ?: -1) < 0 || (m.away_score ?: -1) < 0) continue
            if (best == null || ms > bestMs) {
                best = m
                bestMs = ms
            }
        }
        homeLastCache = best
        return best
    }

    fun rankOf(comp: String, teamId: String): Int {
        val rows = standings(comp)
        for (row in rows) {
            if ((row.team_id ?: "") == teamId) return row.rank ?: 0
        }
        return 0
    }

    fun invalidateMatches() {
        matchDirty = true
        matchVersion += 1
        homeUpKey = ""
        homeLastKey = ""
    }

    fun liveStaleMs(): Long {
        if (liveAtMs <= 0) return Long.MAX_VALUE
        return System.currentTimeMillis() - liveAtMs
    }

    fun hasFreshLive(): Boolean {
        val ttl = max(5.0, refreshMinutes.toDouble()).roundToInt() * 60000L
        return liveStaleMs() < ttl
    }

    fun matchIsLive(m: McMatch): Boolean = (m.match_status ?: "") == "live"

    fun matchIsFinal(m: McMatch): Boolean {
        if (matchIsLive(m)) return false
        if (m.is_past == true) return true
        val start = parseIso(m.start_utc) ?: return false
        return System.currentTimeMillis() > start + 130 * 60000L
    }

    fun replaceLeaguePatches(league: String, patches: Map<String, McMatch>) {
        val next = LinkedHashMap<String, McMatch>()
        val prefix = "$league:"
        for ((k, v) in liveMatches) {
            if (!k.startsWith(prefix)) next[k] = v
        }
        next.putAll(patches)
        liveMatches = next
        invalidateMatches()
        recomputeHome()
    }

    fun replaceStandings(league: String, rows: List<McStandingRow>) {
        val next = LinkedHashMap<String, List<McStandingRow>>()
        next.putAll(liveStandings)
        if (rows.isNotEmpty()) next[league] = rows
        liveStandings = next
        bumpStandings()
    }

    private fun localizeSide(side: McTeamRef?): McTeamRef? {
        if (side == null) return null
        val id = if (!(side.team_id ?: "").isEmpty()) side.team_id ?: "" else side.id ?: ""
        val ref = team(id) ?: return side
        side.name = ref.name ?: side.name
        side.name_en = ref.name_en ?: side.name_en
        side.abbr = ref.abbr ?: side.abbr
        side.logo_path = ref.logo_path ?: side.logo_path
        return side
    }

    private fun localizeMatch(match: McMatch): McMatch {
        match.home = localizeSide(match.home)
        match.away = localizeSide(match.away)
        return match
    }

    private fun localizeRow(row: McStandingRow): McStandingRow {
        val ref = team(row.team_id ?: "") ?: return row
        row.name = ref.name ?: row.name
        row.name_en = ref.name_en ?: row.name_en
        row.abbr = ref.abbr ?: row.abbr
        row.logo_path = ref.logo_path ?: row.logo_path
        return row
    }

    fun applyLive(matches: Map<String, McMatch>, standings: Map<String, List<McStandingRow>>, news: List<McNewsItem>) {
        val next = LinkedHashMap<String, McMatch>()
        next.putAll(liveMatches)
        for ((k, v) in matches) {
            next[k] = localizeMatch(v)
        }
        liveMatches = next
        val rows = LinkedHashMap<String, List<McStandingRow>>()
        rows.putAll(liveStandings)
        for ((k, list) in standings) {
            rows[k] = list.map { localizeRow(it) }
        }
        liveStandings = rows
        bumpStandings()
        if (news.isNotEmpty()) {
            liveNews = news
            newsItems = news
        }
        invalidateMatches()
        recomputeHome()
    }

    fun nextMatch(): McMatch? {
        val now = Instant.now().toString()
        for (m in homeMatches) {
            if (m.is_past != true && (m.start_utc ?: "") >= now) return m
        }
        return null
    }

    fun lastMatch(): McMatch? {
        for (i in homeMatches.indices.reversed()) {
            if (homeMatches[i].is_past == true) return homeMatches[i]
        }
        return null
    }

    // ---------- static data accessors ----------
    fun squad(teamId: String): McSquadTeam? = dataVersion.let { (squads.teams ?: emptyMap())[teamId] }

    fun club(teamId: String): McClubTeam? = dataVersion.let { (clubs.teams ?: emptyMap())[teamId] }

    fun transferTeam(teamId: String): McTransferTeam? = dataVersion.let { (transfers.teams ?: emptyMap())[teamId] }

    fun marketOf(playerId: String): McMarketPlayer? {
        if (playerId.isEmpty()) return null
        return dataVersion.let { (market.players ?: emptyMap())[playerId] }
    }

    fun playerValue(playerId: String): Double = marketOf(playerId)?.value ?: 0.0

    fun cardOf(playerId: String): McCardEntry? {
        if (playerId.isEmpty()) return null
        return dataVersion.let { cardIndex[playerId] }
    }

    fun playerName(id: String, fallback: String): String =
        NameCatalog.playerNameFrom(id, fallback, customNames, names, zhNames, lang == "zh")

    fun playerShort(id: String, fallback: String): String =
        NameCatalog.playerShortFrom(id, fallback, customNames, names, zhNames, lang == "zh")

    fun coachName(id: String, fallback: String): String =
        NameCatalog.coachNameFrom(id, fallback, zhNames, lang == "zh")

    fun clubName(raw: String): String = NameCatalog.clubNameFrom(raw, zhNames, lang == "zh")

    fun canonicalName(text: String): String =
        NameCatalog.canonicalNameFrom(text, customNames, names, zhNames, lang == "zh")

    fun setCustomPlayerName(id: String, fallback: String, display: String) {
        val clean = NameCatalog.cleanCustomDisplay(display)
        if (clean.isEmpty()) return
        customNames = NameCatalog.putCustomName(customNames, id, fallback, clean, System.currentTimeMillis())
        saveCustomNames()
    }

    fun clearCustomPlayerName(id: String, fallback: String) {
        customNames = NameCatalog.removeCustomName(customNames, id, fallback)
        saveCustomNames()
    }

    fun clearAllCustomNames() {
        customNames = McCustomNameOverrides()
        saveCustomNames()
    }

    fun customNameList(): List<McCustomNameView> = NameCatalog.listCustomNames(customNames)

    fun customNameFor(id: String, fallback: String): String =
        NameCatalog.customNameFor(customNames, id, fallback)

    // ---------- explore ----------
    fun isFavPlayer(id: String): Boolean = id.isNotEmpty() && favPlayers.contains(id)

    fun toggleFavPlayer(id: String) {
        if (id.isEmpty()) return
        val list = favPlayers.toMutableList()
        val at = list.indexOf(id)
        if (at >= 0) list.removeAt(at) else list.add(id)
        favPlayers = list
        if (at < 0) celebration++
        saveSettings()
    }

    fun isFavCoach(id: String): Boolean = id.isNotEmpty() && favCoaches.contains(id)

    fun toggleFavCoach(id: String) {
        if (id.isEmpty()) return
        val list = favCoaches.toMutableList()
        val at = list.indexOf(id)
        if (at >= 0) list.removeAt(at) else list.add(id)
        favCoaches = list
        if (at < 0) celebration++
        saveSettings()
    }

    fun clubFollowed(id: String): Boolean = id.isNotEmpty() && (id == homeId || followIds.contains(id))

    fun toggleClubFollow(id: String) {
        if (id.isEmpty() || id == homeId) return
        val wasFollowing = clubFollowed(id)
        followToggle(id)
        if (!wasFollowing && clubFollowed(id)) celebration++
    }

    fun pushRecent(kind: String, id: String) {
        if (kind.isEmpty() || id.isEmpty()) return
        val key = "$kind:$id"
        val list = ArrayList<String>()
        list.add(key)
        for (item in recentViews) {
            if (list.size >= 12) break
            if (item != key) list.add(item)
        }
        recentViews = list
        saveSettings()
    }

    fun recentItems(): List<McExploreRecent> {
        val out = ArrayList<McExploreRecent>()
        for (key in recentViews) {
            val at = key.indexOf(':')
            if (at <= 0 || at >= key.length - 1) continue
            out.add(McExploreRecent(key.substring(0, at), key.substring(at + 1)))
        }
        return out
    }

    fun clearPendingExplore() {
        pendingExploreKind = ""
        pendingExploreId = ""
    }

    fun addSearchHistory(raw: String) {
        val term = raw.trim()
        if (term.isEmpty()) return
        val list = ArrayList<String>()
        list.add(term)
        for (item in searchHistory) {
            if (list.size >= 8) break
            if (!item.equals(term, ignoreCase = true)) list.add(item)
        }
        searchHistory = list
        saveSettings()
    }

    fun clearSearchHistory() {
        searchHistory = emptyList()
        saveSettings()
    }

    fun explorePlayers(): List<McExplorePlayer> {
        ensureExplore()
        return explorePlayerList
    }

    fun exploreCoaches(): List<McExploreCoach> {
        ensureExplore()
        return exploreCoachList
    }

    fun exploreClubs(): List<McExploreClub> {
        ensureExplore()
        return exploreClubList
    }

    private fun explorePositionGroup(raw: String): String {
        val value = raw.lowercase()
        if (value.contains("goalkeeper") || value == "g") return "gk"
        if (value.contains("midfield")) return "mf"
        if (value.contains("back") || value.contains("defender") || value.contains("sweeper")) return "df"
        if (value.contains("forward") || value.contains("winger") || value.contains("striker") ||
            value.contains("attacker")
        ) return "fw"
        return ""
    }

    private fun ensureExplore() {
        val key = "$dataVersion|$lang|$customNames"
        if (key == exploreCacheKey) return
        exploreCacheKey = key
        val isZh = lang == "zh"
        val clubIdByName = HashMap<String, String>()
        val marketClubs = market.clubs ?: emptyMap()
        for ((id, mc) in marketClubs) {
            val name = mc.name ?: ""
            if (name.isNotEmpty()) clubIdByName[NameCatalog.nameKey(name)] = id
        }
        val clubTeams = clubs.teams ?: emptyMap()
        for ((id, clubTeam) in clubTeams) {
            val profile = clubTeam.profile ?: McClubProfile()
            val names = listOf(profile.name ?: "", profile.official_name ?: "", profile.short_name ?: "")
            for (name in names) {
                if (name.isNotEmpty()) clubIdByName[NameCatalog.nameKey(name)] = id
            }
        }
        val squadsTeams = squads.teams ?: emptyMap()
        val starterById = HashMap<String, McPlayer>()
        val starterTeam = HashMap<String, String>()
        for ((teamId, team) in squadsTeams) {
            for (player in team.common_starters ?: emptyList()) {
                val pid = player.id ?: ""
                if (pid.isNotEmpty() && !starterById.containsKey(pid)) {
                    starterById[pid] = player
                    starterTeam[pid] = teamId
                }
            }
        }
        val clubDtos = ArrayList<McExploreClub>()
        val clubById = HashMap<String, McExploreClub>()
        for ((id, clubTeam) in clubTeams) {
            val profile = clubTeam.profile ?: McClubProfile()
            val ref = team(id)
            val mc = marketClubs[id]
            val marketName = mc?.name ?: ""
            val raw = (profile.name ?: "").let { if (it.isNotEmpty()) it else marketName }
            val display = if (ref != null) teamLabel(ref)
            else NameCatalog.clubNameFrom(clubTeam.name ?: raw, zhNames, isZh)
            val dto = McExploreClub(
                id = id,
                name = display,
                rawName = raw,
                officialName = profile.official_name ?: raw,
                league = ref?.league ?: squadsTeams[id]?.league ?: "",
                city = profile.city ?: "",
                country = profile.country ?: "",
                stadium = profile.stadium ?: "",
                marketValue = profile.market_value ?: 0.0,
                avgAge = profile.squad?.averageAge ?: 0.0,
                squadSize = profile.squad?.size ?: 0,
                logo = logoPath(id),
            )
            clubDtos.add(dto)
            clubById[id] = dto
        }
        clubDtos.sortByDescending { it.marketValue }
        val marketPlayers = market.players ?: emptyMap()
        val playerDtos = ArrayList<McExplorePlayer>()
        for ((pid, mp) in marketPlayers) {
            val sp = starterById[pid]
            val marketName = mp.tm_name ?: ""
            val raw = if (marketName.isNotEmpty()) marketName else (sp?.name ?: pid)
            val clubRaw = mp.tm_club ?: ""
            var clubId = clubIdByName[NameCatalog.nameKey(clubRaw)] ?: ""
            if (clubId.isEmpty()) clubId = starterTeam[pid] ?: ""
            val clubDto = clubById[clubId]
            val clubDisplay = clubDto?.name ?: NameCatalog.clubNameFrom(clubRaw, zhNames, isZh)
            val display = playerName(pid, raw)
            val enName = NameCatalog.playerNameFrom(pid, raw, noCustomNames, names, zhNames, false)
            val zhName = NameCatalog.playerNameFrom(pid, raw, noCustomNames, names, zhNames, true)
            val subName = if (isZh) {
                if (enName != display) enName else ""
            } else {
                if (zhName != display) zhName else ""
            }
            val marketPos = mp.tm_position ?: ""
            val position = if (marketPos.isNotEmpty()) marketPos else (sp?.position_name ?: sp?.slot_name ?: "")
            val ref = if (clubId.isNotEmpty()) team(clubId) else null
            playerDtos.add(
                McExplorePlayer(
                    id = pid,
                    rawName = raw,
                    name = display,
                    subName = subName,
                    clubId = clubId,
                    clubName = clubDisplay,
                    league = ref?.league ?: squadsTeams[clubId]?.league ?: "",
                    position = position,
                    positionGroup = explorePositionGroup(position),
                    value = mp.value ?: 0.0,
                    image = mp.image ?: "",
                    photoId = sp?.photo_id ?: "",
                    hasSeason = sp != null,
                    jersey = sp?.jersey ?: "",
                    age = sp?.age ?: 0,
                    foot = sp?.foot ?: "",
                    appearances = sp?.appearances ?: 0,
                    goals = sp?.goals ?: 0,
                    assists = sp?.assists ?: 0,
                    starts = sp?.starts ?: 0,
                    slotName = sp?.slot_name ?: "",
                )
            )
        }
        playerDtos.sortByDescending { it.value }
        val coachDtos = ArrayList<McExploreCoach>()
        val seenCoaches = HashSet<String>()
        for ((cid, clubTeam) in clubTeams) {
            val profile = clubTeam.profile ?: McClubProfile()
            val coach = profile.coach ?: continue
            val coachId = coach.id ?: ""
            val raw = coach.name ?: ""
            if (coachId.isEmpty() || raw.isEmpty() || seenCoaches.contains(coachId)) continue
            seenCoaches.add(coachId)
            val display = coachName(coachId, raw)
            val zhCoach = NameCatalog.coachNameFrom(coachId, raw, zhNames, true)
            val subName = if (isZh) {
                if (raw != display) raw else ""
            } else {
                if (zhCoach != display) zhCoach else ""
            }
            val clubDto = clubById[cid]
            val ref = team(cid)
            coachDtos.add(
                McExploreCoach(
                    id = coachId,
                    rawName = raw,
                    name = display,
                    subName = subName,
                    clubId = cid,
                    clubName = clubDto?.name ?: displayName(cid),
                    league = ref?.league ?: squadsTeams[cid]?.league ?: "",
                    since = coach.since ?: "",
                    clubValue = profile.market_value ?: 0.0,
                )
            )
        }
        coachDtos.sortWith(compareByDescending<McExploreCoach> { it.clubValue }.thenBy { it.name })
        exploreClubList = clubDtos
        explorePlayerList = playerDtos
        exploreCoachList = coachDtos
    }

    private fun loadCustomNames() {
        val p = prefs ?: return
        customNames = NameCatalog.parseCustomNames(p.getString("customNameOverrides", "") ?: "")
    }

    private fun saveCustomNames() {
        val p = prefs ?: return
        p.edit().putString("customNameOverrides", DataRepository.gson.toJson(customNames)).apply()
    }

    // ---------- imported live-stream links ----------
    private fun loadStreamLinks() {
        val p = prefs ?: return
        val raw = p.getString("streamLinks", "") ?: ""
        streamLinks = try {
            if (raw.isEmpty()) emptyMap()
            else DataRepository.gson.fromJson<Map<String, McStreamLink>>(raw, object : TypeToken<Map<String, McStreamLink>>() {}.type) ?: emptyMap()
        } catch (e: Exception) {
            emptyMap()
        }
    }

    private fun saveStreamLinks() {
        try {
            prefs?.edit()?.putString("streamLinks", DataRepository.gson.toJson(streamLinks))?.apply()
        } catch (_: Exception) {
        }
    }

    fun streamOf(matchId: String): McStreamLink? = streamLinks[matchId]

    fun setStream(matchId: String, url: String, title: String) {
        if (matchId.isEmpty() || url.isEmpty()) return
        val next = LinkedHashMap(streamLinks)
        next[matchId] = McStreamLink(url = url, title = title, addedAt = System.currentTimeMillis())
        streamLinks = next
        saveStreamLinks()
    }

    fun removeStream(matchId: String) {
        if (!streamLinks.containsKey(matchId)) return
        val next = LinkedHashMap(streamLinks)
        next.remove(matchId)
        streamLinks = next
        saveStreamLinks()
    }

    fun playStream(url: String, title: String) {
        if (url.isEmpty()) return
        playingStreamTitle = title
        playingStreamUrl = url
    }

    fun stopStream() {
        playingStreamUrl = ""
        playingStreamTitle = ""
    }

    fun teamStats(teamId: String): McTeamStats? = dataVersion.let { (stats.teams ?: emptyMap())[teamId] }

    fun loadNews() {
        val block: McTeamNews? = (newsFile.teams ?: emptyMap())[homeId]
        newsItems = block?.items ?: emptyList()
    }

    fun isRead(id: String): Boolean = readNews.contains(id)

    fun markRead(id: String) {
        if (isRead(id)) return
        readNews = readNews + id
        saveSettings()
    }

    fun unreadCount(): Int {
        var count = 0
        for (item in newsItems) {
            val id = item.id ?: "0"
            if (!isRead(id)) count += 1
        }
        return count
    }

    // ---------- settings ----------
    private fun asStr(v: Any?, fallback: String): String {
        if (v == null) return fallback
        if (v is String) return v
        if (v is Double && v == Math.floor(v) && !v.isInfinite()) return v.toLong().toString()
        return v.toString()
    }

    private fun asNum(v: Any?, fallback: Double): Double {
        if (v == null) return fallback
        return when (v) {
            is Number -> v.toDouble()
            is Boolean -> Double.NaN
            is String -> v.toDoubleOrNull() ?: Double.NaN
            else -> Double.NaN
        }
    }

    private fun asBool(v: Any?, fallback: Boolean): Boolean {
        if (v == null) return fallback
        if (v is Boolean) return v
        val s = if (v is Double && v == Math.floor(v) && !v.isInfinite()) v.toLong().toString() else v.toString()
        return s == "true"
    }

    private fun splitList(raw: String): List<String> = if (raw.isEmpty()) emptyList() else raw.split("|")

    @Suppress("UNCHECKED_CAST")
    fun loadSettings() {
        val p = prefs ?: return
        val text = p.getString("settings", "{}") ?: "{}"
        if (text.isNotEmpty()) {
            try {
                val map = DataRepository.gson.fromJson(text, Map::class.java) as Map<String, Any?>
                lang = asStr(map["lang"], "zh")
                homeId = asStr(map["homeId"], "")
                theme = asStr(map["theme"], "paper")
                customBg = asStr(map["customBg"], "#EEF3E8")
                if (theme == "wall" && bgUri.isNotEmpty()) {
                    refreshWallAccent(bgUri)
                }
                frosted = asBool(map["frosted"], true)
                val glassLevel = asNum(map["glass"], 2.0)
                glass = if (glassLevel.isNaN()) 2 else min(3, max(0, glassLevel.roundToInt()))
                val strength = asNum(map["glassStrength"], 62.0)
                glassStrength = if (strength.isNaN()) 62 else min(100, max(0, strength.roundToInt()))
                val cardAlpha = asNum(map["cardOpacity"], 100.0)
                cardOpacity = if (cardAlpha.isNaN()) 100 else min(100, max(50, cardAlpha.roundToInt()))
                effectMode = asStr(map["effectMode"], "synthetic")
                val imLevel = asNum(map["imStyle"], 1.0)
                imStyle = if (imLevel.isNaN()) 1 else min(4, max(0, imLevel.roundToInt()))
                dockStyle = asStr(map["dockStyle"], "float")
                dockModules = sanitizeDock(splitList(asStr(map["dockModules"], "")))
                dockMode = when (asStr(map["dockMode"], "smart")) {
                    "orb", "dock" -> asStr(map["dockMode"], "smart")
                    else -> "smart"
                }
                navMode = when (asStr(map["navMode"], "auto")) {
                    "dock", "rail" -> asStr(map["navMode"], "auto")
                    else -> "auto"
                }
                homeCards = splitList(asStr(map["homeCards"], ""))
                bgVeilStrength = asNum(map["bgVeil"], 62.0).let { if (it.isNaN()) 62 else it.roundToInt() }
                glow = asBool(map["glow"], false)
                nickname = asStr(map["nickname"], "")
                avatarUri = asStr(map["avatar"], "")
                avatarPreset = asStr(map["avatarPreset"], "")
                quickHidden = splitList(asStr(map["quickHide"], ""))
                followIds = splitList(asStr(map["follow"], ""))
                favMatches = splitList(asStr(map["favMatches"], ""))
                favNews = splitList(asStr(map["favNews"], ""))
                favPlayers = splitList(asStr(map["favPlayers"], ""))
                favCoaches = splitList(asStr(map["favCoaches"], ""))
                recentViews = splitList(asStr(map["recentViews"], ""))
                searchHistory = splitList(asStr(map["searchHistory"], "")).take(8)
                notifyMatch = asBool(map["notifyMatch"], true)
                notifyScore = asBool(map["notifyScore"], true)
                notifyNews = asBool(map["notifyNews"], false)
                notifyLiveView = asBool(map["notifyLiveView"], true)
                quietStart = asNum(map["quietStart"], 23.0).let { if (it.isNaN()) 23 else it.roundToInt() }
                quietEnd = asNum(map["quietEnd"], 7.0).let { if (it.isNaN()) 7 else it.roundToInt() }
                autoTheme = asBool(map["autoTheme"], false)
                netRefresh = asBool(map["netRefresh"], true)
                refreshMinutes = asNum(map["refreshMinutes"], 10.0).let { if (it.isNaN()) 10 else it.roundToInt() }
                proxy = asStr(map["proxy"], "")
                provider = asStr(map["provider"], "espn")
                mirror = asStr(map["mirror"], "")
                fdToken = asStr(map["fdToken"], "")
                tsdbKey = asStr(map["tsdbKey"], "123")
                readNews = splitList(asStr(map["readNews"], ""))
                val scale = asNum(map["fontScale"], 1.0)
                fontScale = if (scale.isNaN()) 1f else (min(1.2, max(0.9, (scale * 10).roundToInt() / 10.0))).toFloat()
            } catch (e: Exception) {
                readNews = emptyList()
            }
        }
        settingsLoaded = true
    }

    fun saveSettings() {
        if (!settingsLoaded) return
        handler.removeCallbacks(saveRunnable)
        handler.postDelayed(saveRunnable, 280)
    }

    private val saveRunnable = Runnable { writeSettingsNow() }

    fun flushSettings() {
        if (!settingsLoaded) return
        handler.removeCallbacks(saveRunnable)
        writeSettingsNow()
    }

    private fun writeSettingsNow() {
        val p = prefs ?: return
        val map = LinkedHashMap<String, Any>()
        map["lang"] = lang
        map["homeId"] = homeId
        map["theme"] = theme
        map["customBg"] = customBg
        map["frosted"] = frosted
        map["glass"] = glass
        map["glassStrength"] = glassStrength
        map["cardOpacity"] = cardOpacity
        map["effectMode"] = effectMode
        map["imStyle"] = imStyle
        map["dockStyle"] = dockStyle
        map["dockModules"] = dockModules.joinToString("|")
        map["dockMode"] = dockMode
        map["navMode"] = navMode
        map["homeCards"] = homeCards.joinToString("|")
        map["bgVeil"] = "$bgVeilStrength"
        map["glow"] = if (glow) "1" else "0"
        map["nickname"] = nickname
        map["avatar"] = avatarUri
        map["avatarPreset"] = avatarPreset
        map["quickHide"] = quickHidden.joinToString("|")
        map["follow"] = followIds.joinToString("|")
        map["favMatches"] = favMatches.joinToString("|")
        map["favNews"] = favNews.joinToString("|")
        map["favPlayers"] = favPlayers.joinToString("|")
        map["favCoaches"] = favCoaches.joinToString("|")
        map["recentViews"] = recentViews.joinToString("|")
        map["searchHistory"] = searchHistory.joinToString("|")
        map["notifyMatch"] = notifyMatch
        map["notifyScore"] = notifyScore
        map["notifyNews"] = notifyNews
        map["notifyLiveView"] = notifyLiveView
        map["quietStart"] = quietStart
        map["quietEnd"] = quietEnd
        map["autoTheme"] = autoTheme
        map["netRefresh"] = netRefresh
        map["refreshMinutes"] = refreshMinutes
        map["proxy"] = proxy
        map["provider"] = provider
        map["mirror"] = mirror
        map["fdToken"] = fdToken
        map["tsdbKey"] = tsdbKey
        map["readNews"] = readNews.joinToString("|")
        map["fontScale"] = "$fontScale"
        p.edit().putString("settings", DataRepository.gson.toJson(map)).apply()
    }

    fun applyFontScale(scale: Float) {
        val value = if (scale.isNaN()) 1f else min(1.2f, max(0.9f, (scale * 10).roundToInt() / 10f))
        fontScale = value
        saveSettings()
    }

    fun cardOpacityFactor(): Double {
        val value = if (cardOpacity.toDouble().isNaN()) 100.0 else cardOpacity.toDouble()
        return min(100.0, max(50.0, value)) / 100.0
    }

    fun surface(): String {
        val pal = palette(theme)
        val factor = cardOpacityFactor()
        if (!frosted || glass <= 0) {
            return if (factor >= 0.999) pal.card else withAlpha(pal.card, factor)
        }
        val alpha = (0.82 - strengthRatio() * 0.44) * factor
        return withAlpha(pal.card, alpha)
    }

    fun surfaceSoft(): String {
        val pal = palette(theme)
        val factor = cardOpacityFactor()
        if (!frosted || glass <= 0) {
            return if (factor >= 0.999) pal.cardSoft else withAlpha(pal.cardSoft, factor)
        }
        val alpha = (0.78 - strengthRatio() * 0.46) * factor
        return withAlpha(pal.cardSoft, alpha)
    }

    fun surfaceStrong(): String {
        val pal = palette(theme)
        val alpha = 0.62 + 0.36 * cardOpacityFactor()
        return withAlpha(pal.card, alpha)
    }

    fun edgeColor(): String = withAlpha("#FFFFFF", if (frosted) 0.3 else 0.08)

    fun bgVeil(): Double {
        if (!frosted || glass <= 0) return 0.0
        return if (bgUri.isNotEmpty()) bgVeilStrength / 100.0 * 0.62 else strengthRatio() * 0.42
    }

    fun displayNickname(): String {
        if (nickname.isNotEmpty()) return nickname
        return "${displayName(homeId)}${if (lang == "zh") "球迷" else " fan"}"
    }

    fun strengthRatio(): Double = glassStrength / 100.0

    fun effectRadius(): Int {
        if (!frosted || glass <= 0) return 0
        return (2 + strengthRatio() * 10).roundToInt()
    }

    // ---------- follows / favorites ----------
    fun followList(): List<String> {
        val out = ArrayList<String>()
        if (homeId.isNotEmpty()) out.add(homeId)
        for (id in followIds) {
            if (id.isNotEmpty() && !out.contains(id)) out.add(id)
        }
        return out
    }

    fun followToggle(id: String) {
        if (id == homeId) return
        val list = followList().toMutableList()
        val at = list.indexOf(id)
        if (at >= 0) list.removeAt(at) else list.add(id)
        followIds = list.filter { it != homeId }
        saveSettings()
    }

    fun favMatchIds(): List<String> = favMatches.toList()

    fun favMatchToggle(id: String) {
        if (id.isEmpty()) return
        val list = favMatches.toMutableList()
        val at = list.indexOf(id)
        if (at >= 0) list.removeAt(at) else list.add(id)
        favMatches = list
        saveSettings()
    }

    fun favNewsIds(): List<String> = favNews.toList()

    fun favNewsToggle(id: String) {
        if (id.isEmpty()) return
        val list = favNews.toMutableList()
        val at = list.indexOf(id)
        if (at >= 0) list.removeAt(at) else list.add(id)
        favNews = list
        saveSettings()
    }

    fun matchById(id: String): McMatch? {
        for (m in matches()) {
            if ((m.id ?: "") == id || (m.event_id ?: "") == id) return m
        }
        return null
    }

    fun newsById(id: String): McNewsItem? {
        for (i in newsItems.indices) {
            val item = newsItems[i]
            if ((item.id ?: "$i") == id) return item
        }
        return null
    }

    // ---------- home cards ----------
    fun homeCardList(): List<String> {
        val picked = ArrayList<String>()
        for (key in homeCards) {
            if (HOME_CARDS.contains(key) && !picked.contains(key)) picked.add(key)
        }
        if (picked.isEmpty()) return HOME_CARDS.toList()
        return picked
    }

    fun homeCardHas(key: String): Boolean = homeCardList().contains(key)

    fun homeCardToggle(key: String, on: Boolean) {
        val list = homeCardList().toMutableList()
        val at = list.indexOf(key)
        if (on && at < 0) {
            list.add(key)
        } else if (!on && at >= 0) {
            if (list.size <= 1) return
            list.removeAt(at)
        } else {
            return
        }
        homeCards = list
        saveSettings()
    }

    fun homeCardMove(from: Int, to: Int) {
        val list = homeCardList().toMutableList()
        if (from < 0 || from >= list.size || to < 0 || to >= list.size || from == to) return
        val moved = list.removeAt(from)
        list.add(to, moved)
        homeCards = list
        saveSettings()
    }

    fun homeCardReset() {
        homeCards = HOME_CARDS.toList()
        saveSettings()
    }

    fun quickKeys(): List<String> = listOf("explore", "fixtures", "standings", "squad", "teamdata", "club", "news", "settings")

    fun quickVisible(): List<String> = quickKeys().filter { !quickHidden.contains(it) }

    fun quickHiddenKeys(): List<String> = quickKeys().filter { quickHidden.contains(it) }

    fun quickToggle(key: String) {
        val list = quickHidden.toMutableList()
        val at = list.indexOf(key)
        if (at >= 0) list.removeAt(at) else list.add(key)
        quickHidden = list
        saveSettings()
    }

    // ---------- dock ----------
    private fun sanitizeDock(raw: List<String>): List<String> {
        val out = ArrayList<String>()
        for (key in raw) {
            if (key == "home" || key == "settings" || !MODULES.contains(key) || out.contains(key)) continue
            out.add(key)
            if (out.size >= DOCK_MAX - 2) break
        }
        return out
    }

    fun dockList(): List<String> {
        val extras = ArrayList<String>()
        for (key in dockModules) {
            if (key != "home" && key != "settings" && MODULES.contains(key) && !extras.contains(key)) extras.add(key)
        }
        if (extras.isEmpty()) {
            extras.add("fixtures")
            extras.add("standings")
            extras.add("squad")
        }
        val picked = ArrayList<String>()
        picked.add("home")
        val slots = DOCK_MAX - 2
        var i = 0
        while (i < extras.size && picked.size - 1 < slots) {
            picked.add(extras[i])
            i += 1
        }
        picked.add("settings")
        return picked
    }

    fun dockHas(key: String): Boolean = dockList().contains(key)

    fun dockToggle(key: String): Boolean {
        val list = dockList().toMutableList()
        val at = list.indexOf(key)
        if (at >= 0) {
            if (key == "settings" || key == "home") return false
            if (list.size <= DOCK_MIN) return false
            list.removeAt(at)
        } else {
            if (list.size >= DOCK_MAX) return false
            list.add(key)
        }
        dockModules = list
        if (!list.contains(module)) module = "home"
        saveSettings()
        return true
    }

    fun dockCanAdd(): Boolean = dockList().size < DOCK_MAX

    fun dockCanRemove(): Boolean = dockList().size > DOCK_MIN

    fun dockMove(from: Int, to: Int) {
        val list = dockList().toMutableList()
        if (from < 1 || to < 1 || from >= list.size || to >= list.size || from == to) return
        val item = list.removeAt(from)
        list.add(to, item)
        dockModules = list
        saveSettings()
    }

    // ---------- cache ----------
    private fun fileSize(path: String): Long {
        return try {
            val f = File(path)
            if (f.exists()) f.length() else 0L
        } catch (e: Exception) {
            0L
        }
    }

    fun cacheEntries(): List<McCacheEntry> {
        val c = ctx ?: return emptyList()
        val dir = c.filesDir
        val out = ArrayList<McCacheEntry>()
        out.add(McCacheEntry("live", "联网缓存 live.json", fileSize("$dir/live.json")))
        out.add(McCacheEntry("background", "自定义背景图", fileSize("$dir/background.img")))
        out.add(McCacheEntry("export", "导出文件 .ics", fileSize("$dir/export.ics")))
        out.add(McCacheEntry("photos", "球员照片内存缓存", photosSizeEstimate()))
        return out
    }

    private fun photosSizeEstimate(): Long {
        var bytes = 0L
        for (v in photos.values) bytes += v.length
        return bytes
    }

    fun cacheTotal(): Long = cacheEntries().sumOf { it.size }

    fun clearCache(kind: String) {
        val c = ctx ?: return
        val dir = c.filesDir
        if (kind == "live" || kind == "all") {
            try {
                File("$dir/live.json").delete()
            } catch (e: Exception) {
            }
            liveAt = ""
            liveAtMs = 0L
            liveNote = ""
            liveMatches = emptyMap()
            liveStandings = emptyMap()
            bumpStandings()
            invalidateMatches()
            recomputeHome()
        }
        if (kind == "export" || kind == "all") {
            try {
                File("$dir/export.ics").delete()
            } catch (e: Exception) {
            }
        }
        if (kind == "photos" || kind == "all") {
            photos = emptyMap()
        }
        if (kind == "background" || kind == "all") {
            try {
                File("$dir/background.img").delete()
            } catch (e: Exception) {
            }
            bgUri = ""
        }
    }

    fun resetAppearance() {
        theme = "paper"
        autoTheme = false
        customBg = "#EEF3E8"
        frosted = true
        glass = 2
        glassStrength = 62
        cardOpacity = 100
        effectMode = "synthetic"
        imStyle = 1
        bgVeilStrength = 62
        glow = false
        dockStyle = "float"
        dockModules = emptyList()
        dockCollapsed = false
        dockMode = "smart"
        navMode = "auto"
        homeCards = emptyList()
        quickHidden = emptyList()
        fontScale = 1f
        clearCache("background")
        refreshWallAccent("")
        saveSettings()
    }

    fun resetAllSettings() {
        resetAppearance()
        lang = "zh"
        netRefresh = true
        refreshMinutes = 10
        provider = "espn"
        mirror = ""
        notifyMatch = true
        notifyScore = true
        notifyNews = false
        notifyLiveView = true
        quietStart = 23
        quietEnd = 7
        readNews = emptyList()
        followIds = emptyList()
        favMatches = emptyList()
        favNews = emptyList()
        favPlayers = emptyList()
        favCoaches = emptyList()
        recentViews = emptyList()
        searchHistory = emptyList()
        exploreTab = "all"
        exploreQuery = ""
        exploreAppliedQuery = ""
        explorePosFilter = ""
        exploreSubPosFilter = ""
        exploreLeagueFilter = ""
        explorePlayerSort = "value"
        exploreVisibleCount = 30
        exploreScrollIndex = 0
        exploreScrollOffset = 0
        celebration = 0
        nickname = ""
        avatarUri = ""
        avatarPreset = ""
        homeId = ""
        clearCache("live")
        recomputeHome()
        loadNews()
        flushSettings()
    }

    fun clearAllData() {
        resetAllSettings()
        clearCache("all")
        streamLinks = emptyMap()
        saveStreamLinks()
        pendingStreamUrl = ""
        pendingStreamTitle = ""
        stopStream()
        clearPendingExplore()
        liveNews = emptyList()
        loadNews()
        flushSettings()
    }

    fun setBackground(uri: String) {
        bgUri = uri
        if (theme == "wall") refreshWallAccent(uri)
    }

    fun refreshWallAccent(uri: String) {
        val generation = ++wallAccentGeneration
        if (uri.isEmpty()) {
            applyWallAccent("#0A59F7")
            return
        }
        val path = uri.replace("file://", "")
        scope.launch {
            val accent = withContext(Dispatchers.IO) {
                try {
                    val bounds = BitmapFactory.Options()
                    bounds.inJustDecodeBounds = true
                    BitmapFactory.decodeFile(path, bounds)
                    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
                    var sample = 1
                    while (bounds.outWidth / (sample * 2) >= 24 && bounds.outHeight / (sample * 2) >= 24) sample *= 2
                    val opts = BitmapFactory.Options()
                    opts.inSampleSize = sample
                    val bmp = BitmapFactory.decodeFile(path, opts) ?: return@withContext null
                    val w = bmp.width
                    val h = bmp.height
                    if (w <= 0 || h <= 0) {
                        bmp.recycle()
                        return@withContext null
                    }
                    // Average over a 24x24 grid of sampled pixels (no full-size copy needed).
                    var r = 0.0
                    var g = 0.0
                    var b = 0.0
                    var count = 0
                    val stepX = max(1, w / 24)
                    val stepY = max(1, h / 24)
                    var y = 0
                    while (y < h) {
                        var x = 0
                        while (x < w) {
                            val px = bmp.getPixel(x, y)
                            r += (px shr 16) and 0xFF
                            g += (px shr 8) and 0xFF
                            b += px and 0xFF
                            count += 1
                            x += stepX
                        }
                        y += stepY
                    }
                    bmp.recycle()
                    if (count == 0) return@withContext null
                    prettyAccent(r / count, g / count, b / count)
                } catch (_: Exception) {
                    // sampling failed; keep current accent
                    null
                }
            }
            // Ignore a late sample if the user picked another wallpaper meanwhile.
            if (generation == wallAccentGeneration && accent != null) applyWallAccent(accent)
        }
    }

    private fun applyWallAccent(accent: String) {
        wallPaletteCache = null
        wallAccent = accent
        wallSoft = mixToward(accent, "#FFFFFF", 0.88)
        wallHero = mixToward(accent, "#000000", 0.72)
        setWallpaperAccent(accent)
    }

    private fun prettyAccent(r0: Double, g0: Double, b0: Double): String {
        var r = r0.roundToInt()
        var g = g0.roundToInt()
        var b = b0.roundToInt()
        val mx = max(r, max(g, b))
        val mn = min(r, min(g, b))
        var sat = if (mx == 0) 0.0 else (mx - mn).toDouble() / mx
        if (sat < 0.28) sat = 0.28
        val lum = (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255.0
        val scale = if (lum > 0.62) 0.62 / lum else if (lum < 0.34) 0.34 / max(0.05, lum) else 1.0
        val gray = (r + g + b) / 3.0
        r = min(255.0, max(0.0, gray + (r - gray) * 1.35) * scale).roundToInt()
        g = min(255.0, max(0.0, gray + (g - gray) * 1.35) * scale).roundToInt()
        b = min(255.0, max(0.0, gray + (b - gray) * 1.35) * scale).roundToInt()
        fun two(v: Int) = v.coerceIn(0, 255).toString(16).padStart(2, '0')
        return "#${two(r)}${two(g)}${two(b)}"
    }

    // ---------- dock scroll collapse ----------
    /** True when navigation should use the left rail (side bar). */
    fun useRail(): Boolean = when (navMode) {
        "rail" -> true
        "dock" -> false
        else -> layout != "compact"
    }

    /** Tap on the orb in smart mode: bring the dock back and keep it open. */
    fun restoreDock() {
        handler.removeCallbacks(uncollapse)
        holdDockOpen()
    }

    // Mirror harmony v0.1.3: a short guard window after dock taps / module switches / orb restore
    // stops a still-settling scroll from collapsing the dock again (the "orb flash" bug).
    private var dockGuardUntil: Long = 0L

    fun guardDock() {
        dockGuardUntil = System.currentTimeMillis() + 500
    }

    fun holdDockOpen() {
        dockCollapsed = false
        guardDock()
    }

    fun noteScrollStart() {
        if (dockMode != "smart") return
        if (System.currentTimeMillis() < dockGuardUntil) return
        handler.removeCallbacks(uncollapse)
        if (!dockCollapsed) dockCollapsed = true
    }

    fun noteScrollStop() {
        if (dockMode != "smart") return
        handler.removeCallbacks(uncollapse)
        handler.postDelayed(uncollapse, 650)
    }

    fun blobSecond(): String = blobSecond(theme, wallAccent)

    fun blobThird(): String = blobThird(theme)

    fun shapeValue(): String = ""

    // ---------- background save helper used by profile/settings pickers ----------
    fun saveBackgroundFromStream(stream: java.io.InputStream): Boolean {
        val c = ctx ?: return false
        return try {
            val target = File(c.filesDir, "background.img")
            stream.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
            setBackground(target.absolutePath)
            true
        } catch (e: Exception) {
            false
        }
    }
}
