package com.example.core.telecom

import android.Manifest
import android.annotation.SuppressLint
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.ContactsContract
import android.provider.Settings
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import androidx.core.content.ContextCompat
import com.example.core.domain.PhoneNumberNormalizer

sealed interface ActionResult {
    data object Success : ActionResult
    data object NeedsCallPermission : ActionResult
    data object Failed : ActionResult
}

class DialerController(private val context: Context) {

    fun isDefaultDialer(): Boolean {
        val telecomManager = context.getSystemService(TelecomManager::class.java)
        return telecomManager?.defaultDialerPackage == context.packageName
    }

    fun createRequestDefaultDialerIntent(): Intent? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)) {
                roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER)
            } else {
                null
            }
        } else {
            @Suppress("DEPRECATION")
            Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).apply {
                putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, context.packageName)
            }
        }
    }

    fun hasCallPhonePermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    fun placeCall(rawNumber: String, phoneAccountHandle: PhoneAccountHandle? = null): ActionResult {
        val sanitized = PhoneNumberNormalizer.sanitizeForDialpad(rawNumber)
        if (sanitized.isEmpty()) return ActionResult.Failed
        val uri = Uri.fromParts("tel", sanitized, null)

        if (!hasCallPhonePermission()) {
            // Fall back to ACTION_DIAL safely when CALL_PHONE isn't granted
            return try {
                val dialIntent = Intent(Intent.ACTION_DIAL, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(dialIntent)
                ActionResult.NeedsCallPermission
            } catch (_: ActivityNotFoundException) {
                ActionResult.Failed
            }
        }

        return try {
            val telecomManager = context.getSystemService(TelecomManager::class.java)
            if (telecomManager != null) {
                val extras = Bundle().apply {
                    if (phoneAccountHandle != null) {
                        putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, phoneAccountHandle)
                    }
                }
                telecomManager.placeCall(uri, extras)
                ActionResult.Success
            } else {
                val intent = Intent(Intent.ACTION_CALL, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                ActionResult.Success
            }
        } catch (_: SecurityException) {
            ActionResult.NeedsCallPermission
        } catch (_: ActivityNotFoundException) {
            ActionResult.Failed
        } catch (_: Exception) {
            ActionResult.Failed
        }
    }

    fun sendSms(rawNumber: String, body: String? = null): Boolean {
        val sanitized = PhoneNumberNormalizer.sanitizeForDialpad(rawNumber)
        if (sanitized.isEmpty()) return false
        return try {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(sanitized)}")).apply {
                if (!body.isNullOrBlank()) {
                    putExtra("sms_body", body)
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun openWhatsApp(rawNumber: String): Boolean {
        val digits = PhoneNumberNormalizer.normalizeForWhatsApp(rawNumber)
        if (digits.isEmpty()) return false
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun openCreateContact(phoneNumber: String, displayName: String? = null): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_INSERT).apply {
                type = ContactsContract.RawContacts.CONTENT_TYPE
                putExtra(ContactsContract.Intents.Insert.PHONE, phoneNumber)
                if (!displayName.isNullOrBlank()) {
                    putExtra(ContactsContract.Intents.Insert.NAME, displayName)
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun openEditContact(contactId: Long, lookupKey: String): Boolean {
        if (contactId <= 0L || lookupKey.startsWith("sample_") || lookupKey.startsWith("local_")) return false
        return try {
            val uri = ContactsContract.Contacts.getLookupUri(contactId, lookupKey) ?: return false
            val intent = Intent(Intent.ACTION_EDIT, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun openAppSettings() {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
