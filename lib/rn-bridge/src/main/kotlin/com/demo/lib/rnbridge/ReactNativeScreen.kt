package com.demo.lib.rnbridge

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Composable that hosts a React Native screen inside the Compose tree.
 *
 * Uses [AndroidView] to embed the native view created by [BundleLoader].
 * Registers a [NativeCallbackBridge] callback for JS→Native communication
 * and cleans up both the view and callback in [DisposableEffect.onDispose].
 *
 * @param bundleId Vertical bundle identifier (e.g., "sendmoney", "shop").
 * @param screenName RN registered component name (e.g., "ConfirmationScreen").
 * @param props Initial props passed to the RN component.
 * @param onNativeCallback Invoked when JS calls NativeCallbackBridge.emit().
 */
@Composable
fun ReactNativeScreen(
    bundleId: String,
    screenName: String,
    props: Map<String, Any> = emptyMap(),
    onNativeCallback: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val bundleLoader = remember { BundleLoader.getInstance(context) }
    val bundlePath = remember(bundleId) { bundleLoader.resolveBundle(bundleId) }

    AndroidView(
        factory = { ctx ->
            bundleLoader.viewFactory.createView(ctx, bundlePath, screenName, props)
        },
        modifier = Modifier.fillMaxSize(),
    )

    DisposableEffect(screenName) {
        val registration = NativeCallbackBridge.register(screenName, onNativeCallback)
        onDispose {
            registration.unregister()
        }
    }
}
