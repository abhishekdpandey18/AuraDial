package com.example.core.telecom

import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import com.example.OneDialApp
import com.example.core.domain.PhoneNumberNormalizer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

class OneDialCallScreeningService : CallScreeningService() {

    private val scope = CoroutineScope(SupervisorJob())

    override fun onScreenCall(callDetails: Call.Details) {
        val number = callDetails.handle?.schemeSpecificPart.orEmpty()
        val app = application as? OneDialApp
        if (app == null) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        scope.launch(app.container.dispatchers.io + app.container.exceptionHandler) {
            val customization = app.container.customizationRepository.getSnapshot()
            val sanitized = PhoneNumberNormalizer.sanitizeForDialpad(number)
            val isUnknown = sanitized.isEmpty()

            val blockedByUnknownToggle = customization.blockUnknownNumbers && isUnknown
            val matchedRule = if (!blockedByUnknownToggle) {
                app.container.powerToolsRepository.shouldBlockNumber(number)
            } else {
                null
            }
            val blockedByContactsOnly = if (!blockedByUnknownToggle && matchedRule == null && customization.contactsOnlyMode) {
                if (isUnknown) true else !app.container.contactsRepository.isKnownContactNumber(number)
            } else {
                false
            }

            val shouldBlock = blockedByUnknownToggle || matchedRule != null || blockedByContactsOnly
            val blockReason = when {
                blockedByUnknownToggle -> "Unknown / Private"
                matchedRule != null -> matchedRule.label ?: "Rule: ${matchedRule.pattern}"
                blockedByContactsOnly -> "Contacts Only"
                else -> ""
            }

            val silenceForQuietHours = if (!shouldBlock && customization.quietHoursEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val nowHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                val inWindow = isHourInQuietWindow(
                    nowHour = nowHour,
                    startHour = customization.quietHoursStartHour,
                    endHour = customization.quietHoursEndHour
                )
                if (!inWindow) {
                    false
                } else {
                    val vipBypass = if (customization.quietHoursAllowStarred && !isUnknown) {
                        val normalized = PhoneNumberNormalizer.normalize(number)
                        val starred = app.container.contactsRepository.starredContactsFlow.first()
                        starred.any { it.normalizedNumber == normalized }
                    } else {
                        false
                    }
                    val repeatBypass = if (!vipBypass && customization.quietHoursAllowRepeat && !isUnknown) {
                        // Ring through if this number already called within the last 3 minutes
                        val recent = app.container.callLogRepository.countRecentCallsFromNumber(
                            rawNumber = number,
                            windowMillis = REPEAT_CALLER_WINDOW_MILLIS
                        )
                        isRepeatCallerAllowed(recentCallsInWindow = recent, allowRepeat = true)
                    } else {
                        false
                    }
                    !vipBypass && !repeatBypass
                }
            } else {
                false
            }

            val response = when {
                shouldBlock -> {
                    val silentDrop = customization.silentDropBlocked
                    app.container.callLogRepository.recordBlockedCall(number)
                    app.container.powerToolsRepository.recordBlockedAudit(
                        rawNumber = number,
                        reason = blockReason,
                        actionTaken = if (silentDrop) "Silent drop" else "Rejected"
                    )
                    CallResponse.Builder()
                        .setDisallowCall(true)
                        .setRejectCall(!silentDrop)
                        .apply {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                setSilenceCall(true)
                            }
                        }
                        .setSkipCallLog(false)
                        .setSkipNotification(true)
                        .build()
                }
                silenceForQuietHours && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                    app.container.powerToolsRepository.recordBlockedAudit(
                        rawNumber = number,
                        reason = "Quiet Hours",
                        actionTaken = "Silenced"
                    )
                    CallResponse.Builder()
                        .setSilenceCall(true)
                        .build()
                }
                else -> CallResponse.Builder().build()
            }
            respondToCall(callDetails, response)
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val REPEAT_CALLER_WINDOW_MILLIS = 3L * 60L * 1000L

        fun isHourInQuietWindow(nowHour: Int, startHour: Int, endHour: Int): Boolean {
            return if (startHour == endHour) {
                false
            } else if (startHour < endHour) {
                nowHour in startHour until endHour
            } else {
                nowHour >= startHour || nowHour < endHour
            }
        }

        fun isRepeatCallerAllowed(recentCallsInWindow: Int, allowRepeat: Boolean): Boolean {
            return allowRepeat && recentCallsInWindow >= 1
        }
    }
}
