package com.github.damontecres.wholphin.util

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The start of the RPUs dovi_tool uses in its own tests, without the NAL unit header
 */
internal object RpuSamples {
    val PROFILE_4 = byteArrayOf(0x19, 0x08, 0x09, 0x08, 0x40, 0x61, 0x36, 0x70, 0xAE.toByte(), 0x70)
    val PROFILE_5 = byteArrayOf(0x19, 0x08, 0x09, 0x00, 0x40, 0x61, 0xB6.toByte(), 0x50, 0x6F, 0x00)
    val PROFILE_7_FEL = byteArrayOf(0x19, 0x08, 0x09, 0x08, 0x40, 0x61, 0x36, 0x50, 0xAE.toByte(), 0x20)
    val PROFILE_7_MEL = byteArrayOf(0x19, 0x08, 0x09, 0x08, 0x40, 0x61, 0x36, 0x50, 0xAF.toByte(), 0x00)
    val PROFILE_8 = byteArrayOf(0x19, 0x08, 0x09, 0x08, 0x40, 0x61, 0x36, 0x50, 0x6F, 0x00)
    val PROFILE_8_FROM_FEL = byteArrayOf(0x19, 0x08, 0x09, 0x08, 0x40, 0x61, 0x36, 0x50, 0x6E, 0x20)
}

class DolbyVisionRpuHeaderTest {
    @Test
    fun readsTheProfile() {
        assertEquals(4, profileOf(RpuSamples.PROFILE_4))
        assertEquals(5, profileOf(RpuSamples.PROFILE_5))
        assertEquals(7, profileOf(RpuSamples.PROFILE_7_FEL))
        assertEquals(7, profileOf(RpuSamples.PROFILE_7_MEL))
        assertEquals(8, profileOf(RpuSamples.PROFILE_8))
        assertEquals(8, profileOf(RpuSamples.PROFILE_8_FROM_FEL))
    }

    @Test
    fun hasNoProfileForACutOffOrUnknownRpu() {
        for (length in 0..8) {
            assertEquals(0, DolbyVisionRpuHeader.profileOf(RpuSamples.PROFILE_7_FEL, 0, length))
        }
        assertEquals(0, profileOf(ByteArray(32)))
        assertEquals(0, profileOf(ByteArray(32) { 0xFF.toByte() }))
        assertEquals(0, profileOf(byteArrayOf(0x19) + ByteArray(32)))
    }

    private fun profileOf(rpu: ByteArray) = DolbyVisionRpuHeader.profileOf(rpu, 0, rpu.size)
}
