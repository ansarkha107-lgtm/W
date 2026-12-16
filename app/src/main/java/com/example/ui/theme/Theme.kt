package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val MirrorPoolColorScheme = darkColorScheme(
    primary = LaserEmerald,
    onPrimary = ObsidianBg,
    primaryContainer = LaserEmeraldDim,
    onPrimaryContainer = LaserEmerald,
    secondary = TournamentGold,
    onSecondary = ObsidianBg,
    secondaryContainer = TournamentGoldDim,
    onSecondaryContainer = TournamentGold,
    tertiary = CueIceBlue,
    onTertiary = ObsidianBg,
    tertiaryContainer = CueIceBlueDim,
    onTertiaryContainer = CueIceBlue,
    background = ObsidianBg,
    onBackground = IvoryText,
    surface = CarbonSurface,
    onSurface = IvoryText,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = MutedSlateText,
    outline = SlateOutline,
    outlineVariant = SlateOutlineSubtle,
    error = ShotAlertCoral,
    onError = ObsidianBg,
    errorContainer = ShotAlertCoralDim,
    onErrorContainer = ShotAlertCoral,
)

val MirrorPoolShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
)

@Composable
fun MirrorPoolTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = MirrorPoolColorScheme,
        typography = AppTypography,
        shapes = MirrorPoolShapes,
        content = content,
    )
}
