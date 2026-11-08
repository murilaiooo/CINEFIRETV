# CINEFIRETV 5816: Live TV selector and See All D-pad repair

Date: 2026-11-08. App version `5.8-cinefire.5`, versionCode `5816`. Baseline: signed release 5815 on physical Hisense TV.

## Restored UI contract

**Multiview is NOT a new top-level tab.** The original Live TV selection is a dropdown with Live TV, Multiview, and optionally Catch Up. Clicking the already-selected Live TV item opens the dropdown. The shared TV catalog header now visibly marks the Live TV item with a `▾` caret while the selection is available. The seven original top-level navigation items and their focus indices stay unchanged.

In the Live TV category shelves, pressing D-pad **UP from any channel card** focuses that category's **See All** button, rather than requiring hundreds of RIGHT presses to the last card. UP from a category header can move to the preceding shelf's See All, and UP from the first shelf can return to the visible Live TV tab in the shared header instead of a hidden legacy tab. D-pad CENTER opens the existing full category grid. BACK restores the exact original shelf and See All button. No changes to channels, hidden entries or provider credentials.

## Emulator validation

- `livetabselector` instrumented test: **PASS**, original 7 top-level tabs, Live TV chevron visible, Multiview is a focusable option in the same dropdown, UP/DOWN/BACK work.
- `liveshelfgrid` instrumented test with the *actual channel -> UP -> See All -> CENTER* path: **PASS**, News category 118 cards, five columns, bottom reached, zero lost focus, UP returns to Live TV tab, BACK restores exact category origin.
- `:app:testDebugUnitTest`: **566 tests, 0 failures**.
- Tests used only `emulator-5554`, Fire OS 7-compatible Android 9 (API 28) AVD. The release 5815 already installed on the physical TV was not modified by these source changes.

## Deployment guidance

After building signed 5816, compare its signer to 5815 and take a fresh TV data export before any future in-place installation. Existing private backups and previous signed APK remain under Git-ignored `private/qa/release-5815-tv`; never commit user playlists/credentials or reinstall a different package that would erase data.
