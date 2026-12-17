/**
 * Convx Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.pebblify.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pebblify.BuildConfig
import com.pebblify.ui.pebble.PebbleDim
import com.pebblify.ui.pebble.PebblifyIcons
import com.pebblify.ui.pebble.PebbleType
import com.pebblify.ui.pebble.pebble
import android.os.Build
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.clickable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.LaunchedEffect
import coil3.compose.AsyncImage

/**
 * Who made this, and what they changed.
 *
 * Two things a listener wants when an app behaves differently from the one they
 * had: whose work it is, and a list of what moved. The second is written as
 * changes rather than features — "the bar is three tabs now" is a thing someone
 * notices, and a feature list would not answer the question they arrived with.
 */
@Composable
internal fun AboutAppPage() {
    val context = LocalContext.current

    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        // ── This build ────────────────────────────────────────────
        //
        // Written for someone reporting a bug: version, build type, what it runs
        // on and which commit it came from. That is the list a maintainer asks
        // for, and asking a listener to find it is how reports arrive without
        // it.
        // The creator, without a picture.
        //
        // The version of this card that closed the page loaded dev_avatar.jpg with
        // painterResource, and a resource that cannot resolve throws while the page is
        // being composed. Initials on a coloured disc are drawn, not loaded, so this
        // card cannot fail to appear.
        SettingsGroup(header = "Creator") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { openLink(context, TELEGRAM_URL) }
                    .padding(horizontal = PebbleDim.gutter, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // The maintainer's own picture. It was an initial on a disc, which is what
                // the page fell back to when a picture resource was suspected of closing it;
                // the file is in the tree and decodes, so the picture is back.
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(com.pebblify.R.drawable.dev_avatar),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape),
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "CREATOR",
                        style = PebbleType.caption,
                        color = pebble.muted,
                    )
                    Text(
                        "BonkerUnkil (Bonki)",
                        style = PebbleType.row,
                        fontWeight = FontWeight.SemiBold,
                        color = pebble.ink,
                    )
                    Text(
                        "Age 20 \u00b7 Prompt Engineering \u00b7 Android Debugging \u00b7 UI/UX Designer",
                        style = PebbleType.caption,
                        color = pebble.muted,
                    )
                }
            }
        }

        // The support channel, with its own picture and member line.
        //
        // Read from Telegram's own public preview page — there is no open API for a channel's
        // member count, so the page it serves to a browser is the source. Until it loads the
        // handle stands in, which needs no network at all.
        SettingsGroup(header = "Channels") {
            // Every channel, not one. The support channel is where a problem is reported and
            // the maintainer's is where the work is talked about, so both are here, each with
            // its own live picture and member line read from Telegram's preview page.
            var loaded by remember { mutableStateOf<Map<String, com.pebblify.data.TelegramChannel>>(emptyMap()) }
            LaunchedEffect(Unit) {
                loaded = com.pebblify.data.TELEGRAM_CHANNELS.associate { (handle, _) ->
                    handle to runCatching {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            com.pebblify.data.fetchTelegramChannel(handle)
                        }
                    }.getOrNull()
                }.filterValues { it != null }
                    .mapValues { it.value!! }
            }
            com.pebblify.data.TELEGRAM_CHANNELS.forEachIndexed { index, (handle, url) ->
                if (index > 0) RowDivider()
                val channel = loaded[handle]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { openLink(context, url) }
                        .padding(horizontal = 18.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(46.dp).clip(CircleShape).background(pebble.soft),
                        contentAlignment = Alignment.Center,
                    ) {
                        val photo = channel?.photoUrl
                        if (photo != null) {
                            coil3.compose.AsyncImage(
                                model = photo,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(
                                imageVector = PebblifyIcons.Forum,
                                contentDescription = null,
                                tint = pebble.accentDeep,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            channel?.title ?: handle,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                        )
                        Text(
                            // Telegram's own wording while it lasts, the handle until it arrives.
                            channel?.members ?: "@$handle",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        "Join",
                        style = MaterialTheme.typography.labelLarge,
                        color = pebble.accent,
                    )
                }
            }
        }

        SettingsGroup(header = "This build") {
            // What changed, one tap from the version it changed to. The update page answers
            // "should I install"; this answers "what did I just get".
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { com.pebblify.ui.screens.UpdatePageRequest.requestWhatsNew() }
                    .padding(horizontal = 18.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = PebblifyIcons.Spark,
                    contentDescription = null,
                    tint = pebble.accentDeep,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "What's new",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        "What changed in this build, and the ones before it",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    "Open",
                    style = MaterialTheme.typography.labelLarge,
                    color = pebble.accent,
                )
            }
            RowDivider()
            // Seven taps here opens the Hall of Fame and asks for the password.
            //
            // A plain build number. The seven taps that used to open the Hall of Fame
            // went with it.
            AboutLine(
                icon = PebblifyIcons.Album,
                label = "Version",
                value = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            )
            RowDivider()
            AboutLine(
                icon = PebblifyIcons.Build,
                label = "Build type",
                value = BuildConfig.BUILD_TYPE,
            )
            RowDivider()
            AboutLine(
                icon = PebblifyIcons.Gear,
                label = "Package",
                value = context.packageName,
            )
            RowDivider()
            AboutLine(
                icon = PebblifyIcons.Phone,
                label = "Android",
                value = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            )
            RowDivider()
            AboutLine(
                icon = PebblifyIcons.Display,
                label = "Device",
                value = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
            )
            RowDivider()
            AboutLine(
                icon = PebblifyIcons.Layers,
                label = "Design language",
                value = "Pebble",
            )
            RowDivider()
            AboutLine(
                icon = PebblifyIcons.Library,
                label = "Built on",
                value = "Pebblify 3.3",
            )
        }

        // ── Who made it ───────────────────────────────────────────
        SettingsGroup(header = "Developer") {
            // The developer's own picture, the one the app this was modelled on shows.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(com.pebblify.R.drawable.dev_avatar),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape),
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "pebble",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        "Design and build",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            RowDivider()
            AboutLine(
                icon = PebblifyIcons.Globe,
                label = "Source",
                value = "github.com/SwitchToWork/Pebblify",
            )
        }

        // ── What changed ──────────────────────────────────────────
        SettingsGroup(
            header = "What changed",
            footer = "Everything below is this build's own work, on top of Auris.",
        ) {
            Change("A design language of its own", "A tinted page, flat cards at three radii, one 20dp gutter, one type scale, and OneGitSans.")
            RowDivider()
            Change("Pitch black", "A fourth theme beside System, Light and Dark, with the page at true black for OLED panels.")
            RowDivider()
            Change("Three tabs", "Podcasts and Radio are gone from the bar. Home, Library and Search.")
            RowDivider()
            Change("Liquid Glass removed", "No frosted layer and no lens shader anywhere; the settings that tuned it are gone too.")
            RowDivider()
            Change("One icon set", "Roughly 150 glyphs drawn for this app at one optical weight — filled where Apple fills, stroked where it strokes. No Material, no borrowed assets.")
            RowDivider()
            Change("Now Playing rebuilt", "Apple's transport polygons on a 64dp accent disc, a 6dp meter, and a queue in one card.")
            RowDivider()
            Change("Detail rebuilt", "Left-aligned header, play-first action row, and the tracklist in a card.")
            RowDivider()
            Change("Rebranded", "Every display string, all sixteen translations, the launcher name and the version number.")
        }

        // ── The licence ───────────────────────────────────────────
        SettingsGroup(header = "Licence") {
            AboutLine(
                icon = PebblifyIcons.Shield,
                label = "GPL-3.0",
                value = "As the project it is built on",
            )
        }

        Spacer(Modifier.height(10.dp))
        Text(
            text = "Made by pebble.",
            style = PebbleType.caption,
            color = pebble.muted,
            modifier = Modifier.padding(horizontal = PebbleDim.gutter, vertical = 6.dp),
        )
    }
}

/** A label on the left, a value on the right, one hairline between them. */
@Composable
private fun AboutLine(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = pebble.muted,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            style = PebbleType.row,
            color = pebble.ink,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = PebbleType.caption,
            color = pebble.muted,
        )
    }
}

/** One line of the changelog: what changed, then what it means. */
@Composable
private fun Change(title: String, detail: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(text = title, style = PebbleType.row, color = pebble.ink)
        Text(text = detail, style = PebbleType.caption, color = pebble.muted)
    }
}

private const val TELEGRAM_URL = "https://t.me/WorkFluentlySupport"

/** Opens a link, or does nothing when no app can take it. */
private fun openLink(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(
            android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)),
        )
    }
}
