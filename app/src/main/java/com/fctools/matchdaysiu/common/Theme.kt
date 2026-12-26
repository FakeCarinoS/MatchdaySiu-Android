package com.fctools.matchdaysiu.common

import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Hex-string palette mirroring harmony-app `common/Theme.ets`. */
data class McPalette(
    val bg: String,
    val card: String,
    val cardSoft: String,
    val ink: String,
    val inkSoft: String,
    val muted: String,
    val line: String,
    val accent: String,
    val accentSoft: String,
    val navBg: String,
    val navActive: String,
    val heroBg: String,
    val heroInk: String,
    val chip: String,
)

private val PAPER = McPalette(
    bg = "#F1F3F5", card = "#FFFFFF", cardSoft = "#F7F8FA", ink = "#182431", inkSoft = "#4E5969",
    muted = "#8A9199", line = "#E6E8EB", accent = "#0A59F7", accentSoft = "#E8F0FE", navBg = "#FFFFFF",
    navActive = "#0A59F7", heroBg = "#0B2B5B", heroInk = "#EAF1FF", chip = "#0F182431",
)

private val MIST = McPalette(
    bg = "#EDF3F2", card = "#FFFFFF", cardSoft = "#F4F9F8", ink = "#0F2624", inkSoft = "#3C5553",
    muted = "#7C918F", line = "#DCE7E5", accent = "#0F766E", accentSoft = "#DCF0ED", navBg = "#FFFFFF",
    navActive = "#0F766E", heroBg = "#0C3634", heroInk = "#E9F6F4", chip = "#0F0F2624",
)

private val NIGHT = McPalette(
    bg = "#000000", card = "#1C1C1E", cardSoft = "#242427", ink = "#F5F5F7", inkSoft = "#C9CBD2",
    muted = "#8E9099", line = "#2C2C2F", accent = "#4C8DFF", accentSoft = "#16243C", navBg = "#0E0E10",
    navActive = "#4C8DFF", heroBg = "#16233B", heroInk = "#E8F0FF", chip = "#1FFFFFFF",
)

private val SAND = McPalette(
    bg = "#F6F1E4", card = "#FFFCF4", cardSoft = "#FBF7EC", ink = "#2A2118", inkSoft = "#5C5044",
    muted = "#8E8375", line = "#EBE2D0", accent = "#A8761E", accentSoft = "#F7EBD2", navBg = "#FFFCF4",
    navActive = "#A8761E", heroBg = "#3A2C15", heroInk = "#FBF3E2", chip = "#0F2A2118",
)

private val FOG = McPalette(
    bg = "#EEF0F2", card = "#FFFFFF", cardSoft = "#F6F7F9", ink = "#1B1F24", inkSoft = "#4B535C",
    muted = "#858D96", line = "#E2E5E8", accent = "#4A6B8A", accentSoft = "#E6EDF4", navBg = "#FFFFFF",
    navActive = "#4A6B8A", heroBg = "#22303D", heroInk = "#EDF2F7", chip = "#0F1B1F24",
)

private var dynAccent: String = "#0A59F7"
private var dynSoft: String = "#E8F0FE"
private var dynHero: String = "#0B2B5B"

fun setWallpaperAccent(hex: String) {
    dynAccent = hex
    dynSoft = mixToward(hex, "#FFFFFF", 0.88)
    dynHero = mixToward(hex, "#000000", 0.72)
}

fun wallpaperAccent(): String = dynAccent

private fun two(v: Int): String = v.coerceIn(0, 255).toString(16).padStart(2, '0')

