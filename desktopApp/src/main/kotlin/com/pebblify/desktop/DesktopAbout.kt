package com.pebblify.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import pebblify.desktopapp.generated.resources.Res
import pebblify.desktopapp.generated.resources.dev_avatar
import com.pebblify.data.TelegramChannel
import com.pebblify.data.TELEGRAM_CHANNELS
import com.pebblify.data.fetchTelegramChannel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.pebblify.ui.pebble.PebbleDim
import com.pebblify.ui.pebble.PebblifyIcons
import java.awt.Desktop
import java.net.URI

/**
 * About, on the desktop.
 *
 * The phone's page, without the parts that are a phone: there is no package manager to ask, no
 * Android version to print and no Telegram picture to fetch over a mobile connection. What is
 * the same is the order and the words — who made this, where to reach them, what this build is
 * and what it is built on — so somebody moving between the two reads the same page.
 *
 * The links open in the system browser through AWT, which is what a desktop has instead of an
 * Intent.
 */
@Composable
internal fun DesktopAboutPage(
    version: String,
    osName: String,
    osVersion: String,
) {
    fun open(url: String) {
        runCatching { Desktop.getDesktop().browse(URI(url)) }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = PebbleDim.gutter),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            "About",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
        )

        AboutGroup("Creator") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { open("https://t.me/WorkFluentlySupport") }
                    .padding(horizontal = 18.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // The maintainer's own picture — the same file the phone shows. The desktop
                // does have painterResource; it comes from the compose resources, not Android's.
                androidx.compose.foundation.Image(
                    painter = org.jetbrains.compose.resources.painterResource(
                        Res.drawable.dev_avatar,
                    ),
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.size(46.dp).clip(CircleShape),
                )
                Column(Modifier.padding(start = 14.dp)) {
                    Text(
                        "BonkerUnkil (Bonki)",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        "Age 20 · Prompt Engineering · Android Debugging · UI/UX Designer",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        AboutGroup("Channels") {
            // Live, from Telegram's own preview page — the same read the phone does. Until it
            // arrives the handle stands in, which needs no network.
            var loaded by remember { mutableStateOf<Map<String, TelegramChannel>>(emptyMap()) }
            LaunchedEffect(Unit) {
                loaded = withContext(Dispatchers.IO) {
                    TELEGRAM_CHANNELS.associate { (handle, _) ->
                        handle to runCatching { fetchTelegramChannel(handle) }.getOrNull()
                    }.filterValues { it != null }.mapValues { it.value!! }
                }
            }
            TELEGRAM_CHANNELS.forEach { (handle, url) ->
                val channel = loaded[handle]
                AboutLink(
                    title = channel?.title ?: handle,
                    subtitle = channel?.members ?: "@$handle",
                    onClick = { open(url) },
                )
            }
        }

        AboutGroup("This build") {
            AboutLine("Version", version)
            AboutLine("Platform", osName)
            AboutLine("System", osVersion)
        }

        AboutGroup("Built on") {
            AboutLine("BitChord", "kushagra")
            AboutLine("Zenith", "rezapranata089-bit")
            AboutLine("Auris", "Convx Project")
            AboutLine("JamesDSP", "James Fung")
            AboutLine("Lastwave", "Clash Projects")
        }

        Text(
            "Free software under GPL-3.0. Not affiliated with Google, YouTube, Deezer or Tidal.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 16.dp),
        )
    }
}

@Composable
private fun AboutGroup(header: String, content: @Composable () -> Unit) {
    Text(
        header.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp, start = 4.dp),
    )
    Column(
        Modifier
            .fillMaxWidth()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(PebbleDim.panel))
            .background(MaterialTheme.colorScheme.surface),
    ) {
        content()
    }
}

@Composable
private fun AboutLink(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            PebblifyIcons.Forum,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Column(Modifier.padding(start = 14.dp).weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AboutLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
        androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
