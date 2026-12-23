package com.github.damontecres.wholphin.ui.detail.tvtest

import android.content.Context
import android.hardware.display.DisplayManager
import android.media.AudioFormat
import android.media.MediaCodecList
import android.media.MediaFormat
import android.view.Display
import androidx.annotation.OptIn
import androidx.annotation.StringRes
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.AudioCapabilities
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.ExperimentalPreference
import com.github.damontecres.wholphin.preferences.MaxResolution
import com.github.damontecres.wholphin.preferences.PlayerBackend
import com.github.damontecres.wholphin.preferences.enabled
import com.github.damontecres.wholphin.preferences.updateExperimentalPreferences
import com.github.damontecres.wholphin.preferences.updatePlaybackOverrides
import com.github.damontecres.wholphin.preferences.updatePlaybackPreferences
import com.github.damontecres.wholphin.util.Profile7Support
import com.github.damontecres.wholphin.util.displayHdrTypes
import com.github.damontecres.wholphin.util.profile.MediaCodecCapabilitiesTest

/**
 * What this TV, or the TV or sound system connected to this box, can do
 */
data class TvReport(
    val is4k: Boolean,
    /** Whether it can show the 24 frames per second of films without repeating some of them longer than others */
    val hasFilmRefreshRate: Boolean,
    val hdr10: Boolean,
    val hdr10Plus: Boolean,
    val dolbyVision: Boolean,
    /** The profile numbers its decoders list, empty without Dolby Vision */
    val dolbyVisionProfiles: List<Int>,
    val profile7Support: Profile7Support,
    val av1: Boolean,
    val dolbyDigital: Boolean,
    val dolbyDigitalPlus: Boolean,
    val dolbyAtmos: Boolean,
    val dolbyTrueHd: Boolean,
    val dts: Boolean,
    val dtsHd: Boolean,
    /** DTS:X profile 2, the sound streaming apps use for IMAX Enhanced. Says nothing about a certified picture mode. */
    val dtsX: Boolean,
) {
    val surround: Boolean get() = dolbyDigital || dolbyDigitalPlus || dts
}

/**
 * A setting which would suit the TV better
 */
data class TvRecommendation(
    @param:StringRes val title: Int,
    @param:StringRes val reason: Int,
    val apply: (AppPreferences) -> AppPreferences,
)

/**
 * The settings to change for this TV, empty when they are all fine
 */
fun recommendationsFor(
    report: TvReport,
    prefs: AppPreferences,
): List<TvRecommendation> =
    buildList {
        val playback = prefs.playbackPreferences
        val overrides = playback.overrides
        // "Prefer MPV" already plays HDR with ExoPlayer
        if (report.dolbyVision && playback.playerBackend in setOf(PlayerBackend.MPV, PlayerBackend.EXTERNAL_PLAYER)) {
            add(
                TvRecommendation(R.string.tv_test_use_exoplayer, R.string.tv_test_use_exoplayer_reason) {
                    it.updatePlaybackPreferences { playerBackend = PlayerBackend.EXO_PLAYER }
                },
            )
        }
        if (report.profile7Support == Profile7Support.CONVERTIBLE &&
            !prefs.experimentalPreferences.enabled { convertDolbyVisionProfile7 }
        ) {
            add(
                TvRecommendation(R.string.tv_test_convert_profile_7, R.string.tv_test_convert_profile_7_reason) {
                    ExperimentalPreference.ConvertDolbyVisionProfile7.setter(it.updateExperimentalPreferences { enabled = true }, true)
                },
            )
        }
        if (report.hasFilmRefreshRate && !playback.refreshRateSwitching) {
            add(
                TvRecommendation(R.string.tv_test_refresh_rate, R.string.tv_test_refresh_rate_reason) {
                    it.updatePlaybackPreferences { refreshRateSwitching = true }
                },
            )
        }
        if (report.is4k && MaxResolution.fromValue(overrides.maxResolution) != MaxResolution.NO_LIMIT) {
            add(
                TvRecommendation(R.string.tv_test_resolution, R.string.tv_test_resolution_reason) {
                    it.updatePlaybackOverrides { maxResolution = MaxResolution.NO_LIMIT.value }
                },
            )
        }
        if (report.surround && overrides.downmixStereo) {
            add(
                TvRecommendation(R.string.tv_test_surround, R.string.tv_test_surround_reason) {
                    it.updatePlaybackOverrides { downmixStereo = false }
                },
            )
        }
        if (report.dolbyDigital && !overrides.ac3Supported) {
            add(
                TvRecommendation(R.string.tv_test_dolby_digital, R.string.tv_test_dolby_digital_reason) {
                    it.updatePlaybackOverrides { ac3Supported = true }
                },
            )
        }
    }

