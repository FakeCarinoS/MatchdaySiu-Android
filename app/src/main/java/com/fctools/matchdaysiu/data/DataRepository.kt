package com.fctools.matchdaysiu.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken

/**
 * Reads the bundled season data (same files as harmony-app rawfile) from Android assets.
 * All functions are synchronous and must be called off the main thread.
 */
object DataRepository {
    val gson: Gson = Gson()

    private val mapMatchType = object : TypeToken<Map<String, McMatch>>() {}.type
    private val mapStandingListType = object : TypeToken<Map<String, List<McStandingRow>>>() {}.type
    private val mapCompType = object : TypeToken<Map<String, McCompetition>>() {}.type
    private val mapMonthCountType = object : TypeToken<Map<String, Int>>() {}.type
    private val timelineFileType = object : TypeToken<McTimelineFile>() {}.type
    private val squadsFileType = object : TypeToken<McSquadsFile>() {}.type
    private val clubFileType = object : TypeToken<McClubFile>() {}.type
    private val transfersFileType = object : TypeToken<McTransfersFile>() {}.type
    private val marketFileType = object : TypeToken<McMarketFile>() {}.type
    private val namesFileType = object : TypeToken<McNamesFile>() {}.type
    private val zhNamesFileType = object : TypeToken<McZhNamesFile>() {}.type
    private val cardsFileType = object : TypeToken<McCardsFile>() {}.type
    private val statsFileType = object : TypeToken<McTeamStatsFile>() {}.type
    private val newsFileType = object : TypeToken<McNewsFile>() {}.type
    private val photosFileType = object : TypeToken<McPhotosFile>() {}.type
    private val matchListType = object : TypeToken<List<McMatch>>() {}.type
    private val rowListType = object : TypeToken<List<McStandingRow>>() {}.type
    private val liveCacheType = object : TypeToken<McLiveCache>() {}.type

