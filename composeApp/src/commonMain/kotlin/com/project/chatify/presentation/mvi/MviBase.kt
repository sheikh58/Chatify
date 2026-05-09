package com.project.chatify.presentation.mvi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

interface MviState

interface MviEvent

abstract class MviViewModel<S : MviState, E : MviEvent> : ViewModel() {
    protected abstract fun createInitialState(): S

    private val _state by lazy {
        MutableStateFlow(createInitialState())
    }

    val state: StateFlow<S> by lazy { _state.asStateFlow() }

    protected fun setState(newState: S) {
        _state.value = newState
    }

    protected fun updateState(reducer: S.() -> S) {
        _state.value = _state.value.reducer()
    }

    protected fun launchWithScope(block: suspend () -> Unit): kotlinx.coroutines.Job {
        return viewModelScope.launch { block() }
    }

    abstract fun onEvent(event: E)
}
