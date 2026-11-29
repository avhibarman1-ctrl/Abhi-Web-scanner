package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.PhonelinkLock
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.security.SecurityAndAppPreferences
import com.example.ui.components.AbhiTopBar
import kotlinx.coroutines.launch

@Composable
fun SecuritySettingsScreen(
    preferences: SecurityAndAppPreferences,
    isBiometricHardwareReady: Boolean,
    onBackClick: () -> Unit,
    onEnablePin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleScreenshotBlock: (Boolean) -> Unit,
    onToggleAutoLock: (Boolean) -> Unit,
    onToggleSaveHistory: (Boolean) -> Unit,
    onClearSessionsAndLogout: (onDone: () -> Unit) -> Unit,
) {
    var showSetPinDialog by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            AbhiTopBar(
                title = stringResource(R.string.security_title),
                onBackClick = onBackClick,
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (preferences.isPinEnabled) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (preferences.isPinEnabled) {
                                        "Keystore AES-256 Vault Active"
                                    } else {
                                        "App Vault Lock Inactive"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = "PIN hashes use PBKDF2-HMAC-SHA256 encrypted by Android Keystore.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                item {
                    SecurityToggleRow(
                        icon = Icons.Rounded.Lock,
                        title = stringResource(R.string.security_pin_lock),
                        subtitle = if (preferences.isPinEnabled) {
                            "4-digit PIN protection is enabled"
                        } else {
                            "Require a 4-digit PIN when opening the app"
                        },
                        checked = preferences.isPinEnabled,
                        testTag = "switch_pin_lock",
                        onCheckedChange = { wantEnable ->
                            if (wantEnable) {
                                showSetPinDialog = true
                            } else {
                                onDisablePin()
                                scope.launch { snackbarHostState.showSnackbar("PIN lock disabled.") }
                            }
                        },
                    )
                }

                if (preferences.isPinEnabled) {
                    item {
                        OutlinedButton(
                            onClick = { showSetPinDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("change_pin_button"),
                        ) {
                            Text("Change 4-Digit PIN")
                        }
                    }
                }

                item {
                    SecurityToggleRow(
                        icon = Icons.Rounded.Fingerprint,
                        title = stringResource(R.string.security_biometric),
                        subtitle = when {
                            !isBiometricHardwareReady -> "No biometric sensor enrolled on this device"
                            !preferences.isPinEnabled -> "Enable App PIN Lock first to activate biometrics"
                            else -> "Allow unlocking with device fingerprint or face"
                        },
                        checked = preferences.isBiometricEnabled,
                        enabled = isBiometricHardwareReady && preferences.isPinEnabled,
                        testTag = "switch_biometric_lock",
                        onCheckedChange = onToggleBiometric,
                    )
                }

                item {
                    SecurityToggleRow(
                        icon = Icons.Rounded.PhonelinkLock,
                        title = stringResource(R.string.security_auto_lock),
                        subtitle = "Re-lock the app whenever it moves to the background",
                        checked = preferences.isAutoLockEnabled,
                        enabled = preferences.isPinEnabled,
                        testTag = "switch_auto_lock",
                        onCheckedChange = onToggleAutoLock,
                    )
                }

                item {
                    SecurityToggleRow(
                        icon = Icons.Rounded.Screenshot,
                        title = stringResource(R.string.security_screenshot_block),
                        subtitle = "Enable FLAG_SECURE to prevent screenshots and hide recents thumbnail",
                        checked = preferences.isScreenshotBlocked,
                        testTag = "switch_screenshot_block",
                        onCheckedChange = onToggleScreenshotBlock,
                    )
                }

                item {
                    SecurityToggleRow(
                        icon = Icons.Rounded.History,
                        title = stringResource(R.string.security_save_history),
                        subtitle = "Store recent QR scans and Direct Chat numbers locally on device",
                        checked = preferences.saveHistoryEnabled,
                        testTag = "switch_save_history",
                        onCheckedChange = onToggleSaveHistory,
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = { showClearConfirmDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("clear_sessions_logout_button"),
                    ) {
                        Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.security_clear_sessions))
                    }
                }
            }
        }
    }

    if (showSetPinDialog) {
        SetPinDialog(
            onDismiss = { showSetPinDialog = false },
            onSavePin = { pin ->
                onEnablePin(pin)
                showSetPinDialog = false
                scope.launch { snackbarHostState.showSnackbar("App PIN Lock enabled.") }
            },
        )
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            title = { Text(stringResource(R.string.security_clear_sessions)) },
            text = {
                Text("This clears all local QR scan logs, Direct Chat logs, WhatsApp Web launch timestamps, SAF status folder access, and temporary app cache.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirmDialog = false
                        onClearSessionsAndLogout {
                            scope.launch {
                                snackbarHostState.showSnackbar("All local sessions and history cleared.")
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_clear_sessions_button"),
                ) {
                    Text("Clear Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun SecurityToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(26.dp),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                modifier = Modifier.testTag(testTag),
            )
        }
    }
}

@Composable
private fun SetPinDialog(
    onDismiss: () -> Unit,
    onSavePin: (String) -> Unit,
) {
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set 4-Digit App PIN") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it.filter { c -> c.isDigit() }.take(4)
                        error = null
                    },
                    label = { Text("Enter 4-digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("set_pin_input"),
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = {
                        confirmPin = it.filter { c -> c.isDigit() }.take(4)
                        error = null
                    },
                    label = { Text("Confirm 4-digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("confirm_pin_input"),
                )
                if (error != null) {
                    Text(
                        text = error.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        pin.length != 4 -> error = "PIN must be exactly 4 digits."
                        pin != confirmPin -> error = "PINs do not match."
                        else -> onSavePin(pin)
                    }
                },
                modifier = Modifier.testTag("save_pin_button"),
            ) {
                Text("Save PIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
