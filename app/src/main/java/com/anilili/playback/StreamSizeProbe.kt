package com.anilili.playback

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.exoplayer.MetadataRetriever
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.TrackGroupArray
import com.anilili.data.AppGraph
import com.anilili.data.model.StreamItem
import com.anilili.diagnostics.DiagnosticsLog
import com.google.common.util.concurrent.ListenableFuture
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Request

/**
 * Estimates how many bytes a download of [stream] will cost, so the queue can prefer the smallest
 * copy at the same resolution across servers.
 *
 * Progressive files use HTTP HEAD `Content-Length`. HLS uses the highest declared video bitrate
 * times a typical episode length. When neither is available, returns null and the caller ranks
 * with a height-based fallback.
 */
internal object StreamSizeProbe {
    private const val PROBE_TIMEOUT_MS = 12_000L
    /** Typical TV episode length used only for HLS byte estimates. */
    private const val HLS_DURATION_SEC = 1_400L

    suspend fun estimatedBytes(context: Context, stream: StreamItem): Long? {
        return runCatching {
            when {
                stream.isProgressive -> progressiveLength(stream)
                stream.isHls || stream.isDash -> hlsEstimatedBytes(context, stream)
                else -> null
            }
        }.onFailure { error ->
            if (error is CancellationException) throw error
            DiagnosticsLog.throwable(
                "Stream size probe failed host=${hostOf(stream)}",
                error,
            )
        }.getOrNull()?.takeIf { it > 0L }
    }

    private suspend fun progressiveLength(stream: StreamItem): Long? = withContext(Dispatchers.IO) {
        withTimeoutOrNull(PROBE_TIMEOUT_MS) {
            val builder = Request.Builder().url(stream.url).head()
            stream.referer?.takeIf { it.isNotBlank() }?.let {
                builder.header("Referer", it)
                runCatching {
                    val origin = java.net.URI(it).let { u -> "${u.scheme}://${u.host}" }
                    builder.header("Origin", origin)
                }
            }
            stream.headers.forEach { (k, v) -> builder.header(k, v) }
            AppGraph.httpClient.newCall(builder.build()).execute().use { response ->
                if (!response.isSuccessful) return@use null
                response.header("Content-Length")?.toLongOrNull()?.takeIf { it > 0 }
                    ?: response.body?.contentLength()?.takeIf { it > 0 }
            }
        }
    }

    private suspend fun hlsEstimatedBytes(context: Context, stream: StreamItem): Long? {
        val bitrate = peakVideoBitrate(context, stream) ?: return null
        // bitrate is bits/sec; convert to bytes for the typical episode window.
        return (bitrate * HLS_DURATION_SEC) / 8L
    }

    private suspend fun peakVideoBitrate(context: Context, stream: StreamItem): Long? {
        val dataSourceFactory = EpisodeDownloads.probeDataSourceFactory(context, stream)
        val factory = if (stream.isHls) {
            HlsMediaSource.Factory(dataSourceFactory)
        } else {
            DefaultMediaSourceFactory(dataSourceFactory)
        }
        val item = MediaItem.Builder()
            .setUri(stream.url)
            .apply { if (stream.isHls) setMimeType(MimeTypes.APPLICATION_M3U8) }
            .build()
        val groups = withTimeoutOrNull(PROBE_TIMEOUT_MS) {
            MetadataRetriever.retrieveMetadata(factory, item).awaitResult()
        } ?: return null
        return videoBitrates(groups).maxOrNull()
    }

    private fun videoBitrates(groups: TrackGroupArray): List<Long> =
        (0 until groups.length)
            .asSequence()
            .map(groups::get)
            .filter { it.type == C.TRACK_TYPE_VIDEO }
            .flatMap { group ->
                (0 until group.length).asSequence().map { group.getFormat(it).bitrate }
            }
            .filter { it != Format.NO_VALUE && it > 0 }
            .map { it.toLong() }
            .toList()

    private fun hostOf(stream: StreamItem): String =
        runCatching { java.net.URI(stream.url).host }.getOrNull() ?: "unknown"

    private suspend fun <T> ListenableFuture<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
        addListener(
            {
                runCatching { get() }
                    .onSuccess { cont.resume(it) }
                    .onFailure { cont.resumeWithException(it) }
            },
            Runnable::run,
        )
        cont.invokeOnCancellation { cancel(true) }
    }
}
