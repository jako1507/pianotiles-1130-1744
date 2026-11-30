package uz.javohir.pianotiles.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object Palette {
    val BgTop = Color(0xFF0B1020)
    val BgBottom = Color(0xFF1B1F3B)
    val Accent = Color(0xFF38BDF8)
    val Indigo = Color(0xFF6366F1)
    val Violet = Color(0xFF8B5CF6)
    val Danger = Color(0xFFEF4444)
    val Gold = Color(0xFFFBBF24)
    val Surface = Color(0xFF111827)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
}

private val PianoColorScheme = darkColorScheme(
    primary = Palette.Accent,
    onPrimary = Color(0xFF04202E),
    secondary = Palette.Violet,
    background = Palette.BgTop,
    onBackground = Palette.TextPrimary,
    surface = Palette.Surface,
    onSurface = Palette.TextPrimary,
    error = Palette.Danger
)

@Composable
fun PianoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PianoColorScheme,
        content = content
    )
}
