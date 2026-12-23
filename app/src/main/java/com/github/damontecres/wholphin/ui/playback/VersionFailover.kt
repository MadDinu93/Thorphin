package com.github.damontecres.wholphin.ui.playback

import androidx.media3.common.PlaybackException
import org.jellyfin.sdk.model.api.MediaSourceInfo
import java.util.UUID

/**
 * Remembers which versions of the item playing have failed, to go on with one that has not been tried yet
 */
class VersionFailover {
    private var itemId: UUID? = null
    private val failed = mutableSetOf<String>()

    /**
     * The version to try after [failedId], or null when there is none left
     *
     * That is the next one in the server's list, since servers that sort their versions put the most similar ones
     * next to each other, and then the ones before it.
     */
    fun next(
        itemId: UUID,
        failedId: String?,
        versions: List<MediaSourceInfo>,
    ): MediaSourceInfo? {
        if (this.itemId != itemId) {
            this.itemId = itemId
            failed.clear()
        }
        failedId?.let(failed::add)
        val position = versions.indexOfFirst { it.id == failedId }
        return (versions.drop(position + 1) + versions.take(position + 1))
            .firstOrNull { version -> version.id != null && version.id !in failed }
    }

    /**
     * Forget the failures, such as when the user wants to try again
     */
    fun reset() {
        itemId = null
        failed.clear()
    }
}

/**
 * Whether the file itself could not be fetched, so asking the server to transcode the same file will not help
 */
internal val PlaybackException.isSourceUnavailable: Boolean
    get() =
        errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ||
            errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ||
            errorCode == PlaybackException.ERROR_CODE_IO_NO_PERMISSION ||
            errorCode == PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE
