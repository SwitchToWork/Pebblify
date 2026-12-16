package com.pebblify.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.pebblify.ui.pebble.PebbleDim
import com.pebblify.ui.pebble.PebbleType
import com.pebblify.ui.pebble.pebble

/**
 * The last crash, on screen, with a button that copies it.
 *
 * A crash on a phone with no PC used to leave nothing anybody could send — the trace was
 * written to internal storage, which needs adb or a rooted phone to read. This shows it on
 * the next launch instead, selectable and copyable, so one tap produces something to paste.
 */
@Composable
internal fun CrashReportSheet(
    report: String,
    onDismiss: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(PebbleDim.card))
                .background(pebble.card)
                .border(1.dp, pebble.hair, RoundedCornerShape(PebbleDim.card))
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "Last crash",
                style = PebbleType.title,
                fontWeight = FontWeight.SemiBold,
                color = pebble.ink,
            )
            Text(
                "Copy this and send it. It names the file and line that failed.",
                style = PebbleType.caption,
                color = pebble.muted,
            )
            SelectionContainer {
                Text(
                    text = report.takeLast(4000),
                    color = pebble.ink,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Copy",
                    style = PebbleType.row,
                    fontWeight = FontWeight.SemiBold,
                    color = pebble.accent,
                    modifier = Modifier
                        .clickable {
                            runCatching {
                                val clipboard = context
                                    .getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(
                                    ClipData.newPlainText("Pebblify crash", report),
                                )
                            }
                            onDismiss()
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                )
                Text(
                    "Close",
                    style = PebbleType.row,
                    color = pebble.muted,
                    modifier = Modifier
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
        }
    }
}
