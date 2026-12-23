package com.github.damontecres.wholphin.services

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [30])
class TrailerUrlTest {
    @Test
    fun `A video link Remux wrapped in a YouTube link is taken out`() {
        assertEquals(
            "https://example.com/trailer/1.mp4",
            "https://www.youtube.com/watch?v=https%3A%2F%2Fexample.com%2Ftrailer%2F1.mp4".unwrapTrailerUrl(),
        )
        assertEquals("https://example.com/a.mp4", "https://www.youtube.com/watch?v=https://example.com/a.mp4".unwrapTrailerUrl())
    }

    @Test
    fun `Other links stay as they are`() {
        for (url in listOf("https://www.youtube.com/watch?v=abcdefghijk", "https://youtu.be/abcdefghijk", "https://example.com/a.mp4")) {
            assertEquals(url, url.unwrapTrailerUrl())
        }
    }

    @Test
    fun `Only links to a video are played`() {
        assertTrue("https://example.com/trailer/1".isVideoUrl())
        assertFalse("https://www.youtube.com/watch?v=abcdefghijk".isVideoUrl())
        assertFalse("https://youtu.be/abcdefghijk".isVideoUrl())
        assertFalse("https://example.com/theme.mp3".isVideoUrl())
        assertFalse("ftp://example.com/a.mp4".isVideoUrl())
        assertFalse("".isVideoUrl())
    }

    @Test
    fun `Theme music is recognised by its extension`() {
        assertTrue("https://example.com/theme.MP3?x=1".isAudioUrl())
        assertFalse("https://example.com/trailer.mp4".isAudioUrl())
    }
}
