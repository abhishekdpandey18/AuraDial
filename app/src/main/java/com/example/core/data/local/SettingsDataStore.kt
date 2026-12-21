package com.example.core.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.domain.DefaultSimPreference
import com.example.core.domain.SwipeAction
import com.example.core.domain.UserPreferences
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.oneDialDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "onedial_preferences",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val SWIPE_RIGHT_ACTION = stringPreferencesKey("swipe_right_action")
        val SWIPE_LEFT_ACTION = stringPreferencesKey("swipe_left_action")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_feedback_enabled")
        val DTMF_ENABLED = booleanPreferencesKey("dtmf_tones_enabled")
        val GROUP_CONSECUTIVE = booleanPreferencesKey("group_consecutive_calls")
        val CONFIRM_SWIPE_CALL = booleanPreferencesKey("confirm_before_swipe_call")
        val DEFAULT_SIM = stringPreferencesKey("default_sim_preference")
        val SAMPLE_DATA_ENABLED = booleanPreferencesKey("sample_data_enabled")
    }

    val preferencesFlow: Flow<UserPreferences> = context.oneDialDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            UserPreferences(
                themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                    ?: ThemeMode.SYSTEM,
                useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: false,
                swipeRightAction = prefs[Keys.SWIPE_RIGHT_ACTION]?.let { runCatching { SwipeAction.valueOf(it) }.getOrNull() }
                    ?: SwipeAction.CALL,
                swipeLeftAction = prefs[Keys.SWIPE_LEFT_ACTION]?.let { runCatching { SwipeAction.valueOf(it) }.getOrNull() }
                    ?: SwipeAction.MESSAGE,
                hapticFeedbackEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
                dtmfTonesEnabled = prefs[Keys.DTMF_ENABLED] ?: true,
                groupConsecutiveCalls = prefs[Keys.GROUP_CONSECUTIVE] ?: true,
                confirmBeforeSwipeCall = prefs[Keys.CONFIRM_SWIPE_CALL] ?: false,
                defaultSimPreference = prefs[Keys.DEFAULT_SIM]?.let { runCatching { DefaultSimPreference.valueOf(it) }.getOrNull() }
                    ?: DefaultSimPreference.ASK_EVERY_TIME,
                sampleDataEnabled = prefs[Keys.SAMPLE_DATA_ENABLED] ?: false
            )
        }

    suspend fun getSnapshot(): UserPreferences = preferencesFlow.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.oneDialDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setUseDynamicColor(enabled: Boolean) {
        context.oneDialDataStore.edit { it[Keys.USE_DYNAMIC_COLOR] = enabled }
    }

    suspend fun setSwipeRightAction(action: SwipeAction) {
        context.oneDialDataStore.edit { it[Keys.SWIPE_RIGHT_ACTION] = action.name }
    }

    suspend fun setSwipeLeftAction(action: SwipeAction) {
        context.oneDialDataStore.edit { it[Keys.SWIPE_LEFT_ACTION] = action.name }
    }

    suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
        context.oneDialDataStore.edit { it[Keys.HAPTIC_ENABLED] = enabled }
    }

    suspend fun setDtmfTonesEnabled(enabled: Boolean) {
        context.oneDialDataStore.edit { it[Keys.DTMF_ENABLED] = enabled }
    }

    suspend fun setGroupConsecutiveCalls(enabled: Boolean) {
        context.oneDialDataStore.edit { it[Keys.GROUP_CONSECUTIVE] = enabled }
    }

    suspend fun setConfirmBeforeSwipeCall(enabled: Boolean) {
        context.oneDialDataStore.edit { it[Keys.CONFIRM_SWIPE_CALL] = enabled }
    }

    suspend fun setDefaultSimPreference(pref: DefaultSimPreference) {
        context.oneDialDataStore.edit { it[Keys.DEFAULT_SIM] = pref.name }
    }

    suspend fun applyPreferences(prefs: UserPreferences) {
        context.oneDialDataStore.edit {
            it[Keys.THEME_MODE] = prefs.themeMode.name
            it[Keys.USE_DYNAMIC_COLOR] = prefs.useDynamicColor
            it[Keys.SWIPE_RIGHT_ACTION] = prefs.swipeRightAction.name
            it[Keys.SWIPE_LEFT_ACTION] = prefs.swipeLeftAction.name
            it[Keys.HAPTIC_ENABLED] = prefs.hapticFeedbackEnabled
            it[Keys.DTMF_ENABLED] = prefs.dtmfTonesEnabled
            it[Keys.GROUP_CONSECUTIVE] = prefs.groupConsecutiveCalls
            it[Keys.CONFIRM_SWIPE_CALL] = prefs.confirmBeforeSwipeCall
            it[Keys.DEFAULT_SIM] = prefs.defaultSimPreference.name
            it[Keys.SAMPLE_DATA_ENABLED] = prefs.sampleDataEnabled
        }
    }

    suspend fun resetAll() {
        context.oneDialDataStore.edit { it.clear() }
    }
}
