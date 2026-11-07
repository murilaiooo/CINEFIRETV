# CINEFIRETV | Massive series QA in the actual Android TV emulator

**Date:** 2026-11-07. **Device:** emulator-5554 (Android TV 9 / API 28). **Scope:** series only. No real TV or live channel testing.

## Results

- **PASS:** 24 series, 72 seasons opened through the actual native episode detail UI, 944 episode cards inspected, and 576 D-pad commands in a 95-second continuous session.
- **943 of 944** checked episode cards had an exact Cinejoy mapping. Monk S1E2 had no source in the original supplied file, and was correctly left without a manufactured URL.
- **Zero cross-series/season/episode mismatches** detected in the inspected season lists. Each card was checked against its show TMDB ID, season, number, media type and episode ID; mapped HLS identity was also checked.
- **PASS 3/3 direct resolver playback with Media3:** The Mentalist S2E1, The 100 S7E1 and Sherlock S4E2. Each had the correct show/season/episode and URL, with actual player time advancing 1.5 seconds or more.
- **PASS 3/3 actual episode-row click to playback:** The Mentalist S2E1, The 100 S7E1 and Breaking Bad S3E5. The user-facing episode row was clicked, the unified resolver chose Cinejoy, and the real Media3 player rendered and advanced video while preserving episode identity.
- The earlier playback test falsely treated a cached green as fresh proof. The test was corrected to require a live player, READY state, isPlaying, exact episode metadata and elapsed playback. Repeated tests passed.
- No user provider, plugin, watched-state toggle, TV device, hidden channels or production main branch was modified.

## Full sample by series

| # | Series | TMDB | Seasons in catalog | Seasons tested | Episode cards checked | Matched Cinejoy |
|---:|---|---:|---:|---:|---:|---:|
| 1 | The Mentalist | 5920 | 7 | 3 | 60 | 60 |
| 2 | Monk | 1695 | 8 | 3 | 44 | 43 |
| 3 | The Last Kingdom | 63333 | 5 | 3 | 28 | 28 |
| 4 | The 100 | 48866 | 7 | 3 | 42 | 42 |
| 5 | The Flash | 60735 | 9 | 3 | 58 | 58 |
| 6 | Sherlock | 19885 | 4 | 3 | 9 | 9 |
| 7 | The Office | 2316 | 9 | 3 | 55 | 55 |
| 8 | Vikings | 44217 | 6 | 3 | 49 | 49 |
| 9 | House | 1408 | 8 | 3 | 68 | 68 |
| 10 | You | 78191 | 5 | 3 | 30 | 30 |
| 11 | True Detective | 46648 | 4 | 3 | 22 | 22 |
| 12 | Person of Interest | 1411 | 5 | 3 | 59 | 59 |
| 13 | Reacher | 108978 | 4 | 3 | 24 | 24 |
| 14 | Game of Thrones | 1399 | 8 | 3 | 26 | 26 |
| 15 | Breaking Bad | 1396 | 5 | 3 | 36 | 36 |
| 16 | Dexter | 1405 | 8 | 3 | 36 | 36 |
| 17 | The Walking Dead | 1402 | 11 | 3 | 46 | 46 |
| 18 | Better Call Saul | 60059 | 6 | 3 | 33 | 33 |
| 19 | Stranger Things | 66732 | 5 | 3 | 24 | 24 |
| 20 | The Crown | 65494 | 6 | 3 | 30 | 30 |
| 21 | Lost | 4607 | 6 | 3 | 54 | 54 |
| 22 | The Sopranos | 1398 | 6 | 3 | 47 | 47 |
| 23 | Suits | 37680 | 9 | 3 | 38 | 38 |
| 24 | House of the Dragon | 94997 | 3 | 3 | 26 | 26 |

## Actual emulator screenshots

### The Mentalist

![The Mentalist actual emulator screenshot](series-mass-20261107/series-mass-qa/01-The-Mentalist.png)

### The Flash

![The Flash actual emulator screenshot](series-mass-20261107/series-mass-qa/05-The-Flash.png)

### House

![House actual emulator screenshot](series-mass-20261107/series-mass-qa/09-House.png)

### Reacher

![Reacher actual emulator screenshot](series-mass-20261107/series-mass-qa/13-Reacher.png)

### The Walking Dead

![The Walking Dead actual emulator screenshot](series-mass-20261107/series-mass-qa/17-The-Walking-Dead.png)

### Lost

![Lost actual emulator screenshot](series-mass-20261107/series-mass-qa/21-Lost.png)

### House of the Dragon

![House of the Dragon actual emulator screenshot](series-mass-20261107/series-mass-qa/24-House-of-the-Dragon.png)

## Limitations and next steps

- The full source file contains 10,213 indexed regular-season HLS URLs, but this mass test did not decode all of them. The 944 episode-card checks are metadata+mapping checks; six episode-playback validations were completed, including three via the actual episode row.
- A green availability dot proves recent media evidence, not that every minute, audio track or subtitle of an episode works.
- An unrelated global All-search UX observation: searching Breaking Bad displays spinoffs and other similarly named results above the exact TV series in the visible grid. The series is present farther down. It should be a separate search-ranking follow-up; it did not affect season playback correctness.
- Local emulator debug app is preserved. Physical Hisense was **not** touched.
