package com.github.damontecres.wholphin.ui.preferences

import androidx.annotation.StringRes
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.preferences.AppPreference
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.ExperimentalPreference
import com.github.damontecres.wholphin.preferences.HomeScreenStyle
import com.github.damontecres.wholphin.preferences.NavigationStyle
import com.github.damontecres.wholphin.preferences.activeHomeScreenStyle
import com.github.damontecres.wholphin.ui.theme.isAlternative
import com.github.damontecres.wholphin.ui.theme.isLiquid
import com.github.damontecres.wholphin.ui.theme.isMinimalist
import com.github.damontecres.wholphin.util.Profile7Support

/**
 * The reason a setting does nothing with the chosen home screen style or the other settings, or null when it applies.
 * Such a setting is shown disabled with this text instead of its value.
 *
 * @param profile7Support what this device can do with Dolby Vision profile 7, if known
 */
@StringRes
fun preferenceDisabledReason(
    pref: AppPreference<AppPreferences, *>,
    prefs: AppPreferences,
    profile7Support: Profile7Support? = null,
): Int? {
    val ui = prefs.interfacePreferences
    val style = ui.activeHomeScreenStyle
    if (ui.simpleMode && pref in replacedBySimpleMode) return R.string.simple_mode_replaces
    return when (pref) {
        // The Alternative UI always has its side rail
        AppPreference.NavigationStylePref -> {
            R.string.navigation_style_disabled_alternative.takeIf { style.isAlternative }
        }

        AppPreference.TopBarStylePref -> {
            when {
                style.isAlternative -> R.string.top_bar_style_disabled_alternative
                ui.navigationStyle == NavigationStyle.NAVIGATION_SIDE_DRAWER -> R.string.top_bar_style_disabled_drawer
                else -> null
            }
        }

        // Only the details panel of the Alternative UI reads it
        AppPreference.DetailsTextScalePref -> {
            R.string.details_text_size_disabled.takeIf { !style.isAlternative }
        }

        // The Home page of the Alternative UI has no hero
        AppPreference.ShowHomeHero -> {
            R.string.show_home_hero_disabled_alternative.takeIf { style.isAlternative }
        }

        // No trailer plays anywhere when both trailer settings are off
        AppPreference.HeroTrailerSound -> {
            R.string.hero_trailer_sound_disabled.takeIf { ui.disableHeroTrailer && !ui.cardTrailers }
        }

        // Only the hero card of the Alternative UI Minimalist has details over its trailer
        AppPreference.HideDetailsDuringTrailer -> {
            R.string.hide_details_during_trailer_disabled.takeIf { !style.isMinimalist }
        }

        ExperimentalPreference.ConvertDolbyVisionProfile7 -> {
            when (profile7Support) {
                Profile7Support.NATIVE -> R.string.dovi_profile_7_native
                Profile7Support.NO_DOLBY_VISION -> R.string.dovi_not_supported
                Profile7Support.UNCONFIRMED -> R.string.dovi_profile_8_unconfirmed
                Profile7Support.CONVERTIBLE, null -> null
            }
        }

        ExperimentalPreference.ForceConvertDolbyVisionProfile7 -> {
            when (profile7Support) {
                Profile7Support.NATIVE -> R.string.dovi_profile_7_native
                Profile7Support.NO_DOLBY_VISION -> R.string.dovi_not_supported
                Profile7Support.CONVERTIBLE -> R.string.dovi_force_not_needed
                Profile7Support.UNCONFIRMED, null -> null
            }
        }

        else -> {
            null
        }
    }
}

/**
 * A note for a setting that only applies to some pages with the chosen home screen style or the other settings, shown
 * under its value. Null when it applies everywhere.
 */
@StringRes
fun preferencePartialNote(
    pref: AppPreference<AppPreferences, *>,
    prefs: AppPreferences,
): Int? {
    val ui = prefs.interfacePreferences
    val style = ui.activeHomeScreenStyle
    return when (pref) {
        AppPreference.CardProgressStylePref,
        AppPreference.CardInfo,
        -> {
            R.string.card_settings_note_liquid.takeIf { style.isLiquid }
        }

        AppPreference.CustomizeHome -> {
            R.string.customize_home_note_alternative.takeIf { style.isAlternative }
        }

        AppPreference.UserPinnedNavDrawerItems -> {
            R.string.nav_drawer_pins_note_alternative.takeIf { style.isAlternative }
        }

        AppPreference.CardTrailers -> {
            R.string.card_trailers_note_liquid.takeIf {
                style == HomeScreenStyle.STYLE_MODERN || style == HomeScreenStyle.STYLE_SQUARED
            }
        }

        // Without the hero the trailer still plays on the details pages
        AppPreference.HeroTrailer -> {
            R.string.hero_trailer_note_no_hero.takeIf { !ui.showHomeHero && !style.isAlternative }
        }

        else -> {
            null
        }
    }
}

/** The settings for the parts of the app that have their own look in the Simple mode */
private val replacedBySimpleMode: Set<AppPreference<AppPreferences, *>> by lazy {
    setOf(
        AppPreference.HomeScreenStylePref,
        AppPreference.TopBarStylePref,
        AppPreference.NavigationStylePref,
        AppPreference.UserPinnedNavDrawerItems,
        AppPreference.ShowHomeHero,
        AppPreference.CardTrailers,
    )
}
