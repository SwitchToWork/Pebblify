package com.pebblify.data.lyrics

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Request
import com.pebblify.data.Http

/**
 * Lyrics from Lastwave — a free, key-less provider at clashgram.org.
 *
 * Its `/api/get` is LRCLIB-compatible on purpose, so the request and the response are the
 * shape this app already speaks: title, artist and duration in, `syncedLyrics` out as
 * `[mm:ss.xx]` LRC. The parsing is [LrcLib.parseLrc]'s, which means one LRC reader in the
 * app rather than a second that would drift from it.
 *
 * Line-synced only. Lastwave also publishes word-by-word TTML, but that is a different
 * parser and a different timing model, and this source is here to add a catalogue, not a
 * renderer.
 *
 * It asks for a User-Agent and a credit; the agent is set and the label says whose it is.
 */
object LastWave {
    private const val BASE = "https://clashgram.org/api"
    private const val AGENT = "Pebblify (github.com/SwitchToWork/Pebblify)"
    private val json = Json { ignoreUnknownKeys = true }

    /** Strips the noise a YouTube Music title carries that the exact endpoint won't match. */
    private val NOISE = Regex(
        """\((?:from|official|lyrics?|audio|video|feat\.?|with|explicit)[^)]*\)|\[[^]]*]""",
        RegexOption.IGNORE_CASE,
    )

    suspend fun lyrics(title: String, artist: String, durationMs: Long): List<LyricLine>? =
        withContext(Dispatchers.IO) {
            val cleanTitle = title.clean()
            val url = "$BASE/get?track_name=${cleanTitle.enc()}" +
                "&artist_name=${artist.clean().enc()}" +
                "&duration=${durationMs / 1000}"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", AGENT)
                .header("Accept", "application/json")
                .build()
            runCatching {
                Http.client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use null
                    val body = response.body?.string() ?: return@use null
                    val synced = json.parseToJsonElement(body).jsonObject["syncedLyrics"]
                        ?.jsonPrimitive?.content
                    if (synced.isNullOrBlank()) return@use null
                    LrcLib.parseLrc(synced).takeIf { it.isNotEmpty() }
                }
            }.getOrNull()
        }

    private fun String.clean(): String = this
        .replace(NOISE, " ")
        .substringBefore(" | ")
        .replace(Regex("\\s+"), " ")
        .trim()
        .ifBlank { this }

    private fun String.enc(): String = java.net.URLEncoder.encode(this, "UTF-8")
}
