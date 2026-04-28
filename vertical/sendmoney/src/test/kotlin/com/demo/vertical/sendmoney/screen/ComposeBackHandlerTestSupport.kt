package com.demo.vertical.sendmoney.screen

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner

/**
 * Test-only OnBackPressedDispatcherOwner used to drive `BackHandler` from
 * Robolectric Compose UI tests. Real activities ship one of these via
 * ComponentActivity; createComposeRule() does not, so we install a minimal
 * implementation through the composition local and call onBackPressed()
 * directly to fire the registered BackHandler callback.
 */
internal class TestBackPressedOwner : OnBackPressedDispatcherOwner, LifecycleOwner {
    private val lifecycleRegistry = LifecycleRegistry(this).apply {
        currentState = Lifecycle.State.RESUMED
    }
    override val lifecycle: Lifecycle = lifecycleRegistry
    override val onBackPressedDispatcher: OnBackPressedDispatcher = OnBackPressedDispatcher()
}

@Composable
internal fun ProvidesTestBackPressedOwner(
    owner: TestBackPressedOwner,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalOnBackPressedDispatcherOwner provides owner) {
        content()
    }
}
