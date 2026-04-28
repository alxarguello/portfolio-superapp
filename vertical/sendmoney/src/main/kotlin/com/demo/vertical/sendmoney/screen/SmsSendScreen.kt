package com.demo.vertical.sendmoney.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun SmsSendScreen(
    initialPhone: String,
    initialAmount: String,
    isLoading: Boolean = false,
    onSend: (phone: String, amount: String) -> Unit,
    onPhoneChanged: (String) -> Unit,
    onAmountChanged: (String) -> Unit,
    onBack: () -> Unit,
) {
    var phone by rememberSaveable { mutableStateOf(initialPhone) }
    var amount by rememberSaveable { mutableStateOf(initialAmount) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val sendEnabled by remember {
        derivedStateOf {
            !isLoading && phone.length >= 10 && amount.isNotBlank() && (amount.toDoubleOrNull() ?: 0.0) > 0
        }
    }

    BackHandler {
        if (phone.isNotBlank() || amount.isNotBlank()) {
            showDiscardDialog = true
        } else {
            onBack()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
    ) {
        Text("Send by SMS", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = phone,
            onValueChange = {
                phone = it
                onPhoneChanged(it)
            },
            label = { Text("Phone Number") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = amount,
            onValueChange = {
                amount = it
                onAmountChanged(it)
            },
            label = { Text("Amount ($)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(24.dp))

        Button(
            onClick = { onSend(phone, amount) },
            enabled = sendEnabled,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (isLoading) "Sending..." else "Send") }

        if (showDiscardDialog) {
            AlertDialog(
                onDismissRequest = { showDiscardDialog = false },
                title = { Text("Discard changes?") },
                text = { Text("You have unsaved changes. Are you sure you want to go back?") },
                confirmButton = {
                    TextButton(onClick = {
                        showDiscardDialog = false
                        onBack()
                    }) { Text("Discard") }
                },
                dismissButton = {
                    TextButton(onClick = { showDiscardDialog = false }) {
                        Text("Keep editing")
                    }
                },
            )
        }
    }
}
