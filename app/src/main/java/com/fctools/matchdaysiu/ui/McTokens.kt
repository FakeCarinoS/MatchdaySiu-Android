package com.fctools.matchdaysiu.ui

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * MatchdaySiu Android design tokens (P0 pass).
 * Keep one visual scale for spacing, radii, button heights and typography instead of
 * repeating one-off values in each page. Colours/tonal roles stay in the store palette.
 */
object McTokens {
    // Spacing (4 dp base grid)
    val Space4 = 4.dp
    val Space8 = 8.dp
    val Space12 = 12.dp
    val Space16 = 16.dp
    val Space24 = 24.dp
    val PageGutter = 16.dp
    val PageGutterWide = 24.dp

    // Shape
    val RadiusSmall = 8.dp
    val RadiusButton = 12.dp
    val RadiusCard = 16.dp
    val RadiusSheet = 24.dp
    val RadiusChipSegment = 9.dp
    val RadiusChip = 20.dp

    // Controls
    val ButtonHeight = 40.dp
    val CompactButtonHeight = 32.dp
    val ChipHeight = 34.dp
    val ChipHeightCompact = 30.dp
    val TouchTarget = 48.dp

    // Icons
    val IconInline = 16.dp
    val IconSmall = 20.dp
    val IconMain = 24.dp

    // Typography
    val FontDisplay = 26.sp
    val FontTitle = 16.sp
    val FontBody = 14.sp
    val FontLabel = 12.5.sp
    val FontSmall = 11.sp
}
