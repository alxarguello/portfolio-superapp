package com.demo.vertical.sendmoney.screen

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Compose UI tests for [SmsSendScreen]. Mirrors [EmailSendScreenTest] but
 * targets the phone-number form-validation rule (length >= 10).
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class SmsSendScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setContent(
        initialPhone: String = "",
        initialAmount: String = "",
        isLoading: Boolean = false,
        onSend: (String, String) -> Unit = { _, _ -> },
        onBack: () -> Unit = {},
    ): TestBackPressedOwner {
        val owner = TestBackPressedOwner()
        composeRule.setContent {
            ProvidesTestBackPressedOwner(owner) {
                SmsSendScreen(
                    initialPhone = initialPhone,
                    initialAmount = initialAmount,
                    isLoading = isLoading,
                    onSend = onSend,
                    onPhoneChanged = {},
                    onAmountChanged = {},
                    onBack = onBack,
                )
            }
        }
        return owner
    }

    @Test
    fun `Send button is disabled when phone is shorter than 10 digits`() {
        setContent()
        composeRule.onNodeWithText("Phone Number").performTextInput("123456789")
        composeRule.onNodeWithText("Amount ($)").performTextInput("5.00")
        composeRule.onNodeWithText("Send").assertIsNotEnabled()
    }

    @Test
    fun `Send button enables once phone reaches 10 digits and amount is positive`() {
        setContent()
        composeRule.onNodeWithText("Phone Number").performTextInput("5551234567")
        composeRule.onNodeWithText("Amount ($)").performTextInput("5.00")
        composeRule.onNodeWithText("Send").assertIsEnabled()
    }

    @Test
    fun `Send button stays disabled when amount is zero even with valid phone`() {
        setContent()
        composeRule.onNodeWithText("Phone Number").performTextInput("5551234567")
        composeRule.onNodeWithText("Amount ($)").performTextInput("0")
        composeRule.onNodeWithText("Send").assertIsNotEnabled()
    }

    @Test
    fun `tapping Send invokes onSend with phone and amount`() {
        var captured: Pair<String, String>? = null
        setContent(onSend = { p, a -> captured = p to a })
        composeRule.onNodeWithText("Phone Number").performTextInput("5551234567")
        composeRule.onNodeWithText("Amount ($)").performTextInput("5.00")
        composeRule.onNodeWithText("Send").performClick()
        assert(captured == "5551234567" to "5.00") {
            "expected (5551234567, 5.00) but was $captured"
        }
    }

    @Test
    fun `back with empty fields skips dialog and invokes onBack`() {
        var backCount = 0
        val owner = setContent(onBack = { backCount++ })
        composeRule.runOnIdle { owner.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Discard changes?").assertIsNotDisplayed()
        assert(backCount == 1) { "expected onBack to be invoked once, was $backCount" }
    }

    @Test
    fun `back with dirty phone shows discard dialog and Discard fires onBack`() {
        var backCount = 0
        val owner = setContent(onBack = { backCount++ })
        composeRule.onNodeWithText("Phone Number").performTextInput("555")
        composeRule.runOnIdle { owner.onBackPressedDispatcher.onBackPressed() }
        composeRule.onNodeWithText("Discard changes?").assertIsDisplayed()
        composeRule.onNodeWithText("Discard").performClick()
        composeRule.onNodeWithText("Discard changes?").assertIsNotDisplayed()
        assert(backCount == 1) { "expected onBack once after Discard, was $backCount" }
    }
}
