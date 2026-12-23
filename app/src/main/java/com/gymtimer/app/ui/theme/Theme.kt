package com.gymtimer.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object GymColors {
    val Background = Color(0xFF0A0D14)
    val Surface = Color(0xFF131823)
    val SurfaceElevated = Color(0xFF1A2130)
    val CardBorder = Color(0xFF253044)
    val TrackBackground = Color(0xFF1E2738)

    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)

    val WorkAccent = Color(0xFFC8FF2E)        // Volt Lime
    val ShortRestAccent = Color(0xFF38BDF8)   // Sky Cyan
    val LongRestAccent = Color(0xFFA78BFA)    // Soft Violet
    val DoneAccent = Color(0xFF34D399)        // Emerald
    val DangerAccent = Color(0xFFFB7185)      // Soft Rose
}

private val DarkColors = darkColorScheme(
    primary = GymColors.WorkAccent,
    onPrimary = Color(0xFF0A0D14),
    secondary = GymColors.ShortRestAccent,
    onSecondary = Color(0xFF0A0D14),
    tertiary = GymColors.LongRestAccent,
    onTertiary = Color(0xFF0A0D14),
    background = GymColors.Background,
    onBackground = GymColors.TextPrimary,
    surface = GymColors.Surface,
    onSurface = GymColors.TextPrimary,
    surfaceVariant = GymColors.SurfaceElevated,
    onSurfaceVariant = GymColors.TextSecondary,
    outline = GymColors.CardBorder,
    error = GymColors.DangerAccent
)

@Composable
fun GymTimerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        content = content
    )
}
