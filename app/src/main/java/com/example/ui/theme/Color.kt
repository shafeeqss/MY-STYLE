package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Core Obsidian & Black Surfaces
val ObsidianBlack = Color(0xFF050505)
val CardBlackTop = Color(0xFF14110D)
val CardBlackBottom = Color(0xFF0A0908)
val CardElevated = Color(0xFF181410)
val SurfaceOverlay = Color(0xFF1E1913)

// Metallic Gold Palette
val GoldBright = Color(0xFFF3D078)
val GoldRich = Color(0xFFD4AF37)
val GoldMuted = Color(0xFFA68438)
val GoldDim = Color(0xFF6B5322)
val GoldBorderSubtle = Color(0xFF8E6E2E)
val GoldBadgeBg = Color(0xFF282012)
val GoldTotalBgTop = Color(0xFF231C0F)
val GoldTotalBgBottom = Color(0xFF332712)

// Semantic Ledger Accents
val CrimsonBright = Color(0xFFFF5252)
val CrimsonSoft = Color(0xFFE55D54)
val CrimsonTotalBgTop = Color(0xFF241010)
val CrimsonTotalBgBottom = Color(0xFF341515)
val EmeraldCash = Color(0xFF5AD068)
val AmberBalance = Color(0xFFE68A3E)
val BrandRed = Color(0xFFD82E26)

// Text Hierarchy
val TextWhite = Color(0xFFF6F2EA)
val TextSecondary = Color(0xFFB3AA99)
val TextMuted = Color(0xFF7D7465)

// Reusable Metallic Gold Brushes
val GoldFrameBrush = Brush.linearGradient(
    colors = listOf(
        GoldDim,
        GoldBright,
        GoldMuted,
        GoldBright,
        GoldDim
    )
)

val GoldButtonBrush = Brush.horizontalGradient(
    colors = listOf(
        Color(0xFFC89D3C),
        Color(0xFFF2D27A),
        Color(0xFFD4AF37)
    )
)

val CardBackgroundBrush = Brush.verticalGradient(
    colors = listOf(
        CardBlackTop,
        CardBlackBottom
    )
)
