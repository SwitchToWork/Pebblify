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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pebblify.data.AppUpdateChecker
import com.pebblify.data.Changelog
import com.pebblify.ui.pebble.PebbleDim
import com.pebblify.ui.pebble.PebblifyIcons
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

/**
 * The update page, full screen.
 *
 * A screen rather than a section of the settings sheet, because it is opened on purpose after
 * an update and it carries a primary action of its own — download, or install. A sheet that
 * scrolls under a search field is the wrong place for a button that replaces the app.
 *
 * The layout follows the same order the design does: where this build stands, what changed,
 * then everything before it. The action sits at the foot where a thumb reaches it, not buried
 * under the changelog.
 */
@Composable
fun UpdateScreen(
    onClose: () -> Unit,
    /**
     * The app's own icon.
     *
     * The launcher icon can be changed at runtime, so a page that drew a glyph would be
     * advertising a different app than the one on the home screen. Null falls back to the glyph.
     */
    icon: Painter? = null,
) {
    val context = LocalContext.current
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }
    var sections by remember { mutableStateOf<List<Changelog.Section>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        sections = Changelog.text()?.let { Changelog.parse(it) }.orEmpty()
        loaded = true
    }
    LaunchedEffect(checking) {
        if (!checking) return@LaunchedEffect
        status = runCatching {
            AppUpdateChecker.check(context)
            AppUpdateChecker.available.value?.let { "Version ${it.version} is available" }
                ?: "You are on the newest build"
        }.getOrElse { "Could not check — try again when you are online" }
        checking = false
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(Modifier.fillMaxSize()) {
            // Top bar: back on the left, the version as the title. No menu — there is nothing
            // on this page worth hiding behind one.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    // These pages are full screen and draw from the top of the window, so the
                    // title landed under the clock and the back arrow was unreadable. The inset
                    // is the status bar's own height, which is the only number that is right on
                    // every phone.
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
                    "Update",
                    modifier = Modifier.padding(start = 8.dp),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    // Room for the action strip, taken out of the scrolling area rather than
                    // drawn over it. The changelog was passing under the bar and appearing beside
                    // it; a list that ends above the bar cannot do that.
                    .padding(bottom = 104.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = PebbleDim.gutter),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // The icon, then the title — PebbleTube's order, and it gives the page a head
                // before it starts listing anything.
                // Centred, like the What's new page.
                //
                // It was at the left edge, which read as a list item above a list rather than as
                // the head of a page. The other page centres its mark and this one is the same
                // kind of page, so it centres too — same plate, same size.
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 8.dp)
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
                        // The app's own mark, the same glyph the navigation bar, the Settings
                        // row and the What's new page use. A play triangle here was a placeholder
                        // that had nothing to do with the app.
                        Icon(
                            PebblifyIcons.LibraryFilled,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(52.dp),
                        )
                    }
                }
                Text(
                    "Pebblify $versionName is here",
                    modifier = Modifier.padding(top = 18.dp),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )

                // Only what is known. The release API gives a version and a body; it does not
                // give a size or a date, so no chip claims one.
                Row(
                    modifier = Modifier.padding(top = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Chip("v$versionName")
                    sections.getOrNull(1)?.let { Chip(it.title) }
                }

                val abi = AppUpdateChecker.available.value?.abi
                Text(
                    status ?: "Builds are published as releases. The app checks the newest one " +
                        "and offers it here and at launch." + (abi?.let { " This phone takes the $it build." } ?: ""),
                    modifier = Modifier.padding(top = 16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (sections.isNotEmpty()) {
                    Text(
                        "What changed",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 22.dp, bottom = 2.dp),
                    )
                    SectionCards(sections.first())
                    if (sections.size > 1) {
                        Text(
                            "Before this",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 22.dp, bottom = 2.dp),
                        )
                        sections.drop(1).forEach { SectionCards(it) }
                    }
                } else if (loaded) {
                    Text(
                        "The changelog could not be read. It lives in the repository, so it is " +
                            "there when there is a network.",
                        modifier = Modifier.padding(top = 12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                // Room for the action bar, so the last line is not trapped under it.
                //
                // This was Box(size(1.dp).padding(bottom = 88.dp)), which reserves one dp: size()
                // pins the box, and padding inside a pinned box adds nothing to the layout. The
                // last line of the changelog sat under the button because the space meant for it
                // was never there.
                Spacer(
                    Modifier
                        .height(96.dp)
                        .navigationBarsPadding(),
                )
            }
        }

        // The foot: a way out on the left, the action on the right, as PebbleTube has it.
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = PebbleDim.gutter, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "Not now",
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onClose() }
                    .padding(horizontal = 14.dp, vertical = 16.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                if (checking) "Checking…" else "Check for updates",
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable { if (!checking) { status = null; checking = true } }
                    .padding(vertical = 17.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

/** One pill in the header row. */
@Composable
private fun Chip(text: String) {
    Text(
        text,
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** A version's changes, one rounded card each — the shape PebbleTube's update page uses. */
@Composable
private fun SectionCards(section: Changelog.Section) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        section.bullets.forEach { bullet ->
            Text(
                markdown(bullet),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(PebbleDim.tile))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}

/**
 * A changelog line with its markdown read rather than printed.
 *
 * The file is written for a person reading it on GitHub — bold lead-ins, backticked symbols — and
 * the page was drawing those asterisks and backticks as characters. Two forms are enough for this
 * file: `**bold**` and `` `code` ``. Anything else is left alone rather than half-understood.
 */
@Composable
private fun markdown(source: String): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < source.length) {
        val bold = source.indexOf("**", i)
        val code = source.indexOf('`', i)
        val next = listOf(bold, code).filter { it >= 0 }.minOrNull()
        if (next == null) {
            append(source.substring(i))
            return@buildAnnotatedString
        }
        if (next > i) append(source.substring(i, next))
        if (next == bold) {
            val end = source.indexOf("**", next + 2)
            if (end < 0) {
                append(source.substring(next))
                return@buildAnnotatedString
            }
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                append(source.substring(next + 2, end))
            }
            i = end + 2
        } else {
            val end = source.indexOf('`', next + 1)
            if (end < 0) {
                append(source.substring(next))
                return@buildAnnotatedString
            }
            withStyle(
                SpanStyle(
                    fontFamily = FontFamily.Monospace,
                    background = MaterialTheme.colorScheme.surfaceVariant,
                    color = MaterialTheme.colorScheme.primary,
                ),
            ) {
                append(source.substring(next + 1, end))
            }
            i = end + 1
        }
    }
}
