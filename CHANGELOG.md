# JUNO Changelog

---

## v7.5.4 — Cosmic Resonance
*Released: December 2026*

### ✨ New & Redesigned
- **Cosmic Resonance Identity** — New optical-glass Cosmic Resonance launcher, adaptive monochrome, splash, and About branding (`"Feel the Resonance."`).
- **Liquid Glass Navigation & Surfaces** — Real-time AGSL `RuntimeShader` optical lens refraction, chromatic dispersion, press-and-hold magnification, continuous drag physics, and adaptive scroll contraction with Light/Dark/System theme parity.
- **`.juno` Personal Archive** — Versioned, SHA-256 verified portable backup/restore for playlists, liked tracks, listening history, play counts, profile name, appearance/mini-player/gesture/redirect settings, and EQ presets, plus **Prepare for Uninstall / Back Up My Data**.
- **Spotify Inbound Links** — Handle `open.spotify.com` and `spotify:` track, album, playlist, and artist links in JUNO using public metadata resolution.
- **Bounded Liked-Song Cache** — Dedicated `512 MiB` LRU local cache (`@LikedCache`) for streamed liked songs, separate from full offline downloads.
- **Welcome Setup & Mini-Player Customization** — Clean app-themed single-page onboarding, 6 mini-player background styles (`Follow Theme`, `Blur`, `Glow`, `Animated`, `Live Mesh`, `Glass`), and configurable mini-player gestures.

### 🔧 Improved & Fixed
- **Playback Startup Latency** — Added tuned Media3 `DefaultLoadControl` (`600ms` initial playback buffer, `1500ms` rebuffer), shared `OkHttpClient` connection pool, and cold-start cache preservation.
- **Collapsed Mini-Player Touch Bounds** — Synchronized `BottomSheet` layout translation and pointer hit-testing with the collapsed mini-player pill so content above it remains responsive.
- **Search Navigation** — Fixed unselected-tab tap release handling and cleared keyboard/focus on tab switches so navigating from Search works without pressing Back first.
- **Main Player & Light Mode Glass** — Added Light Mode player styling, removed the redundant bottom Equalizer pill (5 clean bottom controls; EQ remains in 3-dot menu), and eliminated double-layered glass on SearchBar and ChipsRow.
- **Canonical YouTube Share Links** — External sharing now emits public `https://www.youtube.com/...` URLs instead of `juno.music` links.
- **APK Size Optimization** — Removed unused `youtubedl-android` native binaries and broken font files, reducing release APKs to ~35.5 MiB (FOSS) and ~37.7 MiB (GMS).

---

## v6.5.4 — Playback Recovery & Notification Stabilization
*Released: October 2026*

### 🚀 Recovered & Fixed

- **YouTube stream playback recovery** — Fully resolved stream 403 Forbidden and UNPLAYABLE errors with authenticated client headers and dynamic stream extraction.
- **Media notification duplication fix** — Eliminated duplicate notification cards generated on Play/Pause toggles. Foreground lifecycle now updates the existing notification in-place with album art and playback controls.
- **Screen Casting preservation** — Maintained complete Google Cast discovery, connection, and audio routing (`CastConnectionHandler`) in production GMS builds.
- **Production release signing** — Cleanly configured production release builds under `bharadwaj.juno.music` for both GMS and FOSS editions.

---

## v6.5.4 (Initial) — Nature Reborn
*Released: August 2026*

### ✨ New

- **Redesigned landscape player** — CarPlay-inspired split-panel layout with album artwork on the left and a tabbed control/lyrics/queue panel on the right. The previous rotated-portrait design is gone.
- **Landscape tab persistence** — The selected landscape panel (Controls, Lyrics, Queue) is now preserved when rotating the screen.
- **Nature Reborn visual system** — Depth-based navigation transitions (scale + fade), refined artwork shadow rendering, and palette-driven dynamic theming across the full app.
- **Haptic feedback system** — Distinct haptic patterns for navigation, seek, playback toggle, EQ interaction, and error states.
- **New share format** — All share links now use `https://juno.music/watch?v={id}` and are verified App Links.
- **Unified action dock in landscape** — Single action row under artwork with Lyrics, Sleep Timer, EQ, Repeat, Shuffle, and More. No duplicate controls.

### 🔧 Improved

- **Equalizer stability** — Audio processor now validates format before applying EQ profiles, eliminating a class of ExoPlayer playback errors that occurred when switching tracks.
- **Dynamic theme extraction** — Coil image requests for color sampling are now capped at 200×200px, reducing memory usage on every track change.
- **Playback state flows** — Switched from `SharingStarted.Lazily` to `SharingStarted.WhileSubscribed(5000)` for correct upstream lifecycle management.
- **Search behavior** — Single tap opens search screen. Double tap activates the search bar and opens the keyboard. No more random keyboard appearances.
- **Manifest permissions** — Permissions are organized by category with clear documentation. Unused permissions removed.

### 🐛 Fixed

- Audio clipping when using EQ profiles with high gain bands
- Landscape player showing duplicate action buttons
- Landscape player tab resetting to Controls on every screen rotation
- Search keyboard appearing on single tap without user action
- Portrait queue bottom sheet briefly appearing during landscape player load
- Share links using the old `share.junomusic.fun` domain

### 🔒 Security

- Release builds no longer emit internal logs (session state, media IDs, error details) to logcat
- Removed `ACCESS_FINE_LOCATION` and `ACCESS_COARSE_LOCATION` permissions that were declared but not used

---

## v5.5.4 — Motion & Polish
*Previous stable release*

- Unified `JUNOMotion` animation token system
- Spring-based artwork crossfades in Mini Player and full Player
- `.bounceClick` touch feedback modifier applied throughout
- Corner shapes, spacing, and shimmer loading states unified
- Optimized lazy list recomposition performance
- Navigation transitions standardized

---

## v4.x — Living Environment
*Legacy*

- Living Sky procedural rendering engine
- Real-time weather-responsive now-playing visuals
- Local media library foundations

---

*Full commit history available on [GitHub](https://github.com/bharadwajsanket/juno).*
