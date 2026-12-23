package com.gymtimer.app.engine

import com.gymtimer.app.model.TimerConfig
import com.gymtimer.app.model.TimerPhase
import com.gymtimer.app.model.TimerUiState
import kotlin.math.max

object TimerStateMachine {

    fun idle(config: TimerConfig): TimerUiState {
        val defaultMs = config.restBetweenSetsSeconds.coerceAtLeast(5) * 1000L
        return TimerUiState(
            config = config,
            phase = TimerPhase.IDLE,
            currentSet = 1,
            currentBlock = 1,
            remainingMs = defaultMs,
            totalPhaseMs = defaultMs,
            elapsedManualMs = 0L,
            isRunning = false,
            isPaused = false,
            isQuickRestOnly = false
        )
    }

    fun startWorkout(config: TimerConfig): TimerUiState {
        val workMs = if (config.useTimedSets) config.workSeconds.coerceAtLeast(5) * 1000L else 0L
        return TimerUiState(
            config = config,
            phase = TimerPhase.WORK,
            currentSet = 1,
            currentBlock = 1,
            remainingMs = workMs,
            totalPhaseMs = workMs,
            elapsedManualMs = 0L,
            isRunning = true,
            isPaused = false,
            isQuickRestOnly = false
        )
    }

    fun startQuickRest(config: TimerConfig, isLongRest: Boolean): TimerUiState {
        val secs = if (isLongRest) config.longRestSeconds else config.restBetweenSetsSeconds
        val durationMs = secs.coerceAtLeast(5) * 1000L
        return TimerUiState(
            config = config,
            phase = if (isLongRest) TimerPhase.LONG_REST else TimerPhase.REST_BETWEEN_SETS,
            currentSet = 1,
            currentBlock = 1,
            remainingMs = durationMs,
            totalPhaseMs = durationMs,
            elapsedManualMs = 0L,
            isRunning = true,
            isPaused = false,
            isQuickRestOnly = true
        )
    }

    fun advancePhase(state: TimerUiState): TimerUiState {
        val cfg = state.config
        return when (state.phase) {
            TimerPhase.WORK -> {
                if (state.currentSet < cfg.setsPerBlock) {
                    if (cfg.restBetweenSetsSeconds > 0) {
                        val restMs = cfg.restBetweenSetsSeconds * 1000L
                        state.copy(
                            phase = TimerPhase.REST_BETWEEN_SETS,
                            remainingMs = restMs,
                            totalPhaseMs = restMs,
                            elapsedManualMs = 0L,
                            isRunning = true,
                            isPaused = false
                        )
                    } else {
                        enterWorkPhase(state, nextSet = state.currentSet + 1, nextBlock = state.currentBlock)
                    }
                } else {
                    if (state.currentBlock < cfg.totalBlocks) {
                        if (cfg.longRestSeconds > 0) {
                            val longMs = cfg.longRestSeconds * 1000L
                            state.copy(
                                phase = TimerPhase.LONG_REST,
                                remainingMs = longMs,
                                totalPhaseMs = longMs,
                                elapsedManualMs = 0L,
                                isRunning = true,
                                isPaused = false
                            )
                        } else {
                            enterWorkPhase(state, nextSet = 1, nextBlock = state.currentBlock + 1)
                        }
                    } else {
                        state.copy(
                            phase = TimerPhase.COMPLETED,
                            remainingMs = 0L,
                            totalPhaseMs = 0L,
                            elapsedManualMs = 0L,
                            isRunning = false,
                            isPaused = false
                        )
                    }
                }
            }

            TimerPhase.REST_BETWEEN_SETS -> {
                if (state.isQuickRestOnly) {
                    state.copy(
                        phase = TimerPhase.COMPLETED,
                        remainingMs = 0L,
                        totalPhaseMs = 0L,
                        isRunning = false,
                        isPaused = false
                    )
                } else {
                    enterWorkPhase(state, nextSet = state.currentSet + 1, nextBlock = state.currentBlock)
                }
            }

            TimerPhase.LONG_REST -> {
                if (state.isQuickRestOnly) {
                    state.copy(
                        phase = TimerPhase.COMPLETED,
                        remainingMs = 0L,
                        totalPhaseMs = 0L,
                        isRunning = false,
                        isPaused = false
                    )
                } else {
                    enterWorkPhase(state, nextSet = 1, nextBlock = state.currentBlock + 1)
                }
            }

            TimerPhase.IDLE, TimerPhase.COMPLETED -> state
        }
    }

    fun adjustRemainingTime(state: TimerUiState, deltaSeconds: Int): TimerUiState {
        if (!state.isActive || state.isManualWorkPhase) return state
        val deltaMs = deltaSeconds * 1000L
        val updatedRemaining = (state.remainingMs + deltaMs).coerceAtLeast(1_000L)
        val updatedTotal = max(state.totalPhaseMs, updatedRemaining)
        return state.copy(
            remainingMs = updatedRemaining,
            totalPhaseMs = updatedTotal
        )
    }

    fun togglePause(state: TimerUiState): TimerUiState {
        if (!state.isActive) return state
        return if (state.isRunning) {
            state.copy(isRunning = false, isPaused = true)
        } else {
            state.copy(isRunning = true, isPaused = false)
        }
    }

    fun updateConfig(state: TimerUiState, newConfig: TimerConfig): TimerUiState {
        return if (state.phase == TimerPhase.IDLE || state.phase == TimerPhase.COMPLETED) {
            idle(newConfig)
        } else {
            state.copy(config = newConfig)
        }
    }

    private fun enterWorkPhase(state: TimerUiState, nextSet: Int, nextBlock: Int): TimerUiState {
        val cfg = state.config
        val workMs = if (cfg.useTimedSets) cfg.workSeconds.coerceAtLeast(5) * 1000L else 0L
        return state.copy(
            phase = TimerPhase.WORK,
            currentSet = nextSet,
            currentBlock = nextBlock,
            remainingMs = workMs,
            totalPhaseMs = workMs,
            elapsedManualMs = 0L,
            isRunning = true,
            isPaused = false
        )
    }
}
