package com.demo.vertical.settings.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.demo.vertical.settings.BundleUpdatesViewModel
import java.text.DateFormat
import java.util.Date

@Composable
fun BundleUpdatesScreen(
    knownBundles: List<String>,
    stagedVersions: Map<String, Int>,
    lastOutcome: BundleUpdatesViewModel.LastOutcome?,
    isChecking: Boolean,
    displayName: (String) -> String,
    onCheckForUpdates: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Text(
            "Bundle Updates",
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(24.dp),
        )
        HorizontalDivider()

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(knownBundles, key = { it }) { bundleId ->
                BundleRow(
                    name = displayName(bundleId),
                    stagedVersion = stagedVersions[bundleId],
                )
                HorizontalDivider()
            }
        }

        Column(Modifier.padding(16.dp)) {
            Button(
                onClick = onCheckForUpdates,
                enabled = !isChecking,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (isChecking) "Checking…" else "Check for updates")
            }
            Spacer(Modifier.height(8.dp))
            if (lastOutcome != null) {
                Text(
                    "Last check: ${DateFormat.getTimeInstance(DateFormat.MEDIUM).format(Date(lastOutcome.timestamp))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    lastOutcome.summary,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Staged versions are served on next cold start of the affected screen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    "Reads ota/manifest.json from APK assets — no network needed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun BundleRow(name: String, stagedVersion: Int?) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(name, style = MaterialTheme.typography.bodyLarge)
            Text(
                stagedVersion?.let { "OTA v$it staged" } ?: "APK asset (no OTA)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            stagedVersion?.let { "v$it" } ?: "v1",
            style = MaterialTheme.typography.titleMedium,
        )
    }
}
