package com.example.core.telecom

import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.PowerManager
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.VideoProfile
import com.example.OneDialApp
import com.example.core.domain.PhoneNumberNormalizer
import com.example.feature.incall.InCallActivity
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class OneDialInCallService : InCallService(), InCallServiceBridge {

    private lateinit var notificationManager: CallNotificationManager
    private val trackedCalls = mutableListOf<Call>()
    private var isMutedState = false
    private var currentRoute = AudioRouteOption.EARPIECE

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        android.util.Log.e("OneDialInCallService", "Async caller hydration error", throwable)
    }
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)

    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            publishState(fireFullScreen = false)
            if (state == Call.STATE_DISCONNECTED) {
                call.unregisterCallback(this)
                trackedCalls.remove(call)
                if (trackedCalls.isEmpty()) {
                    stopCallForegroundAndClear()
                } else {
                    publishState(fireFullScreen = false)
                }
            }
        }

        override fun onDetailsChanged(call: Call, details: Call.Details) {
            publishState(fireFullScreen = false)
        }
    }

    override fun onCreate() {
        super.onCreate()
        notificationManager = CallNotificationManager(this)
        CallStateHolder.serviceBridge = this
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            CallNotificationManager.ACTION_ANSWER_CALL -> answer()
            CallNotificationManager.ACTION_END_CALL -> rejectOrDisconnect()
        }
        return START_NOT_STICKY
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        trackedCalls.removeAll { it == call }
        trackedCalls.add(0, call)

        // Fire-first path: publish RAM-only state + full-screen CallStyle notification BEFORE any DB/contact lookup.
        val rawNumber = call.details?.handle?.schemeSpecificPart.orEmpty()
        val fastMeta = CallerFastCache.get(rawNumber)
        val initialState = buildState(
            primary = call,
            secondary = trackedCalls.getOrNull(1),
            fastMeta = fastMeta
        )
        CallStateHolder.setCalls(call, trackedCalls.getOrNull(1))
        CallStateHolder.updateState(initialState)
        postForegroundCallNotification(initialState)

        // Launch InCallActivity directly when the screen is interactive for instant visual wake.
        if (isScreenInteractive()) {
            launchInCallUi()
        }

        call.registerCallback(callCallback)

        // Hydrate full contact metadata & per-contact custom theme off the main thread.
        if (rawNumber.isNotBlank()) {
            hydrateCallerAsync(rawNumber, call.details?.callerDisplayName.orEmpty())
        }
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        call.unregisterCallback(callCallback)
        trackedCalls.remove(call)
        if (trackedCalls.isEmpty()) {
            stopCallForegroundAndClear()
        } else {
            publishState(fireFullScreen = false)
        }
    }

    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        super.onCallAudioStateChanged(audioState)
        if (audioState != null) {
            isMutedState = audioState.isMuted
            currentRoute = CallStateHolder.mapAudioRoute(audioState.route)
            publishState(fireFullScreen = false)
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        trackedCalls.forEach { it.unregisterCallback(callCallback) }
        trackedCalls.clear()
        if (CallStateHolder.serviceBridge === this) {
            CallStateHolder.serviceBridge = null
        }
        stopCallForegroundAndClear()
        super.onDestroy()
    }

    override fun answer() {
        val primary = trackedCalls.firstOrNull() ?: return
        runCatching { primary.answer(VideoProfile.STATE_AUDIO_ONLY) }
    }

    override fun rejectOrDisconnect() {
        val primary = trackedCalls.firstOrNull() ?: return
        runCatching {
            if (primary.state == Call.STATE_RINGING) {
                primary.reject(false, null)
            } else {
                primary.disconnect()
            }
        }
    }

    override fun updateMuted(muted: Boolean) {
        runCatching {
            setMuted(muted)
            isMutedState = muted
            publishState(fireFullScreen = false)
        }
    }

    override fun toggleHold() {
        val primary = trackedCalls.firstOrNull() ?: return
        runCatching {
            if (primary.state == Call.STATE_HOLDING) primary.unhold() else primary.hold()
        }
    }

    override fun swapCalls() {
        if (trackedCalls.size < 2) return
        val first = trackedCalls.removeAt(0)
        trackedCalls.add(first)
        trackedCalls.firstOrNull()?.let { runCatching { it.unhold() } }
        publishState(fireFullScreen = false)
    }

    override fun updateAudioRoute(route: AudioRouteOption) {
        runCatching {
            setAudioRoute(CallStateHolder.toTelecomRoute(route))
            currentRoute = route
            publishState(fireFullScreen = false)
        }
    }

    override fun playDtmf(digit: Char) {
        val primary = trackedCalls.firstOrNull() ?: return
        runCatching {
            primary.playDtmfTone(digit)
            primary.stopDtmfTone()
        }
    }

    private fun buildState(
        primary: Call,
        secondary: Call?,
        fastMeta: FastCallerMeta?
    ): ActiveCallUiState {
        val handleNumber = primary.details?.handle?.schemeSpecificPart.orEmpty()
        val telecomName = primary.details?.callerDisplayName.orEmpty()
        val displayName = fastMeta?.displayName?.takeIf { it.isNotBlank() }
            ?: telecomName.ifBlank { handleNumber }
        val existing = CallStateHolder.callState.value
        val preserveHydrated = existing.hasCall && existing.number == handleNumber
        return ActiveCallUiState(
            hasCall = true,
            number = handleNumber,
            displayName = if (preserveHydrated && existing.isHydrated) existing.displayName else displayName,
            photoUri = fastMeta?.photoUri ?: if (preserveHydrated) existing.photoUri else null,
            hasCustomTheme = fastMeta?.hasCustomTheme ?: if (preserveHydrated) existing.hasCustomTheme else false,
            isHydrated = fastMeta != null || (preserveHydrated && existing.isHydrated),
            state = primary.state,
            connectTimeMillis = primary.details?.connectTimeMillis ?: 0L,
            isMuted = isMutedState,
            isHolding = primary.state == Call.STATE_HOLDING,
            hasSecondCall = secondary != null,
            audioRoute = currentRoute,
            simLabel = primary.details?.accountHandle?.id?.takeLast(4)
        )
    }

    private fun publishState(fireFullScreen: Boolean) {
        val primary = trackedCalls.firstOrNull()
        val secondary = trackedCalls.getOrNull(1)
        CallStateHolder.setCalls(primary, secondary)
        if (primary == null) {
            CallStateHolder.clear()
            return
        }
        val rawNumber = primary.details?.handle?.schemeSpecificPart.orEmpty()
        val state = buildState(primary, secondary, CallerFastCache.get(rawNumber))
        CallStateHolder.updateState(state)
        postForegroundCallNotification(state)
        if (fireFullScreen && isScreenInteractive()) {
            launchInCallUi()
        }
    }

    private fun postForegroundCallNotification(state: ActiveCallUiState) {
        val notification = notificationManager.buildCallNotification(state)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    CallNotificationManager.NOTIFICATION_ID,
                    notification,
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL
                    } else {
                        0
                    }
                )
            } else {
                startForeground(CallNotificationManager.NOTIFICATION_ID, notification)
            }
        }
    }

    private fun hydrateCallerAsync(rawNumber: String, fallbackName: String) {
        val app = application as? OneDialApp ?: return
        serviceScope.launch {
            val normalized = PhoneNumberNormalizer.normalize(rawNumber)
            if (normalized.isEmpty()) return@launch
            val contacts = runCatching { app.container.contactsRepository.contactsFlow.first() }
                .getOrDefault(emptyList())
            val matched = contacts.firstOrNull { it.normalizedNumber == normalized }
            val theme = runCatching { app.container.customizationRepository.observeContactTheme(rawNumber).first() }
                .getOrNull()
            val resolvedName = matched?.displayName?.takeIf { it.isNotBlank() }
                ?: fallbackName.ifBlank { rawNumber }
            val photoUri = matched?.photoUri
            val hasCustomTheme = theme != null

            CallerFastCache.put(
                rawNumber,
                FastCallerMeta(
                    displayName = resolvedName,
                    photoUri = photoUri,
                    hasCustomTheme = hasCustomTheme
                )
            )
            CallStateHolder.hydrateCallerMetadata(
                targetNumber = rawNumber,
                displayName = resolvedName,
                photoUri = photoUri,
                hasCustomTheme = hasCustomTheme
            )
            val updated = CallStateHolder.callState.value
            if (updated.hasCall && updated.number == rawNumber) {
                postForegroundCallNotification(updated)
            }
        }
    }

    private fun isScreenInteractive(): Boolean {
        return runCatching {
            getSystemService(PowerManager::class.java)?.isInteractive ?: true
        }.getOrDefault(true)
    }

    private fun launchInCallUi() {
        runCatching {
            val intent = Intent(this, InCallActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            startActivity(intent)
        }
    }

    private fun stopCallForegroundAndClear() {
        CallStateHolder.clear()
        runCatching {
            stopForeground(STOP_FOREGROUND_REMOVE)
            notificationManager.cancel()
        }
    }
}
