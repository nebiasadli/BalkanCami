package com.balkancami.app.presentation.qibla

import android.Manifest
import android.graphics.Paint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CompassCalibration
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balkancami.app.R
import com.balkancami.app.core.designsystem.BalkanCard
import com.balkancami.app.core.qibla.QiblaCalculator
import com.balkancami.app.core.designsystem.DiagnosticRow
import com.balkancami.app.core.designsystem.GoldSwitch
import com.balkancami.app.core.designsystem.PillTag
import com.balkancami.app.core.designsystem.balkanColors
import com.balkancami.app.presentation.common.BalkanSubScreen
import kotlin.math.cos
import kotlin.math.sin

/** Premium compass screen with a live rotation vector based heading. */
@Composable
fun QiblaScreen(
    onBack: () -> Unit,
    viewModel: QiblaViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = balkanColors

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { _ ->
        viewModel.refreshLocation()
    }

    val requestLocation: () -> Unit = {
        if (state.permissionDenied) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                )
            )
        } else {
            viewModel.refreshLocation()
        }
    }

    // Sensors and location listeners live exactly as long as the screen is in the foreground.
    DisposableEffect(Unit) {
        viewModel.startSensors()
        onDispose { viewModel.stopSensors() }
    }

    // An application context cannot read the display rotation, so the screen supplies it.
    val view = LocalView.current
    val displayRotation = view.display?.rotation ?: android.view.Surface.ROTATION_0
    LaunchedEffect(displayRotation) {
        viewModel.setDisplayRotation(displayRotation)
    }

    // Coming back from the system settings or from another app means a new position may exist;
    // leaving the foreground releases the compass and the location listeners immediately.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onResume()
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> viewModel.stopSensors()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BalkanSubScreen(
        title = stringResource(R.string.qibla_title),
        subtitle = stringResource(R.string.qibla_subtitle),
        onBack = onBack,
    ) {
        if (state.locating) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = colors.gold,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.qibla_locating),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
            }
        }

        if (state.permissionDenied) {
            LocationCard(
                text = stringResource(R.string.qibla_permission_required),
                actionText = stringResource(R.string.qibla_enable_location),
                onAction = requestLocation,
            )
        } else if (state.locationServicesDisabled) {
            LocationCard(
                text = stringResource(R.string.qibla_location_services_off),
                actionText = stringResource(R.string.qibla_open_settings),
                onAction = viewModel::openLocationSettings,
            )
        } else if (state.locationUnavailable && !state.locating) {
            LocationCard(
                text = stringResource(R.string.qibla_location_unavailable),
                actionText = stringResource(R.string.qibla_retry),
                onAction = requestLocation,
            )
        }

        BalkanCard(
            modifier = Modifier.fillMaxWidth(),
            highlighted = state.aligned,
            contentPadding = 18.dp,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
                contentAlignment = Alignment.Center,
            ) {
                QiblaCompass(
                    heading = state.heading,
                    qiblaBearing = state.qiblaBearing,
                    aligned = state.aligned,
                    showLiveDirection = state.hasSensor && state.heading != null,
                    modifier = Modifier.fillMaxSize(),
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = stringResource(R.string.qibla_kaaba),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textMuted,
                    )
                    Text(
                        text = state.qiblaBearing?.let { String.format("%.0f°", it) } ?: "--",
                        style = MaterialTheme.typography.displaySmall,
                        color = colors.goldLight,
                    )
                    if (state.aligned) {
                        Spacer(Modifier.height(4.dp))
                        PillTag(
                            text = stringResource(R.string.qibla_aligned),
                            emphasised = true,
                        )
                    }
                }
            }
        }

        if (state.bearingUndefined) {
            InfoBox(
                icon = Icons.Rounded.Warning,
                text = stringResource(R.string.qibla_bearing_undefined),
            )
        }
        when (state.blockReason) {
            com.balkancami.app.core.qibla.QiblaBlockReason.DEVICE_TILTED -> InfoBox(
                icon = Icons.Rounded.Warning,
                text = stringResource(R.string.qibla_hold_flat),
            )

            com.balkancami.app.core.qibla.QiblaBlockReason.MAGNETIC_INTERFERENCE -> InfoBox(
                icon = Icons.Rounded.Warning,
                text = stringResource(R.string.qibla_magnetic_interference),
            )

            com.balkancami.app.core.qibla.QiblaBlockReason.STALE_LOCATION -> InfoBox(
                icon = Icons.Rounded.Warning,
                text = stringResource(R.string.qibla_location_stale),
            )

            com.balkancami.app.core.qibla.QiblaBlockReason.IMPRECISE_LOCATION -> InfoBox(
                icon = Icons.Rounded.Warning,
                text = stringResource(R.string.qibla_location_imprecise),
            )

            else -> Unit
        }
        if (state.coarseLocation && state.hasLocation) {
            InfoBox(
                icon = Icons.Rounded.MyLocation,
                text = stringResource(R.string.qibla_coarse_location),
            )
        }
        if (!state.hasSensor) {
            InfoBox(
                icon = Icons.Rounded.CompassCalibration,
                text = stringResource(R.string.qibla_no_sensor_body),
            )
        }
        if (state.needsCalibration && state.hasSensor) {
            InfoBox(
                icon = Icons.Rounded.CompassCalibration,
                text = stringResource(R.string.qibla_calibration),
            )
        }

        BalkanCard(modifier = Modifier.fillMaxWidth()) {
            DiagnosticRow(
                label = stringResource(R.string.qibla_heading_label),
                value = state.heading?.let { String.format("%.0f°", it) }
                    ?: stringResource(R.string.qibla_heading_unknown),
            )
            DiagnosticRow(
                label = stringResource(R.string.qibla_accuracy_label),
                value = accuracyLabel(state.accuracy),
                good = state.accuracy >= 2 && state.heading != null,
            )
            DiagnosticRow(
                label = stringResource(R.string.qibla_position_label),
                value = if (state.latitude != null && state.longitude != null) {
                    String.format("%.4f, %.4f", state.latitude, state.longitude)
                } else {
                    stringResource(R.string.qibla_position_unknown)
                },
            )
            state.accuracyMeters?.let { meters ->
                DiagnosticRow(
                    label = stringResource(R.string.qibla_gps_accuracy_label),
                    value = String.format("±%.0f m", meters),
                    good = meters <= 100f,
                )
            }
            DiagnosticRow(
                label = stringResource(R.string.qibla_sensor_label),
                value = if (state.hasSensor) {
                    stringResource(R.string.qibla_sensor_available)
                } else {
                    stringResource(R.string.qibla_sensor_missing)
                },
                good = state.hasSensor,
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = { viewModel.refreshLocation() },
                    enabled = !state.locating,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = null,
                        tint = colors.gold,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.qibla_refresh_location),
                        color = colors.gold,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.qibla_vibration),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.weight(1f),
                )
                GoldSwitch(
                    checked = state.vibrationEnabled,
                    onCheckedChange = viewModel::setVibrationEnabled,
                )
            }
        }

        Text(
            text = stringResource(R.string.qibla_tolerance_note),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            modifier = Modifier.padding(4.dp),
        )
        Text(
            text = stringResource(R.string.qibla_note),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            modifier = Modifier.padding(4.dp),
        )
        Text(
            text = stringResource(
                R.string.qibla_prayer_note,
                state.qiblaBearing?.let { String.format("%.0f°", it) }.orEmpty(),
            ),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            modifier = Modifier.padding(4.dp),
        )
    }
}

