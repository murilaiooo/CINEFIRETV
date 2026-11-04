# Provenance, security and publication boundaries

## Upstream

This repository originated from a noncommercial derivative of [LumoraPlayer/Lumora](https://github.com/LumoraPlayer/Lumora). Its imported headers and earlier project notes assert original identity and notice restrictions. CINEFIRETV now has a different visible brand while the Android application ID remains `com.lumora`. **No legal clearance for distribution or branding is established by this engineering change.**

**Current 2026-11-04 audit:** source headers still reference PolyForm Noncommercial License 1.0.0, but the tracked root `LICENSE` contains only a newline (2 bytes). It is incorrect to describe the license as intact or available at the repository root. Confirm upstream rights, permitted derivative branding and commercial/noncommercial distribution terms with the rights holder before publication or signed release. Do not insert a guessed license.

The owner created murilaiooo/lumorav2 as a separate empty GitHub repository with a README, not using GitHub's Fork button. The imported snapshot cannot be represented as a GitHub-native fork. We imported the personally customized source tree with attribution and retained earlier history in its original local working folder. Local branch history spans baseline 1a36c66 through 4K fix a080239, plus uncommitted personal.11 improvements.

The original README remains at `docs/UPSTREAM_README.md`; source copyright headers remain, but the root `LICENSE` is **not intact** and remains a release blocker. See `docs/qa/ISSUE20_RELEASE_GATE_AUDIT.md`.

## Never push

- Signed APKs, signing keystores, keystore.properties, local.properties, credentials or keys.
- Private IPTV playlists, provider/Xtream logins, personal EPG lists, backups, user app databases, QR pairing screenshots.
- Router/Wi-Fi/VPN data, TV IP address, account cookies or local export archives.
- CineJoy original scripts, logos, copyrighted backdrop art or proprietary site resources.

Personal screenshots and backups from the previous repository were intentionally omitted. The English design specification is included.

**Backup confidentiality:** `BackupManager` intentionally exports provider URLs, account fields and entire selected SharedPreferences files, which can include API credentials and session tokens. Its JSON checksum detects accidental changes but does not encrypt the file. Treat every exported backup as secret-bearing, store it only in a controlled private location, and never attach a real backup to GitHub, CI or public test evidence. The issue #20 restore test uses the independently installed `com.lumora.qa` application sandbox instead of either the original or the active debug app's data.

## Audit caveat

Pre-publication scanning found a Google-API-key-shaped literal in the original upstream GoogleDriveExtractor Kotlin source. It was not copied from the user's personal account and was preserved to avoid breaking a working extractor. This literal is **already present in upstream application code**, not proof of a secret owned by the user. Reassess before any public release or wider access, and consider a separately tested alternative with user-configured build settings.

Other flagged strings are test-only placeholder URLs/tokens in parser and ClearKey unit tests, not real accounts. Do not place any actual source key in documentation, issues or CI logs.

## Working process

- Main is the import baseline. Keep UI redesign changes in reviewable feature branches.
- Before every push: review staged file paths, check for secrets, compile and run relevant tests.
- Do not mix source/provider migration, player buffering experiments and design-only refactoring.
- Never publish private app backups even if the repository is private today.


## Independent GitHub repository release protection (2026-10-24)

During knowledge consolidation we discovered that imported upstream .github/workflows/release.yml was configured to run on every main push, build/sign an APK, create releases and mirror artifacts to original project's external Git homes when secrets exist. This is inappropriate for this independent, private development repository.

The executable workflow was moved to docs/UPSTREAM_RELEASE_WORKFLOW.reference.yml.txt for historical reference. Only validation-only CI now runs automatically, without signing secrets, production credentials or debug APK artifact uploads. See docs/CI_AND_RELEASE_POLICY.md. The upstream three-mirror Git instructions within AGENTS.md apply only to the original author's repository; a new repo-specific appendix explicitly prohibits pushes/releases to those homes.
