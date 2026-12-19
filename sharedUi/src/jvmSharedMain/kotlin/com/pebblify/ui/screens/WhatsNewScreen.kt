package com.pebblify.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.pebblify.data.Changelog
import com.pebblify.ui.pebble.PebbleDim
import com.pebblify.ui.pebble.PebblifyIcons
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Switch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pebblify.ui.player.PlayerSettings
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale

/**
 * What changed, and nothing else.
 *
 * The update page answers "should I install this" — it carries a version, a check and an
 * action. This one answers "what changed in the build I am already holding", which is the
 * question somebody has the morning after an update, and it should not have to walk past a
 * button to read the answer.
 *
 * The newest section is set as the page: it is the build in the hand. Everything before it is
 * kept below under its own heading, because a changelog that hides its history is a changelog
 * nobody can use to check whether a fix they were waiting for has landed.
 */
@Composable
fun WhatsNewScreen(
    onClose: () -> Unit,
    /** The app's own icon; null falls back to the glyph. */
) {
    var sections by remember { mutableStateOf<List<Changelog.Section>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        sections = Changelog.text()?.let { Changelog.parse(it) }.orEmpty()
        loaded = true
    }

    val title = sections.firstOrNull()?.title?.removePrefix("v") ?: "this build"
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // The glow behind the icon, which is the head of this page in PebbleTube.
        Box(
            Modifier
                .fillMaxWidth()
                .height(300.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            MaterialTheme.colorScheme.background,
                        ),
                    ),
                ),
        )

        Column(
            Modifier
                .fillMaxSize()
                // Room for the action strip, taken out of the scrolling area rather than drawn
                // over it. The strip is 56dp of pill plus its padding; the list ends above that
                // line, so nothing can appear beside or behind the button.
                .padding(bottom = 104.dp)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.statusBars),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // The mark on its plate, which is how this page has always shown it.
            //
            // I took the plate off for one build, thinking it was PebbleTube's treatment being
            // copied. It was not: the plate is what makes the mark read as the app's own object
            // rather than as a glyph dropped on a page, and it looked right before I touched it.
            Box(
                Modifier
                    .padding(top = 40.dp)
                    .size(104.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    PebblifyIcons.LibraryFilled,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(52.dp),
                )
            }
            Text(
                "What's new in $title",
                modifier = Modifier.padding(top = 22.dp, start = 26.dp, end = 26.dp),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Text(
                "The new things in this build, ready to try.",
                modifier = Modifier.padding(top = 8.dp, start = 30.dp, end = 30.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )


            // The build's new features, offered as switches — the point of this page in
            // PebbleTube is that you can turn the thing on and it stays on.
            //
            // A list rather than a stack of calls, so a feature added later is one entry here and
            // nothing else. Every switch reads and writes the same setting its Settings row does,
            // so turning it on here is turning it on there, and it persists.
            WhatsNewFeatures.forEach { feature ->
                val on by feature.enabled.collectAsStateWithLifecycle()
                FeatureToggle(
                    title = feature.title,
                    subtitle = feature.subtitle,
                    checked = on,
                    onChange = feature.set,
                )
            }

            // The layout is a choice, not a switch, so it gets a row that says what it is set to
            // and changes when tapped. A toggle for something with four values would be a lie
            // about what it does.
            val layout by PlayerSettings.lyricLayout.collectAsStateWithLifecycle()
            FeatureChoice(
                title = "Lyrics layout",
                subtitle = when (layout) {
                    1 -> "Several lines at once, the sung one lit"
                    2 -> "Several lines, set tight and close"
                    3 -> "One line, with a halo and a bounce"
                    else -> "One line at a time, wrapped to the space"
                },
                value = when (layout) {
                    1 -> "Column"
                    2 -> "Metro"
                    3 -> "Mochy"
                    else -> "Strip"
                },
                onClick = { PlayerSettings.setLyricLayout((layout + 1) % 4) },
            )

            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PebbleDim.gutter, vertical = 20.dp),
            ) {
                if (sections.isNotEmpty()) {
                    // Heading and body, not cards: the update page lists changes as cards, and
                    // the two reading differently is the point of having both.
                    sections.first().bullets.forEach { bullet ->
                        // The changelog is written for GitHub: a bold lead-in, then the
                        // sentence, sometimes with a backticked symbol inside it. Splitting on an
                        // em dash was right for the entries written that way and wrong for the
                        // rest — those arrived with their asterisks and backticks printed as
                        // characters, and the whole paragraph set in the title style.
                        val lead = LEAD_IN.find(bullet)
                        val title = lead?.groupValues?.get(1) ?: bullet.substringBefore(" \u2014 ")
                        val rest = lead?.let { bullet.substring(it.range.last + 1) }
                            ?: bullet.substringAfter(" \u2014 ", "")
                        Text(
                            title.trim().trimEnd('.'),
                            modifier = Modifier.padding(top = 14.dp),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        if (rest.isNotBlank()) {
                            Text(
                                rest.trim(),
                                modifier = Modifier.padding(top = 2.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else if (loaded) {
                    Text(
                        "The changelog could not be read. It lives in the repository, so it is " +
                            "there when there is a network.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(12.dp))
            }
        }

        // The action, on a surface of its own.
        //
        // It was a bare pill floating over the scrolling column, so the changelog and the app's
        // navigation both showed through the gap around it — the button looked like it was pasted
        // onto the page rather than sitting on it. A bar that fills the width, ends at the screen
        // edge and carries the page's own background is what PebbleTube does, and it is why its
        // action never looks detached.
        // The action strip, in the column rather than over it.
        //
        // It was aligned to the bottom of the same Box the list scrolls in, so the changelog passed
        // underneath it and showed in the gaps around the pill — and past the bottom edge, because
        // an overlay does not reserve any space. A strip that occupies its own row cannot be
        // overlapped by anything.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background),
        ) {
            // A pill with its glyph, the way PebbleTube's actions are built.
            //
            // A label alone reads as a link that happens to be filled; a mark and a word read as a
            // button. The row is centred rather than spaced, because one action is a row of one.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = PebbleDim.gutter, vertical = 16.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable { onClose() }
                    .padding(vertical = 17.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    PebblifyIcons.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    "Done",
                    modifier = Modifier.padding(start = 10.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }
}

/**
 * What this build offers, as switches.
 *
 * Only things that are genuinely a choice belong here, and only things that are new. A page that
 * offers every setting in the app is a second Settings screen; a page that offers something that
 * was already on is a lie about what changed.
 */
private class WhatsNewFeature(
    val title: String,
    val subtitle: String,
    val enabled: StateFlow<Boolean>,
    val set: (Boolean) -> Unit,
)

private val WhatsNewFeatures = listOf(
    WhatsNewFeature(
        title = "One-hand player",
        subtitle = "Artwork to an arc, every control on the right, inside thumb reach",
        enabled = PlayerSettings.oneHandPlayer,
        set = PlayerSettings::setOneHandPlayer,
    ),
    WhatsNewFeature(
        title = "Lyrics motion",
        subtitle = "A spring hand-over, a bounce as each line lands, and a halo behind the one " +
            "being sung",
        enabled = PlayerSettings.lyricMotion,
        set = PlayerSettings::setLyricMotion,
    ),
)

/**
 * A feature from this build, with the switch that turns it on.
 *
 * This is what makes the page worth opening: a What's new that only lists changes is a notice,
 * and one that offers the new thing is the thing itself.
 */
@Composable
private fun FeatureToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PebbleDim.gutter, vertical = 18.dp)
            .clip(RoundedCornerShape(PebbleDim.panel))
            .background(MaterialTheme.colorScheme.surface)
            .clickable { onChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                subtitle,
                modifier = Modifier.padding(top = 2.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

/** The bold lead-in a changelog line opens with: `**Lyrics wrap now.**` */
private val LEAD_IN = Regex("""^\*\*(.+?)\*\*""")

/**
 * A feature that has values rather than a switch.
 *
 * Tapping cycles, and the value on the right says which one is set, so the row is a real control
 * rather than a description of one.
 */
@Composable
private fun FeatureChoice(
    title: String,
    subtitle: String,
    value: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PebbleDim.gutter, vertical = 6.dp)
            .clip(RoundedCornerShape(PebbleDim.panel))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                subtitle,
                modifier = Modifier.padding(top = 2.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            value,
            modifier = Modifier.padding(start = 12.dp),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
