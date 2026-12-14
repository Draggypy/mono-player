package me.attos.mono.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Monochrome AMOLED design system inspired by Libris Black:
 * Pure black (#000000) with layered tonal elevation (#101010 -> #161616 -> #1E1E1E),
 * zero chalky borders, high-contrast pure white primary accents.
 */
object MonoColors {
    val Black = Color(0xFF000000)
    val Surface1 = Color(0xFF101010)
    val Surface2 = Color(0xFF161616)
    val Surface3 = Color(0xFF1E1E1E)
    val Surface4 = Color(0xFF282828)
    val TrackLine = Color(0xFF303030)
    val SubtleLine = Color(0x18FFFFFF)

    val InkPrimary = Color(0xFFF4F4F4)
    val InkSecondary = Color(0xFFA0A0A0)
    val InkMuted = Color(0xFF6E6E6E)
    val AccentWhite = Color(0xFFFFFFFF)
}

private val MonoDarkColorScheme = darkColorScheme(
    primary = MonoColors.AccentWhite,
    onPrimary = MonoColors.Black,
    background = MonoColors.Black,
    onBackground = MonoColors.InkPrimary,
    surface = MonoColors.Surface1,
    onSurface = MonoColors.InkPrimary,
    surfaceVariant = MonoColors.Surface2,
    onSurfaceVariant = MonoColors.InkSecondary,
    outline = MonoColors.SubtleLine
)

@Composable
fun MonoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MonoDarkColorScheme,
        content = content
    )
}
