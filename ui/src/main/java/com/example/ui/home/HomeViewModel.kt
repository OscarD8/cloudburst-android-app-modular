package com.example.ui.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.usecase.GetRandomIdUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

/**
 * The Problem: You have a normal, synchronous function (onExploreClicked). You need to call a suspend fun (a "sous-chef task"). You don't "speak the language" of suspend.
 *
 *     viewModelScope.launch { ... } (The "Kitchen Manager")
 *
 *         This is you handing your recipe block ({...}) to the "Kitchen Manager" (viewModelScope).
 *
 *         This manager does speak the suspend language.
 *
 *         It creates a new recipe card (a coroutine).
 *
 *         It hands that new recipe to the Plating Chef (Dispatchers.Main) to start executing.
 *
 *     The Execution (The "Plating Chef's" Work)
 *
 *         The Plating Chef (Dispatchers.Main) starts your recipe: val id = getRandomIdUseCase().
 *
 *         He sees getRandomIdUseCase() is a suspend function.
 *
 *         He looks inside that recipe step and sees it eventually calls withContext(Dispatchers.IO).
 *
 *         This is the key: He says, "Ah, a hand-off!" He suspends (pauses) this recipe and gives the slow work to a Prep Chef (Dispatchers.IO).
 *
 *         Because he suspended (paused) the recipe instead of blocking (doing it himself), he is now totally free to do other UI work, like handling another button click.
 *
 * So, you are correct: viewModelScope.launch itself doesn't make the code run on a background thread. It just starts the task on the Main thread and "puts you in the coroutine framework" where your task is now "intelligent" enough to delegate its own slow parts using withContext.
 */

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getRandomIdUseCase: GetRandomIdUseCase
) : ViewModel() {

    // StateFlows are hot flows that should be observed by the composables to declare
    // the UI state. But an event is a one time action not related to UI state so
    // an eventFlow is used instead. An event should be consumed once but a state
    // should be re-consumed each recomposition.

    private val _eventFlow = MutableSharedFlow<Long> (
        replay = 0, // "cache the last N events for late subscribers" - as related to navigation 0 is the way
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
        // Buffer only affects the .emit() call, not the use case execution
    )

    val eventFlow = _eventFlow.asSharedFlow()

    /*
    viewModelScope.launch is asynchronous. But "asynchronous" does not always mean "runs on a background thread."
    It means non-blocking.
    Synchronous is like a dumb to do list. Async is like giving the same plating chef (Dispatchers.Main)
    a smart recipe (coroutine), where the consequential suspend calls then allow the
    Dispatchers.Main to call upon helper background threads - so the plate chef can work with
    the many other dishes coming in super fast.
     */

    private val _isLoading = MutableStateFlow(false)

    fun onExploreClicked() {
        // if viewModelScope was not used - we would be like a normal person telling sous chef what to do and not the chef telling him what to do (suspend fun)
        // i.e. compiler error
        if (_isLoading.value) return // checking lock before starting any coroutine

        _isLoading.value = true // setting lock synchronously

        viewModelScope.launch {
            val id = getRandomIdUseCase()
            _eventFlow.emit(id)
            _isLoading.value = false
        }

    }
}

