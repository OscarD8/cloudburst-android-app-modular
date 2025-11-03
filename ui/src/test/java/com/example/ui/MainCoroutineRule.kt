package com.example.ui

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.extension.AfterEachCallback
import org.junit.jupiter.api.extension.BeforeEachCallback
import org.junit.jupiter.api.extension.ExtensionContext

/*
 * Notes on coroutines:
 * Android Main UI thread is a fundamental part of Android OS, its the plating chef and exists without Kotlin.
 * Dispatchers.Main is the name kotlinx-coroutines-android library gives this pre-existing thread - the bridge for the framework.
 *
 * In the test package, we are not generating UI? So we are not working with Main UI thread, but we still want to simulate the app.
 * Therefore, we create a fake Dispatchers.Main thread using UnconfinedTestDispatcher.
 * Then override the MainCoroutineRule setup annotations (from JUNIT?) with a coroutines implementation that has
 * a lightweight test Dispatcher simulating the Dispatcher.Main that we run with in the app with specific test functionality.
 *
 * Your ViewModel is hard-coded to use Dispatchers.Main (the "Plating Chef").
 * Your unit test has no "Plating Chef" because it's not running on a real Android device.
 * Therefore, your MainCoroutineRule is a "Dispatcher Hijacker".
 *
 * Your MainCoroutineRule is a JUnit 5 Extension.

 * By implementing the BeforeEachCallback and AfterEachCallback interfaces,
 * you are creating "hooks" that JUnit 5 will automatically run before and after
 * every single @Test in that class.
 */

// This is not necessary - runTest block handles this switching of the Dispatchers.Main for you?
@ExperimentalCoroutinesApi
class MainCoroutineRule(
    private val testDispatcher: TestDispatcher = UnconfinedTestDispatcher()
) : BeforeEachCallback, AfterEachCallback {

    override fun beforeEach(context: ExtensionContext) {
        Dispatchers.setMain(testDispatcher)
    }

    override fun afterEach(context: ExtensionContext) {
        Dispatchers.resetMain()
    }
}