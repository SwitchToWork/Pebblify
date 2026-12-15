package com.pebblify.ui.player

import com.pebblify.data.model.Song
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * A song the listener asked to put in a playlist, on its way to the picker.
 *
 * The player cannot open the picker itself: the sheet lives in the app's host, and the
 * player's own host is built at startup with nothing of the screen in it. So the player
 * leaves the song here and the app, which owns the sheet, picks it up.
 *
 * One value, cleared by whoever handles it. A request that nobody handles is not an
 * error — the control that made it is only drawn when the app is there to answer.
 */
object PlaylistPickRequest {
    val song = MutableStateFlow<Song?>(null)

    fun ask(song: Song) {
        this.song.value = song
    }

    fun clear() {
        song.value = null
    }
}
