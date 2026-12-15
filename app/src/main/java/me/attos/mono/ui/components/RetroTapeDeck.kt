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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.attos.mono.ui.theme.MonoColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

// Retro 4-color palette strictly scoped to the pixel-art cassette
private object CassettePalette {
    val Red = Color(0xFFE53935)
    val Yellow = Color(0xFFFDD835)
    val Green = Color(0xFF43A047)
    val Blue = Color(0xFF1E88E5)

    val ShellDark = Color(0xFF1A1A1A)
    val ShellMid = Color(0xFF262626)
    val ShellBorder = Color(0xFF3A3A3A)
    val ShellBay = Color(0xFF121212)
    val LabelCream = Color(0xFFEDEBE4)
    val LabelInk = Color(0xFF161616)
    val WindowBg = Color(0xFF090909)
    val TapeSpool = Color(0xFF2B221E)
    val TapeSpoolRing = Color(0xFF3A2F29)
    val ReelWhite = Color(0xFFF4F4F4)
    val ReelIdle = Color(0xFF8C8C8C)
    val Screw = Color(0xFF707070)
}

/**
 * Authentic 1980s Retro Pixel-Art Compact Cassette rendered on a crisp pixel grid at 60fps.
 * Uses the exact Green / Red / Blue / Yellow retro palette strictly inside the cassette,
 * while the rest of Mono remains pure AMOLED monochrome.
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
                        angleDeg = (angleDeg + dt * 110f * energy) % 360f
                        wavePhase = (wavePhase + dt * 7.2f * energy) % (2f * PI.toFloat() * 100f)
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
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        // Minimalist monochrome top status strip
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
                    text = if (isPlaying) "PLAY · SIDE A" else "STANDBY · SIDE A",
                    color = if (isPlaying) MonoColors.InkPrimary else MonoColors.InkMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.8.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
            Text(
                text = formatBadge.ifBlank { "C-90" },
                color = MonoColors.InkSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.5.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        // Pixel-Art 1980s Compact Cassette Canvas (64 x 40 virtual pixel grid)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp)
                .padding(top = 8.dp)
        ) {
            val cols = 64
            val rows = 40
            val px = minOf(size.width / cols, size.height / rows)
            val ox = (size.width - cols * px) / 2f
            val oy = (size.height - rows * px) / 2f

            fun pxRect(x: Int, y: Int, w: Int, h: Int, color: Color) {
                drawRect(
                    color = color,
                    topLeft = Offset(ox + x * px, oy + y * px),
                    size = Size(w * px + 0.5f, h * px + 0.5f)
                )
            }

            // 1. Cassette outer pixelated shell (chamfered corners)
            pxRect(2, 0, 60, 1, CassettePalette.ShellBorder)
            pxRect(1, 1, 62, 1, CassettePalette.ShellBorder)
            pxRect(0, 2, 64, 36, CassettePalette.ShellBorder)
            pxRect(1, 38, 62, 1, CassettePalette.ShellBorder)
            pxRect(2, 39, 60, 1, CassettePalette.ShellBorder)

            // Inner shell body
            pxRect(2, 1, 60, 38, CassettePalette.ShellDark)
            pxRect(1, 2, 62, 36, CassettePalette.ShellDark)
            // Subtle top highlight bevel
            pxRect(3, 2, 58, 1, CassettePalette.ShellMid)

            // 2. Four corner pixel screws
            drawPixelScrew(ox, oy, px, 3, 3)
            drawPixelScrew(ox, oy, px, 59, 3)
            drawPixelScrew(ox, oy, px, 3, 35)
            drawPixelScrew(ox, oy, px, 59, 35)

            // 3. Vintage Sticker Label Area (x=5..58, y=4..29)
            pxRect(6, 4, 52, 25, CassettePalette.LabelCream)
            pxRect(5, 5, 54, 23, CassettePalette.LabelCream)

            // Top thin writing lines on vintage sticker
            pxRect(13, 6, 44, 1, Color(0xFFD2CFC5))
            pxRect(13, 8, 44, 1, Color(0xFFD2CFC5))

            // Side "A" pixel badge (top-left of label)
            pxRect(7, 5, 5, 5, CassettePalette.LabelInk)
            // Pixel letter 'A' inside badge
            pxRect(9, 6, 1, 1, CassettePalette.LabelCream)
            pxRect(8, 7, 1, 2, CassettePalette.LabelCream)
            pxRect(10, 7, 1, 2, CassettePalette.LabelCream)
            pxRect(8, 8, 3, 1, CassettePalette.LabelCream)

            // 4. ICONIC 4-COLOR RETRO STRIPES (Red, Yellow, Green, Blue)
            // Classic 80s horizontal color bands running across the cassette label
            pxRect(5, 11, 54, 3, CassettePalette.Red)
            pxRect(5, 14, 54, 3, CassettePalette.Yellow)
            pxRect(5, 17, 54, 3, CassettePalette.Green)
            pxRect(5, 20, 54, 3, CassettePalette.Blue)
            // Dark separator below stripes
            pxRect(5, 23, 54, 6, CassettePalette.ShellMid)

            // 5. Central Recessed Tape Window (x=12..51, y=13..26)
            pxRect(13, 12, 38, 15, CassettePalette.ShellDark)
            pxRect(14, 13, 36, 13, CassettePalette.WindowBg)

            // Magnetic tape spools (left shrinks as progress increases, right grows)
            val leftCenterX = ox + 21.5f * px
            val rightCenterX = ox + 42.5f * px
            val reelCenterY = oy + 19.5f * px

            val leftTapeRadiusPx = (6.2f - 2.0f * clampedProgress) * px
            val rightTapeRadiusPx = (4.2f + 2.0f * clampedProgress) * px

            drawPixelCircle(leftCenterX, reelCenterY, leftTapeRadiusPx, px, CassettePalette.TapeSpool)
            drawPixelCircle(leftCenterX, reelCenterY, leftTapeRadiusPx - px * 0.7f, px, CassettePalette.TapeSpoolRing)
            drawPixelCircle(rightCenterX, reelCenterY, rightTapeRadiusPx, px, CassettePalette.TapeSpool)
            drawPixelCircle(rightCenterX, reelCenterY, rightTapeRadiusPx - px * 0.7f, px, CassettePalette.TapeSpoolRing)

            // Center clear window bridge & scale ticks between reels
            pxRect(27, 16, 10, 7, CassettePalette.WindowBg)
            pxRect(27, 15, 10, 1, CassettePalette.ShellBorder)
            pxRect(27, 23, 10, 1, CassettePalette.ShellBorder)
            // Tiny tape progress marker inside center bridge
            val markerX = 28 + (clampedProgress * 7f).toInt().coerceIn(0, 7)
            pxRect(28, 19, 8, 1, Color(0xFF303030))
            pxRect(markerX, 18, 1, 3, CassettePalette.Yellow)

            // Rotating 6-tooth pixel-art cassette reels (left & right)
            val reelColor = if (energy > 0.05f) CassettePalette.ReelWhite else CassettePalette.ReelIdle
            drawPixelReelHub(leftCenterX, reelCenterY, px, angleDeg, reelColor)
            drawPixelReelHub(rightCenterX, reelCenterY, px, angleDeg * 1.07f, reelColor)

            // 6. Mini 4-Color Retro Pixel VU Bars inside lower label strip (y=24..28)
            val vuCols = 16
            val vuStartX = 16
            for (i in 0 until vuCols) {
                val norm = i.toFloat() / (vuCols - 1)
                val env = sin(norm * PI).toFloat()
                val w1 = abs(sin(wavePhase + i * 0.62f))
                val w2 = abs(cos(wavePhase * 0.81f - i * 0.41f))
                val level = ((0.18f + 0.82f * (0.6f * w1 + 0.4f * w2) * env) * energy)
                val litPixels = floor(level * 4.2f).toInt().coerceIn(0, 4)
                val x = vuStartX + i * 2
                // Unlit base pixel
                pxRect(x, 28, 1, 1, Color(0xFF2E2E2E))
                for (step in 0 until litPixels) {
                    val segColor = when (step) {
                        0 -> CassettePalette.Green
                        1 -> CassettePalette.Yellow
                        2 -> CassettePalette.Red
                        else -> CassettePalette.Blue
                    }
                    pxRect(x, 28 - step, 1, 1, segColor)
                }
            }

            // 7. Classic Trapezoidal Bottom Tape-Head Bay (y=31..39)
            pxRect(14, 31, 36, 1, CassettePalette.ShellBorder)
            pxRect(13, 32, 38, 1, CassettePalette.ShellBorder)
            pxRect(12, 33, 40, 6, CassettePalette.ShellBay)
            pxRect(13, 32, 38, 7, CassettePalette.ShellBay)
            pxRect(14, 31, 36, 1, CassettePalette.ShellMid)

            // Capstan & guide holes in bottom trapezoid (authentic cassette detail)
            pxRect(17, 34, 3, 3, CassettePalette.WindowBg) // left capstan
            pxRect(44, 34, 3, 3, CassettePalette.WindowBg) // right capstan
            pxRect(24, 35, 2, 2, CassettePalette.WindowBg) // left guide pin
            pxRect(38, 35, 2, 2, CassettePalette.WindowBg) // right guide pin
            pxRect(30, 35, 4, 2, CassettePalette.ShellBorder) // center head pad
            // Tiny center bottom screw
            pxRect(31, 32, 2, 2, CassettePalette.Screw)
        }
    }
}

private fun DrawScope.drawPixelScrew(ox: Float, oy: Float, px: Float, x: Int, y: Int) {
    drawRect(
        color = CassettePalette.Screw,
        topLeft = Offset(ox + x * px, oy + y * px),
        size = Size(2 * px, 2 * px)
    )
    drawRect(
        color = CassettePalette.ShellDark,
        topLeft = Offset(ox + (x + 0.5f) * px, oy + (y + 0.5f) * px),
        size = Size(px, px)
    )
}

private fun DrawScope.drawPixelCircle(
    cx: Float,
    cy: Float,
    radius: Float,
    px: Float,
    color: Color
) {
    val steps = (radius / px).toInt().coerceAtLeast(1)
    for (dy in -steps..steps) {
        for (dx in -steps..steps) {
            val distSq = (dx * px) * (dx * px) + (dy * px) * (dy * px)
            if (distSq <= radius * radius) {
                drawRect(
                    color = color,
                    topLeft = Offset(cx + dx * px - px / 2f, cy + dy * px - px / 2f),
                    size = Size(px + 0.5f, px + 0.5f)
                )
            }
        }
    }
}

private fun DrawScope.drawPixelReelHub(
    cx: Float,
    cy: Float,
    px: Float,
    angleDeg: Float,
    color: Color
) {
    // Hub outer ring (pixelated)
    drawPixelCircle(cx, cy, 3.1f * px, px, color)
    drawPixelCircle(cx, cy, 2.0f * px, px, CassettePalette.WindowBg)

    // 6 classic cassette hub teeth rotating at angleDeg
    for (i in 0 until 6) {
        val rad = ((angleDeg + i * 60f) * PI / 180.0).toFloat()
        val tx = cx + cos(rad) * 1.4f * px
        val ty = cy + sin(rad) * 1.4f * px
        drawRect(
            color = color,
            topLeft = Offset(tx - px * 0.45f, ty - px * 0.45f),
            size = Size(px * 0.9f, px * 0.9f)
        )
    }
}
