package com.github.damontecres.wholphin.ui.components

import io.mockk.every
import io.mockk.mockk
import org.jellyfin.sdk.model.api.MediaSourceInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VersionTextTest {
    private fun source(
        name: String?,
        path: String?,
    ) = mockk<MediaSourceInfo> {
        every { this@mockk.name } returns name
        every { this@mockk.path } returns path
        every { id } returns "id"
    }

    @Test
    fun remuxSendsTheFileNameInThePath() {
        val version = source(" 4K   \u26A1\n\u2002Bluray \n\n HEVC \u00B7  HDR10", "/remux/123/Film.2022.IMAX.2160p.DSNP.WEB-DL.DDP5.1")
        assertEquals("Film.2022.IMAX.2160p.DSNP.WEB-DL.DDP5.1", version.versionTitle)
        assertEquals("4K \u26A1  |  Bluray  |  HEVC \u00B7 HDR10", version.versionDetails)
    }

    @Test
    fun withoutAFileNameTheNameIsTheTitle() {
        listOf("/remux/123", "https://host/file.mkv?key=1", null).forEach { path ->
            val version = source("4K\nBluray", path)
            assertNull(version.fileName)
            assertEquals("4K  |  Bluray", version.versionTitle)
            assertNull(version.versionDetails)
        }
    }

    @Test
    fun jellyfinSendsTheWholePath() {
        assertEquals("Film (2022) - 4K", source("4K", "/media/Film (2022)/Film (2022) - 4K.mkv").versionTitle)
        assertEquals("Film", source("4K", "D:\\Films\\Film.mkv").versionTitle)
    }

    @Test
    fun theNameAloneIsKeptWhole() {
        val name = "Film (2022) {edition-IMAX} [IMAX Enhanced][WEBDL-2160p][DV HDR10]-GROUP"
        assertEquals(name, source("4K", name).versionTitle)
        assertEquals(name, source("4K", "$name.strm").versionTitle)
        assertEquals("Film.2022.IMAX", source("4K", "Film.2022.IMAX").versionTitle)
    }

    @Test
    fun aNameEqualToTheFileNameIsShownOnce() {
        assertNull(source("Film", "/media/Film.mkv").versionDetails)
    }
}
