package com.example.pomodoro.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.pomodoro.model.TimerPhase

data class PhaseColors(
    val accent: Color,
    val container: Color,
    val onAccent: Color
)

@Composable
fun phaseColorsFor(phase: TimerPhase, darkTheme: Boolean = isSystemInDarkTheme()): PhaseColors {
    return if (darkTheme) {
        when (phase) {
            TimerPhase.FOCUS -> PhaseColors(
                accent = Color(0xFFFF6F61),
                container = Color(0xFF3D1E1B),
                onAccent = Color(0xFF2B0B08)
            )
            TimerPhase.SHORT_BREAK -> PhaseColors(
                accent = Color(0xFF56C9B0),
                container = Color(0xFF16352E),
                onAccent = Color(0xFF04261F)
            )
            TimerPhase.LONG_BREAK -> PhaseColors(
                accent = Color(0xFF7CA4FF),
                container = Color(0xFF1A2847),
                onAccent = Color(0xFF0B1C40)
            )
        }
    } else {
        when (phase) {
            TimerPhase.FOCUS -> PhaseColors(
                accent = Color(0xFFD94436),
                container = Color(0xFFFFEAE7),
                onAccent = Color.White
            )
            TimerPhase.SHORT_BREAK -> PhaseColors(
                accent = Color(0xFF2A8573),
                container = Color(0xFFE3F5F1),
                onAccent = Color.White
            )
            TimerPhase.LONG_BREAK -> PhaseColors(
                accent = Color(0xFF3A66CC),
                container = Color(0xFFE6EEFF),
                onAccent = Color.White
            )
        }
    }
}

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFFD94436),
    onPrimary = Color.White,
    background = Color(0xFFFCFAF8),
    surface = Color(0xFFFCFAF8),
    surfaceVariant = Color(0xFFF2ECE8),
    onBackground = Color(0xFF1E1B1A),
    onSurface = Color(0xFF1E1B1A),
    onSurfaceVariant = Color(0xFF5F5652)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFF6F61),
    onPrimary = Color(0xFF2B0B08),
    background = Color(0xFF141212),
    surface = Color(0xFF1C1919),
    surfaceVariant = Color(0xFF2A2524),
    onBackground = Color(0xFFF4EFEA),
    onSurface = Color(0xFFF4EFEA),
    onSurfaceVariant = Color(0xFFB8AEA8)
)

@Composable
fun PomodoroTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        content = content
    )
}
