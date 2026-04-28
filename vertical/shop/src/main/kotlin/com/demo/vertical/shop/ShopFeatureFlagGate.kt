package com.demo.vertical.shop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.demo.lib.flags.FeatureFlag

/**
 * Observes the `vertical.shop` flag and renders [enabledContent] when on,
 * [ShopUnavailableScreen] when off. Extracted from [ShopEntryPoint] so the
 * gate can be tested in isolation — the RN bridge that the enabled path
 * normally inflates is not part of the contract under test.
 */
const val SHOP_FLAG_KEY: String = "vertical.shop"

@Composable
fun ShopFeatureFlagGate(
    featureFlag: FeatureFlag,
    enabledContent: @Composable () -> Unit,
) {
    val enabled by featureFlag.observe(SHOP_FLAG_KEY)
        .collectAsStateWithLifecycle(initialValue = featureFlag.isEnabled(SHOP_FLAG_KEY, default = true))
    if (enabled) {
        enabledContent()
    } else {
        ShopUnavailableScreen()
    }
}
