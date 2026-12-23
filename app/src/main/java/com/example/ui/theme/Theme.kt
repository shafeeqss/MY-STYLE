package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val LuxuryBlackGoldScheme = darkColorScheme(
    primary = GoldBright,
    onPrimary = ObsidianBlack,
    primaryContainer = GoldBadgeBg,
    onPrimaryContainer = GoldBright,
    secondary = GoldRich,
    onSecondary = ObsidianBlack,
    secondaryContainer = SurfaceOverlay,
    onSecondaryContainer = TextWhite,
    tertiary = EmeraldCash,
    error = CrimsonBright,
    onError = TextWhite,
    background = ObsidianBlack,
    onBackground = TextWhite,
    surface = CardBlackBottom,
    onSurface = TextWhite,
    surfaceVariant = CardElevated,
    onSurfaceVariant = TextSecondary,
    outline = GoldBorderSubtle,
    outlineVariant = GoldDim
)

private val LuxuryShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun MyStyleHisaabTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LuxuryBlackGoldScheme,
        typography = AppTypography,
        shapes = LuxuryShapes,
        content = content
    )
}
