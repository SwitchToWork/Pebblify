package com.pebblify.data.lyrics

import com.pebblify.data.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import okhttp3.Request

/**
 * Lyrics from NetEase Cloud Music — the catalogue to try for J-Pop, K-Pop and C-Pop.
 *
 * Two calls, because NetEase does not answer by name: search for the song, then ask for the
 * lyric by the id the search returned. Its `yrc` field carries per-word timings where it has
 * them and `lrc` carries whole lines where it does not, so a track can arrive either way; both
 * are parsed by [LrcLib.parseLrc], which reads the `[mm:ss.xx]` lines and ignores what it does
 * not understand.
 *
 * Unofficial, and written as a link in the chain rather than a promise: every failure here
 * returns null and the next source is asked. A provider that cannot answer should cost a
 * request and nothing else.
 */
object NetEase {
    private const val BASE = "https://music.163.com/api"
    private const val AGENT = "Mozilla/5.0 (Linux; Android 13) Pebblify"
    private val json = Json { ignoreUnknownKeys = true }

    /** Strips what a YouTube Music title carries that NetEase's search will not match. */
    private val NOISE = Regex(
        """\((?:from|official|lyrics?|audio|video|feat\.?|with|explicit)[^)]*\)|\[[^]]*]""",
        RegexOption.IGNORE_CASE,
    )

    suspend fun lyrics(title: String, artist: String, durationMs: Long): List<LyricLine>? =
        withContext(Dispatchers.IO) {
            val id = searchId(title, artist) ?: return@withContext null
            val body = get("$BASE/song/lyric?id=$id&lv=-1&kv=-1&tv=-1") ?: return@withContext null
            val root = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
                ?: return@withContext null
            // yrc first: it has the words, and a line-level answer from the same host is the
            // fallback rather than the other way round.
            val text = root.string("yrc", "lyric")
                ?: root.string("lrc", "lyric")
                ?: root.string("klyric", "lyric")
                ?: return@withContext null
            LrcLib.parseLrc(text).takeIf { it.isNotEmpty() }
        }

    private fun searchId(title: String, artist: String): String? {
        val query = "${title.clean()} ${artist.clean()}".enc()
        val body = get("$BASE/search/get/web?s=$query&type=1&limit=5") ?: return null
        return runCatching {
            json.parseToJsonElement(body).jsonObject["result"]
                ?.jsonObject?.get("songs")
                ?.jsonArray
                ?.firstOrNull()
                ?.jsonObject
                ?.get("id")
                ?.jsonPrimitive
                ?.long
                ?.toString()
        }.getOrNull()
    }

    private fun get(url: String): String? = runCatching {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", AGENT)
            .header("Referer", "https://music.163.com")
            .header("Accept", "application/json")
            .build()
        Http.client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) null else response.body?.string()
        }
    }.getOrNull()

    /** A nested string field, when it exists and is not blank. */
    private fun JsonObject.string(parent: String, child: String): String? = runCatching {
        this[parent]?.jsonObject?.get(child)?.jsonPrimitive?.content
            ?.takeIf { it.isNotBlank() }
    }.getOrNull()

    private fun String.clean(): String = this
        .replace(NOISE, " ")
        .substringBefore(" | ")
        .replace(Regex("\\s+"), " ")
        .trim()
        .ifBlank { this }

    private fun String.enc(): String = java.net.URLEncoder.encode(this, "UTF-8")
}
