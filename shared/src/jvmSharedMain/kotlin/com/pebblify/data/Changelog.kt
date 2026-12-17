package com.pebblify.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request

/**
 * The changelog, as written.
 *
 * A file on main rather than the body of a release: a change is recorded when it is made, a
 * release when a build is cut, and the notes should not go missing because no build went out.
 *
 * Kept as raw markdown — the page renders the `##` headings and `-` bullets itself, so a new
 * section needs nothing here.
 *
 * It lives in `shared` rather than the Android module because both builds read it: the phone's
 * Update and What's New pages and the desktop's, from one implementation. Moving it was the first
 * step of the desktop stop being a second app.
 */
object Changelog {

    // The branch the app is built from, not main.
    //
    // This read main, where the file does not exist — it was written on pebblify — so every
    // reader got a 404 and the pages said the changelog could not be read. A file the app
    // depends on has to come from the branch the app ships from.
    private const val URL =
        "https://raw.githubusercontent.com/SwitchToWork/Pebblify/pebblify/CHANGELOG.md"

    private val cache = java.util.concurrent.atomic.AtomicReference<String?>(null)

    /** Fetched once per process: the changelog does not change under a running app. */
    suspend fun text(): String? = withContext(Dispatchers.IO) {
        cache.get()?.let { return@withContext it }
        runCatching {
            val request = Request.Builder()
                .url(URL)
                .header("User-Agent", "Pebblify")
                .build()
            Http.client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                response.body?.string()
            }
        }.getOrNull()?.also { cache.set(it) }
    }

    /** One `##` section: a version and its bullets. */
    data class Section(val title: String, val bullets: List<String>)

    /**
     * The document as sections, newest first, in the order the file lists them.
     *
     * The title line and any prose between sections are dropped: a page that shows what changed
     * should show changes, and the paragraph explaining the file is for whoever edits it.
     */
    fun parse(markdown: String): List<Section> {
        val sections = mutableListOf<Section>()
        var title: String? = null
        var bullets = mutableListOf<String>()
        fun flush() {
            title?.let { t -> if (bullets.isNotEmpty()) sections += Section(t, bullets.toList()) }
            bullets = mutableListOf()
        }
        markdown.lineSequence().forEach { line ->
            val trimmed = line.trim()
            when {
                trimmed.startsWith("## ") -> { flush(); title = trimmed.removePrefix("## ").trim() }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") ->
                    bullets += trimmed.drop(2).trim()
            }
        }
        flush()
        return sections
    }
}
