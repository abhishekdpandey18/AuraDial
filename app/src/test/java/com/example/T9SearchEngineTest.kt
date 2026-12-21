package com.example

import com.example.core.domain.ContactModel
import com.example.core.domain.PhoneNumberNormalizer
import com.example.core.domain.T9SearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class T9SearchEngineTest {

    private val contacts = listOf(
        makeContact(1L, "Abhishek Pandey", "+91 98112 73840", true),
        makeContact(2L, "Ananya Sharma", "+91 98765 11209", false),
        makeContact(3L, "David Kim", "+1 206-555-0137", false),
        makeContact(4L, "José García", "+34 600 123 456", false),
        makeContact(5L, "Abhi Patel", "+91 99001 22334", false)
    )

    @Test
    fun toT9Key_convertsNameAccuratelyAndStripsAccents() {
        assertEquals("22447435", T9SearchEngine.toT9Key("Abhishek"))
        assertEquals("32843 546", T9SearchEngine.toT9Key("David Kim"))
        assertEquals("5673 427242", T9SearchEngine.toT9Key("José García"))
    }

    @Test
    fun search_matchesPrefixAndDigits() {
        val nameMatches = T9SearchEngine.search("2244", contacts)
        assertTrue(nameMatches.any { it.contact.displayName == "Abhishek Pandey" })
        assertTrue(nameMatches.first().matchedNameRanges.isNotEmpty())

        val numMatches = T9SearchEngine.search("5550137", contacts)
        assertEquals(1, numMatches.size)
        assertEquals("David Kim", numMatches.first().contact.displayName)
    }

    @Test
    fun search_matchesAcronymAndAccents() {
        // "27" -> A(2) P(7) acronym match for Abhishek Pandey & Abhi Patel
        val acronymMatches = T9SearchEngine.search("27", contacts)
        assertTrue(acronymMatches.any { it.contact.displayName == "Abhishek Pandey" })
        assertTrue(acronymMatches.any { it.contact.displayName == "Abhi Patel" })

        // Accent-insensitive: "5673" -> "José"
        val accentMatches = T9SearchEngine.search("5673", contacts)
        assertEquals(1, accentMatches.size)
        assertEquals("José García", accentMatches.first().contact.displayName)
    }

    @Test
    fun search_ranksByFrequencyAndRecency() {
        val now = 1_700_000_000_000L
        val stats = mapOf(
            "9900122334" to (12 to now - 3_600_000L) // Abhi Patel called frequently & recently
        )
        val matches = T9SearchEngine.search("2244", contacts, callStats = stats, nowMillis = now)
        assertEquals("Abhi Patel", matches.first().contact.displayName)
    }

    @Test
    fun sanitizeForDialpad_stripsSpacesAndTelPrefix() {
        assertEquals("+919811273840", PhoneNumberNormalizer.sanitizeForDialpad("tel:+91 98112-73840"))
        assertEquals("9811273840", PhoneNumberNormalizer.normalize("+91 98112 73840"))
    }

    private fun makeContact(id: Long, name: String, phone: String, starred: Boolean): ContactModel {
        return ContactModel(
            contactId = id,
            lookupKey = "k_$id",
            displayName = name,
            phoneNumber = phone,
            normalizedNumber = PhoneNumberNormalizer.normalize(phone),
            t9Key = T9SearchEngine.toT9Key(name),
            photoUri = null,
            isStarred = starred,
            label = "Mobile",
            initials = PhoneNumberNormalizer.initialsFor(name),
            colorIndex = 0,
            sectionLetter = name.first().uppercase()
        )
    }
}
