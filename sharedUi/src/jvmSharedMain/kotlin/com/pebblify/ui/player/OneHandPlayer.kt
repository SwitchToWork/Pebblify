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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.pebblify.ui.theme.rememberArtworkPalette
import com.pebblify.data.lyrics.LyricWord
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.zIndex
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Brush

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
    /**
     * That line's words, with the times they are sung.
     *
     * The weight follows these rather than spreading the line's duration evenly across its
     * words: a line is not a metronome, and "Do **you** think" has to land on *you* when *you*
     * is sung, not when a third of the line has passed.
     */
    lyricWords: List<LyricWord> = emptyList(),
    /** Where the playhead is, for picking the word out of [lyricWords]. */
    lyricPositionMs: Long = 0L,
    /** Fallback when there are no word times: how far through the line, 0f to 1f. */
    lyricProgress: Float = 0f,
    onSeek: (Long) -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleLike: () -> Unit,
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
    // What a blur wide enough to lose the picture leaves behind: the colour the sleeve's own
    // bottom edge comes to. Used below the arc so the page reads as that blur carrying on.
    val wash = palette.wash
    // The glyph on the accent: whichever of black or white this record's accent can carry.
    val onAccent = if (accent.red * 0.299f + accent.green * 0.587f + accent.blue * 0.114f > 0.55f) {
        Color.Black
    } else {
        Color.White
    }
    var scrubbing by remember { mutableStateOf<Float?>(null) }
    val progress = when {
        scrubbing != null -> scrubbing!!
        durationMs > 0 -> (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
        else -> 0f
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(page)
            .windowInsetsPadding(WindowInsets.statusBars)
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
            // Under the arc: the sleeve's own blur carrying on, not a second surface.
            //
            // The palette's wash is the colour a blur wide enough to lose the picture leaves
            // behind, so a page that starts there where the artwork stops reads as that blur
            // continuing. Fading it into the page colour keeps the eye from finding an edge.
            val below = Path().apply {
                val a = arc.point(0f)
                val b = arc.point(1f)
                moveTo(a.x, a.y)
                quadraticBezierTo(arc.control.x, arc.control.y, b.x, b.y)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(
                below,
                brush = Brush.verticalGradient(
                    colors = listOf(wash, wash.copy(alpha = 0.55f), page),
                    startY = arc.point(0f).y,
                    endY = arc.point(0f).y + size.height * 0.42f,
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

        // The times, sitting on the arc's two ends as in the design.
        Text(
            fmt(if (scrubbing != null) (scrubbing!! * durationMs).toLong() else positionMs),
            modifier = Modifier.align(Alignment.TopStart).padding(start = 18.dp, top = leftY - 44.dp),
            style = PebbleType.caption.copy(fontWeight = FontWeight.Bold),
            color = ink,
        )
        Text(
            fmt(durationMs),
            modifier = Modifier.align(Alignment.TopEnd).padding(end = 20.dp, top = rightY - 44.dp),
            style = PebbleType.caption.copy(fontWeight = FontWeight.Bold),
            color = ink,
        )

        // The sung line, where the eye already is.
        if (!lyricLine.isNullOrBlank()) {
            // The word being sung is drawn heavier than the rest of the line — the effect the
            // reference has, and the reason the lyrics are the hero rather than a strip.
            val styled = remember(lyricLine, lyricWords, lyricPositionMs, lyricProgress) {
                val timed = lyricWords
                if (timed.isNotEmpty()) {
                    // The word being sung, from its own times.
                    val singing = timed.indexOfLast { it.startMs <= lyricPositionMs }
                        .let { if (it >= 0) it else 0 }
                    buildAnnotatedString {
                        timed.forEachIndexed { index, word ->
                            if (index > 0 && !word.text.startsWith(" ")) append(' ')
                            withStyle(
                                SpanStyle(
                                    fontWeight = if (index == singing) FontWeight.Black else FontWeight.SemiBold,
                                ),
                            ) { append(word.text) }
                        }
                    }
                } else {
                    val words = lyricLine!!.split(' ')
                    val at = (lyricProgress * words.size).toInt().coerceIn(0, words.size - 1)
                buildAnnotatedString {
                    words.forEachIndexed { index, word ->
                        if (index > 0) append(' ')
                        withStyle(SpanStyle(fontWeight = if (index == at) FontWeight.Black else FontWeight.SemiBold)) {
                            append(word)
                        }
                    }
                    }
                }
            }
            Text(
                styled,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 22.dp, top = h * 0.70f, end = 96.dp),
                style = PebbleType.title.copy(fontWeight = FontWeight.SemiBold),
                color = ink,
                maxLines = 3,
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
