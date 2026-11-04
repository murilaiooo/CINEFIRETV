# Issue #20: isolated offline playback and PT-BR subtitle acceptance

Status: **fixture creation PASS; emulator playback NOT RUN** (2026-11-04).
No real stream, provider URL, customer data, or copyrighted media is required.

## Reproducible fixture

From the repo root, with Python 3 and FFmpeg/libx264 available:

```powershell
python -m unittest tools/test_issue20_playback_fixture.py
python tools/issue20_playback_fixture.py "I:\codex\cinefiretv-audit-private\2026-11-04\issue20_qa_playback"
```

The destination **must not exist**. The tool refuses to overwrite it. Outputs:

- `qa_english_audio.mp4`: 12-second synthetic H.264/AAC signal, audio tagged `eng`, embedded `por` mov_text two-cue subtitle.
- `qa_portuguese_audio.mp4`: same signal, audio tagged `por`, embedded `por` subtitle. It deliberately carries a subtitle even though the preferred dub should not force captions.
- `qa_subtitles_ptbr.srt`: two Portuguese test captions, synthetic text.
- `qa_playback.m3u`: two VOD items pointing only into `com.lumora.debug` private files on the emulator.

Verify stream tags before testing; do not infer languages from filenames:

```powershell
ffprobe -v error -show_entries stream=index,codec_name,codec_type:stream_tags=language -of json "I:\codex\cinefiretv-audit-private\2026-11-04\issue20_qa_playback\qa_english_audio.mp4"
ffprobe -v error -show_entries stream=index,codec_name,codec_type:stream_tags=language -of json "I:\codex\cinefiretv-audit-private\2026-11-04\issue20_qa_playback\qa_portuguese_audio.mp4"
```

Observed: both carry H.264 video, AAC audio and mov_text Portuguese subtitles; audio language is `eng` vs `por`. The generated MP4s are ~2 MB each.

## Safe Android 9 emulator procedure

1. Wait for the separate 45-minute D-pad stress process to finish, so this import cannot invalidate that run.
2. Assert `adb -s emulator-5554 shell getprop ro.build.version.sdk` returns `28`, and `com.lumora.debug` exists. Keep `com.lumora` release and physical Fire TV unchanged.
3. Push the two MP4s and playlist to `/sdcard/Download`. Run `adb -s emulator-5554 shell run-as com.lumora.debug mkdir files/qa-playback`, then `run-as com.lumora.debug cp /sdcard/Download/<file> files/qa-playback/<file>` for each of the three items.
4. In debug Settings, register a **separate** local M3U provider pointing at `file:///data/user/0/com.lumora.debug/files/qa-playback/qa_playback.m3u`. This emulator does not expose a SAF file picker, so paste the debug-private URI. Do not replace existing fixture providers.
5. Confirm both QA titles render under Movies; focus, OK -> Details -> Play via D-pad. Capture sanitized screenshot, focused accessibility node, a short on-screen playback trace and exact player errors if any.
6. English-tagged audio: expect **one Portuguese subtitle layer** with the test caption at second 1 and second 5. Portuguese-tagged audio: expect **no automatically forced subtitle**. Verify manually that explicit caption selection can enable the track when desired.
7. Return Back to the **same movie** and repeat after switching tabs. On invalid source, verify the finite recovery/error UI does not trap focus.
8. Store screenshots, `ffprobe` output and logs in the private audit folder, never in Git. Record PASS/FAIL/BLOCKED with build, device and exact steps in `CINEFIRETV_TEST_MATRIX.md`.

**Boundaries:** This proves only a local synthetic progressive MP4 path and single player overlay on an API 28 emulator. It cannot certify arbitrary IPTV providers, network error recovery, DRM, native Dolby decoding or performance on physical Fire TV.

## Static preflight

`activity_main.xml` declares one `androidx.media3.ui.SubtitleView` (`playerSubtitleView`); `MainActivityPlayer.kt` routes the Media3 cue callback to that view. This is an architecture check, **not visual proof** of subtitle selection or timing.
