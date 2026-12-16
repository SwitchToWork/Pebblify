package com.pebblify.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pebblify.data.model.HomeLayout
import com.pebblify.data.model.HomeSectionPref
import com.pebblify.ui.pebble.PebbleDim
import com.pebblify.ui.pebble.PebbleType
import com.pebblify.ui.pebble.pebble

/**
 * The editor for Home's rows: their order and whether each one shows.
 *
 * Ported from the app this one was modelled on. A row is named by a stable key, so a
 * choice survives refetches, restarts and new shelves appearing above it — and a shelf
 * the editor has never seen is not in this list at all, which is why it appears on Home
 * without anyone having to have switched it on.
 */
@Composable
internal fun HomeLayoutDialog(
    current: HomeLayout,
    onDismiss: () -> Unit,
    onApply: (HomeLayout) -> Unit,
) {
    var working by remember(current) {
        mutableStateOf(current.sections.ifEmpty { emptyList() })
    }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(PebbleDim.card))
                .background(pebble.card)
                .border(1.dp, pebble.hair, RoundedCornerShape(PebbleDim.card))
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                "Home rows",
                style = PebbleType.title,
                fontWeight = FontWeight.SemiBold,
                color = pebble.ink,
            )
            Text(
                "Move a row to reorder it, or switch it off to hide it.",
                style = PebbleType.caption,
                color = pebble.muted,
            )
            Spacer(Modifier.size(10.dp))

            if (working.isEmpty()) {
                // Nothing arranged yet: say what that means rather than showing an
                // empty editor, which would read as "Home has no rows".
                Text(
                    "Home is showing every row the feed sends, in its own order. " +
                        "Move one to start arranging them.",
                    style = PebbleType.row,
                    color = pebble.muted,
                )
            } else {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    working.forEachIndexed { index, pref ->
                        RowPrefRow(
                            pref = pref,
                            canMoveUp = index > 0,
                            canMoveDown = index < working.lastIndex,
                            onToggle = { on ->
                                working = working.toMutableList().also {
                                    it[index] = pref.copy(visible = on)
                                }
                            },
                            onUp = {
                                working = working.toMutableList().also {
                                    val above = it[index - 1]
                                    it[index - 1] = pref
                                    it[index] = above
                                }
                            },
                            onDown = {
                                working = working.toMutableList().also {
                                    val below = it[index + 1]
                                    it[index + 1] = pref
                                    it[index] = below
                                }
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.size(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Restore default",
                    style = PebbleType.row,
                    color = pebble.muted,
                    modifier = Modifier
                        .clickable {
                            working = emptyList()
                            onApply(HomeLayout.Default)
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "Done",
                    style = PebbleType.row,
                    fontWeight = FontWeight.SemiBold,
                    color = pebble.accent,
                    modifier = Modifier
                        .clickable { onApply(HomeLayout(sections = working)) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
        }
    }
}

/** One row of the editor: its name, a switch, and the two moves. */
@Composable
private fun RowPrefRow(
    pref: HomeSectionPref,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onToggle: (Boolean) -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            pref.title,
            style = PebbleType.row,
            color = pebble.ink,
            modifier = Modifier.weight(1f),
        )
        MoveGlyph("▲", enabled = canMoveUp, onClick = onUp)
        MoveGlyph("▼", enabled = canMoveDown, onClick = onDown)
        Spacer(Modifier.width(6.dp))
        Switch(checked = pref.visible, onCheckedChange = onToggle)
    }
}

@Composable
private fun MoveGlyph(text: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = PebbleType.caption,
            color = if (enabled) pebble.ink else pebble.muted.copy(alpha = 0.3f),
        )
    }
}
