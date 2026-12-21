package com.example.core.telecom

import androidx.compose.runtime.Immutable
import com.example.core.domain.ContactModel
import com.example.core.domain.PhoneNumberNormalizer
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Lightweight immutable caller metadata held in RAM for sub-millisecond incoming-call wake rendering.
 */
@Immutable
data class FastCallerMeta(
    val displayName: String,
    val photoUri: String?,
    val hasCustomTheme: Boolean = false
)

/**
 * Bounded (500-entry) zero-I/O in-memory cache warmed asynchronously by contacts sync / repository flows.
 */
object CallerFastCache {
    const val MAX_ENTRIES = 500

    private val cache = ConcurrentHashMap<String, FastCallerMeta>(128)
    private val approxSize = AtomicInteger(0)

    fun get(rawOrNormalizedNumber: String): FastCallerMeta? {
        if (rawOrNormalizedNumber.isBlank()) return null
        val normalized = PhoneNumberNormalizer.normalize(rawOrNormalizedNumber)
        if (normalized.isEmpty()) return null
        return cache[normalized]
    }

    fun put(rawOrNormalizedNumber: String, meta: FastCallerMeta) {
        val normalized = PhoneNumberNormalizer.normalize(rawOrNormalizedNumber)
        if (normalized.isEmpty()) return
        val existed = cache.put(normalized, meta) != null
        if (!existed) {
            val count = approxSize.incrementAndGet()
            if (count > MAX_ENTRIES) {
                trimHalf()
            }
        }
    }

    fun warmFromContacts(
        contacts: List<ContactModel>,
        customThemeNumbers: Set<String> = emptySet()
    ) {
        val normalizedThemes = customThemeNumbers
            .asSequence()
            .map { PhoneNumberNormalizer.normalize(it) }
            .filter { it.isNotEmpty() }
            .toHashSet()
        val prioritized = contacts
            .asSequence()
            .sortedByDescending { it.isStarred }
            .take(MAX_ENTRIES)
            .toList()
        val nextKeys = HashSet<String>(prioritized.size * 2)
        for (contact in prioritized) {
            val key = PhoneNumberNormalizer.normalize(contact.phoneNumber)
                .ifEmpty { PhoneNumberNormalizer.normalize(contact.normalizedNumber) }
            if (key.isEmpty()) continue
            nextKeys.add(key)
            cache[key] = FastCallerMeta(
                displayName = contact.displayName.ifBlank { contact.phoneNumber },
                photoUri = contact.photoUri,
                hasCustomTheme = key in normalizedThemes || contact.normalizedNumber in customThemeNumbers
            )
        }
        if (cache.size > MAX_ENTRIES) {
            var toRemove = cache.size - MAX_ENTRIES
            val iterator = cache.keys.iterator()
            while (toRemove > 0 && iterator.hasNext()) {
                val candidate = iterator.next()
                if (candidate !in nextKeys) {
                    iterator.remove()
                    toRemove--
                }
            }
        }
        approxSize.set(cache.size)
        if (cache.size > MAX_ENTRIES) {
            trimToMax()
        }
    }

    fun size(): Int = cache.size

    fun clear() {
        cache.clear()
        approxSize.set(0)
    }

    private fun trimHalf() {
        var toRemove = (cache.size - MAX_ENTRIES / 2).coerceAtLeast(1)
        val iterator = cache.keys.iterator()
        while (toRemove > 0 && iterator.hasNext()) {
            iterator.next()
            iterator.remove()
            toRemove--
        }
        approxSize.set(cache.size)
    }

    private fun trimToMax() {
        var toRemove = cache.size - MAX_ENTRIES
        val iterator = cache.keys.iterator()
        while (toRemove > 0 && iterator.hasNext()) {
            iterator.next()
            iterator.remove()
            toRemove--
        }
        approxSize.set(cache.size)
    }
}
