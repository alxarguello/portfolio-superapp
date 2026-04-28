package com.demo.lib.rnbridge

import android.content.Context
import android.view.View

/**
 * Abstraction for creating and managing React Native views.
 *
 * In production, the implementation wraps `ReactRootView` +
 * `ReactInstanceManager` from the React Native SDK.
 * For the demo, [StubReactViewFactory] renders a placeholder.
 *
 * This seam allows the rest of the rn-bridge module (BundleLoader,
 * NativeCallbackBridge, NetworkRequestBridge) to be real and testable
 * without requiring the full React Native SDK as a compile dependency.
 */
interface ReactViewFactory {
    /**
     * Create a view for the given RN screen.
     *
     * In production this calls `ReactRootView.startReactApplication()`
     * with the resolved bundle and screen name.
     *
     * @param context Android context.
     * @param bundlePath Resolved bundle file path (OTA or asset).
     * @param screenName RN registered component name.
     * @param props Initial props to pass to the RN component.
     */
    fun createView(
        context: Context,
        bundlePath: String,
        screenName: String,
        props: Map<String, Any> = emptyMap(),
    ): View

    /**
     * Tear down the view and release RN resources.
     *
     * In production this calls `ReactRootView.unmountReactApplication()`
     * and detaches from the `ReactInstanceManager`.
     */
    fun destroyView(view: View)
}
