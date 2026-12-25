package com.fctools.matchdaysiu.data

data class TeamRef(
    val id: String,
    val name: String,
    val nameEn: String,
)

data class Competition(
    val key: String,
    val name: String,
    val fullName: String,
    val accent: String,
)

data class HomeTeam(
    val id: String,
    val name: String,
    val nameEn: String,
    val abbr: String,
    val league: String,
    val color: String,
    val rank: Int,
    val gp: Int,
    val w: Int,
    val d: Int,
    val l: Int,
    val gf: Int,
    val ga: Int,
    val gd: Int,
    val pts: Int,
)

data class SnapshotMeta(
    val season: String,
    val generatedLocal: String,
    val generatorVersion: String,
    val defaultHomeId: String,
    val months: List<String>,
    val totalMatches: Int,
    val homeTeams: List<HomeTeam>,
    val competitions: List<Competition>,
)

data class MatchItem(
    val id: String,
    val competition: String,
    val startUtc: String,
    val dateCst: String,
    val timeCst: String,
    val timeConfirmed: Boolean,
    val isPast: Boolean,
    val matchStatus: String,
    val homeScore: Int?,
    val awayScore: Int?,
    val scoreText: String,
    val venue: String,
    val home: TeamRef,
    val away: TeamRef,
)

data class StandingRow(
    val rank: Int,
    val teamId: String,
    val name: String,
    val nameEn: String,
    val abbr: String,
    val color: String,
    val gp: Int,
    val w: Int,
    val d: Int,
    val l: Int,
    val gd: Int,
    val pts: Int,
)

data class AppData(
    val meta: SnapshotMeta,
    val matches: List<MatchItem>,
    val standings: Map<String, List<StandingRow>>,
)
