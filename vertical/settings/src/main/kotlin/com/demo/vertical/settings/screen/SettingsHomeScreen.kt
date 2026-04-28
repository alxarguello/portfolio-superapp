package com.demo.vertical.settings.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SettingsHomeScreen(
    onNavigateToNavConfig: () -> Unit,
    onNavigateToFeatureFlags: () -> Unit,
    onNavigateToBundleUpdates: () -> Unit,
    onNavigateToAbout: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Text(
            "Settings",
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(24.dp),
        )
        HorizontalDivider()
        ListItem(
            headlineContent = { Text("Customize Navigation") },
            supportingContent = { Text("Configure bottom nav layout") },
            modifier = Modifier.clickable(onClick = onNavigateToNavConfig).fillMaxWidth(),
        )
        HorizontalDivider()
        ListItem(
            headlineContent = { Text("Feature Flags") },
            supportingContent = { Text("Toggle vertical availability") },
            modifier = Modifier.clickable(onClick = onNavigateToFeatureFlags).fillMaxWidth(),
        )
        HorizontalDivider()
        ListItem(
            headlineContent = { Text("Bundle Updates") },
            supportingContent = { Text("Check for OTA bundle updates") },
            modifier = Modifier.clickable(onClick = onNavigateToBundleUpdates).fillMaxWidth(),
        )
        HorizontalDivider()
        ListItem(
            headlineContent = { Text("About") },
            supportingContent = { Text("App info and architecture") },
            modifier = Modifier.clickable(onClick = onNavigateToAbout).fillMaxWidth(),
        )
        HorizontalDivider()
    }
}
