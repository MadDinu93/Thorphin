package com.github.damontecres.wholphin.ui.playback

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.ui.components.TextButton
import com.github.damontecres.wholphin.ui.components.breakableAfterDots
import com.github.damontecres.wholphin.ui.components.friendlyErrorMessage
import com.github.damontecres.wholphin.ui.components.versionTitle
import com.github.damontecres.wholphin.ui.tryRequestFocus
import com.github.damontecres.wholphin.util.LoadingState
import org.jellyfin.sdk.model.api.MediaSourceInfo

/**
 * Shown when nothing could be played: says so in plain words and offers to try again or to pick another version
 */
@Composable
fun PlaybackErrorPage(
    error: LoadingState.Error,
    versions: List<MediaSourceInfo>,
    onRetry: () -> Unit,
    onChooseVersion: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showVersions by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(showVersions) { focusRequester.tryRequestFocus() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        modifier =
            modifier
                .fillMaxSize()
                .background(Color.Black)
                .padding(48.dp),
    ) {
        Text(
            text = stringResource(R.string.playback_error_title),
            color = Color.White,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(friendlyErrorMessage(error.exception) ?: R.string.playback_error_message),
            color = Color.White.copy(alpha = .8f),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 560.dp),
        )
        if (showVersions) {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f, fill = false),
            ) {
                itemsIndexed(versions) { index, version ->
                    TextButton(
                        onClick = { version.id?.let(onChooseVersion) },
                        modifier =
                            Modifier
                                .widthIn(max = 640.dp)
                                .then(if (index == 0) Modifier.focusRequester(focusRequester) else Modifier),
                    ) {
                        Text(
                            text = version.versionTitle.breakableAfterDots(),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                TextButton(
                    stringRes = R.string.try_again,
                    onClick = onRetry,
                    modifier = Modifier.focusRequester(focusRequester),
                )
                if (versions.size > 1) {
                    TextButton(
                        stringRes = R.string.choose_other_version,
                        onClick = { showVersions = true },
                    )
                }
                TextButton(
                    stringRes = R.string.go_back,
                    onClick = onBack,
                )
            }
        }
        // For support: small, since it means nothing to most people
        error.localizedMessage.takeIf { it.isNotBlank() }?.let {
            Text(
                text = it,
                color = Color.White.copy(alpha = .4f),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 640.dp),
            )
        }
    }
}
