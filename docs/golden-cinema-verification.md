# Golden Cinema verification checkpoint

Date: 4 December 2026. Candidate 3.12.0/code 21; dedicated Golden QA package. No production release, catalogue publication, family-device connection or installation is permitted in this task.

## Matched performance protocol

The before build is P1A `4eca2c9` with the same candidate version/QA identity and the exact approved main revision-13 catalogue. The separate current test APK supplies `GoldenBenchmarkTest`. Its runtime UI is unchanged. The after build uses the same package/toolchain and current Golden UI. Local emulator: API 34 Android TV x86, named `AminGolden`, two vCPUs, 1536 MiB RAM, software GPU, 1920×1080 at 320dpi, system animator scale 1. This is not a physical Xiaomi benchmark.

Both runs use cinema, startup animation/sound disabled, no Continue Watching artwork, the identical revision-13 catalogue and seven-day seeded QA channel-health results to avoid network probe churn. There is one discarded cold-launch warmup, nine `force-stop` / `am start -W` samples, a 1.5-second idle, three `dumpsys meminfo` PSS samples and the same 50 alternating actual D-pad keys. Each key gets a 220ms settle, sufficient for either the old 120ms or new 180ms focus effect. App builds and other UI tests must finish before measurements. Force-stop is process-cold, not a reboot or disk-cache-cold launch.

The test records key-send to focus acknowledgement, plus Window FrameMetrics TOTAL_DURATION excluding first-draw frames, on a dedicated observer thread with preallocated sample storage. P95 and the proportion over the nominal display refresh budget are observations, not proof of sustained 60fps. Lost metric callbacks are reported separately and are not assumed to be dropped rendered frames. Exact raw samples and matched APK bytes are retained with the report.

Before measuring the candidate, review thresholds are set to: startup median no more than baseline + max(100ms, 15%); idle PSS no more than baseline + max(8MiB, 10%); key-to-focus P90 no more than baseline + max(10ms, 15%); frame P95 no more than baseline + max(3ms, 15%); matched APK growth ≤128KiB and no runtime dependency added. These pragmatic software-emulator gates do not replace physical acceptance or claim statistical certainty from nine samples.

Recorded results follow. Full P1B is not DONE while owner review/ARMv7 hardware acceptance remain pending. The current explicit no-device instruction takes precedence over earlier P1A QA permission.

## Recorded results

| Matched API 34 measurement | Before (P1A UI) | After (Golden) | Predefined limit | Result |
| --- | ---: | ---: | ---: | --- |
| Nine process-cold starts, median ms | 2563 | 2648 | 2947.45 | PASS |
| Idle PSS, median KiB | 59926 | 63065 | 68118.00 | PASS |
| Key-to-focus acknowledgement P90, ms | 35.31 | 33.14 | 45.31 | PASS |
| Window frame TOTAL_DURATION median, ms | 35.45 | 37.58 | Inspected alongside P95 | See discussion |
| Window frame TOTAL_DURATION P95, ms | 55.79 | 56.88 | 64.16 | PASS |
| Clean debug APK, bytes | 5710305 | 5720646 | 5841377 | PASS |

Frame observations: before 420/423 and after 584/586 samples exceeded the nominal refresh budget; 0/0 metric callbacks were lost. The longer new focus transition produces more sampled frames. These software-GPU numbers do not establish 60fps on any device. Startup changed 3.32%, idle PSS 5.24%; debug APK growth is 10341 bytes (0.18%). Raw samples: [performance JSON](golden-cinema-performance.json).

The first candidate showed slower startup and median focus frames, so it was not accepted as the checkpoint. Tuning retains the artistic appearance while combining normal surfaces into three passes, using a temporary native control layer during transitions, removing convex-path cast shadows and keeping the window font configuration unchanged. A fresh complete baseline/candidate pair with the same revision-13 data was measured after tuning and a 30-second quiet interval; earlier revision-12 observations are retained in the JSON rather than discarded. The unchanged baseline's startup and frame times also varied substantially across runs, so these results do not isolate a precise causal improvement from each tuning change. Host/emulator variability and the small sample size limit precision; low-end physical performance acceptance remains open even when the provisional software gates pass.

Public v3.9.2 APK metadata was rechecked: **5,219,472 bytes**. This branch's unsigned release build is **4588133 bytes**, and its installable debug-signed QA APK is **5720646 bytes** (5.46 MiB). Debug/release/signature/build modes differ; those public-release size figures are context, not a matched measurement of this redesign. The controlled performance baseline is the functional P1A parent, so new P1A features and earlier asset removals are not incorrectly attributed to Golden. Public-release startup was not remeasured.

## Checks and preservation

