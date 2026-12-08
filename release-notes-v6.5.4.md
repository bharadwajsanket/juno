# JUNO v6.5.4 — Playback Recovery & Release Stabilization

> **Release date:** October 2026  
> **Type:** Stable Production Release  
> **Builds:** Universal GMS · Universal FOSS  
> **Package ID:** `bharadwaj.juno.music`  
> **Version:** 6.5.4 (654)  

---

## Highlights

JUNO v6.5.4 delivers critical audio playback recovery and media playback stability across both GMS and FOSS editions:

- **YouTube Playback Recovery:** Full recovery of audio stream sourcing and playback resolution, resolving previous `403 Forbidden` and `UNPLAYABLE` errors on remote YouTube streams.
- **Media Notification Stabilization:** Fixed the duplicate media notification bug where Play/Pause interactions spawned duplicate notification cards in the shade. Single, stable notification that updates smoothly in-place with album art and playback controls.
- **Screen Casting Preservation:** Complete Google Cast integration preserved in GMS builds (`CastConnectionHandler`), allowing audio streaming to Chromecast, Android TV, and smart speakers.
- **F-Droid / FOSS Compliance:** Clean separation maintained between GMS and FOSS flavors with zero proprietary Google Play dependencies in FOSS artifacts.
- **GitHub OTA Updates:** Seamless in-place updates preserved through GitHub Releases OTA mechanism.

---

## Artifacts

- **Production GMS Release APK:** `app-universal-gms-release.apk` (Package: `bharadwaj.juno.music`)
- **Production FOSS Release APK:** `app-universal-foss-release.apk` (Package: `bharadwaj.juno.music`)
- **Production GMS AAB Bundle:** `app-universal-gms-release.aab`
