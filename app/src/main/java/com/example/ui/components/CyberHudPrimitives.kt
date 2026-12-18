package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NightPanel
import com.example.ui.theme.TextIce
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VoidObsidian
import kotlin.math.abs
import kotlin.math.sin

/**
 * Multi-layered cyberpunk frame with beveled corners, inner hairline,
 * corner reticle brackets, and subtle scanline atmosphere.
 */
@Composable
fun CyberPanel(
    modifier: Modifier = Modifier,
    accent: Color = NeonCyan,
    backgroundColor: Color = NightPanel.copy(alpha = 0.88f),
    cornerCut: Dp = 10.dp,
    showScanlines: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        color = backgroundColor,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        shape = CutCornerShape(cornerCut)
    ) {
        Box(
            modifier = Modifier.drawBehind {
                val w = size.width
                val h = size.height
                val b = 10.dp.toPx()

                // Subtle vertical cyber gradient
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.08f),
                            Color.Transparent,
                            accent.copy(alpha = 0.04f)
                        )
                    )
                )

                // Micro scanlines
                if (showScanlines) {
                    val step = 4.dp.toPx()
                    var y = 2f
                    while (y < h) {
                        drawLine(
                            color = VoidObsidian.copy(alpha = 0.20f),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1f
                        )
                        y += step
                    }
                }

                // Precision corner brackets
                val stroke = 2.dp.toPx()
                // Top-left
                drawLine(accent, Offset(0f, b), Offset(0f, 0f), stroke)
                drawLine(accent, Offset(0f, 0f), Offset(b, 0f), stroke)
                // Top-right
                drawLine(accent, Offset(w - b, 0f), Offset(w, 0f), stroke)
                drawLine(accent, Offset(w, 0f), Offset(w, b), stroke)
                // Bottom-left
                drawLine(accent, Offset(0f, h - b), Offset(0f, h), stroke)
                drawLine(accent, Offset(0f, h), Offset(b, h), stroke)
                // Bottom-right
                drawLine(accent, Offset(w - b, h), Offset(w, h), stroke)
                drawLine(accent, Offset(w, h - b), Offset(w, h), stroke)
            },
            content = content
        )
    }
}

/**
 * Segmented high-tech telemetry bar (for Hull, Thrusters, Faction Standing, Vehicle Specs).
 */
@Composable
fun SegmentedTelemetryBar(
    progress: Float,
    accent: Color,
    segments: Int = 14,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    criticalPulse: Boolean = false
) {
    val clamped = progress.coerceIn(0f, 1f)
    val transition = rememberInfiniteTransition(label = "bar_pulse")
    val pulse by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "pulse"
    )
    val activeAlpha = if (criticalPulse) pulse else 0.95f

    Canvas(modifier = modifier.height(height)) {
        val gap = 2.dp.toPx()
        val totalGap = gap * (segments - 1)
        val segW = ((size.width - totalGap) / segments).coerceAtLeast(2f)
        val filledCount = (clamped * segments).toInt()
        val partial = (clamped * segments) - filledCount

        for (i in 0 until segments) {
            val left = i * (segW + gap)
            val isFilled = i < filledCount
            val isPartial = i == filledCount && partial > 0.15f
            val color = when {
                isFilled -> accent.copy(alpha = activeAlpha)
                isPartial -> accent.copy(alpha = activeAlpha * 0.55f)
                else -> VoidObsidian.copy(alpha = 0.78f)
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(left, 0f),
                size = Size(segW, size.height),
                cornerRadius = CornerRadius(2f, 2f)
            )
            if (isFilled || isPartial) {
                drawLine(
                    color = TextIce.copy(alpha = 0.35f),
                    start = Offset(left + 1f, 1f),
                    end = Offset(left + segW - 1f, 1f),
                    strokeWidth = 1f
                )
            }
        }
    }
}

/**
 * Animated tactical compass tape along the top edge showing heading and objective bearing.
 */
