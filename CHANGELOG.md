# Changelog

What changed in each build, newest first. The update page reads this file, so a change is
recorded here when it is made rather than when a build is cut.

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
