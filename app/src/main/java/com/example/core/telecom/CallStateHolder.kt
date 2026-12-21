package com.example.core.telecom

import android.telecom.Call
import android.telecom.CallAudioState
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AudioRouteOption {
    EARPIECE,
    SPEAKER,
    BLUETOOTH,
    WIRED_HEADSET
}

@Immutable
data class ActiveCallUiState(
    val hasCall: Boolean = false,
    val number: String = "",
    val displayName: String = "",
    val photoUri: String? = null,
    val hasCustomTheme: Boolean = false,
    val isHydrated: Boolean = false,
    val state: Int = Call.STATE_DISCONNECTED,
    val connectTimeMillis: Long = 0L,
    val isMuted: Boolean = false,
    val isHolding: Boolean = false,
    val hasSecondCall: Boolean = false,
    val audioRoute: AudioRouteOption = AudioRouteOption.EARPIECE,
    val simLabel: String? = null
)

object CallStateHolder {
    private val _callState = MutableStateFlow(ActiveCallUiState())
    val callState: StateFlow<ActiveCallUiState> = _callState.asStateFlow()

    @Volatile
    var currentCall: Call? = null
        private set

    @Volatile
    var secondaryCall: Call? = null
        private set

    @Volatile
    var serviceBridge: InCallServiceBridge? = null

    fun setCalls(primary: Call?, secondary: Call?) {
        currentCall = primary
        secondaryCall = secondary
    }

    fun updateState(state: ActiveCallUiState) {
        _callState.value = state
    }

    /**
     * Merges asynchronously resolved caller metadata without overwriting live call state changes.
     */
    fun hydrateCallerMetadata(
        targetNumber: String,
        displayName: String,
        photoUri: String?,
        hasCustomTheme: Boolean
    ) {
        val current = _callState.value
        if (!current.hasCall || current.number != targetNumber) return
        _callState.value = current.copy(
            displayName = displayName.ifBlank { current.displayName },
            photoUri = photoUri ?: current.photoUri,
            hasCustomTheme = hasCustomTheme,
            isHydrated = true
        )
    }

    fun clear() {
        currentCall = null
        secondaryCall = null
        _callState.value = ActiveCallUiState()
    }

    fun mapAudioRoute(route: Int): AudioRouteOption {
        return when (route) {
            CallAudioState.ROUTE_SPEAKER -> AudioRouteOption.SPEAKER
            CallAudioState.ROUTE_BLUETOOTH -> AudioRouteOption.BLUETOOTH
            CallAudioState.ROUTE_WIRED_HEADSET -> AudioRouteOption.WIRED_HEADSET
            else -> AudioRouteOption.EARPIECE
        }
    }

    fun toTelecomRoute(option: AudioRouteOption): Int {
        return when (option) {
            AudioRouteOption.SPEAKER -> CallAudioState.ROUTE_SPEAKER
            AudioRouteOption.BLUETOOTH -> CallAudioState.ROUTE_BLUETOOTH
            AudioRouteOption.WIRED_HEADSET -> CallAudioState.ROUTE_WIRED_HEADSET
            AudioRouteOption.EARPIECE -> CallAudioState.ROUTE_EARPIECE
        }
    }
}

interface InCallServiceBridge {
    fun answer()
    fun rejectOrDisconnect()
    fun updateMuted(muted: Boolean)
    fun toggleHold()
    fun swapCalls()
    fun updateAudioRoute(route: AudioRouteOption)
    fun playDtmf(digit: Char)
}
