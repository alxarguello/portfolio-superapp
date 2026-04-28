package com.demo.lib.storage

/**
 * Configuration for the shell's bottom navigation bar layout.
 *
 * The bottom nav has 3 configurable vertical slots plus a fixed Settings icon:
 * ```
 * [ quickLeft ]  [ main (default) ]  [ quickRight ]  [ Settings ]
 * ```
 *
 * - [mainVertical]: The center/default destination shown on app launch.
 * - [quickLeftVertical]: Left quick-access slot.
 * - [quickRightVertical]: Right quick-access slot.
 *
 * Users can reconfigure which verticals appear in each slot from the
 * Settings screen. The configuration is persisted in DataStore preferences.
 *
 * Each slot value is the [AppRoute.path] string of the target vertical
 * (e.g., "vertical/shop"). Settings is not assignable to any slot.
 */
data class BottomNavConfig(
    val mainVertical: String = "vertical/shop",
    val quickLeftVertical: String = "vertical/sendmoney",
    val quickRightVertical: String = "vertical/contacts",
) {
    companion object {
        /** Default configuration: Shop (main), SendMoney (left), Contacts (right). */
        val DEFAULT = BottomNavConfig()
    }
}
