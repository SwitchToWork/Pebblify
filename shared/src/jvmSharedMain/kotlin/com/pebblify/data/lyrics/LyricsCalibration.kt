package com.pebblify.data.lyrics

import kotlin.math.abs

/**
 * What two independent lyric sheets for the same song say about each other.
 *
 * No source is always right — a sheet is timed against one particular recording, and the one
 * being played may be a remaster, a video with an ident on the front, or a sped-up mix. But a
 * second sheet for the same words is a reference: if two of them disagree by a constant, that
 * difference is the offset, and it can be measured instead of guessed at.
 *
 * The distinction that matters is between a shift and a stretch:
 *
 * - Every line out by about the same amount is an **offset**. One number fixes it for the whole
 *   song.
 * - The gap growing from the first line to the last is a **rate** — the sheet was timed against a
 *   different tempo — and no offset can fix it, because correcting the first verse breaks the
 *   last.
 *
 * So both are reported, and [Calibration.offsetMs] is only trusted when the disagreement is
 * constant enough to be one.
 */
object LyricsCalibration {

    /**
     * How far a sheet's own length may sit from the track's before it is the wrong version.
     *
     * Two seconds, which is the tolerance Nuvo uses and is about the length of a label ident or a
     * cold ending. A music video routinely runs longer than the album cut it was timed against —
     * an intro, a spoken outro, a still frame — and past this the timings are not "a little off",
     * they are for a different recording.
     */
    private const val VERSION_TOLERANCE_MS = 2_000L

    /**
     * Whether [lines] were timed for a recording of about [durationMs].
     *
     * A sheet ends where its last line ends, so the last timestamp is the length it was built for.
     * Comparing that with the track being played costs nothing and catches the commonest cause of
     * lyrics that run early or late for a whole song: the sheet is right and the recording is
     * different.
     */
    fun fitsVersion(lines: List<LyricLine>, durationMs: Long): Boolean {
        if (durationMs <= 0) return true
        val last = lines.lastOrNull { it.timeMs > 0 }?.let { it.sungUntilMs ?: it.timeMs }
            ?: return true
        return abs(last - durationMs) <= VERSION_TOLERANCE_MS
    }

    /**
     * The same words with their timing removed, for when nothing fits.
     *
     * Nuvo's rule, and the right one: show the words without timing rather than timing that runs
     * early or late. A reader can follow unsynced lyrics; nobody can follow lyrics that are
     * confidently in the wrong place.
     */
    fun untimed(lines: List<LyricLine>): List<LyricLine> = lines.map { line ->
        if (line.timeMs <= 0) {
            line
        } else {
            line.copy(
                timeMs = 0L,
                sungUntilMs = null,
                words = emptyList(),
                background = line.background?.let { untimed(listOf(it)).first() },
            )
        }
    }

    /** Below this, the two sheets agree to within what a reader can notice. */
    private const val NEGLIGIBLE_MS = 60

    /** How far apart the first and last line's disagreement may be and still be one offset. */
    private const val CONSTANT_TOLERANCE_MS = 120

    /** Too few matched lines is not evidence. */
    private const val MIN_MATCHED = 4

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
     * moment, and matching on text would throw those lines away. The lists are trimmed to the
     * shorter one from the front, because a sheet that opens on a bare timestamp has one line the
     * other does not.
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
}
