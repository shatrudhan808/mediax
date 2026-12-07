package com.example.ui.screens

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.data.local.MediaItemEntity
import com.example.data.model.MediaType
import com.example.ui.components.AudioTrackRow
import com.example.ui.components.EmptyLibraryCard
import com.example.ui.components.VideoMediaCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivateVaultScreen(
    isUnlocked: Boolean,
    savedPin: String,
    vaultItems: List<MediaItemEntity>,
    onUnlock: () -> Unit,
    onLock: () -> Unit,
    onBack: () -> Unit,
    onImportToVault: () -> Unit,
    onPlayVideo: (MediaItemEntity) -> Unit,
    onPlayAudio: (List<MediaItemEntity>, Int) -> Unit,
    onDeleteItem: (MediaItemEntity) -> Unit
) {
    val context = LocalContext.current
    var authError by remember { mutableStateOf<String?>(null) }
    var pinInput by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        onDispose {
            onLock()
        }
    }

    fun launchBiometricPrompt() {
        val activity = context as? FragmentActivity
        if (activity == null) {
            onUnlock()
            return
        }
        val manager = BiometricManager.from(context)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

        val canAuth = manager.canAuthenticate(authenticators)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            if (savedPin.isBlank()) {
                authError = "No device lock or vault PIN configured. Set a Vault PIN in Settings or unlock with empty PIN."
            } else {
                authError = "Biometric unavailable on this device. Enter your Vault PIN."
            }
            return
        }

        val executor = ContextCompat.getMainExecutor(context)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    authError = null
                    onUnlock()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    authError = errString.toString()
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock MediaX Private Vault")
            .setSubtitle("Authenticate to decrypt private media")
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(info)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Private Vault") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (isUnlocked) {
                        IconButton(onClick = onImportToVault, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Default.Add, contentDescription = "Encrypt & import file")
                        }
                        IconButton(onClick = onLock, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Default.LockOpen, contentDescription = "Lock vault")
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (!isUnlocked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(56.dp)
                        )
                        Text("AES-256 Encrypted Vault", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "Files stored here are encrypted in private app storage and hidden from the main library.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = { launchBiometricPrompt() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vault_biometric_button")
                        ) {
                            Icon(Icons.Default.Fingerprint, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Unlock with Biometrics")
                        }

                        if (savedPin.isNotBlank()) {
                            OutlinedTextField(
                                value = pinInput,
                                onValueChange = { pinInput = it.take(8) },
                                label = { Text("Vault PIN") },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedButton(
                                onClick = {
                                    if (pinInput == savedPin) {
                                        authError = null
                                        onUnlock()
                                    } else {
                                        authError = "Incorrect Vault PIN"
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Unlock with PIN")
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onUnlock() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("vault_quick_open_button")
                            ) {
                                Text("Open Vault (Set PIN in Settings)")
                            }
                        }

                        authError?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        } else if (vaultItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp)
            ) {
                EmptyLibraryCard(
                    title = "Private Vault is Empty",
                    subtitle = "Encrypt sensitive videos or audio files here. Only unlocked sessions can decrypt them for playback.",
                    primaryActionLabel = "Encrypt & Import Media",
                    onPrimaryAction = onImportToVault
                )
            }
        } else {
            val audioOnly = vaultItems.filter { it.mediaType == MediaType.AUDIO }
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(vaultItems, key = { it.uri }) { item ->
                    if (item.mediaType == MediaType.VIDEO) {
                        VideoMediaCard(
                            item = item,
                            onPlay = { onPlayVideo(item) },
                            onToggleFavorite = {},
                            onMoveToVault = {},
                            onDelete = { onDeleteItem(item) }
                        )
                    } else {
                        val idx = audioOnly.indexOfFirst { it.uri == item.uri }.coerceAtLeast(0)
                        AudioTrackRow(
                            track = item,
                            isCurrentlyPlaying = false,
                            onPlay = { onPlayAudio(audioOnly, idx) },
                            onEnqueue = {},
                            onAddToPlaylist = {},
                            onMoveToVault = {},
                            onDelete = { onDeleteItem(item) }
                        )
                    }
                }
            }
        }
    }
}
