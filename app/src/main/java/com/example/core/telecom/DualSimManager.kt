package com.example.core.telecom

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telephony.SubscriptionManager
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat

@Immutable
data class SimAccountInfo(
    val slotIndex: Int,
    val displayName: String,
    val carrierName: String,
    val phoneAccountHandle: PhoneAccountHandle?
)

class DualSimManager(private val context: Context) {

    @SuppressLint("MissingPermission")
    fun getActiveSims(): List<SimAccountInfo> {
        val hasPhoneState = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPhoneState) return emptyList()

        return try {
            val subscriptionManager = context.getSystemService(SubscriptionManager::class.java)
            val telecomManager = context.getSystemService(TelecomManager::class.java)
            val subscriptions = subscriptionManager?.activeSubscriptionInfoList.orEmpty()
            val accounts = telecomManager?.callCapablePhoneAccounts.orEmpty()

            val usedAccounts = HashSet<PhoneAccountHandle>()
            subscriptions.sortedBy { it.simSlotIndex }.mapIndexed { idx, sub ->
                val subIdStr = sub.subscriptionId.toString()
                val matchedHandle = accounts.firstOrNull { acct ->
                    acct !in usedAccounts && (acct.id == subIdStr || acct.id.endsWith(subIdStr))
                } ?: accounts.getOrNull(idx)?.takeIf { it !in usedAccounts }
                    ?: accounts.firstOrNull { it !in usedAccounts }
                if (matchedHandle != null) usedAccounts.add(matchedHandle)
                val carrier = sub.carrierName?.toString()?.takeIf { it.isNotBlank() } ?: "SIM ${sub.simSlotIndex + 1}"
                val display = sub.displayName?.toString()?.takeIf { it.isNotBlank() } ?: carrier
                SimAccountInfo(
                    slotIndex = sub.simSlotIndex,
                    displayName = display,
                    carrierName = carrier,
                    phoneAccountHandle = matchedHandle
                )
            }
        } catch (_: SecurityException) {
            emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    @SuppressLint("MissingPermission")
    fun getVoicemailNumber(): String? {
        val hasPhoneState = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPhoneState) return null
        return try {
            val telecomManager = context.getSystemService(TelecomManager::class.java)
            telecomManager?.getVoiceMailNumber(telecomManager.getDefaultOutgoingPhoneAccount("tel"))
                ?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }
}
