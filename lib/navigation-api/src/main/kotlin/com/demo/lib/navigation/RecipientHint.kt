package com.demo.lib.navigation

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Hints for pre-filling a recipient form when navigating into a vertical.
 *
 * The receiving vertical decides which form fields to populate based on
 * the hint type. The hint is optional — the vertical must handle the
 * case where no hint is provided (user enters details manually).
 */
@Serializable
sealed class RecipientHint {
    @Serializable @SerialName("email")
    data class ByEmail(val email: String) : RecipientHint()

    @Serializable @SerialName("phone")
    data class ByPhone(val phone: String) : RecipientHint()

    @Serializable @SerialName("qr")
    data class ByQrPayload(val raw: String) : RecipientHint()

    @Serializable @SerialName("id")
    data class ById(val userId: String) : RecipientHint()
}
