# Lumora V2 baseline: source vs installed TV

Recorded 2026-10-24. No private streaming URL, account, QR code, API token or TV IP address is included.

## Reliable source evidence

- Original local working source: I:\codex\firetv-hisense\lumora-evaluation\lumora-redesign
- Branch: personal/firetv-4k-buffer-20261022; committed HEAD a0802392a4a6d83447b8b67292691cf1bd6b0c2b.
- Current working changes on top: always-visible TV category sidebar and no hide/toggle option, adapter fixes and versionCode 5811 / versionName 5.8-personal.11.
- Locally preserved signed production artifact: Lumora-5.8-personal.10-4K-FireOS-Release.apk, stored OUTSIDE Git in lumora-production-20261021.
- Android ADB initial check showed no connected device. **The installed APK version could not be verified.** This source is best local working baseline, not a confirmed APK reconstruction.
- Import validation on 2026-10-24: Gradle debug Kotlin/Android compilation succeeded far enough to run **378 unit tests**; **362 passed and 16 failed**, all reported in `JsPluginEngineTest` with `UnsatisfiedLinkError` / cascading `NoClassDefFoundError` in its JavaScript native engine test setup. Full suite is NOT green. No claim yet whether failures are environment-specific; investigate native test runtime/JDK before release. Test reports are local only and not committed.

## Existing capabilities seen in the code

| Component | Preserved capability |
| --- | --- |
| Identity | com.lumora application ID and original branding/license |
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

## Required before altering TV installation

1. Reconnect previously authorized ADB Wi-Fi and read installed com.lumora package version without touching app data.
2. Compare package info with safely stored signed APK and this development build.
3. Capture sanitized TV focus/navigation benchmarks without storing personal provider names or credentials on GitHub.
4. Run unit tests/compile from this repository.
5. Use an authorized matching signing key and install by update only. No uninstall/clear-data.
