package com.example

import com.example.core.domain.VCardQrEncoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VCardQrEncoderTest {

    @Test
    fun buildVCardPayload_containsStandardVCardFields() {
        val payload = VCardQrEncoder.buildVCardPayload(
            displayName = "Alex Mercer",
            phoneNumber = "+14155550199",
            label = "Mobile"
        )
        assertTrue(payload.startsWith("BEGIN:VCARD\nVERSION:3.0\n"))
        assertTrue(payload.contains("FN:Alex Mercer"))
        assertTrue(payload.contains("TEL;TYPE=MOBILE:+14155550199"))
        assertTrue(payload.endsWith("END:VCARD"))
    }

    @Test
    fun buildVCardPayload_truncatesLongNameToFitQrVersion6() {
        val longName = "A".repeat(180)
        val payload = VCardQrEncoder.buildVCardPayload(longName, "+14155550199")
        assertTrue(payload.toByteArray(Charsets.UTF_8).size <= 130)
        assertTrue(payload.contains("END:VCARD"))
    }

    @Test
    fun encode_producesValidSquareMatrixWithFinderAndDarkModule() {
        val payload = VCardQrEncoder.buildVCardPayload("Sam Lee", "+12125550101")
        val matrix = VCardQrEncoder.encode(payload)

        assertTrue(matrix.size in setOf(21, 25, 29, 33, 37, 41))
        assertEquals(matrix.size * matrix.size, matrix.modules.size)

        // Top-left finder 3x3 core, white ring, outer border, and separator
        assertTrue(matrix.isDark(3, 3))
        assertTrue(matrix.isDark(2, 2))
        assertFalse(matrix.isDark(1, 1))
        assertTrue(matrix.isDark(0, 0))
        assertFalse(matrix.isDark(7, 0))

        // Top-right and bottom-left finder centers
        assertTrue(matrix.isDark(matrix.size - 4, 3))
        assertTrue(matrix.isDark(3, matrix.size - 4))

        // Fixed dark module at (8, size - 8)
        assertTrue(matrix.isDark(8, matrix.size - 8))
    }

    @Test
    fun encode_version6InterleavingProducesMixedModules() {
        val payload = "BEGIN:VCARD\nVERSION:3.0\nFN:" + "B".repeat(75) + "\nTEL:+14155550199\nEND:VCARD"
        val matrix = VCardQrEncoder.encode(payload)
        assertEquals(41, matrix.size)
        val darkCount = matrix.modules.count { it }
        assertTrue("Expected balanced dark modules, got $darkCount", darkCount in 300..1400)
    }
}