/** Location permission / fix problem with a retry action. No fallback bearing is ever shown. */
@Composable
private fun LocationCard(
    text: String,
    actionText: String,
    onAction: () -> Unit,
) {
    val colors = balkanColors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.gold.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.MyLocation,
                contentDescription = null,
                tint = colors.gold,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
        TextButton(onClick = onAction, modifier = Modifier.align(Alignment.End)) {
            Text(text = actionText, color = colors.gold)
        }
    }
}

@Composable
private fun InfoBox(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    val colors = balkanColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceElevated)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.gold,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun accuracyLabel(accuracy: Int): String = when {
    accuracy >= 3 -> stringResource(R.string.qibla_accuracy_high)
    accuracy == 2 -> stringResource(R.string.qibla_accuracy_medium)
    accuracy == 1 -> stringResource(R.string.qibla_accuracy_low)
    else -> stringResource(R.string.qibla_accuracy_unreliable)
}

/**
 * Compass face. The dial rotates against the device heading, the gold marker points at the qibla
 * bearing, and the fixed top notch is where the phone is pointing.
 */
@Composable
private fun QiblaCompass(
    heading: Float?,
    qiblaBearing: Double?,
    aligned: Boolean,
    showLiveDirection: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = balkanColors
    val dialRotation = if (showLiveDirection) -(heading ?: 0f) else 0f
    // Screen-relative angle: 0 means the top of the phone points at the Kaaba.
    val markerRotation = if (showLiveDirection) {
        QiblaCalculator.shortestAngleDifference(
            target = qiblaBearing ?: 0.0,
            current = heading?.toDouble() ?: 0.0,
        ).toFloat()
    } else {
        0f
    }
    val labelColor = colors.textSecondary.toArgb()
    val goldColor = colors.gold.toArgb()
    val gold = colors.gold
    val goldLight = colors.goldLight
    val background = colors.background
    val surface = colors.surface

    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(surface, background),
                center = center,
                radius = radius,
            ),
            radius = radius - 2f,
        )
        drawCircle(
            color = gold.copy(alpha = 0.7f),
            radius = radius - 4f,
            style = Stroke(width = 2.5f),
        )
        drawCircle(
            color = gold.copy(alpha = 0.18f),
            radius = radius - 14f,
            style = Stroke(width = 1f),
        )

        rotate(degrees = dialRotation, pivot = center) {
            // Tick marks
            for (i in 0 until 72) {
                val angle = Math.toRadians(i * 5.0 - 90.0)
                val isMajor = i % 9 == 0
                val outer = radius - 16f
                val inner = if (isMajor) radius - 34f else radius - 26f
                drawLine(
                    color = if (isMajor) goldLight.copy(alpha = 0.9f) else gold.copy(alpha = 0.35f),
                    start = Offset(
                        center.x + cos(angle).toFloat() * outer,
                        center.y + sin(angle).toFloat() * outer,
                    ),
                    end = Offset(
                        center.x + cos(angle).toFloat() * inner,
                        center.y + sin(angle).toFloat() * inner,
                    ),
                    strokeWidth = if (isMajor) 2.2f else 1.2f,
                    cap = StrokeCap.Round,
                )
            }

            // Cardinal labels
            val paint = Paint().apply {
                isAntiAlias = true
                textAlign = Paint.Align.CENTER
                textSize = radius * 0.13f
                typeface = android.graphics.Typeface.create(
                    android.graphics.Typeface.SERIF,
                    android.graphics.Typeface.BOLD,
                )
            }
            val labelRadius = radius - 56f
            val labels = listOf("N" to 0.0, "E" to 90.0, "S" to 180.0, "W" to 270.0)
            labels.forEach { (label, degrees) ->
                val angle = Math.toRadians(degrees - 90.0)
                paint.color = if (label == "N") goldColor else labelColor
                val x = center.x + cos(angle).toFloat() * labelRadius
                val y = center.y + sin(angle).toFloat() * labelRadius + paint.textSize / 3f
                drawContext.canvas.nativeCanvas.drawText(label, x, y, paint)
            }

        }

        // Qibla arrow, shown only while a live heading exists. Without a sensor no direction is
        // implied: the dial stays still and the numeric bearing remains visible.
        if (!showLiveDirection) return@Canvas
        rotate(degrees = markerRotation, pivot = center) {
            val markerLength = radius * 0.62f
            val markerWidth = radius * 0.11f
            val tip = Offset(center.x, center.y - markerLength)
            val left = Offset(center.x - markerWidth, center.y - markerLength + markerWidth * 2.4f)
            val right = Offset(center.x + markerWidth, center.y - markerLength + markerWidth * 2.4f)
            val arrow = Path().apply {
                moveTo(tip.x, tip.y)
                lineTo(right.x, right.y)
                lineTo(center.x, center.y - markerLength + markerWidth * 1.2f)
                lineTo(left.x, left.y)
                close()
            }
            drawPath(
                arrow,
                color = if (aligned) goldLight else colors.textPrimary.copy(alpha = 0.85f),
            )
            // Kaaba indicator
            val cubeSize = markerWidth * 1.1f
            drawRect(
                color = gold,
                topLeft = Offset(tip.x - cubeSize / 2f, tip.y - cubeSize * 1.9f),
                size = androidx.compose.ui.geometry.Size(cubeSize, cubeSize),
            )
        }

        // Fixed device heading notch (top of the phone)
        val notch = Path().apply {
            moveTo(center.x - 10f, center.y - radius + 4f)
            lineTo(center.x + 10f, center.y - radius + 4f)
            lineTo(center.x, center.y - radius + 22f)
            close()
        }
        drawPath(notch, color = goldLight)
    }
}
