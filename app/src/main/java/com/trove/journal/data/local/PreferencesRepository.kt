package com.trove.journal.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "trove_preferences")

class PreferencesRepository(private val context: Context) {

    companion object {
        val KEY_THEME = stringPreferencesKey("theme_mode") // "system", "light", "dark"
        val KEY_REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val KEY_REMINDER_TIME = stringPreferencesKey("reminder_time")
        val KEY_BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        val KEY_GOOGLE_ACCOUNT = stringPreferencesKey("google_account")
        val KEY_BACKUP_FREQ = stringPreferencesKey("backup_freq") // "daily", "weekly", "manual"
        val KEY_LAST_BACKUP = stringPreferencesKey("last_backup")
        val KEY_DISPLAY_NAME = stringPreferencesKey("display_name")
        val KEY_INTENTION = stringPreferencesKey("intention")
        val KEY_MEMBER_SINCE = stringPreferencesKey("member_since")
        val KEY_SELECTED_AVATAR = stringPreferencesKey("selected_avatar")
        val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    }

    val onboardingCompleted: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_ONBOARDING_COMPLETED] ?: false
    }

    val selectedAvatar: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_SELECTED_AVATAR] ?: "avatar_bunny"
    }

    val themeMode: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_THEME] ?: "system"
    }

    val reminderEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_REMINDER_ENABLED] ?: false
    }

    val reminderTime: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_REMINDER_TIME] ?: "Daily at 8:00 AM"
    }

    val biometricLockEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_BIOMETRIC_LOCK] ?: false
    }

    val googleAccountEmail: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_GOOGLE_ACCOUNT]
    }

    val backupFrequency: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_BACKUP_FREQ] ?: "weekly"
    }

    val lastBackupInfo: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_LAST_BACKUP] ?: "Never"
    }

    val displayName: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_DISPLAY_NAME] ?: "You"
    }

    val personalIntention: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_INTENTION] ?: "Mindful • Curious • Growing"
    }

    val memberSince: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_MEMBER_SINCE] ?: "May 2025"
    }

    suspend fun setSelectedAvatar(avatarKey: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SELECTED_AVATAR] = avatarKey
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun setThemeMode(mode: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_THEME] = mode
        }
    }

    suspend fun setReminder(enabled: Boolean, time: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_REMINDER_ENABLED] = enabled
            prefs[KEY_REMINDER_TIME] = time
        }
    }

    suspend fun setBiometricLock(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_BIOMETRIC_LOCK] = enabled
        }
    }

    suspend fun setGoogleAccount(email: String?) {
        context.dataStore.edit { prefs ->
            if (email != null) {
                prefs[KEY_GOOGLE_ACCOUNT] = email
            } else {
                prefs.remove(KEY_GOOGLE_ACCOUNT)
            }
        }
    }

    suspend fun setBackupFrequency(frequency: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_BACKUP_FREQ] = frequency
        }
    }

    suspend fun setLastBackupInfo(info: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LAST_BACKUP] = info
        }
    }

    suspend fun updateProfile(name: String, intention: String, avatar: String? = null) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DISPLAY_NAME] = name
            prefs[KEY_INTENTION] = intention
            if (avatar != null) {
                prefs[KEY_SELECTED_AVATAR] = avatar
            }
        }
    }
}
