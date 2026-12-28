package com.fctools.matchdaysiu.data

/** Unified player row backing the Explore page (Transfermarkt value + season squad data). Mirrors harmony McExplorePlayer. */
data class McExplorePlayer(
    val id: String = "",
    val rawName: String = "",
    val name: String = "",
    val subName: String = "",
    val clubId: String = "",
    val clubName: String = "",
    val league: String = "",
    val position: String = "",
    val positionGroup: String = "",
    val value: Double = 0.0,
    val image: String = "",
    val photoId: String = "",
    val hasSeason: Boolean = false,
    val jersey: String = "",
    val age: Int = 0,
    val foot: String = "",
    val appearances: Int = 0,
    val goals: Int = 0,
    val assists: Int = 0,
    val starts: Int = 0,
    val slotName: String = "",
)

data class McExploreCoach(
    val id: String = "",
    val rawName: String = "",
    val name: String = "",
    val subName: String = "",
    val clubId: String = "",
    val clubName: String = "",
    val league: String = "",
    val since: String = "",
    val clubValue: Double = 0.0,
)

data class McExploreClub(
    val id: String = "",
    val name: String = "",
    val rawName: String = "",
    val officialName: String = "",
    val league: String = "",
    val city: String = "",
    val country: String = "",
    val stadium: String = "",
    val marketValue: Double = 0.0,
    val avgAge: Double = 0.0,
    val squadSize: Int = 0,
    val logo: String = "",
)

data class McExploreRecent(val kind: String, val id: String)
