package com.example.core.domain

/**
 * Compact, zero-dependency pure-Kotlin QR code encoder (Byte mode, ECC Level L, Versions 1–6).
 * Generates scannable QR matrices for short vCard payloads without bundling ZXing.
 */
object VCardQrEncoder {

    data class QrMatrix(
        val size: Int,
        val modules: BooleanArray
    ) {
        fun isDark(x: Int, y: Int): Boolean = modules[y * size + x]
    }

    // Version specs for ECC level L: [version] = (dataCodewords, ecCodewords, alignmentCoords)
    private data class VersionSpec(
        val version: Int,
        val size: Int,
        val dataCodewords: Int,
        val ecCodewords: Int,
        val alignment: IntArray
    )

    private val VERSION_SPECS = listOf(
        VersionSpec(1, 21, 19, 7, intArrayOf()),
        VersionSpec(2, 25, 34, 10, intArrayOf(6, 18)),
        VersionSpec(3, 29, 55, 15, intArrayOf(6, 22)),
        VersionSpec(4, 33, 80, 20, intArrayOf(6, 26)),
        VersionSpec(5, 37, 108, 26, intArrayOf(6, 30)),
        VersionSpec(6, 41, 136, 18 * 2, intArrayOf(6, 34)) // v6-L uses 2 blocks of (68 data, 18 ec)
    )

