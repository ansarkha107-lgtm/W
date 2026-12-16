package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core App Surfaces (Tournament Obsidian & Slate)
val ObsidianBg = Color(0xFF0A0F14)
val CarbonSurface = Color(0xFF111A21)
val SlateSurfaceVariant = Color(0xFF19252F)
val SlateOutline = Color(0xFF2B3B48)
val SlateOutlineSubtle = Color(0xFF1E2B36)

// Accents
val LaserEmerald = Color(0xFF2CE5A7)
val LaserEmeraldDim = Color(0xFF103F31)
val TournamentGold = Color(0xFFF4B942)
val TournamentGoldDim = Color(0xFF3E2E12)
val CueIceBlue = Color(0xFF5CD6FF)
val CueIceBlueDim = Color(0xFF113544)
val ShotAlertCoral = Color(0xFFFF6B6B)
val ShotAlertCoralDim = Color(0xFF421A1D)

// Text
val IvoryText = Color(0xFFF3F6F8)
val MutedSlateText = Color(0xFF98A9B8)

// Pool Table Canvas Palette
val FeltCenter = Color(0xFF0E5E45)
val FeltEdge = Color(0xFF073A2B)
val CushionLip = Color(0xFF147758)
val RailWoodDark = Color(0xFF1F1815)
val RailWoodLight = Color(0xFF332620)
val RailTrimGold = Color(0xFFE7B85B)
val PocketWell = Color(0xFF040608)
val PocketRing = Color(0xFF242B30)
val CueBallIvory = Color(0xFFF8F6EE)
val CueBallShadow = Color(0xFFD5CFC0)
val ObjectBallCrimson = Color(0xFFE53935)
val ObjectBallDark = Color(0xFF9E1C1A)
val GhostTableOverlay = Color(0xFF163D32)

// Standard 1..15 Pool Ball Colors
val BallYellow = Color(0xFFF4C430)
val BallBlue = Color(0xFF1E6CE0)
val BallRed = Color(0xFFE53935)
val BallPurple = Color(0xFF7B3FE4)
val BallOrange = Color(0xFFFF7A1A)
val BallGreen = Color(0xFF199E57)
val BallMaroon = Color(0xFF8C2131)
val BallBlack = Color(0xFF1A1D22)

fun poolBallColor(ballId: Int): Color {
    return when ((ballId - 1) % 8 + 1) {
        1 -> BallYellow
        2 -> BallBlue
        3 -> BallRed
        4 -> BallPurple
        5 -> BallOrange
        6 -> BallGreen
        7 -> BallMaroon
        else -> BallBlack
    }
}
