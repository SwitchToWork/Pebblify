package com.pebblify.ui.player

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * How a lyric line rests, by where it sits relative to the one being sung.
 *
 * A port of the model Mochy-Music uses for its scrolling lyrics, and the reason it is worth
 * having: a single line can only say what is being sung now. A column says what came before and
 * what is coming, and the eye reads it as a sheet rather than as a caption.
 *
 * Its glow is AGSL shader code — Android 13 and up, and nothing like it exists on the JVM target
 * this module also builds for — so the bloom is not here. What is here is the part that makes the
 * column legible: how far each line dims, how much it shrinks, and how heavy it is set.
 */
enum class LyricLineState {
    /** Being sung. */
    ACTIVE,
    /** Not yet reached. */
    UPCOMING,
    /** Already sung. */
    PAST,
    /** Anything else: before the first line, after the last. */
    DEFAULT,
}

object LyricLineStates {

    /**
     * Which state a line is in, given the index being sung.
     *
     * One line either side of the active one is still lit enough to read; past that a line is
     * history, and history is dim.
     */
    fun of(index: Int, activeIndex: Int): LyricLineState = when {
        index == activeIndex -> LyricLineState.ACTIVE
        index > activeIndex -> LyricLineState.UPCOMING
        index < activeIndex -> LyricLineState.PAST
        else -> LyricLineState.DEFAULT
    }

    /** How bright a line rests. The active line is the only one at full strength. */
    fun restingAlpha(state: LyricLineState): Float = when (state) {
        LyricLineState.ACTIVE -> 1f
        // Raised from Mochy's 0.5 / 0.24 / 0.38. Those are tuned for a full-height sheet on a
        // white-ish ground; over a dark blurred sleeve at this size the past and future lines
        // were barely there, so the column read as one bright line with smudges around it.
        LyricLineState.UPCOMING -> 0.66f
        LyricLineState.PAST -> 0.46f
        LyricLineState.DEFAULT -> 0.56f
    }

    /**
     * How big a line rests.
     *
     * The sung line is a little larger than the rest — 1.06 against 0.93 — which is what makes a
     * column read as one line moving forward rather than several lines of equal weight.
     */
    fun restingScale(state: LyricLineState): Float = when (state) {
        // 1.0 for every state, against Mochy's 1.06 for the sung line.
        //
        // The zoom was clipping the sung line: it grows to the right of a box that already ends
        // 96dp short of the rail, so the longest line — the one you are actually reading — lost
        // its last word with no ellipsis to say so. Size is doing no work here that brightness
        // and weight are not already doing, and it costs the end of the line.
        LyricLineState.ACTIVE -> 1f
        LyricLineState.UPCOMING -> 1f
        LyricLineState.PAST -> 1f
        LyricLineState.DEFAULT -> 1f
    }

    /** How heavy a line is set: sung lines carry more than waiting ones. */
    fun restingWeight(state: LyricLineState): FontWeight = when (state) {
        LyricLineState.ACTIVE -> FontWeight.ExtraBold
        else -> FontWeight.Bold
    }

    /**
     * The room a line leaves either side of the column.
     *
     * The zoom has to have somewhere to grow into, or the sung line clips against the edge of the
     * box exactly when it is largest.
     */
    val lineHorizontalPadding = 4.dp

    /** How much a line is inset from the top of its row. */
    val lineTopInset = 16.dp
}
