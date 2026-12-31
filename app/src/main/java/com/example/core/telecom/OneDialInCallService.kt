package com.example.core.telecom

import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.PowerManager
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.DisconnectCause
import android.telecom.InCallService
import android.telecom.VideoProfile
import com.example.OneDialApp
import com.example.core.domain.PhoneNumberNormalizer
import com.example.feature.incall.InCallActivity
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class OneDialInCallService : InCallService(), InCallServiceBridge {

    private lateinit var notificationManager: CallNotificationManager
    private val trackedCalls = mutableListOf<Call>()
    private val emittedMissedCalls = mutableSetOf<Int>()
    private var isMutedState = false
    private var currentRoute = AudioRouteOption.EARPIECE
    private var dtmfStopJob: Job? = null

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        android.util.Log.e("AuraDialInCallService", "Async caller hydration error", throwable)
    }
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + exceptionHandler)

    private val callCallback = object : Call.Callback() {
        override fun onStateChanged(call: Call, state: Int) {
            if (state == Call.STATE_DISCONNECTED) {
                handleCallEnded(call)
                return
            }
            if (CallStateHolder.isLiveCallState(state)) {
                publishState(fireFullScreen = false)
            }
        }

        override fun onDetailsChanged(call: Call, details: Call.Details) {
            if (CallStateHolder.isLiveCallState(call.state)) {
                publishState(fireFullScreen = false)
            }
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

        // Never wake InCallActivity or post a full-screen intent for an already disconnected call.
        if (!CallStateHolder.isLiveCallState(call.state)) {
            handleCallEnded(call)
            return
        }

        // Real calls always take priority over any active or scheduled Caller Studio simulation.
        SimulatedCallController.clearActiveAndPending()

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
        handleCallEnded(call)
    }

    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        super.onCallAudioStateChanged(audioState)
        if (audioState != null) {
            isMutedState = audioState.isMuted
            currentRoute = CallStateHolder.mapAudioRoute(audioState.route)
            if (trackedCalls.any { CallStateHolder.isLiveCallState(it.state) }) {
                publishState(fireFullScreen = false)
            }
        }
    }

    override fun onDestroy() {
        dtmfStopJob?.cancel()
        dtmfStopJob = null
        serviceScope.cancel()
        trackedCalls.forEach {
            runCatching { it.stopDtmfTone() }
            runCatching { it.unregisterCallback(callCallback) }
        }
        trackedCalls.clear()
        emittedMissedCalls.clear()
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
        val previousPrimary = trackedCalls.removeAt(0)
        runCatching {
            if (previousPrimary.state == Call.STATE_ACTIVE) {
                previousPrimary.hold()
            }
        }
        trackedCalls.add(previousPrimary)
        trackedCalls.firstOrNull()?.let { nextPrimary ->
            runCatching {
                if (nextPrimary.state == Call.STATE_HOLDING) {
                    nextPrimary.unhold()
                }
            }
        }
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
        dtmfStopJob?.cancel()
        runCatching {
            primary.stopDtmfTone()
            primary.playDtmfTone(digit)
        }
        dtmfStopJob = serviceScope.launch {
            delay(DTMF_TONE_DURATION_MS)
            runCatching { primary.stopDtmfTone() }
        }
    }

    companion object {
        private const val DTMF_TONE_DURATION_MS = 140L
    }

    private fun handleCallEnded(call: Call) {
        runCatching { call.unregisterCallback(callCallback) }
        val wasMissed = call.details?.disconnectCause?.code == DisconnectCause.MISSED
        val rawNumber = call.details?.handle?.schemeSpecificPart.orEmpty()
        val fastMeta = CallerFastCache.get(rawNumber)
        val displayName = fastMeta?.displayName?.takeIf { it.isNotBlank() }
            ?: call.details?.callerDisplayName?.takeIf { it.isNotBlank() }
            ?: rawNumber

        val callKey = System.identityHashCode(call)
        trackedCalls.remove(call)

        // Immediately cancel active-call notification so no pending fullScreenIntent can flash on unlock.
        if (trackedCalls.isEmpty()) {
            stopCallForegroundAndClear()
        } else {
            publishState(fireFullScreen = false)
        }

        if (wasMissed && emittedMissedCalls.add(callKey)) {
            val event = MissedCallEvent(
                rawNumber = rawNumber,
                displayName = displayName,
                photoUri = fastMeta?.photoUri,
                timestampMillis = System.currentTimeMillis()
            )
            CallStateHolder.emitMissedCall(event)
            val app = application as? OneDialApp
            if (app != null) {
                serviceScope.launch {
                    val customization = runCatching { app.container.customizationRepository.getSnapshot() }
                        .getOrDefault(com.example.core.domain.DialerCustomizationState())
                    app.container.missedCallNotificationManager.showMissedCall(event, customization)
                }
            }
            // Keep bounded to avoid unbounded growth over long service uptime.
            if (emittedMissedCalls.size > 64) {
                emittedMissedCalls.clear()
            }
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
        val primary = trackedCalls.firstOrNull { CallStateHolder.isLiveCallState(it.state) }
        val secondary = trackedCalls.firstOrNull { it != primary && CallStateHolder.isLiveCallState(it.state) }
        CallStateHolder.setCalls(primary, secondary)
        if (primary == null) {
            stopCallForegroundAndClear()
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
            if (updated.hasCall && CallStateHolder.isLiveCallState(updated.state) && updated.number == rawNumber) {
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
        // Cancel queued full-screen notification BEFORE clearing state/stopping foreground.
        runCatching {
            notificationManager.cancel()
            stopForeground(STOP_FOREGROUND_REMOVE)
        }
        CallStateHolder.clearAndFinish()
    }
}
