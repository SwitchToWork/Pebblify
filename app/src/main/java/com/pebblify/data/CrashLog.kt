package com.pebblify.data

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.provider.MediaStore

/**
 * The last uncaught exception, written to a file the listener can send.
 *
 * Pebblify has no crash reporting and no telemetry, and it is not getting any — but
 * "it crashed" with nothing attached is a report nobody can act on, and a
 * desktop-side reader is not available to everyone. So the stack goes to a file
 * in the app's own storage, where it stays until it is read or overwritten. It
 * leaves the phone only if the listener chooses to send it.
 *
 * ## Why the previous handler is still called
 *
 * Android's default handler is what shows "Pebblify keeps stopping" and what tells
 * the system an app died. Swallowing it would leave a process that has crashed
 * and does not know it, so the chain is kept: this writes first, then hands the
 * exception on.
 *
 * Writing is best-effort throughout. A crash handler that throws replaces a
 * diagnosable crash with a mystery, and the file is worth less than the app's
 * own fatal path.
 */
object CrashLog {

    const val FILE_NAME = "crash.txt"

    /**
     * How much of the file is kept.
     *
     * Older entries are dropped off the front when it overflows, so the crash a
     * listener just had is always in there and the file cannot grow without
     * bound on a device nobody ever reads it on.
     */
    private const val MAX_BYTES = 256L * 1024

    @Volatile
    private var installed = false

    /** The file the last crash was written to, whether or not anything is in it. */
    fun file(context: Context): File = File(context.filesDir, FILE_NAME)

    /** Everything recorded so far, or null when there is nothing. */
    fun read(context: Context): String? =
        runCatching { file(context).takeIf { it.isFile }?.readText() }.getOrNull()

    /**
     * Records every uncaught exception from here on.
     *
     * Idempotent: [BitChordApplication] calls it once at startup, and a second
     * call would otherwise chain this handler to itself and recurse.
     */
    fun install(context: Context) {
        if (installed) return
        installed = true
        val application = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { write(application, thread, error) }
            // The system's own handler, kept for the reason the class note gives.
            previous?.uncaughtException(thread, error)
        }
    }

    private fun write(context: Context, thread: Thread, error: Throwable) {
        val when_ = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val report = buildString {
            append("=== ").append(when_).append("  thread=").append(thread.name).append('\n')
            val trace = java.io.StringWriter()
            error.printStackTrace(java.io.PrintWriter(trace))
            append(trace.toString())
            append('\n')
        }
        val target = file(context)
        val existing = runCatching { if (target.isFile) target.readText() else "" }.getOrDefault("")
        val combined = existing + report
        val kept = if (combined.length > MAX_BYTES) {
            combined.takeLast(MAX_BYTES.toInt())
        } else {
            combined
        }
        target.writeText(kept)
        // And a copy where a person can find it. The internal file stays because it is the one
        // the notification reads and the one that cannot fail; Downloads is for when the app
        // cannot be opened at all, which is exactly what a crash is.
        saveToDownloads(context, kept)
    }

    /**
     * Writes the same text to the phone's Downloads folder.
     *
     * Two paths because the platform changed: from Android 10 the Downloads collection is written
     * through MediaStore and needs no permission at all, and before that it is a plain file in the
     * public directory, which does need one. When neither works the internal copy is still there,
     * so a crash is never lost — it is only harder to find.
     */
    private fun saveToDownloads(context: Context, text: String) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, FILE_NAME)
                    put(MediaStore.Downloads.MIME_TYPE, "text/plain")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = context.contentResolver
                    .insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return@runCatching
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(text.toByteArray())
                }
            } else {
                val dir = Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS,
                )
                if (dir != null && (dir.isDirectory || dir.mkdirs())) {
                    File(dir, FILE_NAME).writeText(text)
                }
            }
        }
    }
}
