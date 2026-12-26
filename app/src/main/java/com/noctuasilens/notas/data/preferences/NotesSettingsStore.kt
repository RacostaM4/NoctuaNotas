package com.noctuasilens.notas.data.preferences

import android.content.Context
import androidx.core.content.edit
import com.noctuasilens.core.design.NoctuaThemeMode
import com.noctuasilens.core.design.designsystem.NoctuaPersonality
import com.noctuasilens.notas.domain.model.NotesSettings

/**
 * Persists [NotesSettings] in private app [android.content.SharedPreferences].
 */
class NotesSettingsStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun load(): NotesSettings {
        val defaults = NotesSettings()
        val storedTheme = prefs.getString(KEY_THEME_MODE, defaults.themeMode.name)
        val themeMode = if (storedTheme != null) {
            runCatching { NoctuaThemeMode.valueOf(storedTheme) }.getOrDefault(defaults.themeMode)
        } else {
            defaults.themeMode
        }

        val personality = NoctuaPersonality.fromStorageValue(
            prefs.getString(KEY_PERSONALITY, defaults.personality.name)
        )

        return NotesSettings(
            themeMode = themeMode,
            personality = personality,
            biometricLockEnabled = prefs.getBoolean(
                KEY_BIOMETRIC_LOCK_ENABLED,
                defaults.biometricLockEnabled
            ),
            autoLockTimeoutMs = prefs.getLong(
                KEY_AUTO_LOCK_TIMEOUT_MS,
                defaults.autoLockTimeoutMs
            ),
            flagSecureEnabled = prefs.getBoolean(
                KEY_FLAG_SECURE_ENABLED,
                defaults.flagSecureEnabled
            ),
            antiPeepingEnabled = prefs.getBoolean(
                KEY_ANTI_PEEPING_ENABLED,
                defaults.antiPeepingEnabled
            ),
            onboardingCompleted = prefs.getBoolean(
                KEY_ONBOARDING_COMPLETED,
                defaults.onboardingCompleted
            )
        )
    }

    fun save(settings: NotesSettings) {
        prefs.edit {
            putString(KEY_THEME_MODE, settings.themeMode.name)
            putString(KEY_PERSONALITY, settings.personality.name)
            putBoolean(KEY_BIOMETRIC_LOCK_ENABLED, settings.biometricLockEnabled)
            putLong(KEY_AUTO_LOCK_TIMEOUT_MS, settings.autoLockTimeoutMs)
            putBoolean(KEY_FLAG_SECURE_ENABLED, settings.flagSecureEnabled)
            putBoolean(KEY_ANTI_PEEPING_ENABLED, settings.antiPeepingEnabled)
            putBoolean(KEY_ONBOARDING_COMPLETED, settings.onboardingCompleted)
        }
    }

    companion object {
        private const val PREFS_NAME = "noctua_notas_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_PERSONALITY = "ui_personality"
        private const val KEY_BIOMETRIC_LOCK_ENABLED = "biometric_lock_enabled"
        private const val KEY_AUTO_LOCK_TIMEOUT_MS = "auto_lock_timeout_ms"
        private const val KEY_FLAG_SECURE_ENABLED = "flag_secure_enabled"
        private const val KEY_ANTI_PEEPING_ENABLED = "anti_peeping_enabled"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
    }
}
