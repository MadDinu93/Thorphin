package com.github.damontecres.wholphin.ui.util

import com.github.damontecres.wholphin.data.model.BaseItem
import com.github.damontecres.wholphin.ui.isNotNullOrBlank
import com.github.damontecres.wholphin.util.languageName
import org.jellyfin.sdk.model.api.BaseItemDto
import org.jellyfin.sdk.model.api.BaseItemKind
import org.jellyfin.sdk.model.api.MediaStream
import org.jellyfin.sdk.model.api.MediaStreamType
import org.jellyfin.sdk.model.api.VideoRangeType
import java.time.LocalDate

/*
 * The words of the Simple mode: what a viewer sees or hears, without codecs and formats
 */

/** For example "4K · Dolby Vision", null when there is nothing worth telling */
fun simplePictureLabel(video: MediaStream?): String? {
    if (video == null) return null
    val width = video.width ?: 0
    val height = video.height ?: 0
    val quality =
        when {
            width > 2560 || height > 1440 -> "4K"
            width > 1280 || height > 962 -> "Full HD"
            width > 1024 || height > 576 -> "HD"
            else -> null
        }
    val range =
        when (video.videoRangeType) {
            VideoRangeType.HDR10,
            VideoRangeType.HDR10_PLUS,
            VideoRangeType.HLG,
            VideoRangeType.DOVI_INVALID,
            -> "HDR"

            VideoRangeType.UNKNOWN,
            VideoRangeType.SDR,
            null,
            -> null

            else -> "Dolby Vision"
        }
    return listOfNotNull(quality, range).joinToString(" · ").ifBlank { null }
}

/** For example "English · Dolby Atmos", null when neither the language nor the kind of sound is known */
fun simpleSoundLabel(
    audio: MediaStream?,
    surround: String,
): String? {
    if (audio == null) return null
    val atmos = listOf(audio.profile, audio.displayTitle).any { it?.contains("atmos", ignoreCase = true) == true }
    val sound =
        when {
            atmos -> "Dolby Atmos"
            (audio.channels ?: 0) > 2 -> surround
            else -> null
        }
    return listOfNotNull(simpleLanguage(audio.language), sound).joinToString(" · ").ifBlank { null }
}

/** The name of the language, null when the file does not say */
fun simpleLanguage(code: String?): String? = code?.takeIf { it.isNotNullOrBlank() && it != "und" }?.let(::languageName)

/** The picture quality of an item from a row, as far as the server sent its streams along */
val BaseItem.simplePictureLabel: String?
    get() =
        simplePictureLabel(
            (data.mediaStreams ?: data.mediaSources?.firstOrNull()?.mediaStreams)
                ?.firstOrNull { it.type == MediaStreamType.VIDEO },
        )

private const val NEW_DAYS = 30L

/**
 * Whether it came out in the last month and was not watched yet. Goes by the release and not by when it was added,
 * a server which was just set up has only just added everything.
 */
fun isNewRelease(
    item: BaseItemDto,
    today: LocalDate = LocalDate.now(),
): Boolean {
    if (item.type != BaseItemKind.MOVIE && item.type != BaseItemKind.SERIES && item.type != BaseItemKind.EPISODE) return false
    val userData = item.userData
    if (userData?.played == true || (userData?.playedPercentage ?: 0.0) > 0.0) return false
    val released = item.premiereDate?.toLocalDate() ?: return false
    return released <= today && released > today.minusDays(NEW_DAYS)
}
