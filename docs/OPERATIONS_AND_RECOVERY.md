# Safe operations, builds, backup and rollback

This runbook records a conservative process for the authorized Windows computer and Hisense 58U6HF Fire TV. It does not contain a live ADB IP, signing secret or private user configuration. Always confirm the real on-device state and user's explicit requested action before installing/changing anything.

> The latest release is 10.1.3. The television runs 10.1.2 and is offered newer versions by the in-app updater. See [current baseline](CURRENT_TV_BASELINE.md). The section below is the November 9 record, kept for recovery.

## Recorded Windows workspace and TV state (2026-11-09)

- **Single project:** `I:\codex\CINEFIRETV`, on GitHub `main`. The source, tests, latest screenshots and signed release 5821 match the current documented state. Unmerged external development branches must be reviewed independently; do not build releases from them by accident.
- **Physical Hisense TV:** CINEFIRETV **5.8-cinefire.10 (versionCode 5821)**, package `com.lumora`, installed by a same-signature in-place ADB update on November 9, 2026. Foreground Home and previous Continue Watching content were observed after the update. The private Live source playlists remained present. See [current installed baseline](CURRENT_TV_BASELINE.md).
- **Current signed APK:** `private/current/releases/CINEFIRETV-5821-signed.apk`, SHA-256 `73A1C8A856AF743A17BC9D917ACBC3A0DE3640CC533CCBDE8444EFF68D7AD842`. The build-generated APK at `app/build/outputs/apk/release/app-release.apk` is derived output, not a separate version. Version numbers must be checked in APK metadata, not inferred from filenames.
- **Current TV backup:** `private/current/tv-external-files-5821/files/` (12 accessible external files, captured after installation). `private/current/qa/` holds the November 9 emulator and TV validation evidence; `private/current/catalog/` holds the import-name listing.
- **Recovery only:** `private/recovery/CINEFIRETV-5820-rollback.apk` and `private/recovery/tv-5820-external-backup/` reflect the immediately previous TV installation. The November 7 full PC export is retained at `private/recovery/CINEFIRETV_FULL_PC_BACKUP_2026-11-07.zip` because it can contain older private data absent from an external-files-only copy. No rollback should uninstall/clear app data; Android downgrades ordinarily need a forward versionCode build from older code.
- **Original sensitive sources:** `private/owner-inputs/` holds original supplied channel lists. `private/imports/20261108/` retains normalized M3Us, source-probe records and import scripts; the live TV has the corresponding playlists under its app external files. Never commit any of this material or provider credentials.
- **Signing & build tools:** retain root `keystore.properties` and `local.properties`, `private/signing/`, and `private/build-toolchain/`. The proven local signed-build command is **`tools/build-verified-release-win.cmd`** (Microsoft JDK 17, ParallelGC, 3 GB heap, two active processor threads, one worker and in-process Kotlin). It completed unit tests, R8, lint and release packaging for 5821. Old Java configurations crashed with Windows JVM access violations; the current command is a working build workaround, not a hardware diagnosis.
- **Local cleanup November 9:** legacy APKs from versions 5813 through 5819, redundant 5820 candidate artifacts, obsolete emulator tar snapshots, stale QA screenshots/logs and a Java heap dump were removed after preserving the latest build, current user-data snapshot, rollback and original lists. Public Git-tracked historical design/QA markdown remains as engineering context; see `private/current/CLEANUP_MANIFEST_20261109.json` for the private audit.
- **Deployment boundary:** editing/building `main` never changes the physical TV automatically. Only perform another TV installation following a user-authorized request and package/signature/data verification. Do not assume all imported streams are playable merely because their source rows exist.

## Source and signing separation

- Repository contains Kotlin code, Android resources, tests, design specs and documentation. The private release key, certificate credentials, local.properties, app-data ZIP/TAR archives, Android-private DB and user's playlists are intentionally excluded by Git.
- A debug APK builds and installs only as a separate test when permitted; it generally CANNOT update the user's separately signed production Lumora. Do not uninstall production to make a debug APK install.
- Source app identity is com.lumora. Ensure compatible versionCode increases and signing certificate matches the currently installed one before any release update.
- Preserve source/noncommercial license, original notices and third-party credits.

