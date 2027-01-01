package com.dawai.app.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Luminane Pharmaceutical + Modern Clean Mobile Palette
val DeepClinicalTeal = Color(0xFF0D3328)      // Deep Botanical Forest (primary dark brand & active pills)
val TealPrimary = Color(0xFF145341)           // Rich Forest Emerald
val JadeHighlight = Color(0xFF1E7A5F)
val TealOnPrimary = Color(0xFFFFFFFF)
val TealPrimaryContainer = Color(0xFFE1F4E8)  // Soft Mint-Sage container
val TealOnPrimaryContainer = Color(0xFF0B2E23)

val TangerineAccent = Color(0xFFF0741E)       // Luminane Vibrant Warm Tangerine CTA & timeline accent
val TangerineSoft = Color(0xFFFFF1E6)
val SageIconBg = Color(0xFFE1F4E8)
val SageIconTint = Color(0xFF197347)
val NeutralPillBg = Color(0xFFF2F4F6)         // Clean neutral gray pill surface (zero green mud)

val WarmGoldAccent = Color(0xFFE08A1E)
val WarmGoldSoft = Color(0xFFFFF5E8)
val WarmGoldBorder = Color(0xFFF3D7B3)

val CoralSecondary = Color(0xFFD95B26)
val CoralOnSecondary = Color(0xFFFFFFFF)
val CoralSecondaryContainer = Color(0xFFFFEAE0)
val CoralOnSecondaryContainer = Color(0xFF4A1806)

val SoftCreamBackground = Color(0xFFF9FAFB)   // Whisper-pure white-neutral canvas
val PureCardSurface = Color(0xFFFFFFFF)
val SurfaceVariantTint = Color(0xFFF2F4F6)
val HairlineBorder = Color(0xFFE6EAE8)
val TextPrimaryDark = Color(0xFF0B211A)
val TextSecondaryMuted = Color(0xFF5C6B66)
val TextSubtleGray = Color(0xFF8A9994)

val SuccessGreen = Color(0xFF16794B)
val SuccessGreenContainer = Color(0xFFE1F5EB)
val WarningAmber = Color(0xFFC46D10)
val WarningAmberContainer = Color(0xFFFFF3DF)
val DangerRed = Color(0xFFC62828)
val DangerRedContainer = Color(0xFFFFE5E4)

val HeroTealBrush = Brush.linearGradient(
    colors = listOf(
        Color(0xFF0A2920),
        Color(0xFF0F3B2E),
        Color(0xFF165240)
    )
)

val PrimaryActionBrush = Brush.horizontalGradient(
    colors = listOf(
        Color(0xFF0D3328),
        Color(0xFF145341),
        Color(0xFF1B6A53)
    )
)

val AiryHeaderBrush = Brush.verticalGradient(
    colors = listOf(
        Color(0xFFFFFFFF),
        Color(0xFFF9FAFB)
    )
)

val ProfileColorPalette: List<Pair<String, Long>> = listOf(
    "أخضر غابات" to 0xFF145341,
    "أزرق ملكي" to 0xFF1E5FA8,
    "برتقالي دافئ" to 0xFFE86C1F,
    "بنفسجي هادئ" to 0xFF6B47A8,
    "عنبر ذهبي" to 0xFFC87A19,
    "زمردي ناعم" to 0xFF1E7A5F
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