fun mixToward(hex: String, target: String, ratio: Double): String {
    val a = hex.replace("#", "")
    val b = target.replace("#", "")
    if (a.length < 6 || b.length < 6) return hex
    val ar = a.substring(0, 2).toIntOrNull(16) ?: return hex
    val ag = a.substring(2, 4).toIntOrNull(16) ?: return hex
    val ab = a.substring(4, 6).toIntOrNull(16) ?: return hex
    val br = b.substring(0, 2).toIntOrNull(16) ?: return hex
    val bgc = b.substring(2, 4).toIntOrNull(16) ?: return hex
    val bb = b.substring(4, 6).toIntOrNull(16) ?: return hex
    val r = (ar + (br - ar) * ratio).roundToInt()
    val g = (ag + (bgc - ag) * ratio).roundToInt()
    val bl = (ab + (bb - ab) * ratio).roundToInt()
    return "#${two(r)}${two(g)}${two(bl)}"
}

fun palette(theme: String): McPalette {
    return when (theme) {
        "night" -> NIGHT
        "mist" -> MIST
        "sand" -> SAND
        "fog" -> FOG
        "wall" -> PAPER.copy(
            accent = dynAccent, accentSoft = dynSoft, navActive = dynAccent, heroBg = dynHero,
        )
        else -> PAPER
    }
}

fun tintedPalette(baseHex: String): McPalette {
    val trimmed = baseHex.trim()
    if (trimmed.length != 7 || !trimmed.startsWith("#")) return PAPER
    var r = trimmed.substring(1, 3).toIntOrNull(16) ?: return PAPER
    var g = trimmed.substring(3, 5).toIntOrNull(16) ?: return PAPER
    var b = trimmed.substring(5, 7).toIntOrNull(16) ?: return PAPER
    var guard = 0
    while ((r * 299 + g * 587 + b * 114) / 1000.0 < 213 && guard < 40) {
        r = (r + (255 - r) * 0.08).roundToInt()
        g = (g + (255 - g) * 0.08).roundToInt()
        b = (b + (255 - b) * 0.08).roundToInt()
        guard += 1
    }
    val hex = "#${two(r)}${two(g)}${two(b)}"
    return PAPER.copy(
        bg = hex,
        card = mixToward(hex, "#FFFFFF", 0.74),
        cardSoft = mixToward(hex, "#FFFFFF", 0.5),
        line = mixToward(hex, "#000000", 0.075),
        navBg = mixToward(hex, "#FFFFFF", 0.8),
        heroBg = mixToward(hex, "#000000", 0.72),
    )
}

fun wallPalette(accent: String, soft: String, hero: String): McPalette {
    return PAPER.copy(accent = accent, accentSoft = soft, navActive = accent, heroBg = hero)
}

fun isNight(theme: String): Boolean = theme == "night"

fun blobSecond(theme: String, accent: String = ""): String {
    if (theme == "wall") return if (accent.isNotEmpty()) accent else dynAccent
    if (theme == "night") return "#1F6FEB"
    if (theme == "mist") return "#2D9CD2"
    return "#2D7DD2"
}

fun blobThird(theme: String): String {
    if (theme == "night") return "#1B6B4F"
    if (theme == "mist") return "#C7A64A"
    return "#7BC8A4"
}

fun withAlpha(hex: String, alpha: Double): String {
    val clean = hex.replace("#", "")
    if (clean.length < 6) return hex
    val a = (min(1.0, max(0.0, alpha)) * 255).roundToInt()
    val hexA = a.coerceIn(0, 255).toString(16).padStart(2, '0')
    return "#$hexA${clean.substring(0, 6)}"
}

/** Parse `#AARRGGBB` (harmony `withAlpha` output) or `#RRGGBB` into a Compose Color. */
fun colorOf(hex: String): Color {
    val clean = hex.trim().replace("#", "")
    return try {
        when (clean.length) {
            8 -> {
                val a = clean.substring(0, 2).toLong(16) / 255f
                val r = clean.substring(2, 4).toLong(16) / 255f
                val g = clean.substring(4, 6).toLong(16) / 255f
                val b = clean.substring(6, 8).toLong(16) / 255f
                Color(r, g, b, a)
            }
            6 -> Color(("FF$clean").toLong(16))
            else -> Color.Gray
        }
    } catch (e: Exception) {
        Color.Gray
    }
}

fun mixColor(hex: String, target: String, ratio: Double): Color = colorOf(mixToward(hex, target, ratio))