    fun readAsset(context: Context, path: String): String {
        return context.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    fun readRaw(context: Context, name: String): String = readAsset(context, name)

    fun readMeta(context: Context): McSnapshot {
        val json = JsonParser.parseString(readAsset(context, "data/meta.json")).asJsonObject
        val snapshot = gson.fromJson(json, McSnapshot::class.java)
        // Map fields are parsed explicitly so nested rows/competitions stay strongly typed.
        snapshot.competitions = json.get("competitions")?.takeIf { it.isJsonObject }?.let {
            gson.fromJson<Map<String, McCompetition>>(it, mapCompType)
        } ?: emptyMap()
        snapshot.home_teams = json.get("home_teams")?.takeIf { it.isJsonArray }?.let {
            gson.fromJson<List<McTeamRef>>(it, object : TypeToken<List<McTeamRef>>() {}.type)
        } ?: emptyList()
        snapshot.months = json.get("months")?.takeIf { it.isJsonArray }?.let {
            gson.fromJson<List<String>>(it, object : TypeToken<List<String>>() {}.type)
        } ?: emptyList()
        snapshot.league_order = json.get("league_order")?.takeIf { it.isJsonArray }?.let {
            gson.fromJson<List<String>>(it, object : TypeToken<List<String>>() {}.type)
        } ?: emptyList()
        snapshot.month_counts = json.get("month_counts")?.takeIf { it.isJsonObject }?.let {
            gson.fromJson<Map<String, Int>>(it, mapMonthCountType)
        } ?: emptyMap()
        snapshot.total_matches = json.get("total_matches")?.takeIf { it.isJsonPrimitive }?.asInt
        return snapshot
    }

    fun readStandings(context: Context): Map<String, List<McStandingRow>> {
        val text = readAsset(context, "data/standings.json")
        return gson.fromJson<Map<String, List<McStandingRow>>>(text, mapStandingListType) ?: emptyMap()
    }

    fun readMonth(context: Context, month: String): List<McMatch> {
        return gson.fromJson<List<McMatch>>(readAsset(context, "data/matches/$month.json"), matchListType) ?: emptyList()
    }

    fun readTimelines(context: Context): Map<String, List<McEvent>> {
        val text = readAsset(context, "data/match_timeline.json")
        val obj = JsonParser.parseString(text).asJsonObject
        val matches = obj.get("matches")?.takeIf { it.isJsonObject } ?: return emptyMap()
        return gson.fromJson(matches, object : TypeToken<Map<String, List<McEvent>>>() {}.type) ?: emptyMap()
    }

    fun readSquads(context: Context): McSquadsFile =
        gson.fromJson(readAsset(context, "data/squads.json"), squadsFileType) ?: McSquadsFile()

    fun readClubs(context: Context): McClubFile =
        gson.fromJson(readAsset(context, "data/club_info.json"), clubFileType) ?: McClubFile()

    fun readTransfers(context: Context): McTransfersFile =
        gson.fromJson(readAsset(context, "data/transfers.json"), transfersFileType) ?: McTransfersFile()

    fun readMarket(context: Context): McMarketFile =
        gson.fromJson(readAsset(context, "data/market_values.json"), marketFileType) ?: McMarketFile()

    fun readNames(context: Context): McNamesFile =
        gson.fromJson(readAsset(context, "data/player_names.json"), namesFileType) ?: McNamesFile()

    fun readZhNames(context: Context): McZhNamesFile =
        gson.fromJson(readAsset(context, "data/player_names_zh.json"), zhNamesFileType) ?: McZhNamesFile()

    fun readCards(context: Context): Map<String, McCardEntry> {
        val file = gson.fromJson(readAsset(context, "data/cards.json"), cardsFileType) ?: McCardsFile()
        val out = HashMap<String, McCardEntry>()
        val teams = file.teams ?: emptyMap()
        for (table in teams.values) {
            for ((pid, entry) in table) {
                out[pid] = entry
            }
        }
        return out
    }

    fun readTeamStats(context: Context): McTeamStatsFile =
        gson.fromJson(readAsset(context, "data/team_stats.json"), statsFileType) ?: McTeamStatsFile()

    fun readNews(context: Context): McNewsFile =
        gson.fromJson(readAsset(context, "data/hotnews.json"), newsFileType) ?: McNewsFile()

    fun readPhotosShard(context: Context, bucket: Int): Map<String, String> {
        val file = gson.fromJson(readAsset(context, "data/player_photos_$bucket.json"), photosFileType) ?: McPhotosFile()
        return file.photos ?: emptyMap()
    }

    fun readLiveCache(context: Context): McLiveCache? {
        val file = java.io.File(context.filesDir, "live.json")
        if (!file.exists()) return null
        return try {
            gson.fromJson(file.readText(Charsets.UTF_8), liveCacheType)
        } catch (e: Exception) {
            null
        }
    }

    fun writeLiveCache(context: Context, cache: McLiveCache): Boolean {
        return try {
            java.io.File(context.filesDir, "live.json").writeText(gson.toJson(cache), Charsets.UTF_8)
            true
        } catch (e: Exception) {
            false
        }
    }

    // ---------- upstream stats imported from HyperPML/MatchdaySiuuu ----------

    private val clubRadarType = object : TypeToken<McClubRadarFile>() {}.type
    private val careersType = object : TypeToken<McCareerFile>() {}.type
    private val playerRadarType = object : TypeToken<McPlayerRadarFile>() {}.type

    fun readClubRadar(context: Context): McClubRadarFile? {
        return try {
            gson.fromJson(readAsset(context, "data/club_radar.json"), clubRadarType)
        } catch (e: Exception) {
            null
        }
    }

    fun readPlayerCareers(context: Context): McCareerFile? {
        return try {
            gson.fromJson(readAsset(context, "data/player_careers.json"), careersType)
        } catch (e: Exception) {
            null
        }
    }

    fun readPlayerRadar(context: Context): McPlayerRadarFile? {
        return try {
            gson.fromJson(readAsset(context, "data/player_radar.json"), playerRadarType)
        } catch (e: Exception) {
            null
        }
    }

    fun jsonObject(text: String): JsonObject? {
        return try {
            val el: JsonElement = JsonParser.parseString(text)
            if (el.isJsonObject) el.asJsonObject else null
        } catch (e: Exception) {
            null
        }
    }
}
