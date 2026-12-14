package me.attos.mono.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.attos.mono.ui.theme.MonoColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Silky 60fps monochrome retro Reel-to-Reel Tape Deck + Dot-Matrix Audio Bars.
 * Spins continuously when playing, decelerates cleanly to a halt when paused,
 * and shows tape progress transferring visually from left reel to right reel.
 */
@Composable
fun RetroTapeDeck(
    isPlaying: Boolean,
    progress: Float,
    formatBadge: String,
    modifier: Modifier = Modifier
) {
    var angleDeg by remember { mutableFloatStateOf(0f) }
    var wavePhase by remember { mutableFloatStateOf(0f) }
    var energy by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    val targetEnergy = if (isPlaying) 1f else 0f
                    energy += (targetEnergy - energy) * (dt * 6f).coerceAtMost(1f)
                    if (energy > 0.005f) {
                        angleDeg = (angleDeg + dt * 95f * energy) % 360f
                        wavePhase = (wavePhase + dt * 6.5f * energy) % (2f * PI.toFloat() * 100f)
                    }
                }
                lastNanos = frameNanos
            }
            if (!isPlaying && energy <= 0.005f) {
                energy = 0f
                break
            }
        }
    }

    val clampedProgress = progress.coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(MonoColors.Surface1)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        // Minimalist retro deck status bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            if (isPlaying) MonoColors.AccentWhite else MonoColors.InkMuted
                        )
                )
                Text(
                    text = if (isPlaying) "PLAYING" else "STANDBY",
                    color = if (isPlaying) MonoColors.InkPrimary else MonoColors.InkMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
            Text(
                text = formatBadge.ifBlank { "MONO" },
                color = MonoColors.InkSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.6.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        // Retro Reel-to-Reel Canvas + Segmented Dot-Matrix VU
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(124.dp)
                .padding(top = 8.dp)
        ) {
            val w = size.width
            val h = size.height
            val centerY = h * 0.44f
            val leftX = w * 0.27f
            val rightX = w * 0.73f
            val maxReelR = (h * 0.34f).coerceAtMost(w * 0.16f)

            // Subtle cassette window frame
            drawRoundRect(
                color = MonoColors.Surface2,
                topLeft = Offset(w * 0.08f, centerY - maxReelR - 10f),
                size = Size(w * 0.84f, (maxReelR + 10f) * 2f),
                cornerRadius = CornerRadius(18f, 18f)
            )

            // Tape mass radii shift realistically with track progress
            val leftTapeR = maxReelR * (0.94f - 0.36f * clampedProgress)
            val rightTapeR = maxReelR * (0.58f + 0.36f * clampedProgress)

            // Connecting magnetic tape lines between reels
            val tapeYTop = centerY - maxReelR * 0.45f
            val tapeYBottom = centerY + maxReelR * 0.88f
            drawLine(
                color = Color(0xFF3E3E3E),
                start = Offset(leftX, centerY + leftTapeR * 0.85f),
                end = Offset(rightX, centerY + rightTapeR * 0.85f),
                strokeWidth = 2.2f
            )
            drawLine(
                color = Color(0xFF2A2A2A),
                start = Offset(leftX, tapeYTop),
                end = Offset(rightX, tapeYTop),
                strokeWidth = 1.4f
            )
            // Center tape head guide
            drawRoundRect(
                color = Color(0xFF262626),
                topLeft = Offset(w * 0.5f - 14f, tapeYBottom - 9f),
                size = Size(28f, 9f),
                cornerRadius = CornerRadius(4f, 4f)
            )

            // Left & Right spinning reels
            drawReel(
                center = Offset(leftX, centerY),
                outerR = maxReelR,
                tapeR = leftTapeR,
                angleDeg = angleDeg,
                active = energy > 0.05f
            )
            drawReel(
                center = Offset(rightX, centerY),
                outerR = maxReelR,
                tapeR = rightTapeR,
                angleDeg = angleDeg * 1.08f,
                active = energy > 0.05f
            )

            // Retro Dot-Matrix Monochrome Visualizer along bottom
            val barCount = 24
            val vizLeft = w * 0.08f
            val vizWidth = w * 0.84f
            val step = vizWidth / barCount
            val barW = step * 0.56f
            val baseY = h * 0.96f
            val maxBarH = h * 0.16f

            for (i in 0 until barCount) {
                val norm = i.toFloat() / (barCount - 1)
                val envelope = sin(norm * PI).toFloat()
                val wave1 = abs(sin(wavePhase + i * 0.55f))
                val wave2 = abs(cos(wavePhase * 0.73f - i * 0.37f))
                val dynamicLevel = (0.15f + 0.85f * (0.6f * wave1 + 0.4f * wave2) * envelope)
                val barH = (2.5f + maxBarH * dynamicLevel * energy).coerceAtLeast(2.5f)
                val x = vizLeft + i * step + (step - barW) / 2f
                val alpha = 0.22f + 0.78f * energy * (0.4f + 0.6f * dynamicLevel)

                drawRoundRect(
                    color = MonoColors.AccentWhite.copy(alpha = alpha),
                    topLeft = Offset(x, baseY - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(2f, 2f)
                )
            }
        }
    }
}

private fun DrawScope.drawReel(
    center: Offset,
    outerR: Float,
    tapeR: Float,
    angleDeg: Float,
    active: Boolean
) {
    // Magnetic tape spool thickness
    drawCircle(
        color = Color(0xFF1E1E1E),
        radius = tapeR,
        center = center
    )
    // Outer metal rim
    drawCircle(
        color = if (active) Color(0xFFE8E8E8) else Color(0xFF666666),
        radius = outerR,
        center = center,
        style = Stroke(width = 2.4f)
    )
    // Inner hub ring
    val hubR = outerR * 0.34f
    drawCircle(
        color = MonoColors.Black,
        radius = hubR,
        center = center
    )
    drawCircle(
        color = if (active) MonoColors.AccentWhite else Color(0xFF7A7A7A),
        radius = hubR,
        center = center,
        style = Stroke(width = 2.2f)
    )
    // 3 classic retro spokes rotating with angleDeg
    for (spoke in 0 until 3) {
        val rad = ((angleDeg + spoke * 120f) * PI / 180.0).toFloat()
        val start = Offset(
            center.x + cos(rad) * (hubR * 1.05f),
            center.y + sin(rad) * (hubR * 1.05f)
        )
        val end = Offset(
            center.x + cos(rad) * (outerR * 0.86f),
            center.y + sin(rad) * (outerR * 0.86f)
        )
        drawLine(
            color = if (active) MonoColors.AccentWhite else Color(0xFF787878),
            start = start,
            end = end,
            strokeWidth = 3.2f,
            cap = StrokeCap.Round
        )
    }
    // Center spindle dot
    drawCircle(
        color = if (active) MonoColors.AccentWhite else Color(0xFF555555),
        radius = 3.2f,
        center = center
    )
}
