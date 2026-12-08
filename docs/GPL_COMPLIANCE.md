# GPL-3.0 Compliance & Source Distribution

JUNO is free software licensed under the **GNU General Public License v3.0 (GPL-3.0)**, incorporating upstream engine code from [BitChord](https://github.com/kushagrasinghx/BitChord) (also GPL-3.0).

## 1. Upstream Attribution & Notices

- **Upstream Project:** BitChord (`https://github.com/kushagrasinghx/BitChord`, commit `06b658585891248bb7dafa117000b22540a96673`)
- **Upstream License:** GPL-3.0 (`LICENSE`)
- **Upstream Location:** `upstream/bitchord/shared/`
- **Modification Notice (GPL-3.0 §5(a)):** Any file derived from BitChord that is modified for JUNO build or platform compatibility carries an explicit `// JUNO-PATCH(...)` notice and is cataloged in [JUNO_PATCHES.md](JUNO_PATCHES.md).

## 2. Flavor Isolation (`foss` vs `gms`)

- **`foss` flavor:** Contains **no** Google Play Services, Firebase, Crashlytics, or Google Cast SDK dependencies, keeping F-Droid / pure-FOSS distribution 100% free software.
- **`gms` flavor:** Isolates Google Cast (`play-services-cast-framework`), Google Sign-In (`play-services-auth`), Google Drive API, and Firebase to `gmsImplementation` and `app/src/gms/`.

## 3. Corresponding Source Availability (GPL-3.0 §6)

Whenever JUNO release APKs are distributed:
1. Tag the exact release commit in Git.
2. Provide the complete corresponding source code, including `upstream/bitchord/shared/`, all JUNO modules (`:core:*`, `:engine:*`, `:app`), `build.gradle.kts`, `settings.gradle.kts`, and `gradle/libs.versions.toml` (excluding private `keystore.properties` and `app/keystore/*.keystore`).
3. Include `LICENSE` (GPL-3.0), `docs/UPSTREAM_SYNC.md`, and `docs/JUNO_PATCHES.md` in the source distribution.
