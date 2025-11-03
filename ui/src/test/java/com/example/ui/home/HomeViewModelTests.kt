package com.example.ui.home

import app.cash.turbine.test
import com.example.domain.usecase.GetRandomIdUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.RepeatedTest
import org.junit.jupiter.api.Test
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import kotlin.test.assertEquals


@ExperimentalCoroutinesApi
class HomeViewModelTests {

    // Mock the dependency
    @Mock
    private lateinit var getRandomIdUseCase: GetRandomIdUseCase


    @BeforeEach
    fun setUp() {
        MockitoAnnotations.openMocks(this)
    }

    @Test
    fun `verify mock is actually being used`() = runTest {
        whenever(getRandomIdUseCase()).thenReturn(123L)

        // Call directly
        val result = getRandomIdUseCase()
        println("Direct call result: $result")  // Should be 123L

        // Call through ViewModel
        val viewModel = HomeViewModel(getRandomIdUseCase)
        viewModel.onExploreClicked()
        advanceUntilIdle()

        // Check interactions
        verify(getRandomIdUseCase, times(2)).invoke()  // Should be called twice
    }

    // runTest creates a testScope and which gets a testDispatcher - by working in test context with no defined
    // dispatcher it results in a StandardTestDispatcher that allows for full control of when coroutines run
    @Test
    fun `when onExploreClicked, then should call use case and emit the correct id`() = runTest {
        // controlled result
        val expectedId = 123L

        // tell mock use case what to return when called
        whenever(getRandomIdUseCase()).thenReturn(expectedId)

        // inside the test scopeIt collects the flow in a safe way.
        val viewModel = HomeViewModel(getRandomIdUseCase)

        // from Turbine. Handles test hangs and eliminates race conditions.
        viewModel.eventFlow.test {
            // makes the eventFlow emit - calls use case and therefore emits expectedId
            viewModel.onExploreClicked()

            advanceUntilIdle()

            // Turbines 'awaitItem' waits for the next event
            assertEquals(expectedId, awaitItem())

            cancelAndIgnoreRemainingEvents()
        }

        verify(getRandomIdUseCase).invoke()
    }


    @RepeatedTest(10)
    fun `when rapid clicks with loading guard, then only first click processed`() = runTest {
        val expectedId = 125L
        whenever(getRandomIdUseCase()).thenReturn(expectedId)

        val viewModel = HomeViewModel(getRandomIdUseCase)

        viewModel.eventFlow.test {
            viewModel.onExploreClicked()
            viewModel.onExploreClicked()
            viewModel.onExploreClicked()

            advanceUntilIdle()

            assertEquals(expectedId, awaitItem())
            expectNoEvents()
        }

        verify(getRandomIdUseCase, times(1)).invoke()
    }

    /*
    The Biker Analogy: Why Your Fix Worked

        You are using the "Paused Chef" (StandardTestDispatcher). This chef only works when you yell advanceUntilIdle().

        1. The "Biker" (Your onExploreClicked() function) runs synchronously on the main test thread. Your if (_isLoading.value) check is outside the viewModelScope.launch. This is the key.

        2. The Race:

    viewModel.onExploreClicked() (Click 1):

        Biker 1 runs to the "gate" (the if check).

        The gate is OPEN (_isLoading.value is false).

        Biker 1 locks the gate (_isLoading.value = true).

        He then hands his "recipe" (viewModelScope.launch) to the "Paused Chef" to run later.

        Biker 1's synchronous job is done.

    viewModel.onExploreClicked() (Click 2):

        Biker 2 runs to the "gate" immediately after Biker 1.

        The gate is LOCKED (_isLoading.value is true).

        Biker 2 just turns around and leaves (return).

    viewModel.onExploreClicked() (Click 3):

        Biker 3 runs to the "gate."

        The gate is LOCKED.

        Biker 3 turns around and leaves (return).

    advanceUntilIdle() (The "Starting Gun"):

        You yell, "Okay, Chef, work!"

        The "Paused Chef" looks at his queue. He only has one recipe (from Biker 1).

        He runs that one recipe. It emits one ID.

        It then sets _isLoading.value = false.

    Your awaitItem() gets the one and only ID, and expectNoEvents() confirms nothing else came through.
     */

}