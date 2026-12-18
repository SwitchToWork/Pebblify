# Changelog

What changed in each build, newest first. The update page reads this file, so a change is
recorded here when it is made rather than when a build is cut.

## v1.0.1

The lyrics, the player, and the pages that tell you about them.

- **Lyrics wrap now.** One line fills the space instead of being cut with an ellipsis. The sweep had `maxLines = 1` hardcoded in three places and ignored what it was asked for, so every word-synced sheet drew a single row whatever the caller wanted.
- **The lyrics keep time.** The line was picked from the half-second playhead rather than the per-frame lyric clock, so it changed late, and on a fast verse it appeared not to change at all. It reads the same clock the panel does now.
- **The clock is keyed on the song, not the playhead.** `PlaybackPosition` is one object reused for every track, so the clock never reset when the song changed and carried the previous track's time into the new one. That is why it was some songs and not others, by different amounts.
- **The 300ms lead is applied.** Line-synced sheets are meant to run a beat early — the code said so and the panel did it; the player's strip never asked. A sheet that should arrive early arrived on the beat, which reads as late.
- **One track's offset no longer leaks onto the next.** A track with no offset of its own kept the previous track's, so the error depended on what you had played before it.
- **The offset sheet says where the offset came from** — this song, all songs, or none.
- **A second sheet is used to measure the offset** instead of guessing it, and a sheet whose error grows across the song is refused, because that is a tempo mismatch and an offset would fix the first verse and break the last.
- **NetEase added**, the twenty-second lyric source.
- **One-hand player.** The artwork ends on an arc and that arc is the seek bar; every control on the right, inside thumb reach. A toggle in Settings and on the What's new page.
- **The artist name opens the artist page** in one-hand mode, as it does in the full player.
- **Long titles wrap to two lines** instead of being cut mid-word.
- **Update page and What's new page**, rebuilt in the shape they should have had: the icon, the version, the changes as cards, and Not now beside the action.
- **The update downloads the APK this phone can install.** A release carries one per architecture and the picker took the first, which installs the wrong build on half the devices.
- **What's new offers the feature, not just its name** — the one-hand switch on that page is the same setting as the one in Settings.

## v1.0.0

The first release under this version. Pebblify is the BitChord engine in the Pebble design
language, and this is the point where the two stopped being separable.

**Interface**

- The Pebble corner scale is applied to every Material control — 10, 14, 18, 22 and 28 — so a
  button, a dialog and a card are drawn by the same system rather than by Material's defaults.
- The type scale is Pebble's, all fifteen slots. Headings were a step small against the design
  they were drawn from.
- Material's colour scheme now comes from the palette whole, instead of the accent and the
  surfaces being painted over Material's defaults. Tertiary, error, the containers and the
  outlines are Pebble's.
- Pitch black is its own theme, not a variant of dark.

**Setup**

- The last page is credits only: who made this, and where to reach them.
- Labels were drawing a divider colour as text; they are legible now.
- The maintainer's picture is back on the last page.

**About**

- The support channel and the maintainer's channel, each with its own live picture and member
  count read from Telegram's own preview page.
- What's new, one tap from the version it changed to.

**Updates**

- The Update page is a screen of its own, with the changelog in it: what changed in this build,
  then everything before.
- Builds are signed with one committed key, so an update installs over the previous one
  instead of asking for an uninstall.

**Lyrics**

- Lastwave added as a provider, alongside the twenty already there.

**Repository**

- README rewritten short, with every credit kept.

## v0.9.0

- The BitChord feature set: Top Picks, Find Your Mood, the Home rows editor, Mixes.
- Pitch black as its own theme, not a variant of dark.
- Podcasts and Radio removed.
- The player's centre button opens the playlist picker.
