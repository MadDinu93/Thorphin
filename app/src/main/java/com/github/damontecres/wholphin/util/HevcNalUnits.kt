package com.github.damontecres.wholphin.util

import java.nio.Buffer
import java.nio.ByteBuffer

/**
 * Walking the NAL units of an Annex B HEVC access unit, shared by the Dolby Vision filters
 */
internal object HevcNalUnits {
    /** HEVC NAL unit type carrying the Dolby Vision RPU. */
    const val TYPE_RPU = 62

    /** HEVC NAL unit type carrying the Dolby Vision enhancement layer picture. */
    const val TYPE_ENHANCEMENT_LAYER = 63

    /** Length of the header in front of the payload of every NAL unit, H.265 section 7.3.1.2. */
    const val HEADER_LENGTH = 2

    fun startsWithStartCode(
        data: ByteBuffer,
        offset: Int,
        size: Int,
    ): Boolean {
        if (size < 4) {
            return false
        }
        return data.get(offset) == 0.toByte() &&
            data.get(offset + 1) == 0.toByte() &&
            (
                data.get(offset + 2) == 1.toByte() ||
                    (data.get(offset + 2) == 0.toByte() && data.get(offset + 3) == 1.toByte())
            )
    }

    /**
     * Calls [action] for every NAL unit of the access unit in `[0, length)` of [data], which starts with a start
     * code. `start` is the index of its start code, `header` of its header and `end` is where the next one starts. A
     * start code with nothing behind it is reported with type -1.
     */
    inline fun forEach(
        data: ByteArray,
        length: Int,
        action: (type: Int, start: Int, header: Int, end: Int) -> Unit,
    ) {
        var start = 0
        while (start < length) {
            val header = start + startCodeLength(data, start)
            if (header >= length) {
                action(-1, start, length, length)
                return
            }
            val end = nextStartCode(data, header, length)
            action(typeOf(data[header]), start, header, end)
            start = end
        }
    }

    /**
     * A view of `[offset, offset + length)` of [data] with a position and limit of its own, so
     * that bulk copies leave the buffer's untouched. The position and limit calls go through
     * [Buffer]: the [ByteBuffer] overrides which return a ByteBuffer are API 34, and `minSdk` is lower.
     */
    fun window(
        data: ByteBuffer,
        offset: Int,
        length: Int,
    ): ByteBuffer {
        val view = data.duplicate()
        val buffer: Buffer = view
        buffer.clear()
        buffer.position(offset)
        buffer.limit(offset + length)
        return view
    }

    /** nal_unit_type is the 6 bits after forbidden_zero_bit, H.265 section 7.3.1.2. */
    fun typeOf(header: Byte): Int = (header.toInt() shr 1) and 0x3F

    /** Length of the start code at [at], which the caller knows is one: 3 or 4 bytes. */
    fun startCodeLength(
        data: ByteArray,
        at: Int,
    ): Int = if (data[at + 2] == 1.toByte()) 3 else 4

    /**
     * Index of the next Annex B start code at or after [from], or [limit] if there is none. A
     * fourth leading zero byte counts as part of the start code, which is the form media3's
     * extractors emit; three byte codes are walked all the same.
     */
    fun nextStartCode(
        data: ByteArray,
        from: Int,
        limit: Int,
    ): Int {
        // Looks at every third byte: a byte above 1 cannot be part of a start code, so the
        // two positions before it are skipped too
        var i = from
        while (i + 2 < limit) {
            val third = data[i + 2].toInt() and 0xFF
            if (third > 1) {
                i += 3
            } else if (third == 1) {
                if (data[i] == 0.toByte() && data[i + 1] == 0.toByte()) {
                    return if (i > from && data[i - 1] == 0.toByte()) i - 1 else i
                }
                i += 3
            } else {
                i++
            }
        }
        return limit
    }
}
