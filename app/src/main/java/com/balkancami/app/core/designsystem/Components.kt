package com.balkancami.app.core.designsystem

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

/** Background gradient plus the subtle Islamic geometric lattice used across the app. */
@Composable
fun IslamicBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = balkanColors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(colors.backgroundTop, colors.background, colors.background),
                )
            )
    ) {
        IslamicPattern(
            modifier = Modifier.fillMaxSize(),
            color = colors.gold,
            alpha = colors.patternAlpha,
        )
        content()
    }
}

@Composable
fun IslamicPattern(
    modifier: Modifier = Modifier,
    color: Color,
    alpha: Float,
    cell: Dp = 84.dp,
) {
    Canvas(modifier = modifier) {
        val step = cell.toPx()
        val radius = step * 0.42f
        val inner = radius * 0.56f
        val stroke = Stroke(width = 1.1f)
        val connectorStroke = Stroke(width = 0.9f)
        val starColor = color.copy(alpha = alpha)
        val connectorColor = color.copy(alpha = alpha * 0.8f)

        var row = 0
        var cy = -step / 2f
        while (cy < size.height + step) {
            var cx = if (row % 2 == 0) -step / 2f else 0f
            while (cx < size.width + step) {
                val star = Path()
                for (i in 0 until 16) {
                    val angle = (Math.PI / 8.0) * i - Math.PI / 2.0
                    val r = if (i % 2 == 0) radius else inner
                    val px = cx + cos(angle).toFloat() * r
                    val py = cy + sin(angle).toFloat() * r
                    if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
                }
                star.close()
                drawPath(star, color = starColor, style = stroke)

                // Small diamond between the stars keeps the lattice continuous.
                val d = inner * 0.42f
                val connector = Path().apply {
                    moveTo(cx, cy - d)
                    lineTo(cx + d, cy)
                    lineTo(cx, cy + d)
                    lineTo(cx - d, cy)
                    close()
                }
                drawPath(connector, color = connectorColor, style = connectorStroke)
                cx += step
            }
            cy += step
            row++
        }
    }
}

/** Standard rounded card with a fine gold hairline and natural shadow. */
@Composable
fun BalkanCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = balkanColors
    val shape = RoundedCornerShape(20.dp)
    val borderBrush = if (highlighted) {
        Brush.linearGradient(listOf(colors.goldLight, colors.gold, colors.goldDark))
    } else {
        Brush.linearGradient(listOf(colors.border, colors.border))
    }
    val background = if (highlighted) {
        Brush.verticalGradient(listOf(colors.cardTop, colors.card))
    } else {
        Brush.verticalGradient(listOf(colors.card, colors.surface))
    }
    val clickModifier = if (onClick != null) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    Column(
        modifier = modifier
            .clip(shape)
            .background(background)
            .border(if (highlighted) 1.4.dp else 1.dp, borderBrush, shape)
            .then(clickModifier)
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = balkanColors.textPrimary,
        )
        trailing?.invoke()
    }
}

@Composable
fun GoldDivider(modifier: Modifier = Modifier) {
    val colors = balkanColors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        colors.gold.copy(alpha = 0.55f),
                        Color.Transparent,
                    )
                )
            )
    )
}

/** Rounded chip with an icon and a short label. */
@Composable
fun PillTag(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    emphasised: Boolean = false,
) {
    val colors = balkanColors
    val bg = if (emphasised) colors.gold.copy(alpha = 0.18f) else colors.surfaceElevated
    val fg = if (emphasised) colors.goldLight else colors.textSecondary
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, if (emphasised) colors.gold.copy(alpha = 0.45f) else colors.border, CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = fg)
    }
}

/** Gold accented switch used for every notification and sound toggle. */
@Composable
fun GoldSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentDescription: String? = null,
) {
    val colors = balkanColors
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = colors.onGold,
            checkedTrackColor = colors.gold,
            checkedBorderColor = colors.goldDark,
            uncheckedThumbColor = colors.textSecondary,
            uncheckedTrackColor = colors.surface,
            uncheckedBorderColor = colors.border,
            disabledCheckedTrackColor = colors.gold.copy(alpha = 0.4f),
            disabledUncheckedTrackColor = colors.surface,
        ),
    )
}

