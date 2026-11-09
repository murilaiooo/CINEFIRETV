# Current physical Fire TV baseline: CINEFIRETV 5821

Verified on **November 9, 2026**. This document supersedes the October 24, 2026 source-only baseline, which remains recoverable from Git history. No private playlist URL, credential, ADB address, or device secret is included.

## Installed and source state

| Item | Verified current state |
| --- | --- |
| TV | Hisense Fire TV 58U6HF; Fire OS 7 / Android 9 (API 28) |
| App | **CINEFIRETV 5.8-cinefire.10, versionCode 5821** |
| Android package | `com.lumora`, deliberately unchanged for in-place data compatibility |
| Source | GitHub `main`, containing the validated daily featured Home refresh |
| Emulator | `Lumora_FireTV7_API28` running the same signed 5821 build |
| Signing | Same personal release signing certificate as the prior installed 5820 build |
| Update method | Authorized `adb install -r`, preserving installed application data |

The actual TV package version and foreground `com.lumora.MainActivity` were inspected after installation. A fresh TV Home screenshot showed the latest Home and existing **Continue assistindo** history. The five previously installed private import playlists remained present in the app's external files directory. No uninstall, `pm clear`, signing-key change or provider reconfiguration was performed.

## Latest feature: daily Home highlights

The Home queries TMDB `/trending/movie/day`, displays seven featured films and rotates the highlight every 12 seconds. Version 5821 checks for a new local calendar date when the user revisits Home and every 15 minutes while Home stays visible. A successful daily result is saved in local preferences. Failed requests retain previous highlights and are retried no more than once per hour when appropriate. App-closed behavior does not require an OS background service.

The Android 9 emulator passed an actual simulated November 9 → November 10 → November 9 rollover with the same app PID throughout and the emulator's automatic clock restored. See [Home daily featured QA](qa/HOME_DAILY_FEATURED_REFRESH_2026-11-09.md). This was **not** a 15-minute uninterrupted overnight timer observation.

## Live TV and private data

- Earlier zLive sources and owner configuration remain present.
- The 5820 import added 217 SportsBite sources from Lista 1, 109 SportsBite sources from Lista 2, and one separate public HLS feed from Lista 2: **327 source rows**. Existing channel grouping can merge alternative source rows with an existing card.
- This is an import count, not a promise that each stream currently plays. Upstream availability and stream identity require individual checks. See [verified Live import audit](qa/VERIFIED_LIVE_IMPORT_2026-11-08.md).
- Movie/series data, existing providers, sources, hidden-channel decisions, favorites and watch progress were preserved by the update in place. Internal Fire OS app data cannot be copied out via `run-as` because the production APK is not debuggable; the accessible external app files were independently backed up.

## Current local artifacts and rollback

All paths below are local and Git-ignored, under `I:\codex\CINEFIRETV\private\`.

- **Current signed release:** `current/releases/CINEFIRETV-5821-signed.apk` (13,363,802 bytes).
- Release SHA-256: `73A1C8A856AF743A17BC9D917ACBC3A0DE3640CC533CCBDE8444EFF68D7AD842`.
- **Current TV external files:** `current/tv-external-files-5821/files/` (12 files, ~3.5 MB).
- **Private channel name listing:** `current/catalog/CINEFIRETV-327-fontes.txt` and `.csv`.
- **Emulator/TV QA evidence:** `current/qa/`, including the simulated rollover result and TV Home screenshot.
- **Rollback APK 5820 and pre-upgrade external files:** `recovery/CINEFIRETV-5820-rollback.apk` and `recovery/tv-5820-external-backup/`.
- **Only retained legacy full PC export:** `recovery/CINEFIRETV_FULL_PC_BACKUP_2026-11-07.zip`. Treat it as a historical recovery source, not the installed release.
- **Original user-supplied lists:** `owner-inputs/` and validated private playlists and audit scripts in `imports/20261108/`.
- **Protected credentials/tools:** `signing/`, root `keystore.properties`, `local.properties`, and `build-toolchain/`.

The last installation was a **forward update**. Android normally prevents installing a lower versionCode directly. A real rollback should use a new APK with a higher versionCode built from the known-good old code and signed with the matching certificate, without uninstalling the app or clearing user data.

## Build and upgrade rules

Use `tools/build-verified-release-win.cmd` for a local Windows signed build and JVM unit tests. Its successful configuration on this machine uses JDK 17, ParallelGC, a 3 GB Gradle heap, Kotlin in-process and one Gradle worker. A prior build configuration crashed natively, so retain the current toolchain and its documented workaround.

Before any further TV update, verify versionCode and signing identity, retain the latest external-file backup and provide explicit user authorization for the physical installation. Avoid copying private playlists, provider credentials or personalized TV captures into GitHub.

Historical source and October/early November installation records remain available via Git history, `HISTORICAL_RELEASES.md` and the dated QA documents; they must not be confused with this verified current baseline.
