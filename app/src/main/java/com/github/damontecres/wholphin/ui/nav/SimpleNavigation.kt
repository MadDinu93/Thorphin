package com.github.damontecres.wholphin.ui.nav

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.services.NavDrawerItemState
import com.github.damontecres.wholphin.services.destination
import com.github.damontecres.wholphin.ui.ifElse
import com.github.damontecres.wholphin.ui.main.settings.Library
import org.jellyfin.sdk.model.api.CollectionType

/** Libraries which are neither movies nor shows, so nothing else in the menu of the Simple mode leads to them */
private val simpleLibraryTypes = setOf(CollectionType.LIVETV, CollectionType.MUSIC, CollectionType.HOMEVIDEOS)

internal val NavDrawerItemState.simpleLibraries: List<Library>
    get() = allLibraries.filter { it.collectionType in simpleLibraryTypes && !it.isRecordingFolder }

/**
 * The tabs of the Simple mode: the same few on every server, however many libraries it has. Live TV, music and home
 * videos get a tab when the server has them.
 */
@Composable
internal fun SimpleNavTabs(
    destination: Destination,
    state: NavDrawerItemState,
    viewModel: NavDrawerViewModel,
    onClearBackdrop: () -> Unit,
    homeFocusRequester: FocusRequester,
    selectedFocusRequester: FocusRequester,
) {
    val navigation = viewModel.navigationManager
    val focusModifier = { selected: Boolean -> Modifier.ifElse(selected, Modifier.focusRequester(selectedFocusRequester)) }

    TopNavTab(
        text = stringResource(R.string.home),
        selected = destination is Destination.Home,
        onClick = {
            if (destination is Destination.Home) {
                navigation.reloadHome()
                onClearBackdrop()
            } else {
                navigation.goToHome()
            }
        },
        icon = Icons.Default.Home,
        modifier = Modifier.focusRequester(homeFocusRequester).then(focusModifier(destination is Destination.Home)),
    )
    if (state.nowPlayingEnabled) {
        TopNavTab(
            text = stringResource(R.string.now_playing),
            selected = false,
            onClick = { navigation.navigateTo(Destination.NowPlaying) },
            icon = Icons.Default.PlayArrow,
        )
    }

    // The bar draws these without their icons
    val page: @Composable (String, Destination) -> Unit = { text, target ->
        TopNavTab(
            text = text,
            selected = destination == target,
            onClick = { navigation.navigateToFromDrawer(target) },
            icon = Icons.Default.PlayArrow,
            modifier = focusModifier(destination == target),
        )
    }
    page(stringResource(R.string.movies_title), Destination.AllMovies)
    page(stringResource(R.string.tv_shows_title), Destination.AllSeries)
    val libraries = remember(state.allLibraries) { state.simpleLibraries }
    libraries.forEach { page(it.name, it.destination()) }
    TopNavTab(
        text = stringResource(R.string.search),
        selected = destination is Destination.Search,
        onClick = { navigation.navigateToFromDrawer(Destination.Search()) },
        icon = Icons.Default.Search,
        modifier = focusModifier(destination is Destination.Search),
    )
    TopNavTab(
        text = stringResource(R.string.my_list),
        selected = destination == Destination.Favorites,
        onClick = { navigation.navigateToFromDrawer(Destination.Favorites) },
        icon = Icons.Default.Favorite,
        modifier = focusModifier(destination == Destination.Favorites),
    )
}
