package com.github.damontecres.wholphin.ui.preferences

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.tv.material3.ListItem
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import androidx.tv.material3.surfaceColorAtElevation
import coil3.SingletonImageLoader
import coil3.imageLoader
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.preferences.AppPreference
import com.github.damontecres.wholphin.preferences.AppPreferences
import com.github.damontecres.wholphin.preferences.AppSwitchPreference
import com.github.damontecres.wholphin.preferences.ExoPlayerPreferences
import com.github.damontecres.wholphin.preferences.ExperimentalPreference
import com.github.damontecres.wholphin.preferences.HdrFormatPreferences
import com.github.damontecres.wholphin.preferences.HomeScreenStyle
import com.github.damontecres.wholphin.preferences.MpvPreferences
import com.github.damontecres.wholphin.preferences.PlayerBackend
import com.github.damontecres.wholphin.preferences.ScreensaverPreference
import com.github.damontecres.wholphin.preferences.SkipSegmentPreferences
import com.github.damontecres.wholphin.preferences.basicPreferences
import com.github.damontecres.wholphin.preferences.experimentalPreferences
import com.github.damontecres.wholphin.preferences.lazyListWrapScrolling
import com.github.damontecres.wholphin.preferences.screensaverPreferences
import com.github.damontecres.wholphin.preferences.simplePreferences
import com.github.damontecres.wholphin.preferences.updatePlaybackOverrides
import com.github.damontecres.wholphin.preferences.updatePlaybackPreferences
import com.github.damontecres.wholphin.services.Release
import com.github.damontecres.wholphin.services.SeerrConnectionStatus
import com.github.damontecres.wholphin.services.UpdateChecker
import com.github.damontecres.wholphin.ui.components.ConfirmDialog
import com.github.damontecres.wholphin.ui.components.ErrorMessage
import com.github.damontecres.wholphin.ui.components.LoadingPage
import com.github.damontecres.wholphin.ui.components.ScrollableDialog
import com.github.damontecres.wholphin.ui.detail.CatalogueRow
import com.github.damontecres.wholphin.ui.ifElse
import com.github.damontecres.wholphin.ui.indexOfFirstOrNull
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.playOnClickSound
import com.github.damontecres.wholphin.ui.playSoundOnFocus
import com.github.damontecres.wholphin.ui.preferences.subtitle.SubtitleSettings
import com.github.damontecres.wholphin.ui.preferences.user.UserProfilePreferencesContent
import com.github.damontecres.wholphin.ui.serverSupportedMessage
import com.github.damontecres.wholphin.ui.setup.ReleaseNotes
import com.github.damontecres.wholphin.ui.setup.UpdateViewModel
import com.github.damontecres.wholphin.ui.setup.seerr.SeerrDialog
import com.github.damontecres.wholphin.ui.setup.seerr.SeerrDialogMode
import com.github.damontecres.wholphin.ui.setup.seerr.SwitchSeerrViewModel
import com.github.damontecres.wholphin.ui.showToast
import com.github.damontecres.wholphin.ui.theme.LiquidColors
import com.github.damontecres.wholphin.ui.theme.LocalHomeScreenStyle
import com.github.damontecres.wholphin.ui.theme.isAlternative
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.util.DataLoadingState
import com.github.damontecres.wholphin.util.ExceptionHandler
import com.github.damontecres.wholphin.util.LoadingState
import com.github.damontecres.wholphin.util.profile.AvcLevel
import com.github.damontecres.wholphin.util.profile.HevcLevel
import kotlinx.coroutines.launch
import timber.log.Timber
import java.util.Locale

