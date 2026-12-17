package com.pebblify.ui.player

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow

/**
 * A lyric line with a bloom behind it, drawn without shaders.
 *
 * Mochy-Music gets its glow from AGSL — Android 13 and up, and nothing like it exists on the JVM
 * this module also builds for. This is the same idea done in plain Compose: the line is drawn
 * twice underneath itself, wider and fainter each time, so the words sit inside a soft halo
 * rather than on the background.
 *
 * What it is not: a blur. A real blur samples the glyphs' own pixels and would need either a
 * shader or Android 12's RenderEffect, and neither travels to the desktop target. Stacked copies
 * give the same impression at reading size — a bright word with light bleeding off it — and cost
 * three draws instead of a texture pass.
 *
 * Used only for the line being sung. A bloom behind every line would be a page of haloes and no
 * way to tell which one to read.
 */
@Composable
internal fun BloomingLyricLine(
    text: String,
    style: TextStyle,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    maxLines: Int = 2,
    /** How far the halo spreads, as a fraction of the line's size. */
    spread: Float = 0.06f,
) {
    Box(modifier) {
        // Outer halo, then inner, then the word itself. Each is a little smaller and a little
        // stronger, which is what a falloff looks like at this size.
        listOf(2.0f to 0.18f, 1.0f to 0.30f).forEach { (width, alpha) ->
            Text(
                text = text,
                style = style,
                color = color.copy(alpha = alpha),
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.graphicsLayer {
                    scaleX = 1f + spread * width
                    scaleY = 1f + spread * width
                },
            )
        }
        Text(
            text = text,
            style = style,
            color = color,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
