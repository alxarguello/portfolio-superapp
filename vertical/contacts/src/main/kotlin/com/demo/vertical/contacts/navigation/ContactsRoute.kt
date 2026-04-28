package com.demo.vertical.contacts.navigation

sealed class ContactsRoute(val route: String) {
    data object List : ContactsRoute("contacts/list")
    data class Detail(val contactId: String) : ContactsRoute("contacts/detail/$contactId") {
        companion object {
            const val ROUTE_PATTERN = "contacts/detail/{contactId}"
        }
    }
    data class PaymentHistory(val contactId: String) : ContactsRoute("contacts/history/$contactId") {
        companion object {
            const val ROUTE_PATTERN = "contacts/history/{contactId}"
        }
    }
}
