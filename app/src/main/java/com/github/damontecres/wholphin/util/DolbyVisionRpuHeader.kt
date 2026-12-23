package com.github.damontecres.wholphin.util

/**
 * Reads the Dolby Vision profile out of the header of an RPU.
 *
 * Only the first bytes are looked at, so it is cheap enough to run on every access unit. libdovi can tell the profile
 * too, but it parses the whole RPU for it, and the packaged version never returns for an RPU it cannot parse.
 */
internal object DolbyVisionRpuHeader {
    /**
     * The profile (4, 5, 7 or 8) of the RPU in `[from, to)` of [data], or 0 when it is not one of them. [from] is the
     * index right after the NAL unit header.
     */
    fun profileOf(
        data: ByteArray,
        from: Int,
        to: Int,
    ): Int {
        if (from >= to || data[from] != RPU_NAL_PREFIX) {
            return 0
        }
        val bits = BitReader(data, from + 1, to)
        if (bits.read(6) != RPU_TYPE) {
            return 0
        }
        val format = bits.read(11)
        val vdrRpuProfile = bits.read(4)
        bits.read(4) // vdr_rpu_level
        val hasSequenceInfo = bits.read(1) == 1
        if (!hasSequenceInfo) {
            return 0
        }
        bits.read(1) // chroma_resampling_explicit_filter_flag
        if (bits.read(2) == 0) {
            bits.readUnsignedExpGolomb() // coefficient_log2_denom
        }
        bits.read(2) // vdr_rpu_normalized_idc
        val fullRange = bits.read(1) == 1
        var vdrBitDepthMinus8 = 0
        var resampledEnhancementLayer = false
        var residualDisabled = false
        if (format and 0x700 == 0) {
            bits.readUnsignedExpGolomb() // bl_bit_depth_minus8
            bits.readUnsignedExpGolomb() // el_bit_depth_minus8
            vdrBitDepthMinus8 = bits.readUnsignedExpGolomb()
            bits.read(1) // spatial_resampling_filter_flag
            bits.read(3)
            resampledEnhancementLayer = bits.read(1) == 1
            residualDisabled = bits.read(1) == 1
        }
        return when {
            bits.exhausted -> 0
            vdrRpuProfile == 0 -> if (fullRange) 5 else 0
            vdrRpuProfile != 1 -> 0
            !resampledEnhancementLayer || residualDisabled -> 8
            vdrBitDepthMinus8 == 4 -> 7
            else -> 4
        }
    }

    private const val RPU_NAL_PREFIX: Byte = 0x19
    private const val RPU_TYPE = 2

    /** Reads bits, skipping the emulation prevention byte of every `00 00 03` */
    private class BitReader(
        private val data: ByteArray,
        private var index: Int,
        private val limit: Int,
    ) {
        private var bit = 0
        private var zeros = 0

        var exhausted = false
            private set

        fun read(count: Int): Int {
            var value = 0
            repeat(count) { value = (value shl 1) or readBit() }
            return value
        }

        fun readUnsignedExpGolomb(): Int {
            var leadingZeros = 0
            while (!exhausted && leadingZeros < 31 && readBit() == 0) {
                leadingZeros++
            }
            return (1 shl leadingZeros) - 1 + read(leadingZeros)
        }

        private fun readBit(): Int {
            if (bit == 0 && zeros >= 2 && index < limit && data[index] == 3.toByte()) {
                index++
                zeros = 0
            }
            if (index >= limit) {
                exhausted = true
                return 0
            }
            val value = (data[index].toInt() shr (7 - bit)) and 1
            if (++bit == 8) {
                zeros = if (data[index] == 0.toByte()) zeros + 1 else 0
                bit = 0
                index++
            }
            return value
        }
    }
}
