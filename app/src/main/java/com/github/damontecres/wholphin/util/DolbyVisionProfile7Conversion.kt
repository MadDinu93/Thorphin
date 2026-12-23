package com.github.damontecres.wholphin.util

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import com.github.damontecres.wholphin.preferences.ExperimentalPreferences
import com.github.damontecres.wholphin.preferences.enabled
import com.github.damontecres.wholphin.util.profile.MediaCodecCapabilitiesTest

/**
 * The one place which decides whether Dolby Vision profile 7 is converted to profile 8.1 on this
 * device, and how a converted track is described.
 *
 * Profile 7 is HDR10 compatible HEVC plus two extra NAL unit types: 62 carries the RPU metadata and
 * 63 the enhancement layer. A decoder which only lists profile 8 takes such a stream but does not
 * switch the display into Dolby Vision for it, so the picture comes out as the HDR10 base layer.
 * Rewriting the RPU into its profile 8.1 form and dropping the enhancement layer produces the
 * single layer stream that decoder does switch for. Nothing is re-encoded.
 *
 * The conversion has two halves which have to agree:
 * - [DolbyVisionProfile7Filter] rewrites the access units on their way into the decoder;
 * - [DolbyVisionProfile7ExtractorsFactory] rewrites the codec string of the track, because
 *   media3 picks the decoder by `Format.codecs` and a decoder which does not list profile 7 would
 *   otherwise never be chosen for it.
 *
 * What happens on a device is decided by [handling], which also switches on direct play of profile 7 in
 * the device profile. A device that cannot show the converted stream as Dolby Vision gets a clean HDR10
 * picture instead: the track is still advertised as 8.1, which media3 plays on a regular HEVC decoder,
 * and [DolbyVisionBaseLayerFilter] removes the enhancement layer that some of those decoders choke on.
 */
object DolbyVisionProfile7Conversion {
    /**
     * What this device can do with profile 7
     *
     * @param displaySupportsDolbyVision media3 never picks a Dolby Vision decoder without it
     */
    fun support(
        mediaTest: MediaCodecCapabilitiesTest,
        displaySupportsDolbyVision: Boolean,
    ): Profile7Support =
        when {
            !displaySupportsDolbyVision || !mediaTest.supportsHevcDolbyVision() -> Profile7Support.NO_DOLBY_VISION
            mediaTest.supportsHevcDolbyVisionEL() -> Profile7Support.NATIVE
            mediaTest.supportsHevcDolbyVisionProfile8() -> Profile7Support.CONVERTIBLE
            else -> Profile7Support.UNCONFIRMED
        }

    /**
     * How profile 7 is played with the user's settings on a device with [support]
     */
    fun handling(
        experimental: ExperimentalPreferences,
        support: Profile7Support,
        supportsHdr10: Boolean,
    ): Profile7Handling {
        val baseLayer = if (supportsHdr10) Profile7Handling.BASE_LAYER else Profile7Handling.UNTOUCHED
        return when (support) {
            Profile7Support.NATIVE -> {
                Profile7Handling.UNTOUCHED
            }

            Profile7Support.CONVERTIBLE -> {
                if (experimental.enabled { convertDolbyVisionProfile7 }) {
                    Profile7Handling.CONVERT
                } else {
                    Profile7Handling.UNTOUCHED
                }
            }

            Profile7Support.UNCONFIRMED -> {
                if (experimental.enabled { forceConvertDolbyVisionProfile7 }) Profile7Handling.CONVERT else baseLayer
            }

            Profile7Support.NO_DOLBY_VISION -> {
                baseLayer
            }
        }
    }

    /** Whether [format] is a Dolby Vision profile 7 video track, in either sample entry form. */
    fun isProfile7(format: Format): Boolean {
        val codecs = format.codecs ?: return false
        return MimeTypes.VIDEO_DOLBY_VISION == format.sampleMimeType &&
            (codecs.startsWith(CODECS_PREFIX_DVHE_07) || codecs.startsWith(CODECS_PREFIX_DVH1_07))
    }

    /**
     * The [format] as the converted stream should be advertised: `dvhe.07.06` becomes
     * `dvhe.08.06`, the level and the sample entry prefix stay. Encrypted tracks are left as they
     * are: their samples reach the decoder through the secure path the filter does not touch, so
     * advertising them as converted would be a lie.
     */
    fun advertiseAsProfile8(format: Format): Format =
        if (isProfile7(format) && format.drmInitData == null) {
            format.buildUpon().setCodecs(toProfile8(format.codecs!!)).build()
        } else {
            format
        }

    /** `dvhe.07.06` → `dvhe.08.06`. The caller checks [isProfile7] first. */
    fun toProfile8(codecs: String): String = codecs.substring(0, 5) + "08" + codecs.substring(7)

    private const val CODECS_PREFIX_DVHE_07 = "dvhe.07"
    private const val CODECS_PREFIX_DVH1_07 = "dvh1.07"
}

/**
 * What a device can do with Dolby Vision profile 7
 */
enum class Profile7Support {
    /** The decoder lists profile 7, so there is nothing to convert */
    NATIVE,

    /** The decoder lists profile 8 but not 7, the case the conversion is made for */
    CONVERTIBLE,

    /**
     * There is a Dolby Vision decoder, but it lists neither 7 nor 8. Some MediaTek TV decoders only list profile 5
     * and still play profile 8, others show it as plain HDR or with wrong colors.
     */
    UNCONFIRMED,

    /** No Dolby Vision decoder, or a display without Dolby Vision */
    NO_DOLBY_VISION,
}

/**
 * How Dolby Vision profile 7 is played
 */
enum class Profile7Handling {
    /** Left to the device, or to the server when the device cannot play it */
    UNTOUCHED,

    /** Converted to profile 8.1 for the Dolby Vision decoder */
    CONVERT,

    /** Only the HDR10 base layer, on the regular HEVC decoder */
    BASE_LAYER,
}

/**
 * Whether the display accepts Dolby Vision, by the same rule media3 uses to pick a decoder
 */
fun displaySupportsDolbyVision(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
        return true
    }
    return displayHdrTypes(context).contains(Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION)
}

/**
 * The HDR formats the display accepts, as the `HDR_TYPE` constants of [Display.HdrCapabilities]
 */
fun displayHdrTypes(context: Context): List<Int> {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
        return emptyList()
    }
    val display = context.getSystemService(DisplayManager::class.java)?.getDisplay(Display.DEFAULT_DISPLAY)

    @Suppress("DEPRECATION")
    val hdrTypes = display?.takeIf { it.isHdr }?.hdrCapabilities?.supportedHdrTypes
    return hdrTypes?.toList().orEmpty()
}
