package com.pebblify.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import com.pebblify.data.lyrics.LyricLine

/**
 * The lyrics as a column, not as one line.
 *
 * A single line can only say what is being sung now. A column says what came before and what is
 * coming, and the eye reads it as a sheet rather than as a caption — which is what this screen
 * showed before it was moved onto the player's one-line strip, and what Mochy-Music's model
 * describes.
 *
 * Each line is placed by its distance from the one being sung: [LyricLineStates] gives it a
 * brightness, a scale and a weight. Nothing here animates on a timer — the states change when the
 * index changes, and the [graphicsLayer] values follow from them, so a paused song is a still
 * picture and a playing one moves with the words.
 *
 * The clock is the same one the strip uses, and the index is taken from it the same way. That
 * matters: the seven faults this screen had with its lyrics all came from computing the index
 * differently to the player, and a column that did it again would arrive late in a new shape.
 */
@Composable
internal fun OneHandLyricColumn(
    lines: List<LyricLine>,
    clock: MutableLongState,
    type: TextStyle,
    /** The ink the lines are set in — the player's own, not the page's. */
    ink: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    /** How many lines to show, centred on the one being sung. */
    // Four, not five. With a two-row wrap allowed, five lines need more height than the gap
    // between the arc and the footer has, and the block was being clipped at the bottom.
    window: Int = 4,
) {
    if (lines.isEmpty()) return

    // The same expression the strip uses, and for the same reason: clock.longValue is the
    // per-frame reading, and indexOfLast over it is the line being sung.
    val activeIndex by remember(lines, clock) {
        derivedStateOf { lines.indexOfLast { it.timeMs <= clock.longValue } }
    }

    // The window is fixed rather than scrolled. A five-line window that moves by one line at a
    // time keeps the sung line in the same place on screen, which is what a reader wants: the
    // words change, the page does not.
    val start = (activeIndex - window / 2).coerceAtLeast(0)
    val shown = lines.subList(start, (start + window).coerceAtMost(lines.size))

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dpOf()),
    ) {
        shown.forEachIndexed { offset, line ->
            val index = start + offset
            if (line.isGap) return@forEachIndexed
            val state = LyricLineStates.of(index, activeIndex)
            val layer = Modifier.graphicsLayer {
                val scale = LyricLineStates.restingScale(state)
                scaleX = scale
                scaleY = scale
                // Left-aligned growth, so a zooming line does not push its own start off the
                // edge it is anchored to.
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                alpha = LyricLineStates.restingAlpha(state)
            }
            if (line.isWordSynced) {
                // The karaoke sweep, which is the animation that makes word-synced sheets worth
                // having: the words fill as they are sung rather than the whole line changing at
                // once. It is the app's own renderer, driven by the same clock.
                SweptLyricLine(
                    line = line,
                    clock = clock,
                    style = type.copy(fontWeight = LyricLineStates.restingWeight(state)),
                    dimAlpha = LyricLineStates.restingAlpha(state),
                    ink = ink,
                    maxLines = 2,
                    rise = false,
                    modifier = layer,
                )
            } else if (state == LyricLineState.ACTIVE) {
                // Only the line being sung blooms. A halo behind every line would be a page of
                // haloes with no way to tell which one to read.
                BloomingLyricLine(
                    text = line.text,
                    style = type.copy(fontWeight = LyricLineStates.restingWeight(state)),
                    color = ink,
                    modifier = layer,
                )
            } else {
                Text(
                    text = line.text,
                    style = type.copy(fontWeight = LyricLineStates.restingWeight(state)),
                    color = ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = layer,
                )
            }
        }
    }
}

/** Kept separate so the spacing reads as a decision rather than a literal. */
private fun Int.dpOf() = androidx.compose.ui.unit.Dp(this.toFloat())
