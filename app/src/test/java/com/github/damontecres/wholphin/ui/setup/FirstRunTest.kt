package com.github.damontecres.wholphin.ui.setup

import com.github.damontecres.wholphin.data.model.JellyfinUserPreferences
import com.github.damontecres.wholphin.preferences.SubtitleModePreference
import io.mockk.every
import io.mockk.mockk
import org.jellyfin.sdk.model.api.CultureDto
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class FirstRunTest {
    private val romanian = Locale.forLanguageTag("ro")
    private val before = JellyfinUserPreferences()
    private val cultures =
        listOf(
            mockk<CultureDto> {
                every { twoLetterIsoLanguageName } returns "ro"
                every { threeLetterIsoLanguageName } returns "rum"
            },
        )

    @Test
    fun alwaysUsesTheCodeOfTheServer() {
        val after = before.withSubtitleAnswer(SubtitleAnswer.ALWAYS, romanian, cultures)
        assertEquals("rum", after.preferredSubtitleLanguage)
        assertEquals(SubtitleModePreference.ALWAYS, after.subtitleMode)
    }

    @Test
    fun alwaysWorksWithoutTheLanguagesOfTheServer() {
        assertEquals("ron", before.withSubtitleAnswer(SubtitleAnswer.ALWAYS, romanian, emptyList()).preferredSubtitleLanguage)
    }

    @Test
    fun neverOnlyTurnsSubtitlesOff() {
        assertEquals(
            before.copy(subtitleMode = SubtitleModePreference.NONE),
            before.withSubtitleAnswer(SubtitleAnswer.NEVER, romanian, cultures),
        )
        assertEquals(before, before.withSubtitleAnswer(SubtitleAnswer.KEEP, romanian, cultures))
    }

    @Test
    fun startsOnTheLanguageOfTheTv() {
        val locales = listOf("de", "en", "pt-BR", "ro").map(Locale::forLanguageTag)
        assertEquals(3, closestLocale(locales, Locale.forLanguageTag("ro-RO")))
        assertEquals(2, closestLocale(locales, Locale.forLanguageTag("pt-BR")))
        assertEquals(1, closestLocale(locales, Locale.forLanguageTag("xx")))
    }
}