@Composable
fun PreferencesContent(
    initialPreferences: AppPreferences,
    preferenceScreenOption: PreferenceScreenOption,
    modifier: Modifier = Modifier,
    viewModel: PreferencesViewModel = hiltViewModel(),
    updateVM: UpdateViewModel = hiltViewModel(),
    seerrVm: SwitchSeerrViewModel = hiltViewModel(),
    onFocus: (Int, Int) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val firstFocusRequester = remember { FocusRequester() }
    val lastFocusRequester = remember { FocusRequester() }

    // The selected category and the setting focused in it
    var focusedIndex by rememberSaveable { mutableStateOf(Pair(0, 0)) }
    // Whether focus was on the settings rather than the categories, so coming back from a sub screen restores it
    var focusInPreferences by rememberSaveable { mutableStateOf(false) }
    val categoryFocusRequester = remember { FocusRequester() }
    var preferences by remember { mutableStateOf(initialPreferences) }
    val currentUser by viewModel.currentUser.collectAsState()
    var showPinFlow by remember { mutableStateOf(false) }
    var showVersionDialog by remember { mutableStateOf(false) }
    val players by viewModel.externalPlayers.collectAsState()
    val trailerApps by viewModel.trailerApps.collectAsState()
    val serverSupported by viewModel.serverSupported.collectAsState()
    val serverVersionMessage =
        remember(resources, serverSupported) {
            resources.serverSupportedMessage(serverSupported.second, serverSupported.first)
        }

    var cacheUsage by remember { mutableStateOf(CacheUsage(0, 0, 0)) }
    val seerrConnection by viewModel.seerrConnection.collectAsState()
    var seerrDialogMode by remember { mutableStateOf<SeerrDialogMode>(SeerrDialogMode.None) }
    var showQuickConnectDialog by remember { mutableStateOf(false) }
    var showLocaleChoiceDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.preferenceDataStore.data.collect {
            preferences = it
        }
    }
    var updateCache by remember { mutableStateOf(false) }
    LaunchedEffect(updateCache) {
        val imageUsedMemory = context.imageLoader.memoryCache?.size ?: 0L
        val imageMaxMemory = context.imageLoader.memoryCache?.maxSize ?: 0L
        val imageDisk = context.imageLoader.diskCache?.size ?: 0L
        cacheUsage = CacheUsage(imageUsedMemory, imageMaxMemory, imageDisk)
        updateCache = false
    }

    val updateState by updateVM.state.collectAsState()
    val release = updateState.release
    LaunchedEffect(preferences.updateUrl, preferences.autoCheckForUpdates) {
        if (UpdateChecker.ACTIVE && preferences.autoCheckForUpdates) {
            updateVM.init()
        }
    }

    val movementSounds = false
    val installedVersion = updateVM.currentVersion
    val updateAvailable =
        remember(updateState.release) {
            updateState.release?.version?.isGreaterThan(installedVersion) ?: false
        }

    val simpleList = rememberSaveable { initialPreferences.interfacePreferences.simpleMode }
    val prefList =
        when (preferenceScreenOption) {
            // Thorphin: the Simple mode has a short list. The one the page opened with stays while it is open, so
            // switching the mode does not move the focused setting away.
            PreferenceScreenOption.BASIC -> if (simpleList) simplePreferences else basicPreferences

            // Its settings moved into the categories of the main screen
            PreferenceScreenOption.ADVANCED -> basicPreferences

            PreferenceScreenOption.EXO_PLAYER -> ExoPlayerPreferences

            PreferenceScreenOption.MPV -> MpvPreferences

            PreferenceScreenOption.SCREENSAVER -> screensaverPreferences

            PreferenceScreenOption.SKIP_SEGMENTS -> SkipSegmentPreferences

            PreferenceScreenOption.EXPERIMENTAL -> experimentalPreferences

            PreferenceScreenOption.HDR_FORMATS -> HdrFormatPreferences
        }
    val screenTitle =
        when (preferenceScreenOption) {
            PreferenceScreenOption.BASIC -> R.string.settings
            PreferenceScreenOption.ADVANCED -> R.string.advanced_settings
            PreferenceScreenOption.EXO_PLAYER -> R.string.exoplayer_options
            PreferenceScreenOption.MPV -> R.string.mpv_options
            PreferenceScreenOption.SCREENSAVER -> R.string.screensaver_settings
            PreferenceScreenOption.SKIP_SEGMENTS -> R.string.skip_behavior
            PreferenceScreenOption.EXPERIMENTAL -> R.string.experimental_settings
            PreferenceScreenOption.HDR_FORMATS -> R.string.hdr_formats
        }

    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        // Forces the animated to trigger
        visible = true
    }

    LaunchedEffect(preferences.playbackPreferences.playerBackend) {
        if (preferences.playbackPreferences.playerBackend == PlayerBackend.MPV) {
            Timber.d("Checking for libmpv")
            try {
                System.loadLibrary("mpv")
                System.loadLibrary("player")
            } catch (ex: UnsatisfiedLinkError) {
                Timber.w(ex, "Could not load libmpv")
                showToast(context, "MPV is not supported on this device")
                viewModel.preferenceDataStore.updateData {
                    it.updatePlaybackPreferences { playerBackend = PlayerBackend.EXO_PLAYER }
                }
            }
        }
    }

    val showUpdate =
        UpdateChecker.ACTIVE &&
            preferenceScreenOption == PreferenceScreenOption.BASIC &&
            preferences.autoCheckForUpdates &&
            updateAvailable

    // Thorphin: the Alternative UI draws the categories as amber rows
    val alternativeUi = LocalHomeScreenStyle.current.isAlternative
    val selectedGroup = focusedIndex.first.coerceIn(0, prefList.lastIndex)
    // Each category starts at its top
    val state = remember(selectedGroup) { LazyListState() }

    BackHandler(enabled = focusInPreferences) {
        // Back from a setting first returns to its category
        categoryFocusRequester.tryRequestFocus()
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInHorizontally { -it / 4 },
        exit = fadeOut() + slideOutHorizontally { -it / 4 },
        modifier = modifier,
    ) {
        LaunchedEffect(Unit) {
            if (!focusInPreferences || !focusRequester.tryRequestFocus()) {
                categoryFocusRequester.tryRequestFocus()
            }
        }
        // The categories on the left, the settings of the focused category on the right. Thorphin: in the Alternative
        // UI both are panels like the catalogues and the details of the Movies page, with the same sizes and spacing
        Row(
            horizontalArrangement = Arrangement.spacedBy(if (alternativeUi) 2.dp else 32.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(if (alternativeUi) 8.dp else 0.dp),
                modifier =
                    Modifier
                        .ifElse(alternativeUi, Modifier.width(220.dp), Modifier.fillMaxWidth(.3f))
                        .fillMaxHeight()
                        .background(
                            if (alternativeUi) LiquidColors.Rail else MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
                            RoundedCornerShape(12.dp),
                        ).focusGroup()
                        .focusProperties {
                            onEnter = { categoryFocusRequester.tryRequestFocus() }
                        }.ifElse(alternativeUi, Modifier.padding(10.dp)),
            ) {
                if (alternativeUi) {
                    AlternativePanelTitle(
                        text = stringResource(screenTitle),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                } else {
                    Text(
                        text = stringResource(screenTitle),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                    )
                }
                if (alternativeUi && preferenceScreenOption == PreferenceScreenOption.BASIC) {
                    AlternativeServerCard(
                        serverName = viewModel.serverName,
                        serverUrl = viewModel.serverUrl,
                        userName = currentUser?.name,
                    )
                }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    contentPadding =
                        if (alternativeUi) {
                            // The top padding keeps the outline of the first row clear of the server card
                            PaddingValues(top = 6.dp, bottom = 8.dp)
                        } else {
                            PaddingValues(start = 12.dp, end = 12.dp, bottom = 16.dp)
                        },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    serverVersionMessage?.let { message ->
                        item {
                            ListItem(
                                selected = false,
                                enabled = true,
                                onClick = {},
                                headlineContent = {
                                    PreferenceTitle(message, color = MaterialTheme.colorScheme.error)
                                },
                                modifier = Modifier,
                            )
                        }
                    }
                    if (showUpdate) {
                        item {
                            val updateFocusRequester = remember { FocusRequester() }
                            LaunchedEffect(Unit) {
                                if (focusedIndex.first == 0 && focusedIndex.second == 0 && !focusInPreferences) {
                                    // Only re-focus if the user hasn't moved
                                    updateFocusRequester.tryRequestFocus()
                                }
                            }
                            ClickPreference(
                                title = stringResource(R.string.install_update),
                                onClick = {
                                    if (movementSounds) playOnClickSound(context)
                                    viewModel.navigationManager.navigateTo(Destination.UpdateApp)
                                },
                                summary = release?.version?.toString(),
                                modifier =
                                    Modifier
                                        .focusRequester(updateFocusRequester)
                                        .playSoundOnFocus(movementSounds),
                            )
                        }
                    }
                    itemsIndexed(prefList) { groupIndex, group ->
                        if (alternativeUi) {
                            CatalogueRow(
                                title = stringResource(group.title),
                                glyph = null,
                                collapsed = false,
                                selected = groupIndex == selectedGroup,
                                onClick = { focusRequester.tryRequestFocus() },
                                onFocused = {
                                    focusInPreferences = false
                                    if (groupIndex != selectedGroup) focusedIndex = Pair(groupIndex, 0)
                                },
                                modifier =
                                    Modifier.ifElse(
                                        groupIndex == selectedGroup,
                                        Modifier.focusRequester(categoryFocusRequester),
                                    ),
                            )
                            return@itemsIndexed
                        }
                        ListItem(
                            selected = groupIndex == selectedGroup,
                            onClick = { focusRequester.tryRequestFocus() },
                            headlineContent = { PreferenceTitle(stringResource(group.title)) },
                            modifier =
                                Modifier
                                    .ifElse(
                                        groupIndex == selectedGroup,
                                        Modifier.focusRequester(categoryFocusRequester),
                                    ).onFocusChanged {
                                        if (it.isFocused) {
                                            focusInPreferences = false
                                            if (groupIndex != selectedGroup) focusedIndex = Pair(groupIndex, 0)
                                        }
                                    },
                        )
                    }
                }
            }
            val groupIndex = selectedGroup
            val group = prefList[groupIndex]
            val groupPreferences =
                group.preferences +
                    group.conditionalPreferences
                        .filter { it.condition.invoke(preferences) }
                        .map { it.preferences }
                        .flatten()
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .ifElse(
                            alternativeUi,
                            Modifier
                                .background(LiquidColors.Base.copy(alpha = .5f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 8.dp),
                        ).onFocusChanged { if (it.hasFocus) focusInPreferences = true }
                        .focusGroup()
                        .focusProperties {
                            onEnter = { focusRequester.tryRequestFocus() }
                        },
            ) {
                if (alternativeUi) {
                    AlternativePanelTitle(
                        text = stringResource(group.title),
                        modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
                    )
                } else {
                    Text(
                        text = stringResource(group.title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp),
                    )
                }
                if (group.inlinePage == InlinePreferencePage.USER_PROFILE) {
                    UserProfilePreferencesContent(
                        showTitle = false,
                        takeFocus = false,
                        focusRequester = focusRequester,
                        footer = {
                            groupPreferences.forEach { pref ->
                                pref as AppPreference<AppPreferences, Any>
                                item {
                                    ComposablePreference(
                                        preference = pref,
                                        value = pref.getter.invoke(preferences),
                                        onNavigate = viewModel.navigationManager::navigateTo,
                                        onValueChange = { newValue ->
                                            scope.launch(ExceptionHandler()) {
                                                preferences =
                                                    viewModel.preferenceDataStore.updateData { prefs ->
                                                        pref.setter(prefs, newValue)
                                                    }
                                            }
                                        },
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    LazyColumn(
                        state = state,
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        groupPreferences.forEachIndexed { prefIndex, pref ->
                            pref as AppPreference<AppPreferences, Any>
                            val isFirst = prefIndex == 0
                            val isLast = prefIndex == groupPreferences.lastIndex
                            item {
                                val interactionSource = remember { MutableInteractionSource() }
                                val focused = interactionSource.collectIsFocusedAsState().value
                                val focusModifier =
                                    Modifier
                                        .ifElse(
                                            groupIndex == focusedIndex.first && prefIndex == focusedIndex.second,
                                            Modifier.focusRequester(focusRequester),
                                        ).lazyListWrapScrolling(
                                            state,
                                            focused,
                                            isFirst,
                                            isLast,
                                            firstFocusRequester,
                                            lastFocusRequester,
                                        )
                                LaunchedEffect(focused) {
                                    if (focused) {
                                        focusedIndex = Pair(groupIndex, prefIndex)
                                        if (movementSounds) playOnClickSound(context)
                                        onFocus.invoke(groupIndex, prefIndex)
                                    }
                                }
                                when (pref) {
                                    AppPreference.InstalledVersion -> {
                                        ClickPreference(
                                            title = stringResource(R.string.installed_version),
                                            onClick = {
                                                showVersionDialog = true
                                            },
                                            onLongClick = {
                                                viewModel.navigationManager.navigateTo(Destination.Debug)
                                            },
                                            summary = installedVersion.toString(),
                                            interactionSource = interactionSource,
                                            modifier = focusModifier,
                                        )
                                    }

                                    AppPreference.Update -> {
                                        ClickPreference(
                                            title =
                                                if (release != null && updateAvailable) {
                                                    stringResource(R.string.install_update)
                                                } else if (!preferences.autoCheckForUpdates && release == null) {
                                                    stringResource(R.string.check_for_updates)
                                                } else {
                                                    stringResource(R.string.no_update_available)
                                                },
                                            onClick = {
                                                if (movementSounds) playOnClickSound(context)
                                                if (release != null && updateAvailable) {
                                                    release?.let {
                                                        viewModel.navigationManager.navigateTo(
                                                            Destination.UpdateApp,
                                                        )
                                                    }
                                                } else {
                                                    updateVM.init()
                                                }
                                            },
                                            onLongClick = {
                                                if (movementSounds) playOnClickSound(context)
                                                viewModel.navigationManager.navigateTo(Destination.UpdateApp)
                                            },
                                            summary =
                                                if (updateAvailable) {
                                                    release?.version?.toString()
                                                } else {
                                                    null
                                                },
                                            interactionSource = interactionSource,
                                            modifier = focusModifier,
                                        )
                                    }

                                    AppPreference.ClearImageCache -> {
                                        val summary =
                                            remember(cacheUsage) {
                                                cacheUsage.let {
                                                    val diskMB =
                                                        it.imageDiskUsed / AppPreference.MEGA_BIT
                                                    val memoryUsedMB =
                                                        it.imageMemoryUsed / AppPreference.MEGA_BIT
                                                    val memoryMaxMB =
                                                        it.imageMemoryMax / AppPreference.MEGA_BIT
                                                    "Disk: ${diskMB}mb, Memory: ${memoryUsedMB}mb/${memoryMaxMB}mb"
                                                }
                                            }
                                        ClickPreference(
                                            title = stringResource(pref.title),
                                            onClick = {
                                                SingletonImageLoader.get(context).let {
                                                    it.memoryCache?.clear()
                                                    it.diskCache?.clear()
                                                    updateCache = true
                                                }
                                            },
                                            modifier = focusModifier,
                                            summary = summary,
                                            onLongClick = {},
                                            interactionSource = interactionSource,
                                        )
                                    }

                                    AppPreference.UserPinnedNavDrawerItems -> {
                                        // Thorphin: the side rail of the Alternative UI uses only part of the pins
                                        val note = preferencePartialNote(pref, preferences)?.let { stringResource(it) }
                                        NavDrawerPreference(
                                            title = stringResource(pref.title),
                                            summary =
                                                listOfNotNull(pref.summary(context, null), note)
                                                    .joinToString("\n")
                                                    .ifEmpty { null },
                                            modifier = focusModifier,
                                            interactionSource = interactionSource,
                                        )
                                    }

                                    AppPreference.SendAppLogs -> {
                                        ClickPreference(
                                            title = stringResource(pref.title),
                                            onClick = {
                                                viewModel.sendAppLogs()
                                            },
                                            modifier = focusModifier,
                                            summary = pref.summary(context, null),
                                            onLongClick = {},
                                            interactionSource = interactionSource,
                                        )
                                    }

                                    SubtitleSettings.Reset -> {
                                        ClickPreference(
                                            title = stringResource(pref.title),
                                            onClick = {
                                                viewModel.resetSubtitleSettings()
                                            },
                                            modifier = focusModifier,
                                            summary = pref.summary(context, null),
                                            onLongClick = {},
                                            interactionSource = interactionSource,
                                        )
                                    }

                                    AppPreference.ProtectProfilePreference -> {
                                        val summary =
                                            when {
                                                currentUser?.requireLogin == true -> R.string.require_login
                                                currentUser?.hasPin == true -> R.string.require_pin_code
                                                else -> R.string.none
                                            }
                                        ChoicePreference(
                                            title = stringResource(pref.title),
                                            summary = stringResource(summary),
                                            interactionSource = interactionSource,
                                            possibleValues =
                                                listOf(
                                                    stringResource(R.string.none),
                                                    stringResource(R.string.require_pin_code),
                                                    stringResource(R.string.require_login),
                                                ),
                                            selectedIndex =
                                                when {
                                                    currentUser?.requireLogin == true -> ProfileProtection.LOGIN
                                                    currentUser?.hasPin == true -> ProfileProtection.PIN
                                                    else -> ProfileProtection.NONE
                                                }.ordinal,
                                            onValueChange = {
                                                currentUser?.let { user ->
                                                    when (ProfileProtection.entries[it]) {
                                                        ProfileProtection.NONE -> {
                                                            viewModel.removeLoginAndPin(user)
                                                        }

                                                        ProfileProtection.PIN -> {
                                                            showPinFlow = true
                                                        }

                                                        ProfileProtection.LOGIN -> {
                                                            viewModel.setRequireLogin(user)
                                                        }
                                                    }
                                                }
                                            },
                                            modifier = focusModifier,
                                        )
                                    }

                                    AppPreference.SeerrIntegration -> {
                                        ClickPreference(
                                            title = stringResource(pref.title),
                                            onClick = {
                                                seerrDialogMode =
                                                    when (val conn = seerrConnection.connection) {
                                                        is SeerrConnectionStatus.Error -> {
                                                            SeerrDialogMode.Error(
                                                                conn.server,
                                                                conn.user,
                                                                conn.ex,
                                                            )
                                                        }

                                                        SeerrConnectionStatus.NotConfigured -> {
                                                            SeerrDialogMode.Add
                                                        }

                                                        is SeerrConnectionStatus.Success -> {
                                                            SeerrDialogMode.Remove(
                                                                conn.current,
                                                            )
                                                        }
                                                    }
                                            },
                                            modifier = focusModifier,
                                            summary =
                                                when (seerrConnection.connection) {
                                                    is SeerrConnectionStatus.Error -> {
                                                        stringResource(R.string.voice_error_server)
                                                    }

                                                    SeerrConnectionStatus.NotConfigured -> {
                                                        stringResource(R.string.add_server)
                                                    }

                                                    is SeerrConnectionStatus.Success -> {
                                                        stringResource(R.string.enabled)
                                                    }
                                                },
                                            onLongClick = {},
                                            interactionSource = interactionSource,
                                        )
                                    }

                                    AppPreference.QuickConnect -> {
                                        ClickPreference(
                                            title = stringResource(pref.title),
                                            onClick = {
                                                if (currentUser != null) {
                                                    viewModel.resetQuickConnectStatus()
                                                    showQuickConnectDialog = true
                                                }
                                            },
                                            modifier = focusModifier,
                                            summary = pref.summary(context, null),
                                            onLongClick = {},
                                            interactionSource = interactionSource,
                                        )
                                    }

                                    ScreensaverPreference.Start -> {
                                        ClickPreference(
                                            title = stringResource(pref.title),
                                            onClick = {
                                                viewModel.screensaverService.start()
                                            },
                                            modifier = focusModifier,
                                            summary = pref.summary(context, null),
                                            onLongClick = {},
                                            interactionSource = interactionSource,
                                        )
                                    }

                                    AppPreference.ExternalPlayerApp, AppPreference.TrailerApp -> {
                                        val apps =
                                            if (pref == AppPreference.TrailerApp) trailerApps else players
                                        val value = pref.getter.invoke(preferences).toString()
                                        val selectedIndex =
                                            remember(value, apps) {
                                                apps.indexOfFirstOrNull { it.identifier == value }
                                            } ?: 0
                                        ChoicePreference(
                                            title = stringResource(pref.title),
                                            summary = apps.getOrNull(selectedIndex)?.name,
                                            interactionSource = interactionSource,
                                            possibleValues = apps,
                                            selectedIndex = selectedIndex,
                                            onValueChange = { index ->
                                                scope.launch(ExceptionHandler()) {
                                                    val newValue =
                                                        apps.getOrNull(index)?.identifier ?: ""
                                                    preferences =
                                                        viewModel.preferenceDataStore.updateData { prefs ->
                                                            pref.setter.invoke(prefs, newValue)
                                                        }
                                                }
                                            },
                                            valueDisplay = { index, item ->
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    if (item.icon != null) {
                                                        Image(
                                                            bitmap = item.icon,
                                                            contentDescription = null,
                                                            modifier = Modifier.width(40.dp),
                                                        )
                                                    }
                                                    Text(item.name)
                                                }
                                            },
                                            modifier = focusModifier,
                                        )
                                    }

                                    AppPreference.UserInterfaceLanguage -> {
                                        val locale =
                                            remember(currentUser?.uiLanguage) {
                                                currentUser?.uiLanguage?.let { Locale.forLanguageTag(it) }
                                                    ?: Locale.getDefault()
                                            }
                                        ClickPreference(
                                            title = stringResource(pref.title),
                                            onClick = {
                                                showLocaleChoiceDialog = true
                                            },
                                            modifier = focusModifier,
                                            summary = locale.getDisplayName(locale),
                                            onLongClick = null,
                                            interactionSource = interactionSource,
                                        )
                                    }

                                    ExperimentalPreference.Enable -> {
                                        var showConfirm by remember { mutableStateOf(false) }
                                        pref as AppSwitchPreference<AppPreferences>
                                        val value = pref.getter.invoke(preferences)
                                        SwitchPreference(
                                            title = stringResource(pref.title),
                                            value = value,
                                            onClick = {
                                                if (value) {
                                                    scope.launch(ExceptionHandler()) {
                                                        preferences =
                                                            viewModel.preferenceDataStore.updateData { prefs ->
                                                                pref.setter.invoke(prefs, false)
                                                            }
                                                    }
                                                } else {
                                                    showConfirm = true
                                                }
                                            },
                                            summaryOn = pref.summaryOn?.let { stringResource(pref.summaryOn) },
                                            summaryOff = pref.summaryOff?.let { stringResource(pref.summaryOff) },
                                        )
                                        if (showConfirm) {
                                            ConfirmDialog(
                                                title = stringResource(R.string.confirm_enable_experimental_title),
                                                body = stringResource(R.string.confirm_enable_experimental_body),
                                                onCancel = { showConfirm = false },
                                                onConfirm = {
                                                    showConfirm = false
                                                    scope.launch(ExceptionHandler()) {
                                                        preferences =
                                                            viewModel.preferenceDataStore.updateData { prefs ->
                                                                pref.setter.invoke(prefs, true)
                                                            }
                                                    }
                                                },
                                            )
                                        }
                                    }

                                    AppPreference.AvcLevelOverride -> {
                                        ChooseLevelPreference(
                                            title = stringResource(pref.title),
                                            preferences = preferences,
                                            possibleValues = R.array.avc_levels,
                                            entries = AvcLevel.entries,
                                            detected = viewModel.detectedAvcLevel,
                                            getter = { it.avcLevel },
                                            onValueChange = { newValue ->
                                                viewModel.preferenceDataStore.updateData { prefs ->
                                                    prefs.updatePlaybackOverrides {
                                                        avcLevel = newValue.level
                                                    }
                                                }
                                            },
                                            interactionSource = interactionSource,
                                            modifier = focusModifier,
                                        )
                                    }

                                    AppPreference.HevcLevelOverride -> {
                                        ChooseLevelPreference(
                                            title = stringResource(pref.title),
                                            preferences = preferences,
                                            possibleValues = R.array.hevc_levels,
                                            entries = HevcLevel.entries,
                                            detected = viewModel.detectedHevcLevel,
                                            getter = { it.hevcLevel },
                                            onValueChange = { newValue ->
                                                viewModel.preferenceDataStore.updateData { prefs ->
                                                    prefs.updatePlaybackOverrides {
                                                        hevcLevel = newValue.level
                                                    }
                                                }
                                            },
                                            interactionSource = interactionSource,
                                            modifier = focusModifier,
                                        )
                                    }

                                    else -> {
                                        val value = pref.getter.invoke(preferences)
                                        val disabledReason =
                                            preferenceDisabledReason(pref, preferences, viewModel.dolbyVisionProfile7Support)
                                        val partialNote = preferencePartialNote(pref, preferences)
                                        ComposablePreference(
                                            preference = pref,
                                            value = value,
                                            onNavigate = viewModel.navigationManager::navigateTo,
                                            onValueChange = { newValue ->
                                                val validation = pref.validate(preferences, newValue)
                                                when (validation) {
                                                    is PreferenceValidation.Invalid -> {
                                                        // TODO?
                                                        Toast
                                                            .makeText(
                                                                context,
                                                                validation.message,
                                                                Toast.LENGTH_SHORT,
                                                            ).show()
                                                    }

                                                    PreferenceValidation.Valid -> {
                                                        scope.launch(ExceptionHandler()) {
                                                            preferences =
                                                                viewModel.preferenceDataStore.updateData { prefs ->
                                                                    pref.setter(prefs, newValue)
                                                                }
                                                        }
                                                    }
                                                }
                                            },
                                            interactionSource = interactionSource,
                                            modifier = focusModifier,
                                            // Thorphin: settings that do nothing with the home screen style are disabled
                                            enabled = disabledReason == null,
                                            disabledSummary = disabledReason?.let { stringResource(it) },
                                            note = partialNote?.let { stringResource(it) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (showPinFlow && currentUser != null) {
            currentUser?.let { user ->
                SetPinFlow(
                    currentPin = user.pin,
                    onAddPin = {
                        viewModel.setPin(user, it)
                        showPinFlow = false
                    },
                    onRemovePin = {
                        viewModel.setPin(user, null)
                        showPinFlow = false
                    },
                    onDismissRequest = { showPinFlow = false },
                )
            }
        }
    }

    SeerrDialog(
        seerrDialogMode = seerrDialogMode,
        seerrConnection = seerrConnection,
        onDismissRequest = { seerrDialogMode = SeerrDialogMode.None },
        seerrVm = seerrVm,
    )

    if (showQuickConnectDialog) {
        val quickConnectStatus by viewModel.quickConnectStatus.collectAsState(LoadingState.Pending)
        val successMessage = stringResource(R.string.quick_connect_success)

        LaunchedEffect(quickConnectStatus) {
            when (val status = quickConnectStatus) {
                LoadingState.Success -> {
                    Toast.makeText(context, successMessage, Toast.LENGTH_SHORT).show()
                    showQuickConnectDialog = false
                }

                is LoadingState.Error -> {
                    val errorMessage = status.message ?: "Authorization failed"
                    Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
                }

                else -> {}
            }
        }

        QuickConnectDialog(
            onSubmit = { code ->
                viewModel.authorizeQuickConnect(code)
            },
            onDismissRequest = {
                viewModel.resetQuickConnectStatus()
                showQuickConnectDialog = false
            },
        )
    }
    if (showVersionDialog) {
        LaunchedEffect(Unit) {
            viewModel.fetchReleaseNotes()
        }
        val release by viewModel.releaseNotes.collectAsState()
        ScrollableDialog(
            onDismissRequest = { showVersionDialog = false },
        ) {
            item {
                when (val r = release) {
                    is DataLoadingState.Error -> {
                        ErrorMessage(message = "Error", exception = r.exception)
                    }

                    DataLoadingState.Pending,
                    DataLoadingState.Loading,
                    -> {
                        LoadingPage()
                    }

                    is DataLoadingState.Success<Release> -> {
                        ReleaseNotes(r.data)
                    }
                }
            }
        }
    }
    if (showLocaleChoiceDialog) {
        LocaleChoiceDialog(
            onDismissRequest = { showLocaleChoiceDialog = false },
        )
    }
}

@Composable
fun PreferencesPage(
    initialPreferences: AppPreferences,
    preferenceScreenOption: PreferenceScreenOption,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.background),
    ) {
        when (preferenceScreenOption) {
            PreferenceScreenOption.BASIC,
            PreferenceScreenOption.ADVANCED,
            PreferenceScreenOption.EXO_PLAYER,
            PreferenceScreenOption.MPV,
            PreferenceScreenOption.SCREENSAVER,
            PreferenceScreenOption.SKIP_SEGMENTS,
            PreferenceScreenOption.EXPERIMENTAL,
            PreferenceScreenOption.HDR_FORMATS,
            -> {
                PreferencesContent(
                    initialPreferences,
                    preferenceScreenOption,
                    Modifier
                        .fillMaxSize()
                        // Thorphin: next to the Alternative UI rail the page already has the 8 dp margins of the
                        // other pages
                        .ifElse(
                            LocalHomeScreenStyle.current.isAlternative,
                            Modifier.padding(bottom = 8.dp),
                            Modifier.padding(horizontal = 48.dp, vertical = 27.dp),
                        ),
                )
            }
        }
    }
}

data class CacheUsage(
    val imageMemoryUsed: Long,
    val imageMemoryMax: Long,
    val imageDiskUsed: Long,
)
