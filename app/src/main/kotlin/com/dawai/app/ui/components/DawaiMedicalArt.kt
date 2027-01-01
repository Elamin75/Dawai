package com.dawai.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Elderly
import androidx.compose.material.icons.rounded.ElderlyWoman
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Face3
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dawai.app.alarm.DayPeriodArabic
import com.dawai.app.data.ai.MedicationForm
import com.dawai.app.ui.theme.DeepClinicalTeal
import com.dawai.app.ui.theme.HairlineBorder
import com.dawai.app.ui.theme.NeutralPillBg
import com.dawai.app.ui.theme.PureCardSurface
import com.dawai.app.ui.theme.SurfaceVariantTint
import com.dawai.app.ui.theme.TangerineAccent
import com.dawai.app.ui.theme.TealPrimary
import com.dawai.app.ui.theme.TextPrimaryDark
import com.dawai.app.ui.theme.TextSecondaryMuted

/**
 * Bespoke vector-drawn medical dosage illustration (zero raw Unicode emojis).
 */
@Composable
fun MedicationFormIllustration(
    form: MedicationForm,
    accent: Color,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp
) {
    val softBg = accent.copy(alpha = 0.11f)
    val borderColor = accent.copy(alpha = 0.22f)

    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(size * 0.30f),
        color = softBg,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Canvas(
            modifier = Modifier
                .size(size)
                .padding(size * 0.18f)
        ) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f

            when (form) {
                MedicationForm.CAPSULE -> {
                    rotate(-35f, pivot = Offset(cx, cy)) {
                        val capW = w * 0.44f
                        val capH = h * 0.84f
                        val left = cx - capW / 2f
                        val top = cy - capH / 2f
                        // Top colored half
                        drawRoundRect(
                            color = accent,
                            topLeft = Offset(left, top),
                            size = Size(capW, capH),
                            cornerRadius = CornerRadius(capW / 2f, capW / 2f)
                        )
                        // Bottom pearl half overlay
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(left, cy),
                            size = Size(capW, capH / 2f),
                            cornerRadius = CornerRadius(capW / 2f, capW / 2f)
                        )
                        // Crisp outline
                        drawRoundRect(
                            color = accent.copy(alpha = 0.85f),
                            topLeft = Offset(left, top),
                            size = Size(capW, capH),
                            cornerRadius = CornerRadius(capW / 2f, capW / 2f),
                            style = Stroke(width = w * 0.055f)
                        )
                        // Center seam
                        drawLine(
                            color = accent.copy(alpha = 0.85f),
                            start = Offset(left, cy),
                            end = Offset(left + capW, cy),
                            strokeWidth = w * 0.05f
                        )
                        // Specular highlight
                        drawLine(
                            color = Color.White.copy(alpha = 0.55f),
                            start = Offset(left + capW * 0.28f, top + capH * 0.16f),
                            end = Offset(left + capW * 0.28f, cy - capH * 0.08f),
                            strokeWidth = w * 0.06f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                MedicationForm.TABLET -> {
                    val r = w * 0.40f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White, accent.copy(alpha = 0.22f)),
                            center = Offset(cx - r * 0.25f, cy - r * 0.25f),
                            radius = r * 1.4f
                        ),
                        radius = r,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = accent,
                        radius = r,
                        center = Offset(cx, cy),
                        style = Stroke(width = w * 0.065f)
                    )
                    // Score line across the tablet
                    rotate(-28f, pivot = Offset(cx, cy)) {
                        drawLine(
                            color = accent.copy(alpha = 0.75f),
                            start = Offset(cx - r * 0.72f, cy),
                            end = Offset(cx + r * 0.72f, cy),
                            strokeWidth = w * 0.06f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                MedicationForm.SYRUP -> {
                    // Cap
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(cx - w * 0.18f, h * 0.06f),
                        size = Size(w * 0.36f, h * 0.16f),
                        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
                    )
                    // Bottle body
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(cx - w * 0.30f, h * 0.24f),
                        size = Size(w * 0.60f, h * 0.68f),
                        cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
                    )
                    // Liquid level
                    drawRoundRect(
                        color = accent.copy(alpha = 0.28f),
                        topLeft = Offset(cx - w * 0.26f, h * 0.50f),
                        size = Size(w * 0.52f, h * 0.38f),
                        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
                    )
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(cx - w * 0.30f, h * 0.24f),
                        size = Size(w * 0.60f, h * 0.68f),
                        cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                        style = Stroke(width = w * 0.06f)
                    )
                    // Plus sign on bottle label
                    drawLine(accent, Offset(cx - w * 0.10f, h * 0.48f), Offset(cx + w * 0.10f, h * 0.48f), w * 0.055f, StrokeCap.Round)
                    drawLine(accent, Offset(cx, h * 0.38f), Offset(cx, h * 0.58f), w * 0.055f, StrokeCap.Round)
                }

                MedicationForm.DROPS -> {
                    val dropPath = Path().apply {
                        moveTo(cx, h * 0.10f)
                        cubicTo(cx + w * 0.34f, h * 0.48f, cx + w * 0.36f, h * 0.88f, cx, h * 0.90f)
                        cubicTo(cx - w * 0.36f, h * 0.88f, cx - w * 0.34f, h * 0.48f, cx, h * 0.10f)
                        close()
                    }
                    drawPath(dropPath, color = accent.copy(alpha = 0.22f))
                    drawPath(dropPath, color = accent, style = Stroke(width = w * 0.065f))
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f),
                        radius = w * 0.07f,
                        center = Offset(cx - w * 0.10f, h * 0.60f)
                    )
                }

                MedicationForm.INJECTION -> {
                    rotate(-40f, pivot = Offset(cx, cy)) {
                        // Barrel
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(cx - w * 0.14f, h * 0.24f),
                            size = Size(w * 0.28f, h * 0.48f),
                            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
                        )
                        drawRoundRect(
                            color = accent,
                            topLeft = Offset(cx - w * 0.14f, h * 0.24f),
                            size = Size(w * 0.28f, h * 0.48f),
                            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
                            style = Stroke(width = w * 0.055f)
                        )
                        // Needle
                        drawLine(accent, Offset(cx, h * 0.04f), Offset(cx, h * 0.24f), w * 0.05f, StrokeCap.Round)
                        // Plunger
                        drawLine(accent, Offset(cx, h * 0.72f), Offset(cx, h * 0.90f), w * 0.06f, StrokeCap.Round)
                        drawLine(accent, Offset(cx - w * 0.16f, h * 0.90f), Offset(cx + w * 0.16f, h * 0.90f), w * 0.065f, StrokeCap.Round)
                    }
                }

                MedicationForm.CREAM -> {
                    rotate(-25f, pivot = Offset(cx, cy)) {
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(cx - w * 0.22f, h * 0.18f),
                            size = Size(w * 0.44f, h * 0.56f),
                            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
                        )
                        drawRoundRect(
                            color = accent,
                            topLeft = Offset(cx - w * 0.22f, h * 0.18f),
                            size = Size(w * 0.44f, h * 0.56f),
                            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                            style = Stroke(width = w * 0.06f)
                        )
                        drawRoundRect(
                            color = accent,
                            topLeft = Offset(cx - w * 0.12f, h * 0.74f),
                            size = Size(w * 0.24f, h * 0.16f),
                            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                        )
                    }
                }

                MedicationForm.INHALER -> {
                    drawRoundRect(
                        color = accent.copy(alpha = 0.2f),
                        topLeft = Offset(cx - w * 0.16f, h * 0.12f),
                        size = Size(w * 0.34f, h * 0.56f),
                        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
                    )
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(cx - w * 0.16f, h * 0.12f),
                        size = Size(w * 0.34f, h * 0.56f),
                        cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                        style = Stroke(width = w * 0.06f)
                    )
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(cx - w * 0.34f, h * 0.58f),
                        size = Size(w * 0.52f, h * 0.24f),
                        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
                    )
                }

                MedicationForm.SACHET, MedicationForm.OTHER -> {
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(w * 0.14f, h * 0.16f),
                        size = Size(w * 0.72f, h * 0.68f),
                        cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
                    )
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(w * 0.14f, h * 0.16f),
                        size = Size(w * 0.72f, h * 0.68f),
                        cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                        style = Stroke(width = w * 0.06f)
                    )
                    drawLine(accent, Offset(cx - w * 0.14f, cy), Offset(cx + w * 0.14f, cy), w * 0.065f, StrokeCap.Round)
                    drawLine(accent, Offset(cx, cy - h * 0.14f), Offset(cx, cy + h * 0.14f), w * 0.065f, StrokeCap.Round)
                }
            }
        }
    }
}

