package com.github.damontecres.wholphin.preferences

import com.github.damontecres.wholphin.ui.preferences.preferenceDisabledReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SimpleModeTest {
    private val newInstall = AppPreferencesSerializer().defaultValue

    /** Preferences stored before the Simple mode do not have its fields */
    private val existingInstall =
        newInstall.updateInterfacePreferences {
            clearSimpleMode()
            clearFirstRunStep()
            homeScreenStyle = HomeScreenStyle.STYLE_SQUARED
        }

    @Test
    fun newInstallsStartSimpleAndWithTheQuestions() {
        assertEquals(HomeScreenStyle.STYLE_SIMPLE, newInstall.interfacePreferences.activeHomeScreenStyle)
        assertEquals(FirstRunStep.LANGUAGE, FirstRunStep.from(newInstall))
    }

    @Test
    fun existingInstallsKeepTheirLook() {
        val reread = AppPreferences.parseFrom(existingInstall.toByteArray())
        assertFalse(reread.interfacePreferences.simpleMode)
        assertEquals(HomeScreenStyle.STYLE_SQUARED, reread.interfacePreferences.activeHomeScreenStyle)
        assertEquals(FirstRunStep.DONE, FirstRunStep.from(reread))
    }

    @Test
    fun turningItOffGoesBackToTheChosenStyle() {
        val on = AppPreference.SimpleMode.setter(existingInstall, true)
        assertEquals(HomeScreenStyle.STYLE_SIMPLE, on.interfacePreferences.activeHomeScreenStyle)
        val off = AppPreference.SimpleMode.setter(on, false)
        assertEquals(HomeScreenStyle.STYLE_SQUARED, off.interfacePreferences.activeHomeScreenStyle)
    }

    @Test
    fun theStyleSettingsAreGreyedOutWhileItIsOn() {
        assertNotNull(preferenceDisabledReason(AppPreference.HomeScreenStylePref, newInstall))
        assertNull(preferenceDisabledReason(AppPreference.HomeScreenStylePref, existingInstall))
        assertNull(preferenceDisabledReason(AppPreference.SimpleMode, newInstall))
    }

    @Test
    fun theShortListLeadsToAllSettings() {
        val short = simplePreferences.flatMap { it.preferences }
        assertTrue(AppPreference.AllSettings in short)
        val all = (basicPreferences + SkipSegmentPreferences).flatMap { it.preferences }
        assertTrue(all.containsAll(short - AppPreference.AllSettings))
    }
}
