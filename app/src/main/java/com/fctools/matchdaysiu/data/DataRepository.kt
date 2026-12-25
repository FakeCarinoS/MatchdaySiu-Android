package com.fctools.matchdaysiu.data

import android.content.res.AssetManager
import org.json.JSONArray
import org.json.JSONObject

class DataRepository(private val assets: AssetManager) {

    fun loadBundle(): AppData {
        val meta = loadMeta()
        return AppData(
            meta = meta,
            matches = loadAllMatches(meta),
            standings = loadStandings(),
        )
    }

    fun loadMeta(): SnapshotMeta {
        val root = JSONObject(readText("data/meta.json"))
        val months = root.optJSONArray("months").toStringList()
        val homeTeams = root.optJSONArray("home_teams").toObjectList().map { parseHomeTeam(it) }
        val competitions = parseCompetitions(root.optJSONObject("competitions"))
        return SnapshotMeta(
            season = root.optText("season"),
            generatedLocal = root.optText("generated_local"),
            generatorVersion = root.optText("generator_version"),
            defaultHomeId = root.optText("default_home_id", "83"),
            months = months,
            totalMatches = root.optInt("total_matches", 0),
            homeTeams = homeTeams,
            competitions = competitions,
        )
    }

    fun loadMatches(month: String): List<MatchItem> {
        val root = JSONObject(readText("data/matches/$month.json"))
        return root.optJSONArray("matches").toObjectList().map { parseMatch(it) }
    }

    private fun loadAllMatches(meta: SnapshotMeta): List<MatchItem> =
        meta.months.flatMap { loadMatches(it) }

    fun loadStandings(): Map<String, List<StandingRow>> {
        val root = JSONObject(readText("data/standings.json"))
        val result = linkedMapOf<String, List<StandingRow>>()
        val keys = root.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            result[key] = root.optJSONArray(key).toObjectList().map { parseStanding(it) }
        }
        return result
    }

    private fun parseHomeTeam(o: JSONObject): HomeTeam = HomeTeam(
        id = o.optText("id", o.optText("team_id")),
        name = o.optText("name"),
        nameEn = o.optText("name_en"),
        abbr = o.optText("abbr"),
        league = o.optText("league"),
        color = o.optText("color", "#1F6F4A"),
        rank = o.optInt("rank"),
        gp = o.optInt("gp"),
        w = o.optInt("w"),
        d = o.optInt("d"),
        l = o.optInt("l"),
        gf = o.optInt("gf"),
        ga = o.optInt("ga"),
        gd = o.optInt("gd"),
        pts = o.optInt("pts"),
    )

    private fun parseCompetitions(o: JSONObject?): List<Competition> {
        if (o == null) {
            return emptyList()
        }
        val list = mutableListOf<Competition>()
        val keys = o.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val comp = o.optJSONObject(key) ?: continue
            list.add(
                Competition(
                    key = key,
                    name = comp.optText("name", key),
                    fullName = comp.optText("full_name", key),
                    accent = comp.optText("accent", "#1F6F4A"),
                )
            )
        }
        return list
    }

    private fun parseMatch(o: JSONObject): MatchItem = MatchItem(
        id = o.optText("id"),
        competition = o.optText("competition"),
        startUtc = o.optText("start_utc"),
        dateCst = o.optText("date_cst"),
        timeCst = o.optText("time_cst"),
        timeConfirmed = o.optBoolean("time_confirmed", true),
        isPast = o.optBoolean("is_past", false),
        matchStatus = o.optText("match_status"),
        homeScore = o.optNullableInt("home_score"),
        awayScore = o.optNullableInt("away_score"),
        scoreText = o.optText("score_text"),
        venue = o.optText("venue"),
        home = parseTeam(o.optJSONObject("home")),
        away = parseTeam(o.optJSONObject("away")),
    )

    private fun parseTeam(o: JSONObject?): TeamRef {
        if (o == null) {
            return TeamRef("", "", "")
        }
        return TeamRef(
            id = o.optText("id", o.optText("team_id")),
            name = o.optText("name"),
            nameEn = o.optText("name_en"),
        )
    }

    private fun parseStanding(o: JSONObject): StandingRow = StandingRow(
        rank = o.optInt("rank"),
        teamId = o.optText("team_id", o.optText("id")),
        name = o.optText("name"),
        nameEn = o.optText("name_en"),
        abbr = o.optText("abbr"),
        color = o.optText("color", "#1F6F4A"),
        gp = o.optInt("gp"),
        w = o.optInt("w"),
        d = o.optInt("d"),
        l = o.optInt("l"),
        gd = o.optInt("gd"),
        pts = o.optInt("pts"),
    )

    private fun readText(path: String): String =
        assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
}

private fun JSONObject.optText(key: String, fallback: String = ""): String {
    if (!has(key) || isNull(key)) {
        return fallback
    }
    val value = optString(key, fallback)
    return if (value == "null") fallback else value
}

private fun JSONObject.optNullableInt(key: String): Int? =
    if (!has(key) || isNull(key)) null else optInt(key)

private fun JSONArray?.toObjectList(): List<JSONObject> {
    if (this == null) {
        return emptyList()
    }
    val list = mutableListOf<JSONObject>()
    for (i in 0 until length()) {
        val obj = optJSONObject(i)
        if (obj != null) {
            list.add(obj)
        }
    }
    return list
}

private fun JSONArray?.toStringList(): List<String> {
    if (this == null) {
        return emptyList()
    }
    val list = mutableListOf<String>()
    for (i in 0 until length()) {
        list.add(optString(i))
    }
    return list
}
