package com.github.damontecres.wholphin.ui.main

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.data.model.HomeRowConfig
import com.github.damontecres.wholphin.data.model.HomeRowViewOptions
import com.github.damontecres.wholphin.data.model.QuickDetailsData
import com.github.damontecres.wholphin.preferences.HomeScreenStyle
import com.github.damontecres.wholphin.preferences.UserPreferences
import com.github.damontecres.wholphin.ui.AspectRatios
import com.github.damontecres.wholphin.ui.Cards
import com.github.damontecres.wholphin.ui.cards.BannerCard
import com.github.damontecres.wholphin.ui.cards.BannerCardWithTitle
import com.github.damontecres.wholphin.ui.cards.GenreCard
import com.github.damontecres.wholphin.ui.cards.ItemRow
import com.github.damontecres.wholphin.ui.cards.KeepGrowingCardInView
import com.github.damontecres.wholphin.ui.cards.LocalItemRowListState
import com.github.damontecres.wholphin.ui.cards.StudioCard
import com.github.damontecres.wholphin.ui.cards.ViewMoreCard
import com.github.damontecres.wholphin.ui.components.CircularProgress
import com.github.damontecres.wholphin.ui.components.ContextMenu
import com.github.damontecres.wholphin.ui.components.ContextMenuActions
import com.github.damontecres.wholphin.ui.components.ContextMenuDialog
import com.github.damontecres.wholphin.ui.components.EpisodeName
import com.github.damontecres.wholphin.ui.components.ErrorMessage
import com.github.damontecres.wholphin.ui.components.FocusableItemRow
import com.github.damontecres.wholphin.ui.components.GenreText
import com.github.damontecres.wholphin.ui.components.HeaderUtils
import com.github.damontecres.wholphin.ui.components.LoadingPage
import com.github.damontecres.wholphin.ui.components.QuickDetails
import com.github.damontecres.wholphin.ui.components.TitleOrLogo
import com.github.damontecres.wholphin.ui.components.rememberLogoUrl
import com.github.damontecres.wholphin.ui.data.ItemDetailsDialog
import com.github.damontecres.wholphin.ui.data.ItemDetailsDialogInfo
import com.github.damontecres.wholphin.ui.data.RowColumn
import com.github.damontecres.wholphin.ui.data.rememberAddToPlaylistDialog
import com.github.damontecres.wholphin.ui.indexOfFirstOrNull
import com.github.damontecres.wholphin.ui.isNotNullOrBlank
import com.github.damontecres.wholphin.ui.nav.CardTrailers
import com.github.damontecres.wholphin.ui.nav.Destination
import com.github.damontecres.wholphin.ui.nav.LocalCardTrailers
import com.github.damontecres.wholphin.ui.nav.LocalHeroTrailerArea
import com.github.damontecres.wholphin.ui.nav.LocalTopNavBarState
import com.github.damontecres.wholphin.ui.nav.TrailerPlayer
import com.github.damontecres.wholphin.ui.nav.rememberCardTrailer
import com.github.damontecres.wholphin.ui.nav.rememberCardTrailers
import com.github.damontecres.wholphin.ui.playback.isPlayKeyUp
import com.github.damontecres.wholphin.ui.playback.playable
import com.github.damontecres.wholphin.ui.playback.scale
import com.github.damontecres.wholphin.ui.rememberPosition
import com.github.damontecres.wholphin.ui.theme.LiquidStyleScope
import com.github.damontecres.wholphin.ui.theme.LocalHomeScreenStyle
import com.github.damontecres.wholphin.ui.theme.LocalLiquidStyle
import com.github.damontecres.wholphin.ui.theme.isAlternative
import com.github.damontecres.wholphin.ui.theme.isLiquid
import com.github.damontecres.wholphin.ui.theme.isSimple
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.ui.util.ScrollToTopBringIntoViewSpec
import com.github.damontecres.wholphin.util.HomeRowLoadingState
import com.github.damontecres.wholphin.util.LoadingState
import kotlinx.coroutines.delay
import org.jellyfin.sdk.model.DateTime
import org.jellyfin.sdk.model.api.BaseItemKind
import timber.log.Timber
import kotlin.math.max
import kotlin.time.Duration