- Clean debug app, androidTest APK and unsigned release build succeeded with JDK 17 / Gradle 8.13 / SDK and Build Tools 35. The delivered QA APK is debug-signed and installable. No production signing secret was loaded or published; the release signing configuration remains original.
- **36 JVM tests passed in debug and 36 in release**, **seven Node audit tests passed**. Catalogue byte guard and existing Sports preservation validator passed. Historical source evidence is not a new availability claim.
- Both lint variants: **zero errors** (26 debug / 25 release warnings, unchanged counts).
- Concurrent main `5b5da3f` / catalogue commit `7b7e6c4` was reconciled before publication. Both final comparison builds carry its **exact revision-13 bytes**, SHA-256 `68e406bab6ee9baf431157a69426e86eba7b5eeec10510d732f589ba857d62e6`. Iran International keeps its ID but remains hidden; unit checks cover all cached availability states and a prior successful-source preference. No further content edit or P1C live-caption implementation. P1A's unapplied proposal only rebases its required SHA/revision; source operations remain unchanged.
- **19 API 34 Android TV instrumented checks passed at each of 1920×1080/320dpi and 1280×720/213dpi.** Existing home/category/Back/OK/Up/Down/Left/Right routes, saved grid position, three palettes/intro switches, exact synthetic bookmark/theme migration, chronological episodes, Persian/English search, health/empty/clear/native-keyboard behavior and search-player Back restoration passed.
- Actual Media3 testing used the licensed local A/V fixture for initial automatic failover, successful-source persistence, failed/manual alternatives, Retry recovery and source-picker D-pad behavior. No new public stream/source test or production catalogue change was made.
- New Golden checks cover 1.035x focus, rapid reversal, static focus with animator scale zero, focused rectangle spacing/visible text in channel/poster/episode grids, native series-player control focus, long Persian/mixed labels, bundled-font rendering metrics and distinct normal/focused/pressed/disabled surfaces across all three palettes. A repeated-route test now explicitly starts from the first documentary tab instead of assuming the app forgot the saved tab. Font checks compare rendered metrics rather than cache-dependent Typeface object identity after WebView initialization.
- Native selection layout observers are removed when the grid detaches; no retained off-screen window observer is intended. Shaders/geometry are cached and there are no per-frame user-code allocations in draw/focus effects, continuous animations, blur, new assets with large bitmaps, or runtime/native dependencies.
- The exact unchanged catalogue, manifest, player/YouTube/progress/queue/subtitle/health/search/updater/intro/theme sources and bundled fonts are recorded in [compatibility JSON](golden-cinema-compatibility.json). Catalogue revision 13 retains 38 Iranian series / 1,134 playable episode records. Presentation edits in the two activities were reviewed to retain playback callbacks/key mappings and data formats. No new theme migration.
- The APK has **no packaged native libraries or ABI filter**, minimum API **26**, preserving ARMv7 eligibility. The 4.37MB test-only video is absent from the app APK. x86 tests are not ARM execution.
- GitHub Actions builds/verifies one exact-commit app/test pair, runs the same 19 checks at each resolution on independent API 30 TV emulators, and publishes the isolated preview plus reports/screenshots. Follow the review PR's actual check/run links for cloud result and APK provenance; these local results do not assert cloud success before execution.

## Remaining acceptance and rollback

**Physical Xiaomi: NOT TESTED.** The current task forbids connecting to, operating or installing on the family box, including test copies. No stable release, tag, merge, production catalogue publication or family installation/update occurred. No signed production upgrade was performed in this task.

Owner visual review, real-room readability at 2–3 metres, low-end 32-bit ARMv7 startup/frame pacing/thermal behavior, actual audio output, long browsing/playback memory, and representative real public live/YouTube playback remain future physical acceptance items, requiring separate approval. This checkpoint exercises series control rendering but makes no new external YouTube A/V, caption timing or exact live-stream availability claim. The benchmark excludes network thumbnails and video playback; it cannot represent every content screen or network condition. Existing engines/subtitle policy are unchanged, supported by source preservation and regressions, rather than a blanket retest of all 1,134 videos.

Full P1B is **not DONE** until owner-approved low-end acceptance. Stop at this review checkpoint. Rollback: leave the production app unchanged and close the isolated branch/QA preview; on the development line, revert the Golden commit onto P1A. No catalogue/data rollback or database migration is needed.

## Reproduce

Use the repository Gradle wrapper with JDK 17/SDK 35: `assembleDebug assembleDebugAndroidTest assembleRelease testDebugUnitTest testReleaseUnitTest lintDebug lintRelease`. Run both Node catalogue validators and `node --test tools/p1a-audit/audit.test.cjs`. On an explicitly selected disposable TV emulator, `scripts/check-cinematic-tv.sh 1080p` and `720p` install only the Golden QA package. The script refuses physical serials. Production signing keys are unnecessary.

For performance, use a separate two-core/1536MiB emulator with animator scale 1, 1080p/320dpi, install the matching app/test pair, then run `ANDROID_SERIAL=emulator-… node scripts/benchmark-golden-tv.cjs before|after`. The wrapper refuses a physical serial; the test also checks debug package and emulator hardware. Preparation clears only the disposable Golden viewing/progress stores and seeds QA health, so never target a valued test account. To recreate the before app, check out P1A `4eca2c9` in a separate worktree, apply only the current version/Golden debug identity and exact approved `5b5da3f:channels.json`, then build cleanly. The current separately installed test APK supplies `GoldenBenchmarkTest`. Do not copy Golden runtime UI into that baseline. Both final APKs must contain the same revision-13 asset. Run before/after on the same host/configuration with other builds/tests stopped.
