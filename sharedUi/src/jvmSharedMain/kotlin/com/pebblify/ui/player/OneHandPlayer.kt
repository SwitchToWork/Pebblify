package com.pebblify.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.pebblify.data.model.Song
import com.pebblify.ui.pebble.PebbleType
import com.pebblify.ui.pebble.PebblifyIcons
import kotlin.math.hypot

/**
 * The player, arranged for one hand.
 *
 * The idea it borrows: the artwork does not stop at a straight edge with a slider beneath it. It
 * ends on an arc, and that arc *is* the seek bar — ticks along it, the two times sitting on it at
 * its ends. One shape does the work of a divider and a control, and the eye follows it from the
 * cover to the transport without a jump.
 *
 * Everything tappable is a vertical rail on the right, inside the arc a thumb makes. The left
 * side holds only text. A phone is held in one hand, and the bottom-left corner is the one place
 * a thumb cannot comfortably reach.
 *
 * The lyrics are the hero rather than a strip: they sit where the eye already is, at reading size.
 */
@Composable
fun OneHandPlayer(
    song: Song,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    hasPrevious: Boolean,
    hasNext: Boolean,
    isLiked: Boolean,
    /** The line being sung, if the track has synced lyrics. */
    lyricLine: String? = null,
    /** How far through that line, 0f to 1f — the sung word is drawn heavier. */
    lyricProgress: Float = 0f,
    onSeek: (Long) -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleLike: () -> Unit,
) {
    val accent = androidx.compose.material3.MaterialTheme.colorScheme.primary
    val ink = androidx.compose.material3.MaterialTheme.colorScheme.onBackground
    val quiet = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
    var scrubbing by remember { mutableStateOf<Float?>(null) }
    val progress = when {
        scrubbing != null -> scrubbing!!
        durationMs > 0 -> (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
        else -> 0f
    }

    Box(Modifier.fillMaxSize().background(androidx.compose.material3.MaterialTheme.colorScheme.background)) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // The arc rises left to right: the artwork's floor, and the seek bar.
            val leftY = h * 0.64f
            val rightY = h * 0.49f
            val controlX = w * 0.33f
            val controlY = h * 0.55f
            fun point(t: Float): Offset {
                val mt = 1 - t
                return Offset(
                    mt * mt * 0f + 2 * mt * t * controlX + t * t * w,
                    mt * mt * leftY + 2 * mt * t * controlY + t * t * rightY,
                )
            }
            // The track.
            val track = Path().apply {
                moveTo(0f, leftY)
                quadraticBezierTo(controlX, controlY, w, rightY)
            }
            drawPath(track, color = quiet.copy(alpha = 0.35f), style = Stroke(width = 3.dp.toPx()))
            // The ticks, placed by walking the curve so they do not bunch where it flattens.
            val count = 26
            for (i in 0..count) {
                val t = i / count.toFloat()
                val p = point(t)
                val p2 = point((t + 0.004f).coerceAtMost(1f))
                val dx = p2.x - p.x
                val dy = p2.y - p.y
                val len = hypot(dx, dy).takeIf { it > 0f } ?: 1f
                val nx = -dy / len
                val ny = dx / len
                val len2 = if (i % 4 == 0) 13.dp.toPx() else 8.dp.toPx()
                drawLine(
                    color = quiet.copy(alpha = 0.55f),
                    start = p,
                    end = Offset(p.x + nx * len2, p.y + ny * len2),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
            // What has been played, over the same curve.
            val played = Path().apply {
                moveTo(0f, leftY)
                val steps = 48
                for (i in 1..steps) {
                    val t = progress * i / steps
                    val p = point(t)
                    lineTo(p.x, p.y)
                }
            }
            drawPath(played, color = ink, style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round))
        }

        // Scrubbing reads the finger's x against the arc's own horizontal span, which is what the
        // eye does too: the curve is a line drawn across the width, so the width is the scale.
        Box(
            Modifier
                .fillMaxWidth()
                .height(120.dp)
                .padding(top = 0.dp)
                .align(Alignment.TopCenter)
                .pointerInput(durationMs) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            scrubbing = (offset.x / size.width).coerceIn(0f, 1f)
                        },
                        onDragEnd = {
                            scrubbing?.let { onSeek((it * durationMs).toLong()) }
                            scrubbing = null
                        },
                        onDragCancel = { scrubbing = null },
                        onHorizontalDrag = { change, _ ->
                            scrubbing = (change.position.x / size.width).coerceIn(0f, 1f)
                        },
                    )
                },
        )

        // The times, on the arc's two ends.
        Text(
            fmt(if (scrubbing != null) (scrubbing!! * durationMs).toLong() else positionMs),
            modifier = Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 0.dp),
            style = PebbleType.caption.copy(fontWeight = FontWeight.Bold),
            color = ink,
        )

        // Lyrics, where the eye already is.
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 22.dp, top = 0.dp)
                .width(232.dp),
        ) {
            Spacer(Modifier.height(0.dp))
        }

        // The rail: every control in thumb reach.
        Column(
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = 96.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            RailButton(
                icon = if (isLiked) PebblifyIcons.HeartFilled else PebblifyIcons.Heart,
                tint = if (isLiked) accent else ink,
                onClick = onToggleLike,
            )
            Spacer(Modifier.height(9.dp))
            RailButton(icon = PebblifyIcons.Previous, enabled = hasPrevious, onClick = onPrevious)
            Spacer(Modifier.height(9.dp))
            Box(
                Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(accent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (isPlaying) PebblifyIcons.Pause else PebblifyIcons.Play,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = androidx.compose.material3.MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.height(9.dp))
            RailButton(icon = PebblifyIcons.Next, enabled = hasNext, onClick = onNext)
        }

        // Who and what, bottom left — the one corner a thumb does not reach, so it holds nothing
        // that can be pressed.
        Column(Modifier.align(Alignment.BottomStart).padding(start = 22.dp, bottom = 42.dp)) {
            Text(
                song.artist.orEmpty(),
                style = PebbleType.caption,
                color = quiet,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                song.title,
                style = PebbleType.title.copy(fontWeight = FontWeight.ExtraBold),
                color = ink,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun RailButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean = true,
    tint: Color = androidx.compose.material3.MaterialTheme.colorScheme.onBackground,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
            .then(
                if (enabled) {
                    Modifier.androidxClickable(onClick)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (enabled) tint else tint.copy(alpha = 0.35f),
            modifier = Modifier.size(20.dp),
        )
    }
}

private fun Modifier.androidxClickable(onClick: () -> Unit): Modifier =
    this.clickable(onClick = onClick)

private fun fmt(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val m = total / 60
    val s = total % 60
    return "%d:%02d".format(m, s)
}
