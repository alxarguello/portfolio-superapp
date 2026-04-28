package com.demo.vertical.settings

import com.demo.lib.storage.BottomNavConfig
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class UpdateNavConfigUseCaseTest {

    @Test
    fun `validate accepts valid config`() {
        val config = BottomNavConfig.DEFAULT
        assertNull(UpdateNavConfigUseCase.validate(config))
    }

    @Test
    fun `validate rejects duplicate slots`() {
        val config = BottomNavConfig(
            mainVertical = "vertical/shop",
            quickLeftVertical = "vertical/shop",
            quickRightVertical = "vertical/contacts",
        )
        val error = UpdateNavConfigUseCase.validate(config)
        assertNotNull(error)
        assertEquals("Each slot must have a different vertical", error)
    }

    @Test
    fun `validate rejects Settings in a slot`() {
        val config = BottomNavConfig(
            mainVertical = "vertical/settings",
            quickLeftVertical = "vertical/sendmoney",
            quickRightVertical = "vertical/contacts",
        )
        val error = UpdateNavConfigUseCase.validate(config)
        assertNotNull(error)
        assertEquals("Settings cannot be assigned to a navigation slot", error)
    }

    @Test
    fun `validate rejects invalid vertical path`() {
        val config = BottomNavConfig(
            mainVertical = "vertical/unknown",
            quickLeftVertical = "vertical/sendmoney",
            quickRightVertical = "vertical/contacts",
        )
        val error = UpdateNavConfigUseCase.validate(config)
        assertNotNull(error)
        assertEquals("Invalid vertical: vertical/unknown", error)
    }

    @Test
    fun `validate accepts all permutations of configurable verticals`() {
        // Shop/Payment/Contacts is a valid combination different from default
        val config = BottomNavConfig(
            mainVertical = "vertical/payment",
            quickLeftVertical = "vertical/shop",
            quickRightVertical = "vertical/contacts",
        )
        assertNull(UpdateNavConfigUseCase.validate(config))
    }
}
