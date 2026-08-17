package com.trove.journal.ui.onboarding

import android.app.Activity
import android.net.Uri
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.trove.journal.R
import com.trove.journal.backup.GoogleDriveManager
import com.trove.journal.backup.RestoreService
import com.trove.journal.data.local.PreferencesRepository
import com.trove.journal.data.models.AvatarOption
import com.trove.journal.ui.auth.BiometricAuthHelper
import com.trove.journal.ui.theme.LoraFontFamily
import com.trove.journal.ui.theme.SansFontFamily
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

enum class OnboardingPhase {
    VISUAL_STORY,
    QUIZ_NAME,
    QUIZ_AGE,
    QUIZ_AVATAR,
    QUIZ_EMOTIONS,
    QUIZ_BIO_PREVIEW
}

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
    val keyboardController = LocalSoftwareKeyboardController.current

    val biometricLockEnabled by preferencesRepository.biometricLockEnabled.collectAsState(initial = false)

    var currentPhase by remember { mutableStateOf(OnboardingPhase.VISUAL_STORY) }
    var showRestoreSheet by remember { mutableStateOf(false) }
    var isRestoring by remember { mutableStateOf(false) }
    var restoreStatus by remember { mutableStateOf<String?>(null) }

    // Quiz user answers
    var userName by remember { mutableStateOf("") }
    var userAge by remember { mutableStateOf("") }
    var selectedAvatar by remember { mutableStateOf("avatar_bunny") }
    var selectedFocus by remember { mutableStateOf("Finding inner peace") }
    var selectedGoal by remember { mutableStateOf("Calmer mindset") }
    var selectedRhythm by remember { mutableStateOf("Cozy evenings") }
    var generatedBio by remember { mutableStateOf("") }

    // 3 Streamlined Visual Onboarding Slides (Welcome, Rich In-line Canvas, Local-First Privacy)
    val onboardingDrawables = listOf(
        R.drawable.onboarding_1,
        R.drawable.onboarding_3,
        R.drawable.onboarding_5
    )

    val pagerState = rememberPagerState(pageCount = { onboardingDrawables.size })
    val isLastVisualPage = pagerState.currentPage == onboardingDrawables.size - 1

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

    // Dynamic bio generator algorithm
    fun buildPersonalizedBio(): String {
        val parts = mutableListOf<String>()
        val ageNum = userAge.trim().toIntOrNull()
        if (ageNum != null && ageNum in 5..120) {
            parts.add("$ageNum yrs")
        }

        val focusText = when (selectedFocus) {
            "Finding inner peace" -> "Seeking inner peace"
            "Navigating change" -> "Navigating life transitions"
            "Daily gratitude" -> "Practicing daily gratitude"
            "Healing & letting go" -> "Healing & intentional growth"
            "Creative expression" -> "Creative exploration"
            else -> selectedFocus.ifBlank { "Mindful reflections" }
        }
        parts.add(focusText)

        val goalText = when (selectedGoal) {
            "Calmer mindset" -> "Cultivating calm"
            "Deeper self-awareness" -> "Deeper self-awareness"
            "Consistent reflection" -> "Building mindful clarity"
            "Emotional balance" -> "Emotional balance"
            else -> selectedGoal.ifBlank { "Curious & growing" }
        }
        parts.add(goalText)

        val rhythmText = when (selectedRhythm) {
            "Quiet mornings" -> "Morning reflector"
            "Midday pause" -> "Afternoon mindfulness"
            "Cozy evenings" -> "Evening reflection"
            "Late night stillness" -> "Night contemplation"
            else -> selectedRhythm.ifBlank { "" }
        }
        if (rhythmText.isNotBlank()) {
            parts.add(rhythmText)
        }

        return parts.joinToString(" • ")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFDFBF7))
    ) {
        AnimatedContent(
            targetState = currentPhase,
            transitionSpec = {
                slideInHorizontally { width -> width } + fadeIn() togetherWith
                        slideOutHorizontally { width -> -width } + fadeOut()
            },
            label = "onboarding_phases"
        ) { phase ->
            when (phase) {
                OnboardingPhase.VISUAL_STORY -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // 3 Visual Intro Slides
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

                                // On Slide 3 (Privacy slide), show interactive App Lock setup
                                if (pageIndex == 2) {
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
                                                .background(Color.White.copy(alpha = 0.94f))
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
                                                                onError = {}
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

                        // Top Right "Skip" button
                        AnimatedVisibility(
                            visible = !isLastVisualPage,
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
                                    .background(Color.White.copy(alpha = 0.85f))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        currentPhase = OnboardingPhase.QUIZ_NAME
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

                        // Bottom Navigation Bar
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

                            // Continue Button
                            Button(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    if (isLastVisualPage) {
                                        currentPhase = OnboardingPhase.QUIZ_NAME
                                    } else {
                                        scope.launch {
                                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                        }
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
                                        text = if (isLastVisualPage) "Personalize My Sanctuary" else "Continue",
                                        fontFamily = SansFontFamily,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                OnboardingPhase.QUIZ_NAME -> {
                    QuizScreenLayout(
                        stepIndicator = "1 of 4",
                        icon = Icons.Outlined.Person,
                        title = "What should we call you?",
                        subtitle = "Trove greets you personally each morning and evening.",
                        onBack = { currentPhase = OnboardingPhase.VISUAL_STORY }
                    ) {
                        OutlinedTextField(
                            value = userName,
                            onValueChange = { userName = it },
                            placeholder = { Text("Your name or nickname", color = Color(0xFF9E9284)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    keyboardController?.hide()
                                    if (userName.isNotBlank()) currentPhase = OnboardingPhase.QUIZ_AGE
                                }
                            ),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                                focusedIndicatorColor = Color(0xFF6B7E66),
                                unfocusedIndicatorColor = Color(0xFFE5DECE),
                                focusedTextColor = Color(0xFF2C2523),
                                unfocusedTextColor = Color(0xFF2C2523)
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(30.dp))

                        Button(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                keyboardController?.hide()
                                currentPhase = OnboardingPhase.QUIZ_AGE
                            },
                            enabled = userName.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF6B7E66),
                                contentColor = Color.White,
                                disabledContainerColor = Color(0xFF6B7E66).copy(alpha = 0.4f),
                                disabledContentColor = Color.White.copy(alpha = 0.7f)
                            ),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Text(
                                text = "Next",
                                fontFamily = SansFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                OnboardingPhase.QUIZ_AGE -> {
                    QuizScreenLayout(
                        stepIndicator = "2 of 4",
                        icon = Icons.Outlined.Schedule,
                        title = "What stage of life are you in?",
                        subtitle = "Helps personalize your reflective quotes and journal bio.",
                        onBack = { currentPhase = OnboardingPhase.QUIZ_NAME }
                    ) {
                        OutlinedTextField(
                            value = userAge,
                            onValueChange = { if (it.length <= 3 && it.all { char -> char.isDigit() }) userAge = it },
                            placeholder = { Text("Your age (e.g. 24)", color = Color(0xFF9E9284)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    keyboardController?.hide()
                                    currentPhase = OnboardingPhase.QUIZ_AVATAR
                                }
                            ),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                                focusedIndicatorColor = Color(0xFF6B7E66),
                                unfocusedIndicatorColor = Color(0xFFE5DECE),
                                focusedTextColor = Color(0xFF2C2523),
                                unfocusedTextColor = Color(0xFF2C2523)
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Quick age bracket pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("18-24" to "21", "25-34" to "28", "35-44" to "38", "45+" to "50").forEach { (label, ageVal) ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (userAge == ageVal) Color(0xFF6B7E66) else Color(0xFFF2ECE1))
                                        .clickable {
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            userAge = ageVal
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontFamily = SansFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (userAge == ageVal) Color.White else Color(0xFF5A6657)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(30.dp))

                        Button(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                keyboardController?.hide()
                                currentPhase = OnboardingPhase.QUIZ_AVATAR
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF6B7E66),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Text(
                                text = if (userAge.isNotBlank()) "Next" else "Skip Age",
                                fontFamily = SansFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                OnboardingPhase.QUIZ_AVATAR -> {
                    QuizScreenLayout(
                        stepIndicator = "3 of 4",
                        icon = Icons.Outlined.Spa,
                        title = "Choose your avatar",
                        subtitle = "Pick a cozy companion to represent your journaling sanctuary.",
                        onBack = { currentPhase = OnboardingPhase.QUIZ_AGE }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            val avatarList = AvatarOption.ALL

                            for (row in avatarList.chunked(2)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    for (avatar in row) {
                                        val isSelected = selectedAvatar == avatar.key
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(20.dp))
                                                .background(if (isSelected) Color(0xFF6B7E66).copy(alpha = 0.12f) else Color.White)
                                                .border(
                                                    width = if (isSelected) 2.dp else 1.dp,
                                                    color = if (isSelected) Color(0xFF6B7E66) else Color(0xFFE5DECE),
                                                    shape = RoundedCornerShape(20.dp)
                                                )
                                                .clickable {
                                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                    selectedAvatar = avatar.key
                                                }
                                                .padding(vertical = 14.dp, horizontal = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(68.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(0xFFF4EDE4))
                                                        .border(
                                                            width = if (isSelected) 2.dp else 0.dp,
                                                            color = if (isSelected) Color(0xFF6B7E66) else Color.Transparent,
                                                            shape = CircleShape
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Image(
                                                        painter = painterResource(id = avatar.drawableRes),
                                                        contentDescription = avatar.title,
                                                        modifier = Modifier
                                                            .size(56.dp)
                                                            .clip(CircleShape),
                                                        contentScale = ContentScale.Crop
                                                    )
                                                }

                                                Spacer(modifier = Modifier.height(8.dp))

                                                Text(
                                                    text = avatar.title,
                                                    fontFamily = SansFontFamily,
                                                    fontSize = 13.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) Color(0xFF435240) else Color(0xFF2C2523)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Button(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    currentPhase = OnboardingPhase.QUIZ_EMOTIONS
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF6B7E66),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                Text(
                                    text = "Continue",
                                    fontFamily = SansFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }

                OnboardingPhase.QUIZ_EMOTIONS -> {
                    QuizScreenLayout(
                        stepIndicator = "4 of 4",
                        icon = Icons.Outlined.Psychology,
                        title = "Your Mindful Intentions",
                        subtitle = "Select what resonates most with your current headspace.",
                        onBack = { currentPhase = OnboardingPhase.QUIZ_AVATAR }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            // Question 1: Focus
                            Text(
                                text = "What is your main focus right now?",
                                fontFamily = SansFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2C2523)
                            )
                            val focusOptions = listOf(
                                "Finding inner peace",
                                "Navigating change",
                                "Daily gratitude",
                                "Healing & letting go",
                                "Creative expression"
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    focusOptions.forEach { option ->
                                        val isSelected = selectedFocus == option
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(if (isSelected) Color(0xFF6B7E66) else Color.White)
                                                .border(
                                                    width = 1.dp,
                                                    color = if (isSelected) Color(0xFF6B7E66) else Color(0xFFE5DECE),
                                                    shape = RoundedCornerShape(14.dp)
                                                )
                                                .clickable {
                                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                    selectedFocus = option
                                                }
                                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = option,
                                                fontFamily = SansFontFamily,
                                                fontSize = 13.sp,
                                                color = if (isSelected) Color.White else Color(0xFF2C2523),
                                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                        }
                                    }
                                }
                            }

                            // Question 2: Emotional Goal
                            Text(
                                text = "What is your emotional goal?",
                                fontFamily = SansFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2C2523)
                            )
                            val goalOptions = listOf(
                                "Calmer mindset",
                                "Deeper self-awareness",
                                "Consistent reflection",
                                "Emotional balance"
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                goalOptions.forEach { option ->
                                    val isSelected = selectedGoal == option
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (isSelected) Color(0xFF6B7E66) else Color.White)
                                            .border(
                                                width = 1.dp,
                                                color = if (isSelected) Color(0xFF6B7E66) else Color(0xFFE5DECE),
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .clickable {
                                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                selectedGoal = option
                                            }
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = option,
                                            fontFamily = SansFontFamily,
                                            fontSize = 13.sp,
                                            color = if (isSelected) Color.White else Color(0xFF2C2523),
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    }
                                }
                            }

                            // Question 3: Time Rhythm
                            Text(
                                text = "When do you feel most reflective?",
                                fontFamily = SansFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2C2523)
                            )
                            val rhythmOptions = listOf(
                                "Quiet mornings",
                                "Midday pause",
                                "Cozy evenings",
                                "Late night stillness"
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                rhythmOptions.forEach { option ->
                                    val isSelected = selectedRhythm == option
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (isSelected) Color(0xFF6B7E66) else Color.White)
                                            .border(
                                                width = 1.dp,
                                                color = if (isSelected) Color(0xFF6B7E66) else Color(0xFFE5DECE),
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .clickable {
                                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                selectedRhythm = option
                                            }
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = option,
                                            fontFamily = SansFontFamily,
                                            fontSize = 13.sp,
                                            color = if (isSelected) Color.White else Color(0xFF2C2523),
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Button(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    generatedBio = buildPersonalizedBio()
                                    currentPhase = OnboardingPhase.QUIZ_BIO_PREVIEW
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF6B7E66),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                Text(
                                    text = "Generate My Profile Bio ✨",
                                    fontFamily = SansFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Spacer(modifier = Modifier.height(20.dp))
                        }
                    }
                }

                OnboardingPhase.QUIZ_BIO_PREVIEW -> {
                    QuizScreenLayout(
                        stepIndicator = "Complete",
                        icon = Icons.Outlined.Spa,
                        title = "Your Personal Sanctuary",
                        subtitle = "We've created a custom profile bio based on your mindful answers.",
                        onBack = { currentPhase = OnboardingPhase.QUIZ_EMOTIONS }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Personalized Profile Card Preview
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(Color.White)
                                    .border(1.dp, Color(0xFFE5DECE), RoundedCornerShape(24.dp))
                                    .padding(20.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .size(76.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFF4EDE4))
                                            .border(2.dp, Color(0xFF6B7E66), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Image(
                                            painter = painterResource(id = AvatarOption.getDrawable(selectedAvatar)),
                                            contentDescription = "Chosen Avatar",
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(CircleShape),
                                            contentScale = ContentScale.Crop
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Text(
                                        text = "Hello, ${userName.trim().ifBlank { "You" }} 🌿",
                                        fontFamily = LoraFontFamily,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2C2523)
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = generatedBio,
                                        fontFamily = SansFontFamily,
                                        fontSize = 13.sp,
                                        color = Color(0xFF5A6657),
                                        textAlign = TextAlign.Center,
                                        lineHeight = 18.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    )
                                }
                            }

                            // Edit Bio Field
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        tint = Color(0xFF7A7067),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Customize Bio",
                                        fontFamily = SansFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF7A7067)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = generatedBio,
                                    onValueChange = { generatedBio = it },
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = Color.White,
                                        unfocusedContainerColor = Color.White,
                                        focusedIndicatorColor = Color(0xFF6B7E66),
                                        unfocusedIndicatorColor = Color(0xFFE5DECE),
                                        focusedTextColor = Color(0xFF2C2523),
                                        unfocusedTextColor = Color(0xFF2C2523)
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                    maxLines = 3
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Begin Journaling Button
                            Button(
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                    // Save name, customized bio, and chosen avatar to preferences
                                    scope.launch {
                                        preferencesRepository.updateProfile(
                                            name = userName.trim().ifBlank { "You" },
                                            intention = generatedBio.trim().ifBlank { "Mindful • Curious • Growing" },
                                            avatar = selectedAvatar
                                        )
                                    }
                                    showRestoreSheet = true
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF6B7E66),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "Enter Trove 🌿",
                                        fontFamily = SansFontFamily,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))
                        }
                    }
                }
            }
        }

        // Post-Onboarding Restore & Backup Sheet
        if (showRestoreSheet) {
            ModalBottomSheet(
                onDismissRequest = {
                    showRestoreSheet = false
                    onFinishOnboarding()
                },
                containerColor = Color(0xFFFAF7F2),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF6B7E66).copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudDownload,
                            contentDescription = null,
                            tint = Color(0xFF5A6657),
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Restore Previous Memories?",
                        fontFamily = LoraFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2C2523),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "If you previously backed up your journal on Google Drive or saved a local .zip archive, you can restore all your memories right now.",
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
}

@Composable
private fun QuizScreenLayout(
    stepIndicator: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        // Top Header with Step Badge and Back target
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF2ECE1))
                    .clickable { onBack() }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "← Back",
                    fontFamily = SansFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF5A6657)
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF6B7E66).copy(alpha = 0.15f))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = stepIndicator,
                    fontFamily = SansFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF6B7E66)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Icon Header
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(Color(0xFF6B7E66).copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFF5A6657),
                modifier = Modifier.size(26.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = title,
            fontFamily = LoraFontFamily,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF2C2523),
            lineHeight = 30.sp
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = subtitle,
            fontFamily = SansFontFamily,
            fontSize = 13.sp,
            color = Color(0xFF7A7067),
            lineHeight = 18.sp
        )

        Spacer(modifier = Modifier.height(26.dp))

        content()
    }
}
