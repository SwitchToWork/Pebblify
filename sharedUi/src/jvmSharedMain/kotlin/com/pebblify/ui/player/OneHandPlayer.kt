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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.zIndex
import androidx.compose.material3.Surface
import com.pebblify.playback.PlaybackPosition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.material3.MaterialTheme
import com.pebblify.data.model.CARD_ART_PX
import com.pebblify.ui.theme.rememberNowPlayingPalette
import com.pebblify.data.lyrics.LyricLine
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.lifecycle.compose.collectAsStateWithLifecycle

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
internal fun OneHandPlayer(
    song: Song,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    hasPrevious: Boolean,
    hasNext: Boolean,
    isLiked: Boolean,
    /** The track's lyrics, in full: the strip below picks the line itself. */
    lyrics: List<LyricLine> = emptyList(),
    /** What the lyric clock is keyed on — the track. */
    trackKey: Any,
    /** The playhead the lyric clock runs on. */
    position: PlaybackPosition,
    playhead: LyricPlayhead,
    onSeek: (Long) -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleLike: () -> Unit,
    /** Opens the artist page, as the same line does in the full player. */
    onOpenArtist: (browseId: String?, name: String) -> Unit,
    /** Carries the player's own gestures — the horizontal fling that skips tracks. */
    modifier: Modifier = Modifier,
) {
    // From the sleeve, at run time, like every other surface in the app.
    //
    // These were Material's scheme, which is why the play button came out blue on a record whose
    // cover is lilac and green. The palette reads the artwork once and hands back the colours the
    // rest of the app is already using for this track.
    // The player's own palette, not the page's.
    //
    // ArtworkPalette is what a detail page uses — a wash, an elevated surface, an accent picked for
    // chrome on a page. The player judges its colour from the sleeve differently: NowPlayingPalette
    // keeps the record's hue and chroma and picks a lightness that reads on this backdrop. Using
    // the page palette is why the buttons came out purple on a navy sleeve — a different accent,
    // chosen for a different job.
    val palette = rememberNowPlayingPalette(song.thumbnailUrl)
    val accent = palette.accent.at(palette.accent.lightL)
    val ink = palette.fg
    val quiet = palette.fg.copy(alpha = 0.72f)
    // The rail's fill is the ink at rest, not a surface colour: these circles sit on the artwork
    // and should read as glass over it.
    val rail = palette.fg.copy(alpha = 0.10f)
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

    // How the screen arrives.
    //
    // The mode change itself cannot be cross-faded — the player branches and returns before the
    // other arrangement is ever composed, so there is nothing on the far side to fade from. What
    // can be done is this: the new arrangement comes up rather than appearing, from slightly small
    // and slightly transparent, over a quarter of a second.
    //
    // A scale from 0.96 rather than 1: a surface that fades without growing reads as a picture
    // being turned on, and one that grows as it fades reads as a thing arriving.
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 240f))
    }
    val entry = appear.value

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = entry
                val scale = 0.96f + 0.04f * entry
                scaleX = scale
                scaleY = scale
            }
            // No fill here: the backdrop lays its own fallback under the blur, the same one the
            // normal player uses.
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

        // The mesh, which is the backdrop the main player actually uses.
        //
        // FullArtworkBlurBackdrop is for surfaces with no artwork edge to continue from — the
        // lyrics panel, the queue, a tablet. The main player's backdrop is the mesh: it holds the
        // sleeve's bottom row above the seam and turns the rest of the cover upside down below
        // it, so the page reads as the picture carrying on rather than as a blur of it. I used the
        // wrong one, which is why the foot was a different colour and a different texture.
        val mesh = rememberArtworkMesh(imageUrl = song.thumbnailUrl)
        ArtworkMeshBackdrop(
            mesh = mesh,
            modifier = Modifier.fillMaxSize(),
            // The arc is the artwork's edge here, so it is where the mesh changes over.
            seam = { leftY },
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
        if (lyrics.isNotEmpty()) {
            // The player's own strip, not a second one.
            //
            // CurrentLyricLine owns the clock, the index, the transition and the gaps, and the
            // normal player has been using it all along. Every fault this screen had with its
            // lyrics — the late line, the blank intro, the frozen index, the transition that was
            // longer than the gap between lines — came from that copy. None of that logic is
            // here now: the index is taken from the clock exactly as the strip takes it.
            //
            // A column, not one line: five lines with the sung one lit, as this screen showed
            // before it was moved onto the player's strip.
            // The normal player's own strip, not a column of my own.
            //
            // "Same as simple mode" is a component decision, not a parameter one: the strip is
            // what the player shows above its scrubber, with its clock, its index, its
            // hand-over and its sweep. Everything this screen needs from it is a size — more
            // lines, reading type, no chevron because there is nothing here to open.
            // The gap the lyrics may have: below the arc, above the artist and title.
            val lyricSpace = (h - leftY - 26.dp - 150.dp).coerceAtLeast(72.dp)

            // Sized so the line fills the gap, whatever length it is.
            //
            // A fixed size is wrong twice over: four rows of it leaves a short line small with
            // the screen empty beneath it, and the same size clips a long one. So the size is
            // worked out from the words on screen — how many rows they need at a given size, and
            // the largest size whose rows still fit.
            //
            // The width is what is left after the rail; the 0.52 is roughly how wide a character
            // is at a given point size in this face, which is enough to count rows with.
            val lyricWidthPx = with(density) { (w - 22.dp - 112.dp).toPx() }
            val activeText = remember(lyrics, positionMs) {
                val at = lyrics.orEmpty().indexOfLast { it.timeMs <= positionMs }
                lyrics.orEmpty().getOrNull(at)?.text.orEmpty()
            }
            val lyricSizeSp = remember(activeText, lyricWidthPx, lyricSpace.value) {
                val chars = activeText.length.coerceAtLeast(1)
                // Largest size whose wrapped rows still fit the gap, searched from the top down.
                // Rows are capped at the same number the strip will draw, and the height test
                // comes after it. Without the cap the search found a size whose total height
                // fitted and then handed it to a box that only draws five rows — so the words
                // were cut with an ellipsis while the space below them sat empty.
                (34 downTo 12).firstOrNull { size ->
                    val perRow = (lyricWidthPx / (size * 0.52f)).coerceAtLeast(1f)
                    val rows = kotlin.math.ceil(chars / perRow).toInt().coerceAtLeast(1)
                    rows <= LYRIC_ROWS && rows * size * 1.22f <= lyricSpace.value
                }?.toFloat() ?: 12f
            }
            val layout by PlayerSettings.lyricLayout.collectAsStateWithLifecycle()
            val motion by PlayerSettings.lyricMotion.collectAsStateWithLifecycle()
            // 1 and 2 are the column — several lines at once, which is what they are for.
            // 3 is Mochy: the strip's single line, with the motion turned up. One line only,
            // because that is what this screen shows; the lines above and below belong to the
            // full player, not here.
            if (layout == 1 || layout == 2) {
                // Several lines at once, with the sung one lit. The Metro treatment is the same
                // column set tighter, so it is a value rather than a second component.
                LyricColumn(
                    lines = lyrics,
                    clock = rememberLyricClock(trackKey, playhead, isPlaying),
                    style = PebbleType.title.copy(fontWeight = FontWeight.SemiBold),
                    ink = ink,
                    lineHeight = (lyricSizeSp * 1.22f).dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 22.dp, top = leftY + 26.dp, end = 112.dp)
                        .heightIn(max = h * 0.34f)
                        .clipToBounds(),
                    rows = 5,
                    // 3 turns the Mochy-style motion on: a wider halo behind the sung line, and
                    // a bounce as it arrives.
                    glowBlur = if (motion && layout == 3) 24f else 0f,
                    bounceOnChange = motion && layout == 3,
                    sizeSp = lyricSizeSp,
                    // 2 is the column set tight; 3 is the same column carrying the Mochy-style
                    // motion — the Metro type, a wider halo and a bounce as each line lands.
                    treatment = if (layout >= 2) LyricStyle.METRO else LyricStyle.PLAIN,
                )
            } else {
            CurrentLyricLine(
                lines = lyrics,
                trackKey = trackKey,
                playhead = playhead,
                isPlaying = isPlaying,
                durationMs = durationMs,
                onClick = {},
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 22.dp, top = leftY + 26.dp, end = 112.dp)
                    // Enough for four wrapped lines between the arc and the footer.
                    // A height, not a position.
                    //
                    // This was 0.64f of the screen's height — but the block already starts at
                    // leftY, which is 0.64f down. It was allowed to run to 128% and drew straight
                    // through the artist and title. What it may have is the gap between the arc
                    // and the footer, and that is about a fifth of the height.
                    .heightIn(max = lyricSpace)
                    .clipToBounds(),
                // The strip's own type, which is what simple mode sets its lyrics in.
                //
                // This screen used to override the size - 19sp, then a proportion of the height,
                // then a bigger proportion - and each was a guess at a number the strip already
                // knows. Same type as simple mode now; the only difference is that this box lets
                // the line wrap instead of ellipsising it.
                // Sized from the space it actually has, which is the gap between the arc and
                // the footer, divided by the rows it may use.
                //
                // Every size before this one was a constant — 19sp, 4.2% of the height, 5.5%,
                // then the strip's own row size — and each was wrong on some phone. The space is
                // a number the layout already knows: from below the arc to above the artist.
                type = PebbleType.row.copy(
                    fontSize = lyricSizeSp.sp,
                    lineHeight = (lyricSizeSp * 1.22f).sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                showChevron = false,
                // Six, not four.
                //
                // One lyric line that repeats a phrase wraps past four rows — "You've been /
                // runnin' round / runnin' round / runnin' round thr…" — and the fifth is not
                // decoration, it is the rest of the sentence. Four was a guess at how much room
                // the gap between the arc and the footer had; the screenshot shows the block
                // ending well above the title, so the room was there and unused.
                maxLines = LYRIC_ROWS,
                // Cross-fade in place: at reading size a slide draws the outgoing and incoming
                // lines through each other.
                slideFraction = 0f,
                // A short hand-over, because both lines are several rows tall here. At the
                // strip's 340ms the outgoing block is still on screen for a third of a second
                // under the incoming one, and the two read as a pile rather than as a change.
                transitionMs = 140,
                springHandover = motion,
                clipHandover = true,
                bounceOnChange = motion,
                // A wider halo than the strip's: here the line is the reading matter, not a
                // caption above a scrubber.
                glowBlur = when {
                    !motion -> 0f
                    layout == 3 -> 24f
                    else -> 20f
                },
                dimAlpha = 0.34f,
            )
            }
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
            Spacer(Modifier.height(7.dp))
            // Back to the full player.
            //
            // The rail is a column of five and the space under Next was empty, so the way out of
            // this mode belongs there — the same place a thumb already is. It is the same setting
            // the Settings row flips, so the two can never disagree.
            RailButton(
                icon = PebblifyIcons.Expand,
                fill = rail,
                tint = ink,
                onClick = { PlayerSettings.setOneHandPlayer(false) },
            )
        }

        Column(Modifier.align(Alignment.BottomStart).padding(start = 22.dp, bottom = 42.dp)) {
            // The artist opens the artist page, which is what it does in the full player. It was
            // plain text here — the whole foot of this screen was drawn and never wired.
            Text(
                song.artist.orEmpty(),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onOpenArtist(song.artistId, song.artist) }
                    .padding(vertical = 2.dp),
                style = PebbleType.caption,
                color = quiet,
                fontWeight = FontWeight.SemiBold,
            )
            // Two lines, and a size that fits them.
            //
            // One line clipped every long title mid-word — "MONTAGEM ELDER (EDIT" for a song
            // called "MONTAGEM ELDER (EDIT)" — and the foot has room for the second line without
            // reaching the rail. The text is held to the width the rail leaves, so it wraps
            // instead of running underneath the buttons.
            Text(
                song.title,
                modifier = Modifier.padding(end = 64.dp),
                style = PebbleType.title.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp,
                    lineHeight = 25.sp,
                ),
                color = ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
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

/**
 * How many rows a lyric line may wrap to.
 *
 * One number, used twice: the size search will not choose a size that needs more than this, and the
 * strip will not draw more than this. When they disagreed the words were cut with an ellipsis and
 * the space under them stayed empty.
 */
private const val LYRIC_ROWS = 5
