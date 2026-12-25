# Credits & Remake Attribution

Alia (`com.alia.reader`) is a standalone visual remake of Mihon with a pitch-black AMOLED aesthetic, a floating capsule navigation dock, and a reproducible GitHub Actions APK build workflow.

## Upstream Base Application

- **Mihon** (`https://github.com/mihonapp/mihon`)
  - License: Apache License 2.0 (see [LICENSE](LICENSE))
  - Provides the core Android manga reader, extension/source APIs, trackers, database layer, backup/restore pipeline, and Material Symbols icons.
  - Core behavior, extension API contracts, backup/restore schemas, tracker OAuth redirect schemes, and image decoding/zoom/paging pipelines are preserved unchanged.

## Design & Aesthetic Inspiration

- **BitChord-local / BitChord** (`https://github.com/Yuyumi-lulu/BitChord-local`, fork of `https://github.com/TeamBitChord/BitChord`)
  - License: GNU General Public License v3.0 (GPL-3.0)
  - Scope: **visual and aesthetic inspiration only** — specifically the pitch-black AMOLED / light surface hierarchy, capsule floating bottom navigation dock proportions, subtle hairline rim styling, and reduced-resolution API-gated backdrop blur concept.
  - Implementation: **clean-room Apache License 2.0**. No GPL-3.0 Kotlin source files, no audio playback services/decoders, no BitChord Gradle build scripts, and no proprietary Apple assets (`SF Pro Display` `.otf` fonts or `SF Symbols`) were copied into this repository.

## Assets & Typography

- Typography uses Android's built-in `FontFamily.SansSerif` configured with custom weights and tracking in `AliaTypography.kt`.
- Icons reuse Mihon's existing animated navigation vector drawables and Material Symbols icon modules.

## Standalone Coexistence & Build Configuration

- Application ID: `com.alia.reader` (build-type suffixes `.dev`, `.foss`, `.debug`, `.benchmark` retained so builds install cleanly alongside upstream `app.mihon` and other forks).
- App name: `Alia`.
- Resource namespace: `eu.kanade.tachiyomi` (preserved for internal resource compatibility).
- CI builds pass `-Pinclude-telemetry=false -Penable-updater=false` so builds do not depend on upstream Mihon's `google-services.json` package IDs or prompt users to install upstream Mihon releases.
- Backup/restore (`.tachibk`) and tracker OAuth callback schemes (`mihon://`, `app.mihon://comick-auth`) remain intact for compatibility.