/**
 * Maps both modern vector avatar keys (`self`, `mother`, `father`, ...) and legacy emoji strings
 * to crisp Material Rounded vector icons (zero Unicode emojis rendered).
 */
fun resolveProfileAvatarIcon(avatarKeyOrLegacy: String): ImageVector = when (avatarKeyOrLegacy.trim()) {
    "mother", "👵" -> Icons.Rounded.Favorite
    "father", "👴" -> Icons.Rounded.Elderly
    "elder_f" -> Icons.Rounded.ElderlyWoman
    "elder_m" -> Icons.Rounded.Elderly
    "woman", "👩" -> Icons.Rounded.Face3
    "man", "👨" -> Icons.Rounded.Face
    "child", "👦", "👧", "👶" -> Icons.Rounded.ChildCare
    else -> Icons.Rounded.Person
}

@Composable
fun ProfileAvatarBadge(
    avatarKeyOrLegacy: String,
    name: String,
    accent: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    filled: Boolean = false
) {
    val bg = if (filled) accent else accent.copy(alpha = 0.13f)
    val fg = if (filled) Color.White else accent

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = resolveProfileAvatarIcon(avatarKeyOrLegacy),
            contentDescription = name,
            tint = fg,
            modifier = Modifier.size(size * 0.56f)
        )
    }
}

