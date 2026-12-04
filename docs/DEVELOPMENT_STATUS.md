# Current checkpoint — P1B Golden Cinema, 4 December 2026

Branch **feature/golden-cinema-ui**, candidate **3.12.0/code 21**, separate **com.enigma.aminlivetv.golden.qa**. Based on P1A PR #5 at `4eca2c9`, including main `d739409`. PR #5 and cinematic PR #4 are not merged by this work. Published production remains v3.9.2.

Implemented native Art Deco gradients, chamfered/stepped borders, bevels, static lighting, five vector icons and 1.035x/180ms reversible focus. Applied through shared presentation to home, grids, Iranian posters/episodes, Settings, P1A search/source selection and playback actions. Corrected cramped two-line/metadata spacing without reducing primary type size. All saved palette tokens and preference/data formats remain.

Concurrent main `5b5da3f` was reconciled before publication. Its already-published catalogue revision 13 is carried byte-for-byte, preserving the owner's Iran International exclusion and stable ID. No new catalogue edits or live-caption implementation. P1A's unapplied source proposal only updates its required base SHA/revision; its source operations remain unchanged. Baseline and candidate measurements/screenshots are refreshed with the same revision-13 data.

The current user explicitly forbids connecting to, operating or installing on the mother's Xiaomi, including QA copies. This overrides earlier P1A QA permission. **No family-device access, production release, tag, merge or catalogue change.** Full P1B is not DONE until separately approved low-end hardware acceptance.

**Recorded local checks:** 36 JVM tests in each variant, seven audit tests, both lint variants with zero errors, and 19 API 34 TV checks at each of 1080p/720p passed. Clean QA APK 5720646 bytes, minimum API 26, no packaged native libraries; matched growth 10341 bytes. Startup median 2563→2648ms, idle PSS 59926→63065KiB, focus P90 35.31→33.14ms, frame P95 55.79→56.88ms. These are software-emulator observations, not physical Xiaomi results.

The dated [verification report](golden-cinema-verification.md) is authoritative for completed tests/performance and the [gallery](golden-cinema-gallery.md) contains actual emulator before/after screenshots. [Design/implementation](golden-cinema-design.md) explains the bounded native rendering. Next step after this stable review checkpoint: owner visual review, then separately authorised low-end physical QA; no automatic next major phase.

---

# Amin TV development status

## P1A checkpoint — 4 December 2026

Implemented on `feature/p1a-live-discovery-search`, stacked on PR #4's cinematic `450bb4e` base with main's `e3143d3` roadmap. Preview 3.11.0/code 20 uses its own `com.enigma.aminlivetv.p1a.qa` package; production and other test apps stay intact.

- Off-device bounded audit and reviewed proposal: 2735 source rows, 12 reviewed, seven actual Media3 tests with six Portugal A/V passes. Proposed TRT World and a lower-priority Sport 1 source only; neither applied. Rejections/provenance limits are explicit.
- Global Persian/English live-channel search, native keyboard/clear/empty/Back/focus behavior and explicit numbered source selection are implemented. Automatic failover, successful preferences and data formats remain.
- 36 tests per build variant, seven audit tests, zero lint errors and 15 API 34 TV checks at each of 1080p/720p passed. Development APK 5.64 MiB, minimum Android 26, no native ABI restriction/new runtime dependency.
- Physical QA copy was authorised, but the Xiaomi went offline before installation. No P1A physical execution is claimed. No merge, production catalogue/revision change, stable release or family installation change.

[Verification and limits](p1a/verification.md) · [Sources](p1a/discovery.md) · [Exact proposed operations](p1a/catalogue-proposal.patch.json) · [Screenshots](p1a/screenshots.md). Next: owner review and reachable-box QA; production rollout requires separate explicit approval.

Main `d739409` introduced a concurrent P1B Art Deco roadmap while P1A was in progress. That documentation-only update was reviewed and merged into this development branch; the P1B direction/next-decision text is preserved. Future P1B work should style the new search and source-choice controls through shared `CinematicUi` and deliberately reconcile overlapping `MainActivity` changes. No P1B redesign was implemented here.

P1A CI portability note: the first new cloud build passed but an emulator's separate Gradle resolution hit Maven 429 before tests. P1A now builds/verifies one exact-commit app/test pair and shares it with both emulator jobs; dependency-throttle retries are bounded, while real build/test failures fail immediately. Follow PR #5 checks for the final independent API 30 result. This changes tooling only, not the tested app APK.

## Historical cinematic checkpoint — 30 November 2026

