# Upstream Synchronization Guide (BitChord → JUNO)

JUNO is a downstream project built on top of [BitChord](https://github.com/kushagrasinghx/BitChord) (`GPL-3.0`).  
This document defines how upstream BitChord updates are tracked, reviewed, and integrated without overwriting JUNO's branding, UI, JTE theming, Room database, or `foss`/`gms` flavors.

## 1. Repository & Remote Setup

- **Downstream repository:** `juno` (`main` branch)
- **Upstream remote:** `bitchord` → `https://github.com/kushagrasinghx/BitChord.git`
- **Upstream branch:** `main`
- **Baseline upstream commit pinned at migration start:** `06b658585891248bb7dafa117000b22540a96673` (`v1.10.1`)

Verify remotes:

```bash
git remote -v
```

## 2. Isolation Rules

1. **Never edit files under `upstream/bitchord/` directly** unless the change is an urgent, documented patch recorded in [JUNO_PATCHES.md](JUNO_PATCHES.md).
2. **All JUNO-specific behavior** (Hilt bindings, Room persistence hooks, `foss`/`gms` Cast/Drive isolation, JTE theming, UI) lives in JUNO-owned modules (`:engine:*`, `:core:*`, `:platform:*`, `:app`).
3. **Never expose BitChord UI** (`:sharedUi` or `com.music.bitchord.ui`) as JUNO's default experience.

## 3. Sync Procedure

When pulling a new upstream BitChord release or commit:

1. Fetch upstream:
   ```bash
   git fetch bitchord main --tags
   ```
2. Review upstream changes since the last pinned SHA:
   ```bash
   git log --oneline <LAST_PINNED_SHA>..bitchord/main -- shared/ app/src/main/java/com/music/bitchord/playback/ app/src/main/java/com/music/bitchord/download/
   ```
3. Create a sync branch:
   ```bash
   git checkout -b sync/bitchord-$(date +%Y%m%d)
   ```
4. Update the upstream subtree (`upstream/bitchord/`):
   ```bash
   git subtree pull --prefix=upstream/bitchord bitchord main --squash
   ```
   *(Or cherry-pick/merge into `upstream/bitchord/` if pulling a specific release tag.)*
5. Re-verify all patches listed in [JUNO_PATCHES.md](JUNO_PATCHES.md).
6. Run the upstream compatibility & regression test suite:
   ```bash
   ./gradlew :core:archive:testDebugUnitTest :app:testArm64FossDebugUnitTest :app:testArm64GmsDebugUnitTest
   ```
7. Update the pinned commit SHA in this file and open a PR for review before merging to `main`.
