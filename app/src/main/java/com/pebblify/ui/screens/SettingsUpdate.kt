package com.pebblify.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pebblify.data.AppUpdateChecker
import com.pebblify.data.Changelog
import com.pebblify.ui.pebble.PebbleDim

/**
 * What version this is, and what changed to get here.
 *
 * The changelog is a file on main, read at runtime, so a section appears here when it is
 * written — no build needed to change the words. The installed version comes from the package
 * rather than from a constant, so it cannot drift from the APK it is describing.
 *
 * The check is the same AppUpdateChecker the launch dialog uses; this page only gives it a
 * door to be opened on purpose.
 */
@Composable
internal fun UpdateSettingsPage() {
    val context = LocalContext.current
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }
    var sections by remember { mutableStateOf<List<Changelog.Section>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        sections = Changelog.text()?.let { Changelog.parse(it) }.orEmpty()
        loaded = true
    }

    // The row above only sets the flag; the ask happens here. Above the list because a
    // LazyListScope lambda is not composable, and an effect inside one does not compile.
    LaunchedEffect(checking) {
        if (!checking) return@LaunchedEffect
        // Wrapped: the checker guards its own fetch, but not the two reads after it, and a
        // throw here would take the whole page down rather than just failing the check.
        result = runCatching {
            AppUpdateChecker.check(context)
            AppUpdateChecker.available.value?.let { "Version ${it.version} is available" }
                ?: "You are on the newest build"
        }.getOrElse { "Could not check — try again when you are online" }
        checking = false
    }

    // A plain Column, not a LazyColumn.
    //
    // The settings sheet draws its pages inside Column(Modifier.verticalScroll(...)), and a
    // lazy list inside a vertically scrolling parent is measured with an infinite height
    // constraint and throws. The sheet scrolls; this page only has to lay itself out.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = PebbleDim.gutter, end = PebbleDim.gutter, bottom = PebbleDim.navClearance),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        run {
            Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                Text(
                    "Pebblify $versionName",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    "Builds are published as releases. The app checks the newest one and " +
                        "offers it here and at launch.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        run {
            SettingsRow(
                icon = com.pebblify.ui.pebble.PebblifyIcons.Refresh,
                title = if (checking) "Checking…" else "Check for updates",
                subtitle = result ?: "Ask the releases page now rather than at the next launch",
                onClick = {
                    if (!checking) {
                        checking = true
                        result = null
                    }
                },
            )
        }
        // Branch on the list alone, not on the list and the flag.
        //
        // It read `loaded && sections.isEmpty()` and then called sections.first() in the else.
        // On the first composition the flag is false and the list is empty, so the else ran
        // and first() threw NoSuchElementException — the page crashed before the fetch could
        // ever return. An empty list is the loading state; nothing is drawn for it.
        if (sections.isEmpty()) {
            if (loaded) {
                run {
                    Text(
                        "The changelog could not be read. It lives in the repository, so it " +
                            "is there when there is a network.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            // What's new is this version; the changelog is everything before it. Two headings
            // rather than one long list, because "what changed in the build I am holding" and
            // "what changed over the project's life" are different questions.
            run {
                Text(
                    "What's new",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 14.dp, bottom = 2.dp),
                )
            }
            SectionBlock(sections.first())
            if (sections.size > 1) {
                run {
                    Text(
                        "Changelog",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 18.dp, bottom = 2.dp),
                    )
                }
                sections.drop(1).forEach { section ->
                    SectionBlock(section)
                }
            }
        }
    }
}

/** A version's heading and its bullets, as one block. */
@Composable
private fun SectionBlock(section: Changelog.Section) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(
            section.title,
            style = MaterialTheme.typography.titleMedium,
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
