package com.github.damontecres.wholphin.util

import java.nio.ByteBuffer

/**
 * Reduces a dual layer Dolby Vision access unit to its HDR10 base layer, for a stream that ended up on a regular HEVC
 * decoder.
 *
 * Such a decoder should skip the enhancement layer by itself, but some do not and show a black or corrupted picture.
 * Single layer streams have no enhancement layer and pass through as they are.
 */
class DolbyVisionBaseLayerFilter : BitstreamFilter {
    private var staging = ByteArray(0)

    override fun filter(
        data: ByteBuffer,
        offset: Int,
        size: Int,
    ): Int {
        if (!HevcNalUnits.startsWithStartCode(data, offset, size)) {
            return size
        }
        if (staging.size < size) {
            staging = ByteArray(maxOf(size, INITIAL_CAPACITY_BYTES))
        }
        val staging = staging
        HevcNalUnits.window(data, offset, size).get(staging, 0, size)

        var hasEnhancementLayer = false
        HevcNalUnits.forEach(staging, size) { type, _, _, _ ->
            if (type == HevcNalUnits.TYPE_ENHANCEMENT_LAYER) hasEnhancementLayer = true
        }
        if (!hasEnhancementLayer) {
            return size
        }

        val target = HevcNalUnits.window(data, offset, size)
        var written = 0
        HevcNalUnits.forEach(staging, size) { type, start, _, end ->
            if (type != HevcNalUnits.TYPE_ENHANCEMENT_LAYER && type != HevcNalUnits.TYPE_RPU) {
                target.put(staging, start, end - start)
                written += end - start
            }
        }
        return written
    }

    private companion object {
        /** Big enough for a UHD access unit without regrowing on every early frame. */
        const val INITIAL_CAPACITY_BYTES = 512 * 1024
    }
}
