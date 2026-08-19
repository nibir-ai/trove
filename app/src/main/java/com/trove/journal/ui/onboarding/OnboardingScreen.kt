package com.trove.journal.ui.onboarding

import android.app.Activity
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.trove.journal.R
import com.trove.journal.backup.GoogleDriveManager
import com.trove.journal.backup.RestoreService
import com.trove.journal.data.local.PreferencesRepository
import com.trove.journal.ui.auth.BiometricAuthHelper
import com.trove.journal.ui.theme.LocalTroveColors
import com.trove.journal.ui.theme.SansFontFamily
import com.trove.journal.ui.theme.TroveHeadline
import com.trove.journal.ui.theme.TroveSubhead
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

@Composable
fun OnboardingScreen(
    preferencesRepository: PreferencesRepository,
    restoreService: RestoreService,
    googleDriveManager: GoogleDriveManager,
    onFinishOnboarding: () -> Unit
) {
    val colors = LocalTroveColors.current
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()
    val biometricLockEnabled by preferencesRepository.biometricLockEnabled.collectAsState(initial = false)

    var isRestoring by remember { mutableStateOf(false) }
    var restoreStatus by remember { mutableStateOf<String?>(null) }
    var showRestoreOptions by remember { mutableStateOf(false) }

    fun finish() {
        scope.launch {
            onFinishOnboarding()
        }
    }

    val localZipPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        isRestoring = true
        restoreStatus = "Restoring backup…"
        scope.launch {
            try {
                val tempFile = File(context.cacheDir, "onboarding_restore_${System.currentTimeMillis()}.zip")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tempFile).use { output -> input.copyTo(output) }
                }
                val result = restoreService.restoreArchive(tempFile)
                if (result.isSuccess) {
                    Toast.makeText(context, "Restored ${result.getOrThrow().entryCount} entries", Toast.LENGTH_LONG).show()
                    onFinishOnboarding()
                } else {
                    restoreStatus = "Restore failed: ${result.exceptionOrNull()?.message ?: "Unknown error"}"
                }
            } catch (error: Exception) {
                restoreStatus = "Could not read backup file: ${error.message}"
            } finally {
                isRestoring = false
            }
        }
    }

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) {
            restoreStatus = "Google Drive sign-in was cancelled."
            return@rememberLauncherForActivityResult
        }
        val account = googleDriveManager.handleSignInResult(result.data)
        if (account == null) {
            restoreStatus = "Trove could not access Google Drive."
            return@rememberLauncherForActivityResult
        }
        isRestoring = true
        restoreStatus = "Looking for a Trove backup…"
        scope.launch {
            try {
                val tempFile = File(context.cacheDir, "drive_restore.zip")
                val download = googleDriveManager.downloadRemoteBackup(tempFile)
                if (download.isFailure) {
                    restoreStatus = "No Trove backup found in Google Drive."
                } else {
                    restoreStatus = "Restoring…"
                    val restored = restoreService.restoreArchive(download.getOrThrow())
                    if (restored.isSuccess) {
                        Toast.makeText(context, "Restored ${restored.getOrThrow().entryCount} entries", Toast.LENGTH_LONG).show()
                        onFinishOnboarding()
                    } else {
                        restoreStatus = "Restore failed: ${restored.exceptionOrNull()?.message ?: "Unknown error"}"
                    }
                }
            } catch (error: Exception) {
                restoreStatus = "Google Drive restore failed: ${error.message}"
            } finally {
                isRestoring = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(28.dp))

            // Logo & App Name
            Image(
                painter = painterResource(id = if (colors.isDark) R.drawable.trove_logo_dark else R.drawable.trove_logo_light),
                contentDescription = "Trove",
                modifier = Modifier.height(36.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "A private journal\non this device",
                style = TroveHeadline.copy(
                    fontSize = 28.sp,
                    lineHeight = 34.sp,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Your entries stay local as plain Markdown. No account required.",
                style = TroveSubhead.copy(
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                ),
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(32.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surfaceCard)
                    .border(1.dp, colors.border.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(colors.sageContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Folder,
                            contentDescription = null,
                            tint = colors.sage,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.size(14.dp))
                    Column {
                        Text(
                            text = "Yours alone",
                            fontFamily = SansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "No cloud lock-in. Files you can open anywhere.",
                            fontFamily = SansFontFamily,
                            fontSize = 12.sp,
                            color = colors.textSecondary,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Feature Card 2: Biometric Privacy Lock Toggle
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surfaceCard)
                    .border(1.dp, colors.border.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                    .padding(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.size(14.dp))
                        Column {
                            Text(
                                text = "Biometric Lock",
                                fontFamily = SansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Require fingerprint or face ID to open",
                                fontFamily = SansFontFamily,
                                fontSize = 12.sp,
                                color = colors.textSecondary
                            )
                        }
                    }

                    Switch(
                        checked = biometricLockEnabled,
                        onCheckedChange = { enabled ->
                            if (!enabled) {
                                scope.launch { preferencesRepository.setBiometricLock(false) }
                            } else if (activity != null && BiometricAuthHelper.isBiometricAvailable(activity)) {
                                BiometricAuthHelper.showBiometricPrompt(
                                    activity = activity,
                                    onSuccess = { scope.launch { preferencesRepository.setBiometricLock(true) } },
                                    onError = { message -> Toast.makeText(context, message, Toast.LENGTH_SHORT).show() }
                                )
                            } else {
                                Toast.makeText(context, "Biometric security is not available on this device.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = colors.sage,
                            uncheckedTrackColor = colors.surfaceVariant
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Restore Migration section
            if (!showRestoreOptions) {
                OutlinedButton(
                    onClick = { showRestoreOptions = true },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.textSecondary),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Restore a backup", fontFamily = SansFontFamily, fontSize = 13.sp)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.surfaceCard)
                        .border(1.dp, colors.border.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Restore",
                        fontFamily = SansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    if (isRestoring) {
                        CircularProgressIndicator(color = colors.sage, modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    restoreStatus?.let {
                        Text(it, color = colors.sage, fontSize = 12.sp, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                restoreStatus = null
                                googleSignInLauncher.launch(googleDriveManager.getSignInIntent())
                            },
                            enabled = !isRestoring,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Text("Google Drive", fontFamily = SansFontFamily, fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                restoreStatus = null
                                localZipPicker.launch("application/zip")
                            },
                            enabled = !isRestoring,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Text("ZIP File", fontFamily = SansFontFamily, fontSize = 12.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        Button(
            onClick = { finish() },
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.sage,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Text(
                text = "Start journaling",
                fontFamily = SansFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
        }
    }
}