    // Precomputed GF(256) exp/log tables with primitive polynomial 0x11D
    private val gfExp = IntArray(512)
    private val gfLog = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            gfExp[i] = x
            gfLog[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) {
            gfExp[i] = gfExp[i - 255]
        }
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return gfExp[gfLog[a] + gfLog[b]]
    }

    private fun rsGeneratorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val next = IntArray(poly.size + 1)
            val root = gfExp[i]
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMul(poly[j], root)
            }
            poly = next
        }
        return poly
    }

    private fun computeEc(data: IntArray, ecLen: Int): IntArray {
        val gen = rsGeneratorPoly(ecLen)
        val result = IntArray(ecLen)
        for (b in data) {
            val factor = b xor result[0]
            System.arraycopy(result, 1, result, 0, ecLen - 1)
            result[ecLen - 1] = 0
            for (i in 0 until ecLen) {
                result[i] = result[i] xor gfMul(gen[i + 1], factor)
            }
        }
        return result
    }

    fun buildVCardPayload(displayName: String, phoneNumber: String, label: String? = null): String {
        val cleanName = displayName.replace("\n", " ").replace(";", " ").trim()
        val cleanPhone = phoneNumber.replace("\n", "").trim()
        val sb = StringBuilder()
        sb.append("BEGIN:VCARD\n")
        sb.append("VERSION:3.0\n")
        sb.append("FN:").append(cleanName).append('\n')
        val type = label?.uppercase()?.takeIf { it.isNotBlank() && it.length <= 12 } ?: "CELL"
        sb.append("TEL;TYPE=").append(type).append(':').append(cleanPhone).append('\n')
        sb.append("END:VCARD")
        // Keep payload within Version 6 byte capacity (134 bytes)
        return if (sb.toString().toByteArray(Charsets.UTF_8).size <= 130) {
            sb.toString()
        } else {
            val shortName = cleanName.take(32)
            "BEGIN:VCARD\nVERSION:3.0\nFN:$shortName\nTEL:$cleanPhone\nEND:VCARD"
        }
    }

    fun encode(text: String): QrMatrix {
        val rawBytes = text.toByteArray(Charsets.UTF_8)
        // Pick smallest version that fits 4-bit mode + 8-bit length + rawBytes + terminator
        val spec = VERSION_SPECS.firstOrNull { rawBytes.size + 2 <= it.dataCodewords }
            ?: VERSION_SPECS.last()
        val maxDataLen = (spec.dataCodewords - 2).coerceAtLeast(0)
        val payload = if (rawBytes.size > maxDataLen) rawBytes.copyOf(maxDataLen) else rawBytes

        val bits = ArrayList<Int>(spec.dataCodewords * 8)
        fun pushBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }

        // Byte mode indicator (0100) + 8-bit byte count (versions 1..9)
        pushBits(0b0100, 4)
        pushBits(payload.size, 8)
        for (b in payload) {
            pushBits(b.toInt() and 0xFF, 8)
        }
        val capacityBits = spec.dataCodewords * 8
        val terminatorLen = minOf(4, capacityBits - bits.size)
        repeat(terminatorLen) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)

        val dataCodewords = IntArray(spec.dataCodewords)
        var idx = 0
        var bitPos = 0
        while (bitPos < bits.size && idx < dataCodewords.size) {
            var v = 0
            for (k in 0 until 8) {
                v = (v shl 1) or bits[bitPos + k]
            }
            dataCodewords[idx++] = v
            bitPos += 8
        }
        var padToggle = true
        while (idx < dataCodewords.size) {
            dataCodewords[idx++] = if (padToggle) 0xEC else 0x11
            padToggle = !padToggle
        }

        val finalBytes = if (spec.version == 6) {
            // Version 6-L: 2 blocks of 68 data + 18 ec, interleaved
            val b1 = dataCodewords.copyOfRange(0, 68)
            val b2 = dataCodewords.copyOfRange(68, 136)
            val e1 = computeEc(b1, 18)
            val e2 = computeEc(b2, 18)
            val out = IntArray(136 + 36)
            var p = 0
            for (i in 0 until 68) {
                out[p++] = b1[i]
                out[p++] = b2[i]
            }
            for (i in 0 until 18) {
                out[p++] = e1[i]
                out[p++] = e2[i]
            }
            out
        } else {
            val ec = computeEc(dataCodewords, spec.ecCodewords)
            IntArray(dataCodewords.size + ec.size).apply {
                System.arraycopy(dataCodewords, 0, this, 0, dataCodewords.size)
                System.arraycopy(ec, 0, this, dataCodewords.size, ec.size)
            }
        }

        val size = spec.size
        val modules = BooleanArray(size * size)
        val reserved = BooleanArray(size * size)

        fun setModule(x: Int, y: Int, dark: Boolean, reserve: Boolean = true) {
            if (x in 0 until size && y in 0 until size) {
                modules[y * size + x] = dark
                if (reserve) reserved[y * size + x] = true
            }
        }

        fun drawFinder(cx: Int, cy: Int) {
            for (dy in -4..4) {
                for (dx in -4..4) {
                    val x = cx + dx
                    val y = cy + dy
                    if (x !in 0 until size || y !in 0 until size) continue
                    val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                    val dark = dist != 2 && dist != 4
                    setModule(x, y, dark, true)
                }
            }
        }

        drawFinder(3, 3)
        drawFinder(size - 4, 3)
        drawFinder(3, size - 4)

        // Timing patterns
        for (i in 8 until size - 8) {
            val dark = i % 2 == 0
            setModule(i, 6, dark, true)
            setModule(6, i, dark, true)
        }

        // Alignment patterns
        for (ay in spec.alignment) {
            for (ax in spec.alignment) {
                if ((ax == 6 && ay == 6) || (ax == 6 && ay == size - 7) || (ax == size - 7 && ay == 6)) continue
                for (dy in -2..2) {
                    for (dx in -2..2) {
                        val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                        setModule(ax + dx, ay + dy, dist != 1, true)
                    }
                }
            }
        }

        // Dark module
        setModule(8, size - 8, true, true)

        // Reserve format info areas
        for (i in 0..8) {
            if (!reserved[8 * size + i]) reserved[8 * size + i] = true
            if (!reserved[i * size + 8]) reserved[i * size + 8] = true
        }
        for (i in 0..7) {
            reserved[(size - 1 - i) * size + 8] = true
            reserved[8 * size + (size - 1 - i)] = true
        }

        // Place data bits in zig-zag columns
        val totalBits = finalBytes.size * 8
        var bitIndex = 0
        var upward = true
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right = 5
            for (step in 0 until size) {
                val y = if (upward) size - 1 - step else step
                for (dx in 0..1) {
                    val x = right - dx
                    if (reserved[y * size + x]) continue
                    val dark = if (bitIndex < totalBits) {
                        val byteVal = finalBytes[bitIndex ushr 3]
                        ((byteVal ushr (7 - (bitIndex and 7))) and 1) == 1
                    } else {
                        false
                    }
                    // Apply mask 0: (x + y) % 2 == 0
                    val masked = if ((x + y) % 2 == 0) !dark else dark
                    modules[y * size + x] = masked
                    bitIndex++
                }
            }
            upward = !upward
            right -= 2
        }

        // Format info for ECC level L (01) + mask 0 (000) -> 0x77C4 (already XOR'd with 0x5412)
        val formatBits = 0x77C4
        for (i in 0..5) setModule(8, i, ((formatBits ushr i) and 1) == 1, true)
        setModule(8, 7, ((formatBits ushr 6) and 1) == 1, true)
        setModule(8, 8, ((formatBits ushr 7) and 1) == 1, true)
        setModule(7, 8, ((formatBits ushr 8) and 1) == 1, true)
        for (i in 9..14) setModule(14 - i, 8, ((formatBits ushr i) and 1) == 1, true)

        for (i in 0..7) setModule(size - 1 - i, 8, ((formatBits ushr i) and 1) == 1, true)
        for (i in 8..14) setModule(8, size - 15 + i, ((formatBits ushr i) and 1) == 1, true)
        setModule(8, size - 8, true, true)

        return QrMatrix(size = size, modules = modules)
    }
}
