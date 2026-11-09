# CI and publishing policy for CINEFIRETV

This repository is a private noncommercial derivative of Lumora with a user-specific Fire TV implementation roadmap. It is NOT the upstream Lumora release repository.

## What was found and changed on 2026-10-24

The imported code had inherited the upstream .github/workflows/release.yml. It ran on EVERY main push, on version tags, and could sign an APK, write GitHub release assets and mirror them to original project hosts if upstream secrets were available. That workflow is inappropriate for this independent project and was **disabled by moving the file** to docs/UPSTREAM_RELEASE_WORKFLOW.reference.yml.txt, where GitHub Actions will NOT execute it.

CI now performs validation only:
- run Gradle debug build with NO personal API key/secret injection;
- run JVM unit tests and report actual results. The signed 5821 build passed its `:app:testDebugUnitTest` task on November 9, 2026; previously reported October QuickJS test failures were historical;
- no secret-filled debug artifact upload; no automatic signed release; no tag-based mirroring.

The upstream AGENTS.md mirror description was written for the original author's repository; it is explicitly overridden for this standalone derivative by the appended repo-specific guidance.

## How to release later, if explicitly requested

1. Run the current JVM unit tests, assemble a signed release and perform targeted real 58U6HF device smoke tests.
2. Verify versionCode, package com.lumora and signature match installed production APK.
3. Protect sensitive signing material outside repository and avoid echoing it in CI/output; user must authorize each release action.
4. Decide distribution target (this private repository only, unless a separate authorization specifies otherwise).
5. Audit Android signing and Github Action rights. Use a manual release pipeline only; never point to upstream author's GitLab/GitFlic/GitHub.
6. Publish nothing automatically during UI design/prototyping. Keep working rollback APK and settings backup locally, not inside Git.

## Why this matters

A source import includes files written for the original project's publication topology. These files are NOT suitable for blindly executing in a personal GitHub repository. The original source license/copyright notices remain intact, but deployment permissions and workflows must reflect this repository's actual owner and usage.
