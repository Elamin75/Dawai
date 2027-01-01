package com.dawai.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

/**
 * Explicit clinical-luxury Material 3 palette.
 * Overrides all `surfaceContainer*` tokens and disables tonal purple surface tinting.
 */
private val DawaiLightColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = TealOnPrimary,
    primaryContainer = TealPrimaryContainer,
    onPrimaryContainer = TealOnPrimaryContainer,
    secondary = CoralSecondary,
    onSecondary = CoralOnSecondary,
    secondaryContainer = CoralSecondaryContainer,
    onSecondaryContainer = CoralOnSecondaryContainer,
    tertiary = WarmGoldAccent,
    onTertiary = Color.White,
    tertiaryContainer = WarmGoldSoft,
    onTertiaryContainer = Color(0xFF4F3708),
    background = SoftCreamBackground,
    onBackground = TextPrimaryDark,
    surface = PureCardSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceVariantTint,
    onSurfaceVariant = TextSecondaryMuted,
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = PureCardSurface,
    surfaceContainerLow = Color(0xFFFAFCFB),
    surfaceContainer = PureCardSurface,
    surfaceContainerHigh = Color(0xFFF1F7F5),
    surfaceContainerHighest = SurfaceVariantTint,
    outline = HairlineBorder,
    outlineVariant = Color(0xFFE4EFEA),
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerRedContainer,
    onErrorContainer = Color(0xFF6B0D0D)
)

@Composable
fun DawaiTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = DawaiLightColorScheme,
            typography = DawaiTypography,
            content = content
        )
    }
}
