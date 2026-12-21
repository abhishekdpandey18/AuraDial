package com.example.core.domain

import androidx.compose.runtime.Immutable
import java.text.Normalizer

@Immutable
data class T9MatchResult(
    val contact: ContactModel,
    val matchedNameRanges: List<IntRange>,
    val matchedNumberRanges: List<IntRange>,
    val score: Int
)

/**
 * High-speed T9 search engine with:
 * - accent-insensitive normalization (NFD + combining-mark stripping)
 * - word-prefix matching
 * - acronym matching (e.g., "53" -> "Jane Doe")
 * - compact substring & fuzzy ordered-subsequence fallback
 * - call frequency + recency ranking
 */
object T9SearchEngine {

    private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")

    private val CHAR_TO_DIGIT: Map<Char, Char> = buildMap {
        listOf('a', 'b', 'c').forEach { put(it, '2') }
        listOf('d', 'e', 'f').forEach { put(it, '3') }
        listOf('g', 'h', 'i').forEach { put(it, '4') }
        listOf('j', 'k', 'l').forEach { put(it, '5') }
        listOf('m', 'n', 'o').forEach { put(it, '6') }
        listOf('p', 'q', 'r', 's').forEach { put(it, '7') }
        listOf('t', 'u', 'v').forEach { put(it, '8') }
        listOf('w', 'x', 'y', 'z').forEach { put(it, '9') }
    }

    /**
     * Strips accents/diacritics so names like "José" or "Renée" match standard T9 keys.
     */
    fun stripAccents(text: String): String {
        val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
        return DIACRITICS_REGEX.replace(decomposed, "")
    }

    /**
     * Pre-computes accent-insensitive T9 numeric key for a contact name (e.g., "José" -> "5673").
     */
    fun toT9Key(text: String): String {
        val cleaned = stripAccents(text).lowercase()
        val sb = StringBuilder(cleaned.length)
        for (ch in cleaned) {
            when {
                ch.isDigit() -> sb.append(ch)
                ch == ' ' || ch == '-' || ch == '_' -> sb.append(' ')
                else -> CHAR_TO_DIGIT[ch]?.let { sb.append(it) }
            }
        }
        return sb.toString()
    }

    /**
     * Performs accent-insensitive, acronym, and fuzzy T9 + digit matching over cached contacts,
     * optionally ranked by call frequency and recency.
     *
     * @param callStats map of normalized phone number -> (callCount, lastCallTimestampMillis)
     * @param nowMillis reference time for recency boost
     */
    fun search(
        query: String,
        contacts: List<ContactModel>,
        limit: Int = 24,
        callStats: Map<String, Pair<Int, Long>> = emptyMap(),
        nowMillis: Long = System.currentTimeMillis()
    ): List<T9MatchResult> {
        val cleanQuery = query.filter { it.isDigit() }
        if (cleanQuery.isEmpty()) return emptyList()

        val results = mutableListOf<T9MatchResult>()
        for (contact in contacts) {
            val nameT9 = toT9Key(contact.displayName)
            val nameRanges = mutableListOf<IntRange>()
            var score = 0

            // 1. Direct T9 word-prefix match (highest priority)
            val wordMatchIndex = findWordPrefixMatch(nameT9, cleanQuery)
            if (wordMatchIndex >= 0) {
                nameRanges.add(wordMatchIndex until (wordMatchIndex + cleanQuery.length).coerceAtMost(contact.displayName.length))
                score += if (wordMatchIndex == 0) 110 else 85
            } else {
                // 2. Acronym match across word initials (e.g., "53" -> "Jane Doe")
                val acronymMatch = findAcronymMatch(contact.displayName, cleanQuery)
                if (acronymMatch != null) {
                    nameRanges.addAll(acronymMatch)
                    score += 75
                } else {
                    // 3. Compact T9 substring match across spaces
                    val compactT9 = nameT9.replace(" ", "")
                    val subIdx = compactT9.indexOf(cleanQuery)
                    if (subIdx >= 0) {
                        mapCompactRangeToOriginal(contact.displayName, subIdx, cleanQuery.length)?.let {
                            nameRanges.add(it)
                        }
                        score += 55
                    } else if (cleanQuery.length >= 2) {
                        // 4. Fuzzy ordered-subsequence match inside name T9
                        val fuzzyRanges = findFuzzyMatch(contact.displayName, nameT9, cleanQuery)
                        if (fuzzyRanges != null) {
                            nameRanges.addAll(fuzzyRanges)
                            score += 28
                        }
                    }
                }
            }

            // 5. Phone number digit match
            val numRanges = mutableListOf<IntRange>()
            val numDigits = contact.phoneNumber.filter { it.isDigit() }
            val numIdx = numDigits.indexOf(cleanQuery)
            if (numIdx >= 0) {
                mapDigitRangeToOriginal(contact.phoneNumber, numIdx, cleanQuery.length)?.let {
                    numRanges.add(it)
                }
                score += if (numIdx == 0) 72 else 46
            }

            if (score > 0) {
                if (contact.isStarred) score += 12
                // Frequency & recency boost
                val stats = callStats[contact.normalizedNumber]
                if (stats != null) {
                    val (count, lastTime) = stats
                    score += (count.coerceAtMost(20) * 2)
                    val ageDays = ((nowMillis - lastTime) / 86_400_000L).coerceAtLeast(0L)
                    score += when {
                        ageDays <= 1L -> 16
                        ageDays <= 7L -> 10
                        ageDays <= 30L -> 5
                        else -> 0
                    }
                }
                results.add(
                    T9MatchResult(
                        contact = contact,
                        matchedNameRanges = nameRanges,
                        matchedNumberRanges = numRanges,
                        score = score
                    )
                )
            }
        }

        return results
            .sortedWith(
                compareByDescending<T9MatchResult> { it.score }
                    .thenBy { it.contact.displayName.lowercase() }
            )
            .take(limit)
    }

