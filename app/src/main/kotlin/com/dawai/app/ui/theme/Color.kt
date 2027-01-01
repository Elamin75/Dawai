package com.dawai.app.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Luminous Clinical-Luxury Palette
val DeepClinicalTeal = Color(0xFF064F46)
val TealPrimary = Color(0xFF0B7266)
val JadeHighlight = Color(0xFF139485)
val TealOnPrimary = Color(0xFFFFFFFF)
val TealPrimaryContainer = Color(0xFFD9F2EE)
val TealOnPrimaryContainer = Color(0xFF05352F)

val WarmGoldAccent = Color(0xFFC8963E)
val WarmGoldSoft = Color(0xFFFDF6E7)
val WarmGoldBorder = Color(0xFFECD8AC)

val CoralSecondary = Color(0xFFD4552D)
val CoralOnSecondary = Color(0xFFFFFFFF)
val CoralSecondaryContainer = Color(0xFFFFE5DC)
val CoralOnSecondaryContainer = Color(0xFF471506)

val SoftCreamBackground = Color(0xFFF5F9F8)
val PureCardSurface = Color(0xFFFFFFFF)
val SurfaceVariantTint = Color(0xFFEAF3F0)
val HairlineBorder = Color(0xFFD7E7E2)
val TextPrimaryDark = Color(0xFF0D231F)
val TextSecondaryMuted = Color(0xFF4D6661)
val TextSubtleGray = Color(0xFF7B918C)

val SuccessGreen = Color(0xFF137A48)
val SuccessGreenContainer = Color(0xFFDCF6E8)
val WarningAmber = Color(0xFFB4690E)
val WarningAmberContainer = Color(0xFFFFF4DC)
val DangerRed = Color(0xFFC62828)
val DangerRedContainer = Color(0xFFFFE2E0)

val HeroTealBrush = Brush.linearGradient(
    colors = listOf(
        Color(0xFF064E46),
        Color(0xFF0B7064),
        Color(0xFF128C7E)
    )
)

val PrimaryActionBrush = Brush.horizontalGradient(
    colors = listOf(
        Color(0xFF095F55),
        Color(0xFF0E7D70),
        Color(0xFF159485)
    )
)

val AiryHeaderBrush = Brush.verticalGradient(
    colors = listOf(
        Color(0xFFE9F5F2),
        Color(0xFFF4FAF8),
        Color(0xFFF5F9F8)
    )
)

val ProfileColorPalette: List<Pair<String, Long>> = listOf(
    "زمردي طبي" to 0xFF0B7266,
    "أزرق ملكي" to 0xFF1E5FA8,
    "مرجاني دافئ" to 0xFFD4552D,
    "بنفسجي هادئ" to 0xFF6B47A8,
    "عنبر ذهبي" to 0xFFC87A19,
    "أخضر ناعم" to 0xFF2B7A4B
)

/**
 * Vector avatar keys (zero decorative emojis).
 * Legacy emoji strings stored in existing databases remain gracefully mapped in [ProfileAvatarBadge].
 */
val ProfileAvatarChoices: List<Pair<String, String>> = listOf(
    "self" to "شخصي",
    "mother" to "الأم",
    "father" to "الأب",
    "elder_f" to "الجدة",
    "elder_m" to "الجد",
    "woman" to "أنثى",
    "man" to "ذكر",
    "child" to "طفل"
)
