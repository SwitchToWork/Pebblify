package com.pebblify.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import com.pebblify.ui.theme.rememberArtworkPalette
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.zIndex
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Brush
import com.pebblify.data.lyrics.LyricLine
import com.pebblify.playback.PlaybackPosition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.clipToBounds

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
    /** The same line as an object, which is what the animation needs. */
    lyricLineObject: LyricLine? = null,
    /** The playhead the lyric clock runs on. */
    position: PlaybackPosition,
    onSeek: (Long) -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleLike: () -> Unit,
    /** Carries the player's own gestures — the horizontal fling that skips tracks. */
    modifier: Modifier = Modifier,
) {
    // From the sleeve, at run time, like every other surface in the app.
    //
    // These were Material's scheme, which is why the play button came out blue on a record whose
    // cover is lilac and green. The palette reads the artwork once and hands back the colours the
    // rest of the app is already using for this track.
    val palette = rememberArtworkPalette(imageUrl = song.thumbnailUrl)
    val accent = palette.accent
    val ink = palette.onBackground
    val quiet = palette.onBackgroundVariant
    val page = palette.background
    val rail = palette.elevated
    // The glyph on the accent: whichever of black or white this record's accent can carry.
    val onAccent = if (accent.red * 0.299f + accent.green * 0.587f + accent.blue * 0.114f > 0.55f) {
        Color.Black
    } else {
        Color.White
    }
    var scrubbing by remember { mutableStateOf<Float?>(null) }
    // The playhead arrives about twice a second, so a bar drawn straight from it moves in steps.
    //
    // Between readings the track is still playing, and the eye can see that it is: the bar should
    // be sliding, not ticking. A linear tween over one reporting interval carries it from the last
    // reading to the new one at the rate the music is actually going, which is why it is linear —
    // any easing would make the bar breathe in and out of the beat.
    val reported = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val glided by animateFloatAsState(
        targetValue = reported,
        animationSpec = tween(durationMillis = 480, easing = LinearEasing),
        label = "arcProgress",
    )
    val progress = scrubbing ?: glided

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(page)
            // No status-bar inset on the root: the full player runs its artwork under the
            // status bar, and insetting here left a band of flat page colour above the picture
            // that the normal mode does not have. Nothing in this layout sits high enough to go
            // under the clock — the arc is at 0.64 of the height and the labels clear it.
    ) {
        val w = maxWidth
        val h = maxHeight
        // The arc, in dp, so the drawing, the touch and the labels all agree on where it is.
        val leftY = h * 0.64f
        val rightY = h * 0.49f
        // The arc in pixels, from the screen's height — not the image's. A Shape is asked to
        // draw inside its own bounds, and the arc is measured against the whole screen, so the
        // cover is clipped with a path instead.
        val density = LocalDensity.current
        val arcLeftPx = with(density) { leftY.toPx() }
        val arcRightPx = with(density) { rightY.toPx() }
        val arcCtrlXPx = with(density) { (w * 0.33f).toPx() }
        val arcCtrlYPx = with(density) { (h * 0.55f).toPx() }

        // The sleeve again, blurred, behind the whole page.
        //
        // The old player blurs the artwork under its chrome and that is what the page reads as.
        // The one-hand player used the palette's wash instead — a flat colour derived from the
        // picture, which is not the same thing and does not look like it: a colour has no
        // structure, and the eye can tell a blur from a fill at a glance.
        AsyncImage(
            model = song.thumbnailUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .blur(64.dp, androidx.compose.ui.draw.BlurredEdgeTreatment.Unbounded),
        )

        // The cover. It fills everything above the arc and is cut by it — the arc is its floor,
        // which is the whole idea: one shape, not a picture with a divider under it.
        AsyncImage(
            model = song.thumbnailUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(h * 0.68f)
                .align(Alignment.TopCenter)
                .drawWithContent {
                    val floor = Path().apply {
                        moveTo(0f, arcLeftPx)
                        quadraticBezierTo(arcCtrlXPx, arcCtrlYPx, size.width, arcRightPx)
                        lineTo(size.width, 0f)
                        lineTo(0f, 0f)
                        close()
                    }
                    clipPath(floor) { this@drawWithContent.drawContent() }
                },
        )

        Canvas(Modifier.fillMaxSize()) {
            val arc = ArcGeometry(size.width, size.height)
            val track = Path().apply {
                val a = arc.point(0f)
                val b = arc.point(1f)
                moveTo(a.x, a.y)
                quadraticBezierTo(arc.control.x, arc.control.y, b.x, b.y)
            }
            // A scrim over the blurred sleeve: enough to read the lyrics on, not enough to
            // turn the blur back into a flat colour — which is what it was.
            val below = Path().apply {
                val a = arc.point(0f)
                val b = arc.point(1f)
                moveTo(a.x, a.y)
                quadraticBezierTo(arc.control.x, arc.control.y, b.x, b.y)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            // The full player's own scrim, stop for stop: three positions at 0, 0.55 and 1 with
            // the alphas the backdrop uses. A two-stop gradient of my own was close enough to
            // look wrong — the sleeve came through too strongly at the top and not enough at the
            // foot, which is the opposite of what the scrim is for.
            drawPath(
                below,
                brush = Brush.verticalGradient(
                    0f to gradedScrimStop(FULL_BLUR_SCRIM_ALPHAS[0], 0f, 0f),
                    0.55f to gradedScrimStop(FULL_BLUR_SCRIM_ALPHAS[1], 0f, 0f),
                    1f to gradedScrimStop(FULL_BLUR_SCRIM_ALPHAS[2], 0f, 0f),
                    startY = arc.point(0f).y,
                    endY = size.height,
                ),
            )

            drawPath(track, color = quiet.copy(alpha = 0.6f), style = Stroke(width = 3.dp.toPx()))
            val played = Path().apply {
                val a = arc.pointAtFraction(0f)
                moveTo(a.x, a.y)
                val steps = 48
                for (i in 1..steps) {
                    val p = arc.pointAtFraction(progress * i / steps)
                    lineTo(p.x, p.y)
                }
            }
            drawPath(played, color = ink, style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round))
        }

        // The seek strip: the arc's own band, stopping short of the rail.
        //
        // It was on the root, which meant a gesture node over the entire screen — every control
        // underneath it had to win a hit test it should never have been in. It is a strip on the
        // arc now, and it does not reach the right edge where the rail is.
        Box(
            Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth(0.66f)
                .height(h * 0.20f)
                .offset(y = leftY - h * 0.10f)
                .pointerInput(durationMs, h) {
                    fun at(p: Offset) = arcFractionAt(
                        touch = Offset(p.x, p.y + (leftY - h * 0.10f).toPx()),
                        width = size.width / 0.66f,
                        height = h.toPx(),
                    )
                    detectDragGestures(
                        onDragStart = { scrubbing = at(it) },
                        onDragEnd = {
                            scrubbing?.let { onSeek((it * durationMs).toLong()) }
                            scrubbing = null
                        },
                        onDragCancel = { scrubbing = null },
                        onDrag = { change, _ ->
                            scrubbing = at(change.position)
                            change.consume()
                        },
                    )
                },
        )

        // The times, above the arc at its two ends — the design's own placement.
        //
        // 44dp of clearance rather than 26: the arc rises to meet these labels, and at the first
        // pass it climbed past the elapsed time. The clearance is measured from each end's own
        // height, which is where the curve is lowest and highest respectively.
        Text(
            fmt(if (scrubbing != null) (scrubbing!! * durationMs).toLong() else positionMs),
            modifier = Modifier
                .align(Alignment.TopStart)
                // The arc is at its lowest here, so this end needs more room than the other.
                .padding(start = 18.dp, top = leftY - 60.dp),
            style = PebbleType.caption.copy(fontWeight = FontWeight.Bold),
            color = ink,
        )
        Text(
            fmt(durationMs),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 20.dp, top = rightY - 44.dp),
            style = PebbleType.caption.copy(fontWeight = FontWeight.Bold),
            color = ink,
        )

        // The sung line, directly under the arc — the panel's own call, so it sweeps, glows and
        // rises exactly as it does there.
        lyricLineObject?.let { line ->
            OneHandLyricLine(
                line = line,
                position = position,
                isPlaying = isPlaying,
                style = PebbleType.title.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    // Just under the arc's lowest point, which is where the wash begins, and
                    // stopping short of the rail so a long line cannot run under the buttons.
                    .padding(start = 22.dp, top = leftY + 26.dp, end = 96.dp)
                    // Bounded, and clipped.
                    //
                    // A wrapped line of four rows grew straight into the artist and title at
                    // the foot of the screen — the two ran through each other. The space
                    // between the arc and the footer is what the lyrics may have; past that
                    // they stop rather than spill.
                    .heightIn(max = h * 0.22f)
                    .clipToBounds(),
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 14.dp, bottom = 96.dp)
                // Above everything, whatever else is drawn later. A control that cannot be
                // pressed because something transparent is over it is the failure this mode had.
                .zIndex(2f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Adds the playing song to a playlist. It leaves the song in PlaylistPickRequest and
            // the app, which owns the sheet, picks it up — the player's host is built at startup
            // with nothing of the screen in it, so it cannot open a sheet itself.
            RailButton(
                icon = PebblifyIcons.Playlist,
                fill = rail,
                tint = ink,
                onClick = { PlaylistPickRequest.ask(song) },
            )
            Spacer(Modifier.height(7.dp))
            RailButton(
                icon = if (isLiked) PebblifyIcons.HeartFilled else PebblifyIcons.Heart,
                fill = rail,
                tint = if (isLiked) accent else ink,
                onClick = onToggleLike,
            )
            Spacer(Modifier.height(7.dp))
            RailButton(icon = PebblifyIcons.Previous, fill = rail, tint = ink, enabled = hasPrevious, onClick = onPrevious)
            Spacer(Modifier.height(7.dp))
            // A Surface with an onClick, not a Box with a clickable I have to remember to add.
            // The Box version shipped once without a handler and the mode looked dead.
            Surface(
                onClick = onPlayPause,
                shape = CircleShape,
                color = accent,
                modifier = Modifier.size(56.dp),
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        if (isPlaying) PebblifyIcons.Pause else PebblifyIcons.Play,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = onAccent,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Spacer(Modifier.height(7.dp))
            RailButton(icon = PebblifyIcons.Next, fill = rail, tint = ink, enabled = hasNext, onClick = onNext)
        }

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
    /** The rail's fill, from this record's sleeve. */
    fill: Color,
    tint: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = fill,
        modifier = Modifier.size(48.dp),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (enabled) tint else tint.copy(alpha = 0.35f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}


private fun fmt(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val m = total / 60
    val s = total % 60
    return "%d:%02d".format(m, s)
}

/**
 * Where the arc runs, given the size it is drawn in.
 *
 * The drawing and the touch both need this, and a second copy of the curve is how a slider ends
 * up reporting one thing and showing another.
 */
private class ArcGeometry(private val width: Float, private val height: Float) {
    private val leftY = height * 0.64f
    private val rightY = height * 0.49f
    private val controlX = width * 0.33f
    private val controlY = height * 0.55f

    val control: Offset get() = Offset(controlX, controlY)

    fun point(t: Float): Offset {
        val mt = 1 - t
        return Offset(
            mt * mt * 0f + 2 * mt * t * controlX + t * t * width,
            mt * mt * leftY + 2 * mt * t * controlY + t * t * rightY,
        )
    }

    /** The curve sampled into a polyline with running length, for the nearest-point search. */
    private val samples: List<Offset> by lazy { (0..SAMPLES).map { point(it / SAMPLES.toFloat()) } }
    private val lengths: FloatArray by lazy {
        val out = FloatArray(samples.size)
        var run = 0f
        for (i in 1 until samples.size) {
            val dx = samples[i].x - samples[i - 1].x
            val dy = samples[i].y - samples[i - 1].y
            run += hypot(dx, dy)
            out[i] = run
        }
        out
    }

    /**
     * How far along the curve a touch is, 0f to 1f.
     *
     * By nearest point, then by that point's distance along the curve — not by the touch's x. The
     * curve is steep at one end and flat at the other, so x is not a clock; distance is.
     */
    fun fractionAt(touch: Offset): Float {
        var best = 0
        var bestD = Float.MAX_VALUE
        for (i in samples.indices) {
            val dx = samples[i].x - touch.x
            val dy = samples[i].y - touch.y
            val d = dx * dx + dy * dy
            if (d < bestD) { bestD = d; best = i }
        }
        val total = lengths.last().takeIf { it > 0f } ?: return 0f
        return (lengths[best] / total).coerceIn(0f, 1f)
    }

    /**
     * The point at a fraction of the way along the curve.
     *
     * The inverse of [fractionAt], and it has to exist: a fraction is a *distance*, and feeding it
     * to [point] as a *parameter* draws the dot somewhere else. That was a real gap — up to 25px
     * between the finger and the dot — because a bezier's parameter and its length do not agree.
     */
    fun pointAtFraction(fraction: Float): Offset {
        val total = lengths.last().takeIf { it > 0f } ?: return point(0f)
        val target = fraction.coerceIn(0f, 1f) * total
        var best = 0
        var bestD = Float.MAX_VALUE
        for (i in lengths.indices) {
            val d = kotlin.math.abs(lengths[i] - target)
            if (d < bestD) { bestD = d; best = i }
        }
        return samples[best]
    }

    private companion object { const val SAMPLES = 96 }
}

private fun arcFractionAt(touch: Offset, width: Float, height: Float): Float =
    ArcGeometry(width, height).fractionAt(touch)
