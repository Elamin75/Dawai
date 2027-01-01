package com.dawai.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val DawaiLightColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = TealOnPrimary,
    primaryContainer = TealPrimaryContainer,
    onPrimaryContainer = TealOnPrimaryContainer,
    secondary = CoralSecondary,
    onSecondary = CoralOnSecondary,
    secondaryContainer = CoralSecondaryContainer,
    onSecondaryContainer = CoralOnSecondaryContainer,
    background = SoftCreamBackground,
    onBackground = TextPrimaryDark,
    surface = PureCardSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceVariantTint,
    onSurfaceVariant = TextSecondaryMuted,
    error = DangerRed,
    errorContainer = DangerRedContainer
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
