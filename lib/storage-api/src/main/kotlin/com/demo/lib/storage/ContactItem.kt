package com.demo.lib.storage

/**
 * Domain representation of a contact for the Contacts vertical.
 *
 * Used in the contacts list, detail screen, and as the source for
 * cross-vertical "Send Money" intents.
 *
 * @property id Unique contact identifier.
 * @property name Full display name.
 * @property email Email address.
 * @property phone Phone number.
 * @property avatarUrl URL for the contact's avatar image, or null for a placeholder.
 */
data class ContactItem(
    val id: String,
    val name: String,
    val email: String,
    val phone: String,
    val avatarUrl: String? = null,
)
