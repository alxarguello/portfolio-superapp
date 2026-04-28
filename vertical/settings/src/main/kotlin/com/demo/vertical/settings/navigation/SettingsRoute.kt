package com.demo.vertical.settings.navigation

sealed class SettingsRoute(val route: String) {
    data object Home : SettingsRoute("settings/home")
    data object NavConfig : SettingsRoute("settings/navconfig")
    data object FeatureFlags : SettingsRoute("settings/featureflags")
    data object BundleUpdates : SettingsRoute("settings/bundles")
    data object About : SettingsRoute("settings/about")
}
