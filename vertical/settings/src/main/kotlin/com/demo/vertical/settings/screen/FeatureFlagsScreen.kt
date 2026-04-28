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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun FeatureFlagsScreen(
    flags: Map<String, Boolean>,
    onToggle: (key: String, enabled: Boolean) -> Unit,
    onBack: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(top = 24.dp),
    ) {
        Text(
            "Feature Flags",
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Changes take effect immediately",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        Spacer(Modifier.height(16.dp))

        flags.forEach { (key, enabled) ->
            HorizontalDivider()
            ListItem(
                headlineContent = { Text(displayFlagName(key)) },
                supportingContent = { Text(key) },
                trailingContent = {
                    Switch(checked = enabled, onCheckedChange = { onToggle(key, it) })
                },
            )
        }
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

private fun displayFlagName(key: String): String = when (key) {
    "vertical.sendmoney" -> "Send Money"
    "vertical.payment" -> "Payment"
    "vertical.shop" -> "Shop"
    "vertical.contacts" -> "Contacts"
    "vertical.trading" -> "Trade"
    else -> key
}
