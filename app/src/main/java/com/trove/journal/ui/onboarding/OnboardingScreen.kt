package com.trove.journal.ui.onboarding

import android.app.Activity
import android.net.Uri
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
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
import com.trove.journal.ui.theme.LoraFontFamily
import com.trove.journal.ui.theme.SansFontFamily
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    preferencesRepository: PreferencesRepository,
    restoreService: RestoreService,
    googleDriveManager: GoogleDriveManager,
    onFinishOnboarding: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val activity = context as? FragmentActivity

    val biometricLockEnabled by preferencesRepository.biometricLockEnabled.collectAsState(initial = false)

    var showRestoreSheet by remember { mutableStateOf(false) }
    var isRestoring by remember { mutableStateOf(false) }
    var restoreStatus by remember { mutableStateOf<String?>(null) }

    val onboardingDrawables = listOf(
        R.drawable.onboarding_1,
        R.drawable.onboarding_2,
        R.drawable.onboarding_3,
        R.drawable.onboarding_4,
        R.drawable.onboarding_5,
        R.drawable.onboarding_6,
        R.drawable.onboarding_finish
    )

    val pagerState = rememberPagerState(pageCount = { onboardingDrawables.size })
    val isLastPage = pagerState.currentPage == onboardingDrawables.size - 1

    // Local .zip file picker for restore
    val localZipPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            isRestoring = true
            restoreStatus = "Restoring local backup archive…"
            scope.launch {
                try {
                    val tempFile = File(context.cacheDir, "picked_restore_${System.currentTimeMillis()}.zip")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(tempFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                    val result = restoreService.restoreArchive(tempFile)
                    if (result.isSuccess) {
                        Toast.makeText(context, "Restored ${result.getOrThrow().entryCount} entries successfully!", Toast.LENGTH_LONG).show()
                        showRestoreSheet = false
                        onFinishOnboarding()
                    } else {
                        restoreStatus = "Restore failed: ${result.exceptionOrNull()?.message}"
                    }
                } catch (e: Exception) {
                    restoreStatus = "Error reading archive: ${e.message}"
                } finally {
                    isRestoring = false
                }
            }
        }
    }

    // Google Sign-In Launcher for Drive restore
    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val account = googleDriveManager.handleSignInResult(result.data)
            if (account != null) {
                isRestoring = true
                restoreStatus = "Connecting to Google Drive (${account.email})…"
                scope.launch {
                    try {
                        val tempRestoreFile = File(context.cacheDir, "drive_restore.zip")
                        val downloadResult = googleDriveManager.downloadRemoteBackup(tempRestoreFile)
                        if (downloadResult.isSuccess) {
                            restoreStatus = "Applying journal data…"
                            val restoreRes = restoreService.restoreArchive(downloadResult.getOrThrow())
                            if (restoreRes.isSuccess) {
                                Toast.makeText(context, "Restored ${restoreRes.getOrThrow().entryCount} entries from Google Drive!", Toast.LENGTH_LONG).show()
                                showRestoreSheet = false
                                onFinishOnboarding()
                            } else {
                                restoreStatus = "Restore failed: ${restoreRes.exceptionOrNull()?.message}"
                            }
                        } else {
                            restoreStatus = "No backup found on Google Drive (${account.email}). You can start fresh or choose a local backup (.zip)."
                            Toast.makeText(context, "No backup found on this Google Drive account.", Toast.LENGTH_LONG).show()
                        }
                    } catch (e: Exception) {
                        restoreStatus = "Google Drive: ${e.message}"
                        Toast.makeText(context, "Google Drive: ${e.message}", Toast.LENGTH_LONG).show()
                    } finally {
                        isRestoring = false
                    }
                }
            } else {
                restoreStatus = "Google Sign-In was cancelled or access denied."
            }
        } else {
            restoreStatus = "Google Sign-In was cancelled or access denied."
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFDFBF7))
    ) {
        // Horizontal Pager with Full-Screen Artwork Backgrounds
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { pageIndex ->
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = onboardingDrawables[pageIndex]),
                    contentDescription = "Onboarding slide ${pageIndex + 1}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                // On the 5th slide (page index 4 - Privacy slide), show interactive App Lock setup
                if (pageIndex == 4) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 145.dp)
                            .padding(horizontal = 24.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.White.copy(alpha = 0.92f))
                                .border(
                                    width = 1.dp,
                                    color = if (biometricLockEnabled) Color(0xFF6B7E66) else Color(0xFFE5DECE),
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (biometricLockEnabled) Color(0xFF6B7E66).copy(alpha = 0.15f)
                                                else Color(0xFFF2ECE1)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (biometricLockEnabled) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                                            contentDescription = null,
                                            tint = if (biometricLockEnabled) Color(0xFF6B7E66) else Color(0xFF7A7067),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column {
                                        Text(
                                            text = if (biometricLockEnabled) "App Lock Enabled" else "Enable App Lock",
                                            fontFamily = LoraFontFamily,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF2C2523)
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Fingerprint, Face, PIN, or Pattern",
                                            fontFamily = SansFontFamily,
                                            fontSize = 11.sp,
                                            color = Color(0xFF7A7067)
                                        )
                                    }
                                }

                                Switch(
                                    checked = biometricLockEnabled,
                                    onCheckedChange = { enable ->
                                        if (enable && activity != null) {
                                            BiometricAuthHelper.showBiometricPrompt(
                                                activity = activity,
                                                onSuccess = {
                                                    scope.launch {
                                                        preferencesRepository.setBiometricLock(true)
                                                    }
                                                },
                                                onError = {
                                                    // Fallback or cancelled
                                                }
                                            )
                                        } else {
                                            scope.launch {
                                                preferencesRepository.setBiometricLock(false)
                                            }
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = Color(0xFF6B7E66),
                                        uncheckedThumbColor = Color(0xFF7A7067),
                                        uncheckedTrackColor = Color(0xFFE5DECE)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Right "Skip" button (always available across onboarding)
        AnimatedVisibility(
            visible = !isLastPage,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 16.dp, end = 20.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.8f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        scope.launch {
                            pagerState.animateScrollToPage(onboardingDrawables.size - 1)
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Skip",
                    fontFamily = SansFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF5A6657)
                )
            }
        }

        // Bottom Controls Container
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Page Indicator Dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(onboardingDrawables.size) { index ->
                    val isCurrent = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (isCurrent) 22.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (isCurrent) Color(0xFF6B7E66)
                                else Color(0xFF6B7E66).copy(alpha = 0.25f)
                            )
                    )
                }
            }

            // Action Button (Next or Begin Journaling / Restore)
            if (isLastPage) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            showRestoreSheet = true
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF6B7E66),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(26.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Begin Journaling",
                                fontFamily = SansFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            } else {
                Button(
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF6B7E66),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Continue",
                            fontFamily = SansFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    // Cozy Restore Pop-up / Bottom Sheet after onboarding
    if (showRestoreSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                if (!isRestoring) {
                    showRestoreSheet = false
                    onFinishOnboarding()
                }
            },
            containerColor = Color(0xFFFDFBF7)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF6B7E66).copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Restore,
                        contentDescription = null,
                        tint = Color(0xFF6B7E66),
                        modifier = Modifier.size(30.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Welcome to Trove",
                    fontFamily = LoraFontFamily,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF2C2523)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Would you like to restore your existing journal entries from a backup or start fresh?",
                    fontFamily = SansFontFamily,
                    fontSize = 13.sp,
                    color = Color(0xFF7A7067),
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(24.dp))

                if (isRestoring) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = Color(0xFF6B7E66),
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = restoreStatus ?: "Restoring memories…",
                            fontFamily = SansFontFamily,
                            fontSize = 13.sp,
                            color = Color(0xFF5A6657)
                        )
                    }
                } else {
                    if (restoreStatus != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFFF7EFE6))
                                .border(1.dp, Color(0xFFE2D6C5), RoundedCornerShape(14.dp))
                                .padding(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = Color(0xFF8C7355),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = restoreStatus!!,
                                    fontFamily = SansFontFamily,
                                    fontSize = 12.sp,
                                    color = Color(0xFF6B5842),
                                    lineHeight = 16.sp,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    // 1. Restore from Google Drive Button
                    Button(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            val intent = googleDriveManager.getSignInIntent()
                            googleSignInLauncher.launch(intent)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF6B7E66),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Restore from Google Drive",
                                fontFamily = SansFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // 2. Restore from Local Backup (.zip) Button
                    Button(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            localZipPickerLauncher.launch("application/zip")
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFF2ECE1),
                            contentColor = Color(0xFF2C2523)
                        ),
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FolderZip,
                                contentDescription = null,
                                tint = Color(0xFF5A6657),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Restore from Local Backup (.zip)",
                                fontFamily = SansFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 3. Start Fresh Button
                    OutlinedButton(
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            showRestoreSheet = false
                            onFinishOnboarding()
                        },
                        shape = RoundedCornerShape(18.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(
                            text = "Start Fresh",
                            fontFamily = SansFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF7A7067)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
