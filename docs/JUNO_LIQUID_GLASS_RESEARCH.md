# JUNO — Liquid Glass Navigation Research & Benchmark

**Date:** 2026-12-09  
**Target:** JUNO Android (`bharadwaj.juno.music`) Floating Bottom Navigation  
**Baseline:** Vendored `Kyant0/backdrop` `2.0.0` + `FloatingNavigationToolbar.kt` (`2c32e22`)

---

## 1. Comparison Table

| Project | Repository | Latest Version | Licence | Platform | Technology | Rendering | Interaction | Refraction | Performance | Compatibility | Recommendation |
|---|---|---|---|---|---|---|---|---|---|---|---|
| **Kyant0/AndroidLiquidGlass (Backdrop)** | https://github.com/Kyant0/AndroidLiquidGlass | `2.0.2` (2026-12-02) | Apache-2.0 | KMP / Android | Kotlin + Compose + AGSL | `drawBackdrop` offscreen `LayerBackdrop` + `RenderEffect` + AGSL | Caller-driven (`layerBlock`, `graphicsLayer`) | SDF rounded-rect edge refraction + 7-band chromatic dispersion | Scales via JUNO's vendored `backdropScale = 0.33f` | Already vendored at `2.0.0`; `2.0.2` fixes `radiusAt(centeredCoord)` & `toColorLong()` | **Adopt `2.0.2` fixes** into vendored source |
| **PrismalAGSL** | https://github.com/styropyr0/PrismalAGSL | `v1.0.8` (2026-12-08) | MIT | KMP / Android | Kotlin + Compose + AGSL | `drawPrismalGlass` + `PrismalGlassBottomTabs` dual-layer droplet | `PrismalSpringMotion`, press swelling, continuous drag, boundary haptics | `droplet_magnify.agsl` spherical dome magnification + `rect_refraction_dispersion.agsl` | Caches shaders in `PrismalShaderCache`; 2-layer compositing only when active | MIT-compatible; AGSL `droplet_magnify` & dome scaling directly adaptable | **Adapt** `droplet_magnify.agsl` & press-swelling droplet model |
| **ntvien/liquid-glass** | https://github.com/ntvien/liquid-glass | `v0.4.0` (tag), `v0.3.0` (release, 2026-10-17) | Apache-2.0 | Android | Kotlin + Compose + AGSL | `LiquidGlassScene` + `Droplet` + `LiquidTabBar` | Continuous finger tracking, velocity stretch, `Stacked`/`SelectedOnly` modes | AGSL droplet lens + chromatic aberration | Includes `benchmark/` & baseline profile | Requires `composeBom = 2026.09.00`, `kotlin = 2.4.20`, `kyantShapes = 1.2.1` | **Reject** direct dependency; **adapt** UX patterns only |
| **Vitro** | https://github.com/itshedimisawi/vitro | `v0.1.0` (2026-10-24) | Apache-2.0 | Android | Kotlin + Compose + AGSL | `GlassEffectContainer` + `GlassRenderer` + `GlassShaders` | Touch-responsive shade/highlight | AGSL refraction, color fringing, soft shadow | Scene-based offscreen pass | Requires `compose = 1.12.1`, `kotlin = 2.4.21` | **Reject** (incompatible Compose/Kotlin baseline) |
| **PrismGlass** | https://github.com/woojaeHEO/PrismGlass | `1.3.1` (2026-08-14) | `NOASSERTION` (unverified) | Android | Kotlin + Compose | `PrismGlassNavigationBar` (`68.dp`, `stretch = 1.20f`) | Drag/release + velocity stretch | Blur/highlight only (no AGSL dome/dispersion lens) | Lightweight Compose layers | Unclear licence (`NOASSERTION`) & weaker optics | **Reject** |
| **LiquidGlassAndroid** | https://github.com/saratlse/LiquidGlassAndroid | `main` (2026-06-14) | None | Android | Kotlin + Compose + `com.kyant.backdrop` | `LiquidGlassScreen` wrapping `backdrop` `vibrancy`/`blur`/`lens` | Basic `detectDragGestures` on single circle | Delegates to `Kyant0/backdrop` | Sample-only | No licence; minimal demo wrapping `backdrop` | **Reject** |
| **Liqui (React Reference)** | https://liquidglassdesign.com/blog/liquid-glass-react-components | Web library (`@liqui-design/glass`) | Open-source (web) | Web (React) | TSX + Base UI + CSS + SVG filters | Shared SVG displacement-map filter registry + `backdrop-filter` | Floating tab bar, buttons, sliders, dialogs | SVG displacement bending | Browser compositor dependent | Web-only; not Android | **Extract design principles only** |

---

## 2. Inspected Source Files & Key Findings

