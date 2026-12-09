# JUNO-Specific Patches & Customizations Registry

This file tracks every JUNO-specific modification or adapter that sits on top of BitChord's upstream engine, so upstream syncs remain predictable and reviewable.

## Patch Policy

- Prefer **adapter classes** in `bharadwaj.juno.music.*` over modifying `upstream/bitchord/*`.
- Any unavoidable modification to an upstream-derived file must carry a `// JUNO-PATCH:` comment with the patch ID from this file and a GPL-3.0 §5(a) modification notice.

## Active Patch & Adapter Ledger

| ID | Area | Location | Reason | Upstream Impact |
|---|---|---|---|---|
| `JUNO-001` | DI / Lifecycle | `:engine:*` Hilt modules | Bridge BitChord's shared engine into JUNO's Hilt `SingletonComponent` | Zero edits to upstream |
| `JUNO-002` | Persistence | `app` Room `InternalDatabase` + `:core:archive` | Persist playback history, playlists, downloads, and `.juno` archives | Zero edits to upstream |
| `JUNO-003` | Product Flavors | `app` `foss` / `gms` source sets | Isolate Google Cast and GMS dependencies from `foss` (F-Droid) builds | Zero edits to upstream |
| `JUNO-004` | Branding & UI | `app` JTE + Liquid Glass | Retain JUNO Theme Engine (JTE), Cosmic Resonance branding, Home/Search/Library/Player UI | `:sharedUi` excluded |
| `JUNO-005` | Audio Recognition | `:shazamkit` + `vibrafp` | Retain JUNO's ShazamKit + C++ `vibrafp` fingerprinting | Independent module |
| `JUNO-006` | Build / AGP 9.0 | `upstream/bitchord/shared/build.gradle.kts` | Use `com.android.kotlin.multiplatform.library` + `androidLibrary {}` for AGP 9.0 KMP compatibility | 1-block build script patch |
