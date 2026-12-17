package com.pebblify.ui.onboarding

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The setup hero: a shape of its own for each step, turning slowly behind the step's mark.
 *
 * Modelled on the setup this app was drawn from, where every step gets a different polygon so
 * moving forward feels like turning a page rather than filling a form. The shape is the
 * step's identity; the icon inside it is what the step is about.
 *
 * The polygons are drawn here rather than taken from MaterialShapes, because that API is not
 * in this project's Compose version — and a regular n-gon with a soft corner is a dozen lines
 * of trigonometry, which is cheaper than a dependency bump for a decoration.
 *
 * The turn is slow and linear on purpose: a spring would draw the eye to the motion instead
 * of the words under it, and this is the one screen where the words matter most.
 */
internal fun setupSides(step: Int): Int = when (step % 7) {
    0 -> 9      // welcome — a soft burst
    1 -> 4      // taste — a clover
    2 -> 9
    3 -> 6
    4 -> 12
    5 -> 4
    else -> 12  // ready — the last page
}

/** How much of the hero the mark takes. */
private const val HERO_ICON_SHARE = 0.44f

/**
 * The hero, drawn.
 *
 * [size] is the whole hero; the icon sits at [HERO_ICON_SHARE] of it, which is the ratio the
 * source uses and the one where the mark reads clearly without crowding the shape's edges.
 */
@Composable
internal fun SetupHero(
    step: Int,
    icon: ImageVector,
    size: Dp = 92.dp,
) {
    val turn by rememberInfiniteTransition(label = "heroTurn").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24_000, easing = LinearEasing),
        ),
        label = "heroTurn",
    )
    // Read here, not inside the draw lambda: Onb.Accent is a composable getter and the
    // canvas draws outside composition.
    val accent = Onb.Accent
    val ink = Onb.Ink
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size).rotate(turn)) {
            val sides = setupSides(step)
            val radius = this.size.minDimension / 2f
            val path = Path()
            for (i in 0 until sides) {
                val angle = (2.0 * PI * i / sides) - (PI / 2.0)
                val x = center.x + (radius * cos(angle)).toFloat()
                val y = center.y + (radius * sin(angle)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(
                path = path,
                brush = Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.20f), accent.copy(alpha = 0.06f)),
                    start = Offset.Zero,
                    end = Offset(this.size.width, this.size.height),
                ),
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ink,
            modifier = Modifier.size(size * HERO_ICON_SHARE),
        )
    }
}
