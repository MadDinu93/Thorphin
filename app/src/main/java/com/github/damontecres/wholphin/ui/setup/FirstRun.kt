package com.github.damontecres.wholphin.ui.setup

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.annotation.VisibleForTesting
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.datastore.core.DataStore
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.ListItem
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.JellyfinServerDao
import com.github.damontecres.wholphin.data.ServerRepository
import com.github.damontecres.wholphin.data.model.JellyfinUserPreferences
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.FirstRunStep
import com.github.damontecres.wholphin.preferences.SubtitleModePreference
import com.github.damontecres.wholphin.preferences.withFirstRunStep
import com.github.damontecres.wholphin.ui.launchDefault
import com.github.damontecres.wholphin.ui.preferences.extractAvailableLocales
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.util.WholphinDispatchers
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.localizationApi
import org.jellyfin.sdk.model.api.CultureDto
import timber.log.Timber
import java.util.Locale
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

/*
 * What a new install asks once: the language before the server, and the subtitles after signing in. See FirstRunStep.
 */

enum class SubtitleAnswer { ALWAYS, NEVER, KEEP }

@HiltViewModel
class FirstRunViewModel
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val preferences: DataStore<AppPreferences>,
        private val serverRepository: ServerRepository,
        private val serverDao: JellyfinServerDao,
        private val api: ApiClient,
    ) : ViewModel() {
        val locales: List<Locale> by lazy {
            extractAvailableLocales(context).sortedBy { it.getDisplayName(it).lowercase(it) }
        }

        /** The language goes to the user who signs in next, see ServerRepository */
        fun chooseLanguage(locale: Locale) {
            viewModelScope.launchDefault {
                // Saved first, changing the language starts the activity again
                preferences.updateData { it.withFirstRunStep(FirstRunStep.SUBTITLES) }
                withContext(WholphinDispatchers.Main) {
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.create(locale))
                }
            }
        }

        fun answerSubtitles(
            answer: SubtitleAnswer,
            locale: Locale,
        ) {
            viewModelScope.launchDefault {
                try {
                    if (answer != SubtitleAnswer.KEEP) saveSubtitles(answer, locale)
                } catch (ex: CancellationException) {
                    throw ex
                } catch (ex: Exception) {
                    // It can still be set in the settings, which is no reason to keep someone from the home page
                    Timber.e(ex, "Could not save the subtitle choice")
                } finally {
                    preferences.updateData { it.withFirstRunStep(FirstRunStep.DONE) }
                }
            }
        }

        private suspend fun saveSubtitles(
            answer: SubtitleAnswer,
            locale: Locale,
        ) {
            val cultures =
                if (answer == SubtitleAnswer.ALWAYS) {
                    withTimeoutOrNull(5.seconds) { api.localizationApi.getCultures().content }.orEmpty()
                } else {
                    emptyList()
                }
            val user = serverRepository.currentUserFlow.filterNotNull().first()
            serverDao.updateUser(
                user.copy(appPreferences = user.appPreferences.withSubtitleAnswer(answer, locale, cultures)),
            )
        }
    }

/**
 * @param cultures the languages of the server, which has its own choice of the three letter codes
 */
@VisibleForTesting
internal fun JellyfinUserPreferences.withSubtitleAnswer(
    answer: SubtitleAnswer,
    locale: Locale,
    cultures: List<CultureDto>,
): JellyfinUserPreferences =
    when (answer) {
        SubtitleAnswer.ALWAYS -> {
            val language =
                cultures.firstOrNull { it.twoLetterIsoLanguageName == locale.language }?.threeLetterIsoLanguageName
                    ?: locale.isO3Language
            copy(preferredSubtitleLanguage = language, subtitleMode = SubtitleModePreference.ALWAYS)
        }

        SubtitleAnswer.NEVER -> {
            copy(subtitleMode = SubtitleModePreference.NONE)
        }

        SubtitleAnswer.KEEP -> {
            this
        }
    }

/** The language of the list closest to the one of the TV */
@VisibleForTesting
internal fun closestLocale(
    locales: List<Locale>,
    system: Locale,
): Int =
    sequenceOf<(Locale) -> Boolean>(
        { it.toLanguageTag() == system.toLanguageTag() },
        { it.language == system.language },
        { it.language == Locale.ENGLISH.language },
    ).map { locales.indexOfFirst(it) }.firstOrNull { it >= 0 } ?: 0

@Composable
fun FirstRunLanguagePage(
    modifier: Modifier = Modifier,
    viewModel: FirstRunViewModel = hiltViewModel(),
) {
    val locales = viewModel.locales
    val start = remember(locales) { closestLocale(locales, Locale.getDefault()) }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (start - 2).coerceAtLeast(0))
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.tryRequestFocus() }
    FirstRunPage(
        title = stringResource(R.string.first_run_welcome),
        subtitle = stringResource(R.string.first_run_language),
        modifier = modifier,
    ) {
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            contentPadding = PaddingValues(vertical = 8.dp),
            modifier = Modifier.width(400.dp).weight(1f, fill = false),
        ) {
            itemsIndexed(locales) { index, locale ->
                ListItem(
                    selected = false,
                    onClick = { viewModel.chooseLanguage(locale) },
                    headlineContent = {
                        Text(locale.getDisplayName(locale).replaceFirstChar { it.titlecase(locale) })
                    },
                    modifier = if (index == start) Modifier.focusRequester(focusRequester) else Modifier,
                )
            }
        }
    }
}

@Composable
fun FirstRunSubtitlesPage(
    modifier: Modifier = Modifier,
    viewModel: FirstRunViewModel = hiltViewModel(),
) {
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.tryRequestFocus() }
    BackHandler { viewModel.answerSubtitles(SubtitleAnswer.KEEP, locale) }
    FirstRunPage(
        title = stringResource(R.string.first_run_subtitles),
        subtitle = stringResource(R.string.first_run_subtitles_note),
        modifier = modifier,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.width(400.dp),
        ) {
            val answers =
                listOf(
                    SubtitleAnswer.ALWAYS to
                        stringResource(R.string.first_run_subtitles_always, locale.getDisplayLanguage(locale)),
                    SubtitleAnswer.NEVER to stringResource(R.string.first_run_subtitles_never),
                    SubtitleAnswer.KEEP to stringResource(R.string.first_run_subtitles_keep),
                )
            answers.forEachIndexed { index, (answer, text) ->
                ListItem(
                    selected = false,
                    onClick = { viewModel.answerSubtitles(answer, locale) },
                    headlineContent = { Text(text) },
                    modifier = if (index == 0) Modifier.focusRequester(focusRequester) else Modifier,
                )
            }
        }
    }
}

@Composable
private fun FirstRunPage(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth(.7f).padding(vertical = 32.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            content()
        }
    }
}
