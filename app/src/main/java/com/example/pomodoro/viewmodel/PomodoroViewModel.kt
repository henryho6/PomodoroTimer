package com.example.pomodoro.viewmodel

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pomodoro.model.PhaseCompletionEvent
import com.example.pomodoro.model.PomodoroSettings
import com.example.pomodoro.model.PomodoroUiState
import com.example.pomodoro.model.TimerPhase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PomodoroViewModel(
    private val clockMillis: () -> Long,
    private val tickIntervalMs: Long = 100L
) : ViewModel() {

    constructor() : this(
        clockMillis = { SystemClock.elapsedRealtime() },
        tickIntervalMs = 100L
    )

    private val _uiState = MutableStateFlow(PomodoroUiState())
    val uiState: StateFlow<PomodoroUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<PhaseCompletionEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<PhaseCompletionEvent> = _events.asSharedFlow()

    private var timerJob: Job? = null

    fun toggleStartPause() {
        if (_uiState.value.isRunning) {
            pause()
        } else {
            start()
        }
    }

    fun start() {
        val current = _uiState.value
        if (current.isRunning) return

        val remaining = if (current.remainingMillis <= 0L) {
            current.settings.durationMillisFor(current.phase)
        } else {
            current.remainingMillis
        }

        val endTime = clockMillis() + remaining
        _uiState.update { it.copy(isRunning = true, remainingMillis = remaining) }

        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                val left = (endTime - clockMillis()).coerceAtLeast(0L)
                _uiState.update { it.copy(remainingMillis = left) }
                if (left <= 0L) {
                    onPhaseFinished()
                    break
                }
                delay(tickIntervalMs)
            }
        }
    }

    fun pause() {
        timerJob?.cancel()
        timerJob = null
        _uiState.update { it.copy(isRunning = false) }
    }

    fun reset() {
        pause()
        _uiState.update { state ->
            val duration = state.settings.durationMillisFor(state.phase)
            state.copy(totalMillis = duration, remainingMillis = duration)
        }
    }

    fun selectPhase(phase: TimerPhase) {
        pause()
        _uiState.update { state ->
            val duration = state.settings.durationMillisFor(phase)
            state.copy(
                phase = phase,
                totalMillis = duration,
                remainingMillis = duration
            )
        }
    }

    fun skipToNextPhase() {
        pause()
        val current = _uiState.value
        val nextPhase = computeNextPhase(
            currentPhase = current.phase,
            completedFocusSessions = current.completedFocusSessions,
            cyclesBeforeLongBreak = current.settings.cyclesBeforeLongBreak
        )
        val nextDuration = current.settings.durationMillisFor(nextPhase)
        _uiState.update {
            it.copy(
                phase = nextPhase,
                totalMillis = nextDuration,
                remainingMillis = nextDuration,
                isRunning = false
            )
        }
    }

    fun updateSettings(newSettings: PomodoroSettings) {
        val sanitized = newSettings.copy(
            focusMinutes = newSettings.focusMinutes.coerceIn(1, 120),
            shortBreakMinutes = newSettings.shortBreakMinutes.coerceIn(1, 60),
            longBreakMinutes = newSettings.longBreakMinutes.coerceIn(1, 90),
            cyclesBeforeLongBreak = newSettings.cyclesBeforeLongBreak.coerceIn(1, 10)
        )
        val wasRunning = _uiState.value.isRunning
        val currentPhase = _uiState.value.phase
        val oldDuration = _uiState.value.settings.durationMillisFor(currentPhase)
        val newDuration = sanitized.durationMillisFor(currentPhase)

        if (!wasRunning && oldDuration != newDuration) {
            _uiState.update {
                it.copy(
                    settings = sanitized,
                    totalMillis = newDuration,
                    remainingMillis = newDuration
                )
            }
        } else {
            _uiState.update { it.copy(settings = sanitized) }
        }
    }

    private fun onPhaseFinished() {
        timerJob = null
        val current = _uiState.value
        val newCompleted = if (current.phase == TimerPhase.FOCUS) {
            current.completedFocusSessions + 1
        } else {
            current.completedFocusSessions
        }
        val nextPhase = computeNextPhase(
            currentPhase = current.phase,
            completedFocusSessions = newCompleted,
            cyclesBeforeLongBreak = current.settings.cyclesBeforeLongBreak
        )
        val nextDuration = current.settings.durationMillisFor(nextPhase)

        _uiState.update {
            it.copy(
                phase = nextPhase,
                totalMillis = nextDuration,
                remainingMillis = nextDuration,
                isRunning = false,
                completedFocusSessions = newCompleted
            )
        }

        _events.tryEmit(
            PhaseCompletionEvent(
                completedPhase = current.phase,
                nextPhase = nextPhase
            )
        )

        if (current.settings.autoStartNextPhase) {
            start()
        }
    }

    private fun computeNextPhase(
        currentPhase: TimerPhase,
        completedFocusSessions: Int,
        cyclesBeforeLongBreak: Int
    ): TimerPhase = when (currentPhase) {
        TimerPhase.FOCUS -> {
            val cycles = cyclesBeforeLongBreak.coerceAtLeast(1)
            if (completedFocusSessions > 0 && completedFocusSessions % cycles == 0) {
                TimerPhase.LONG_BREAK
            } else {
                TimerPhase.SHORT_BREAK
            }
        }
        TimerPhase.SHORT_BREAK, TimerPhase.LONG_BREAK -> TimerPhase.FOCUS
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}
