# Live buffer and CazeTV on Hisense Fire TV, 2026-11-09

## Reproduction, on installed CINEFIRETV 10.0.2 (10002)

The user selected CazeTV on the physical Hisense (Amazon AFTHA001, Fire OS 7). Remote ADB was used only for diagnostics; no credentials, source URLs or personal settings were extracted or logged in this report.

Evidence from the app's Media3 player log (local time):
- 17:44:44: player READY with 2,497 ms of buffer ahead; decoded AVC at 1920x1080.
- 17:44:47: player BUFFERING with 260 ms of buffer ahead.
- 17:45:06: HTTP 404 playback failure for CazeTV; player restarted its source.
- 17:45:20: READY with 2,503 ms of buffer ahead.
- 17:45:23: BUFFERING with 240 ms of buffer ahead.
- 17:45:50: `ERROR_CODE_BEHIND_LIVE_WINDOW`, after the server's live playlist moved past the position being requested.

Observed total app PSS about 303,070 KiB. The trace does **not** establish a memory shortage as the cause. Increasing the nominal 75/150 second buffer ceiling cannot force the upstream live playlist to retain or deliver that much content.

## Diagnosis

Two distinct problems were observed:
1. The stream offers too little playable data for uninterrupted presentation, or its segment delivery is intermittent. Rebuffering thresholds alone cannot fix inaccessible or missing upstream segments.
2. When a live playlist advances beyond the requested segment, the player currently treats a behind-live-window exception as an ordinary failed source. Official Android Media3 guidance calls for `seekToDefaultPosition()` and `prepare()` to recover at the current valid position.

## Fix being validated in 10.0.3

- For LIVE only, recover from `ERROR_CODE_BEHIND_LIVE_WINDOW` by seeking to the current default live position and preparing the existing player, without marking the source dead or immediately switching versions.
- Bound recovery attempts to two per stream per rolling two-minute window; fall through to the existing version-selection/error policy when the limit is reached.
- Preserve current HTTP 403/404 policies, transport backoff, all providers/hidden channels/favorites and VOD paths. No unverified 1–2 minute delay is forced onto short live playlists.
- Unit tests cover exhausted budgets, recovery after cooldown, new source and monotonic clock reset.

## QA

Build/tests and physical-TV smoke results should be appended after verification. Compare logs, player states and response errors before claiming lower stall frequency. If the source continues returning 404, switch to a working provider version; the player cannot synthesize missing segments.

Sources:
- https://developer.android.com/media/media3/exoplayer/live-streaming
- https://github.com/androidx/media/blob/release/libraries/exoplayer_hls/src/main/java/androidx/media3/exoplayer/hls/HlsMediaSource.java

## Release 10.0.3 on the physical Hisense: follow-up

- Release 10.0.3 (10003) built successfully with 565 JVM tests (0 failures, 0 skipped), R8 and release lint. Signed v2 certificate SHA-256 matched 10.0.2: `fbf069e50804dcfb593d30bea13ded523edf0581f1fe3db2353f390fd58b78e3`.
- Archived signed APK: `private/current/releases/CINEFIRETV-10.0.3-signed.apk`, SHA-256 `5852A6B622A410BE3B9E6B26C58BDA784C012112CD2D0B2F0304AE4E0C1A0F18`.
- Authorized `adb install -r` returned Success; physical TV `dumpsys package` confirmed 10.0.3 / 10003, and the app launched. No uninstall, data clear or provider changes.
- Reopened the CazeTV 1080p stream through the app's search. Post-install Media3 logs: 18:03:09 READY with 2,503 ms buffered; 18:03:13 BUFFERING with 256 ms; 18:03:20 `ERROR_CODE_BEHIND_LIVE_WINDOW`; 18:03:27 READY with 2,617 ms; 18:03:31 BUFFERING with 256 ms; 18:03:39 HTTP 404; 18:03:47 READY with 2,552 ms; 18:03:51 BUFFERING with 257 ms; 18:04:03 another expired live window; 18:04:09 READY with 2,491 ms. Process was still foreground. These observations support recovery to READY; they **do not** show sustained, uninterrupted playback.
- Outcome: bounded live-window recovery works, but this source is still persistently unstable, including upstream 404. Do not raise buffer limits indiscriminately or claim that this source can sustain 1–2 minutes of delayed playback. Future investigation should compare the four CazeTV catalog entries and favor streams proven stable by long-running playback telemetry.