@Composable
fun TacticalCompassTape(
    yawDeg: Float,
    objectiveBearingDeg: Float,
    hasObjective: Boolean,
    distanceMeters: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        color = NightPanel.copy(alpha = 0.80f),
        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.42f)),
        shape = CutCornerShape(6.dp),
        modifier = modifier
            .width(300.dp)
            .height(28.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val center = w / 2f
                val pxPerDeg = w / 120f // 120-deg visible arc

                // Subtle tick marks every 15 degrees
                val normYaw = ((yawDeg % 360f) + 360f) % 360f
                for (deg in 0 until 360 step 15) {
                    var diff = (deg - normYaw)
                    if (diff > 180f) diff -= 360f
                    if (diff < -180f) diff += 360f
                    if (abs(diff) <= 58f) {
                        val x = center + diff * pxPerDeg
                        val isCardinal = deg % 90 == 0
                        val tickH = if (isCardinal) h * 0.46f else h * 0.25f
                        drawLine(
                            color = if (isCardinal) NeonCyan else TextMuted.copy(alpha = 0.5f),
                            start = Offset(x, h - tickH),
                            end = Offset(x, h),
                            strokeWidth = if (isCardinal) 2f else 1.2f
                        )
                    }
                }

                // Objective bearing diamond
                if (hasObjective) {
                    val clampedBearing = objectiveBearingDeg.coerceIn(-55f, 55f)
                    val bx = center + clampedBearing * pxPerDeg
                    val path = Path().apply {
                        moveTo(bx, 4f)
                        lineTo(bx + 6f, h * 0.44f)
                        lineTo(bx, h * 0.78f)
                        lineTo(bx - 6f, h * 0.44f)
                        close()
                    }
                    drawPath(path, color = NeonMagenta)
                }

                // Center chevron indicator
                drawLine(
                    color = TextIce,
                    start = Offset(center, 0f),
                    end = Offset(center, 5f),
                    strokeWidth = 2f
                )
            }

            // Cardinal readout label at center-top
            val normYaw = (((yawDeg % 360f) + 360f) % 360f).toInt()
            val dirLabel = when {
                normYaw < 23 || normYaw >= 338 -> "N"
                normYaw < 68 -> "NE"
                normYaw < 113 -> "E"
                normYaw < 158 -> "SE"
                normYaw < 203 -> "S"
                normYaw < 248 -> "SW"
                normYaw < 293 -> "W"
                else -> "NW"
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$dirLabel $normYaw°",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan
                )
                if (hasObjective && distanceMeters >= 0) {
                    Text(
                        text = "OBJ ${distanceMeters}M",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonMagenta
                    )
                }
            }
        }
    }
}

/**
 * Animated voice-spectrum equalizer bars for live voice acting & radio chatter.
 */
@Composable
fun VoiceSpectrumVisualizer(
    isActive: Boolean,
    accent: Color,
    barCount: Int = 14,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "voice_eq")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "phase"
    )

    Canvas(modifier = modifier.height(22.dp)) {
        val gap = 2.dp.toPx()
        val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
        for (i in 0 until barCount) {
            val amp = if (isActive) {
                0.24f + 0.72f * abs(sin(phase * 1.4f + i * 0.75f))
            } else {
                0.14f
            }
            val barH = size.height * amp
            val left = i * (barW + gap)
            val top = (size.height - barH) / 2f
            drawRoundRect(
                color = if (isActive) accent else TextMuted.copy(alpha = 0.3f),
                topLeft = Offset(left, top),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }
    }
}

/**
 * Small labeled tactical key-value telemetry cell used across Pause, Title, and Cyber-Deck.
 */
@Composable
fun TelemetryStatCell(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = VoidObsidian.copy(alpha = 0.70f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        shape = CutCornerShape(6.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Text(text = value, style = MaterialTheme.typography.labelMedium, color = accent)
        }
    }
}

/**
 * Subtle animated cyber-grid & scanline backdrop layer for menus.
 */
@Composable
fun CyberGridBackdrop(
    accent: Color = NeonCyan,
    secondary: Color = NeonMagenta,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "grid_scan")
    val scanY by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "scanY"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cell = 36.dp.toPx()

        var x = 0f
        while (x < w) {
            drawLine(accent.copy(alpha = 0.06f), Offset(x, 0f), Offset(x, h), 1f)
            x += cell
        }
        var y = 0f
        while (y < h) {
            drawLine(accent.copy(alpha = 0.06f), Offset(0f, y), Offset(w, y), 1f)
            y += cell
        }

        // Moving horizontal holographic sweep line
        val sy = scanY * h
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, secondary.copy(alpha = 0.14f), Color.Transparent),
                startY = (sy - 40f).coerceAtLeast(0f),
                endY = (sy + 40f).coerceAtMost(h)
            ),
            topLeft = Offset(0f, (sy - 40f).coerceAtLeast(0f)),
            size = Size(w, 80f)
        )

        // Outer HUD border vignette accents
        drawRoundRect(
            color = accent.copy(alpha = 0.18f),
            topLeft = Offset(10f, 10f),
            size = Size((w - 20f).coerceAtLeast(1f), (h - 20f).coerceAtLeast(1f)),
            style = Stroke(width = 1.5f)
        )
    }
}
