package com.demo.lib.storage

/**
 * A favorite contact shown in the SendMoney dashboard "Quick Send" row.
 *
 * Tapping a quick-send contact navigates directly to the EmailForm
 * with the recipient pre-filled via NavigationIntent.SendTo(ByEmail).
 *
 * @property id Unique contact identifier.
 * @property name Display name.
 * @property email Email address used for pre-filling the send form.
 * @property avatarUrl URL for the contact's avatar image, or null for a placeholder.
 */
data class QuickSendContact(
    val id: String,
    val name: String,
    val email: String,
    val avatarUrl: String? = null,
)
