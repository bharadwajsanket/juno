<div align="center">

# JUNO

### Feel the Resonance.

*A calm, local-first music player for Android.*

[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://android.com)
[![License](https://img.shields.io/github/license/bharadwajsanket/juno?style=flat-square&color=28a745)](LICENSE)
[![Release](https://img.shields.io/badge/Release-v7.5.4-black?style=flat-square)](https://github.com/bharadwajsanket/juno/releases/tag/v7.5.4)

[Features](#features) · [Variants](#variants) · [Backup & Portability](#backup--portability) · [Building](#building) · [License](#license)

</div>

---

## About JUNO

JUNO is a native Android music player designed to feel quiet, fluid, and personal. Stream music, play your local audio library, follow synced lyrics, and keep full ownership of your playlists and listening history.

---

## Features

- **Playback & Streaming** — Fast progressive streaming, local audio playback (MP3, FLAC, M4A, OGG, WAV), gapless transitions, crossfade, and sleep timer.
- **Liquid Glass & Living Sky** — Translucent glass navigation and player surfaces paired with a subtle time- and weather-aware sky.
- **Customizable Player & Mini-Player** — Light, Dark, and System themes, six mini-player styles, and configurable mini-player gestures.
- **Lyrics & Audio Control** — Synchronized multi-provider lyrics, 10-band parametric equalizer, and Google Cast / Android Auto support.
- **Spotify & YouTube Links** — Open shared Spotify or YouTube Music links directly in JUNO, and share universal YouTube links with anyone.

---

## Backup & Portability

Your library belongs to you. JUNO supports portable **`.juno`** personal archives via Android's file picker so you can back up and restore your playlists, liked songs, listening history, display name, equalizer presets, and preferences without an account.

---

## Variants

| Variant | Description |
|---|---|
| **FOSS** | F-Droid compatible build with zero Google Play Services |
| **GMS** | Includes Google Cast support |

Download the latest signed APKs from [GitHub Releases](https://github.com/bharadwajsanket/juno/releases/tag/v7.5.4).

---

## Building

Requires **JDK 21** and **Android SDK**.

```bash
git clone https://github.com/bharadwajsanket/juno.git
cd juno

# Debug build
./gradlew :app:assembleArm64FossDebug

# Release builds (configure keystore.properties first)
./gradlew :app:assembleArm64FossRelease :app:assembleArm64GmsRelease
```

---

## Upstream & License

JUNO is built on [BitChord](https://github.com/kushagrasinghx/BitChord)'s shared engine and is licensed under the **GNU General Public License v3.0**. See [LICENSE](LICENSE), [UPSTREAM_SYNC.md](docs/UPSTREAM_SYNC.md), and [GPL_COMPLIANCE.md](docs/GPL_COMPLIANCE.md).

<div align="center">
<sub>Crafted by <a href="https://github.com/bharadwajsanket">Sanket Bharadwaj</a></sub>
</div>
