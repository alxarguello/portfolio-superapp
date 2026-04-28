package com.demo.lib.navigation

/**
 * Shell-level navigator for cross-vertical routing.
 *
 * Implementations translate [AppRoute] + [NavigationIntent] into
 * NavController calls. Verticals use this interface to request
 * navigation to other verticals without coupling to their internals.
 */
interface Navigator {
    /**
     * Navigate to [route] with an optional [intent].
     *
     * The intent is serialized and passed as a navigation argument.
     * The receiving vertical deserializes it to determine internal routing.
     */
    fun navigateTo(route: AppRoute, intent: NavigationIntent = NavigationIntent.None)

    /** Pop the current destination from the back stack. */
    fun navigateBack()
}
