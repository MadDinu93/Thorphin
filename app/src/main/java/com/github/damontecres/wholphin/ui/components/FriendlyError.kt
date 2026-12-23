package com.github.damontecres.wholphin.ui.components

import androidx.annotation.StringRes
import androidx.media3.common.PlaybackException
import com.github.damontecres.wholphin.R
import org.jellyfin.sdk.api.client.exception.InvalidStatusException
import org.jellyfin.sdk.api.client.exception.TimeoutException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * What went wrong and what to do about it, in words that need no technical knowledge. Null when [error] is not one that
 * can be explained.
 */
@StringRes
fun friendlyErrorMessage(error: Throwable?): Int? {
    // At most a few levels deep, in case an exception is its own cause
    for (cause in generateSequence(error) { it.cause }.take(8)) {
        when (cause) {
            is InvalidStatusException -> {
                return when (cause.status) {
                    401 -> R.string.error_signed_out
                    403 -> R.string.error_not_allowed
                    404 -> R.string.error_not_found
                    else -> R.string.error_server_problem
                }
            }

            is TimeoutException,
            is ConnectException,
            is NoRouteToHostException,
            is SocketTimeoutException,
            is UnknownHostException,
            -> {
                return R.string.error_server_unreachable
            }

            is PlaybackException -> {
                when (cause.errorCode) {
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
                    -> return R.string.error_server_unreachable

                    PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
                    PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
                    -> return R.string.error_file_unavailable

                    in DECODER_ERRORS -> return R.string.error_not_supported_by_tv
                }
            }
        }
    }
    return null
}

/** Media3 numbers its decoding errors 4001 and up */
private val DECODER_ERRORS = 4000..4999
