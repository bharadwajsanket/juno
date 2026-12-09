<div align="center">

# JUNO

### Feel the Resonance.

<p>
  <em>A local-first, modular Android music player built on BitChord's engineering foundation, Liquid Glass aesthetics, and user-owned personal data.</em>
</p>

<p>
  <a href="https://android.com"><img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android"></a>
  <a href="https://kotlinlang.org"><img src="https://img.shields.io/badge/Kotlin-2.3.10-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin"></a>
  <a href="https://developer.android.com/jetpack/compose"><img src="https://img.shields.io/badge/Compose-1.10.2-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose"></a>
  <a href="LICENSE"><img src="https://img.shields.io/github/license/bharadwajsanket/juno?style=for-the-badge&color=28a745" alt="License"></a>
  <a href="https://github.com/bharadwajsanket/juno/releases"><img src="https://img.shields.io/badge/Release-v7.5.4-blue?style=for-the-badge" alt="Release"></a>
</p>

<br>

[Overview](#overview) · [What's New](#whats-new-in-v754--cosmic-resonance) · [Features](#features) · [Architecture](#architecture) · [Tech Stack](#tech-stack) · [Build](#build-instructions) · [Upstream & Licensing](#upstream--licensing) · [License](#license)

</div>

<br>

---

## Overview

JUNO (`bharadwaj.juno.music`) is a native Android music player built with Jetpack Compose, Media3/ExoPlayer, and Material 3. It combines YouTube Music streaming, local audio playback, offline downloads, synchronized lyrics, Living Sky atmosphere, and portable `.juno` personal archives — backed by [BitChord](https://github.com/kushagrasinghx/BitChord)'s shared engine modules.

> **Current release:** v7.5.4 (`versionCode = 754`) — Cosmic Resonance

<br>

---

## What's New in v7.5.4 — Cosmic Resonance

### Cosmic Resonance Identity & Liquid Glass
- **Cosmic Resonance branding** — New optical-glass app icon, adaptive monochrome icon, splash branding, and `"Feel the Resonance."` identity.
- **Liquid Glass design system** — Real-time AGSL `RuntimeShader` optical refraction (`API 33+`), subtle chromatic dispersion, press-and-hold magnification, continuous drag physics, and adaptive scroll contraction on the floating navigation bar.
- **Full Light, Dark & System theme parity** — Main Player, Mini-Player, Search, Home, and Settings all follow the active theme cleanly without double-layered glass artifacts.

### Playback, Caching & Sharing
- **Faster playback startup** — Tuned Media3 `DefaultLoadControl` (`600ms` initial playback buffer, `1500ms` rebuffer), shared `OkHttpClient` connection pool, and cold-start cache preservation.
- **Bounded Liked-Song Cache** — Dedicated `512 MiB` LRU local cache (`@LikedCache`) automatically caches streamed segments of liked songs without turning likes into full offline downloads.
- **Spotify inbound links** — Open `open.spotify.com` and `spotify:` track, album, playlist, and artist links inside JUNO using public metadata resolution.
- **Canonical sharing** — External share actions generate universally accessible `https://www.youtube.com/...` links.

### Personal Data Portability (`.juno`) & Living Sky
- **`.juno` Personal Archive** — Versioned, SHA-256 verified ZIP archive exporting/restoring playlists, liked tracks, listening history, play counts, profile name, appearance/mini-player/gesture preferences, and EQ presets.
- **Uninstall preparation & Auto Backup** — Configured `backup_rules.xml` / `data_extraction_rules.xml` and added **Prepare for Uninstall / Back Up My Data** in Settings.
- **Refined Mini-Player & Player** — 6 mini-player background styles (`Follow Theme`, `Blur`, `Glow`, `Animated`, `Live Mesh`, `Glass`), configurable tap/double-tap/swipe/long-press gestures, and a clean 5-button bottom action bar in Main Player.
- **Subtle Living Sky** — Distant low-contrast birds (day & clear night) and independently twinkling + stationary stars with reduced-motion support.

<br>

---

## Features

### Playback & Audio
- Stream from YouTube Music or JioSaavn fallback, plus local device audio playback
- Progressive streaming with tuned Media3 `DefaultLoadControl` and gapless / crossfade playback
- Background playback via Media3 `MediaLibraryService` and Android Auto / Google Cast (`gms` flavor)
- 10-band parametric equalizer with dynamic preamp headroom management
- Sleep timer, repeat modes, shuffle, and format/codec display

### Library & Personal Data
- Offline Room database (`song.db`) with playlists, liked songs, listening history, and play stats
- Portable `.juno` export/import via Android Storage Access Framework (Merge & Replace modes)
- Offline download manager and M3U / CSV / Spotify playlist import
- Local audio scanner (MP3, FLAC, M4A, OGG, WAV, etc.)

### Lyrics & Discovery
- Real-time synchronized lyrics with multiple providers (LRCLib, BetterLyrics, KuGou, Paxsenix, SimP Music, YouLyPlus, YouTube)
- Home feed with Living Sky, Quick Picks, Speed Dial, charts, new releases, and ShazamKit audio recognition
- Online & local search with instant suggestions

<br>

---

## Architecture

JUNO uses a modular Gradle architecture separating BitChord upstream shared code, JUNO domain/archive modules, playback/lyrics engines, API providers, and the Jetpack Compose UI:

```text
JUNO/
├── app/                      # Compose UI, Hilt DI, Room DB, Media3 MusicService, GMS/FOSS flavors
├── upstream/bitchord/shared/ # Upstream BitChord KMP shared module (GPL-3.0)
├── core/
│   ├── model/                # Shared domain models
│   └── archive/              # Versioned .juno archive codec + SHA-256 verification
├── engine/
│   ├── lyrics/               # Unified lyrics engine adapter
│   └── playback/             # Stream resolver adapter
├── innertube/                # YouTube Music API client
├── jiosaavn/                 # JioSaavn stream/metadata client
├── paxsenixlyrics/           # Paxsenix lyrics client
├── shazamkit/                # Audio recognition + C++ vibrafp fingerprinting
└── canvas/, applecanvas/, artistvideo/, junomusiccanvas/
```

<br>

---

## Tech Stack

| Layer | Library / Tool |
|---|---|
| Language | Kotlin 2.3.10 |
| UI | Jetpack Compose 1.10.2 + Material 3 |
| Navigation | Compose Navigation |
| Dependency Injection | Hilt (Dagger 2.59.1) |
| Playback | Media3 ExoPlayer 1.7.1 + MediaLibraryService |
| Database | Room 2.8.4 (SQLite) |
| Preferences | DataStore 1.2.0 |
| Image Loading | Coil 3.3.0 |
| Networking | OkHttp + Ktor 3.4.0 |
| Build | AGP 9.0.0, Gradle KTS, KSP 2.3.5 |
| SDK | Min SDK 26 (Android 8.0) · Target SDK 36 · Compile SDK 37 |

<br>

---

## Build Instructions

### Prerequisites
- Android Studio Narwhal / Meerkat or newer
- JDK 21
- Android SDK (Compile SDK 37 / Build Tools 36.0.0)

### Clone
```bash
git clone https://github.com/bharadwajsanket/juno.git
cd juno
```

### Build Variants
| Dimension | Values | Description |
|---|---|---|
| `variant` | `foss` (default), `gms` | `foss` = F-Droid compatible, no Google Play Services. `gms` = includes Google Cast. |
| `abi` | `arm64`, `armeabi`, `x86`, `x86_64`, `universal` | Target CPU architecture |

### Tests & Release Builds
```bash
# Run unit tests
./gradlew :core:archive:testDebugUnitTest :app:testArm64FossDebugUnitTest :app:testArm64GmsDebugUnitTest

# Build signed release APKs (configure keystore.properties first)
cp keystore.properties.template keystore.properties
./gradlew :app:assembleArm64FossRelease :app:assembleArm64GmsRelease
```

<br>

---

## Upstream & Licensing

- [Upstream Sync Guide (BitChord → JUNO)](docs/UPSTREAM_SYNC.md)
- [JUNO Patches Registry](docs/JUNO_PATCHES.md)
- [GPL-3.0 Compliance Notes](docs/GPL_COMPLIANCE.md)
- [`.juno` Personal Archive Specification](docs/JUNO_ARCHIVE_SPEC.md)

## License

JUNO is released under the **GNU General Public License v3.0** (`GPL-3.0`). See [LICENSE](LICENSE) for the full license text.

<div align="center">
<sub>Built by <a href="https://github.com/bharadwajsanket">Sanket Bharadwaj</a></sub>
</div>
