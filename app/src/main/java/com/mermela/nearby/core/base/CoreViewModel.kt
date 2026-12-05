package com.mermela.nearby.core.base

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Base interface for UI State in MVI architecture
 */
interface UiState

/**
 * Base interface for UI Intent/Actions in MVI architecture
 */
interface UiIntent

/**
 * Base interface for one-time UI Effects (navigation, snackbar, etc.)
 */
interface UiEffect

/**
 * Base ViewModel implementing MVI pattern.
 * 
 * @param S The UI State type
 * @param I The Intent/Action type
 * @param E The Effect type
 */
abstract class CoreViewModel<S : UiState, I : UiIntent, E : UiEffect>(
    initialState: S
) : ViewModel() {
    
    // Private mutable state
    private val _state = MutableStateFlow(initialState)
    
    // Public immutable state
    val state: StateFlow<S> = _state.asStateFlow()
    
    // Current state value for convenience
    protected val currentState: S get() = _state.value
    
    // Channel for one-time effects
    private val _effect = Channel<E>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()
    
    // Intent processing
    private val intentFlow = MutableSharedFlow<I>()
    
    init {
        // Process intents
        viewModelScope.launch {
            intentFlow.collect { intent ->
                handleIntent(intent)
            }
        }
    }
    
    /**
     * Handle incoming intents
     */
    protected abstract suspend fun handleIntent(intent: I)
    
    /**
     * Send an intent to be processed
     */
    fun sendIntent(intent: I) {
        viewModelScope.launch {
            intentFlow.emit(intent)
        }
    }
    
    /**
     * Update the UI state
     */
    protected fun updateState(reducer: S.() -> S) {
        _state.update { state -> state.reducer() }
    }
    
    /**
     * Send a one-time effect
     */
    protected fun sendEffect(effect: E) {
        viewModelScope.launch {
            _effect.send(effect)
        }
    }
}
