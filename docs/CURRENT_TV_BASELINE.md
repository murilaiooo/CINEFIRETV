# CINEFIRETV V2 baseline: source vs installed TV

Recorded 2026-10-24. No private streaming URL, account, QR code, API token or TV IP address is included.

## Reliable source evidence

- Original local working source: I:\codex\firetv-hisense\cinefiretv-evaluation\cinefiretv-redesign
- Branch: personal/firetv-4k-buffer-20261022; committed HEAD a0802392a4a6d83447b8b67292691cf1bd6b0c2b.
- Current working changes on top: always-visible TV category sidebar and no hide/toggle option, adapter fixes and versionCode 5811 / versionName 5.8-personal.11.
- Locally preserved signed production artifact: CINEFIRETV-5.8-personal.10-4K-FireOS-Release.apk, stored OUTSIDE Git in cinefiretv-production-20261021.
- An earlier October 22 report documented successful installation of personal.10 with matching signature and versionCode 5810. In this repository import session (October 24), ADB initially showed no connected device. **The latest installed state cannot be reverified from this session**; personal.11 code is not confirmed installed. The source is a local working baseline, not a byte-for-byte TV APK reconstruction.
- Import validation on 2026-10-24: Gradle :app:assembleDebug **PASSED**. JVM unit suite: **378 tests, 16 failures** (13 JsPluginEngineTest, 1 HostExceptionPropagationTest, 1 LocalFilesTest, 1 M3uLocalFileTest). Native QuickJS loader showed UnsatisfiedLinkError and cascading NoClassDefFoundError; file-test issues need separate triage. Full suite is NOT green and cause is not yet fully established. See VALIDATION_2026-10-24.md and OPEN_ENGINEERING_ISSUES.md.

## Existing capabilities seen in the code

| Component | Preserved capability |
| --- | --- |
| Identity | com.cinefiretv application ID and original branding/license |
| Catalog | Multiple channels, Movies, Series, watch history and personal shelves |
| Providers | IPTV sources, media servers, SMB/WebDAV, JS plugins, Stremio add-ons |
| Live | Channel categories, EPG, favorites, reminders, Catch Up and supported recordings |
| Player | Media3 playback, quality/audio, source fallback, 4K FireOS tuning |
| Subtitles | PT-BR preference, yellow/black outline, embedded/external search, track, size and external timing |
| Other | Sports, Discover/TMDB, Multiview and other existing settings |

## Not implemented yet

- New detailed CineJoy-inspired Home/Settings/Search/Details interface.
- Rich font/color/position subtitle editor from the design specification.
- Verification of 3 or 4 simultaneous high-bitrate streams on this Fire TV.

## Additional evidence and constraints

See PROJECT_KNOWLEDGE_INDEX.md for the full curated record, PROJECT_DECISIONS.md for mandatory user choices, HISTORICAL_RELEASES.md for dated past changes, FEATURE_AND_CODE_MAP.md for code owners, and PLAYBACK_AND_DEVICE_FINDINGS.md for 4K/network tests. **Torrent playback must remain disabled**, including indirect plugin/debrid routes, even though stale references are present in source. Current app data, source lists and signing material are excluded from Git.

## Required before altering TV installation

1. Reconnect previously authorized ADB Wi-Fi and read installed com.cinefiretv package version without touching app data.
2. Compare package info with safely stored signed APK and this development build.
3. Capture sanitized TV focus/navigation benchmarks without storing personal provider names or credentials on GitHub.
4. Run unit tests/compile from this repository.
5. Use an authorized matching signing key and install by update only. No uninstall/clear-data.