## Safe pre-change procedure

1. Record git branch, commit and uncommitted changes. Make a new feature branch for one concern (visual, captions, player, provider, etc.).
2. Confirm exact installed package versionCode/versionName and certificate hash from read-only inspection. **Do not infer from saved APK filename**.
3. Obtain/preserve private app export and previously working signed APK outside repository; verify checksums privately. An export may NOT contain Android-internal app data, licenses, secure tokens or addons.
4. Test rollback feasibility without removing app data. If signature mismatch or older versionCode blocks install, prepare a correctly signed **higher versionCode** build using previous working code and install as an update.
5. Capture sanitized baseline screenshots and D-pad focus path; avoid sharing EPG URLs, playlist names or account QR images publicly.
6. Use current TV state and personal feature priorities to plan a minimal reversible edit.
7. Run build/tests and compare outcomes, separating pre-existing failures from new regressions.

## Commands on authorized Windows machine (examples, no personal device address)

- Show project state: git status --short, git log -5 --oneline.
- Compile/debug: gradlew.bat --offline :app:assembleDebug --console=plain --no-daemon.
- Unit tests: gradlew.bat --offline :app:testDebugUnitTest --console=plain --no-daemon.
- Device discovery: adb devices -l. ADB over Wi-Fi requires explicit device address, authorization and network reachability; do not write address into Git docs.
- Read package: adb shell dumpsys package com.lumora. Extract only necessary version/signature fields and redact device/user identifiers in issue posts.
- Install authorized signed update, ONLY after verifying package/cert/version: adb install -r PATH_TO_AUTHORIZED_SIGNED_APK.
- Do not use adb uninstall com.lumora, pm clear com.lumora, or scripts that automatically reset/suppress OS components.
- No adb root, system-app removal, OEM HOME override or VPN/firewall changes as part of Lumora redesign.
- Store logs and screenshots privately; remove URLs, auth headers, source IDs, app-data paths, on-screen pairing codes and potentially identifying account/profile names before committing.

## Historical launcher interaction

The separate user-owned dumbtv custom launcher supplies HOME behavior and HDMI navigation. A dated status report recorded successful physical remote HOME return from Amazon Home, HDMI1 and other apps on Hisense 58U6HF. It is NOT a Lumora module. Avoid taking over the physical HOME key in Lumora. Do not copy dumbtv system grant/special READ_LOGS logic, accessibility service settings or related scripts into this app; they belong in their own project and backups.

## Network boundaries

Router previously tested with WAX202 OpenWrt and VPN via WireGuard/Cloudflare WARP, then configuration changed during experiments. The Lumora repo contains no network tunnel, router commands, Wi-Fi password, kill-switch policy or VPN client credentials. Stream failures must be investigated without silently changing WAN routing or claiming the ISP cannot inspect traffic. Keep network benchmarking separate from code commits.

## App rollback decision tree

- Visual-only regression, app still opens: revert the code in new branch, build a higher versionCode signed with same authorized key, update in place.
- App start crash: collect sanitized logcat, correct startup path, signed in-place forward update; preserve data.
- Provider/lists disappeared after update: stop editing, check whether DB persisted; inspect private export only with user authorization; DO NOT reinstall/clear/reimport blindly.
- Playback regression: compare codec, buffer policy, source version, seek handling and Media3 logs against known working commit a080239.
- Launcher or HDMI failure: isolate from Lumora app first; system launcher has independent rollback documentation OUTSIDE this repository.
- Missing signing key: do not claim seamless app update is possible. Retrieve only via secure authorized local backup, never upload to repository.

## Acceptance checklist before saying "ready"

- Source builds, tests reported accurately (including the Windows QuickJS native-library issue).
- No keys/private backups/playlist data appear in git diff --cached or tracked objects.
- Navigational D-pad edge behavior verified physically for all changed screens.
- Library, favorites, EPG, subtitles, provider auth, 4K and MultiView regression evaluated as applicable.
- Resulting APK signing matches installed app and preserves state through an in-place update.
- A sanitized user-approved screenshot plus rollback path exists.
