package com.fctools.matchdaysiu.data

// Data structures mirroring the bundled JSON schema (same source as harmony-app rawfile).
// Every field is nullable with a default so Gson can populate partial objects safely.

data class McCounts(
    var total: Int? = null,
    var finished: Int? = null,
    var upcoming: Int? = null,
    var confirmed_time: Int? = null,
    var barcelona: Int? = null,
    var watch_big6: Int? = null,
)

data class McCompetition(
    var key: String? = null,
    var name: String? = null,
    var full_name: String? = null,
    var rank_label: String? = null,
    var accent: String? = null,
    var logo_path: String? = null,
    var logo_dark_path: String? = null,
    var logo_url: String? = null,
    var logo_dark_url: String? = null,
)

data class McTeamRef(
    var team_id: String? = null,
    var id: String? = null,
    var name: String? = null,
    var name_en: String? = null,
    var abbr: String? = null,
    var color: String? = null,
    var logo_path: String? = null,
    var league: String? = null,
    var rank: Int? = null,
    var gp: Int? = null,
    var w: Int? = null,
    var d: Int? = null,
    var l: Int? = null,
    var gf: Int? = null,
    var ga: Int? = null,
    var gd: Int? = null,
    var pts: Int? = null,
)

data class McStandingRow(
    var rank: Int? = null,
    var team_id: String? = null,
    var name: String? = null,
    var name_en: String? = null,
    var abbr: String? = null,
    var color: String? = null,
    var logo_path: String? = null,
    var gp: Int? = null,
    var w: Int? = null,
    var d: Int? = null,
    var l: Int? = null,
    var gf: Int? = null,
    var ga: Int? = null,
    var gd: Int? = null,
    var pts: Int? = null,
)

data class McEvent(
    var id: String? = null,
    var kind: String? = null,
    var minute: String? = null,
    var side: String? = null,
    var player: String? = null,
    var assist: String? = null,
    var score_after: String? = null,
    var raw_type: String? = null,
)

data class McMatch(
    var id: String? = null,
    var event_id: String? = null,
    var competition: String? = null,
    var competition_name: String? = null,
    var start_utc: String? = null,
    var date_cst: String? = null,
    var time_cst: String? = null,
    var month_cst: String? = null,
    var weekday_cst: Int? = null,
    var time_confirmed: Boolean? = null,
    var is_past: Boolean? = null,
    var match_status: String? = null,
    var home_score: Int? = null,
    var away_score: Int? = null,
    var home_winner: Boolean? = null,
    var away_winner: Boolean? = null,
    var score_text: String? = null,
    var source_detail: String? = null,
    var venue: String? = null,
    var home: McTeamRef? = null,
    var away: McTeamRef? = null,
    var is_big6_derby: Boolean? = null,
    var watch_big6: Boolean? = null,
    var tags: List<String>? = null,
    var timeline: List<McEvent>? = null,
)

data class McSnapshot(
    var schema_version: Int? = null,
    var generator_version: String? = null,
    var generated_at_utc: String? = null,
    var generated_at_cst: String? = null,
    var generated_local: String? = null,
    var season: String? = null,
    var season_start_year: Int? = null,
    var timezone: String? = null,
    var timezone_label: String? = null,
    var default_home_id: String? = null,
    var league_order: List<String>? = null,
    var competitions: Map<String, McCompetition>? = null,
    var standings: Map<String, List<McStandingRow>>? = null,
    var home_teams: List<McTeamRef>? = null,
    var matches: List<McMatch>? = null,
    var counts: McCounts? = null,
    var big6_ids: List<String>? = null,
    var months: List<String>? = null,
    var month_counts: Map<String, Int>? = null,
    var total_matches: Int? = null,
)

data class McTimelineFile(
    var version: Int? = null,
    var matches: Map<String, List<McEvent>>? = null,
)

data class McPlayer(
    var id: String? = null,
    var name: String? = null,
    var jersey: String? = null,
    var age: Int? = null,
    var position: String? = null,
    var position_name: String? = null,
    var foot: String? = null,
    var photo_id: String? = null,
    var appearances: Int? = null,
    var goals: Int? = null,
    var assists: Int? = null,
    var starts: Int? = null,
    var slot: String? = null,
    var slot_name: String? = null,
    var slot_code: String? = null,
    var slot_minutes: Int? = null,
    var slot_starts: Int? = null,
    var slot_minutes_est: Boolean? = null,
    var x: Double? = null,
    var y: Double? = null,
    var came_on: Boolean? = null,
)

data class McLastMeta(
    var event_id: String? = null,
    var comp_key: String? = null,
    var comp_name: String? = null,
    var date_cst: String? = null,
    var home_name: String? = null,
    var away_name: String? = null,
    var home_score: Int? = null,
    var away_score: Int? = null,
    var formation: String? = null,
    var is_home: Boolean? = null,
    var opponent: String? = null,
    var score: String? = null,
)

data class McLastMatch(
    var meta: McLastMeta? = null,
    var formation: String? = null,
    var starters: List<McPlayer>? = null,
    var subs: List<McPlayer>? = null,
)

data class McSquadTeam(
    var id: String? = null,
    var name: String? = null,
    var league: String? = null,
    var common_formation: String? = null,
    var common_matches: Int? = null,
    var common_starters: List<McPlayer>? = null,
    var last_match: McLastMatch? = null,
)

