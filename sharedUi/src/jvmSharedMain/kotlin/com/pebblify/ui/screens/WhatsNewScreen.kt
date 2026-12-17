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
fun WhatsNewScreen(onClose: () -> Unit) {
    var sections by remember { mutableStateOf<List<Changelog.Section>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        sections = Changelog.text()?.let { Changelog.parse(it) }.orEmpty()
        loaded = true
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // Full screen, so it draws from the top of the window: without the status-bar
                // inset the title sits under the clock and the back arrow is unreadable.
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable { onClose() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = PebblifyIcons.ArrowBackIosNew,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                "What's new",
                modifier = Modifier.padding(start = 8.dp),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = PebbleDim.gutter),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when {
                sections.isNotEmpty() -> {
                    WhatsNewBlock(sections.first(), prominent = true)
                    if (sections.size > 1) {
                        Text(
                            "Earlier",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 20.dp),
                        )
                        sections.drop(1).forEach { WhatsNewBlock(it) }
                    }
                }
                loaded -> Text(
                    "The changelog could not be read. It lives in the repository, so it is " +
                        "there when there is a network.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // Clearance for the gesture bar as well as the page's own foot.
            Box(
                Modifier
                    .size(1.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = PebbleDim.navClearance),
            )
        }
    }
}

/**
 * A version and its bullets.
 *
 * [prominent] is the build in the hand: a step up in size and weight, because it is the one
 * the reader came for and the rest is reference.
 */
@Composable
private fun WhatsNewBlock(section: Changelog.Section, prominent: Boolean = false) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(
            section.title,
            style = if (prominent) {
                MaterialTheme.typography.headlineSmall
            } else {
                MaterialTheme.typography.titleMedium
            },
            color = MaterialTheme.colorScheme.onBackground,
        )
        section.bullets.forEach { bullet ->
            Row(Modifier.padding(top = 8.dp)) {
                Text(
                    "\u2022",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    bullet,
                    modifier = Modifier.padding(start = 10.dp),
                    style = if (prominent) {
                        MaterialTheme.typography.bodyLarge
                    } else {
                        MaterialTheme.typography.bodyMedium
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
