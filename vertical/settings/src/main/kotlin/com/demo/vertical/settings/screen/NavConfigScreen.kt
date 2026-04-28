package com.demo.vertical.settings.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.demo.lib.navigation.AppRoute
import com.demo.lib.storage.BottomNavConfig

@Composable
fun NavConfigScreen(
    config: BottomNavConfig,
    validationError: String?,
    onSave: (BottomNavConfig) -> Unit,
    onResetDefaults: () -> Unit,
    onBack: () -> Unit,
) {
    var main by remember(config) { mutableStateOf(config.mainVertical) }
    var left by remember(config) { mutableStateOf(config.quickLeftVertical) }
    var right by remember(config) { mutableStateOf(config.quickRightVertical) }

    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
    ) {
        Text("Customize Navigation", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(24.dp))

        SlotDropdown("Main (center)", main, onSelected = { main = it })
        Spacer(Modifier.height(16.dp))
        SlotDropdown("Quick Left", left, onSelected = { left = it })
        Spacer(Modifier.height(16.dp))
        SlotDropdown("Quick Right", right, onSelected = { right = it })

        if (validationError != null) {
            Spacer(Modifier.height(12.dp))
            Text(validationError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }

        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = { onSave(BottomNavConfig(main, left, right)) },
                modifier = Modifier.weight(1f),
            ) { Text("Save") }
            OutlinedButton(onClick = onResetDefaults, modifier = Modifier.weight(1f)) {
                Text("Reset to Defaults")
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SlotDropdown(label: String, selected: String, onSelected: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val options = AppRoute.configurableVerticals

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = displayName(selected),
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { route ->
                DropdownMenuItem(
                    text = { Text(displayName(route.path)) },
                    onClick = {
                        onSelected(route.path)
                        expanded = false
                    },
                )
            }
        }
    }
}

private fun displayName(path: String): String = when (path) {
    AppRoute.SendMoney.path -> "Send Money"
    AppRoute.Payment.path -> "Payment"
    AppRoute.Shop.path -> "Shop"
    AppRoute.Contacts.path -> "Contacts"
    AppRoute.Trading.path -> "Trade"
    else -> path
}
