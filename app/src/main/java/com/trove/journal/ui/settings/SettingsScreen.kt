package com.trove.journal.ui.settings

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trove.journal.backup.ExportFormat
import com.trove.journal.backup.ExportService
import com.trove.journal.data.local.PreferencesRepository
import com.trove.journal.ui.components.TroveCard
import com.trove.journal.ui.components.TroveTopBar
import com.trove.journal.ui.theme.LoraFontFamily
import com.trove.journal.ui.theme.SansFontFamily
import com.trove.journal.ui.theme.LocalTroveColors
import kotlinx.coroutines.launch
import java.util.Calendar

@Composable
fun SettingsScreen(
    preferencesRepository: PreferencesRepository,
    exportService: ExportService,
    onNavigateBack: () -> Unit,
    onNavigateToBackup: () -> Unit
) {
    val colors = LocalTroveColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val themeMode by preferencesRepository.themeMode.collectAsState(initial = "system")
    val reminderEnabled by preferencesRepository.reminderEnabled.collectAsState(initial = false)
    val reminderTime by preferencesRepository.reminderTime.collectAsState(initial = "Daily at 8:00 AM")
    val biometricLock by preferencesRepository.biometricLockEnabled.collectAsState(initial = false)
    val lastBackupInfo by preferencesRepository.lastBackupInfo.collectAsState(initial = "Never")

    var showThemeDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
    ) {
        TroveTopBar(
            title = "Settings",
            onBackClick = onNavigateBack,
            onToggleTheme = {
                scope.launch {
                    val nextTheme = if (colors.isDark) "light" else "dark"
                    preferencesRepository.setThemeMode(nextTheme)
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Preferences Group Card
            TroveCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 24.dp,
                backgroundColor = colors.surfaceCard
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Theme Row
                    SettingRow(
                        icon = Icons.Outlined.Palette,
                        title = "Appearance",
                        subtitle = when (themeMode) {
                            "light" -> "Light mode (Warm paper)"
                            "dark" -> "Dark mode (Midnight)"
                            else -> "System default"
                        },
                        onClick = { showThemeDialog = true }
                    )

                    SettingDivider()

                    // Reminders Row
                    SettingRow(
                        icon = Icons.Outlined.Notifications,
                        title = "Daily Reminders",
                        subtitle = if (reminderEnabled) reminderTime else "Off",
                        onClick = {
                            val cal = Calendar.getInstance()
                            TimePickerDialog(
                                context,
                                { _, hour, minute ->
                                    val formattedTime = String.format(
                                        "Daily at %d:%02d %s",
                                        if (hour % 12 == 0) 12 else hour % 12,
                                        minute,
                                        if (hour >= 12) "PM" else "AM"
                                    )
                                    scope.launch {
                                        preferencesRepository.setReminder(true, formattedTime)
                                    }
                                },
                                cal.get(Calendar.HOUR_OF_DAY),
                                cal.get(Calendar.MINUTE),
                                false
                            ).show()
                        }
                    )

                    SettingDivider()

                    // Google Drive Backup Row
                    SettingRow(
                        icon = Icons.Outlined.CloudUpload,
                        title = "Google Drive Backup",
                        subtitle = "Last backup: $lastBackupInfo",
                        onClick = onNavigateToBackup
                    )

                    SettingDivider()

                    // Privacy & App Lock Row
                    SettingRow(
                        icon = Icons.Outlined.Lock,
                        title = "Biometric Lock",
                        subtitle = if (biometricLock) "Lock enabled" else "Fingerprint or PIN protection",
                        trailingContent = {
                            Switch(
                                checked = biometricLock,
                                onCheckedChange = { isChecked ->
                                    scope.launch { preferencesRepository.setBiometricLock(isChecked) }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = colors.sage
                                )
                            )
                        }
                    )

                    SettingDivider()

                    // Export Journal Row
                    SettingRow(
                        icon = Icons.Outlined.FileDownload,
                        title = "Export Journal",
                        subtitle = "Download ZIP, Markdown, or JSON archive",
                        onClick = { showExportDialog = true }
                    )
                }
            }

            // About Trove Card
            TroveCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 24.dp,
                backgroundColor = colors.surfaceCard,
                onClick = { showAboutDialog = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "About Trove",
                            fontFamily = LoraFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Version 1.0.0 • Local-First",
                            fontSize = 11.sp,
                            color = colors.textTertiary
                        )
                    }

                    Text(
                        text = "›",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textTertiary
                    )
                }
            }

            Spacer(modifier = Modifier.height(60.dp))
        }
    }

    // Dialogs
    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("Appearance", fontFamily = LoraFontFamily) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "system" to "System default",
                        "light" to "Light mode (Warm paper)",
                        "dark" to "Dark mode (Midnight)"
                    ).forEach { (mode, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (themeMode == mode) colors.surfaceVariant else Color.Transparent)
                                .clickable {
                                    scope.launch { preferencesRepository.setThemeMode(mode) }
                                    showThemeDialog = false
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                color = colors.textPrimary,
                                fontWeight = if (themeMode == mode) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("Close", color = colors.sage)
                }
            }
        )
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Export Journal", fontFamily = LoraFontFamily) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Choose export format:",
                        fontSize = 12.sp,
                        color = colors.textSecondary
                    )

                    Button(
                        onClick = {
                            scope.launch {
                                val result = exportService.exportJournal(ExportFormat.ZIP_ARCHIVE)
                                if (result.isSuccess) {
                                    exportService.shareExportedFile(result.getOrThrow())
                                }
                            }
                            showExportDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.sage),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Complete Trove Archive (.zip)")
                    }

                    Button(
                        onClick = {
                            scope.launch {
                                val result = exportService.exportJournal(ExportFormat.MARKDOWN_BUNDLE)
                                if (result.isSuccess) {
                                    exportService.shareExportedFile(result.getOrThrow())
                                }
                            }
                            showExportDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceVariant),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Markdown Document (.md)", color = colors.textPrimary)
                    }

                    Button(
                        onClick = {
                            scope.launch {
                                val result = exportService.exportJournal(ExportFormat.JSON_FILE)
                                if (result.isSuccess) {
                                    exportService.shareExportedFile(result.getOrThrow())
                                }
                            }
                            showExportDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceVariant),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("JSON Data File (.json)", color = colors.textPrimary)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("Trove", fontFamily = LoraFontFamily) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Everything necessary. Nothing distracting.",
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                        color = colors.sage
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Trove is an intentionally simple, private, local-first journaling application. No database, no telemetry, no tracking.",
                        fontSize = 12.sp,
                        color = colors.textSecondary,
                        lineHeight = 18.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("OK", color = colors.sage)
                }
            }
        )
    }
}

@Composable
fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val colors = LocalTroveColors.current
    val clickableModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else Modifier

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(clickableModifier)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = colors.textSecondary,
                modifier = Modifier.size(22.dp)
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column {
                Text(
                    text = title,
                    fontFamily = SansFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = colors.textSecondary
                )
            }
        }

        if (trailingContent != null) {
            trailingContent()
        } else {
            Text(
                text = "›",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textTertiary
            )
        }
    }
}

@Composable
fun SettingDivider() {
    val colors = LocalTroveColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .padding(horizontal = 18.dp)
            .background(colors.border.copy(alpha = 0.4f))
    )
}
