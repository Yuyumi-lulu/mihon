# Credits & Remake Attribution

Alia (`com.alia.reader`) is a standalone visual remake of Mihon with a pitch-black AMOLED aesthetic, Liquid Glass and progressive blur surfaces, a floating capsule navigation dock with a stacked Continue Reading mini-pill, user-selectable high refresh rate support, and a reproducible GitHub Actions APK build workflow.

## Upstream Base Application

- **Mihon** (`https://github.com/mihonapp/mihon`)
  - License: Apache License 2.0 (see [LICENSE](LICENSE))
  - Provides the core Android manga reader, extension/source APIs, trackers, database layer, backup/restore pipeline, and Material Symbols icons.
  - Core behavior, extension API contracts, backup/restore schemas, tracker OAuth redirect schemes, and image decoding/zoom/paging pipelines are preserved unchanged.

## Design & Aesthetic Inspiration

- **BitChord-local / BitChord** (`https://github.com/Yuyumi-lulu/BitChord-local`, fork of `https://github.com/TeamBitChord/BitChord`)
  - License: GNU General Public License v3.0 (GPL-3.0)
  - Scope: **visual and aesthetic inspiration only**:

| Area | Aesthetic Concept | Alia Clean-Room Implementation |
| --- | --- | --- |
| Surface hierarchy | Pitch-black AMOLED / light surface contrast and hairline rims | `AliaColorScheme`, `BaseColorScheme`, `AliaGlassTokens` |
| Liquid Glass & vibrancy | Downscaled blurred backdrop, saturation boost, directional top highlight | Zero-dependency Compose `GraphicsLayer` + API 31+ `RenderEffect` (`LiquidGlassBackdrop.kt`) + vendored Apache-2.0 `Kyant0/AndroidLiquidGlass` (`AliaLiquidGlass.kt`) |
| Progressive edge blur | Pure variable-radius bottom blur below the Continue Reading pill | Two-pass separable 11-tap AGSL Gaussian blur (API 33+), stepped blur bands (API 31–32), and 16-stop `smootherStep` gradient fallback (`LiquidGlassBackdrop.kt`) |
| Glass overlays | Frosted translucent HUD bars, bottom sheets, dialogs, and popup menus | `ReaderAppBars`, `ChapterNavigator`, `AdaptiveSheet`, `AlertDialog`, `DropdownMenu` with API 31+ cross-window blur where supported |
| Floating dock & mini-pill | Capsule bottom navigation with a slim stacked mini-pill directly above it | `FloatingBottomNavBar` (with lifted refractive selection pill on API 33+) + `ContinueReadingPill` backed by Mihon's `GetHistory` / `GetNextChapters` interactors |
| High refresh rate | User-selectable panel refresh rate option | `DisplayRefreshRate` + resolution-safe `WindowManager.LayoutParams.preferredDisplayModeId` controller |

  - Implementation: **Apache License 2.0**. No GPL-3.0 Kotlin source files, no third-party blur AARs (`haze` / `backdrop`), no `SnapshotBackdrop.kt`, no audio playback services/decoders, no BitChord Gradle build scripts, and no proprietary Apple assets (`SF Pro Display` `.otf` fonts or `SF Symbols`) were copied into this repository.

## Vendored Apache-2.0 Libraries

- **Kyant0/AndroidLiquidGlass** (`https://github.com/Kyant0/AndroidLiquidGlass`)
  - License: Apache License 2.0 (Copyright 2025 Kyant0)
  - Vendored under `presentation-core/src/main/java/tachiyomi/presentation/core/components/backdrop/` (common + Android sources merged, package renamed, external `com.kyant.shapes` and `@Language("AGSL")` annotations removed, and `backdropScale` added for reduced-resolution rendering).
  - Powers real AGSL lens refraction, chromatic aberration, specular rim highlights, contact shadows, and the lifted refractive tab-selection pill in `FloatingBottomNavBar` and `ContinueReadingPill`.

## Assets & Typography

- Typography uses Android's built-in `FontFamily.SansSerif` configured with custom weights and tracking in `AliaTypography.kt`.
- Icons reuse Mihon's existing animated navigation vector drawables and Material Symbols icon modules.

## Standalone Coexistence & Build Configuration

- Application ID: `com.alia.reader` (build-type suffixes `.dev`, `.foss`, `.debug`, `.benchmark` retained so builds install cleanly alongside upstream `app.mihon` and other forks).
- App name: `Alia`.
- Resource namespace: `eu.kanade.tachiyomi` (preserved for internal resource compatibility).
- CI builds pass `-Pinclude-telemetry=false -Penable-updater=false` so builds do not depend on upstream Mihon's `google-services.json` package IDs or prompt users to install upstream Mihon releases.
- Backup/restore (`.tachibk`) and tracker OAuth callback schemes (`mihon://`, `app.mihon://comick-auth`) remain intact for compatibility.
