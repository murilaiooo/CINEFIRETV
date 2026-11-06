# CINEFIRETV Android TV emulator lab

This toolkit operates **only** on the named Android TV emulator. It refuses physical TV serials, including when the emulator is offline. It uses the already installed Android SDK/ADB and Python 3.10+; no third-party Python packages, elevated permissions, or Windows UI Automation are required.

## Target profile

| Setting | Emulator | Physical reference |
| --- | --- | --- |
| AVD | `Lumora_FireTV7_API28` | Hisense 58U6HF / AFTHA001 |
| OS | Android TV 9, API 28, x86 | Fire OS 7, Android 9, API 28 |
| UI | 1920 x 1080, 320 dpi | 1920 x 1080 override, 320 dpi |
| Memory | 1792 MiB configured | ~1695 MiB reported by /proc/meminfo |
| App | `com.lumora` release 5813; isolated `com.lumora.debug` remains separate | Physical Hisense `com.lumora` 5813 verified in a separate same-signer in-place upgrade; emulator lab remains emulator-only |

The emulator is useful for layouts, focus, providers, subtitles, navigation and regression tests. It cannot reproduce Amazon's launcher, ARM decoders, HDCP/DRM, HDMI interactions, network route, or Fire TV hardware performance. Retest playback-sensitive changes on the physical TV.

## Commands

Run from the repository root in PowerShell (the script discovers the emulator automatically):

```powershell
python tools/lumora-emulator.py doctor
python tools/lumora-emulator.py launch
python tools/lumora-emulator.py --package com.lumora.debug doctor
python tools/lumora-emulator.py --package com.lumora.debug launch
python tools/issue20_empty_focus_smoke.py
python tools/lumora-emulator.py key DOWN RIGHT OK BACK
python tools/lumora-emulator.py click "Filmes"
python tools/lumora-emulator.py tap 900 95
python tools/lumora-emulator.py wait "Filmes"
python tools/lumora-emulator.py snapshot movies-qa --metrics
python tools/lumora-emulator.py flow tools/emulator-gallery-flow.json --gallery
```

Use `--serial emulator-5554` **before** the subcommand when needed. The script verifies the AVD's actual name even with an explicit serial. It never selects a connected physical Fire TV as a fallback.

## Evidence collection

- Each snapshot captures a full-resolution PNG. It also records the Android accessibility/UI Automator hierarchy when the platform makes it available. If Android returns no idle/root state, a **private** capture still succeeds with `hierarchy_status=UNAVAILABLE`, null focus/count fields and the exact error; this is **not** a navigation PASS.
- It records counts, focused control metadata and, when `--metrics` is set, Android `gfxinfo` and the recent logcat.
- XML, JSON, logs and performance evidence go to the Git-ignored directory `I:\\codex\\CINEFIRETV\\private\\debug-history\\emulator-lab`, **never into Git**.
- `--gallery` sends **only PNG images** to `docs/screenshots/` and refuses a capture without a verified hierarchy. Review images before committing, especially provider management, account, API-key, backup and network screens.
- App data and personal backups remain installed in the emulator or in the checkout's Git-ignored `private/` directory. They are never exported by this script.

The gallery flow is editable JSON. Its actions are `launch`, `key`, `tap`, `click_text`, `wait_text` and `capture`. `click_text` uses text/content-description and the Android node bounds instead of fixed screen coordinates. `wait_text` polls the accessibility hierarchy with a timeout rather than assuming a fixed load time. For screenshots of a changing catalog, inspect the resulting image and repeat after it stabilizes if necessary.

## Recommended testing rhythm

1. Run `doctor` and confirm the foreground app is `com.lumora`.
2. Capture a private before snapshot, including metrics for performance work.
3. Reproduce with remote keys; use `click` only for navigation shortcuts.
4. Apply the smallest relevant change, build and install the appropriate **emulator** package.
5. Repeat the same steps, capture after evidence and compare geometry/focus/error logs.
6. Run unit/instrumentation tests; report failures honestly.
7. Verify signed release updates and 4K playback on the physical Fire TV separately.

Never uninstall, clear data, inject new credentials, accept third-party terms, or reset either device as an incidental part of an audit. If a flow fails, inspect the private hierarchy when available, plus the private screenshot and capture-status JSON. In particular, Search's onscreen keyboard may never yield a UIAutomator idle state, so focus testing there is not proven by screenshots alone.

## Related files

- `tools/lumora-emulator.py`: emulator-safe CLI, interaction and evidence capture. `--package` accepts only `com.lumora` or `com.lumora.debug`; the actual Activity class remains `com.lumora.MainActivity` for both.
- `tools/issue20_empty_focus_smoke.py`: isolated debug first-run focus regression. It restarts only the debug process, never clears user data or presses OK, and asserts that DPAD_DOWN reaches a visible setup action.
- `tools/emulator-gallery-flow.json`: reproducible gallery itinerary.
- `tools/tv-audit.py`: older privacy-first **debug TV** capture utility, preserved separately.
- `docs/EMULATOR_VALIDATION_2026-11-04.md`: recorded installation/import and validation facts.
