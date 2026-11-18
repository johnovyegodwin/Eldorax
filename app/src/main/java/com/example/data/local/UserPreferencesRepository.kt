package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.EldoraxConstants
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "eldorax_prefs")

data class UserPreferencesState(
    val hasCompletedOnboarding: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val reduceMotion: Boolean = false,
    val displayName: String = "Friend",
    val dialect: String = EldoraxConstants.SUPPORTED_DIALECTS.first(),
    val personaIdUi: String = "amara",
    val quizSoundEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val notificationsMarkedRead: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

    val preferencesFlow: Flow<UserPreferencesState> = context.dataStore.data.map { prefs ->
        val themeStr = prefs[KEY_THEME_MODE] ?: ThemeMode.DARK.name
        val themeMode = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.DARK)
        UserPreferencesState(
            hasCompletedOnboarding = prefs[KEY_ONBOARDING_DONE] ?: false,
            themeMode = themeMode,
            reduceMotion = prefs[KEY_REDUCE_MOTION] ?: false,
            displayName = prefs[KEY_DISPLAY_NAME] ?: "Friend",
            dialect = prefs[KEY_DIALECT] ?: EldoraxConstants.SUPPORTED_DIALECTS.first(),
            personaIdUi = EldoraxConstants.normalizePersonaToUi(prefs[KEY_PERSONA_ID]),
            quizSoundEnabled = prefs[KEY_QUIZ_SOUND] ?: true,
            notificationsEnabled = prefs[KEY_NOTIFICATIONS_ENABLED] ?: true,
            notificationsMarkedRead = prefs[KEY_NOTIFICATIONS_READ] ?: false
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[KEY_ONBOARDING_DONE] = completed }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun setReduceMotion(enabled: Boolean) {
        context.dataStore.edit { it[KEY_REDUCE_MOTION] = enabled }
    }

    suspend fun setQuizSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_QUIZ_SOUND] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setNotificationsMarkedRead(read: Boolean) {
        context.dataStore.edit { it[KEY_NOTIFICATIONS_READ] = read }
    }

    suspend fun saveProfilePrefs(displayName: String?, dialect: String?, personaId: String?) {
        context.dataStore.edit { prefs ->
            if (!displayName.isNullOrBlank()) prefs[KEY_DISPLAY_NAME] = displayName
            if (!dialect.isNullOrBlank()) prefs[KEY_DIALECT] = dialect
            if (!personaId.isNullOrBlank()) {
                prefs[KEY_PERSONA_ID] = EldoraxConstants.normalizePersonaToUi(personaId)
            }
        }
    }

    suspend fun clearUserProfileKeepDeviceSettings() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_DISPLAY_NAME)
            prefs.remove(KEY_DIALECT)
            prefs.remove(KEY_PERSONA_ID)
        }
    }

    companion object {
        private val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        private val KEY_DISPLAY_NAME = stringPreferencesKey("display_name")
        private val KEY_DIALECT = stringPreferencesKey("dialect")
        private val KEY_PERSONA_ID = stringPreferencesKey("persona_id")
        private val KEY_QUIZ_SOUND = booleanPreferencesKey("quiz_sound")
        private val KEY_NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        private val KEY_NOTIFICATIONS_READ = booleanPreferencesKey("notifications_marked_read")
    }
}