/**
 * The numbers people know the profiles by. Android has one bit for each, in the order of the numbers: 0x20
 * (`DolbyVisionProfileDvheStn`) is profile 5 and 0x100 (`DolbyVisionProfileDvheSt`) is profile 8.
 */
internal fun dolbyVisionProfiles(constants: Collection<Int>): List<Int> =
    constants
        .filter { it > 0 }
        .map { it.countTrailingZeroBits() }
        .distinct()
        .sorted()

private fun decoderDolbyVisionProfiles(): List<Int> =
    MediaCodecList(MediaCodecList.REGULAR_CODECS)
        .codecInfos
        .filter { info ->
            !info.isEncoder && info.supportedTypes.any { it.equals(MediaFormat.MIMETYPE_VIDEO_DOLBY_VISION, ignoreCase = true) }
        }.flatMap { info ->
            info.getCapabilitiesForType(MediaFormat.MIMETYPE_VIDEO_DOLBY_VISION).profileLevels.map { it.profile }
        }

private fun hasDecoder(mimeType: String): Boolean =
    MediaCodecList(MediaCodecList.REGULAR_CODECS)
        .codecInfos
        .any { info -> !info.isEncoder && info.supportedTypes.any { it.equals(mimeType, ignoreCase = true) } }

/**
 * Asks the display, the decoders and the sound output what they support. Nothing is played.
 */
@OptIn(UnstableApi::class)
fun createTvReport(
    context: Context,
    mediaTest: MediaCodecCapabilitiesTest,
    profile7Support: Profile7Support,
): TvReport {
    val display = context.getSystemService(DisplayManager::class.java)?.getDisplay(Display.DEFAULT_DISPLAY)
    val modes = display?.supportedModes.orEmpty()
    val hdrTypes = displayHdrTypes(context)
    val hevcSize = mediaTest.getMaxResolution(MediaFormat.MIMETYPE_VIDEO_HEVC)
    val audio = AudioCapabilities.getCapabilities(context, AudioAttributes.DEFAULT, null)
    val hdr10Plus = Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS in hdrTypes
    return TvReport(
        is4k = modes.any { it.physicalWidth >= 3840 } && hevcSize.width >= 3840,
        hasFilmRefreshRate = modes.any { it.refreshRate in 23.9f..24.1f } && modes.any { it.refreshRate > 49f },
        hdr10 = (hdr10Plus || Display.HdrCapabilities.HDR_TYPE_HDR10 in hdrTypes) && mediaTest.supportsHevcHDR10(),
        hdr10Plus = hdr10Plus && mediaTest.supportsHevcHDR10Plus(),
        dolbyVision = profile7Support != Profile7Support.NO_DOLBY_VISION,
        dolbyVisionProfiles =
            if (profile7Support == Profile7Support.NO_DOLBY_VISION) emptyList() else dolbyVisionProfiles(decoderDolbyVisionProfiles()),
        profile7Support = profile7Support,
        av1 = mediaTest.supportsAV1(),
        dolbyDigital = audio.supportsEncoding(C.ENCODING_AC3),
        dolbyDigitalPlus = audio.supportsEncoding(C.ENCODING_E_AC3),
        dolbyAtmos = audio.supportsEncoding(C.ENCODING_E_AC3_JOC),
        dolbyTrueHd = audio.supportsEncoding(C.ENCODING_DOLBY_TRUEHD),
        dts = audio.supportsEncoding(AudioFormat.ENCODING_DTS),
        dtsHd = audio.supportsEncoding(AudioFormat.ENCODING_DTS_HD),
        dtsX = audio.supportsEncoding(C.ENCODING_DTS_UHD_P2) || hasDecoder(MimeTypes.AUDIO_DTS_X),
    )
}
