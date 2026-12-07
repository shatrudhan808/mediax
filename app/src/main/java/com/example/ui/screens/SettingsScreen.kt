package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.AspectRatioMode
import com.example.data.model.CodecCapabilityInfo
import com.example.data.preferences.UserSettings
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeMode

@Composable
fun SettingsScreen(
    settings: UserSettings,
    codecDiagnostics: List<CodecCapabilityInfo>,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentPresetChange: (AccentPreset) -> Unit,
    onDefaultSpeedChange: (Float) -> Unit,
    onDefaultAspectRatioChange: (AspectRatioMode) -> Unit,
    onGesturesToggle: (Boolean) -> Unit,
    onDoubleTapSeekChange: (Int) -> Unit,
    onSoftwareDecoderToggle: (Boolean) -> Unit,
    onSetVaultPin: (String) -> Unit,
    onOpenVault: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDiagnosticsDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Appearance
        item {
            SettingsSectionCard(
                icon = Icons.Default.Palette,
                title = "Appearance & Theme"
            ) {
                Text("Theme Mode", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ThemeMode.entries) { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            label = { Text(mode.displayName) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Accent Style", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AccentPreset.entries) { preset ->
                        FilterChip(
                            selected = settings.accentPreset == preset,
                            onClick = { onAccentPresetChange(preset) },
                            label = { Text(preset.displayName) }
                        )
                    }
                }
            }
        }

        // Video & Audio Engine
        item {
            SettingsSectionCard(
                icon = Icons.Default.Tune,
                title = "Playback & Decoder Engine"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Brightness & Volume Gestures", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Swipe vertically in video player",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.swipeGesturesEnabled,
                        onCheckedChange = onGesturesToggle
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Software Decoder Fallback", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Allow fallback renderers when HW fails",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.softwareDecoderFallback,
                        onCheckedChange = onSoftwareDecoderToggle
                    )
                }

                Text("Default Playback Speed", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)) { speed ->
                        FilterChip(
                            selected = settings.defaultPlaybackSpeed == speed,
                            onClick = { onDefaultSpeedChange(speed) },
                            label = { Text("${speed}x") }
                        )
                    }
                }

                Text("Default Aspect Ratio", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AspectRatioMode.entries) { mode ->
                        FilterChip(
                            selected = settings.defaultAspectRatio == mode,
                            onClick = { onDefaultAspectRatioChange(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }

                Text("Double-Tap Seek Interval", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 30).forEach { sec ->
                        FilterChip(
                            selected = settings.doubleTapSeekSeconds == sec,
                            onClick = { onDoubleTapSeekChange(sec) },
                            label = { Text("${sec}s") }
                        )
                    }
                }
            }
        }

        // Security & Private Vault
        item {
            SettingsSectionCard(
                icon = Icons.Default.Lock,
                title = "Security & Private Vault"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenVault,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_open_vault")
                    ) {
                        Text("Open Vault")
                    }
                    OutlinedButton(
                        onClick = { showPinDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (settings.vaultPin.isBlank()) "Set PIN" else "Change PIN")
                    }
                }
            }
        }

        // Diagnostics & Privacy Policy
        item {
            SettingsSectionCard(
                icon = Icons.Default.Memory,
                title = "Diagnostics & Privacy"
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDiagnosticsDialog = true }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Hardware & Software Codec Inspector", style = MaterialTheme.typography.titleSmall)
                    Text("Inspect", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showPrivacyDialog = true }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.PrivacyTip, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text("Privacy Policy & Offline Guarantee", style = MaterialTheme.typography.titleSmall)
                    }
                    Text("View", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }

    if (showPinDialog) {
        var newPin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("Configure Vault PIN") },
            text = {
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { newPin = it.take(8) },
                    label = { Text("4-8 digit PIN (leave empty to clear)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSetVaultPin(newPin)
                    showPinDialog = false
                }) {
                    Text("Save PIN")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDiagnosticsDialog) {
        AlertDialog(
            onDismissRequest = { showDiagnosticsDialog = false },
            title = { Text("MediaX Codec Diagnostics") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    codecDiagnostics.forEach { info ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(info.label, style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = buildString {
                                    if (info.hasHardwareDecoder) append("HW ")
                                    if (info.hasSoftwareDecoder) append("SW")
                                    if (!info.hasHardwareDecoder && !info.hasSoftwareDecoder) append("Unavailable")
                                }.trim(),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (info.hasHardwareDecoder) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDiagnosticsDialog = false }) { Text("Close") }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("MediaX Privacy Policy") },
            text = {
                Text(
                    "MediaX operates offline-first with zero ad SDKs, zero analytics trackers, and zero broad storage permissions. " +
                        "Linked folders and picked files use Android Storage Access Framework and Photo Picker. " +
                        "Private Vault files are encrypted locally using AES-256-GCM keys managed by Android Keystore.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Got It") }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            content()
        }
    }
}
