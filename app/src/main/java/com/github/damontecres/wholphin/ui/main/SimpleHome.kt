package com.github.damontecres.wholphin.ui.main

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.github.damontecres.wholphin.R
import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.components.TitleOrLogo
import com.github.damontecres.wholphin.ui.components.rememberLogoUrl
import com.github.damontecres.wholphin.ui.formatDuration
import com.github.damontecres.wholphin.ui.isNotNullOrBlank
import com.github.damontecres.wholphin.ui.roundMinutes
import com.github.damontecres.wholphin.ui.seasonEpisode
import com.github.damontecres.wholphin.ui.theme.LiquidColors
import com.github.damontecres.wholphin.ui.timeRemaining
import com.github.damontecres.wholphin.ui.util.simplePictureLabel
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.extensions.ticks
import kotlin.time.Duration

/** Height of [SimpleHomeHero] below the top bar, which leaves room for all of the first row */
val SimpleHeroHeight = 244.dp

/** What can be played from the hero, a genre or a collection only has details */
private val playableFromHero =
    setOf(
        BaseItemKind.MOVIE,
        BaseItemKind.EPISODE,
        BaseItemKind.SEASON,
        BaseItemKind.SERIES,
        BaseItemKind.VIDEO,
        BaseItemKind.MUSIC_VIDEO,
        BaseItemKind.TV_CHANNEL,
        BaseItemKind.PROGRAM,
        BaseItemKind.RECORDING,
    )

/**
 * The hero of the Simple mode: the title, one line of facts, a short description and what can be done with it, in words
 */
@Composable
fun SimpleHomeHero(
    item: BaseItem?,
    showLogo: Boolean,
    onPlay: () -> Unit,
    onDetails: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Crossfade(
            targetState = item,
            animationSpec = tween(300),
            label = "simple_hero",
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { shown ->
            SimpleHeroText(shown, showLogo)
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(vertical = 4.dp),
        ) {
            if (item == null || item.type in playableFromHero) {
                val resume = item != null && item.playbackPosition > Duration.ZERO
                HeroButton(
                    text = stringResource(if (resume) R.string.continue_string else R.string.play),
                    icon = Icons.Default.PlayArrow,
                    onClick = onPlay,
                    primary = true,
                )
            }
            HeroButton(
                text = stringResource(R.string.hero_details),
                icon = Icons.Default.Info,
                onClick = onDetails,
            )
        }
    }
}

@Composable
private fun SimpleHeroText(
    item: BaseItem?,
    showLogo: Boolean,
) {
    if (item == null) return
    val resources = LocalResources.current
    val isEpisode = item.type == BaseItemKind.EPISODE || item.type == BaseItemKind.SEASON
    val facts =
        remember(item, resources) {
            val inProgress = item.playbackPosition > Duration.ZERO
            val time =
                if (inProgress) {
                    item.data.timeRemaining
                        ?.roundMinutes
                        ?.let { resources.getString(R.string.time_left, resources.formatDuration(it)) }
                } else {
                    item.data.runTimeTicks
                        ?.ticks
                        ?.roundMinutes
                        ?.takeIf { it > Duration.ZERO }
                        ?.let { resources.formatDuration(it) }
                }
            listOfNotNull(
                if (isEpisode) item.data.seasonEpisode else item.data.productionYear?.toString(),
                time,
                item.simplePictureLabel,
            ).joinToString("  ·  ")
        }
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Bottom),
        modifier = Modifier.fillMaxSize().padding(bottom = 12.dp),
    ) {
        TitleOrLogo(
            title = if (isEpisode) item.data.seriesName else item.title,
            logoImageUrl = rememberLogoUrl(item),
            showLogo = showLogo,
            modifier = Modifier.fillMaxWidth(.5f).heightIn(max = 72.dp),
        )
        if (isEpisode && item.name.isNotNullOrBlank()) {
            Text(
                text = item.name.orEmpty(),
                color = LiquidColors.TextPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(.5f),
            )
        }
        if (facts.isNotBlank()) {
            Text(
                text = facts,
                color = LiquidColors.TextPrimary,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
            )
        }
        val overview = item.data.overview
        if (overview.isNotNullOrBlank()) {
            Text(
                text = overview,
                color = LiquidColors.TextSecondary,
                fontSize = 15.sp,
                lineHeight = 21.sp,
                maxLines = if (isEpisode) 2 else 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(.5f),
            )
        }
    }
}