@Composable
fun PeriodVectorIcon(
    period: DayPeriodArabic,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    val icon = when (period) {
        DayPeriodArabic.MORNING -> Icons.Rounded.WbTwilight
        DayPeriodArabic.NOON -> Icons.Rounded.WbSunny
        DayPeriodArabic.EVENING -> Icons.Rounded.NightsStay
        DayPeriodArabic.NIGHT -> Icons.Rounded.Bedtime
    }
    Icon(
        imageVector = icon,
        contentDescription = period.title,
        tint = tint,
        modifier = modifier.size(size)
    )
}

@Composable
fun AdherenceRingGauge(
    taken: Int,
    total: Int,
    modifier: Modifier = Modifier,
    size: Dp = 76.dp
) {
    val targetProgress = if (total <= 0) 0f else (taken.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "adherence_ring"
    )
    val pct = (targetProgress * 100).toInt()

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokeWidth = 7.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(this.size.width - strokeWidth, this.size.height - strokeWidth)
            drawArc(
                color = Color.White.copy(alpha = 0.16f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            drawArc(
                color = TangerineAccent,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$pct%",
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                lineHeight = 20.sp
            )
            Text(
                text = "$taken/$total",
                color = Color.White.copy(alpha = 0.82f),
                fontSize = 11.sp,
                lineHeight = 13.sp
            )
        }
    }
}

@Composable
fun CustomSegmentedTabRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(50),
        color = NeutralPillBg
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { idx, label ->
                val isSelected = idx == selectedIndex
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .clickable { onSelect(idx) },
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) DeepClinicalTeal else Color.Transparent,
                    shadowElevation = if (isSelected) 1.dp else 0.dp
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) Color.White else TextSecondaryMuted,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

/**
 * Editorial Luminane-inspired section header with a warm tangerine accent dash and optional trailing link.
 */
@Composable
fun EyebrowSectionHeader(
    eyebrow: String,
    title: String,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(TangerineAccent)
                )
                Text(
                    text = eyebrow,
                    style = MaterialTheme.typography.labelMedium,
                    color = TangerineAccent,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimaryDark
            )
        }

        if (actionLabel != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .then(
                        if (onActionClick != null) Modifier.clickable(onClick = onActionClick) else Modifier
                    )
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (onActionClick != null) TealPrimary else TextSecondaryMuted
                )
                if (onActionClick != null) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = TealPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

/**
 * Subtle translucent botanical leaf & orbital arcs drawn behind the dark forest hero card.
 */
@Composable
fun BotanicalWatermarkCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawCircle(
            color = Color.White.copy(alpha = 0.05f),
            radius = h * 0.65f,
            center = Offset(w * 0.12f, h * 0.92f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.06f),
            radius = h * 0.42f,
            center = Offset(w * 0.12f, h * 0.92f),
            style = Stroke(width = 1.5.dp.toPx())
        )
        drawCircle(
            color = Color(0xFFF0741E).copy(alpha = 0.07f),
            radius = h * 0.36f,
            center = Offset(w * 0.92f, h * 0.08f)
        )
    }
}
