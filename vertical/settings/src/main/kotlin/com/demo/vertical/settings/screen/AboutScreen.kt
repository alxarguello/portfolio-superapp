package com.demo.vertical.settings.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun AboutScreen(onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(top = 24.dp),
    ) {
        Text(
            "About",
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        Spacer(Modifier.height(16.dp))

        HorizontalDivider()
        ListItem(
            headlineContent = { Text("SuperApp Demo") },
            supportingContent = { Text("Version 1.0 (build 1)") },
        )
        HorizontalDivider()
        ListItem(
            headlineContent = { Text("Architecture") },
            supportingContent = { Text("Compose + RN Hybrid, Offline-First, Multi-Module") },
        )
        HorizontalDivider()
        ListItem(
            headlineContent = { Text("Patterns") },
            supportingContent = { Text("MVVM + Clean Architecture, Hilt DI, Room + DataStore, WorkManager") },
        )
        HorizontalDivider()
        ListItem(
            headlineContent = { Text("Navigation") },
            supportingContent = { Text("Two-tier: Shell NavHost (5 routes) + Vertical NavHost (private routes)") },
        )
        HorizontalDivider()
        ListItem(
            headlineContent = { Text("Networking") },
            supportingContent = { Text("Ktor client (CIO engine), priority-tiered concurrency, X-Idempotency-Key on writes") },
        )
        HorizontalDivider()

        Spacer(Modifier.height(24.dp))
        OutlinedButton(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
        ) { Text("Back") }
    }
}
