# Why this is here, and why it is not compiled

Every lyrics file from [Mochy-Music](https://github.com/realidkroo/Mochy-Music), kept beside the
project as reference.

It is under `third_party/`, which is **not a Gradle source set** — nothing here is compiled, nothing
here can break a build, and no class in this directory reaches the APK.

## Why it cannot be dropped into a source set

- **Package.** Every file declares `package com.mochyy.mochymusic…` and imports their models,
  settings, DI and theme. `MetroLyrics.kt` alone imports ten of their classes.
- **Shaders.** `LyricsGlowLine.kt` uses AGSL — `createAgslShader`, `setAgslUniform`,
  `agslRenderEffect` — which is Android 13+ and has no JVM equivalent. This project's `sharedUi`
  also builds for the desktop target.
- **Size.** 18,888 lines across the whole lyrics area, 60 files, against a working engine that is
  already in place.

## What has been taken from it so far

Rebuilt in this project's own code, not copied:

- the line-state model — brightness, scale and weight per line position
- a multi-line column renderer, with the zoom removed and a fixed height
- the spring hand-over (`0.82 / 240`), the bounce, and the glow as a text shadow
- the Metro treatment, as type: −0.5sp tracking and 1.08 leading

## Licence

GPL-3.0, same as this project. See `LICENSE` beside this file.
