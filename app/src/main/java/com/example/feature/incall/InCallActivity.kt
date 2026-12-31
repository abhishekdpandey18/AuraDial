package com.example.feature.incall

import android.content.Context
import android.content.Intent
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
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
import kotlinx.coroutines.launch

class InCallActivity : ComponentActivity() {

    private var proximityWakeLock: PowerManager.WakeLock? = null
    private var smartSensors: SmartCallSensors? = null
    private var previousState: Int = Call.STATE_NEW

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Zero-frame guard: never render a stale or phantom call screen after a missed/ended call.
        if (!CallStateHolder.hasLiveCall()) {
            finishInstantly()
            return
        }

        // Wake locked screen instantly before Compose draws Frame 1.
        enableLockScreenWake()
        enableEdgeToEdge()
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
            val contactTheme by app.container.customizationRepository
                .observeContactTheme(callState.number)
                .collectAsStateWithLifecycle(initialValue = null)
            val notes by app.container.powerToolsRepository
                .observeNotesForNumber(callState.number)
                .collectAsStateWithLifecycle(initialValue = emptyList())
            val scope = rememberCoroutineScope()

            // Immediately dismiss on finish signal from InCallService / SimulatedCallController.
            LaunchedEffect(Unit) {
                launch {
                    CallStateHolder.finishInCallEvents.collect {
                        if (!CallStateHolder.hasLiveCall()) {
                            finishInstantly()
                        }
                    }
                }
                withFrameNanos { }
                runCatching { reportFullyDrawn() }
                app.container.customizationRepository.ensureDefaultRejectTemplates()
            }

            LaunchedEffect(callState.hasCall, callState.audioRoute, callState.state, customization.flipToSilenceEnabled, customization.autoSpeakerFlatEnabled) {
                updateProximityLock(
                    active = !isSimulated &&
                        customization.proximityScreenOffEnabled &&
                        callState.hasCall &&
                        callState.audioRoute == AudioRouteOption.EARPIECE
                )

                // Connect / End haptic pulse
                if (previousState != Call.STATE_ACTIVE && callState.state == Call.STATE_ACTIVE &&
                    (customization.vibrateOnCallConnectEnd || customization.vibrateOnConnect)
                ) {
                    pulseVibrate(60L)
                } else if (previousState == Call.STATE_ACTIVE && callState.state == Call.STATE_DISCONNECTED &&
                    (customization.vibrateOnCallConnectEnd || customization.vibrateOnDisconnect)
                ) {
                    pulseVibrate(110L)
                }
                if (previousState == Call.STATE_ACTIVE && callState.state == Call.STATE_DISCONNECTED &&
                    !isSimulated && customization.postCallQuickSheetEnabled
                ) {
                    SimulatedCallController.emitPostCall(callState.number, callState.displayName)
                }
                previousState = callState.state

                if (callState.hasCall) {
                    smartSensors?.start(
                        enableFlipToSilence = customization.flipToSilenceEnabled,
                        enableAutoSpeakerFlat = customization.autoSpeakerFlatEnabled,
                        isRinging = callState.state == Call.STATE_RINGING,
                        onFlipSilence = {
                            runCatching {
                                val tm = getSystemService(TelecomManager::class.java)
                                tm?.silenceRinger()
                            }
                        },
                        onFlatSpeaker = {
                            if (isSimulated) SimulatedCallController.setSimulatedAudioRoute(AudioRouteOption.SPEAKER)
                            else CallStateHolder.serviceBridge?.updateAudioRoute(AudioRouteOption.SPEAKER)
                        }
                    )
                } else {
                    smartSensors?.stop()
                }

                if (!CallStateHolder.isLiveCallState(callState.state) || !callState.hasCall) {
                    finishInstantly()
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
                            val num = callState.number
                            val name = callState.displayName
                            CallStateHolder.serviceBridge?.rejectOrDisconnect()
                            if (customization.postCallQuickSheetEnabled) {
                                SimulatedCallController.emitPostCall(num, name)
                            }
                        }
                    },
                    onRejectWithSms = { template ->
                        app.container.dialerController.sendSms(callState.number, template)
                        if (isSimulated) SimulatedCallController.endSimulated()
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

    override fun onResume() {
        super.onResume()
        if (!CallStateHolder.hasLiveCall()) {
            finishInstantly()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (!CallStateHolder.hasLiveCall()) {
            finishInstantly()
        }
    }

    private fun finishInstantly() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
        if (!isFinishing && !isDestroyed) {
            finishAndRemoveTask()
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

    override fun onDestroy() {
        smartSensors?.stop()
        smartSensors = null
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
