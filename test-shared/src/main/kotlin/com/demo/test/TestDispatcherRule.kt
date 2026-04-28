package com.demo.test

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * JUnit 4 [TestRule][org.junit.rules.TestRule] that replaces [Dispatchers.Main]
 * with a [StandardTestDispatcher] for deterministic coroutine control in unit tests.
 *
 * Usage:
 * ```
 * @get:Rule
 * val dispatcherRule = TestDispatcherRule()
 *
 * @Test
 * fun myTest() = runTest(dispatcherRule.dispatcher) {
 *     // Dispatchers.Main now uses the StandardTestDispatcher
 * }
 * ```
 *
 * The dispatcher is set before each test and reset after, preventing
 * cross-test contamination.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TestDispatcherRule(
    val dispatcher: TestDispatcher = StandardTestDispatcher(),
) : TestWatcher() {

    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}
