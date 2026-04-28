package com.demo.lib.navigation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource

class NavigationIntentSerializerTest {

    @ParameterizedTest(name = "round-trip: {0}")
    @MethodSource("allIntents")
    fun `encode then decode returns original intent`(intent: NavigationIntent) {
        val encoded = NavigationIntentSerializer.encode(intent)
        val decoded = NavigationIntentSerializer.decode(encoded)
        assertEquals(intent, decoded)
    }

    @Test
    fun `encoded string is valid base64 and contains no padding`() {
        val encoded = NavigationIntentSerializer.encode(
            NavigationIntent.SendTo(RecipientHint.ByEmail("test@example.com"))
        )
        // URL-safe base64 without padding should not contain +, /, or =
        assert(encoded.none { it == '+' || it == '/' || it == '=' }) {
            "Encoded string should be URL-safe base64 without padding: $encoded"
        }
    }

    companion object {
        @JvmStatic
        fun allIntents(): List<NavigationIntent> = listOf(
            NavigationIntent.None,
            NavigationIntent.OpenCart,
            NavigationIntent.SendTo(),
            NavigationIntent.SendTo(RecipientHint.ByEmail("alice@demo.com")),
            NavigationIntent.SendTo(RecipientHint.ByPhone("+1234567890")),
            NavigationIntent.SendTo(RecipientHint.ByQrPayload("qr://pay?amount=50")),
            NavigationIntent.SendTo(RecipientHint.ById("user-123")),
            NavigationIntent.PayWithQr("raw-qr-data-here"),
            NavigationIntent.PayMerchant("merchant-456"),
            NavigationIntent.OpenProduct("product-789"),
            NavigationIntent.ViewContact("contact-012"),
        )
    }
}
