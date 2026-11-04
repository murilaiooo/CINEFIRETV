# Issue #20: isolated synthetic emulator acceptance

Date: 2026-11-04. Branch: `codex/issue20-quality-20261104`.
Target: `Lumora_FireTV7_API28`, Android 9/API 28, 1920×1080/320 dpi,
`emulator-5554`, debug app `com.lumora.debug` 5812.

## Safety and fixture

The installed `com.lumora` release, its provider data and physical Fire TV were not
modified. The QA fixture uses **only** reserved `example.invalid` media addresses.
It cannot fetch playable user media, but it can exercise catalog parsing, routing,
shelf assembly, focus and memory behavior.

Generate a private fixture using the committed helper:

```powershell
python tools/issue20_synthetic_m3u.py 'I:\codex\cinefiretv-audit-private\2026-11-04\issue20_synthetic_10000_31_1600.m3u' --movies 10000 --series 31 --live 1600
```

The 1,611,454-byte fixture contains 10,000 movie entries, 31 series episode
entries and 1,600 live channels (11,631 records total), grouped into four
movie genres, two series genres and three live groups. The first live entry
deliberately uses the `Movies` group to catch type misclassification.
The generator refuses to overwrite its output.

The Android TV emulator has **no SAF file picker**. Its Browse action
displays the platform error, "No apps can perform this action." The first
`file:///sdcard/Download/...` configuration saved but did not expose
catalog content. The successful isolated QA setup copied the synthetic
playlist to the **debug package's own private files directory** via
`adb -s emulator-5554 shell run-as com.lumora.debug`, then selected that
private file URI in the debug provider form. This is an emulator-only fixture
technique; it is not an endorsed production import workflow or an app fix.

## Verified UI observations

| Check | Evidence | Status |
| --- | --- | --- |
| 1,600 LIVE | Live shelves show **Sports (800)**, **News (799)** and **Cinema (1)**. The movie-named live entry stayed in Live. | PASS for on-screen grouped counts; last-channel D-pad reach not yet certified |
| 10,000 movies | Movies shows a curated **Newest (30)** with **See All**, and an **Action (2500)** genre shelf with **See All**. The 10,000 records were supplied in the input fixture. | PARTIAL; full UI reachability for the last record not yet certified |
| 31 series episodes | Parser classification asserts all 31; UI season/episode traversal remains to be run. | PARTIAL |
| Cold-start remote | After a force-stop/launch, DPAD_DOWN focused the first live channel rather than the root view. | PASS for recorded path |
| Movies navigation | From the live card, UP/RIGHT/RIGHT selected the Series tab; LEFT/OK/DOWN moved to the first Movies poster. | PASS for recorded path |
| Detail and Back | OK opened QA Movie 00001 details focused on `detailPlayButton`; BACK returned focus to the same poster (bounds `[67,560][281,944]`). | PASS for recorded path |
| Source selection | Synthetic debug profile has no scraper/search plugins, so its detail only displays Play; the installed release had displayed Play and Search as separate actions. | NOT VERIFIED end to end |
| Long D-pad stress | First 2,700-s attempt stopped at 1,103.7 s after 210 validated cycles and 926 keys: UIAutomator returned `null root node` on three consecutive reads. App PID and Activity survived; subsequent direct hierarchy dump succeeded. | FAIL (automation), app navigation failure not demonstrated; one bounded retest pending |

All screenshots, accessibility trees, UI traces and raw memory diagnostics remain
outside the repository under `I:/codex/lumorav2-debug-backups/emulator-lab`.
No user provider URLs, account tokens, app backups or screenshots are committed.

## Regression and reproducibility

```powershell
python -m unittest discover -s tools -p 'test_*.py' -v
```

23/23 Python tests passed on Windows, including the separate offline playback
fixture tests. Initial fixture tests failed before implementation and passed
after it; the transient hierarchy-recovery tests likewise failed before the
bounded five-attempt fix and passed afterward. A 20-second app-level smoke
passed four OK/Back/right/left cycles, 16 injected keys and debug PSS of
88,943–96,175 KiB. The initial long-run failure record is retained privately
and is **not** presented as 45-minute navigation acceptance. The runner fails
closed on focus drift, process replacement and non-debug app targets.

## Still required

- Reach the 21st, 31st, 1,000th and 10,000th item through actual UI/remote,
  and confirm series season/episode behavior.
- Complete 45–60-minute stress, multiple screens, background/resume and async
  tab switching. The current long runner exercises *movie detail return paths*,
  not the entire app.
- Validate Search and automatic Play separately, one caption layer,
  Portuguese audio-aware subtitles, bounded playback recovery and synthetic
  media failures.
- Capture reviewed screenshot baselines and reproducible performance on real
  Fire OS hardware. The emulator cannot substitute for hardware release gates.
