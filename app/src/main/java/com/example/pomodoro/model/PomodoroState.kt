package com.example.pomodoro.model

import java.util.Locale

enum class TimerPhase(val label: String, val subtitle: String) {
    FOCUS("專注", "保持專注，完成目前任務"),
    SHORT_BREAK("短休息", "起身活動一下，放鬆眼睛"),
    LONG_BREAK("長休息", "做得好！充分休息後再出發")
}

data class PomodoroSettings(
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val cyclesBeforeLongBreak: Int = 4,
    val autoStartNextPhase: Boolean = false,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true
) {
    fun durationMillisFor(phase: TimerPhase): Long = when (phase) {
        TimerPhase.FOCUS -> focusMinutes * 60_000L
        TimerPhase.SHORT_BREAK -> shortBreakMinutes * 60_000L
        TimerPhase.LONG_BREAK -> longBreakMinutes * 60_000L
    }
}

data class PomodoroUiState(
    val phase: TimerPhase = TimerPhase.FOCUS,
    val settings: PomodoroSettings = PomodoroSettings(),
    val totalMillis: Long = 25 * 60_000L,
    val remainingMillis: Long = 25 * 60_000L,
    val isRunning: Boolean = false,
    val completedFocusSessions: Int = 0
) {
    val progress: Float
        get() = if (totalMillis <= 0L) 0f else (remainingMillis.toFloat() / totalMillis.toFloat()).coerceIn(0f, 1f)

    val formattedTime: String
        get() {
            val totalSeconds = ((remainingMillis + 999L) / 1000L).coerceAtLeast(0L)
            val minutes = totalSeconds / 60L
            val seconds = totalSeconds % 60L
            return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
        }

    /**
     * Completed focus sessions within the current cycle (0..cyclesBeforeLongBreak).
     */
    val completedInCurrentCycle: Int
        get() {
            val cycles = settings.cyclesBeforeLongBreak.coerceAtLeast(1)
            val mod = completedFocusSessions % cycles
            return if (completedFocusSessions > 0 && mod == 0 && phase == TimerPhase.LONG_BREAK) {
                cycles
            } else {
                mod
            }
        }
}

data class PhaseCompletionEvent(
    val completedPhase: TimerPhase,
    val nextPhase: TimerPhase
)
