package com.fctools.matchdaysiu.data

// Models for stats imported from HyperPML/MatchdaySiuuu (see scripts/import_upstream_data.py).
// Every field is nullable with a default so partial JSON stays parseable.

data class McRadarMetric(
    var key: String? = null,
    var label: String? = null,
    var unit: String? = null,
    var kind: String? = null,
    var source_key: String? = null,
)

data class McClubRadarValues(
    var goals: Double? = null,
    var assists: Double? = null,
    var shots_pg: Double? = null,
    var shots_on_target_pg: Double? = null,
    var possession_pct: Double? = null,
    var fouls_pg: Double? = null,
)

data class McClubRadarTeam(
    var name: String? = null,
    var name_en: String? = null,
    var abbr: String? = null,
    var league: String? = null,
    var league_name: String? = null,
    var rank: Int? = null,
    var season_year: Int? = null,
    var gp: Int? = null,
    var values: McClubRadarValues? = null,
    var totals: Map<String, Double?>? = null,
    var espn_appearances: Int? = null,
)

data class McClubRadarScope(
    var key: String? = null,
    var label: String? = null,
    var short_label: String? = null,
    var description: String? = null,
    var note: String? = null,
    var generated_at_utc: String? = null,
    var generated_local: String? = null,
    var team_count: Int? = null,
    var teams: Map<String, McClubRadarTeam>? = null,
)

data class McClubRadarFile(
    var version: Int? = null,
    var source: String? = null,
    var generated_at_utc: String? = null,
    var generated_at_cst: String? = null,
    var generated_local: String? = null,
    var season: String? = null,
    var season_year: Int? = null,
    var scope: String? = null,
    var default_scope: String? = null,
    var normalization: String? = null,
    var note: String? = null,
    var metrics: List<McRadarMetric>? = null,
    var scopes: Map<String, McClubRadarScope>? = null,
    var teams: Map<String, McClubRadarTeam>? = null,
)

data class McCareerSeason(
    var season: String? = null,
    var year: Int? = null,
    var club_id: String? = null,
    var apps: Int? = null,
    var goals: Int? = null,
    var assists: Int? = null,
    var yellow: Int? = null,
    var red: Int? = null,
    var current: Boolean? = null,
)

data class McCareerValue(
    var season: String? = null,
    var year: Int? = null,
    var date: String? = null,
    var value_eur: Long? = null,
    var club_id: String? = null,
    var club_name: String? = null,
    var current: Boolean? = null,
)

data class McCareerTotals(
    var apps: Int? = null,
    var goals: Int? = null,
    var assists: Int? = null,
)

data class McCareerPlayer(
    var tm_id: String? = null,
    var seasons: List<McCareerSeason>? = null,
    var values: List<McCareerValue>? = null,
    var totals: McCareerTotals? = null,
)

data class McCareerClub(
    var name: String? = null,
    var en: String? = null,
)

data class McCareerFile(
    var version: Int? = null,
    var generated_at_local: String? = null,
    var current_season: String? = null,
    var fx_eur_cny: Double? = null,
    var source: String? = null,
    var note: String? = null,
    var clubs: Map<String, McCareerClub>? = null,
    var players: Map<String, McCareerPlayer>? = null,
)

// --- RADAR6 player radar (FBref via upstream radar_single.html) ---

data class McRadarAxis(
    var value: Double? = null,
    var defined: Boolean? = null,
)

data class McRadarTeamRef(
    var name: String? = null,
    var nameZh: String? = null,
    var id: String? = null,
)

data class McGkAxis(
    var percentile: Double? = null,
    var defined: Boolean? = null,
)

data class McRadarGkLayer(
    var label: String? = null,
    var subtitle: String? = null,
    var cutoff: String? = null,
    var minutes: Int? = null,
    var axes: Map<String, McGkAxis>? = null,
)

data class McPlayerRadar(
    var id: Long? = null,
    var isGoalkeeper: Boolean? = null,
    var radarType: String? = null,
    var name: String? = null,
    var shortName: String? = null,
    var league: String? = null,
    var leagueName: String? = null,
    var team: McRadarTeamRef? = null,
    var position: String? = null,
    var positionZh: String? = null,
    var age: Int? = null,
    var jersey: String? = null,
    var appearances: Int? = null,
    var minutes: Int? = null,
    var radarEligible: Boolean? = null,
    var eligible270: Boolean? = null,
    var radarMean: Double? = null,
    var goals: Int? = null,
    var assists: Int? = null,
    var axes: Map<String, McRadarAxis>? = null,
    var gkLayers: Map<String, McRadarGkLayer>? = null,
)

data class McRadarLeague(
    var key: String? = null,
    var name: String? = null,
    var fullName: String? = null,
    var country: String? = null,
)

data class McPlayerRadarMeta(
    var title: String? = null,
    var season: String? = null,
    var snapshot: String? = null,
    var retrieved: String? = null,
    var generatedAt: String? = null,
    var isFullSeason: Boolean? = null,
    var dataScope: String? = null,
    var modelVersion: String? = null,
    var modelLabel: String? = null,
    var source: String? = null,
    var sourceUrl: String? = null,
    var sourceNote: String? = null,
    var leagues: List<McRadarLeague>? = null,
    var counts: Map<String, Any?>? = null,
    var basisLabel: String? = null,
    var coverageWarning: Boolean? = null,
    var warningTitle: String? = null,
    var warningText: String? = null,
    var notes: Map<String, String>? = null,
    var missingRules: String? = null,
)

data class McPlayerRadarFile(
    var meta: McPlayerRadarMeta? = null,
    var players: List<McPlayerRadar>? = null,
)
