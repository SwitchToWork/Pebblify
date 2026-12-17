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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pebblify.data.Changelog
import com.pebblify.ui.pebble.PebbleDim
import com.pebblify.ui.pebble.PebblifyIcons
import java.awt.Desktop
import java.net.URI

/**
 * Update, on the desktop.
 *
 * The phone's page, with one honest difference: a desktop build cannot install itself. So the
 * action opens the releases page in the browser rather than downloading and handing an APK to
 * a package installer, and the page says so instead of pretending otherwise.
 *
 * The changelog is the same file, read by the same shared reader, so what changed reads
 * identically on both.
 */
@Composable
internal fun DesktopUpdatePage(
    version: String,
    onClose: () -> Unit,
) {
    var sections by remember { mutableStateOf<List<Changelog.Section>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        sections = Changelog.text()?.let { Changelog.parse(it) }.orEmpty()
        loaded = true
    }

    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).clickable { onClose() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    PebblifyIcons.ArrowBackIosNew,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                "Update",
                modifier = Modifier.padding(start = 8.dp),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = PebbleDim.gutter),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "Pebblify $version",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                "Builds are published as releases on GitHub. A desktop build does not install " +
                    "itself — the button below opens the releases page, where the installer for " +
                    "this platform is.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (sections.isNotEmpty()) {
                Text(
                    "What's new",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 16.dp),
                )
                DesktopChangelogBlock(sections.first(), prominent = true)
                if (sections.size > 1) {
                    Text(
                        "Changelog",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 20.dp),
                    )
                    sections.drop(1).forEach { DesktopChangelogBlock(it) }
                }
            } else if (loaded) {
                Text(
                    "The changelog could not be read. It lives in the repository, so it is " +
                        "there when there is a network.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable {
                        runCatching {
                            Desktop.getDesktop().browse(
                                URI("https://github.com/SwitchToWork/Pebblify/releases"),
                            )
                        }
                    }
                    .padding(vertical = 14.dp),
            ) {
                Text(
                    "Open the releases page",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                    textAlign = TextAlign.Center,
                )
            }
            Box(Modifier.size(1.dp).padding(bottom = 24.dp))
        }
    }
}

@Composable
private fun DesktopChangelogBlock(section: Changelog.Section, prominent: Boolean = false) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(
            section.title,
            style = if (prominent) {
                MaterialTheme.typography.titleLarge
            } else {
                MaterialTheme.typography.titleMedium
            },
            color = MaterialTheme.colorScheme.onBackground,
        )
        section.bullets.forEach { bullet ->
            Row(Modifier.padding(top = 6.dp)) {
                Text(
                    "\u2022",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    bullet,
                    modifier = Modifier.padding(start = 10.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
