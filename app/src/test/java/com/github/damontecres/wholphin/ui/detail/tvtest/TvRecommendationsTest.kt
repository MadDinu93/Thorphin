package com.github.damontecres.wholphin.ui.detail.tvtest

import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.PlayerBackend
import com.github.damontecres.wholphin.preferences.updateExperimentalPreferences
import com.github.damontecres.wholphin.preferences.updatePlaybackOverrides
import com.github.damontecres.wholphin.preferences.updatePlaybackPreferences
import com.github.damontecres.wholphin.util.Profile7Support
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TvRecommendationsTest {
    private val everything =
        TvReport(
            is4k = true,
            hasFilmRefreshRate = true,
            hdr10 = true,
            hdr10Plus = true,
            dolbyVision = true,
            dolbyVisionProfiles = listOf(5, 8),
            profile7Support = Profile7Support.CONVERTIBLE,
            av1 = true,
            dolbyDigital = true,
            dolbyDigitalPlus = true,
            dolbyAtmos = true,
            dolbyTrueHd = true,
            dts = true,
            dtsHd = true,
            dtsX = true,
        )
    private val nothing =
        TvReport(
            is4k = false,
            hasFilmRefreshRate = false,
            hdr10 = false,
            hdr10Plus = false,
            dolbyVision = false,
            dolbyVisionProfiles = emptyList(),
            profile7Support = Profile7Support.NO_DOLBY_VISION,
            av1 = false,
            dolbyDigital = false,
            dolbyDigitalPlus = false,
            dolbyAtmos = false,
            dolbyTrueHd = false,
            dts = false,
            dtsHd = false,
            dtsX = false,
        )

    private val badPrefs =
        AppPreferences
            .getDefaultInstance()
            .updatePlaybackPreferences {
                playerBackend = PlayerBackend.MPV
                refreshRateSwitching = false
            }.updatePlaybackOverrides {
                maxResolution = 1080
                downmixStereo = true
                ac3Supported = false
            }.updateExperimentalPreferences { convertDolbyVisionProfile7 = false }

    @Test
    fun namesTheProfilesByTheirNumbers() {
        // The decoders of a Philips TA5: dvhe.stn, dvhe.dtr, dvhe.st, dvav.se and dvav1.10, each also as a secure one
        assertEquals(listOf(4, 5, 8, 9, 10), dolbyVisionProfiles(listOf(32, 32, 16, 16, 256, 256, 512, 512, 1024, 1024)))
        assertEquals(listOf(7), dolbyVisionProfiles(listOf(0x80)))
    }

    @Test
    fun recommendsWhatTheTvSupports() {
        assertEquals(6, recommendationsFor(everything, badPrefs).size)
    }

    @Test
    fun recommendsNothingTheTvDoesNotSupport() {
        assertTrue(recommendationsFor(nothing, badPrefs).isEmpty())
    }

    @Test
    fun hasNothingLeftAfterApplyingAll() {
        val applied = recommendationsFor(everything, badPrefs).fold(badPrefs) { prefs, it -> it.apply(prefs) }
        assertEquals(emptyList<Int>(), recommendationsFor(everything, applied).map { it.title })
    }

    @Test
    fun keepsPreferMpvSinceItPlaysHdrWithExoPlayer() {
        val prefs = badPrefs.updatePlaybackPreferences { playerBackend = PlayerBackend.PREFER_MPV }
        assertTrue(R.string.tv_test_use_exoplayer !in recommendationsFor(everything, prefs).map { it.title })
    }

    @Test
    fun doesNotRecommendAConversionTheTvDoesNotNeed() {
        for (support in listOf(Profile7Support.NATIVE, Profile7Support.UNCONFIRMED)) {
            val titles = recommendationsFor(everything.copy(profile7Support = support), badPrefs).map { it.title }
            assertTrue(R.string.tv_test_convert_profile_7 !in titles)
        }
    }
}
