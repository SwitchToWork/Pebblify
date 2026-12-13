package com.pebblify.ui.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pebblify.data.lyrics.LyricLine
import com.pebblify.ui.pebble.PebbleDim
import com.pebblify.ui.pebble.pebble
import kotlinx.coroutines.isActive

/**
 * The whole sheet, with the sung word lit and lifted.
 *
 * Echo's timing with Apple's and ArchiveTune's reading of it: the position is read off the
 * player every frame, so the word that is lit is the word that is playing, and there is no
 * clock of this app's own to drift. Everything on screen — which line is up, which word
 * inside it, how far through that word — comes from that one reading.
 *
 * A word fills as it is sung and lifts as it finishes. A line that is not current sits
 * back, dimmed and slightly smaller, so the eye finds the current one without being told.
 */
@Composable
internal fun EchoLyrics(
    lines: List<LyricLine>,
    positionProvider: () -> Long,
    modifier: Modifier = Modifier,
) {
    if (lines.isEmpty()) return

    var position by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (isActive) {
            withFrameMillis { position = positionProvider() }
        }
    }

    val currentIndex = remember(position, lines) {
        lines.indexOfLast { it.timeMs <= position }.coerceAtLeast(0)
    }

    val listState = rememberLazyListState()
    // Follow the singing, not the finger: the current line is kept a third down the
    // panel so the next two are already visible when they arrive.
    LaunchedEffect(currentIndex) {
        runCatching { listState.animateScrollToItem(currentIndex) }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = PebbleDim.gutter,
            end = PebbleDim.gutter,
            top = 160.dp,
            bottom = 240.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        itemsIndexed(lines) { index, line ->
            val active = index == currentIndex
            // The lift: a small spring, not a jump, so the eye is drawn rather than
            // startled. 1.0 to 1.04 is enough to read as "this one" at arm's length.
            val lift by animateFloatAsState(
                targetValue = if (active) 1.04f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessVeryLow,
                ),
                label = "lineLift",
            )
            val fade by animateFloatAsState(
                targetValue = if (active) 1f else 0.42f,
                animationSpec = tween(320),
                label = "lineFade",
            )
            Text(
                text = lineText(line, if (active) position else -1L),
                fontSize = if (active) 24.sp else 21.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                lineHeight = 32.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .scale(lift)
                    .graphicsLayer { alpha = fade },
            )
        }
    }
}

/**
 * One line, with the sung part filled in and the word being sung glowing.
 *
 * A sheet with word timings gets per-word colour; one with only line timings gets the
 * whole line lit while it is current, which is the best that sheet can honestly support.
 */
@Composable
private fun lineText(line: LyricLine, position: Long): androidx.compose.ui.text.AnnotatedString =
    buildAnnotatedString {
        if (line.words.isEmpty()) {
            withStyle(SpanStyle(color = if (position >= 0) pebble.ink else pebble.muted)) {
                append(line.text)
            }
            return@buildAnnotatedString
        }
        line.words.forEach { word ->
            val sung = position >= 0 && word.startMs <= position
            val singing = sung && position < word.endMs
            val colour = when {
                // The word under the playhead: the accent, and the only bright thing
                // on the line while it lasts.
                singing -> pebble.accentDeep
                sung -> pebble.ink
                else -> pebble.muted
            }
            withStyle(
                SpanStyle(
                    color = colour,
                    fontWeight = if (singing) FontWeight.ExtraBold else FontWeight.SemiBold,
                ),
            ) {
                append(word.text)
            }
            append(" ")
        }
    }
