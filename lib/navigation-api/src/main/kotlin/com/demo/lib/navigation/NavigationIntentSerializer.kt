package com.demo.lib.navigation

import kotlinx.serialization.json.Json
import java.util.Base64

/**
 * Encodes and decodes [NavigationIntent] as Base64-encoded JSON strings.
 *
 * Used by the shell to pass intents as navigation arguments through the
 * NavController URL-based routing system. The encoding is URL-safe and
 * avoids special characters that could break navigation argument parsing.
 */
object NavigationIntentSerializer {
    private val json = Json {
        classDiscriminator = "type"
        ignoreUnknownKeys = true
    }

    /** Serialize [intent] to a Base64-encoded JSON string. */
    fun encode(intent: NavigationIntent): String {
        val jsonString = json.encodeToString(NavigationIntent.serializer(), intent)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(jsonString.toByteArray())
    }

    /** Deserialize a Base64-encoded JSON string back to [NavigationIntent]. */
    fun decode(encoded: String): NavigationIntent {
        val jsonString = String(Base64.getUrlDecoder().decode(encoded))
        return json.decodeFromString(NavigationIntent.serializer(), jsonString)
    }
}