1. **`Kyant0/AndroidLiquidGlass` (`2.0.0` -> `2.0.2` diff)**:
   - Inspected `compare/2.0.0...2.0.2`:
     - `backdrop/src/commonMain/kotlin/com/kyant/backdrop/internal/Shaders.kt`: Fixed `radiusAt(coord, cornerRadii)` -> `radiusAt(centeredCoord, cornerRadii)` across all 4 AGSL shaders (`RoundedRectRefractionShaderString`, `RoundedRectRefractionWithDispersionShaderString`, and highlight shaders). Passing uncentered `coord` caused corner radius quadrant selection to mis-evaluate on the pill.
     - `backdrop/src/androidMain/kotlin/com/kyant/backdrop/RuntimeShader.kt`: Updated `setColorUniform` from `color.toArgb()` to `color.toColorLong()` for extended sRGB precision.
     - `backdrop/src/androidMain/kotlin/com/kyant/backdrop/internal/Paint.kt`: Switched `asFrameworkPaint()` to `nativePaint`.
   - Binary AAR `2.0.2` targets Compose `1.13.0` (`gradle/libs.versions.toml`), whereas JUNO vendors `backdrop` source directly; porting the `Shaders.kt` and `RuntimeShader.kt` fixes is zero-risk and avoids upgrading Compose/Kotlin.

2. **`styropyr0/PrismalAGSL` (`v1.0.8`, MIT)**:
   - Inspected:
     - `Prismal/src/commonMain/agsl/droplet_magnify.agsl`
     - `Prismal/src/commonMain/agsl/rect_refraction_dispersion.agsl`
     - `Prismal/src/commonMain/kotlin/com/styropyr0/prismal/components/PrismalGlassBottomTabs.kt`
   - **Critical discovery**: `Kyant0/backdrop`'s `lens()` shader only refracts the outer edge (`if (-sd >= refractionHeight) return content.eval(coord);`), leaving the lens interior at `1.0x` scale. `PrismalAGSL` adds `droplet_magnify.agsl`, a spherical dome magnification shader (`dome = sqrt(1.0 - r * r)`, `scale = 1.0 / (1.0 - bulge * (1.0 - dome))`) paired with a dual-layer `shrunkTabsBackdrop` + `appBackdrop` composite so the active/pressed/dragged droplet genuinely **magnifies and domes** the background and underlying tab labels/icons with a clear interior.

3. **`ntvien/liquid-glass` (`v0.3.0` / `v0.4.0`, Apache-2.0)**:
   - Inspected `Droplet.kt`, `LiquidTabBar.kt`, `gradle/libs.versions.toml`.
   - Confirms continuous finger-tracking + velocity stretch + boundary haptic tick UX, but targets `composeBom = 2026.09.00` + `kyantShapes = 1.2.1`.

4. **`itshedimisawi/vitro` (`v0.1.0`, Apache-2.0)** & **`woojaeHEO/PrismGlass`** & **`saratlse/LiquidGlassAndroid`**:
   - `vitro` requires Compose `1.12.1` / Kotlin `2.4.21`. `PrismGlass` lacks AGSL refraction/dispersion and has `NOASSERTION` licence. `LiquidGlassAndroid` is a minimal single-circle `backdrop` sample with no licence.

5. **Web & Figma References**:
   - **Liqui (`liquidglassdesign.com/blog/liquid-glass-react-components`)**: Demonstrates low-opacity, crisp background transmission (avoiding milky grey/white washes), optical edge displacement, and Base UI accessibility.
   - **Figma Community**:
     - `https://www.figma.com/community/file/1582669473360484386/ios-26-liquid-glass-navigation`
     - `https://www.figma.com/community/file/1515608601108987500/apple-liquid-glass-ios-26-control-center-ui-kit`
     - `https://www.figma.com/community/file/1608612207046054122/glacia-liquid-glass-mobile-design-system-free-community-edition-v1-0`
     - *Limitation*: Interactive Figma Community file inspection requires authenticated Figma session access; layer internals could not be opened directly from the CLI, so visual proportions and optics were derived from the public summaries and the user's supplied reference screenshots.

---

## 3. Selected Architecture

**Chosen Strategy:** Preserve JUNO's Kotlin + Jetpack Compose + vendored `Kyant0/backdrop` + Haze fallback architecture, and upgrade it with:
1. **`Kyant0/backdrop` `2.0.2` shader/color fixes** in `Shaders.kt` (`radiusAt(centeredCoord, cornerRadii)`) and `RuntimeShader.kt` (`toColorLong()`).
2. **MIT-licensed `droplet_magnify.agsl` spherical dome magnification** (`BackdropEffectScope.dropletMagnify(bulge)`) in `app/src/main/kotlin/bharadwaj/juno/music/ui/theme/backdrop/effects/Lens.kt` and `Shaders.kt` (with proper attribution to `styropyr0/PrismalAGSL`).
3. **Clearer Optical Outer Pill + Dual-Layer Magnifying Active Droplet** in `FloatingNavigationToolbar.kt`:
   - Reduced milky surface tint (`0.18f` Dark / `0.24f` Light) and lighter blur (`4.5.dp`) so album artwork and cards remain clearly visible through the pill.
   - Active/pressed/dragged lens samples the **live `appBackdrop` + `tabsBackdrop`** (not just a pre-blurred layer), applying `dropletMagnify(bulge)` + `lens(refractionHeight, refractionAmount, depthEffect = true, chromaticAberration = true)` + `Highlight` specular rim + `InnerShadow`, swelling smoothly to **`~1.28x`** on press-and-hold/drag with **near-clear interior** so underlying artwork and tab icons visibly magnify and bend light at the curved rim.
   - Note on physical accuracy: The SDF rounded-rect refraction, 7-band chromatic dispersion, and spherical dome magnification are real GPU AGSL shader approximations of optical refraction and total-internal-reflection rim dispersion, not a physically exact ray-traced Snell's-law simulation.
