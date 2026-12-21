package com.example.feature.incall

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.telecom.Call
import android.telecom.TelecomManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.OneDialApp
import com.example.core.domain.DialerCustomizationState
import com.example.core.telecom.AudioRouteOption
import com.example.core.telecom.CallStateHolder
import com.example.core.telecom.SimulatedCallController
import com.example.core.telecom.SmartCallSensors
import com.example.core.ui.OneDialMotion
import com.example.ui.theme.OneDialTheme
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class InCallActivity : ComponentActivity() {

    private var proximityWakeLock: PowerManager.WakeLock? = null
    private lateinit var smartSensors: SmartCallSensors
    private var previousState: Int = Call.STATE_NEW
    private var lastConnectedCaller: Pair<String, String>? = null
    private var postCallEmittedForCurrentCall: Boolean = false
    private var didMuteRingStream: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        // Wake locked screen instantly before Compose draws Frame 1.
        enableLockScreenWake()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        OneDialMotion.requestHighestRefreshRate(window)

        val powerManager = getSystemService(PowerManager::class.java)
        if (powerManager != null && powerManager.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK)) {
            proximityWakeLock = powerManager.newWakeLock(
                PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK,
                "AuraDial:ProximityWakeLock"
            )
        }
        smartSensors = SmartCallSensors(this)

        val app = application as OneDialApp

        setContent {
            val customization by app.container.customizationRepository.stateFlow.collectAsStateWithLifecycle(
                initialValue = DialerCustomizationState()
            )
            val callState by CallStateHolder.callState.collectAsStateWithLifecycle()
            val isSimulated by SimulatedCallController.isSimulatedCall.collectAsStateWithLifecycle()
            val rejectTemplates by app.container.customizationRepository.rejectTemplatesFlow.collectAsStateWithLifecycle(
                initialValue = emptyList()
            )
            val contactTheme by remember(callState.number) {
                app.container.customizationRepository.observeContactTheme(callState.number)
            }.collectAsStateWithLifecycle(initialValue = null)
            val notes by remember(callState.number) {
                app.container.powerToolsRepository.observeNotesForNumber(callState.number)
            }.collectAsStateWithLifecycle(initialValue = emptyList())
            val scope = rememberCoroutineScope()

            // Signal ART/launcher once the first incoming-call frame has painted.
            LaunchedEffect(Unit) {
                withFrameNanos { }
                runCatching { reportFullyDrawn() }
                app.container.customizationRepository.ensureDefaultRejectTemplates()
            }

            LaunchedEffect(callState.hasCall, callState.audioRoute, callState.state, customization.flipToSilenceEnabled, customization.autoSpeakerFlatEnabled) {
                updateProximityLock(
                    active = !isSimulated && callState.hasCall && callState.audioRoute == AudioRouteOption.EARPIECE
                )

                if (callState.hasCall && callState.state != Call.STATE_DISCONNECTED) {
                    if (callState.state == Call.STATE_RINGING) {
                        postCallEmittedForCurrentCall = false
                        lastConnectedCaller = null
                    } else if ((callState.state == Call.STATE_ACTIVE || callState.state == Call.STATE_HOLDING) &&
                        callState.number.isNotBlank()
                    ) {
                        lastConnectedCaller = callState.number to callState.displayName
                    }
                }

                if (callState.state != Call.STATE_RINGING) {
                    restoreRingStreamIfNeeded()
                }

                val wasConnected = previousState == Call.STATE_ACTIVE || previousState == Call.STATE_HOLDING

                // Connect / End haptic pulse
                if (customization.vibrateOnCallConnectEnd) {
                    if (!wasConnected && callState.state == Call.STATE_ACTIVE) {
                        pulseVibrate(60L)
                    } else if (wasConnected && callState.state == Call.STATE_DISCONNECTED) {
                        pulseVibrate(110L)
                    }
                }
                if (wasConnected && callState.state == Call.STATE_DISCONNECTED &&
                    !isSimulated && customization.postCallQuickSheetEnabled && !postCallEmittedForCurrentCall
                ) {
                    val caller = lastConnectedCaller ?: (callState.number to callState.displayName).takeIf { it.first.isNotBlank() }
                    if (caller != null) {
                        postCallEmittedForCurrentCall = true
                        SimulatedCallController.emitPostCall(caller.first, caller.second)
                    }
                    lastConnectedCaller = null
                }
                previousState = callState.state

                if (callState.hasCall) {
                    smartSensors.start(
                        enableFlipToSilence = customization.flipToSilenceEnabled,
                        enableAutoSpeakerFlat = customization.autoSpeakerFlatEnabled,
                        isRinging = callState.state == Call.STATE_RINGING,
                        onFlipSilence = { silenceIncomingRing() },
                        onFlatSpeaker = {
                            if (isSimulated) SimulatedCallController.setSimulatedAudioRoute(AudioRouteOption.SPEAKER)
                            else CallStateHolder.serviceBridge?.updateAudioRoute(AudioRouteOption.SPEAKER)
                        }
                    )
                } else {
                    smartSensors.stop()
                }

                if (!callState.hasCall && callState.state == Call.STATE_DISCONNECTED) {
                    delay(750)
                    if (!CallStateHolder.callState.value.hasCall) {
                        finish()
                    }
                }
            }

            OneDialTheme(
                themeMode = if (customization.themeMode == ThemeMode.AMOLED_BLACK) ThemeMode.AMOLED_BLACK else ThemeMode.DARK,
                useDynamicColor = customization.useDynamicColor,
                accentHex = customization.accentHex,
                cardCornerRadiusDp = customization.cardCornerRadiusDp,
                surfaceStyle = customization.surfaceStyle
            ) {
                InCallScreenContent(
                    state = callState,
                    customization = customization,
                    contactTheme = contactTheme,
                    callerNotePreview = notes.firstOrNull()?.noteText,
                    rejectTemplates = rejectTemplates,
                    isLowRamDevice = app.container.isLowRamDevice,
                    isPreview = false,
                    onAnswer = {
                        if (isSimulated) SimulatedCallController.answerSimulated()
                        else CallStateHolder.serviceBridge?.answer()
                    },
                    onEnd = {
                        if (isSimulated) {
                            SimulatedCallController.endSimulated()
                        } else {
                            val wasActiveOrHeld = callState.state == Call.STATE_ACTIVE || callState.state == Call.STATE_HOLDING
                            val num = callState.number
                            val name = callState.displayName
                            CallStateHolder.serviceBridge?.rejectOrDisconnect()
                            if (wasActiveOrHeld && customization.postCallQuickSheetEnabled && !postCallEmittedForCurrentCall && num.isNotBlank()) {
                                postCallEmittedForCurrentCall = true
                                SimulatedCallController.emitPostCall(num, name)
                            }
                        }
                    },
                    onRejectWithSms = { template ->
                        app.container.dialerController.sendSms(callState.number, template)
                        if (isSimulated) SimulatedCallController.endSimulated(suppressPostCall = true)
                        else CallStateHolder.serviceBridge?.rejectOrDisconnect()
                    },
                    onToggleMute = {
                        if (isSimulated) SimulatedCallController.toggleSimulatedMute()
                        else CallStateHolder.serviceBridge?.updateMuted(!callState.isMuted)
                    },
                    onToggleHold = {
                        if (isSimulated) SimulatedCallController.toggleSimulatedHold()
                        else CallStateHolder.serviceBridge?.toggleHold()
                    },
                    onSwap = { CallStateHolder.serviceBridge?.swapCalls() },
                    onSelectAudioRoute = { route ->
                        if (isSimulated) SimulatedCallController.setSimulatedAudioRoute(route)
                        else CallStateHolder.serviceBridge?.updateAudioRoute(route)
                    },
                    onPlayDtmf = { digit -> CallStateHolder.serviceBridge?.playDtmf(digit) },
                    onSaveQuickNote = { noteText ->
                        scope.launch {
                            app.container.powerToolsRepository.saveNote(callState.number, noteText)
                        }
                    }
                )
            }
        }
    }

    private fun enableLockScreenWake() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
    }

    private fun updateProximityLock(active: Boolean) {
        val lock = proximityWakeLock ?: return
        runCatching {
            if (active && !lock.isHeld) {
                lock.acquire(PROXIMITY_TIMEOUT_MS)
            } else if (!active && lock.isHeld) {
                lock.release(PowerManager.RELEASE_FLAG_WAIT_FOR_NO_PROXIMITY)
            }
        }
    }

    private fun pulseVibrate(durationMs: Long) {
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(durationMs)
            }
        }
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    private fun silenceIncomingRing() {
        val silencedByTelecom = runCatching {
            val tm = getSystemService(TelecomManager::class.java)
            if (tm != null && (ContextCompat.checkSelfPermission(this, Manifest.permission.MODIFY_PHONE_STATE) == PackageManager.PERMISSION_GRANTED ||
                    tm.defaultDialerPackage == packageName)
            ) {
                tm.silenceRinger()
                true
            } else {
                false
            }
        }.getOrDefault(false)
        if (!silencedByTelecom && !didMuteRingStream) {
            runCatching {
                val am = getSystemService(AudioManager::class.java) ?: return
                if (!am.isStreamMute(AudioManager.STREAM_RING)) {
                    am.adjustStreamVolume(AudioManager.STREAM_RING, AudioManager.ADJUST_MUTE, 0)
                    didMuteRingStream = true
                }
            }
        }
    }

    private fun restoreRingStreamIfNeeded() {
        if (!didMuteRingStream) return
        didMuteRingStream = false
        runCatching {
            getSystemService(AudioManager::class.java)
                ?.adjustStreamVolume(AudioManager.STREAM_RING, AudioManager.ADJUST_UNMUTE, 0)
        }
    }

    override fun onDestroy() {
        smartSensors.stop()
        restoreRingStreamIfNeeded()
        runCatching {
            if (proximityWakeLock?.isHeld == true) {
                proximityWakeLock?.release()
            }
        }
        proximityWakeLock = null
        super.onDestroy()
    }

    companion object {
        private const val PROXIMITY_TIMEOUT_MS = 2L * 60L * 60L * 1000L
    }
}
