package com.pebblify.ui.onboarding

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.graphics.shapes.RoundedPolygon
import androidx.compose.material3.Icon
import androidx.graphics.shapes.toPath
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The setup hero: a shape of its own for each step, turning slowly behind the step's mark.
 *
 * Ported from the app this was modelled on, where every step of setup gets a different
 * polygon — a soft burst to open, a clover for taste, a twelve-sided cookie to close — so
 * moving forward feels like turning a page rather than filling a form. The shape is the
 * step's identity; the icon inside it is what the step is about.
 *
 * The turn is slow and linear on purpose. A spring here would draw the eye to the motion
 * rather than to the words under it, and this is the one screen where the words matter most.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun setupShape(step: Int): RoundedPolygon = when (step % 7) {
    0 -> MaterialShapes.SoftBurst
    1 -> MaterialShapes.Clover4Leaf
    2 -> MaterialShapes.Cookie9Sided
    3 -> MaterialShapes.Cookie6Sided
    4 -> MaterialShapes.Sunny
    5 -> MaterialShapes.Cookie4Sided
    else -> MaterialShapes.Cookie12Sided
}.normalized()

/**
 * The hero, drawn.
 *
 * [size] is the whole hero; the icon sits at [HERO_ICON_SHARE] of it, which is the ratio the
 * source uses and the one where the mark reads clearly without crowding the shape's edges.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        // The shape, filled with the page's own accent at a low alpha so it reads as a
        // watermark behind the mark rather than as a button.
        androidx.compose.foundation.Canvas(Modifier.size(size).rotate(turn)) {
            val path = setupShape(step).toPath()
            drawPath(
                path = path,
                brush = Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = 0.20f),
                        accent.copy(alpha = 0.06f),
                    ),
                ),
            )
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Onb.Ink,
            modifier = Modifier.size(size * HERO_ICON_SHARE),
        )
    }
}

/** How much of the hero the mark takes, from the source. */
private const val HERO_ICON_SHARE = 0.44f
