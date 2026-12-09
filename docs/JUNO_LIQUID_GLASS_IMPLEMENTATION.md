# JUNO — Liquid Glass Navigation Implementation

**Branch:** `feat/liquid-glass-navigation`  
**Package:** `bharadwaj.juno.music` (`versionName = "7.5.4"`, `versionCode = 754`)

---

## 1. Architecture & Shader Upgrades

1. **Vendored `Kyant0/backdrop` (`2.0.0` -> `2.0.2` bugfixes)**:
   - `app/src/main/kotlin/bharadwaj/juno/music/ui/theme/backdrop/internal/Shaders.kt`:
     - Fixed `radiusAt(coord, cornerRadii)` -> `radiusAt(centeredCoord, cornerRadii)` across `RoundedRectRefractionShaderString`, `RoundedRectRefractionWithDispersionShaderString`, `DefaultHighlightShaderString`, and `AmbientHighlightShaderString`.
     - Added `DropletMagnifyShaderString` (adapted from `styropyr0/PrismalAGSL` `droplet_magnify.agsl`, MIT License) for spherical dome magnification (`dome = sqrt(1.0 - r * r)`, `scale = 1.0 / (1.0 - bulge * (1.0 - dome))`).
   - `app/src/main/kotlin/bharadwaj/juno/music/ui/theme/backdrop/RuntimeShader.kt`:
     - Updated `setColorUniform` to `color.toColorLong()` for extended sRGB precision.
   - `app/src/main/kotlin/bharadwaj/juno/music/ui/theme/backdrop/effects/Lens.kt`:
     - Added `BackdropEffectScope.dropletMagnify(bulge: Float)` for API 33+ `RuntimeShader` dome magnification.

2. **Optical Outer Pill & Magnifying Active Droplet** (`FloatingNavigationToolbar.kt`):
   - **Outer Pill**: `drawBackdrop` over `LocalAppBackdrop.current` (`0.33f` resolution scale) with `colorControls(saturation = 1.55f)`, light `3.5.dp` blur, `lens(..., depthEffect = true, chromaticAberration = true)`, directional `HighlightStyle.Default(angle = 45f)`, `Shadow.Default`, `InnerShadow`, and low milky tint (`0.16f` Dark / `0.22f` Light) so album artwork and cards stay clearly recognizable underneath.
   - **Resting Capsule**: Sits behind the tab row with `restingFill` (`0.14f` Dark / `0.50f` Light) and fades smoothly (`alpha = 1f - pressProgress * 0.85f`) as the foreground droplet swells.
   - **Foreground Magnifying Droplet**: Composed only when `pressProgress > 0.01f` (zero idle overhead). Samples `rememberCombinedBackdrop(appBackdrop, tabsLayerBackdrop)`, swells to `~1.28x` (`DropletPressScale = 0.28f`) via `PressSpring`, and applies `dropletMagnify(0.26f * pressProgress)` + `lens(refractionHeight, refractionAmount, depthEffect = true, chromaticAberration = true)` + directional `Highlight` + `InnerShadow` + near-clear crystal interior (`0.03f` Dark / `0.08f` Light) so both live artwork and tab icons/labels magnify and bend light with restrained chromatic rim dispersion.
   - **Gesture & Spring Physics**: Unified `pointerInput` (`awaitEachGesture`) tracks press-and-hold, continuous finger-tracking horizontal drag (`VelocityTracker` stretch/squash + velocity-projected settle), boundary crossing `HapticType.LIGHT` ticks, and tap selection (`HapticType.MEDIUM`), while preserving `Role.Tab` accessibility semantics and `reducedMotion` (`snap()`) fallbacks.

3. **Proportions** (`Dimensions.kt` & `FloatingNavigationToolbar.kt`):
   - `FloatingToolbarHeight = 68.dp`, `SlimNavBarHeight = 68.dp` (paired with `MiniPlayerHeight = 72.dp`, `MiniPlayerBottomSpacing = 10.dp`, `FloatingToolbarHorizontalPadding = 18.dp`).
   - `TabVerticalPadding = 7.dp`, `TabIconSize = 23.dp`, `TabIconLabelGap = 2.dp`, `10.5.sp` label.

---

## 2. Verification Summary

- **Unit Tests**: `:app:testArm64FossDebugUnitTest`, `:app:testArm64GmsDebugUnitTest` — **PASSED**
- **Release Builds**: `:app:assembleArm64FossRelease`, `:app:assembleArm64GmsRelease` — **PASSED** (`BUILD SUCCESSFUL`)
- **Pixel 7 (`panther`, Android 17 / API 37, `bharadwaj.juno.music` `7.5.4`)**:
  - In-place `adb install -r` preserved existing app data (`firstInstallTime=2026-11-22 15:33:27`).
  - Zero `AndroidRuntime:E` or `FATAL:E` entries in `adb logcat`.
  - Visual & interaction evidence stored under `qa/liquid-glass/` (including `liquid_glass_interaction.mp4`, `hold-dark.png`, `drag-slow-dark.png`, `drag-fast-dark.png`, `home-dark.png`, `home-light.png`, `library-dark.png`, `settings-dark.png`, `search-dark.png`).
