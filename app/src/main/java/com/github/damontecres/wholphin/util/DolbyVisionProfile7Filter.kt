@file:OptIn(markerClass = [UnstableApi::class])

package com.github.damontecres.wholphin.util

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import com.suyashbelekar.exoplayerhdrutils.libdovi.LibDovi
import timber.log.Timber
import java.nio.Buffer
import java.nio.ByteBuffer

/**
 * Rewrites the Dolby Vision RPU of one access unit, in place. The production implementation is
 * libdovi, as packaged by ExoplayerHdrUtils; tests substitute their own.
 *
 * It takes a direct buffer whose access unit starts at index 0 and is `size` bytes long. That is the
 * shape the native code reads: it takes the buffer's address and capacity, not its position and limit.
 */
fun interface RpuRewriter {
    /**
     * Rewrites the profile 7 RPU in the access unit into its profile 8.1 form and returns the new
     * size of the access unit. The bytes after the RPU move to stay contiguous, so the buffer's
     * capacity must leave room past [size] for an RPU which comes out longer than it went in.
     */
    fun convertToProfile8(
        frame: ByteBuffer,
        size: Int,
    ): Int
}

/** [RpuRewriter] on libdovi. Constructing it loads the native library, which throws a [LinkageError] on an ABI it does not ship for. */
class LibDoviRpuRewriter : RpuRewriter {
    private val libDovi = LibDovi()

    override fun convertToProfile8(
        frame: ByteBuffer,
        size: Int,
    ): Int = libDovi.processHevcFrame(frame, size, DOVI_TRANSFORM_CONVERT_TO_PROFILE_8, false)

    private companion object {
        /** `doviTransform` value of `LibDovi.processHevcFrame` for the profile 7 → 8.1 rewrite. */
        const val DOVI_TRANSFORM_CONVERT_TO_PROFILE_8 = 1
    }
}

/**
 * Converts Dolby Vision profile 7 access units to profile 8.1 on their way into the decoder.
 *
 * Profile 7 carries its RPU in NAL unit type 62 and its enhancement layer in type 63, after the
 * picture's own NAL units. The conversion drops every type 63 unit and has libdovi rewrite the RPU
 * into the profile 8.1 form, which is what a profile 8 decoder switches the display into Dolby
 * Vision for. The enhancement layer goes because profile 8.1 is single layer by definition: a
 * decoder handed a dual layer stream under that name keeps it out of the Dolby Vision pipeline and
 * shows the HDR10 base layer, which is the very symptom this filter exists to fix.
 *
 * Every access unit is judged on its own, since the decoder and this filter can live on into the next
 * video: libdovi would turn the RPU of a profile 5 stream into profile 8.1 as well, which gives a
 * picture with completely wrong colors. One without an RPU, or whose RPU is not profile 7, is left
 * exactly as it came, and so is one libdovi refuses. The rewrite happens in a scratch buffer
 * and is copied back only once it has succeeded and fits, so a refused access unit reaches the
 * decoder untouched rather than half rewritten.
 *
 * The codec string of the track has to say profile 8 for the decoder to be chosen at all; that is
 * [DolbyVisionProfile7ExtractorsFactory]'s job. An instance belongs to one video renderer and is
 * called from its playback thread only.
 */
