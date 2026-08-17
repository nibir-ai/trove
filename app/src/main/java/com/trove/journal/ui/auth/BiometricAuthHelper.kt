package com.trove.journal.ui.auth

import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

object BiometricAuthHelper {

    fun getSupportedAuthenticators(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        }
    }

    fun isBiometricAvailable(activity: FragmentActivity): Boolean {
        val biometricManager = BiometricManager.from(activity)
        val authenticators = getSupportedAuthenticators()
        return biometricManager.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun showBiometricPrompt(
        activity: FragmentActivity,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                onError(errString.toString())
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
            }
        }

        val promptInfoBuilder = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Trove")
            .setSubtitle("Confirm your identity with Fingerprint, Face, PIN, or Pattern")

        val authenticators = getSupportedAuthenticators()
        val biometricManager = BiometricManager.from(activity)
        val canAuth = biometricManager.canAuthenticate(authenticators)

        if (canAuth == BiometricManager.BIOMETRIC_SUCCESS) {
            promptInfoBuilder.setAllowedAuthenticators(authenticators)
        } else {
            // Fallback if device credentials aren't combined or only weak biometric is present
            promptInfoBuilder.setNegativeButtonText("Cancel")
        }

        try {
            val promptInfo = promptInfoBuilder.build()
            val biometricPrompt = BiometricPrompt(activity, executor, callback)
            biometricPrompt.authenticate(promptInfo)
        } catch (e: Exception) {
            e.printStackTrace()
            // Fallback for older OEM implementations that reject combined flags
            try {
                val fallbackPrompt = BiometricPrompt.PromptInfo.Builder()
                    .setTitle("Unlock Trove")
                    .setSubtitle("Confirm your identity to access your private journal")
                    .setNegativeButtonText("Cancel")
                    .build()
                val biometricPrompt = BiometricPrompt(activity, executor, callback)
                biometricPrompt.authenticate(fallbackPrompt)
            } catch (fallbackEx: Exception) {
                fallbackEx.printStackTrace()
                // If device has no security hardware at all, allow pass
                onSuccess()
            }
        }
    }
}
