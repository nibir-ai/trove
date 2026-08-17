package com.trove.journal

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.compose.rememberNavController
import com.trove.journal.ui.auth.BiometricAuthHelper
import com.trove.journal.ui.auth.BiometricLockScreen
import com.trove.journal.ui.navigation.TroveNavHost
import com.trove.journal.ui.onboarding.OnboardingScreen
import com.trove.journal.ui.theme.TroveTheme
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val app = application as TroveApplication

        setContent {
            val scope = rememberCoroutineScope()
            val onboardingCompleted by app.preferencesRepository.onboardingCompleted.collectAsState(initial = true)
            val themeMode by app.preferencesRepository.themeMode.collectAsState(initial = "system")
            val isSystemDark = isSystemInDarkTheme()
            val isDark = when (themeMode) {
                "light" -> false
                "dark" -> true
                else -> isSystemDark
            }

            val biometricLockEnabled by app.preferencesRepository.biometricLockEnabled.collectAsState(initial = false)
            var isUnlocked by rememberSaveable { mutableStateOf(false) }

            // Re-lock when app moves to background (ON_STOP)
            DisposableEffect(this@MainActivity) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_STOP) {
                        if (biometricLockEnabled) {
                            isUnlocked = false
                        }
                    }
                }
                lifecycle.addObserver(observer)
                onDispose {
                    lifecycle.removeObserver(observer)
                }
            }

            TroveTheme(darkTheme = isDark) {
                if (!onboardingCompleted) {
                    OnboardingScreen(
                        preferencesRepository = app.preferencesRepository,
                        restoreService = app.restoreService,
                        googleDriveManager = app.googleDriveManager,
                        onFinishOnboarding = {
                            scope.launch {
                                // User just finished onboarding in the active app session; do not trigger lock immediately
                                isUnlocked = true
                                app.preferencesRepository.setOnboardingCompleted(true)
                            }
                        }
                    )
                } else if (biometricLockEnabled && !isUnlocked) {
                    BiometricLockScreen(
                        onUnlockClick = {
                            BiometricAuthHelper.showBiometricPrompt(
                                activity = this@MainActivity,
                                onSuccess = { isUnlocked = true },
                                onError = { /* allow retry or fallback */ }
                            )
                        }
                    )
                } else {
                    val navController = rememberNavController()
                    TroveNavHost(
                        app = app,
                        navController = navController
                    )
                }
            }
        }
    }
}
