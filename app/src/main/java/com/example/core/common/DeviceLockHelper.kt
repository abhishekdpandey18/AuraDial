package com.example.core.common

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent

/**
 * Zero-dependency device credential lock helper using the OS KeyguardManager.
 * Handles PIN, pattern, password, and biometric unlock without adding androidx.biometric.
 */
object DeviceLockHelper {
    fun isDeviceSecure(context: Context): Boolean {
        return runCatching {
            context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure ?: false
        }.getOrDefault(false)
    }

    @Suppress("DEPRECATION")
    fun createUnlockIntent(
        context: Context,
        title: String,
        description: String
    ): Intent? {
        return runCatching {
            val km = context.getSystemService(KeyguardManager::class.java) ?: return null
            if (!km.isDeviceSecure) return null
            km.createConfirmDeviceCredentialIntent(title, description)
        }.getOrNull()
    }
}
