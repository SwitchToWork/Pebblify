package com.pebblify.data.lyrics

import kotlin.math.abs

/**
 * What two independent lyric sheets for the same song say about each other, and whether a sheet
 * was timed for the recording actually being played.
 *
 * No source is always right — a sheet is timed against one particular recording, and the one
 * being played may be a remaster, a video with an ident on the front, or a sped-up mix. But a
 * second sheet for the same words is a reference: if two of them disagree by a constant, that
 * difference is the offset, and it can be measured instead of guessed at.
 */
object LyricsCalibration {

    /** Below this, two sheets agree to within what a reader can notice. */
    private const val NEGLIGIBLE_MS = 60

    /** How far apart the first and last line's disagreement may be and still be one offset. */
    private const val CONSTANT_TOLERANCE_MS = 120

    /** Too few matched lines is not evidence. */
    private const val MIN_MATCHED = 4

    /**
     * How far a sheet's own length may sit from the track's before it is the wrong version.
     *
     * Two seconds, which is about the length of a label ident or a cold ending.
     */
    private const val VERSION_TOLERANCE_MS = 2_000L

    data class Calibration(
        /** Milliseconds to add to this sheet so it agrees with the reference. */
        val offsetMs: Int,
        /**
         * True when the disagreement grows across the song, which an offset cannot fix — the
         * sheet was timed against a different tempo.
         */
        val drifting: Boolean,
        /** How many lines the two sheets agreed on. */
        val matched: Int,
    )

    /**
     * Compares [candidate] against [reference] and says what would bring it into line.
     *
     * Both lists are in playing order and describe the same words, so they are matched by
     * position rather than by text: a sheet that spells a line differently still marks the same
     * moment, and matching on text would throw those lines away.
     */
    fun measure(
        candidate: List<LyricLine>,
        reference: List<LyricLine>,
    ): Calibration? {
        val timed = candidate.filter { it.timeMs > 0 }
        val against = reference.filter { it.timeMs > 0 }
        val n = minOf(timed.size, against.size)
        if (n < MIN_MATCHED) return null

        val deltas = (0 until n).map { timed[it].timeMs - against[it].timeMs }
        // The median, not the mean: one sheet marking a chorus repeat differently should not
        // drag the number the whole song is shifted by.
        val offset = deltas.sorted()[deltas.size / 2]
        if (abs(offset) < NEGLIGIBLE_MS) return null

        // Constant or growing: compare the front of the song against the back.
        val quarter = (n / 4).coerceAtLeast(1)
        val head = deltas.take(quarter).average()
        val tail = deltas.takeLast(quarter).average()
        val drifting = abs(tail - head) > CONSTANT_TOLERANCE_MS

        return Calibration(offsetMs = -offset.toInt(), drifting = drifting, matched = n)
    }

    /**
     * Whether [lines] were timed for a recording of about [durationMs].
     *
     * A sheet ends where its last line ends, so the last timestamp is the length it was built for.
     * Comparing that with the track being played catches the commonest cause of lyrics that run
     * early or late for a whole song: the sheet is right and the recording is different.
     *
     * A YouTube duration is metadata rather than the audio, so this is evidence to prefer another
     * sheet with — never a reason to throw the timings away.
     */
    fun fitsVersion(lines: List<LyricLine>, durationMs: Long): Boolean {
        if (durationMs <= 0) return true
        val last = lines.lastOrNull { it.timeMs > 0 }?.let { it.sungUntilMs ?: it.timeMs }
            ?: return true
        return abs(last - durationMs) <= VERSION_TOLERANCE_MS
    }
}
