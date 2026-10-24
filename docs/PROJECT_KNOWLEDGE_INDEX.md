# Lumora V2 engineering knowledge index

Compiled 2026-10-24. This is curated technical history and design decisions, not a dump of personal data. Consult the code and actual installed Fire TV state before declaring an old observation current.

## Evidence priority

1. Current repository source and reproducible build/tests.
2. Current on-device installed package and directly observed control/playback state.
3. Dated local engineering reports and confirmed historical builds.
4. User requirements (what should happen, not necessarily implemented).
5. Design screenshots (visual goals, not runnable dependencies).

## Documentation map

| File | Why to read |
| --- | --- |
| README.md (repository root) | Scope, license, getting started |
| CURRENT_TV_BASELINE.md | Imported source baseline, remaining TV parity checks |
| PROJECT_DECISIONS.md | Important nonnegotiable requirements |
| HISTORICAL_RELEASES.md | 5.8 personal version chronology and migration history |
| FEATURE_AND_CODE_MAP.md | Actual app features and source locations |
| PLAYBACK_AND_DEVICE_FINDINGS.md | 4K player/decoder/network experiments and limitations |
| OPERATIONS_AND_RECOVERY.md | Safe install, backup, rollback and ADB process |
| OPEN_ENGINEERING_ISSUES.md | P0/P1 items still to verify or fix |
| LUMORA_CINEJOY_TV_REDESIGN_MASTER_SPEC.md | Complete proposed UI with 29 sections |
| design-review-2026-10.md | Older detailed focus/UX audit |
| DEVELOPMENT_ROADMAP.md | Staged development plan |
| VALIDATION_2026-10-24.md | Debug APK build success; 16 failing JVM tests |
| CI_AND_RELEASE_POLICY.md | Upstream release automation safely disabled; CI checks only |
| SECURITY_AND_PROVENANCE.md | License, source lineage, private-data exclusions |
| UPSTREAM_README.md | Original Lumora documentation |

## High-value historical facts

- Primary target: Hisense 58U6HF, Fire OS 7, Android 9 API 28, AFTHA001.
- Native Android Kotlin and Media3 player; application ID com.lumora, original Lumora brand and PolyForm Noncommercial 1.0.0 license retained.
- Existing Nightfall-based personal.9 UI and personal.10 Fire OS 4K buffering work were imported before the proposed full new visual design.
- Local source calls itself personal.11; no fresh proof that personal.11 is actually installed on the TV.
- The complete CineJoy-inspired new design is NOT IMPLEMENTED merely because it is documented.
- Personal source user data, API keys, private playlists, backups, signed production APKs and TV network/router configuration were intentionally excluded.
- Earlier backups counted eight IPTV providers and fifteen EPG sources in an October 22 snapshot, but changes afterward mean these counts are not current facts.
- The user's IPTV/provider sources and subtitles are configured on the TV, not checked into Git.
- The third-party dumbtv launcher supplies HOME and HDMI behavior outside the Lumora application. Never alter system navigation as a consequence of UI redesign.
- Debug build passed on October 24; 16 of 378 JVM tests failed, requiring independent repair.

## New audit deliverables (2026-10-24)

- [Technical findings and test triage](AUDIT_2026-10-24_TECHNICAL.md): reproduced host JVM failures, two test corrections, and verified vs pending device/security findings.
- [Six screenshot visual reference audit](AUDIT_2026-10-24_VISUAL_REFERENCES.md): independent V1-V6 image dimensions/checksums, anatomy, feature mapping and TV-only adaptations.
- [CINEFIRETV incremental implementation plan](CINEFIRETV_IMPLEMENTATION_PLAN.md): small PR stages, source owners, acceptance checks and device tests.
- Test-only fixes are separate in draft PR #9, branch `fix/20261024-windows-path-tests`, not merged. After that branch's changes, the suite repro was 378 tests with 14 remaining host QuickJS failures. The `main` baseline still contains 16 failures until the PR is merged.
- User requests **CINEFIRETV** as the redesigned app's name. Existing app identifier/branding check and older docs disagree; this is an explicit migration decision for a later audited change, not an identity change already applied.

## How to continue work

Start with git status, read this index, roadmap and design spec. Check exact app package/version/cert on the TV using read-only ADB before making installed-state claims. Reproduce target screen on the physical remote, implement one screen per branch, keep API/codec/provider handling intact, avoid uploading private captures, run tests, and provide visual/performance evidence. No all-at-once replacement.

## 2026-10-24 follow-up audit (newer than baseline validation)

This section is a chronological addendum, not a rewrite of the imported source history.

- [Technical audit](AUDIT_2026-10-24_TECHNICAL.md): confirmed environment, 378-test reproduction, root causes and ranked source findings.
- [Six-image visual audit](AUDIT_2026-10-24_VISUAL_REFERENCES.md): exact supplied filenames, pixel dimensions and original-only native-TV mapping (Search, two Settings states, Film Details, Series Details, long Home).
- [Small-change plan](CINEFIRETV_IMPLEMENTATION_PLAN.md): phased dependencies, regression gates, code ownership and release protection.
- Draft [PR #9](https://github.com/murilaiooo/lumorav2/pull/9): Windows file-path unit-test fix. Before: 16/378 failed. After: 14/378 failed, all QuickJS; PR remains unmerged and independent of the docs audit.
- New owner preference: CINEFIRETV can be the eventual user-visible identity. Previous Lumora-brand constraints in README/AGENTS/design docs have not yet been rewritten or bypassed; package/signing/data and original authorship/license must be assessed in an independent identity PR. This audit did **not** rename or repackage the app.
- No current ADB-connected device was available. Installed APK parity, D-pad, 4K, subtitle uniqueness and actual TV screenshots remain device-validation gates.

**2026-10-24 remote concurrency update:** `main` acquired commits `ebbaa2c` (inconsistent AGENTS original-authorship and CINEFIRE wording) and `19a4193` (empty LICENSE). Both post-date this source audit baseline. [Draft PR #11](https://github.com/murilaiooo/lumorav2/pull/11) isolates restoration of the original PolyForm license. Audit branch and the changing main must be reconciled before merge.