    private fun findWordPrefixMatch(t9WithSpaces: String, query: String): Int {
        var index = 0
        while (index < t9WithSpaces.length) {
            if (index == 0 || t9WithSpaces[index - 1] == ' ') {
                if (t9WithSpaces.startsWith(query, startIndex = index)) {
                    return index
                }
            }
            index++
        }
        return -1
    }

    private fun findAcronymMatch(displayName: String, query: String): List<IntRange>? {
        val wordStarts = mutableListOf<Pair<Int, Char>>()
        var inWord = false
        for (i in displayName.indices) {
            val ch = displayName[i]
            if (ch == ' ' || ch == '-' || ch == '_') {
                inWord = false
            } else if (!inWord) {
                inWord = true
                val normalized = stripAccents(ch.toString()).lowercase().firstOrNull()
                val digit = normalized?.let { c -> if (c.isDigit()) c else CHAR_TO_DIGIT[c] }
                if (digit != null) {
                    wordStarts.add(i to digit)
                }
            }
        }
        if (wordStarts.size < 2 || query.length < 2 || query.length > wordStarts.size) return null
        val acronymDigits = buildString {
            wordStarts.forEach { append(it.second) }
        }
        val matchIdx = acronymDigits.indexOf(query)
        if (matchIdx < 0) return null
        return (matchIdx until matchIdx + query.length).map { pos ->
            val origIdx = wordStarts[pos].first
            origIdx..origIdx
        }
    }

    private fun findFuzzyMatch(displayName: String, nameT9: String, query: String): List<IntRange>? {
        val compactPositions = mutableListOf<Pair<Int, Char>>()
        for (i in displayName.indices) {
            val ch = displayName[i]
            if (ch == ' ' || ch == '-' || ch == '_') continue
            val normalized = stripAccents(ch.toString()).lowercase().firstOrNull() ?: continue
            val digit = if (normalized.isDigit()) normalized else CHAR_TO_DIGIT[normalized] ?: continue
            compactPositions.add(i to digit)
        }
        val matchedIndices = mutableListOf<Int>()
        var qIdx = 0
        var lastHit = -1
        for (p in compactPositions.indices) {
            if (compactPositions[p].second == query[qIdx]) {
                // Keep fuzzy gaps tight (<= 3 skipped letters) so unrelated names don't flood results.
                if (lastHit >= 0 && p - lastHit > 4) return null
                matchedIndices.add(compactPositions[p].first)
                lastHit = p
                qIdx++
                if (qIdx == query.length) break
            }
        }
        if (qIdx != query.length || matchedIndices.isEmpty()) return null
        return matchedIndices.map { it..it }
    }

    private fun mapCompactRangeToOriginal(original: String, compactStart: Int, length: Int): IntRange? {
        var compactIndex = 0
        var startPos = -1
        var endPos = -1
        for (i in original.indices) {
            val normalized = stripAccents(original[i].toString()).lowercase().firstOrNull()
            if (normalized != null && normalized.isLetterOrDigit()) {
                if (compactIndex == compactStart) startPos = i
                if (compactIndex == compactStart + length - 1) {
                    endPos = i
                    break
                }
                compactIndex++
            }
        }
        return if (startPos >= 0 && endPos >= startPos) startPos..endPos else null
    }

    private fun mapDigitRangeToOriginal(original: String, digitStart: Int, length: Int): IntRange? {
        var digitIndex = 0
        var startPos = -1
        var endPos = -1
        for (i in original.indices) {
            if (original[i].isDigit()) {
                if (digitIndex == digitStart) startPos = i
                if (digitIndex == digitStart + length - 1) {
                    endPos = i
                    break
                }
                digitIndex++
            }
        }
        return if (startPos >= 0 && endPos >= startPos) startPos..endPos else null
    }
}