Updated **30 November 2026**. Active checkpoint: owner-requested **Phase 1 cinematic UI redesign**, branch `feature/cinematic-ui-3.10`, based on latest `main` `d8aaa60`. Candidate **3.10.0/code 19**. Published production remains **3.9.2/code 18**.

Review: [pull request #4](https://github.com/Skyspiriit/Amin-Live-TV/pull/4), open for visual approval; not merged.

## Stable review checkpoint

- Reused the exact three Player 1.37 palettes and the same upstream Persian font version as Player 1.39. Player is read-only; no VPN or catalogue changes.
- Refined the header, landscape Continue Watching, equal category cards, all category grids, Iranian/international series cards, episode-list styling, Settings and native title/control overlays. Removed obsolete fantasy art. Kept the original intro renderer, TV mark and hammer audio.
- Seven legacy themes migrate by changing only the existing theme key. All other preference formats, channel/episode IDs, progress and health/queue data remain.
- Preview builds are always separate `com.enigma.aminlivetv.qa` and suppress production update offers. Production identity/certificate remain original. A locally signed release candidate is prepared; no signing secrets were provisioned remotely.
- Local checks: **25 JVM tests in each variant**, both lint variants with zero errors, catalogue guard and Sports preservation validator passed. **Six API 34 TV UI tests passed at each of 1920×1080 and 1280×720.**
- Actual emulator QA: official Hezartou playback, remote pause, Back checkpoint, process-restart resume, accelerated completion/next and captions off passed. Documentary 25-video round, pause, remote Next, Back, process restart and automatic next passed.
- Actual signed emulator upgrade: production 3.9.2 → candidate 3.10.0 retained real live/series continuation, migrated saffron → cinema and kept both intro switches; both retained sources played after upgrade.
- Startup returned home normally; the software emulator drew 12 frames in 2,082ms. Audio output and Xiaomi frame rate are unverified. This is not a hardware smoothness claim.
- Development Actions provide a verified QA artifact, unit/lint reports and two-resolution API 30 UI jobs. Read the review PR checks for the current cloud run/artifact provenance; they are separate from the local API 34 observations.
- The first API 30 cloud attempt stopped before UI testing because its emulator exposes `ro.kernel.qemu` instead of API 34's `ro.boot.qemu`. The launcher now accepts either emulator property while still refusing physical serials. Cloud reruns verify this portability fix; no application code or signed APK changed.
- Both API 30 resolutions then ran all six tests successfully, but the cloud artifact step could not read the app's external screenshot folder. An explicit runner confirmed Android 11 denies shell access there. Test screenshots now use QA internal storage and export through the debuggable QA app's own UID before teardown. No additional device/storage permission is introduced.

Evidence: [verification](verification-3.10.0.md), [before/after gallery](cinematic-gallery-3.10.md), [design reference/migration](cinematic-design-3.10.md), and the sanitized JSON records under `docs/verification/`.

The final live-player strip uses 52dp items and a lighter shared scrim. The two API 34 suites and the actual signed-upgrade/native/series check were repeated successfully after this final polish.

Documentary actions retain their original upper placement with the new styling; this keeps the lower YouTube caption/branding area clear. The title width is bounded to avoid colliding with those actions. No player/subtitle policy changes.

## Preserved baseline / concurrent work

The complete catalogue remains revision 12 with 38 Iranian series / 1,134 episode records; its bytes are unchanged. Media3, official YouTube playback/fallback, subtitles, documentary queue/health logic, updater verification and all viewing-store formats are preserved.

PR #2 (`dev/cloud-series-interface`, `79ef32e`) and PR #3 (documentation handover) remain separate and unmerged. Their purpose was reviewed. This Phase 1 branch starts from released application code and does not take the later episode/gap architecture or content research changes. Its overlapping UI/build changes must be reconciled deliberately if that work is later accepted; do not merge either branch blindly.

## Approval and remaining work

**No production merge, tag or release has been made. No physical Xiaomi app was installed, updated or tested.** The signed upgrade ran only on a new disposable emulator. Stop here for owner visual review.

After approval, arrange explicit physical QA permission: viewing-distance text, overscan, D-pad/Back, renderer performance, audible hammer/disabled sound, representative native/YouTube playback, external fallback and retained continuation. Not every source, caption track, network failure or full documentary rollover was retested online.

Only after visual acceptance should production publication be approved. Phase 2 episode selector/missing entries/catalogue architecture is a separate checkpoint. No content expansion or VPN implementation in this phase.
