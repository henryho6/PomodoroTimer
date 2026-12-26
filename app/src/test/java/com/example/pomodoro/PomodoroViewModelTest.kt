package com.example.pomodoro

import com.example.pomodoro.model.PomodoroSettings
import com.example.pomodoro.model.TimerPhase
import com.example.pomodoro.viewmodel.PomodoroViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PomodoroViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialStateIsFocus25Minutes() {
        val vm = PomodoroViewModel(clockMillis = { 0L })
        val state = vm.uiState.value

        assertEquals(TimerPhase.FOCUS, state.phase)
        assertEquals(25 * 60_000L, state.remainingMillis)
        assertEquals("25:00", state.formattedTime)
        assertFalse(state.isRunning)
        assertEquals(0, state.completedFocusSessions)
    }

    @Test
    fun countdownPauseAndResetWorkCorrectly() = runTest(testDispatcher) {
        val vm = PomodoroViewModel(
            clockMillis = { testScheduler.currentTime },
            tickIntervalMs = 100L
        )

        vm.toggleStartPause()
        assertTrue(vm.uiState.value.isRunning)

        advanceTimeBy(5_000L)
        runCurrent()
        assertEquals(25 * 60_000L - 5_000L, vm.uiState.value.remainingMillis)
        assertEquals("24:55", vm.uiState.value.formattedTime)

        vm.toggleStartPause()
        assertFalse(vm.uiState.value.isRunning)

        advanceTimeBy(5_000L)
        runCurrent()
        assertEquals(25 * 60_000L - 5_000L, vm.uiState.value.remainingMillis)

        vm.reset()
        assertEquals(25 * 60_000L, vm.uiState.value.remainingMillis)
        assertEquals("25:00", vm.uiState.value.formattedTime)
    }

    @Test
    fun completingFocusCyclesTransitionsToShortAndLongBreak() = runTest(testDispatcher) {
        val vm = PomodoroViewModel(
            clockMillis = { testScheduler.currentTime },
            tickIntervalMs = 1_000L
        )
        vm.updateSettings(
            PomodoroSettings(
                focusMinutes = 1,
                shortBreakMinutes = 1,
                longBreakMinutes = 2,
                cyclesBeforeLongBreak = 2,
                autoStartNextPhase = false
            )
        )

        // 1st focus session -> SHORT_BREAK
        vm.start()
        advanceTimeBy(60_000L)
        runCurrent()
        assertEquals(1, vm.uiState.value.completedFocusSessions)
        assertEquals(TimerPhase.SHORT_BREAK, vm.uiState.value.phase)
        assertFalse(vm.uiState.value.isRunning)

        // Short break -> FOCUS
        vm.skipToNextPhase()
        assertEquals(TimerPhase.FOCUS, vm.uiState.value.phase)

        // 2nd focus session -> LONG_BREAK
        vm.start()
        advanceTimeBy(60_000L)
        runCurrent()
        assertEquals(2, vm.uiState.value.completedFocusSessions)
        assertEquals(TimerPhase.LONG_BREAK, vm.uiState.value.phase)
        assertEquals(2 * 60_000L, vm.uiState.value.remainingMillis)
    }
}
