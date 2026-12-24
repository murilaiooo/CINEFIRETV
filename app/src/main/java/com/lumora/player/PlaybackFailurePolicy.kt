package com.lumora.player

import androidx.media3.common.PlaybackException
import androidx.media3.datasource.HttpDataSource
import java.net.SocketTimeoutException
import javax.net.ssl.SSLException

internal enum class PlaybackFailure { HTTP_REFUSED, HTTP_MISSING, LIVE_WINDOW, CODEC, DRM, TLS, NETWORK, INVALID_MEDIA, OTHER }

internal object PlaybackFailurePolicy {
    fun classify(error: PlaybackException): PlaybackFailure = classify(error.errorCode, error.cause)

    fun classify(errorCode: Int, cause: Throwable? = null): PlaybackFailure {
        val chain = generateSequence(cause) { it.cause }.take(10).toList()
        val http = chain.filterIsInstance<HttpDataSource.InvalidResponseCodeException>().firstOrNull()?.responseCode
        if (http != null) return when {
            http == 404 || http == 410 -> PlaybackFailure.HTTP_MISSING
            http == 408 || http == 429 || http >= 500 -> PlaybackFailure.NETWORK
            http in 400..499 -> PlaybackFailure.HTTP_REFUSED
            else -> PlaybackFailure.OTHER
        }
        if (chain.any { it is SSLException }) return PlaybackFailure.TLS
        if (chain.any { it is SocketTimeoutException }) return PlaybackFailure.NETWORK
        return when (errorCode) {
            PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW -> PlaybackFailure.LIVE_WINDOW
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            PlaybackException.ERROR_CODE_TIMEOUT -> PlaybackFailure.NETWORK
            in 3000..3999 -> PlaybackFailure.INVALID_MEDIA
            in 4000..4999 -> PlaybackFailure.CODEC
            in 6000..6999 -> PlaybackFailure.DRM
            else -> if (chain.any { it is androidx.media3.common.ParserException }) PlaybackFailure.INVALID_MEDIA
                else PlaybackFailure.OTHER
        }
    }
    fun retrySameSource(error: PlaybackException): Boolean = classify(error) == PlaybackFailure.NETWORK
}
