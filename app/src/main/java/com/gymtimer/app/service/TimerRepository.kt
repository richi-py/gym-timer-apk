package com.gymtimer.app.service

import com.gymtimer.app.engine.TimerStateMachine
import com.gymtimer.app.model.TimerConfig
import com.gymtimer.app.model.TimerUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object TimerRepository {
    private val _state = MutableStateFlow(TimerStateMachine.idle(TimerConfig()))
    val state: StateFlow<TimerUiState> = _state.asStateFlow()

    private var initialized = false

    fun initialize(config: TimerConfig) {
        if (!initialized) {
            _state.value = TimerStateMachine.idle(config)
            initialized = true
        }
    }

    fun updateState(newState: TimerUiState) {
        _state.value = newState
    }

    fun updateConfig(config: TimerConfig) {
        _state.value = TimerStateMachine.updateConfig(_state.value, config)
    }
}