@Composable
fun HomePage(
    preferences: UserPreferences,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    LifecycleStartEffect(Unit) {
        viewModel.init()
        onStopOrDispose { }
    }
    val state by viewModel.state.collectAsState()
    val loading = state.loadingState
    val refreshing = state.refreshState
    val showingCached = state.cachedFor != null
    val homeRows = state.homeRows

    when (val state = loading) {
        is LoadingState.Error -> {
            ErrorMessage(state, modifier)
        }

        LoadingState.Loading,
        LoadingState.Pending,
        -> {
            LoadingPage(modifier)
        }

        LoadingState.Success -> {
            var showContextMenu by remember { mutableStateOf<ContextMenu?>(null) }
            var showPlaylistDialog = rememberAddToPlaylistDialog()
            var overviewDialog by remember { mutableStateOf<ItemDetailsDialogInfo?>(null) }
            var position by rememberPosition()

            val onFocusPosition = remember { { it: RowColumn -> position = it } }
            val currentHomePrefs by rememberUpdatedState(preferences.appPreferences.homePagePreferences)
            val onClickItem =
                remember {
                    { clickedPosition: RowColumn, item: BaseItem ->
                        position = clickedPosition
                        if (currentHomePrefs.clickToPlay &&
                            homeRows.getOrNull(clickedPosition.row)?.isContinueWatchingNextUp == true
                        ) {
                            viewModel.navigationManager.navigateTo(Destination.Playback(item))
                        } else {
                            viewModel.navigationManager.navigateTo(item.destination())
                        }
                    }
                }
            val onLongClickItem =
                remember {
                    { clickedPosition: RowColumn, item: BaseItem ->
                        position = clickedPosition
                        val row =
                            (homeRows.getOrNull(clickedPosition.row) as? HomeRowLoadingState.Success)
                        val canRemoveContinueWatching =
                            row?.rowType is HomeRowConfig.ContinueWatching || row?.rowType is HomeRowConfig.ContinueWatchingCombined
                        val canRemoveNextUp =
                            row?.rowType is HomeRowConfig.NextUp || row?.rowType is HomeRowConfig.ContinueWatchingCombined
                        showContextMenu =
                            ContextMenu.ForBaseItem(
                                fromLongClick = true,
                                item = item,
                                chosenStreams = null,
                                showGoTo = true,
                                showStreamChoices = false,
                                canDelete =
                                    viewModel.canDelete(
                                        item,
                                        preferences.appPreferences,
                                    ),
                                canRemoveContinueWatching = canRemoveContinueWatching,
                                canRemoveNextUp = canRemoveNextUp,
                                actions =
                                    ContextMenuActions(
                                        navigateTo = viewModel.navigationManager::navigateTo,
                                        onClickWatch = viewModel::setWatched,
                                        onClickFavorite = viewModel::setFavorite,
                                        onClickAddPlaylist = showPlaylistDialog::showFor,
                                        onSendMediaInfo = viewModel.serverReportService::sendMediaReportFor,
                                        onDeleteItem = {
                                            viewModel.deleteItem(position, it)
                                        },
                                        onChooseVersion = { _, _ ->
                                            // Not supported on this page
                                        },
                                        onChooseTracks = {
                                            // Not supported on this page
                                        },
                                        onShowOverview = {
                                            overviewDialog = ItemDetailsDialogInfo(it)
                                        },
                                        onClearChosenStreams = {},
                                        onClickRemoveFromNextUp = viewModel::removeFromNextUp,
                                        onClickPlayMusic = viewModel::playMusic,
                                    ),
                            )
                    }
                }
            val onClickPlay =
                remember {
                    { _: RowColumn, item: BaseItem ->
                        viewModel.navigationManager.navigateTo(Destination.Playback(item))
                    }
                }
            val onClickViewMore =
                remember {
                    { _: RowColumn, row: HomeRowLoadingState.Success ->
                        viewModel.navigationManager.navigateTo(
                            Destination.MoreHomeRow(row.title, row.rowType!!, row.items.size),
                        )
                    }
                }

            val interfacePreferences = preferences.appPreferences.interfacePreferences
            // Thorphin: the Simple mode is built around its hero
            val showHero = interfacePreferences.showHomeHero || LocalHomeScreenStyle.current.isSimple
            LaunchedEffect(showHero) {
                // Without the hero there is nothing to tie the backdrop to
                if (!showHero) viewModel.clearBackdrop()
            }
            val cardTrailers = rememberCardTrailers(viewModel.heroTrailerService, interfacePreferences.muteHeroTrailer)
            val trailerOwner = remember { Any() }
            // Thorphin: the Modern and Squared cards draw no trailers, so card trailers must not silence the hero there
            val cardTrailersOn = interfacePreferences.cardTrailers && !LocalHomeScreenStyle.current.isLiquid
            // The hero's trailer only plays while it is shown
            val trailers = cardTrailersOn || (showHero && !interfacePreferences.disableHeroTrailer)
            val cardThemeMusic = interfacePreferences.cardThemeMusic
            // Thorphin: only does something for the Modern and Squared styles
            LiquidStyleScope {
                if (LocalHomeScreenStyle.current.isAlternative) {
                    // Thorphin: Alternative UI, the rows are the catalogues of a Movies-like page
                    LaunchedEffect(Unit) { viewModel.clearBackdrop() }
                    AlternativeHomeContent(
                        homeRows = homeRows,
                        onClickItem = onClickItem,
                        onClickPlay = { item -> onClickPlay(RowColumn(0, 0), item) },
                        preferences = preferences,
                        modifier = modifier,
                    )
                } else {
                    HomePageContent(
                        homeRows = homeRows,
                        position = position,
                        onFocusPosition = onFocusPosition,
                        onClickItem = onClickItem,
                        onLongClickItem = onLongClickItem,
                        onClickPlay = onClickPlay,
                        onClickDetails = { item -> viewModel.navigationManager.navigateTo(item.destination()) },
                        loadingState = refreshing,
                        showingCached = showingCached,
                        showClock = preferences.appPreferences.interfacePreferences.showClock,
                        onUpdateBackdrop = viewModel::updateBackdrop,
                        onPrefetchBackdrops = viewModel::prefetchBackdrops,
                        showLogo = preferences.appPreferences.interfacePreferences.showLogos,
                        showViewMore = true,
                        onClickViewMore = onClickViewMore,
                        showHero = showHero,
                        onTrailerItemChanged =
                            { item: BaseItem? ->
                                viewModel.heroTrailerService.focus(
                                    item,
                                    trailerOwner,
                                    inCard = cardTrailersOn,
                                    trailers = trailers,
                                    themeMusic = cardThemeMusic,
                                )
                            }.takeIf { trailers || cardThemeMusic },
                        cardTrailers = cardTrailers.takeIf { cardTrailersOn },
                        modifier = modifier,
                    )
                }
            }
            overviewDialog?.let { info ->
                ItemDetailsDialog(
                    info = info,
                    showFilePath = false,
                    onDismissRequest = { overviewDialog = null },
                )
            }
            showContextMenu?.let { contextMenu ->
                ContextMenuDialog(
                    onDismissRequest = { showContextMenu = null },
                    getMediaSource = null,
                    contextMenu = contextMenu,
                    preferredSubtitleLanguage = null,
                )
            }
            showPlaylistDialog.Compose()
        }
    }
}

