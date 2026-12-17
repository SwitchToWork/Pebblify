package com.pebblify.desktop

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pebblify.ui.pebble.PebbleDim
import java.awt.Desktop
import java.net.URI

/**
 * First run, on the desktop.
 *
 * The phone's setup asks four things, because a phone has to be told all of them before it can
 * play: what to call you, how it should sound, how it should look, and whether to sign in. A
 * desktop does not — it reads the library where the library is and the audio device is whatever
 * the system already chose. So this asks nothing and shows two things instead: what the app is,
 * and whose work it is.
 *
 * Saying so rather than porting four screens that would each hold a single option.
 */
@Composable
internal fun DesktopSetup(onFinished: () -> Unit) {
    var step by remember { mutableIntStateOf(0) }
    val accent = MaterialTheme.colorScheme.primary
    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.width(520.dp).padding(PebbleDim.gutter),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (step == 0) {
                Text(
                    "Pebblify",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    "A lossless-first music player. Your library, YouTube Music, and sources you " +
                        "add yourself.",
                    modifier = Modifier.padding(top = 10.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            } else {
                Text(
                    "You're all set",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 22.dp)
                        .clip(RoundedCornerShape(PebbleDim.panel))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        "CREATOR",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "BonkerUnkil (Bonki)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        "Age 20 · Prompt Engineering · Android Debugging · UI/UX Designer",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                SetupChannel(
                    title = "MockUpToAlive",
                    subtitle = "The maintainer's channel — updates and work in progress",
                    onClick = { open("https://t.me/MockUpToAlive") },
                )
                SetupChannel(
                    title = "WorkFluentlySupport",
                    subtitle = "Ask a question or report a bug",
                    onClick = { open("https://t.me/WorkFluentlySupport") },
                )
            }

            Row(
                modifier = Modifier.padding(top = 26.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                repeat(2) { index ->
                    Box(
                        Modifier
                            .size(if (index == step) 20.dp else 8.dp, 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (index == step) accent
                                else MaterialTheme.colorScheme.surfaceVariant,
                            ),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .clickable { if (step == 0) step = 1 else onFinished() }
                    .padding(vertical = 16.dp),
            ) {
                Text(
                    if (step == 0) "Get started" else "Start listening",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private fun open(url: String) {
    runCatching { Desktop.getDesktop().browse(URI(url)) }
}

@Composable
private fun SetupChannel(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .clip(RoundedCornerShape(PebbleDim.panel))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(34.dp).clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                title.take(1),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("Join", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
}
