# Mochy-Music — lyrics code

Every lyrics file from https://github.com/realidkroo/Mochy-Music, copied out so it can be read and
adapted on its own. Nothing here is wired into Pebblify; it is reference material.

## Licence

GPL-3.0, same as Pebblify. The original `LICENSE` is beside this file.

## What is here

60 Kotlin files, 1.2 MB. The ones that matter, by size:

| File | Lines | What it is |
|---|---|---|
| `ui/player/LyricsGlowLine.kt` | 2,362 | the glow renderer — **AGSL shaders** |
| `lyrics/LyricsUtils.kt` | 1,632 | parsing, timing, normalisation |
| `ui/player/LyricsScreen.kt` | 1,018 | the full-screen lyrics page |
| `ui/player/menu/LyricsToolSheets.kt` | 958 | the sheets |
| `ui/component/MetroLyrics.kt` | 891 | a distinct visual style |
| `ui/player/video/VideoModeLyrics.kt` | 742 | lyrics over video |
| `floating/PillLyrics.kt` | 633 | the floating pill |
| `lyrics/LyricsTranslationHelper.kt` | 617 | translation |
| `ui/player/lockscreen/LockScreenLyrics.kt` | 611 | lock screen |
| `ui/player/MiniLyricsTicker.kt` | 604 | the mini ticker |
| `lyrics/LyricsHelper.kt` | 602 | the provider chain |
| `lyrics/LyricsAutoSync.kt` | 158 | alignment — needs a PCM decoder |
| `lyrics/LyricsAligner.kt` | — | alignment |

## Two things to know before reusing any of it

**The animation is AGSL.** `LyricsGlowLine.kt` imports `createAgslShader`, `setAgslUniform`,
`agslRenderEffect` and `damageBoundary` from `ui/component`. Those are Android 13+ GPU shader APIs.
Pebblify's `sharedUi` is a multiplatform module that also builds for the JVM, where none of them
exist — so a port means Android-only, and the desktop target loses the animation.

**Everything is bound to their app.** Their package is `com.mochyy.mochymusic`, and each file pulls
in their models, settings, DI and theme. `MetroLyrics.kt` alone imports ten of their own classes.
A port is a rewrite against Pebblify's equivalents, not a copy.

## What Pebblify already has

Worth knowing before re-porting: the app already has a 3,069-line AMLL port (`top/met6/amll`) with
TTML parsing, word sweep and spring physics, plus 22 lyric providers. Mochy's engine is a different
implementation, not a newer one.
