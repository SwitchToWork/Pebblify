package com.pebblify.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pebblify.data.Changelog
import com.pebblify.ui.pebble.PebbleDim
import com.pebblify.ui.pebble.PebbleType

/**
 * What changed, newest first.
 *
 * The changelog is a file on main, so this page is a reader rather than a list maintained in
 * the app: a section appears here when it is written into `CHANGELOG.md`, with no build needed
 * to change the text.
 *
 * A version's bullets are one card, so the page reads as a stack of releases rather than as one
 * long list — the same shape the rest of the app uses for anything grouped.
 */
@Composable
fun WhatsNewScreen(modifier: Modifier = Modifier) {
    var sections by remember { mutableStateOf<List<Changelog.Section>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        sections = Changelog.text()?.let { Changelog.parse(it) }.orEmpty()
        loaded = true
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = PebbleDim.gutter,
            end = PebbleDim.gutter,
            top = 8.dp,
            bottom = PebbleDim.navClearance,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (loaded && sections.isEmpty()) {
            item {
                Text(
                    "The changelog could not be read. It lives in the repository, so it is " +
                        "there when there is a network.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(sections, key = { it.title }) { section ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PebbleDim.cardPad, vertical = 14.dp),
            ) {
                Text(
                    section.title,
                    style = MaterialTheme.typography.titleMedium,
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
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
