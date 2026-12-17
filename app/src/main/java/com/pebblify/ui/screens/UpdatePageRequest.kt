package com.pebblify.ui.screens

import kotlinx.coroutines.flow.MutableStateFlow

/**
 * A request to open the update page full screen.
 *
 * The page is a screen, not a section of the settings sheet, so it cannot be opened from
 * inside the sheet by setting a local flag — the sheet is a child of the activity. A small
 * channel keeps the two apart, the same way the player asks for the playlist picker.
 */
object UpdatePageRequest {
    val open = MutableStateFlow(false)

    fun request() { open.value = true }

    fun clear() { open.value = false }
}
