package com.demo.lib.navigation

/**
 * Top-level shell navigation destinations.
 *
 * The bottom navigation bar exposes a configurable subset of these routes.
 * The shell has one "main" slot (center, default destination) and two
 * "quick access" slots (left and right). Settings is always accessible
 * via a dedicated icon and is never in the configurable slots.
 *
 * Which verticals appear in the bottom nav is controlled by [BottomNavSlot]
 * configuration stored in DataStore preferences and editable from Settings.
 */
sealed class AppRoute(val path: String) {
    data object SendMoney : AppRoute("vertical/sendmoney")
    data object Payment   : AppRoute("vertical/payment")
    data object Shop      : AppRoute("vertical/shop")
    data object Contacts  : AppRoute("vertical/contacts")
    data object Trading   : AppRoute("vertical/trading")
    data object Settings  : AppRoute("vertical/settings")

    companion object {
        /** All verticals that can be assigned to bottom nav slots (excludes Settings). */
        val configurableVerticals: List<AppRoute> = listOf(SendMoney, Payment, Shop, Contacts, Trading)
    }
}