data class McSquadsFile(
    var teams: Map<String, McSquadTeam>? = null,
)

data class McClubCoach(
    var id: String? = null,
    var name: String? = null,
    var since: String? = null,
)

data class McClubSquadInfo(
    var size: Int? = null,
    var averageAge: Double? = null,
    var foreigners: Int? = null,
    var nationalTeamPlayers: Int? = null,
    var domesticPlayers: Int? = null,
    var averageMarketValue: Double? = null,
)

data class McClubProfile(
    var name: String? = null,
    var official_name: String? = null,
    var short_name: String? = null,
    var abbreviation: String? = null,
    var country: String? = null,
    var city: String? = null,
    var address: String? = null,
    var stadium: String? = null,
    var capacity: Int? = null,
    var website: String? = null,
    var colors: List<String>? = null,
    var market_value: Double? = null,
    var coach: McClubCoach? = null,
    var squad: McClubSquadInfo? = null,
    var league_name: String? = null,
)

data class McHonor(
    var title: String? = null,
    var count: Int? = null,
    var years: List<String>? = null,
)

data class McClubTeam(
    var name: String? = null,
    var profile: McClubProfile? = null,
    var honors: List<McHonor>? = null,
)

data class McClubFile(
    var teams: Map<String, McClubTeam>? = null,
)

data class McTransfer(
    var direction: String? = null,
    var player: String? = null,
    var player_id: String? = null,
    var position: String? = null,
    var age: Int? = null,
    var market_value: Double? = null,
    var image: String? = null,
    var other_club: String? = null,
    var date: String? = null,
    var type: String? = null,
    var fee: Double? = null,
)

data class McTransferTeam(
    var name: String? = null,
    var transfers: List<McTransfer>? = null,
)

data class McTransfersFile(
    var teams: Map<String, McTransferTeam>? = null,
)

data class McMarketPlayer(
    var value: Double? = null,
    var tm_id: String? = null,
    var tm_name: String? = null,
    var tm_club: String? = null,
    var tm_position: String? = null,
    var image: String? = null,
)

data class McMarketClub(
    var id: String? = null,
    var name: String? = null,
    var squad: Int? = null,
)

data class McMarketFile(
    var clubs: Map<String, McMarketClub>? = null,
    var players: Map<String, McMarketPlayer>? = null,
    var source: String? = null,
    var generated_at_local: String? = null,
)

data class McCardEntry(
    var yellow: Int? = null,
    var red: Int? = null,
)

data class McCardsFile(
    var teams: Map<String, Map<String, McCardEntry>>? = null,
)

data class McLeader(
    var id: String? = null,
    var name: String? = null,
    var jersey: String? = null,
    var position_name: String? = null,
    var value: Double? = null,
    var market: Double? = null,
    var photo_id: String? = null,
)

data class McTeamAverage(
    var gf90: Double? = null,
    var ga90: Double? = null,
    var winRate: Double? = null,
    var pts: Double? = null,
)

data class McTeamStanding(
    var comp: String? = null,
    var name: String? = null,
    var table_label: String? = null,
    var rank: Int? = null,
    var pts: Double? = null,
    var gp: Double? = null,
    var w: Double? = null,
    var d: Double? = null,
    var l: Double? = null,
    var gf: Double? = null,
    var ga: Double? = null,
    var gd: Double? = null,
    var teams: Int? = null,
    var gf90: Double? = null,
    var ga90: Double? = null,
    var winRate: Double? = null,
    var avg: McTeamAverage? = null,
)

data class McTeamStats(
    var name: String? = null,
    var league: String? = null,
    var standings: Map<String, McTeamStanding>? = null,
    var leaders: Map<String, List<McLeader>>? = null,
)

data class McTeamStatsFile(
    var teams: Map<String, McTeamStats>? = null,
)

data class McNewsItem(
    var id: String? = null,
    var headline: String? = null,
    var description: String? = null,
    var published: String? = null,
    var type: String? = null,
    var label: String? = null,
    var url: String? = null,
    var byline: String? = null,
)

data class McTeamNews(
    var name: String? = null,
    var header: String? = null,
    var items: List<McNewsItem>? = null,
    var updated_at: String? = null,
)

data class McNewsFile(
    var teams: Map<String, McTeamNews>? = null,
)

data class McPhotosFile(
    var photos: Map<String, String>? = null,
)

data class McNameEntry(
    var name: String? = null,
    var short: String? = null,
)

data class McNamesFile(
    var players: Map<String, McNameEntry>? = null,
    var aliases: Map<String, String>? = null,
)

data class McZhNamesFile(
    var players: Map<String, String>? = null,
    var aliases: Map<String, String>? = null,
    var coaches: Map<String, String>? = null,
    var clubs: Map<String, String>? = null,
)

data class McLiveCache(
    var at: String? = null,
    var at_ms: Long? = null,
    var provider: String? = null,
    var matches: Map<String, McMatch>? = null,
    var standings: Map<String, List<McStandingRow>>? = null,
    var news: List<McNewsItem>? = null,
)

data class McCacheEntry(
    val key: String,
    val label: String,
    val size: Long,
)

/** A user-imported live-stream link attached to one match (persisted locally). */
data class McStreamLink(
    var url: String = "",
    var title: String = "",
    var addedAt: Long = 0L,
)
