# JUNO Personal Archive (`.juno`) Specification — Version 1

The `.juno` format is JUNO's portable, versioned, user-owned personal data archive. It is a standard UTF-8 ZIP container with structured JSON payloads, validated optional artwork assets, and SHA-256 integrity verification.

## 1. Archive Layout

```text
juno-backup-YYYY-MM-DD.juno
├── manifest.json
├── checksums.json
├── data/
│   ├── profile.json
│   ├── preferences.json
│   ├── playlists.json
│   ├── liked_tracks.json
│   ├── library.json
│   ├── history.json
│   └── equalizer.json
└── assets/
    └── <playlist-id>.<png|jpg|webp>
```

## 2. Manifest (`manifest.json`)

- `format`: Always `"juno-personal-archive"`.
- `formatVersion`: Integer container version (`1`).
- `dataSchemaVersion`: Integer schema version (`1`).
- `exportedAt`: ISO-8601 UTC timestamp.
- `sourceApp`: `{ "name": "JUNO", "versionName": "...", "versionCode": ... }`.
- `capabilities`: List of exported sections.
- `checksumAlgorithm`: `"SHA-256"`.

## 3. Exported vs. Excluded Data

- **Exported:** Display name, onboarding completion, theme/JTE/Liquid Glass/audio preferences, playlists (with ordering and descriptions), liked tracks, library tracks (with local path hints), listening history, equalizer state & custom presets, and portable playlist artwork.
- **Explicitly Excluded:** Passwords, OAuth/Spotify tokens (`SpotifySpDcKey`, `SpotifyAccessTokenKey`), InnerTube cookies, Discord RPC tokens, proxy credentials, API secrets, and copyrighted cached/downloaded audio binaries. Local audio files are referenced by metadata and `localPathHint`, with a user-facing notice that external audio files must be transferred separately.

## 4. Import Modes & Conflict Resolution

- **Merge (`JunoImportMode.MERGE`):** Adds missing playlists, tracks, history, and presets using stable IDs while preserving existing user records.
- **Replace (`JunoImportMode.REPLACE`):** Replaces selected categories inside a single database transaction after explicit user confirmation.

## 5. Security & Integrity Guarantees

1. **ZIP Path Traversal Guard:** Rejects `..`, `.`, leading `/`, `\`, and null bytes.
2. **Decompression Bomb Guard:** Enforces `MAX_ENTRIES = 500`, `MAX_ENTRY_BYTES = 16 MiB`, `MAX_TOTAL_BYTES = 64 MiB`.
3. **Asset Validation:** Verifies PNG/JPEG/WebP magic bytes and caps each asset at `2 MiB`.
4. **Checksum Verification:** Verifies every entry against `checksums.json` (`SHA-256`) before any database write.
5. **Transactional Rollback:** All Room writes run inside `withTransaction` so failed imports never leave partial state.

## 6. Cross-Version Compatibility

- Unknown JSON fields are ignored (`ignoreUnknownKeys = true`).
- Missing optional fields fall back to safe defaults.
- `JunoArchiveMigration.migrateToCurrent` translates older `dataSchemaVersion` archives to the current schema independently of Room database version numbers.
- Archives with `formatVersion` or `dataSchemaVersion` newer than supported fail cleanly with an update prompt.
