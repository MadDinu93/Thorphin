package com.github.damontecres.wholphin.ui.playback

import com.github.damontecres.wholphin.data.model.TrackIndex
import com.github.damontecres.wholphin.test.TestTracks
import org.jellyfin.sdk.model.api.MediaStream
import org.jellyfin.sdk.model.api.MediaStreamType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.UUID

class VersionFailoverTest {
    private val itemId = UUID.randomUUID()
    private val failover = VersionFailover()

    private val versions = listOf("a", "b", "c").map { source().copy(id = it) }

    @Test
    fun triesEveryVersionOnceStartingAfterTheFailedOne() {
        assertEquals("c", failover.next(itemId, "b", versions)?.id)
        assertEquals("a", failover.next(itemId, "c", versions)?.id)
        assertNull(failover.next(itemId, "a", versions))
    }

    @Test
    fun hasNothingElseForASingleVersion() {
        assertNull(failover.next(itemId, "a", versions.take(1)))
        assertNull(failover.next(itemId, null, emptyList()))
    }

    @Test
    fun startsOverForAnotherItemOrWhenAskedTo() {
        failover.next(itemId, "a", versions)
        assertEquals("a", failover.next(UUID.randomUUID(), "c", versions)?.id)
        failover.reset()
        assertEquals("b", failover.next(itemId, "a", versions)?.id)
    }

    @Test
    fun findsTheSameTrackWhenThePlayedVersionNumbersThemDifferently() {
        val listed = source().copy(mediaStreams = listOf(subtitle(1, "eng"), subtitle(2, "ron"), subtitle(3, "ron")))
        val played = source().copy(mediaStreams = listOf(subtitle(1, "ukr"), subtitle(2, "eng"), subtitle(3, "ron"), subtitle(4, "ron")))
        assertEquals(2, sameTrack(listed, played, 1, MediaStreamType.SUBTITLE))
        assertEquals(3, sameTrack(listed, played, 2, MediaStreamType.SUBTITLE))
        assertEquals(3, sameTrack(listed, played, 3, MediaStreamType.SUBTITLE))
        assertNull(sameTrack(listed, played.copy(mediaStreams = listOf(subtitle(1, "ukr"))), 1, MediaStreamType.SUBTITLE))
        assertEquals(TrackIndex.DISABLED, sameTrack(listed, played, TrackIndex.DISABLED, MediaStreamType.SUBTITLE))
    }

    private fun source() =
        TestTracks
            .Builder()
            .addVideo()
            .addAudio()
            .addSubtitle()
            .buildMediaSourceInfo()

    private fun subtitle(
        index: Int,
        language: String,
    ): MediaStream =
        source()
            .mediaStreams!!
            .first { it.type == MediaStreamType.SUBTITLE }
            .copy(index = index, language = language)
}