/** A tappable settings row with a minimum 56 dp touch target. */
@Composable
fun SettingRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = balkanColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .then(
                if (onClick != null) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                }
            )
            .defaultMinSize(minHeight = 56.dp)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint ?: colors.gold,
                    modifier = Modifier.size(21.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
    }
}

/**
 * The circular countdown.
 *
 * The arc is drawn from the real time remaining, and the glow is layered rather than blurred so it
 * stays cheap to render on low end devices.
 */
@Composable
fun CountdownRing(
    progress: Float,
    nextPrayerLabel: String,
    countdown: String,
    prayerTime: String,
    modifier: Modifier = Modifier,
    animationsEnabled: Boolean = true,
) {
    val colors = balkanColors
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (animationsEnabled) tween(durationMillis = 900) else tween(0),
        label = "countdown-progress",
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = size.minDimension * 0.052f
            val inset = strokeWidth * 1.6f
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            val center = Offset(size.width / 2, size.height / 2)

            // Inner disc
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.background, colors.surface),
                    center = center,
                    radius = size.minDimension * 0.46f,
                ),
                radius = size.minDimension * 0.45f,
            )

            // Soft gold glow behind the progress arc
            drawArc(
                color = colors.gold.copy(alpha = 0.10f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth * 2.6f, cap = StrokeCap.Round),
            )

            // Track
            drawArc(
                color = colors.gold.copy(alpha = 0.18f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth * 0.5f, cap = StrokeCap.Round),
            )

            // Progress
            rotate(degrees = -90f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            colors.goldDark,
                            colors.gold,
                            colors.goldLight,
                            colors.gold,
                        )
                    ),
                    startAngle = 0f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }

            // Minute ticks
            val tickRadius = size.minDimension / 2 - strokeWidth * 0.05f
            for (i in 0 until 60) {
                val angle = Math.toRadians(i * 6.0 - 90.0)
                val isMajor = i % 5 == 0
                val length = if (isMajor) strokeWidth * 0.55f else strokeWidth * 0.28f
                val outer = Offset(
                    (center.x + cos(angle) * tickRadius).toFloat(),
                    (center.y + sin(angle) * tickRadius).toFloat(),
                )
                val inner = Offset(
                    (center.x + cos(angle) * (tickRadius - length)).toFloat(),
                    (center.y + sin(angle) * (tickRadius - length)).toFloat(),
                )
                drawLine(
                    color = colors.gold.copy(alpha = if (isMajor) 0.55f else 0.25f),
                    start = outer,
                    end = inner,
                    strokeWidth = if (isMajor) 1.6f else 1f,
                    cap = StrokeCap.Round,
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 24.dp),
        ) {
            Text(
                text = nextPrayerLabel,
                style = MaterialTheme.typography.titleSmall,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = countdown,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = if (countdown.length > 5) 42.sp else 50.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = colors.goldLight,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = prayerTime,
                style = MaterialTheme.typography.titleMedium,
                color = colors.gold,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Empty state card used when no calendar is available yet. */
@Composable
fun EmptyStateCard(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    BalkanCard(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = balkanColors.textPrimary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = balkanColors.textSecondary,
        )
        if (action != null) {
            Spacer(Modifier.height(12.dp))
            action()
        }
    }
}

/** Simple labelled value row for diagnostics screens. */
@Composable
fun DiagnosticRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    good: Boolean? = null,
) {
    val colors = balkanColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = when (good) {
                true -> colors.goldLight
                false -> Color(0xFFE8A0A0)
                null -> colors.textPrimary
            },
            textAlign = TextAlign.End,
        )
    }
}

/** Item used inside the compact "next actions" row at the bottom of the home screen. */
@Composable
fun ActionCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    emphasised: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = balkanColors
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(
                if (emphasised) {
                    Brush.horizontalGradient(listOf(colors.goldLight, colors.gold))
                } else {
                    Brush.horizontalGradient(listOf(colors.card, colors.surface))
                }
            )
            .border(1.dp, if (emphasised) colors.gold else colors.border, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .defaultMinSize(minHeight = 56.dp)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (emphasised) colors.onGold else colors.gold,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = if (emphasised) colors.onGold else colors.textPrimary,
        )
    }
}
