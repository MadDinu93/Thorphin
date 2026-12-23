@file:OptIn(markerClass = [UnstableApi::class])

package com.github.damontecres.wholphin.util

import androidx.annotation.OptIn
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.video.MediaCodecVideoRenderer

/**
 * Tries the Dolby Vision decoders first for a Dolby Vision video, even when they do not list its profile.
 *
 * media3 puts a regular HEVC decoder in front of such a decoder, so a forced profile 7 conversion would only ever play
 * as HDR10. The HEVC decoder stays in the list, for when the Dolby Vision decoder cannot be started.
 */
class DolbyVisionFirstVideoRenderer(
    builder: Builder,
) : MediaCodecVideoRenderer(builder) {
    override fun getDecoderInfos(
        mediaCodecSelector: MediaCodecSelector,
        format: Format,
        requiresSecureDecoder: Boolean,
    ): List<MediaCodecInfo> {
        val decoders = super.getDecoderInfos(mediaCodecSelector, format, requiresSecureDecoder)
        return if (format.sampleMimeType == MimeTypes.VIDEO_DOLBY_VISION) {
            decoders.sortedByDescending { it.mimeType == MimeTypes.VIDEO_DOLBY_VISION }
        } else {
            decoders
        }
    }
}
