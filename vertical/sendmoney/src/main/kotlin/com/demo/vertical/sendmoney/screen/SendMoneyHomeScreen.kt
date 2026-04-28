package com.demo.vertical.sendmoney.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun SendMoneyHomeScreen(
    onQrScan: () -> Unit,
    onEmailSend: () -> Unit,
    onSmsSend: () -> Unit,
    onViewContacts: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Send Money", style = MaterialTheme.typography.headlineLarge)
        Text("Choose a method", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(32.dp))
        Button(onClick = onQrScan, modifier = Modifier.fillMaxWidth()) { Text("Scan QR Code") }
        Spacer(Modifier.height(12.dp))
        Button(onClick = onEmailSend, modifier = Modifier.fillMaxWidth()) { Text("Send by Email") }
        Spacer(Modifier.height(12.dp))
        Button(onClick = onSmsSend, modifier = Modifier.fillMaxWidth()) { Text("Send by SMS") }
        Spacer(Modifier.height(24.dp))
        OutlinedButton(onClick = onViewContacts, modifier = Modifier.fillMaxWidth()) {
            Text("View Contacts")
        }
    }
}
