<div align="center">

<br/>

<img src="Logo.png" alt="Pebblify app icon" width="160" />

# Pebblify

### A lossless-first music player for Android

<br/>

[![Latest release](https://img.shields.io/github/v/release/SwitchToWork/Pebblify?style=for-the-badge&labelColor=0d1117)](https://github.com/SwitchToWork/Pebblify/releases)
[![Downloads](https://img.shields.io/github/downloads/SwitchToWork/Pebblify/total?style=for-the-badge&labelColor=0d1117)](https://github.com/SwitchToWork/Pebblify/releases)
[![License](https://img.shields.io/github/license/SwitchToWork/Pebblify?style=for-the-badge&labelColor=0d1117)](https://github.com/SwitchToWork/Pebblify/blob/main/LICENSE)

<br/>

[**About**](#about) · [**Features**](#features) · [**What's new**](#whats-new) · [**Install**](#install) · [**Build**](#build) · [**Credits**](#credits)

---

</div>

## About

**Pebblify** is a free, open-source music player for Android, built on
[BitChord](https://github.com/kushagrasinghx/BitChord) and dressed in the
[Pebble](https://github.com/SwitchToWork/Auris) design language. Your local library, YouTube Music,
and sources you add yourself — with the lossless path kept intact end to end.

It is a fork: the engine, the sources and the playback are BitChord's, and the interface, the
identity and the icon set are this fork's own. Both are GPL-3.0, so this is too.

- **Author** — BonkerUnkil (Bonki), owned by MockUpToAlive · [Telegram](https://t.me/WorkFluentlySupport) · [Channel](https://t.me/MockUpToAlive)
- **Original client** — BitChord | kushagra · [kushagrasinghx/BitChord](https://github.com/kushagrasinghx/BitChord)
- **Design language** — Convx Project · [SwitchToWork/Auris](https://github.com/SwitchToWork/Auris)
- **Licence** — GPL-3.0 · [LICENSE](LICENSE) and [NOTICE](NOTICE)

## Features

| | |
|---|---|
| | Lossless playback with a bit-perfect path, and JamesDSP for equalisation |
| | Local library, YouTube Music, and sources you add yourself |
| | Pitch black as its own theme, alongside light and dark |
| | Pebble's corner and type scales applied to every Material control |
| | Lyrics from twenty-one providers, with line and word sync |
| | Downloads, local playlists and offline playback |
| | Home rows you order and hide yourself |
| | Rebranded end to end: the theme, the icon set, the About page, the changelog |

## What's new

The changelog lives in [CHANGELOG.md](CHANGELOG.md) and is readable inside the app under
**Settings → Update**, which is also where a new build is offered.

## Install

Download the APK from the [releases page](https://github.com/SwitchToWork/Pebblify/releases) and
open it. Android will ask you to allow installs from this source the first time.

Every build is signed with the same key, so an update installs over the previous one.

## Build

JDK 17+, the Android SDK, then:

```sh
./gradlew :app:assembleDevRelease
```

The APK lands in `app/build/outputs/apk/dev/release/`.

## Credits

**Pebblify** — by **BonkerUnkil (Bonki)**, age 20. Prompt engineering, Android debugging, UI/UX
design. Owned by **MockUpToAlive**. Telegram: [@WorkFluentlySupport](https://t.me/WorkFluentlySupport).

**BitChord** — the client this is forked from, by **kushagra**
([kushagrasinghx/BitChord](https://github.com/kushagrasinghx/BitChord)). Every feature under the
design is theirs; the app would not exist without it. Any redistribution must keep this credit.

**Zenith** — by **rezapranata089-bit** ([Zenith](https://github.com/rezapranata089-bit/Zenith)), a
fellow GPL-3.0 fork of BitChord. The unified mini/full player panel is ported from it.

**Auris** — the Pebble design language, by **Convx Project**
([SwitchToWork/Auris](https://github.com/SwitchToWork/Auris)).

**JamesDSP** — the native audio engine, by **James Fung**. Used with permission.

**Lastwave** — lyrics, by **Clash Projects** ([clashgram.org](https://clashgram.org)). Free and
key-less, and credited in the app as its terms ask.

**Material Symbols** — the icon set, by **Google LLC**
([material-design-icons](https://github.com/google/material-design-icons)).

**Echo** — the frame-accurate lyrics engine, by **EchoMusicApp**
([Echo-Music](https://github.com/EchoMusicApp/Echo-Music)).

Third-party components and their licences are listed in [NOTICE](NOTICE). All of it is free
software; this is too. See [LICENSE](LICENSE).

---

<div align="center">

**Not affiliated with Google, YouTube, Deezer, Tidal or any service named here.** Pebblify hosts no
media; it is an interface to your own storage and to services you sign in to. Provided as is, with
no warranty — you are responsible for how you use it.

</div>
