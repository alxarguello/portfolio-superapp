package com.demo.test

import com.demo.lib.observability.CrashReporter

/**
 * In-memory [CrashReporter] implementation for tests.
 *
 * Captures all recorded exceptions and log messages for assertion.
 */
class FakeCrashReporter : CrashReporter {
    private val _exceptions = mutableListOf<Throwable>()
    private val _logs = mutableListOf<String>()

    /** All exceptions recorded via [recordException], in order. */
    val exceptions: List<Throwable> get() = _exceptions.toList()

    /** All messages recorded via [log], in order. */
    val logs: List<String> get() = _logs.toList()

    /** The last vertical context set via [setVerticalContext], or null. */
    var currentVertical: String? = null
        private set

    override fun setVerticalContext(vertical: String) {
        currentVertical = vertical
    }

    override fun recordException(throwable: Throwable) {
        _exceptions.add(throwable)
    }

    override fun log(message: String) {
        _logs.add(message)
    }

    /** Clear all captured data. */
    fun reset() {
        _exceptions.clear()
        _logs.clear()
        currentVertical = null
    }
}
