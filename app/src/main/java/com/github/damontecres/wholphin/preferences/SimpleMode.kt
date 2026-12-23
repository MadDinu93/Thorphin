package com.github.damontecres.wholphin.preferences

/**
 * The home screen style to draw, which is the Simple one while the Simple mode is on. Read this instead of the stored
 * style, that is only what the user goes back to when turning the Simple mode off.
 */
val InterfacePreferences.activeHomeScreenStyle: HomeScreenStyle
    get() = if (simpleMode) HomeScreenStyle.STYLE_SIMPLE else homeScreenStyle

/**
 * What a new install asks before the home page shows. Stored by number, so the order must not change.
 */
enum class FirstRunStep {
    /** Everything is answered, or the app was installed before there were questions */
    DONE,

    /** The language, before the server is chosen */
    LANGUAGE,

    /** Whether to show subtitles, after signing in */
    SUBTITLES,
    ;

    companion object {
        fun from(prefs: AppPreferences): FirstRunStep = entries.getOrElse(prefs.interfacePreferences.firstRunStep) { DONE }
    }
}

fun AppPreferences.withFirstRunStep(step: FirstRunStep): AppPreferences = updateInterfacePreferences { firstRunStep = step.ordinal }