val HomeRowLoadingState?.isContinueWatchingNextUp: Boolean
    get() =
        (this as? HomeRowLoadingState.Success).let { row ->
            row?.rowType is HomeRowConfig.ContinueWatching ||
                row?.rowType is HomeRowConfig.NextUp ||
                row?.rowType is HomeRowConfig.ContinueWatchingCombined
        }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomePageContent(
    homeRows: List<HomeRowLoadingState>,
    position: RowColumn,
    onFocusPosition: (RowColumn) -> Unit,
    onClickItem: (RowColumn, BaseItem) -> Unit,
    onLongClickItem: (RowColumn, BaseItem) -> Unit,
    onClickPlay: (RowColumn, BaseItem) -> Unit,
    showClock: Boolean,
    onUpdateBackdrop: (BaseItem) -> Unit,
    showLogo: Boolean,
    showViewMore: Boolean,
    modifier: Modifier = Modifier,
    loadingState: LoadingState? = null,
    showingCached: Boolean = false,
    listState: LazyListState = rememberLazyListState(),
    takeFocus: Boolean = true,
    showEmptyRows: Boolean = false,
    showHero: Boolean = true,
    onTrailerItemChanged: ((BaseItem?) -> Unit)? = null,
    cardTrailers: CardTrailers? = null,
    onClickDetails: (BaseItem) -> Unit = {},
    onPrefetchBackdrops: ((List<BaseItem>) -> Unit)? = null,
    headerComposable: @Composable (focusedItem: BaseItem?) -> Unit = { focusedItem ->
        if (LocalLiquidStyle.current?.isSimple == true) {
            // Thorphin: the Simple mode
            SimpleHomeHero(
                item = focusedItem,
                showLogo = showLogo,
                onPlay = { focusedItem?.let { onClickPlay(position, it) } },
                onDetails = { focusedItem?.let(onClickDetails) },
                modifier =
                    if (LocalTopNavBarState.current != null) {
                        Modifier
                            .padding(start = HeaderUtils.startPadding, top = 8.dp, bottom = 12.dp)
                            .height(SimpleHeroHeight)
                    } else {
                        HeaderUtils.modifier
                    },
            )
        } else if (LocalLiquidStyle.current != null) {
            // Thorphin: the Modern and Squared home screen styles
            LiquidHomeHero(
                item = focusedItem,
                showLogo = showLogo,
                onPlay = { focusedItem?.let { onClickPlay(position, it) } },
                modifier =
                    if (LocalTopNavBarState.current != null) {
                        Modifier
                            .padding(start = HeaderUtils.startPadding, top = 8.dp, bottom = 20.dp)
                            .height(LiquidHeroHeight)
                    } else {
                        HeaderUtils.modifier
                    },
            )
        } else {
            HomePageHeader(
                item = focusedItem,
                showLogo = showLogo,
                modifier =
                    if (LocalTopNavBarState.current != null) {
                        // The top bar already leaves room above, so the hero can be taller instead
                        Modifier
                            .padding(start = HeaderUtils.startPadding, top = 8.dp, bottom = 20.dp)
                            .height(HeroHeight)
                    } else {
                        HeaderUtils.modifier
                    },
            )
        }
    },
    onClickViewMore: (RowColumn, HomeRowLoadingState.Success) -> Unit = { _, _ -> },
) {
    val focusedItem =
        remember(homeRows, position) {
            (homeRows.getOrNull(position.row) as? HomeRowLoadingState.Success)?.items?.getOrNull(
                position.column,
            )
        }

    val rowFocusRequesters = remember(homeRows.size) { List(homeRows.size) { FocusRequester() } }
    var firstFocused by remember { mutableStateOf(false) }

    val currentPosition by rememberUpdatedState(position)
    val currentOnFocusPosition by rememberUpdatedState(onFocusPosition)
    val currentOnClickPlay by rememberUpdatedState(onClickPlay)

    if (takeFocus) {
        LaunchedEffect(homeRows) {
            if (!firstFocused && homeRows.isNotEmpty()) {
                if (position.row >= 0) {
                    val index = position.row.coerceIn(0, rowFocusRequesters.lastIndex)
                    rowFocusRequesters.getOrNull(index)?.tryRequestFocus()
                    firstFocused = true
                } else {
                    // Waiting for the first home row to load, then focus on it
                    homeRows
                        .indexOfFirstOrNull { it is HomeRowLoadingState.Success && it.items.isNotEmpty() }
                        ?.let {
                            rowFocusRequesters[it].tryRequestFocus()
                            firstFocused = true
                            delay(50)
                            listState.scrollToItem(it)
                        }
                }
            }
        }
    }
    if (showHero) {
        LaunchedEffect(onUpdateBackdrop, focusedItem) {
            focusedItem?.let { onUpdateBackdrop.invoke(it) }
        }
        // Thorphin: once focus rests, the images it may move to next
        if (onPrefetchBackdrops != null) {
            val currentOnPrefetchBackdrops by rememberUpdatedState(onPrefetchBackdrops)
            LaunchedEffect(homeRows, position) {
                delay(PREFETCH_DELAY)
                currentOnPrefetchBackdrops(neighborsOf(homeRows, position))
            }
        }
    }
    // The trailer plays behind the hero or in the focused card, then the theme music
    if (onTrailerItemChanged != null) {
        val currentOnTrailerItemChanged by rememberUpdatedState(onTrailerItemChanged)
        LaunchedEffect(focusedItem?.id) { currentOnTrailerItemChanged(focusedItem) }
        DisposableEffect(Unit) { onDispose { currentOnTrailerItemChanged(null) } }
    }
    LocalTopNavBarState.current?.let { topNavBarState ->
        val currentHomeRows by rememberUpdatedState(homeRows)
        LaunchedEffect(listState) {
            // The bar hides as soon as focus moves down from the first row, rows without items take no space
            snapshotFlow {
                val firstRow =
                    currentHomeRows.indexOfFirstOrNull { it !is HomeRowLoadingState.Success || it.items.isNotEmpty() }
                        ?: 0
                currentPosition.row <= firstRow
            }.collect { topNavBarState.contentAtTop = it }
        }
    }
    Box(modifier = modifier) {
        Column(
            modifier =
                Modifier
                    .focusProperties {
                        onEnter = {
                            rowFocusRequesters.getOrNull(currentPosition.row)?.tryRequestFocus()
                        }
                    }.fillMaxSize(),
        ) {
            if (showHero) {
                val heroTrailerArea = LocalHeroTrailerArea.current
                if (heroTrailerArea != null) {
                    DisposableEffect(heroTrailerArea) { onDispose { heroTrailerArea.bottom = 0f } }
                }
                // The first row's title sits right under the hero, see ItemRowTitle
                val textMeasurer = rememberTextMeasurer()
                val rowTitleStyle = MaterialTheme.typography.titleLarge
                val rowTitleHeight =
                    remember(textMeasurer, rowTitleStyle) {
                        textMeasurer.measure("Continue watching", rowTitleStyle).size.height
                    }
                Box(
                    modifier =
                        if (heroTrailerArea != null) {
                            // Tells the trailer to end level with the bottom of the first row's title
                            Modifier.onGloballyPositioned {
                                heroTrailerArea.bottom = it.boundsInRoot().bottom + rowTitleHeight
                            }
                        } else {
                            Modifier
                        },
                ) {
                    headerComposable.invoke(focusedItem)
                }
            }

            val density = LocalDensity.current
            val spaceAbovePx =
                remember(density) {
                    with(density) {
                        // The size of the row titles & spacing
                        50.dp.toPx()
                    }
                }
            val defaultBringIntoViewSpec = LocalBringIntoViewSpec.current
            CompositionLocalProvider(
                LocalBringIntoViewSpec provides
                    if (LocalLiquidStyle.current != null) {
                        // Thorphin: an eased scroll between the rows in the Modern and Squared styles
                        LiquidBringIntoViewSpec(spaceAbovePx)
                    } else {
                        ScrollToTopBringIntoViewSpec(spaceAbovePx)
                    },
                LocalCardTrailers provides cardTrailers,
            ) {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                    contentPadding =
                        PaddingValues(
                            bottom = Cards.height2x3,
                        ),
                    modifier =
                        Modifier
                            .focusRestorer(),
                ) {
                    itemsIndexed(homeRows) { rowIndex, row ->
                        val rowModifier =
                            Modifier
                                .animateItem(placementSpec = null)
                                .padding(bottom = 8.dp)
                        CompositionLocalProvider(
                            LocalBringIntoViewSpec provides defaultBringIntoViewSpec,
                        ) {
                            when (val r = row) {
                                is HomeRowLoadingState.Loading,
                                is HomeRowLoadingState.Pending,
                                -> {
                                    FocusableItemRow(
                                        title = r.title.getString(),
                                        subtitle = stringResource(R.string.loading),
                                        modifier = rowModifier,
                                    )
                                }

                                is HomeRowLoadingState.Error -> {
                                    FocusableItemRow(
                                        title = r.title.getString(),
                                        subtitle = r.localizedMessage,
                                        isError = true,
                                        modifier = rowModifier,
                                    )
                                }

                                is HomeRowLoadingState.Success -> {
                                    if (row.items.isNotEmpty()) {
                                        val viewOptions = row.viewOptions
                                        ItemRow(
                                            title = row.title.getString(),
                                            items = row.items,
                                            onClickItem =
                                                remember(rowIndex, onClickItem) {
                                                    { index, item ->
                                                        onClickItem.invoke(
                                                            RowColumn(
                                                                rowIndex,
                                                                index,
                                                            ),
                                                            item,
                                                        )
                                                    }
                                                },
                                            onLongClickItem =
                                                remember(rowIndex, onLongClickItem) {
                                                    { index, item ->
                                                        onLongClickItem.invoke(
                                                            RowColumn(rowIndex, index),
                                                            item,
                                                        )
                                                    }
                                                },
                                            modifier =
                                                rowModifier
                                                    .fillMaxWidth()
                                                    .focusGroup()
                                                    .focusRequester(rowFocusRequesters[rowIndex]),
                                            horizontalPadding = viewOptions.spacing.dp,
                                            cardContent = { index, item, cardModifier, onClick, onLongClick ->
                                                val onFocus =
                                                    remember(rowIndex, index) {
                                                        { isFocused: Boolean ->
                                                            if (isFocused) {
                                                                currentOnFocusPosition(
                                                                    RowColumn(
                                                                        rowIndex,
                                                                        index,
                                                                    ),
                                                                )
                                                            }
                                                        }
                                                    }
                                                val onKey =
                                                    remember(item) {
                                                        { event: KeyEvent ->
                                                            if (isPlayKeyUp(event) && item?.type?.playable == true) {
                                                                Timber.v("Clicked play on ${item.id}")
                                                                currentOnClickPlay(
                                                                    currentPosition,
                                                                    item,
                                                                )
                                                                true
                                                            } else {
                                                                false
                                                            }
                                                        }
                                                    }
                                                val liquidStyle = LocalLiquidStyle.current
                                                val focusModifier =
                                                    cardModifier
                                                        .onFocusChanged { onFocus(it.isFocused) }
                                                        .onKeyEvent { onKey(it) }
                                                if (liquidStyle != null) {
                                                    // Thorphin: the Modern and Squared home screen styles
                                                    LiquidHomeCard(
                                                        style = liquidStyle,
                                                        index = index,
                                                        item = item,
                                                        isContinueRow = row.isContinueWatchingNextUp,
                                                        onClick = onClick,
                                                        onLongClick = onLongClick,
                                                        viewOptions = viewOptions,
                                                        modifier = focusModifier,
                                                    )
                                                } else {
                                                    HomePageCardContent(
                                                        index = index,
                                                        item = item,
                                                        onClick = onClick,
                                                        onLongClick = onLongClick,
                                                        viewOptions = viewOptions,
                                                        modifier = focusModifier,
                                                    )
                                                }
                                            },
                                            showViewMore = showViewMore && row.showViewMore,
                                            viewMoreCardContent = { mod ->
                                                HomePageViewMoreCard(
                                                    isEpisode = row.items.last()?.type == BaseItemKind.EPISODE,
                                                    onClick = {
                                                        onClickViewMore.invoke(
                                                            RowColumn(
                                                                rowIndex,
                                                                r.items.size,
                                                            ),
                                                            r,
                                                        )
                                                    },
                                                    onLongClick = {},
                                                    viewOptions = viewOptions,
                                                    modifier =
                                                        mod.onFocusChanged {
                                                            if (it.isFocused) {
                                                                currentOnFocusPosition.invoke(
                                                                    RowColumn(
                                                                        rowIndex,
                                                                        r.items.size,
                                                                    ),
                                                                )
                                                            }
                                                        },
                                                )
                                            },
                                        )
                                    } else if (showEmptyRows) {
                                        FocusableItemRow(
                                            title = r.title.getString(),
                                            subtitle = stringResource(R.string.no_results),
                                            modifier = rowModifier,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        when (loadingState) {
            LoadingState.Pending,
            LoadingState.Loading,
            -> {
                if (showingCached) {
                    // The rows are still the ones from last time, say so until the fresh ones are in. With the top bar
                    // the clock is up there, so this sits level with the first row's title, clear of the cards
                    val end = if (showClock) 40.dp else 20.dp
                    UpdatingIndicator(
                        Modifier
                            .padding(
                                top = if (LocalTopNavBarState.current != null) 0.dp else end,
                                end = end,
                            ).align(Alignment.TopEnd),
                    )
                } else {
                    Box(
                        modifier =
                            Modifier
                                .padding(if (showClock) 40.dp else 20.dp)
                                .size(40.dp)
                                .align(Alignment.TopEnd),
                    ) {
                        CircularProgress(Modifier.fillMaxSize())
                    }
                }
            }

            else -> {}
        }
    }
}

@Composable
private fun UpdatingIndicator(modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier =
            modifier
                .background(
                    MaterialTheme.colorScheme.surface.copy(alpha = .6f),
                    RoundedCornerShape(50),
                ).padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        CircularProgress(Modifier.size(18.dp))
        Text(
            text = stringResource(R.string.updating),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = .85f),
        )
    }
}

@Composable
fun HomePageHeader(
    item: BaseItem?,
    showLogo: Boolean,
    modifier: Modifier = Modifier,
) {
    val isEpisode = item?.type == BaseItemKind.EPISODE
    val title =
        remember(item?.id) {
            when (item?.type) {
                BaseItemKind.EPISODE,
                BaseItemKind.SEASON,
                -> item.data.seriesName

                else -> item?.title
            }
        }
    val subtitle =
        remember(item?.id) {
            when (item?.type) {
                BaseItemKind.SEASON,
                BaseItemKind.EPISODE,
                -> item.name

                else -> null
            }
        }
    HomePageHeader(
        title = title,
        subtitle = subtitle,
        genres = item?.data?.genres,
        overview = item?.data?.overview,
        overviewTwoLines = isEpisode,
        quickDetails = item?.ui?.quickDetails,
        timeRemaining = item?.timeRemainingOrRuntime,
        endsAt = item?.data?.endDate,
        showLogo = showLogo,
        logoImageUrl = rememberLogoUrl(item),
        modifier = modifier,
    )
}

@Composable
fun HomePageHeader(
    title: String?,
    subtitle: String?,
    overview: String?,
    overviewTwoLines: Boolean,
    quickDetails: QuickDetailsData?,
    timeRemaining: Duration?,
    endsAt: DateTime?,
    showLogo: Boolean,
    logoImageUrl: String?,
    modifier: Modifier = Modifier,
    genres: List<String>? = null,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier,
    ) {
        TitleOrLogo(
            title = title,
            logoImageUrl = logoImageUrl,
            showLogo = showLogo,
            modifier = Modifier.fillMaxWidth(.75f),
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier =
                Modifier
                    .fillMaxWidth(.6f),
        ) {
            if (subtitle != null) {
                EpisodeName(subtitle)
            }
            QuickDetails(quickDetails, timeRemaining, endsAt = endsAt)
            if (!genres.isNullOrEmpty()) {
                GenreText(
                    genres = genres,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = .75f),
                    modifier = Modifier,
                )
            }
            val overviewModifier =
                Modifier
                    .padding(0.dp)
                    .height(48.dp + if (!overviewTwoLines) 12.dp else 0.dp)
                    .width(400.dp)
            if (overview.isNotNullOrBlank()) {
                Text(
                    text = overview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = if (overviewTwoLines) 2 else 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = overviewModifier,
                )
            } else {
                Spacer(overviewModifier)
            }
        }
    }
}

/** Height of the [HomePageHeader] when shown below the top navigation bar */
private val HeroHeight = 200.dp

/** Longer than it takes the focused item's own image to start loading */
private const val PREFETCH_DELAY = 400L

/** Thorphin: the items focus can move to next: along the row, mostly forward, and the start of the row below */
internal fun neighborsOf(
    homeRows: List<HomeRowLoadingState>,
    position: RowColumn,
): List<BaseItem> {
    fun itemAt(
        row: Int,
        column: Int,
    ) = (homeRows.getOrNull(row) as? HomeRowLoadingState.Success)?.items?.getOrNull(column)

    if (itemAt(position.row, position.column) == null) return emptyList()
    val nextRow =
        homeRows.indices.firstOrNull { it > position.row && itemAt(it, 0) != null }
    return listOfNotNull(
        itemAt(position.row, position.column + 1),
        nextRow?.let { itemAt(it, 0) },
        itemAt(position.row, position.column + 2),
        itemAt(position.row, position.column - 1),
    )
}

@Composable
fun HomePageCardContent(
    index: Int,
    item: BaseItem?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    viewOptions: HomeRowViewOptions,
    modifier: Modifier,
) {
    when (item?.type) {
        BaseItemKind.GENRE -> {
            GenreCard(
                genreId = item.id,
                name = item.name,
                imageUrl = item.imageUrlOverride,
                onClick = onClick,
                onLongClick = onLongClick,
                modifier = modifier.height(viewOptions.heightDp.dp),
            )
        }

        BaseItemKind.STUDIO -> {
            StudioCard(
                studioId = item.id,
                name = item.name,
                imageUrl = item.imageUrlOverride,
                onClick = onClick,
                onLongClick = onLongClick,
                modifier = modifier.height(viewOptions.heightDp.dp),
            )
        }

        else -> {
            val imageType =
                remember(item, viewOptions) {
                    if (item?.type == BaseItemKind.EPISODE) {
                        viewOptions.episodeImageType.imageType
                    } else {
                        viewOptions.imageType.imageType
                    }
                }
            val coverRatio =
                remember(item, viewOptions) {
                    if (item?.type == BaseItemKind.EPISODE) {
                        viewOptions.episodeAspectRatio.ratio
                    } else {
                        viewOptions.aspectRatio.ratio
                    }
                }
            val coverScale =
                remember(item, viewOptions) {
                    if (item?.type == BaseItemKind.EPISODE) {
                        viewOptions.episodeContentScale.scale
                    } else {
                        viewOptions.contentScale.scale
                    }
                }

            val cardTrailers = LocalCardTrailers.current
            val cardTrailer by rememberCardTrailer(item?.id)
            // Widens to 16:9 only once the trailer plays, so one that fails to start leaves the card alone
            val trailerPlaying = cardTrailer != null && cardTrailers?.playing?.value == true
            val ratio by animateFloatAsState(
                if (trailerPlaying) max(coverRatio, AspectRatios.WIDE) else coverRatio,
                tween(350),
                label = "card_trailer_ratio",
            )
            if (trailerPlaying) {
                LocalItemRowListState.current?.let { KeepGrowingCardInView(it, index) }
            }
            // The cover is cropped rather than stretched while the card widens under the trailer
            val scale = if (cardTrailer != null) ContentScale.Crop else coverScale
            val trailer: (@Composable BoxScope.() -> Unit)? =
                cardTrailer?.let { source ->
                    {
                        TrailerPlayer(
                            trailer = source,
                            heroTrailerService = cardTrailers!!.heroTrailerService,
                            muted = cardTrailers.muted,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            if (viewOptions.showTitles) {
                BannerCardWithTitle(
                    title = item?.title,
                    subtitle = item?.subtitle,
                    item = item,
                    aspectRatio = ratio,
                    imageType = imageType,
                    imageContentScale = scale,
                    cornerText = item?.ui?.episodeUnplayedCornerText,
                    cornerTextAlt = item?.ui?.seasonText,
                    played = item?.data?.userData?.played ?: false,
                    favorite = item?.favorite ?: false,
                    playPercent =
                        item?.data?.userData?.playedPercentage
                            ?: 0.0,
                    onClick = onClick,
                    onLongClick = onLongClick,
                    modifier = modifier,
                    cardHeight = viewOptions.heightDp.dp,
                    useSeriesForPrimary = viewOptions.useSeries,
                    trailer = trailer,
                )
            } else {
                BannerCard(
                    name = item?.data?.seriesName ?: item?.name,
                    item = item,
                    aspectRatio = ratio,
                    imageType = imageType,
                    imageContentScale = scale,
                    cornerText = item?.ui?.episodeUnplayedCornerText,
                    cornerTextAlt = item?.ui?.seasonText,
                    played = item?.data?.userData?.played ?: false,
                    favorite = item?.favorite ?: false,
                    playPercent =
                        item?.data?.userData?.playedPercentage
                            ?: 0.0,
                    onClick = onClick,
                    onLongClick = onLongClick,
                    modifier = modifier,
                    interactionSource = null,
                    cardHeight = viewOptions.heightDp.dp,
                    useSeriesForPrimary = viewOptions.useSeries,
                    trailer = trailer,
                )
            }
        }
    }
}

@Composable
fun HomePageViewMoreCard(
    isEpisode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    viewOptions: HomeRowViewOptions,
    modifier: Modifier,
) {
    val aspectRatio =
        remember(isEpisode, viewOptions) {
            if (isEpisode) {
                viewOptions.episodeAspectRatio
            } else {
                viewOptions.aspectRatio
            }
        }
    ViewMoreCard(
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier,
        aspectRatio = aspectRatio,
        size = DpSize(height = viewOptions.heightDp.dp, width = Dp.Unspecified),
        showTitle = viewOptions.showTitles,
    )
}
