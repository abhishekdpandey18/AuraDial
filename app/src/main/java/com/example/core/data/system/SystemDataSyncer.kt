package com.example.core.data.system

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.CallLog
import android.provider.ContactsContract
import android.telecom.TelecomManager
import android.telephony.SubscriptionManager
import androidx.core.content.ContextCompat
import com.example.core.data.local.CachedCallLogEntity
import com.example.core.data.local.CachedContactEntity
import com.example.core.domain.PhoneNumberNormalizer
import com.example.core.domain.T9SearchEngine
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class SystemDataSyncer(private val context: Context) {

    fun hasContactsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasCallLogPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALL_LOG
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun observeContactsChanges(): Flow<Unit> = callbackFlow {
        if (!hasContactsPermission()) {
            close()
            return@callbackFlow
        }
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        val registered = runCatching {
            context.contentResolver.registerContentObserver(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                true,
                observer
            )
            true
        }.getOrDefault(false)
        if (!registered) {
            close()
            return@callbackFlow
        }
        awaitClose {
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
    }

    fun observeCallLogChanges(): Flow<Unit> = callbackFlow {
        if (!hasCallLogPermission()) {
            close()
            return@callbackFlow
        }
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        val registered = runCatching {
            context.contentResolver.registerContentObserver(
                CallLog.Calls.CONTENT_URI,
                true,
                observer
            )
            true
        }.getOrDefault(false)
        if (!registered) {
            close()
            return@callbackFlow
        }
        awaitClose {
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
    }

    /**
     * Reads device contacts safely off the main thread with pre-computed T9 keys.
     */
    fun readSystemContacts(): List<CachedContactEntity> {
        if (!hasContactsPermission()) return emptyList()
        val byContactId = LinkedHashMap<Long, Pair<Boolean, CachedContactEntity>>()

        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI,
            ContactsContract.CommonDataKinds.Phone.STARRED,
            ContactsContract.CommonDataKinds.Phone.TYPE,
            ContactsContract.CommonDataKinds.Phone.LABEL,
            ContactsContract.CommonDataKinds.Phone.IS_PRIMARY
        )

        try {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} COLLATE NOCASE ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val lookupIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY)
                val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
                val numberIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val photoIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI)
                val starredIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.STARRED)
                val typeIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.TYPE)
                val labelIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.LABEL)
                val primaryIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.IS_PRIMARY)

                while (cursor.moveToNext()) {
                    val contactId = cursor.getLong(idIdx)
                    val number = cursor.getString(numberIdx).orEmpty().trim()
                    if (number.isEmpty()) continue
                    val isPrimary = primaryIdx >= 0 && cursor.getInt(primaryIdx) == 1
                    val existing = byContactId[contactId]
                    if (existing != null && (existing.first || !isPrimary)) continue

                    val normalized = PhoneNumberNormalizer.normalize(number)
                    val displayName = cursor.getString(nameIdx).orEmpty().ifBlank { number }
                    val phoneType = cursor.getInt(typeIdx)
                    val customLabel = cursor.getString(labelIdx)
                    val typeLabel = ContactsContract.CommonDataKinds.Phone.getTypeLabel(
                        context.resources,
                        phoneType,
                        customLabel
                    )?.toString()

                    byContactId[contactId] = isPrimary to CachedContactEntity(
                        contactId = contactId,
                        lookupKey = cursor.getString(lookupIdx).orEmpty(),
                        displayName = displayName,
                        phoneNumber = number,
                        normalizedNumber = normalized,
                        t9Key = T9SearchEngine.toT9Key(displayName),
                        photoUri = cursor.getString(photoIdx),
                        isStarred = cursor.getInt(starredIdx) == 1,
                        label = typeLabel,
                        isSample = false
                    )
                }
            }
        } catch (_: SecurityException) {
            return emptyList()
        }
        return byContactId.values.map { it.second }
    }

    /**
     * Reads recent device call logs safely off the main thread.
     */
    fun readSystemCallLogs(limit: Int = 500): List<CachedCallLogEntity> {
        if (!hasCallLogPermission()) return emptyList()
        val results = mutableListOf<CachedCallLogEntity>()
        val accountToSlot = buildAccountSlotMap()

        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION,
            CallLog.Calls.PHONE_ACCOUNT_ID
        )

        try {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                projection,
                null,
                null,
                "${CallLog.Calls.DATE} DESC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CallLog.Calls._ID)
                val numberIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
                val nameIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME)
                val typeIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.TYPE)
                val dateIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.DATE)
                val durationIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.DURATION)
                val accountIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.PHONE_ACCOUNT_ID)

                var count = 0
                while (cursor.moveToNext() && count < limit) {
                    val id = cursor.getLong(idIdx)
                    val number = cursor.getString(numberIdx).orEmpty()
                    val accountId = cursor.getString(accountIdx).orEmpty()
                    val simIndex = resolveSimSlotIndex(accountId, accountToSlot)
                    results.add(
                        CachedCallLogEntity(
                            callId = id,
                            number = number,
                            normalizedNumber = PhoneNumberNormalizer.normalize(number),
                            cachedName = cursor.getString(nameIdx)?.takeIf { it.isNotBlank() },
                            callType = cursor.getInt(typeIdx),
                            timestampUtcMillis = cursor.getLong(dateIdx),
                            durationSeconds = cursor.getLong(durationIdx).coerceAtLeast(0L),
                            simSlotIndex = simIndex,
                            simLabel = if (accountId.isNotBlank()) "SIM ${simIndex + 1}" else null,
                            isSample = false
                        )
                    )
                    count++
                }
            }
        } catch (_: SecurityException) {
            return emptyList()
        }
        return results
    }

    /**
     * Reads only call log rows newer than [sinceId] for fast incremental sync.
     */
    fun readSystemCallLogsSince(sinceId: Long, limit: Int = 200): List<CachedCallLogEntity> {
        if (!hasCallLogPermission()) return emptyList()
        val results = mutableListOf<CachedCallLogEntity>()
        val accountToSlot = buildAccountSlotMap()
        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION,
            CallLog.Calls.PHONE_ACCOUNT_ID
        )
        try {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                projection,
                "${CallLog.Calls._ID} > ?",
                arrayOf(sinceId.toString()),
                "${CallLog.Calls._ID} DESC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CallLog.Calls._ID)
                val numberIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
                val nameIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME)
                val typeIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.TYPE)
                val dateIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.DATE)
                val durationIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.DURATION)
                val accountIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.PHONE_ACCOUNT_ID)

                var count = 0
                while (cursor.moveToNext() && count < limit) {
                    val id = cursor.getLong(idIdx)
                    val number = cursor.getString(numberIdx).orEmpty()
                    val accountId = cursor.getString(accountIdx).orEmpty()
                    val simIndex = resolveSimSlotIndex(accountId, accountToSlot)
                    results.add(
                        CachedCallLogEntity(
                            callId = id,
                            number = number,
                            normalizedNumber = PhoneNumberNormalizer.normalize(number),
                            cachedName = cursor.getString(nameIdx)?.takeIf { it.isNotBlank() },
                            callType = cursor.getInt(typeIdx),
                            timestampUtcMillis = cursor.getLong(dateIdx),
                            durationSeconds = cursor.getLong(durationIdx).coerceAtLeast(0L),
                            simSlotIndex = simIndex,
                            simLabel = if (accountId.isNotBlank()) "SIM ${simIndex + 1}" else null,
                            isSample = false
                        )
                    )
                    count++
                }
            }
        } catch (_: SecurityException) {
            return emptyList()
        }
        return results
    }

    /**
     * Reads current system CallLog IDs to reconcile externally deleted entries.
     */
    fun readSystemCallLogIds(limit: Int = Int.MAX_VALUE): Set<Long> {
        if (!hasCallLogPermission()) return emptySet()
        val ids = HashSet<Long>()
        try {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                arrayOf(CallLog.Calls._ID),
                null,
                null,
                "${CallLog.Calls.DATE} DESC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(CallLog.Calls._ID)
                var count = 0
                while (cursor.moveToNext() && count < limit) {
                    ids.add(cursor.getLong(idIdx))
                    count++
                }
            }
        } catch (_: SecurityException) {
            return emptySet()
        }
        return ids
    }

    @SuppressLint("MissingPermission")
    private fun buildAccountSlotMap(): Map<String, Int> {
        val hasPhoneState = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPhoneState) return emptyMap()
        return runCatching {
            val subscriptionManager = context.getSystemService(SubscriptionManager::class.java)
            val telecomManager = context.getSystemService(TelecomManager::class.java)
            val subscriptions = subscriptionManager?.activeSubscriptionInfoList.orEmpty().sortedBy { it.simSlotIndex }
            val accounts = telecomManager?.callCapablePhoneAccounts.orEmpty()
            val map = HashMap<String, Int>(accounts.size * 2)
            subscriptions.forEachIndexed { idx, sub ->
                val subIdStr = sub.subscriptionId.toString()
                val matched = accounts.firstOrNull { acct ->
                    matchesSubscriptionId(acct.id, subIdStr)
                } ?: accounts.getOrNull(idx)
                if (matched != null) {
                    map[matched.id] = sub.simSlotIndex.coerceAtLeast(0)
                }
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun resolveSimSlotIndex(accountId: String, accountToSlot: Map<String, Int>): Int {
        if (accountId.isBlank()) return 0
        accountToSlot[accountId]?.let { return it }
        return if (accountId == "2" || accountId.equals("sim2", ignoreCase = true) || accountId.endsWith("_2")) 1 else 0
    }

    fun deleteSystemCallLogByIds(callIds: List<Long>) {
        val hasWrite = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_CALL_LOG
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasWrite) return
        callIds.filter { it > 0L }.chunked(100).forEach { batch ->
            val placeholders = batch.joinToString(",") { "?" }
            val args = batch.map { it.toString() }.toTypedArray()
            runCatching {
                context.contentResolver.delete(
                    CallLog.Calls.CONTENT_URI,
                    "${CallLog.Calls._ID} IN ($placeholders)",
                    args
                )
            }
        }
    }

    companion object {
        fun matchesSubscriptionId(accountId: String, subscriptionId: String): Boolean {
            if (accountId.isEmpty() || subscriptionId.isEmpty()) return false
            if (accountId == subscriptionId) return true
            if (!accountId.endsWith(subscriptionId)) return false
            val boundaryIdx = accountId.length - subscriptionId.length - 1
            return boundaryIdx >= 0 && !accountId[boundaryIdx].isDigit()
        }
    }
}
