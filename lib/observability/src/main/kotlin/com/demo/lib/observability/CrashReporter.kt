package com.demo.lib.observability

/**
 * Crash and error reporting abstraction.
 *
 * Implementations route to platform-specific crash reporting services
 * (e.g., Datadog RUM, Firebase Crashlytics). The demo uses a stub that
 * logs to Logcat.
 *
 * Contract obligations:
 * - [setVerticalContext] must be called when entering a vertical so that
 *   crash reports are tagged with the originating vertical.
 * - [recordException] must never throw — it silently swallows its own errors.
 * - Implementations must be thread-safe.
 */
interface CrashReporter {
    /** Tag subsequent crash reports with the active [vertical] name. */
    fun setVerticalContext(vertical: String)

    /** Record a non-fatal [throwable] for crash analytics. */
    fun recordException(throwable: Throwable)

    /** Log a diagnostic [message] to the crash reporting service. */
    fun log(message: String)
}
