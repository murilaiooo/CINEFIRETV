# Lumora V2

Private, noncommercial TV-first development of Lumora. This repository imports a locally customized version of [Lumora](https://github.com/LumoraPlayer/Lumora), preserves its app identity and original license, and documents a cinematic TV interface redesign.

**Status (2026-10-24):** Existing Android source and user-specific code improvements are imported. The new CineJoy-inspired UI is fully specified, **not yet implemented**. The exact version installed on the Fire TV was not confirmed by ADB when preparing the import. No personal provider lists, device app data, backups or signing keys are committed.

## Documentation

**Start with the [project knowledge index](docs/PROJECT_KNOWLEDGE_INDEX.md)**. It distinguishes actual source behavior, dated experiments, user requirements and visual proposals.

| Document | What it contains |
| --- | --- |
| [Knowledge index](docs/PROJECT_KNOWLEDGE_INDEX.md) | All engineering context and evidence hierarchy |
| [Product decisions](docs/PROJECT_DECISIONS.md) | Nonnegotiable requirements, existing vs proposed features |
| [Release history](docs/HISTORICAL_RELEASES.md) | Historical personal APK changes and migrations |
| [Feature and code map](docs/FEATURE_AND_CODE_MAP.md) | Existing modules, implementation owners, torrent restriction |
| [Playback and device findings](docs/PLAYBACK_AND_DEVICE_FINDINGS.md) | Real 4K, decoder, router, VPN and multiview test findings |
| [Operations and recovery](docs/OPERATIONS_AND_RECOVERY.md) | Safe upgrades, signing separation and rollback |
| [Open engineering issues](docs/OPEN_ENGINEERING_ISSUES.md) | P0/P1 focus, native tests, EPG, subtitles and code audits |
| [Design master specification](docs/LUMORA_CINEJOY_TV_REDESIGN_MASTER_SPEC.md) | 29-section TV UI/UX blueprint, geometry, subtitles and D-pad |
| [Development roadmap](docs/DEVELOPMENT_ROADMAP.md) | Implementation phases, priority and acceptance gates |
| [Current TV baseline](docs/CURRENT_TV_BASELINE.md) | Verified source features and installed-device caveats |
| [Validation report](docs/VALIDATION_2026-10-24.md) | Debug APK builds; 16/378 JVM tests failed |
| [CI and release safety](docs/CI_AND_RELEASE_POLICY.md) | Validation-only actions; upstream auto-release disabled |
| [Security and provenance](docs/SECURITY_AND_PROVENANCE.md) | License, attribution and privacy requirements |
| [Original project README](docs/UPSTREAM_README.md) | Original Lumora documentation |
| [Historic design audit](docs/design-review-2026-10.md) | Existing navigation/focus issues |

## Imported current baseline

- Lumora 5.8 personal native Kotlin/Android source, including Nightfall visual changes, player controls, content catalogs, EPG and provider handling.
- Fire OS 7 4K buffering tune from local commit a080239, preserved without changing playback mechanics.
- The current local personal.11 code edits removing the hide-categories feature, keeping categories visible on TV and fixing Unicode glyph corruption in a modified adapter.
- Film/Series details, subtitles, existing PT-BR default behavior, plugin integrations, Sports, Catch Up, Multiview, multiple providers, Jellyfin/Silo/Plex and supported shares.
- Existing user playlists and configured credentials remain **on the TV/outside the repository**.

The local Android project previously had release version 5.8-personal.10 on a saved signed APK. The pending copied working tree has development version 5.8-personal.11 (versionCode 5811). The installed TV package has not yet been verified as identical to this source.

## Development rules

1. Preserve original authorship, license, package ID/signing/data compatibility and copyright. The owner permits a future CINEFIRETV user-facing name and original artwork, subject to a separate reviewed identity migration; no name/package change is part of this audit.
2. The new design must be an original Android-native UI. Do not embed CineJoy code/scripts/site graphics.
3. Every visible action works with a physical D-pad remote, including focus restoration.
4. Live TV channel categories must always remain visible. Other browse pages may use full-width cinematic shelves.
5. Do not add unsupported social features (e.g. Watch Party), account login, ad settings, Febbox or fictitious provider options.
6. Previously requested subtitle appearance enhancements are separately scoped in the master specification.
7. Do not commit signing keys, provider credentials, backups, local paths/network configuration or installed app data.
8. Build, test, benchmark on physical Fire TV and obtain visual approval before final release.

## Build

Use Android Studio or, from this repository on Windows, run:

    gradlew.bat :app:assembleDebug
    gradlew.bat :app:testDebugUnitTest

Release signing is intentionally not provided in Git. A debug-signed APK cannot update the existing personally signed release without an authorized matching signature. Do not uninstall or clear the installed app. The imported upstream automatic release/mirroring workflow has been disabled for this independent repository; GitHub CI validates only and does not publish APKs.

## Origin and licensing

Upstream: https://github.com/LumoraPlayer/Lumora

License: [PolyForm Noncommercial 1.0.0](LICENSE), noncommercial use only.

This GitHub repository was independently created by its owner, not through the GitHub Fork button. It is a **source-based derivative** with explicit attribution; GitHub might not label it a native fork. This import intentionally does not transplant all upstream Git history. Preserved prior personal commits remain in the original local development folder.
