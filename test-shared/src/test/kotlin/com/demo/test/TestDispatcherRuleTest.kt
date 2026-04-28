package com.demo.test

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TestDispatcherRuleTest {

    @Test
    fun `rule replaces Main dispatcher during test`() {
        val rule = TestDispatcherRule()
        // Use the Statement-based JUnit 4 API to invoke the rule lifecycle
        val statement = object : org.junit.runners.model.Statement() {
            override fun evaluate() {
                // Inside the rule's lifecycle, Dispatchers.Main is replaced.
                // Verify by launching a coroutine on Main.
                runTest(rule.dispatcher) {
                    // If setMain didn't work, this would fail with
                    // "Module with the Main dispatcher is missing"
                    val result = kotlinx.coroutines.withContext(Dispatchers.Main) { 42 }
                    assertEquals(42, result)
                }
            }
        }
        rule.apply(statement, org.junit.runner.Description.EMPTY).evaluate()
    }

    @Test
    fun `rule accepts custom dispatcher`() {
        val custom = StandardTestDispatcher()
        val rule = TestDispatcherRule(custom)
        assertSame(custom, rule.dispatcher)
    }
}
