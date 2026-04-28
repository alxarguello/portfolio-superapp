package com.demo.vertical.shop

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.demo.lib.flags.StubFeatureFlag
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Compose UI tests for [ShopFeatureFlagGate]. Closes the deferred Phase 13
 * "feature flag gate" item: with `vertical.shop` disabled the gate must
 * swap the RN-hosted enabled content for [ShopUnavailableScreen], and the
 * swap must be reactive — toggling the flag at runtime should drive a
 * recomposition into and out of the unavailable state without needing the
 * vertical to be re-entered.
 *
 * The enabled branch uses a placeholder Text rather than the real RN
 * NavHost so the test can run on a host JVM without inflating
 * BundleLoader / ReactRootView.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ShopFeatureFlagGateTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val enabledMarker = "[shop content placeholder]"
    private val unavailableHeadline = "Shop is temporarily unavailable"

    @Test
    fun `flag enabled by default renders enabled content`() {
        val flag = StubFeatureFlag()
        composeRule.setContent {
            ShopFeatureFlagGate(featureFlag = flag) { Text(enabledMarker) }
        }
        composeRule.onNodeWithText(enabledMarker).assertIsDisplayed()
        composeRule.onNodeWithText(unavailableHeadline).assertIsNotDisplayed()
    }

    @Test
    fun `flag disabled before composition shows ShopUnavailableScreen`() {
        val flag = StubFeatureFlag().apply { setEnabled(SHOP_FLAG_KEY, false) }
        composeRule.setContent {
            ShopFeatureFlagGate(featureFlag = flag) { Text(enabledMarker) }
        }
        composeRule.onNodeWithText(unavailableHeadline).assertIsDisplayed()
        composeRule.onNodeWithText(enabledMarker).assertIsNotDisplayed()
    }

    @Test
    fun `toggling flag at runtime swaps enabled content for unavailable screen`() {
        val flag = StubFeatureFlag()
        composeRule.setContent {
            ShopFeatureFlagGate(featureFlag = flag) { Text(enabledMarker) }
        }
        composeRule.onNodeWithText(enabledMarker).assertIsDisplayed()

        composeRule.runOnIdle { flag.setEnabled(SHOP_FLAG_KEY, false) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(unavailableHeadline).assertIsDisplayed()
        composeRule.onNodeWithText(enabledMarker).assertIsNotDisplayed()
    }

    @Test
    fun `re-enabling flag at runtime swaps unavailable screen back for enabled content`() {
        val flag = StubFeatureFlag().apply { setEnabled(SHOP_FLAG_KEY, false) }
        composeRule.setContent {
            ShopFeatureFlagGate(featureFlag = flag) { Text(enabledMarker) }
        }
        composeRule.onNodeWithText(unavailableHeadline).assertIsDisplayed()

        composeRule.runOnIdle { flag.setEnabled(SHOP_FLAG_KEY, true) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText(enabledMarker).assertIsDisplayed()
        composeRule.onNodeWithText(unavailableHeadline).assertIsNotDisplayed()
    }
}
