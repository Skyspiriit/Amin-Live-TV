# Original-app 3.15.0 release checkpoint — 6 December 2026

**PUBLISHED:** [v3.15.0](https://github.com/Skyspiriit/Amin-Live-TV/releases/tag/v3.15.0), original package/code **24**, source `2492225`, through merged PR #10. The normal public APK was downloaded independently and verified byte-for-byte, with the original certificate. [Verification record](releases/v3.15.0-verification.json). The [release-head cloud checks](https://github.com/Skyspiriit/Amin-Live-TV/actions/runs/47666396069) and [signed-release verification](https://github.com/Skyspiriit/Amin-Live-TV/actions/runs/47689591567) passed.

**Physical updater confirmed without installation:** reopening the family's installed **3.14.0/code 23** triggered its normal automatic check/download and displayed **«نسخهٔ v3.15.0 آماده است · برای نصب OK را بزنید»**. No install action or Android installer confirmation was accepted. Installed version, first-install time and last-update time are unchanged. The owner can approve the update himself. New 3.15 feature acceptance on this physical box remains pending; all physical playback tests above/below exercised the existing 3.14 app.

The owner approved testing and normal GitHub publication, but explicitly **forbids installing/updating the family box** so he can check the updater himself. Candidate **3.15.0/code 24** promotes the tested P3A changes through PR #10. Use the existing original package/certificate; no catalogue, store schema, VPN, Amin Player or backend changes.

**Physical baseline tested, not the new version:** the reachable Xiaomi **MiTV-AFKR0, Android 11, armeabi-v7a** has original **3.14.0/code 23**. Read-only APK comparison matches the published 3.14 binary and the production certificate. Its official France 24 YouTube feed and native Maah TV playback worked; ADB D-pad navigation, transient controls, pause/resume input and Back were exercised. New 3.15 screens/autoplay/list are **not physically tested**, because installing any copy is forbidden. No audible-TV or physical remote-handset claim. Family screenshots/history stay private and are not uploaded to GitHub. Installed version and install timestamps remain unchanged.

**Release candidate checked:** original-key APK **4,641,945 bytes**, SHA-256 `524a142e6403105057b7cb2f6d0414d076bd141c55af0da03ebe967ec2e6e85a`, certificate `ce108d…b3d`, non-debuggable, minimum Android 26, no native libraries. Both variants build with 43 JVM tests each and no lint errors. A guarded disposable-emulator **original-signed 3.14/code 23 → 3.15/code 24** upgrade passed, retaining the exact **91.25-second** synthetic bookmark, viewing/history, documentary history, theme and intro/update preferences. The P3A code tree previously passed [all cloud checks](https://github.com/Skyspiriit/Amin-Live-TV/actions/runs/47659431348), 28 TV regressions plus separate process checks at both resolutions, and actual Hezartou save/resume/restart/natural-end → next episode.

Published only the verified original asset `Amin-Live-TV-v3.15.0.apk` as a normal release after release checks. The family's updater notification was tested without pressing its installation action; **3.14.0/code 23 remains on that box**. Historical preview-only restrictions below apply to the earlier checkpoint, not this owner-approved publication. No next major phase was started.

---

# Historical P3A development checkpoint — 6 December 2026

Branch `feature/p3a-series-playback`, latest main baseline `9721317` (rechecked before review preparation). Implemented the internal series-detail/chapter-grid pilot and the owner's two playback additions: natural-end series autoplay and live-channel OK overlay. [Design, checks, evidence and limits](p3a-pilot.md).

Development APK: isolated `com.enigma.aminlivetv.captions.qa`, **3.14.0-p3a-preview/code 23**, Android Debug certificate. Production package/version/signing, catalogue revision 13 and all preference schemas are preserved; the original key was not used. No production release, tag, main merge or family-device access/install is authorized for this checkpoint.

Both build variants, 43 JVM tests/variant, zero lint errors (28 debug/26 release warnings), exact catalogue preservation and seven discovery-tool regressions pass. The first 28-test emulator run caught three visual failures caused by fixed text heights; corrected full **28-test API 34 suites and separate fresh-process resume checks pass at 1080p and 720p**, including all three palettes, larger text and reduced motion. Actual official Hezartou episode 1 playback/seek/pause/Back/resume/restart and natural end → episode 2 passed too; a final live-row readability refinement has targeted checks, with final-tree/cloud verification in the review checkpoint. Caption-off configuration and request suppression are preserved; an unsupported cached track getter is diagnostic only, not a visibility assertion. Licensed fixture results are clearly distinguished from real YouTube results. Original package/signing/user stores remain untouched; final QA APK **6,023,104 bytes**, release-format unsigned build **4,633,753 bytes**.

Next: review the development PR, APK, actual screenshots and cloud checks. Physical Xiaomi/Android 8/ARMv7 responsiveness, actual TV audio and older WebView caption preferences remain untested. Stop for owner visual review before extending this pilot or making a production release.

---

# Historical UI/player checkpoint — 5 December 2026

**PUBLISHED:** [v3.14.0](https://github.com/Skyspiriit/Amin-Live-TV/releases/tag/v3.14.0), original package/code **23**, original certificate, release source **`235725a`**. APK **4,630,657 bytes**, SHA-256 `00bc69504dbb106749e445e24161781fb6466baaec8d3cfd9429e7a799b0afb5`. Separate installable development APK **5,761,546 bytes**. [Structured delivery/limits](releases/v3.14.0-verification.json).

The original **3.13.0** fetched the real public release and displayed **«نسخهٔ v3.14.0 آماده است · برای نصب OK را بزنید»**. Its update action installed 3.14.0 on the named disposable emulator. Independent original-key instrumentation then verified the exact 91.25-second bookmark, IDs, viewing/history, documentary history and preferences. An ADB query timed out during the installer transition, so package/data verification was performed separately; precise system-confirmation observation is not claimed. **No family-device access/install occurred.** Remaining acceptance: functioning real YouTube embeds/resume/end/captions, physical ARMv7 performance/readability/audio and the family's actual updater check. No new major phase started.

Release, main-merge and final tag workflows are green. The duplicate tag build's first 720p attempt failed the existing search-clear assertion after a renderer warning; its unchanged rerun passed all 22 tests. Do not hide that intermittent result or claim its cause was proven. Repeated occurrences need focused input/focus diagnostics; no released code/tag changed. The private signed harness was uninstalled from the disposable emulator, which was then stopped.

Branch `feature/cinema-fullscreen-314`, baseline published `main` `1a21800`, candidate **3.14.0/code 23**, [PR #9](https://github.com/Skyspiriit/Amin-Live-TV/pull/9). Implemented the owner's three structural UI/player corrections. See [design, preservation and verification](cinema-player-3.14.md) and [actual screenshots](cinema-player-gallery-3.14.md). 43 JVM tests/variant, zero lint errors, exact catalogue preservation and seven audit tests passed. Corrected **22-test API 34 regressions passed at 1080p and 720p**; final native edge tests passed at both sizes, with actual 4:3 A/V, transient controls, a real 26.5-second pause, source-dialog focus and Back. Actual licensed widescreen film decode/capture also passed. [Cloud run 47519942618](https://github.com/Skyspiriit/Amin-Live-TV/actions/runs/47519942618) passed both **22-test API 30** resolutions, build/unit/lint and 13 backend regressions on application commit `74e9af5`; later edits are tests/evidence only. An initial old-label assertion and real channel-key regression were fixed; checks were not suppressed.

**Signed original-app upgrade passed:** published v3.13.0/code 22 → original-key 3.14.0/code 23 on a named disposable emulator, preserving the exact **91.25-second** synthetic episode bookmark, IDs, viewing/history, documentary history and preferences. Candidate APK **4,630,533 bytes** (~10.4KB growth), no native libraries or new runtime dependency, ARMv7-compatible by packaging. Public release verification follows after merge/publication.

**Do not claim real YouTube acceptance:** sampled Hezartou/Shahrzad/Gol-e Sang embeds returned error 150 on the emulator, including original-signed identity. Hezartou also failed on the old 3.13.0 player, and Google's own reference video failed under the original identity. This is a returned embedding/environment limitation, not proof every source is broken or newly regressed. Actual YouTube resume/restart/end/next/caption rendering was therefore not verified; opt-in tests and explicit limitation remain. No restriction bypass or catalogue mutation. Physical Xiaomi, low-end ARMv7 performance, audible TV output and family auto-update confirmation remain pending. The owner authorises normal publication, but **no family-device connection or install**; no catalogue, VPN, Player or caption-backend edits.

Final refinement: the larger home cards initially increased software-emulator drawing cost. Commit **`5d77043`** makes their 1.035× gold focus immediate, avoiding repeated texture animation. Same-emulator final observations: startup median 2127→2322ms, idle PSS 53182→55049KiB, key acknowledgement P90 14.09→30.51ms, frame P95 34.88→35.04ms, sampled focus frames 598→50. Key acknowledgement is slower, not hidden; no 60fps/physical claim. Final 10-test local visual/navigation set and [all final cloud checks](https://github.com/Skyspiriit/Amin-Live-TV/actions/runs/47522838826), including **22 TV checks per API30 resolution**, passed. PR #9 merged as **`ad461af`**, identical to the tested tree; documentation-only handoff follows before the final clean original-key build/publication.

---

# Original-app release checkpoint — 5 December 2026

**PUBLISHED:** [v3.13.0](https://github.com/Skyspiriit/Amin-Live-TV/releases/tag/v3.13.0), code **22**, original package `com.enigma.aminlivetv` and certificate `ce108d…b3d`, on 5 December 2026. Owner-authorised release PR #8 was merged as `2d01d67`; the tag points to that source. This includes tested cinematic/P1A/Golden/P1C components, without unrelated PR #2 series/cloud-interface changes. The two unfinished live-caption controls are debug-only; normal viewers receive the tested UI/search/source improvements without an unavailable translation setup flow.

The original signing key/password were found in the pre-existing private local signing setup and remain local. Historical GitHub signed-release jobs failed because signing secrets were absent; previews were not discoverable as updates. The release workflow can now verify an already-published, locally signed original APK instead of failing its missing-secret step. It still supports cloud signing when separately configured. Public APK verification enforces the original certificate, package, numeric version, increasing code, non-debuggable flag and ARMv7-compatible packaging. A separate opt-in original-key instrumentation source set verifies saved data across an actual original-app upgrade on a named disposable emulator; its test APK is never published.

Release status and evidence: [v3.13.0 notes](releases/v3.13.0.md), GitHub release page and release PR. Publication is authorised; installation/access to the physical family box is **not**. Catalogue revision 13 and Iran International exclusion remain byte-for-byte unchanged. No paid services or new key storage.

Final delivery proof: the unchanged old original **v3.9.2** fetched the real public GitHub release, downloaded/verified it and displayed **«نسخهٔ v3.13.0 آماده است · برای نصب OK را بزنید»** on the disposable API 34 TV emulator. The app's update action installed code 22. Post-install instrumentation confirmed the seeded viewing/history, exact 91.25-second episode bookmark, documentary history and intro settings survived; theme migration passed. One UI-hierarchy polling command timed out during the installer transition, so installed-version/data validation was completed separately. Release PR CI passed both 21-test API 30 resolutions after an emulator-startup-only retry; both 21-test API 34 local resolutions, 43 JVM tests per variant, 13 backend tests and lint passed. The tag's signed-release verification job is green. Public APK **4,620,109 bytes**, SHA-256 `f07dc4f1de05641808a35f5617f3717f7de42aa2527211165fdf9144ffa42eef`. [Structured delivery evidence](releases/v3.13.0-verification.json). No physical device/install claim.

---

# Previous checkpoint — P1C live-caption components, 4 December 2026

Branch **feature/live-persian-news-subtitles**, preview **3.13.0/code 22**, separate **com.enigma.aminlivetv.captions.qa**, stacked on Golden `28f122f` / PR #6. P1A/P1B are inherited without merging their PRs. Main `5b5da3f`, revision 13 and the Iran International exclusion remain intact. No production key, stable tag/release, catalogue publication or family-device connection/installation.

Implemented real off-device English ASR/Persian translation using pinned local Faster-Whisper/NLLB, timestamped HLS ingestion, bounded paired TLS caption transport, Keystore-protected runtime pairing, programme-clock synchronization and the native large Persian overlay. Captions are off by default, only available for the two native news IDs, accessible from Menu/Caption key and cancelled on source/channel/Back/app stop. Existing player/audio/failover/YouTube subtitle policy and viewing stores are preserved. No new Android runtime dependencies.

**Actual owned-media end-to-end pass:** real models → pinned TLS → playing Media3 video → Persian text, both allowlisted IDs; pause/resume, remote toggle, channel clearing, Back cancellation, wrong-pin rejection, caption-only outage and recovery. Synthetic English speech/test pattern is visibly labelled as test media, **not broadcaster news**. Six render samples measured 4.47–9.18s content-to-production and about 22.5s content-to-display, including the unchanged live player's buffering. The 3–8s total target is not met. Three PSS samples per state had medians 74,885→80,912KiB (short x86-emulator trial, not physical ARM memory). Source mismatch/duplicate/order/expiry behavior is separately unit-tested.

**DW:** official HLS actually decoded live video/audio from Portugal on the API 34 TV emulator. **France24:** legacy official-domain feed failed on HTTP downstream media; the current site uses YouTube. No separate permitted broadcaster ASR/translation input has been established; live caption acceptance remains blocked and no source is added to production. Recorded YouTube caption behavior is untouched. ModelScope/FunASR/Qwen were evaluated from primary documentation, not falsely reported as benchmarked or permanent free GPU hosting.

43 JVM tests per variant, 13 backend tests, 21 TV checks at each of 1080p/720p, both lint variants and the bounded source/catalogue checks passed and are recorded in [P1C verification](p1c/verification.md), together with the APK comparison. Backend installation, model limitations/licences, secure pairing and €0 API-fee/always-on-computer operation are in [backend setup](../backend/live-captions/README.md).

**P1C is not DONE.** Remaining gates: permitted live audio, a compatible France24 source, owner-approved reachable hosting, latency/real-news quality work and separately approved physical Xiaomi tests. Stop at this review checkpoint; do not turn a successful owned-media test into a live-news claim.

Cloud follow-up: the first P1C Actions build exhausted its bounded retries on Maven Central HTTP429 dependency downloads; backend tests passed. GitHub builds now consult Google's documented public Central cache before Central, retaining exact versions and normal local repositories. A representative failing Netty JAR matched the already-tested local dependency byte-for-byte; see [cache evidence](p1c/build-download-cache.json). No account, paid service or APK/runtime change. Final cloud outcome/artifact is attached to PR #7.

---

# Previous checkpoint — P1B Golden Cinema, 4 December 2026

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
