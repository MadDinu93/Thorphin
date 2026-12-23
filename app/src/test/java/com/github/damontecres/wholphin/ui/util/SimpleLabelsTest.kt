package com.github.damontecres.wholphin.ui.util

import io.mockk.every
import io.mockk.mockk
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.MediaStream
import org.jellyfin.sdk.model.api.UserItemDataDto
import org.jellyfin.sdk.model.api.VideoRangeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SimpleLabelsTest {
    private fun video(
        w: Int,
        h: Int,
        range: VideoRangeType,
    ) = mockk<MediaStream> {
        every { width } returns w
        every { height } returns h
        every { videoRangeType } returns range
    }

    private fun audio(
        lang: String?,
        count: Int,
        name: String?,
    ) = mockk<MediaStream> {
        every { language } returns lang
        every { channels } returns count
        every { profile } returns null
        every { displayTitle } returns name
    }

    @Test
    fun pictureHasNoCodecsOrProfiles() {
        assertEquals("4K · Dolby Vision", simplePictureLabel(video(3840, 1600, VideoRangeType.DOVI_WITH_EL)))
        assertEquals("Full HD · HDR", simplePictureLabel(video(1920, 800, VideoRangeType.HDR10_PLUS)))
        assertEquals("HD", simplePictureLabel(video(1280, 720, VideoRangeType.SDR)))
        assertNull(simplePictureLabel(video(720, 576, VideoRangeType.SDR)))
        assertNull(simplePictureLabel(null as MediaStream?))
    }

    @Test
    fun soundSaysTheLanguageAndTheKind() {
        assertEquals("English · Dolby Atmos", simpleSoundLabel(audio("en", 8, "TrueHD Atmos 7.1"), "Surround"))
        assertEquals("English · Surround", simpleSoundLabel(audio("en", 6, null), "Surround"))
        assertEquals("English", simpleSoundLabel(audio("en", 2, null), "Surround"))
        assertNull(simpleSoundLabel(audio("und", 2, null), "Surround"))
    }

    private val today = LocalDate.of(2026, 12, 23)

    private fun item(
        released: LocalDate?,
        kind: BaseItemKind = BaseItemKind.MOVIE,
        watched: Boolean = false,
    ) = mockk<BaseItemDto> {
        every { type } returns kind
        every { premiereDate } returns released?.atStartOfDay()
        every { userData } returns
            mockk<UserItemDataDto> {
                every { played } returns watched
                every { playedPercentage } returns null
            }
    }

    @Test
    fun newIsReleasedInTheLastMonthAndNotWatched() {
        assertTrue(isNewRelease(item(today.minusDays(29)), today))
        assertTrue(isNewRelease(item(today), today))
        assertFalse(isNewRelease(item(today.minusDays(30)), today))
        assertFalse(isNewRelease(item(today.plusDays(1)), today))
        assertFalse(isNewRelease(item(null), today))
        assertFalse(isNewRelease(item(today, watched = true), today))
        assertFalse(isNewRelease(item(today, BaseItemKind.BOX_SET), today))
    }
}
