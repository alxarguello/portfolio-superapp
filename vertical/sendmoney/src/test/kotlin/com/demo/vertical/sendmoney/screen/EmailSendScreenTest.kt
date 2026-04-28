package com.demo.vertical.sendmoney.screen

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Compose UI tests for [EmailSendScreen]. Closes the form-validation +
 * BackHandler gaps deferred from Phase 13 (see EXECUTION_PLAN.md):
 *
 *   - Send button is disabled until email contains '@' and '.', and amount
 *     parses to a positive double.
 *   - Pressing back with dirty fields surfaces the discard-changes dialog
 *     instead of invoking onBack(); pressing back with empty fields invokes
 *     onBack() directly.
 *   - "Discard" confirms and fires onBack(); "Keep editing" dismisses the
 *     dialog and leaves typed values intact.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class EmailSendScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun setContent(
        initialEmail: String = "",
        initialAmount: String = "",
        isLoading: Boolean = false,
        onSend: (String, String) -> Unit = { _, _ -> },
        onBack: () -> Unit = {},
    ): TestBackPressedOwner {
        val owner = TestBackPressedOwner()
        composeRule.setContent {
            ProvidesTestBackPressedOwner(owner) {
                EmailSendScreen(
                    initialEmail = initialEmail,
                    initialAmount = initialAmount,
                    isLoading = isLoading,
                    onSend = onSend,
                    onEmailChanged = {},
                    onAmountChanged = {},
                    onBack = onBack,
                )
            }
        }
        return owner
    }

    @Test
    fun `Send button is disabled when email and amount are empty`() {
        setContent()
        composeRule.onNodeWithText("Send").assertIsNotEnabled()
    }

    @Test
    fun `Send button stays disabled when email is malformed`() {
        setContent()
        composeRule.onNodeWithText("Recipient Email").performTextInput("not-an-email")
        composeRule.onNodeWithText("Amount ($)").performTextInput("25.00")
        composeRule.onNodeWithText("Send").assertIsNotEnabled()
    }

    @Test
    fun `Send button stays disabled when amount is zero`() {
        setContent()
        composeRule.onNodeWithText("Recipient Email").performTextInput("a@b.co")
        composeRule.onNodeWithText("Amount ($)").performTextInput("0")
        composeRule.onNodeWithText("Send").assertIsNotEnabled()
    }

    @Test
    fun `Send button becomes enabled with valid email and positive amount`() {
        setContent()
        composeRule.onNodeWithText("Recipient Email").performTextInput("alice@example.com")
        composeRule.onNodeWithText("Amount ($)").performTextInput("12.50")
        composeRule.onNodeWithText("Send").assertIsEnabled()
    }

    @Test
    fun `Send button is disabled while isLoading is true even with valid input`() {
        setContent(initialEmail = "alice@example.com", initialAmount = "12.50", isLoading = true)
        composeRule.onNodeWithText("Sending...").assertIsNotEnabled()
    }

    @Test
    fun `tapping Send invokes onSend with current email and amount`() {
        var captured: Pair<String, String>? = null
        setContent(onSend = { e, a -> captured = e to a })
        composeRule.onNodeWithText("Recipient Email").performTextInput("alice@example.com")
        composeRule.onNodeWithText("Amount ($)").performTextInput("12.50")
        composeRule.onNodeWithText("Send").performClick()
        assert(captured == "alice@example.com" to "12.50") {
            "expected (alice@example.com, 12.50) but was $captured"
        }
    }

    @Test
    fun `back press with empty fields invokes onBack directly`() {
        var backCount = 0
        val owner = setContent(onBack = { backCount++ })
        composeRule.runOnIdle { owner.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Discard changes?").assertIsNotDisplayed()
        assert(backCount == 1) { "expected onBack to be invoked once, was $backCount" }
    }

    @Test
    fun `back press with dirty email surfaces discard dialog instead of calling onBack`() {
        var backCount = 0
        val owner = setContent(onBack = { backCount++ })
        composeRule.onNodeWithText("Recipient Email").performTextInput("a@b.co")
        composeRule.runOnIdle { owner.onBackPressedDispatcher.onBackPressed() }
        composeRule.onNodeWithText("Discard changes?").assertIsDisplayed()
        assert(backCount == 0) { "onBack should not fire while dialog is open, was $backCount" }
    }

    @Test
    fun `Discard from dialog dismisses dialog and invokes onBack`() {
        var backCount = 0
        val owner = setContent(onBack = { backCount++ })
        composeRule.onNodeWithText("Amount ($)").performTextInput("5")
        composeRule.runOnIdle { owner.onBackPressedDispatcher.onBackPressed() }
        composeRule.onNodeWithText("Discard").performClick()
        composeRule.onNodeWithText("Discard changes?").assertIsNotDisplayed()
        assert(backCount == 1) { "expected onBack to be invoked once after Discard, was $backCount" }
    }

    @Test
    fun `Keep editing from dialog dismisses dialog without calling onBack and preserves input`() {
        var backCount = 0
        val owner = setContent(onBack = { backCount++ })
        composeRule.onNodeWithText("Recipient Email").performTextInput("alice@example.com")
        composeRule.onNodeWithText("Amount ($)").performTextReplacement("12.50")
        composeRule.runOnIdle { owner.onBackPressedDispatcher.onBackPressed() }
        composeRule.onNodeWithText("Keep editing").performClick()
        composeRule.onNodeWithText("Discard changes?").assertIsNotDisplayed()
        composeRule.onNodeWithText("alice@example.com").assertIsDisplayed()
        assert(backCount == 0) { "onBack must not fire when user keeps editing, was $backCount" }
    }
}
