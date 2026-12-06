package com.lemon.yingshi.tv.data.repository

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

internal class MacCmsSpeedProbe(client: OkHttpClient) {
    private val probeClient = client.newBuilder()
        .callTimeout(4, TimeUnit.SECONDS)
        .build()

    suspend fun downloadKilobytesPerSecond(url: HttpUrl): Long? {
        val sample = if (url.encodedPath.endsWith(".m3u8", ignoreCase = true)) {
            val entry = playlistEntry(url) ?: return null
            if (entry.isVariant) playlistEntry(entry.url)?.url ?: return null else entry.url
        } else {
            url
        }
        val request = Request.Builder().url(sample)
            .header("Range", "bytes=0-${SAMPLE_BYTES - 1}")
            .header("Accept-Encoding", "identity")
            .build()
        return read(request) { response ->
            val format = response.body?.contentType()
            if (format?.type == "text" || format?.subtype?.contains("json") == true) return@read null
            val source = response.body?.source() ?: return@read null
            val buffer = ByteArray(8 * 1024)
            var bytes = 0
            val startedAt = System.nanoTime()
            while (bytes < SAMPLE_BYTES) {
                val count = source.read(buffer, 0, minOf(buffer.size, SAMPLE_BYTES - bytes))
                if (count == -1) break
                bytes += count
            }
            if (bytes < 16 * 1024) return@read null
            val elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt).coerceAtLeast(1)
            (bytes.toLong() / elapsedMs).coerceAtLeast(1)
        }
    }

    private data class PlaylistEntry(val url: HttpUrl, val isVariant: Boolean)

    private suspend fun playlistEntry(url: HttpUrl): PlaylistEntry? =
        read(Request.Builder().url(url).build()) { response ->
            val lines = response.peekBody(96 * 1024).string().lineSequence()
                .map(String::trim).filter(String::isNotEmpty).toList()
            if (lines.firstOrNull() != "#EXTM3U") return@read null
            val variant = lines.any { it.startsWith("#EXT-X-STREAM-INF:") }
            val path = lines.firstOrNull { !it.startsWith('#') } ?: return@read null
            val resolved = response.request.url.resolve(path) ?: return@read null
            PlaylistEntry(resolved, variant)
        }

    private suspend fun <T> read(request: Request, consume: (Response) -> T?): T? =
        suspendCancellableCoroutine { continuation ->
            val call = probeClient.newCall(request)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) = continuation.resume(null)

                override fun onResponse(call: Call, response: Response) {
                    val value = response.use {
                        if (it.isSuccessful && continuation.isActive) {
                            runCatching { consume(it) }.getOrNull()
                        } else null
                    }
                    continuation.resume(value)
                }
            })
        }

    private companion object {
        const val SAMPLE_BYTES = 512 * 1024
    }
}
