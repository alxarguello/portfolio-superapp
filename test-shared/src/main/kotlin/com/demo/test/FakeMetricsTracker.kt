package com.demo.test

import com.demo.lib.observability.MetricsTracker

/**
 * In-memory [MetricsTracker] implementation for tests.
 *
 * Captures all tracked events for assertion.
 */
class FakeMetricsTracker : MetricsTracker {
    private val _events = mutableListOf<TrackedEvent>()

    /** All events tracked via [track], in order. */
    val events: List<TrackedEvent> get() = _events.toList()

    override fun track(event: String, tags: Map<String, String>) {
        _events.add(TrackedEvent(event, tags))
    }

    /** Returns events matching the given [eventName]. */
    fun eventsNamed(eventName: String): List<TrackedEvent> =
        _events.filter { it.name == eventName }

    /** Clear all captured events. */
    fun reset() {
        _events.clear()
    }

    data class TrackedEvent(
        val name: String,
        val tags: Map<String, String>,
    )
}
