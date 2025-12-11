package com.example.ui.screens.settings

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.repository.BackupRepository
import com.example.ui.components.FocusPrimaryButton
import com.example.ui.components.FocusSecondaryButton
import kotlinx.coroutines.launch

@Composable
fun BackupRestoreScreen(
    backupRepository: BackupRepository,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var lastBackupPayload by remember { mutableStateOf<String?>(null) }
    var restoreInput by remember { mutableStateOf("") }
    var showRestoreDialog by remember { mutableStateOf(false) }
    var showDriveDialog by remember { mutableStateOf(false) }

    fun shareExport(content: String, mimeType: String, title: String) {
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, content)
            type = mimeType
        }
        val shareIntent = Intent.createChooser(sendIntent, title)
        context.startActivity(shareIntent)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier.testTag("backup_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Backup & Data",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Encrypted Backup Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Encrypted Local Backup",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Encrypted with Android Keystore AES-GCM and integrity-validated with SHA-256.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                FocusPrimaryButton(
                    text = "Create Encrypted Backup",
                    onClick = {
                        scope.launch {
                            isLoading = true
                            try {
                                val pkg = backupRepository.createEncryptedBackup()
                                lastBackupPayload = pkg
                                Toast.makeText(context, "Encrypted backup package generated", Toast.LENGTH_SHORT).show()
                                shareExport(pkg, "text/plain", "Share Encrypted Backup")
                            } catch (e: Exception) {
                                Toast.makeText(context, "Backup error: ${e.message}", Toast.LENGTH_LONG).show()
                            } finally {
                                isLoading = false
                            }
                        }
                    },
                    testTag = "create_backup_button"
                )

                Spacer(modifier = Modifier.height(12.dp))

                FocusSecondaryButton(
                    text = "Restore from Encrypted Backup",
                    onClick = { showRestoreDialog = true },
                    testTag = "open_restore_dialog_button"
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Google Drive Cloud Backup Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Google Drive Cloud Backup",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Push or restore your encrypted practice history (FocusBreathe_Encrypted_Backup.pvault) directly with Google Drive.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                FocusPrimaryButton(
                    text = "Google Drive Cloud Sync",
                    onClick = { showDriveDialog = true },
                    testTag = "google_drive_sync_button"
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Export Data Options (CSV / JSON)
        Text(
            text = "Export Plain History",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(10.dp))

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Export your practice records for your own records or spreadsheets.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FocusSecondaryButton(
                        text = "Export CSV",
                        onClick = {
                            scope.launch {
                                val exp = backupRepository.generateExportData()
                                shareExport(exp.csvContent, "text/csv", "Export Practice CSV")
                            }
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "export_csv_button"
                    )

                    FocusSecondaryButton(
                        text = "Export JSON",
                        onClick = {
                            scope.launch {
                                val exp = backupRepository.generateExportData()
                                shareExport(exp.jsonContent, "application/json", "Export Practice JSON")
                            }
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "export_json_button"
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    // Restore Dialog
    if (showRestoreDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            title = { Text("Restore From Backup") },
            text = {
                Column {
                    Text(
                        text = "Paste your encrypted backup JSON string below. The app will verify checksum integrity and Keystore signature before restoring.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = restoreInput,
                        onValueChange = { restoreInput = it },
                        label = { Text("Backup Payload") },
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth().testTag("restore_payload_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (restoreInput.isNotBlank()) {
                            scope.launch {
                                val result = backupRepository.restoreFromEncryptedBackup(restoreInput.trim())
                                result.onSuccess { count ->
                                    Toast.makeText(context, "Restored $count records successfully", Toast.LENGTH_LONG).show()
                                    showRestoreDialog = false
                                    restoreInput = ""
                                }.onFailure { e ->
                                    Toast.makeText(context, "Restore failed: ${e.message}", Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    }
                ) { Text("Restore") }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Google Drive Dialog
    if (showDriveDialog) {
        var driveToken by remember { mutableStateOf("") }
        var isWorking by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!isWorking) showDriveDialog = false },
            title = { Text("Google Drive Cloud Sync", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Store or restore an encrypted snapshot (FocusBreathe_Encrypted_Backup.pvault) directly with Google Drive.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = driveToken,
                        onValueChange = { driveToken = it },
                        label = { Text("Google OAuth Token (optional for local snapshot)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        enabled = !isWorking,
                        onClick = {
                            isWorking = true
                            scope.launch {
                                try {
                                    val token = driveToken.trim().ifEmpty { null }
                                    val result = backupRepository.pushToGoogleDrive(context, token)
                                    result.onSuccess {
                                        Toast.makeText(context, "Cloud sync success: $it", Toast.LENGTH_LONG).show()
                                        showDriveDialog = false
                                    }.onFailure { e ->
                                        Toast.makeText(context, "Sync failed: ${e.message}", Toast.LENGTH_LONG).show()
                                    }
                                } finally {
                                    isWorking = false
                                }
                            }
                        }
                    ) {
                        Text("Push to Drive")
                    }
                    TextButton(
                        enabled = !isWorking,
                        onClick = {
                            isWorking = true
                            scope.launch {
                                try {
                                    val token = driveToken.trim().ifEmpty { null }
                                    val result = backupRepository.restoreFromGoogleDrive(context, token)
                                    result.onSuccess { count ->
                                        Toast.makeText(context, "Restored $count records from Drive!", Toast.LENGTH_LONG).show()
                                        showDriveDialog = false
                                    }.onFailure { e ->
                                        Toast.makeText(context, "Restore failed: ${e.message}", Toast.LENGTH_LONG).show()
                                    }
                                } finally {
                                    isWorking = false
                                }
                            }
                        }
                    ) {
                        Text("Restore")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isWorking,
                    onClick = { showDriveDialog = false }
                ) {
                    Text("Close")
                }
            }
        )
    }
}
