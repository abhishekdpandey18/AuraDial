package com.example.core.telecom

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator

class DtmfTonePlayer(
    private val context: Context? = null
) {

    private var toneGenerator: ToneGenerator? = null

    private fun ensureGenerator(): ToneGenerator? {
        if (toneGenerator == null) {
            toneGenerator = runCatching {
                ToneGenerator(AudioManager.STREAM_DTMF, TONE_VOLUME)
            }.getOrNull()
        }
        return toneGenerator
    }

    private fun isRingerAudible(): Boolean {
        val ctx = context ?: return true
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return true
        return am.ringerMode == AudioManager.RINGER_MODE_NORMAL
    }

    fun playDigit(digit: Char, enabled: Boolean) {
        if (!enabled || !isRingerAudible()) return
        val tone = when (digit) {
            '0' -> ToneGenerator.TONE_DTMF_0
            '1' -> ToneGenerator.TONE_DTMF_1
            '2' -> ToneGenerator.TONE_DTMF_2
            '3' -> ToneGenerator.TONE_DTMF_3
            '4' -> ToneGenerator.TONE_DTMF_4
            '5' -> ToneGenerator.TONE_DTMF_5
            '6' -> ToneGenerator.TONE_DTMF_6
            '7' -> ToneGenerator.TONE_DTMF_7
            '8' -> ToneGenerator.TONE_DTMF_8
            '9' -> ToneGenerator.TONE_DTMF_9
            '*' -> ToneGenerator.TONE_DTMF_S
            '#' -> ToneGenerator.TONE_DTMF_P
            else -> return
        }
        runCatching {
            ensureGenerator()?.startTone(tone, TONE_DURATION_MS)
        }
    }

    fun release() {
        runCatching {
            toneGenerator?.release()
        }
        toneGenerator = null
    }

    companion object {
        private const val TONE_VOLUME = 65
        private const val TONE_DURATION_MS = 120
    }
}
