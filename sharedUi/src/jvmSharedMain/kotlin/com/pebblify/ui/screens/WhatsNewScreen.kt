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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.produceState
import android.content.Intent
import androidx.core.net.toUri
import com.pebblify.data.TelegramChannel
import com.pebblify.data.TELEGRAM_DEV_CHANNEL
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import com.pebblify.data.fetchTelegramChannel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
    icon: Painter? = null,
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
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.statusBars),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier
                    .padding(top = 40.dp)
                    .size(104.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center,
            ) {
                if (icon != null) {
                    Image(
                        painter = icon,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Icon(
                        PebblifyIcons.Play,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(42.dp),
                    )
                }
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

            // The channel, where a build is announced before it is cut.
            //
            // PebbleTube puts this here and it earns its place: the page already says what
            // changed, and this says where to hear about the next one. The name and handle never
            // need the network; only the member count does, and it is dropped rather than shown
            // stale.
            // Off the main thread.
            //
            // produceState runs on the composition's own context, which is the main dispatcher,
            // and fetchTelegramChannel opens an HTTP connection. On Android that is a
            // NetworkOnMainThreadException and the page never draws — and this page now opens by
            // itself after an update, so it crashed on the first launch of every new version.
            val channel by produceState<TelegramChannel?>(null) {
                value = withContext(Dispatchers.IO) { fetchTelegramChannel() }
            }
            ChannelCard(channel = channel)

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

            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PebbleDim.gutter, vertical = 20.dp),
            ) {
                if (sections.isNotEmpty()) {
                    // Heading and body, not cards: the update page lists changes as cards, and
                    // the two reading differently is the point of having both.
                    sections.first().bullets.forEach { bullet ->
                        val split = bullet.split(" \u2014 ", limit = 2)
                        Text(
                            split[0],
                            modifier = Modifier.padding(top = 14.dp),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        if (split.size > 1) {
                            Text(
                                split[1],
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
                Spacer(Modifier.height(96.dp).navigationBarsPadding())
            }
        }

        Text(
            "Done",
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = PebbleDim.gutter, vertical = 16.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .clickable { onClose() }
                .padding(vertical = 17.dp),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimary,
            textAlign = TextAlign.Center,
        )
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

/** The channel this app is announced on, with its member count when it was just read. */
@Composable
private fun ChannelCard(channel: TelegramChannel?) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PebbleDim.gutter, vertical = 20.dp)
            .clip(RoundedCornerShape(PebbleDim.panel))
            .background(MaterialTheme.colorScheme.surface)
            .clickable {
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, "https://t.me/$TELEGRAM_DEV_CHANNEL".toUri()),
                    )
                }
            }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                PebblifyIcons.Campaign,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(
                channel?.title ?: TELEGRAM_DEV_CHANNEL,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                channel?.members?.let { "$it members" } ?: "@$TELEGRAM_DEV_CHANNEL",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            "Join",
            modifier = Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .padding(horizontal = 18.dp, vertical = 9.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimary,
        )
    }
}
