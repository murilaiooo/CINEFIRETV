# Physical Fire TV release deployment — 2026-11-06

## Build and provenance

- Source branch: `codex/vod-navigation-reliability-20261105`
- Source commit: `163775a74036`
- Device: Amazon Fire OS 7 / Android 9 (API 28)
- Android package: `com.lumora`, versionName `5.8-cinefire.2`, versionCode `5813`
- Local-only build: `app:assembleRelease --offline`, using Microsoft Build of OpenJDK 17.0.21 on the user's Windows PC. `BUILD SUCCESSFUL` after JDK 21 JVM crashes; no GitHub Actions build/test.
- Signed APK SHA-256: `d4393b6a15b23166970799c584479a3e5279db8e41538bea699917aa16ddc2e5`
- Signing certificate SHA-256: `fbf069e50804dcfb593d30bea13ded523edf0581f1fe3db2353f390fd58b78e3`, identical to the prior TV release.
- Verified package metadata, APK signature, and presence of `hidden_live_streams_v1` in the release DEX.

## Non-destructive TV deployment

- Backed up the TV's existing app data and retained a copy of its original signed release APK in the local private audit directory.
- Installed the new APK **in place** with ADB `install -r --no-streaming`; Android confirmed `Success`. No uninstall, app-data clear, or factory reset.
- Restored a checksum-validated backup containing the TV's original providers/settings plus the missing provider and existing hidden-channel set recovered from the emulator. The app reported `providersImported=9`, `epgSourcesImported=15`, `settingsImported=51`, `conflicts=0`, `errorMessage=null`.
- Exported the TV backup again after import. Verified **9 IPTV providers**, **2,374 hidden live-channel keys**, **20 plugin/add-on user files**, **15 EPG sources**, and **2 favorite series**. Sensitive backup files, provider URLs, and credentials remain outside Git.
- Confirmed the new release filters hidden live IDs using `LiveChannelHideStore` in catalog composition.

## Physical TV smoke test

- Confirmed CINEFIRETV launches, remains foreground/responsive, and displays real Live TV category content.
- Used the D-pad to open Movies, Series, and Home, confirming actual provider-backed catalog rows and Continue Watching items render.
- No fatal Android exception observed in the sampled log after those navigation steps.
- Screenshots and before/after backups are retained privately under `I:\codex\CINEFIRETV\private\audit\2026-11-06-tv-release`.

## Known limits / follow-up

- This was a deployment and navigation **smoke test**, not a full 45–60-minute playback stress certification on the physical TV.
- Existing P0 Android 9 emulator native ART/GC crash investigation remains open in issue #30; the physical-TV smoke test did not reproduce it.
- Some episode metadata displays repeated season/episode suffixes. Review separately; do not conflate it with the successful backup import.
- Deployment originally used the QA branch; that source was subsequently integrated into `main` at `74ca3b1` by explicit user request. The outstanding native-crash and full-QA gates remain open, and the TV was not reinstalled as part of the Git integration.

## 2026-11-06: Live telemetry visibility correction

- Root cause: the live buffer/network speed TextView was independently made visible when a stream started, outside the player-controls overlay lifecycle. Consequently the meter remained on fullscreen video after the controls auto-hid.
- Fix: `LiveTelemetryUiPolicy` makes the meter visible only when playback is visible, the selected item is live, and player controls are visible. Player controls show/hide and related transitions now synchronize meter visibility; collection of throughput/buffer samples continues while hidden.
- Local validation: test-first reproduction and fix; 4 new policy tests passed, 24 targeted player tests passed. Complete debug unit suite reported 500 tests with 14 existing QuickJS native wrapper failures in the Windows test environment, unrelated to this change. Release APK built successfully on the user's PC with Microsoft OpenJDK 17.
- Physical TV: exported and verified pre-update backup (9 IPTV providers, 2,374 hidden live IDs, 20 plugin files, 15 EPG sources), retained previous release APK for rollback, and updated release in place via ADB `install -r --no-streaming` (`Success`). App reopened successfully. User confirmed the corrected player behavior on TV.
- Corrected APK SHA-256: `112216f2fb6df402fc457a1bae960ecf267e11144b7362c0be5548f5ef06624b`. No credentials or user content included in Git.
