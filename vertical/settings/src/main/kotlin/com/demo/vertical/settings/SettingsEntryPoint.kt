package com.demo.vertical.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.demo.lib.navigation.NavigationIntent
import com.demo.lib.navigation.Navigator
import com.demo.vertical.settings.navigation.SettingsRoute
import com.demo.vertical.settings.navigation.SettingsVerticalRouter
import com.demo.vertical.settings.screen.AboutScreen
import com.demo.vertical.settings.screen.BundleUpdatesScreen
import com.demo.vertical.settings.screen.FeatureFlagsScreen
import com.demo.vertical.settings.screen.NavConfigScreen
import com.demo.vertical.settings.screen.SettingsHomeScreen

@Composable
fun SettingsEntryPoint(
    sharedNavigator: Navigator,
    intent: NavigationIntent,
) {
    val navController = rememberNavController()
    val router = remember(navController) { SettingsVerticalRouter(navController) }
    val viewModel: SettingsViewModel = hiltViewModel()

    NavHost(navController = navController, startDestination = SettingsRoute.Home.route) {
        composable(SettingsRoute.Home.route) {
            SettingsHomeScreen(
                onNavigateToNavConfig = { router.goTo(SettingsRoute.NavConfig) },
                onNavigateToFeatureFlags = { router.goTo(SettingsRoute.FeatureFlags) },
                onNavigateToBundleUpdates = { router.goTo(SettingsRoute.BundleUpdates) },
                onNavigateToAbout = { router.goTo(SettingsRoute.About) },
            )
        }
        composable(SettingsRoute.BundleUpdates.route) {
            val bundleVm: BundleUpdatesViewModel = hiltViewModel()
            val staged by bundleVm.stagedVersions.collectAsStateWithLifecycle()
            val lastOutcome by bundleVm.lastOutcome.collectAsStateWithLifecycle()
            val isChecking by bundleVm.isChecking.collectAsStateWithLifecycle()

            BundleUpdatesScreen(
                knownBundles = bundleVm.knownBundles,
                stagedVersions = staged,
                lastOutcome = lastOutcome,
                isChecking = isChecking,
                displayName = bundleVm::displayName,
                onCheckForUpdates = { bundleVm.checkForUpdates() },
            )
        }
        composable(SettingsRoute.NavConfig.route) {
            val config by viewModel.navConfig.collectAsStateWithLifecycle()
            val error by viewModel.validationError.collectAsStateWithLifecycle()

            NavConfigScreen(
                config = config,
                validationError = error,
                onSave = { viewModel.updateNavConfig(it) },
                onResetDefaults = { viewModel.resetNavConfigToDefaults() },
                onBack = {
                    viewModel.clearValidationError()
                    router.back()
                },
            )
        }
        composable(SettingsRoute.FeatureFlags.route) {
            val flags by viewModel.featureFlags.collectAsStateWithLifecycle()

            FeatureFlagsScreen(
                flags = flags,
                onToggle = { key, enabled -> viewModel.toggleFeatureFlag(key, enabled) },
                onBack = { router.back() },
            )
        }
        composable(SettingsRoute.About.route) {
            AboutScreen(onBack = { router.back() })
        }
    }
}
