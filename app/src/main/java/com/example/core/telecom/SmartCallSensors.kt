package com.example.core.telecom

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.telecom.Call
import com.example.feature.incall.InCallActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Monitors accelerometer face-down flip to silence incoming ring,
 * and optional flat-surface detection for auto-speaker during active calls.
 */
class SmartCallSensors(context: Context) {

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val accelerometer: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private var listener: SensorEventListener? = null
    private var flipTriggered = false
    private var flatTriggered = false

    fun start(
        enableFlipToSilence: Boolean,
        enableAutoSpeakerFlat: Boolean,
        isRinging: Boolean,
        onFlipSilence: () -> Unit,
        onFlatSpeaker: () -> Unit
    ) {
        stop()
        if (sensorManager == null || accelerometer == null) return
        if (!enableFlipToSilence && !enableAutoSpeakerFlat) return

        flipTriggered = false
        flatTriggered = false

        val sensorListener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val values = event?.values ?: return
                val z = values.getOrNull(2) ?: return
                val x = values.getOrNull(0) ?: 0f
                val y = values.getOrNull(1) ?: 0f
                val isFlat = kotlin.math.abs(x) < 2.2f && kotlin.math.abs(y) < 2.2f

                if (isRinging && enableFlipToSilence && !flipTriggered && z < -8.2f && isFlat) {
                    flipTriggered = true
                    onFlipSilence()
                }
                if (!isRinging && enableAutoSpeakerFlat && !flatTriggered && z > 8.8f && isFlat) {
                    flatTriggered = true
                    onFlatSpeaker()
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        listener = sensorListener
        sensorManager.registerListener(sensorListener, accelerometer, SensorManager.SENSOR_DELAY_NORMAL)
    }

    fun stop() {
        listener?.let {
            runCatching { sensorManager?.unregisterListener(it) }
        }
        listener = null
    }
}

/**
 * Triggers a realistic simulated incoming call (0s / 5s / 15s delay) for testing
 * Live Caller Screen Studio themes, video backgrounds, swipe answer styles, and post-call sheet.
 */
object SimulatedCallController {
    private val handler = Handler(Looper.getMainLooper())
    private var pendingRunnable: Runnable? = null

    private val _isSimulatedCall = MutableStateFlow(false)
    val isSimulatedCall: StateFlow<Boolean> = _isSimulatedCall.asStateFlow()

    private val _postCallNumber = MutableStateFlow<Pair<String, String>?>(null)
    val postCallSummary: StateFlow<Pair<String, String>?> = _postCallNumber.asStateFlow()

    fun scheduleTestCall(
        context: Context,
        delaySeconds: Int,
        callerName: String? = null,
        callerNumber: String? = null
    ) {
        cancelScheduled()
        val appContext = context.applicationContext
        val resolvedName = callerName?.takeIf { it.isNotBlank() }
            ?: appContext.getString(com.example.R.string.studio_test_caller_name)
        val resolvedNumber = callerNumber?.takeIf { it.isNotBlank() }
            ?: appContext.getString(com.example.R.string.studio_test_caller_number)
        val runnable = Runnable {
            _isSimulatedCall.value = true
            CallStateHolder.updateState(
                ActiveCallUiState(
                    hasCall = true,
                    number = resolvedNumber,
                    displayName = resolvedName,
                    state = Call.STATE_RINGING,
                    connectTimeMillis = 0L,
                    simLabel = "SIM 1"
                )
            )
            val intent = Intent(appContext, InCallActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra(EXTRA_SIMULATED, true)
            }
            runCatching { appContext.startActivity(intent) }
        }
        pendingRunnable = runnable
        if (delaySeconds <= 0) {
            runnable.run()
        } else {
            handler.postDelayed(runnable, delaySeconds * 1000L)
        }
    }

    fun clearActiveAndPending() {
        cancelScheduled()
        _isSimulatedCall.value = false
    }

    fun answerSimulated() {
        val current = CallStateHolder.callState.value
        CallStateHolder.updateState(
            current.copy(
                state = Call.STATE_ACTIVE,
                connectTimeMillis = System.currentTimeMillis()
            )
        )
    }

    fun toggleSimulatedMute() {
        val current = CallStateHolder.callState.value
        CallStateHolder.updateState(current.copy(isMuted = !current.isMuted))
    }

    fun toggleSimulatedHold() {
        val current = CallStateHolder.callState.value
        val nextHolding = !current.isHolding
        CallStateHolder.updateState(
            current.copy(
                isHolding = nextHolding,
                state = if (nextHolding) Call.STATE_HOLDING else Call.STATE_ACTIVE
            )
        )
    }

    fun setSimulatedAudioRoute(route: AudioRouteOption) {
        val current = CallStateHolder.callState.value
        CallStateHolder.updateState(current.copy(audioRoute = route))
    }

    fun endSimulated() {
        val current = CallStateHolder.callState.value
        val number = current.number
        val name = current.displayName
        _isSimulatedCall.value = false
        CallStateHolder.clearAndFinish()
        if (number.isNotBlank()) {
            _postCallNumber.value = number to name.ifBlank { number }
        }
    }

    fun emitPostCall(number: String, displayName: String) {
        if (number.isNotBlank()) {
            _postCallNumber.value = number to displayName.ifBlank { number }
        }
    }

    fun clearPostCall() {
        _postCallNumber.value = null
    }

    fun cancelScheduled() {
        pendingRunnable?.let { handler.removeCallbacks(it) }
        pendingRunnable = null
    }

    const val EXTRA_SIMULATED = "extra_simulated_call"
}
