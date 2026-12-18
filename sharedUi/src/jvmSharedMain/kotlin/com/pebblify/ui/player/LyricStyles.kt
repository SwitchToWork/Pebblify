package com.pebblify.ui.player

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * The lyric treatments this app can set a line in.
 *
 * Mochy-Music has several, and only one of them is portable as type rather than as a renderer: the
 * Metro treatment is a typographic decision — tight tracking, tight leading, and the line aligned
 * where the style says. The others are renderers, or shaders.
 *
 * Rebuilt rather than copied: their MetroLyrics.kt is 891 lines bound to ten of their own classes,
 * and what survives that is the look, not the code.
 */
enum class LyricStyle {
    /** The default: the strip's own type, one line at a time. */
    PLAIN,

    /**
     * Tight and set close, the way a poster is.
     *
     * Negative tracking of half a point, which is what makes a long line read as one shape rather
     * than as a row of words; and leading at 1.08 of the size, where the default is about 1.25, so
     * a wrapped line reads as a block instead of as separate lines.
     */
    METRO,
    ;

    /**
     * This treatment applied to a base style.
     *
     * [sizeSp] has no default on purpose. It used to default to 19f, and every caller took the
     * default, so the column ignored whatever size the surface asked for and drew at 19 no matter
     * what — which is why changing the size setting did nothing when a column was selected.
     */
    fun type(base: TextStyle, sizeSp: Float): TextStyle = when (this) {
        PLAIN -> base.copy(
            fontSize = sizeSp.sp,
            lineHeight = (sizeSp * 1.22f).sp,
        )
        METRO -> base.copy(
            fontSize = sizeSp.sp,
            lineHeight = (sizeSp * 1.08f).sp,
            letterSpacing = (-0.5).sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