class DolbyVisionProfile7Filter(
    private val newRewriter: () -> RpuRewriter = { LibDoviRpuRewriter() },
) : BitstreamFilter {
    private var rewriter: RpuRewriter? = null
    private var rewriterUnavailable = false

    /** The access unit as it arrived, for scanning: a heap array is much faster to walk than absolute gets on a direct buffer. */
    private var staging = ByteArray(0)

    /** The access unit without its enhancement layer, where libdovi rewrites the RPU. Direct, because the native code needs its address. */
    private var scratch: ByteBuffer? = null

    private var timedCount = 0
    private var timedNanos = 0L
    private var timedMaxNanos = 0L
    private var timedBytes = 0L

    private var convertedCount = 0
    private var passedThroughCount = 0
    private var refusedCount = 0

    override fun filter(
        data: ByteBuffer,
        offset: Int,
        size: Int,
    ): Int {
        val started = System.nanoTime()
        try {
            return convert(data, offset, size)
        } finally {
            recordTiming(System.nanoTime() - started, size)
        }
    }

    private fun convert(
        data: ByteBuffer,
        offset: Int,
        size: Int,
    ): Int {
        if (!HevcNalUnits.startsWithStartCode(data, offset, size)) {
            return size
        }
        val rewriter = rewriter() ?: return size

        val staging = staging(size)
        HevcNalUnits.window(data, offset, size).get(staging, 0, size)

        // One walk over the access unit both drops the enhancement layer and checks the RPU:
        // on a 32-bit TV every extra pass over a multi megabyte UHD frame shows up as stutter
        val scratch = scratch(size + RPU_GROWTH_HEADROOM_BYTES)
        val kept = copyWithoutEnhancementLayer(staging, size, scratch)
        if (kept < 0) {
            passedThroughCount++
            return size
        }
        val converted =
            try {
                rewriter.convertToProfile8(scratch, kept)
            } catch (e: RuntimeException) {
                refuse("the RPU rewrite threw", e)
                return size
            }
        if (converted <= 0 || converted > size) {
            refuse("the RPU rewrite returned $converted bytes for a $size byte access unit", null)
            return size
        }

        HevcNalUnits.window(data, offset, converted).put(HevcNalUnits.window(scratch, 0, converted))
        convertedCount++
        return converted
    }

    private fun recordTiming(
        nanos: Long,
        size: Int,
    ) {
        timedCount++
        timedNanos += nanos
        timedBytes += size
        if (nanos > timedMaxNanos) {
            timedMaxNanos = nanos
        }
        if (timedCount == TIMING_LOG_INTERVAL) {
            Timber.i(
                "Profile 7 filter: %d access units, avg %d us, max %d us, avg %d KB",
                timedCount,
                timedNanos / timedCount / 1000,
                timedMaxNanos / 1000,
                timedBytes / timedCount / 1024,
            )
            timedCount = 0
            timedNanos = 0
            timedMaxNanos = 0
            timedBytes = 0
        }
    }

    private fun rewriter(): RpuRewriter? {
        if (rewriterUnavailable) {
            return null
        }
        return rewriter ?: try {
            newRewriter().also { rewriter = it }
        } catch (e: LinkageError) {
            // No libdovi for this ABI. Playback goes on exactly as it did without the filter.
            Timber.w(e, "libdovi is not available on this device, Dolby Vision profile 7 is left as it is")
            rewriterUnavailable = true
            null
        }
    }

    private fun refuse(
        reason: String,
        e: Throwable?,
    ) {
        if (refusedCount == 0) {
            Timber.w(e, "Leaving a Dolby Vision profile 7 access unit as it is: %s", reason)
        }
        refusedCount++
    }

    private fun staging(size: Int): ByteArray {
        if (staging.size < size) {
            staging = ByteArray(maxOf(size, INITIAL_CAPACITY_BYTES))
        }
        return staging
    }

    private fun scratch(capacity: Int): ByteBuffer {
        val current = scratch
        val buffer =
            if (current == null || current.capacity() < capacity) {
                ByteBuffer.allocateDirect(maxOf(capacity, INITIAL_CAPACITY_BYTES)).also { scratch = it }
            } else {
                current
            }
        (buffer as Buffer).clear()
        return buffer
    }

    override fun toString(): String =
        "Dolby Vision profile 7 → 8.1 ($convertedCount access units converted, " +
            "$passedThroughCount passed through, $refusedCount refused)"

    private companion object {
        const val DOLBY_VISION_PROFILE_7 = 7

        /** Big enough for a UHD access unit without regrowing on every early frame. */
        const val INITIAL_CAPACITY_BYTES = 512 * 1024

        /**
         * Room past the access unit for an RPU which comes out of the rewrite longer than it went
         * in. Dropping the enhancement layer usually frees far more, but a profile 7 stream whose
         * enhancement layer the extractor never delivered has none to free.
         */
        const val RPU_GROWTH_HEADROOM_BYTES = 4 * 1024

        /** About ten seconds of 24 fps video between timing log lines. */
        const val TIMING_LOG_INTERVAL = 240

        /**
         * Copies the Annex B access unit in `[0, length)` of [source] into [target] from index 0,
         * leaving out every enhancement layer NAL unit, and returns the number of bytes copied, or
         * -1 when the access unit carries no profile 7 RPU and so has nothing to convert.
         */
        fun copyWithoutEnhancementLayer(
            source: ByteArray,
            length: Int,
            target: ByteBuffer,
        ): Int {
            var written = 0
            var rpuFound = false
            HevcNalUnits.forEach(source, length) { type, start, header, end ->
                if (type == HevcNalUnits.TYPE_RPU) {
                    val profile = DolbyVisionRpuHeader.profileOf(source, header + HevcNalUnits.HEADER_LENGTH, end)
                    if (profile != DOLBY_VISION_PROFILE_7) {
                        return -1
                    }
                    rpuFound = true
                }
                if (type != HevcNalUnits.TYPE_ENHANCEMENT_LAYER) {
                    target.put(source, start, end - start)
                    written += end - start
                }
            }
            return if (rpuFound) written else -1
        }
    }
}
