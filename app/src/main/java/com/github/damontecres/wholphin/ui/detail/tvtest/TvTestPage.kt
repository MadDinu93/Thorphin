package com.github.damontecres.wholphin.ui.detail.tvtest

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.datastore.core.DataStore
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItem
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.services.DeviceProfileService
import com.github.damontecres.wholphin.ui.components.LoadingPage
import com.github.damontecres.wholphin.ui.launchDefault
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.util.Profile7Support
import com.github.damontecres.wholphin.util.WholphinDispatchers
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class TvTestState(
    val report: TvReport,
    val recommendations: List<TvRecommendation>,
)

@HiltViewModel
class TvTestViewModel
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val deviceProfileService: DeviceProfileService,
        private val preferenceDataStore: DataStore<AppPreferences>,
    ) : ViewModel() {
        /** Null while testing */
        val state =
            flow {
                emit(
                    createTvReport(
                        context,
                        deviceProfileService.mediaCodecCapabilitiesTest,
                        deviceProfileService.dolbyVisionProfile7Support(),
                    ),
                )
            }.flowOn(WholphinDispatchers.Default)
                .combine(preferenceDataStore.data) { report, prefs ->
                    TvTestState(report, recommendationsFor(report, prefs))
                }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

        fun apply(recommendations: List<TvRecommendation>) {
            viewModelScope.launchDefault {
                preferenceDataStore.updateData { prefs ->
                    recommendations.fold(prefs) { current, recommendation -> recommendation.apply(current) }
                }
            }
        }
    }

/**
 * Shows in plain words what the TV supports and which settings would suit it better, each of them one click away
 */
@Composable
fun TvTestPage(
    modifier: Modifier = Modifier,
    viewModel: TvTestViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    when (val current = state) {
        null -> LoadingPage(modifier)
        else -> TvTestContent(current, viewModel::apply, modifier)
    }
}

@Composable
fun TvTestContent(
    state: TvTestState,
    onApply: (List<TvRecommendation>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    // An applied recommendation leaves the list and would take the focus with it
    LaunchedEffect(state.recommendations.size) { focusRequester.tryRequestFocus() }
    Row(
        horizontalArrangement = Arrangement.spacedBy(48.dp),
        modifier =
            modifier
                .fillMaxSize()
                .padding(horizontal = 48.dp, vertical = 24.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Title(R.string.tv_test)
            val report = state.report
            Heading(R.string.tv_test_picture)
            Feature("4K", report.is4k)
            Feature("HDR10", report.hdr10)
            Feature("HDR10+", report.hdr10Plus)
            Feature("Dolby Vision", report.dolbyVision)
            if (report.dolbyVisionProfiles.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.tv_test_dolby_vision_profiles, report.dolbyVisionProfiles.joinToString(", ")),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 28.dp, bottom = 2.dp),
                )
            }
            Feature(
                stringResource(
                    if (report.profile7Support == Profile7Support.CONVERTIBLE) {
                        R.string.tv_test_disc_dolby_vision_converted
                    } else {
                        R.string.tv_test_disc_dolby_vision
                    },
                ),
                report.profile7Support == Profile7Support.NATIVE || report.profile7Support == Profile7Support.CONVERTIBLE,
            )
            Feature("AV1", report.av1)
            Heading(R.string.tv_test_sound)
            Feature("Dolby Digital", report.dolbyDigital)
            Feature("Dolby Digital Plus", report.dolbyDigitalPlus)
            Feature("Dolby Atmos", report.dolbyAtmos)
            Feature("Dolby TrueHD", report.dolbyTrueHd)
            Feature("DTS", report.dts)
            Feature("DTS-HD", report.dtsHd)
            Feature(stringResource(R.string.tv_test_dts_x), report.dtsX)
        }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier.weight(1.4f),
        ) {
            item { Title(R.string.tv_test_recommended) }
            if (state.recommendations.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.tv_test_all_good),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier =
                            Modifier
                                .focusRequester(focusRequester)
                                .focusable(),
                    )
                }
            } else {
                item {
                    ListItem(
                        selected = false,
                        onClick = { onApply(state.recommendations) },
                        headlineContent = { Text(stringResource(R.string.tv_test_apply_all)) },
                        leadingContent = { Icon(Icons.Default.Check, contentDescription = null) },
                        modifier = Modifier.focusRequester(focusRequester),
                    )
                }
            }
            items(state.recommendations, key = { it.title }) { recommendation ->
                ListItem(
                    selected = false,
                    onClick = { onApply(listOf(recommendation)) },
                    headlineContent = { Text(stringResource(recommendation.title)) },
                    supportingContent = { Text(stringResource(recommendation.reason)) },
                )
            }
            item {
                Text(
                    text = stringResource(R.string.tv_test_sound_note),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun Title(
    @StringRes text: Int,
) = Text(
    text = stringResource(text),
    color = MaterialTheme.colorScheme.onSurface,
    style = MaterialTheme.typography.headlineSmall,
    modifier = Modifier.padding(bottom = 4.dp),
)

@Composable
private fun Heading(
    @StringRes text: Int,
) = Text(
    text = stringResource(text),
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    style = MaterialTheme.typography.titleSmall,
    modifier = Modifier.padding(top = 10.dp, bottom = 2.dp),
)

@Composable
private fun Feature(
    name: String,
    supported: Boolean,
) = Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    modifier =
        Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
) {
    Icon(
        imageVector = if (supported) Icons.Default.Check else Icons.Default.Close,
        contentDescription = stringResource(if (supported) R.string.tv_test_supported else R.string.tv_test_not_supported),
        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (supported) 1f else .4f),
        modifier = Modifier.size(18.dp),
    )
    Text(
        text = name,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (supported) 1f else .5f),
        style = MaterialTheme.typography.bodyMedium,
    )
}
