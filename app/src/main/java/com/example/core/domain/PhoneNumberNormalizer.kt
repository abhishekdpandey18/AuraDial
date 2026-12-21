package com.example.core.domain

object PhoneNumberNormalizer {

    private val NON_DIALABLE_REGEX = Regex("[^0-9+*#]")
    private val DIGIT_ONLY_REGEX = Regex("[^0-9]")

    /**
     * Cleans raw pasted text or incoming tel: URIs into dialable characters.
     */
    fun sanitizeForDialpad(raw: String): String {
        val trimmed = raw.trim()
            .removePrefix("tel:")
            .removePrefix("TEL:")
            .trim()
        return NON_DIALABLE_REGEX.replace(trimmed, "")
    }

    /**
     * Produces a canonical normalized key suitable for grouping and matching.
     * Keeps leading '+' only for international numbers or returns last 10 digits for local comparison.
     */
    fun normalize(raw: String): String {
        val digits = DIGIT_ONLY_REGEX.replace(raw, "")
        if (digits.isEmpty()) return ""
        return if (digits.length > 10) digits.takeLast(10) else digits
    }

    /**
     * Formats digits for WhatsApp wa.me links (digits only, no '+').
     */
    fun normalizeForWhatsApp(raw: String): String {
        return DIGIT_ONLY_REGEX.replace(raw, "")
    }

    /**
     * Formats a raw number nicely for UI display on the keypad.
     */
    fun formatForDisplay(raw: String): String {
        val cleaned = sanitizeForDialpad(raw)
        if (cleaned.length <= 3 || cleaned.contains('*') || cleaned.contains('#')) return cleaned
        return when {
            cleaned.startsWith("+1") && cleaned.length == 12 -> {
                "+1 ${cleaned.substring(2, 5)}-${cleaned.substring(5, 8)}-${cleaned.substring(8, 12)}"
            }
            cleaned.startsWith("+91") && cleaned.length == 13 -> {
                "+91 ${cleaned.substring(3, 8)} ${cleaned.substring(8, 13)}"
            }
            !cleaned.startsWith("+") && cleaned.length == 10 -> {
                "${cleaned.substring(0, 3)}-${cleaned.substring(3, 6)}-${cleaned.substring(6, 10)}"
            }
            !cleaned.startsWith("+") && cleaned.length == 7 -> {
                "${cleaned.substring(0, 3)}-${cleaned.substring(3, 7)}"
            }
            else -> cleaned
        }
    }

    /**
     * Extracts 1-2 uppercase avatar initials safely without regex inside Composable.
     */
    fun initialsFor(name: String): String {
        val parts = name.trim().split(' ').filter { it.isNotBlank() }
        return when {
            parts.isEmpty() -> "#"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "${parts.first().first()}${parts.last().first()}".uppercase()
        }
    }

    /**
     * Computes deterministic avatar palette index for a stable contact tint.
     */
    fun avatarColorIndex(key: String, paletteSize: Int): Int {
        if (paletteSize <= 0) return 0
        var hash = 0
        for (ch in key) {
            hash = 31 * hash + ch.code
        }
        return (hash and 0x7FFFFFFF) % paletteSize
    }
}
