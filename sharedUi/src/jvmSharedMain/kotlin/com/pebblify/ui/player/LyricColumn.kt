package com.pebblify.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.pebblify.data.lyrics.LyricLine

/**
 * Several lyric lines at once, the one being sung lit and the rest behind it.
 *
 * This is the multi-line focus: a single line can only say what is happening now, and a column says
 * what came before and what is coming, the way a lyric sheet does.
 *
 * It is deliberately unlike the version that was tried earlier and was worse than the one-line
 * strip. Three things are different, and each was a fault in that one:
 *
 * 1. **No zoom.** The active line used to scale to 1.06, which grew it past the right edge of its
 *    box and clipped the last word of the line being read. Brightness and weight mark it instead.
 * 2. **A fixed height.** The block used to size itself, so a wrapped line made it taller and it
 *    either clipped or ran into the artist below. [rows] lines of [lineHeight] is a number, and the
 *    box is that number whatever the text does.
 * 3. **Readable neighbours.** The dims are 0.62 and 0.42 rather than 0.5 and 0.24 — the lower pair
 *    was tuned for a full-height sheet on a light ground, and over a dark blurred sleeve it left
 *    one bright line with smudges around it.
 */
@Composable
internal fun LyricColumn(
    lines: List<LyricLine>,
    clock: MutableLongState,
    style: TextStyle,
    ink: Color,
    lineHeight: Dp,
    modifier: Modifier = Modifier,
    /** How many rows the box is, and how many lines are shown. */
    rows: Int = 5,
    /** Which treatment the lines are set in. */
    treatment: LyricStyle = LyricStyle.PLAIN,
    /** How far the sung line's halo spreads; 0 draws none. */
    glowBlur: Float = 0f,
    /** Bounce each new line as it lands. */
    bounceOnChange: Boolean = false,
    /** How large the lines are set, in sp. Required: the surface knows its own space. */
    sizeSp: Float,
) {
    if (lines.isEmpty()) return

    // The same expression the strip uses: clock.longValue is the per-frame reading, and
    // indexOfLast over it is the line being sung. A column that computed the index differently
    // would arrive late in a new shape.
    val activeIndex by remember(lines, clock) {
        derivedStateOf { lines.indexOfLast { it.timeMs <= clock.longValue } }
    }

    // The window is fixed rather than scrolling, so the sung line keeps its place on screen: the
    // words change, the page does not.
    val start = (activeIndex - rows / 2).coerceAtLeast(0)
    val shown = lines.subList(start, (start + rows).coerceAtMost(lines.size))

    Column(
        modifier = modifier
            .fillMaxWidth()
            // The number, not the content: whatever the lines do, the box is the same height.
            .height(lineHeight * rows),
        verticalArrangement = Arrangement.spacedBy(2.dp2()),
    ) {
        shown.forEachIndexed { offset, line ->
            if (line.isGap) return@forEachIndexed
            val index = start + offset
            val active = index == activeIndex
            Text(
                text = line.text,
                color = ink.copy(alpha = if (active) 1f else if (index > activeIndex) 0.62f else 0.42f),
                style = treatment.type(style, sizeSp).copy(
                    // A halo on the sung line only: a bloom behind every row is a page of haloes
                    // with no way to tell which one to read.
                    shadow = if (active && glowBlur > 0f) {
                        androidx.compose.ui.graphics.Shadow(ink, blurRadius = glowBlur)
                    } else {
                        null
                    },
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun Int.dp2() = Dp(this.toFloat())
