package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AuraDarkColorScheme = darkColorScheme(
    primary = AuraCyan,
    onPrimary = AuraOnCyan,
    primaryContainer = AuraCyanContainer,
    onPrimaryContainer = TextPrimary,
    secondary = AuraViolet,
    onSecondary = AuraOnViolet,
    secondaryContainer = AuraVioletContainer,
    onSecondaryContainer = TextPrimary,
    tertiary = AnswerEmerald,
    onTertiary = AuraOnCyan,
    tertiaryContainer = AnswerEmeraldContainer,
    onTertiaryContainer = TextPrimary,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = BorderSubtle,
    outlineVariant = BorderSubtle,
    error = ErrorRose,
    onError = AuraOnCyan,
    errorContainer = ErrorRoseContainer,
    onErrorContainer = TextPrimary
)

val AuraShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun XAuraScannerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AuraDarkColorScheme,
        typography = AppTypography,
        shapes = AuraShapes,
        content = content
    )
}
