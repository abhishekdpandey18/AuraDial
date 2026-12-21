package com.example.core.common

import android.view.Choreographer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight Choreographer-based slow-frame counter (> 24ms) for the Diagnostics panel.
 */
class SlowFrameTracker {
    private val _slowFrameCount = MutableStateFlow(0)
    val slowFrameCount: StateFlow<Int> = _slowFrameCount.asStateFlow()

    private val _lastFrameMs = MutableStateFlow(0f)
    val lastFrameMs: StateFlow<Float> = _lastFrameMs.asStateFlow()

    private var running = false
    private var lastFrameNanos = 0L

    private val callback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!running) return
            if (lastFrameNanos != 0L) {
                val deltaMs = (frameTimeNanos - lastFrameNanos) / 1_000_000f
                _lastFrameMs.value = deltaMs
                if (deltaMs > SLOW_FRAME_THRESHOLD_MS) {
                    _slowFrameCount.value = _slowFrameCount.value + 1
                }
            }
            lastFrameNanos = frameTimeNanos
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    fun start() {
        if (running) return
        running = true
        lastFrameNanos = 0L
        runCatching { Choreographer.getInstance().postFrameCallback(callback) }
    }

    fun stop() {
        running = false
        lastFrameNanos = 0L
        runCatching { Choreographer.getInstance().removeFrameCallback(callback) }
    }

    fun reset() {
        _slowFrameCount.value = 0
        _lastFrameMs.value = 0f
    }

    companion object {
        private const val SLOW_FRAME_THRESHOLD_MS = 24f
    }
}
