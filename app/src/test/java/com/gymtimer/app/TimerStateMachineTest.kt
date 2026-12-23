package com.gymtimer.app

import com.gymtimer.app.engine.TimerStateMachine
import com.gymtimer.app.model.TimerConfig
import com.gymtimer.app.model.TimerPhase
import com.gymtimer.app.model.formatSeconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerStateMachineTest {

    @Test
    fun fullWorkoutProgressionWithSetsAndBlocks() {
        val config = TimerConfig(
            setsPerBlock = 2,
            totalBlocks = 2,
            useTimedSets = true,
            workSeconds = 40,
            restBetweenSetsSeconds = 60,
            longRestSeconds = 180
        )

        var state = TimerStateMachine.startWorkout(config)
        assertEquals(TimerPhase.WORK, state.phase)
        assertEquals(1, state.currentBlock)
        assertEquals(1, state.currentSet)
        assertEquals(40_000L, state.remainingMs)

        // End Set 1 -> Rest between sets
        state = TimerStateMachine.advancePhase(state)
        assertEquals(TimerPhase.REST_BETWEEN_SETS, state.phase)
        assertEquals(1, state.currentBlock)
        assertEquals(1, state.currentSet)
        assertEquals(60_000L, state.remainingMs)

        // End Rest between sets -> Set 2
        state = TimerStateMachine.advancePhase(state)
        assertEquals(TimerPhase.WORK, state.phase)
        assertEquals(1, state.currentBlock)
        assertEquals(2, state.currentSet)

        // End Set 2 (last set of Block 1) -> Long Rest
        state = TimerStateMachine.advancePhase(state)
        assertEquals(TimerPhase.LONG_REST, state.phase)
        assertEquals(1, state.currentBlock)
        assertEquals(2, state.currentSet)
        assertEquals(180_000L, state.remainingMs)

        // End Long Rest -> Block 2, Set 1
        state = TimerStateMachine.advancePhase(state)
        assertEquals(TimerPhase.WORK, state.phase)
        assertEquals(2, state.currentBlock)
        assertEquals(1, state.currentSet)

        // Block 2 Set 1 -> Rest between sets -> Block 2 Set 2 -> Completed
        state = TimerStateMachine.advancePhase(state)
        assertEquals(TimerPhase.REST_BETWEEN_SETS, state.phase)
        state = TimerStateMachine.advancePhase(state)
        assertEquals(TimerPhase.WORK, state.phase)
        assertEquals(2, state.currentSet)
        state = TimerStateMachine.advancePhase(state)
        assertEquals(TimerPhase.COMPLETED, state.phase)
        assertFalse(state.isRunning)
    }

    @Test
    fun quickRestCompletesDirectly() {
        val config = TimerConfig(restBetweenSetsSeconds = 90, longRestSeconds = 180)
        val rest = TimerStateMachine.startQuickRest(config, isLongRest = false)
        assertEquals(TimerPhase.REST_BETWEEN_SETS, rest.phase)
        assertTrue(rest.isQuickRestOnly)
        assertEquals(90_000L, rest.remainingMs)

        val done = TimerStateMachine.advancePhase(rest)
        assertEquals(TimerPhase.COMPLETED, done.phase)

        val longRest = TimerStateMachine.startQuickRest(config, isLongRest = true)
        assertEquals(TimerPhase.LONG_REST, longRest.phase)
        assertEquals(180_000L, longRest.remainingMs)
    }

    @Test
    fun adjustTimeClampsAndExpandsTotal() {
        val config = TimerConfig(restBetweenSetsSeconds = 30)
        var state = TimerStateMachine.startQuickRest(config, isLongRest = false)

        state = TimerStateMachine.adjustRemainingTime(state, +15)
        assertEquals(45_000L, state.remainingMs)
        assertEquals(45_000L, state.totalPhaseMs)

        state = TimerStateMachine.adjustRemainingTime(state, -60)
        assertEquals(1_000L, state.remainingMs)
    }

    @Test
    fun pauseAndResumeToggle() {
        val config = TimerConfig(restBetweenSetsSeconds = 60)
        val running = TimerStateMachine.startQuickRest(config, isLongRest = false)
        assertTrue(running.isRunning)
        assertFalse(running.isPaused)

        val paused = TimerStateMachine.togglePause(running)
        assertFalse(paused.isRunning)
        assertTrue(paused.isPaused)

        val resumed = TimerStateMachine.togglePause(paused)
        assertTrue(resumed.isRunning)
        assertFalse(resumed.isPaused)
    }

    @Test
    fun formatSecondsDisplaysTabularMinutesAndSeconds() {
        assertEquals("00:00", formatSeconds(0))
        assertEquals("00:45", formatSeconds(45))
        assertEquals("01:30", formatSeconds(90))
        assertEquals("03:00", formatSeconds(180))
    }
}
