package com.demo.lib.observability

/**
 * Event and metric tracking abstraction.
 *
 * Implementations route to analytics services (e.g., Datadog custom metrics,
 * Amplitude). The demo uses a stub that logs events to Logcat.
 *
 * Standard events tracked across the app:
 * - `navigation.shell` — shell route changes
 * - `navigation.vertical` — vertical internal navigation
 * - `operation.queued` / `operation.confirmed` / `operation.failed`
 * - `network.complete` — HTTP request completion with timing
 * - `startup.cold` / `startup.warm` — app launch timing
 * - `rn.bundle.loaded` / `rn.bundle.update.downloaded`
 *
 * Contract obligations:
 * - [track] must never throw — it silently swallows its own errors.
 * - Implementations must be thread-safe.
 */
interface MetricsTracker {
    /**
     * Track a named event with optional key-value tags.
     *
     * @param event Dot-separated event name (e.g., "operation.queued").
     * @param tags Metadata tags for the event (e.g., "vertical" to "sendmoney").
     */
    fun track(event: String, tags: Map<String, String> = emptyMap())
}
