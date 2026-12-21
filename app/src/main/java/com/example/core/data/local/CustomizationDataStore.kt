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
import com.example.core.domain.CustomizationLayer
import com.example.core.domain.DialerCustomizationState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.io.IOException

private val Context.customizationDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "onedial_customization_v2",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

class CustomizationDataStore(private val context: Context) {

    private object Keys {
        val STATE_JSON = stringPreferencesKey("customization_state_json")
        val SAMPLE_DATA_ENABLED = booleanPreferencesKey("sample_data_enabled")
    }

    val stateFlow: Flow<DialerCustomizationState> = context.customizationDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val sampleEnabled = prefs[Keys.SAMPLE_DATA_ENABLED] ?: false
            val rawJson = prefs[Keys.STATE_JSON]
            val base = if (!rawJson.isNullOrBlank()) {
                runCatching {
                    DialerCustomizationState.fromJson(
                        JSONObject(rawJson),
                        DialerCustomizationState(sampleDataEnabled = sampleEnabled)
                    )
                }.getOrDefault(DialerCustomizationState(sampleDataEnabled = sampleEnabled))
            } else {
                DialerCustomizationState(sampleDataEnabled = sampleEnabled)
            }
            base.copy(sampleDataEnabled = sampleEnabled)
        }

    suspend fun getSnapshot(): DialerCustomizationState = stateFlow.first()

    suspend fun update(transform: (DialerCustomizationState) -> DialerCustomizationState) {
        context.customizationDataStore.edit { prefs ->
            val sampleEnabled = prefs[Keys.SAMPLE_DATA_ENABLED] ?: false
            val current = prefs[Keys.STATE_JSON]?.let {
                runCatching {
                    DialerCustomizationState.fromJson(
                        JSONObject(it),
                        DialerCustomizationState(sampleDataEnabled = sampleEnabled)
                    )
                }.getOrNull()
            } ?: DialerCustomizationState(sampleDataEnabled = sampleEnabled)

            val updated = transform(current.copy(sampleDataEnabled = sampleEnabled))
            prefs[Keys.STATE_JSON] = updated.toJson().toString()
            prefs[Keys.SAMPLE_DATA_ENABLED] = updated.sampleDataEnabled
        }
    }

    suspend fun applyState(state: DialerCustomizationState) {
        update { state.copy(sampleDataEnabled = it.sampleDataEnabled) }
    }

    suspend fun resetLayer(layer: CustomizationLayer) {
        update { it.resetLayer(layer) }
    }

    suspend fun resetAll() {
        update { DialerCustomizationState(sampleDataEnabled = false) }
    }
}
