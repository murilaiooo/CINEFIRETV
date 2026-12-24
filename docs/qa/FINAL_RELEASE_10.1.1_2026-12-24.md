# CINEFIRETV 10.1.1 (10101): verification, 2026-12-24

All results below come from the owner's PC and the Android 9 (API 28) television emulator `Lumora_FireTV7_API28`. **Nothing here was run on the physical television.** Playback used real content from configured sources, not sample videos.

10.1.1 is 10.1.0 plus a rewritten update download and update window. The playback, search and data results were taken on the 10.1.0 code of the same day; the rest of the app did not change after them, except for the Sports and list-window fixes listed in the changelog.

## Artifact

- Public APK: package `com.lumora`, versionCode 10101, versionName 10.1.1.
- SHA-256 `33d99ecf5c47166dd44c3b5a3967cd903b0bfa1dbdfe44d9b28acb635bc1e23d`.
- Signing certificate SHA-256 `fbf069e50804dcfb593d30bea13ded523edf0581f1fe3db2353f390fd58b78e3`, the same as 10.0.3.
- Scanned for the owner's service keys and for link lists: none found.

## Results

| Check | Result | Detail |
|---|---|---|
| Unit tests on the PC | PASS | 629 run, 0 failed, 15 skipped (they need Android; all 15 passed on the emulator) |
| Update over 10.0.3, data kept | PASS | 57 of 57 settings, 583 live entries, 20 recent channels, 21 add-on files, database present. That installation had no saved playback positions, so those were not exercised |
| Real playback, first session | PASS | Live 11 of 11, films 9 of 9, series 6 of 6; Back returned to the exact place 15 of 15 |
| Real playback, near-final build, 5 minutes | PARTIAL | Live 6 of 7, films 6 of 6, series 7 of 7; Back exact 20 of 20; focus never lost. One live channel did not open |
| Time to picture | measured | Median: live 2.0 s, films 3.7 s, series 4.6 s. 95th percentile for live: 6.5 s |
| First content after a cold start | measured | 2.5–5.4 s before, 1.5–1.6 s after (debug build, emulator) |
| Memory during the session | measured | 207–267 MB PSS (debug build, emulator, minutes only) |
| Search, filters, header, series row, player lifecycle probes | PASS | Run on the emulator during this cycle |
| Sports: scores, details window, Back | PASS | Checked on screen with a real game in play |
| Sports: watching the game | FAIL | Two real matches tried, neither channel delivered video |
| Multiview probe | FAIL | The probe stopped with "Collection contains no element"; cause not examined |
| In-app updater, published 10.1.0 found and offered | PASS | By itself about 8 s after opening, and from Settings |
| In-app updater, download in 10.1.0 | FAIL | The connection dropped mid-transfer and the system download service kept waiting with nothing on screen. Replaced in 10.1.1 |
| In-app updater, download in the 10.1.1 code | PASS | Progress on screen; the file was byte-identical to the published APK, and the app opened Android's permission screen |
| Installing that downloaded file over the older version | PASS | 61 of 61 settings, 583 live entries, 20 recent channels and 21 add-on files unchanged. Installed by command, see below |

Of 124 live channels checked directly from the PC, 72 answered. The others are refused or missing at the provider, and no app change can bring them back.

Four older probes fail for reasons outside the product: one expects the previous search dialog, one picks channels that no longer exist, one picks a title without any source, and one exercised the end-of-line movement fixed in this version and was not repeated.

## Not run

- The last step on Android's own screens: allowing CINEFIRETV to install apps, then confirming. It is a security switch that belongs to the owner.
- Long sessions and the 60-minute memory trend. The owner asked for no long test.
- 100 navigation cycles on this exact build. The earlier 100 of 100 result is from 2026-11-23 with synthetic data.
- Audio track switching and subtitle timing on real content.
- Rollback to an older version in place.
- Anything on the physical Hisense television.
