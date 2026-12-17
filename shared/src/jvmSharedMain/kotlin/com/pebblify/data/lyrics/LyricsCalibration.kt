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

}
