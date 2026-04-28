package com.demo.vertical.sendmoney.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
fun EmailSendScreen(
    initialEmail: String,
    initialAmount: String,
    isLoading: Boolean = false,
    onSend: (email: String, amount: String) -> Unit,
    onEmailChanged: (String) -> Unit,
    onAmountChanged: (String) -> Unit,
    onBack: () -> Unit,
) {
    var email by rememberSaveable { mutableStateOf(initialEmail) }
    var amount by rememberSaveable { mutableStateOf(initialAmount) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val sendEnabled by remember {
        derivedStateOf {
            !isLoading && email.contains("@") && email.contains(".") && amount.isNotBlank() &&
                (amount.toDoubleOrNull() ?: 0.0) > 0
        }
    }

    BackHandler {
        if (email.isNotBlank() || amount.isNotBlank()) {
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
        Text("Send by Email", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = email,
            onValueChange = {
                email = it
                onEmailChanged(it)
            },
            label = { Text("Recipient Email") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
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
            onClick = { onSend(email, amount) },
            enabled = sendEnabled,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (isLoading) "Sending..." else "Send") }

        if (showDiscardDialog) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { showDiscardDialog = false },
                title = { Text("Discard changes?") },
                text = { Text("You have unsaved changes. Are you sure you want to go back?") },
                confirmButton = {
                    androidx.compose.material3.TextButton(onClick = {
                        showDiscardDialog = false
                        onBack()
                    }) { Text("Discard") }
                },
                dismissButton = {
                    androidx.compose.material3.TextButton(onClick = { showDiscardDialog = false }) {
                        Text("Keep editing")
                    }
                },
            )
        }
    }
}
