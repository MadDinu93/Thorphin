package com.github.damontecres.wholphin.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.ByteBuffer

class DolbyVisionBaseLayerFilterTest {
    @Test
    fun keepsOnlyTheBaseLayerOfADualLayerAccessUnit() {
        assertEquals((VPS + PICTURE).toList(), filter(VPS + PICTURE + ENHANCEMENT_LAYER + RPU))
    }

    @Test
    fun leavesASingleLayerAccessUnitAlone() {
        val accessUnit = VPS + PICTURE + RPU
        assertEquals(accessUnit.toList(), filter(accessUnit))
    }

    @Test
    fun leavesDataWithoutStartCodesAlone() {
        val data = byteArrayOf(0, 0, 0, 9, 0x7E, 1, 2, 3, 4, 5)
        assertEquals(data.toList(), filter(data))
    }

    private fun filter(accessUnit: ByteArray): List<Byte> {
        val surroundings = byteArrayOf(0x7A, 0x7B)
        val buffer = ByteBuffer.allocateDirect(accessUnit.size + 2 * surroundings.size)
        buffer.put(surroundings).put(accessUnit).put(surroundings)
        val size = DolbyVisionBaseLayerFilter().filter(buffer, surroundings.size, accessUnit.size)
        assertEquals(buffer.capacity(), buffer.position())
        assertEquals(surroundings.toList(), List(2) { buffer.get(it) })
        assertEquals(surroundings.toList(), List(2) { buffer.get(surroundings.size + accessUnit.size + it) })
        return List(size) { buffer.get(surroundings.size + it) }
    }

    companion object {
        private fun nal(
            type: Int,
            vararg payload: Byte,
        ) = byteArrayOf(0, 0, 0, 1, (type shl 1).toByte(), 1) + payload

        private val VPS = nal(32, 12, 1)
        private val PICTURE = nal(1, 17, 34, 51)
        private val ENHANCEMENT_LAYER = nal(63, 14, 14, 14, 14)
        private val RPU = nal(62, 25, 8, 9)
    }
}
