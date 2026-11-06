# Safe operations, builds, backup and rollback

This runbook records a conservative process for the authorized Windows computer and Hisense 58U6HF Fire TV. It does not contain a live ADB IP, signing secret or private user configuration. Always confirm the real on-device state and user's explicit requested action before installing/changing anything.

## Current Windows workspace (2026-11-06)

- Only checkout: `I:\codex\CINEFIRETV`. Open this directory in Android Studio. GitHub `main` now contains the `codex/vod-navigation-reliability-20261105` changes used for the verified private TV release. The app on the TV was not reinstalled as part of source integration.
- Private files: `I:\codex\CINEFIRETV\private\` (Git-ignored). `signing/` contains the original key, `audit/2026-11-06-tv-release/` contains current TV backups and a rollback APK, `CINEFIRETV-current-TV-release-5813.apk` is the verified signed APK, and `legacy-wip-20261106/` preserves uncommitted changes recovered from the retired checkout.
- Working release builds require the bundled Microsoft OpenJDK 17 at `private\audit\2026-11-06-tv-release\build-toolchain\microsoft-jdk17\jdk-17.0.21.0.2+1`. Configure `JAVA_HOME` to this full directory and prepend `$env:JAVA_HOME\bin` to `PATH` in PowerShell before running `gradlew.bat`; JDK 21 suffered native JVM crashes on this PC.
- Never upload or commit `private/`. The old checkout was sent to the Windows Recycle Bin only after its uncommitted files were copied to `private/legacy-wip-20261106/`. Five clean linked worktrees were removed after Git remote and commit checks.
- Historical emulator QA evidence (1,069 files / 1.16 GB) was packed into integrity-tested `private/historic-emulator-QA-20261106.7z` (435 MB) and its obsolete uncompressed copy removed. To inspect old evidence paths in dated reports, extract that archive into `private/`. The new `private/debug-history/emulator-lab/` is a clean output directory for future tests.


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
