package com.trove.journal.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trove.journal.BuildConfig
import com.trove.journal.backup.ExportFormat
import com.trove.journal.backup.ExportService
import com.trove.journal.data.local.PreferencesRepository
import com.trove.journal.ui.components.TroveCard
import com.trove.journal.ui.components.TroveTopBar
import com.trove.journal.ui.theme.LocalTroveColors
import com.trove.journal.ui.theme.SansFontFamily
import com.trove.journal.ui.theme.TroveSubhead
import com.trove.journal.ui.theme.TroveTitle
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    preferencesRepository: PreferencesRepository,
    exportService: ExportService,
    onNavigateBack: () -> Unit,
    onNavigateToBackup: () -> Unit
) {
    val colors = LocalTroveColors.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val themeMode by preferencesRepository.themeMode.collectAsState(initial = "system")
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
            onBackClick = onNavigateBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 8.dp),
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
                            "light" -> "Light"
                            "dark" -> "Dark"
                            else -> "System"
                        },
                        onClick = { showThemeDialog = true }
                    )

                    SettingDivider()

                    SettingRow(
                        icon = Icons.Outlined.CloudUpload,
                        title = "Google Drive Backup",
                        subtitle = "Last backup: $lastBackupInfo",
                        onClick = onNavigateToBackup
                    )

                    SettingDivider()

                    SettingRow(
                        icon = Icons.Outlined.Lock,
                        title = "Biometric Lock",
                        subtitle = if (biometricLock) "On" else "Off",
                        trailingContent = {
                            Switch(
                                checked = biometricLock,
                                onCheckedChange = { isChecked ->
                                    scope.launch { preferencesRepository.setBiometricLock(isChecked) }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = colors.sage,
                                    uncheckedTrackColor = colors.surfaceVariant
                                )
                            )
                        }
                    )

                    SettingDivider()

                    SettingRow(
                        icon = Icons.Outlined.FileDownload,
                        title = "Export journal",
                        subtitle = "ZIP, Markdown, or JSON",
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column {
                            Text(
                                text = "About Trove",
                                style = TroveTitle.copy(fontSize = 15.sp, color = colors.textPrimary)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Version ${BuildConfig.VERSION_NAME} · Local-first",
                                style = TroveSubhead.copy(fontSize = 12.sp, color = colors.textTertiary)
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.textTertiary,
                        modifier = Modifier.size(20.dp)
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
            containerColor = colors.surfaceCard,
            title = { Text("Appearance", style = TroveTitle.copy(color = colors.textPrimary)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "system" to "System",
                        "light" to "Light",
                        "dark" to "Dark"
                    ).forEach { (mode, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (themeMode == mode) colors.surfaceVariant else Color.Transparent)
                                .border(
                                    width = if (themeMode == mode) 1.dp else 0.dp,
                                    color = if (themeMode == mode) colors.border else Color.Transparent,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    scope.launch { preferencesRepository.setThemeMode(mode) }
                                    showThemeDialog = false
                                }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                fontFamily = SansFontFamily,
                                fontSize = 13.sp,
                                color = colors.textPrimary,
                                fontWeight = if (themeMode == mode) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("Close", color = colors.sage, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            containerColor = colors.surfaceCard,
            title = { Text("Export journal", style = TroveTitle.copy(color = colors.textPrimary)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Choose a format",
                        fontFamily = SansFontFamily,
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
                        Text("Full archive (.zip)", fontFamily = SansFontFamily)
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
                        Text("Markdown (.md)", fontFamily = SansFontFamily, color = colors.textPrimary)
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
                        Text("JSON (.json)", fontFamily = SansFontFamily, color = colors.textPrimary)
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
            containerColor = colors.surfaceCard,
            title = { Text("Trove", style = TroveTitle.copy(color = colors.textPrimary)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "A private journal. Your words stay on this device.",
                        fontFamily = SansFontFamily,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary,
                        lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME}",
                        fontFamily = SansFontFamily,
                        fontSize = 12.sp,
                        color = colors.textTertiary
                    )
                    Text(
                        text = "Local-first Markdown. No accounts required. No tracking.",
                        fontFamily = SansFontFamily,
                        fontSize = 12.sp,
                        color = colors.textSecondary,
                        lineHeight = 18.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("OK", color = colors.sage, fontWeight = FontWeight.SemiBold)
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
                    style = TroveTitle.copy(fontSize = 14.sp, color = colors.textPrimary)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = TroveSubhead.copy(fontSize = 12.sp, color = colors.textSecondary)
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
