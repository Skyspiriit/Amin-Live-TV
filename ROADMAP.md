# Amin Live TV — Development Roadmap

Last reviewed: 2026-12-06
Repository: `Skyspiriit/Amin-Live-TV`  
Published original-app baseline: **3.14.0/code 23**; remote catalogue **revision 13**, unchanged. Owner-authorised publication completed on 5 December from source `235725a`, using the original package/certificate. The old original **3.13.0** detected, downloaded and installed the real public update on a disposable emulator; saved-data verification passed afterwards. See [release notes](docs/releases/v3.14.0.md) / [delivery evidence](docs/releases/v3.14.0-verification.json). The family device was not accessed or updated. Physical QA and real YouTube acceptance remain open; live-caption setup stays development-only.

> This file is the source of truth for future development priorities. The README explains the released product; release notes and verification reports document what was actually delivered. **Planned does not mean implemented.** Update this roadmap when a task starts, is blocked, or has passed its acceptance tests.

## Product direction

### Active owner-authorised UI/player correction — 3.14.0

**PUBLISHED:** original APK **4,630,657 bytes**, SHA-256 `00bc69504dbb106749e445e24161781fb6466baaec8d3cfd9429e7a799b0afb5`; development APK **5,761,546 bytes**. Final source/runtime CI: [47522838826](https://github.com/Skyspiriit/Amin-Live-TV/actions/runs/47522838826), all checks passed. The old client's ready message and actual data-preserving update passed on the emulator. One installer-transition ADB query timed out; independent package and original-key data checks then passed. No precise system-confirmation-screen capture or physical-box update is claimed. Owner checks her box's updater next; no family installation is authorised here.

Implemented on `feature/cinema-fullscreen-314` / PR #9 from published `1a21800`: illustrated home collection layouts, compact series detail plus separate chronological episode grid, and true fullscreen video with three-second native overlays. Added native pause/watchdog handling while retaining channel-key direction, source failover and subtitle defaults. Catalogue revision 13, identity and stores remain unchanged. The owner explicitly requests normal signed publication after checks, **without family-device installation/access**. 43 JVM tests/variant, zero lint errors, catalogue/audit checks, 22-test API 34 regressions at both sizes, final native playback edge tests and actual original-key 3.13→3.14 data-preserving upgrade passed. Cloud run 47519942618 passed both 22-test API 30 resolutions. Real YouTube tests were blocked by returned error 150 on old/new players and Google's reference video; actual YouTube resume/end/captions remain unverified. See [3.14 evidence and limitations](docs/cinema-player-3.14.md) / [screenshots](docs/cinema-player-gallery-3.14.md). Candidate APK ~4.63 MB; no added runtime dependency/native library, API26/ARMv7 eligibility retained. Physical ARMv7 performance, TV readability/audio and the family's actual updater remain open. This current request supersedes historical preview-only stopping points below.

A reliable, simple, Persian-language Android TV app for family use, particularly on a low-resource **32-bit ARMv7 Xiaomi TV box**, with large remote-friendly controls and a consistent visual identity inspired by Amin Player. Offer legitimate, free, independently verified live channels and official recorded content. Keep the existing app stable and its catalogue remotely maintainable.

**Non-negotiables**

- Preserve the stable package ID, app signature, user data, favourites, history, Continue Watching, episode progress and existing channel/programme IDs.
- Prefer a validated `channels.json` revision over an APK update **when the existing parser/player already supports the change**. Never assume a catalogue-only update can deliver a new schema feature.
- Use authorised live streams through Media3 and official YouTube content through the current IFrame player or its official-app fallback. Never scrape protected playback tokens, bypass DRM or embedding restrictions, or publish pirated feeds.
- Prioritise **Portugal** for source availability and functional testing. Iran/VPN conditions are a distinct later verification step, not a basis for claiming a channel works now.
- Never install or update the family's box, or overwrite an existing installation, without explicit permission. Keep work on a development branch until checked.
- Distinguish code review, static validation, emulator playback and **physical Xiaomi playback** in every report. Only label a source verified after the required real playback evidence.
- Keep the APK lightweight; preserve remote/D-pad focus, Persian RTL readability, and compatibility with `armeabi-v7a`.

## Status legend

- **DONE:** implemented and documented in an existing release.
- **NEXT:** the immediate work queue; not yet complete.
- **PLANNED:** approved direction, not yet scheduled or implemented.
- **DEFERRED:** explicitly outside current scope.

## Completed baseline (do not redo)

| Feature | Status | Evidence |
| --- | --- | --- |
| Home screen redesign, themes, intro, and Continue Watching | DONE — 3.9.1 | `docs/releases/v3.9.1.md` |
| Single Sports grid with official match/replay collections and Persian Chess | DONE — 3.9.2 | `docs/releases/v3.9.2.md` |
| Sports catalogue revision 12: 14 collections, 49 reviewed videos | DONE — Portugal emulator checks only | `docs/sports-sources-2026-11-24.md` |
| Official YouTube playback, fallback and Persian subtitles for eligible recorded content | DONE — existing behaviour | `YouTubePlayer.kt`, `SUBTITLES-3.4.md` |

**Known limitation:** 3.9.2's expanded Sports playback has **not** been validated on the physical Xiaomi box. The 24 November Portugal emulator check is not a physical-device test or a permanent availability guarantee.

## P0 — Verify the existing release before expansion (NEXT)

1. With explicit owner approval, test 3.9.2 on the **physical 32-bit Xiaomi Android TV box** in Portugal. Do not interrupt the existing installation while it is being used; protect saved user data and signing compatibility.
2. Verify Sports live streams, at least representative entries from the newly curated YouTube collections, Persian Chess, remote navigation, player fallback, subtitle behaviour on recorded videos, return from playback, and Continue Watching.
3. Record working/broken sources separately; check any failures against connection-wide issues and regional restrictions before changing catalogue status.
4. Confirm APK size, smooth browsing and acceptable playback/memory use on this hardware.

**Done when:** a dated physical-device verification report exists, with explicit pass/fail/unverified results and no regression to existing viewing flows.

## P1 — Enrich the content catalogue (PLANNED)

- Continue expanding **one unified Sports grid**: real native live TV first, then verified official complete matches, events and replays, including Chess. No Sports sub-tabs or highlights-only feeds represented as full programming.
- Expand worthwhile **documentary, wildlife, nature, science, film and series** selections from official, legitimately available sources. Avoid short clips, duplicates, unavailable, paywalled, login-restricted or non-embeddable videos.
- Verify availability from **Portugal** and actual playback via the app's intended player; separate regional availability from player compatibility. Record source attribution, check date and any content-rights limitations.
- Maintain stable IDs, the existing catalogue schema and previous-client compatibility. Review and validate each proposed revision before publishing; keep failed or removed channels traceable rather than silently deleting them.
- Retain the current Persian subtitle preference for eligible recorded non-Persian YouTube videos, including Arabic recordings **only where YouTube exposes suitable caption tracks**. Do not promise subtitles when there are none.

**Done when:** accepted entries are individually reviewed, play through the approved player in Portugal, have no broken navigation, and the catalogue validator plus relevant app tests pass.

## P1A — Mahvareh Online live-TV discovery and usability (implemented in development; rollout pending)

**4 December checkpoint:** global live search, explicit bounded alternative selection and the off-device audit are implemented on `feature/p1a-live-discovery-search`. 36 tests per variant, seven audit tests, zero lint errors, 15 API 34 TV checks per resolution and six real Portugal A/V passes are recorded. The 5.64 MiB isolated preview is ARMv7-compatible by packaging. TRT World and a Sport 1 alternative are proposals only; other rejected/unverified sources and physical-device blockers are listed in [P1A verification](docs/p1a/verification.md). No production catalogue revision, stable release or family-device update.

The requirements below remain the acceptance/rollout contract.

**Reference reviewed 2026-12-04:** `mahvareh-online/mahvareh-online.github.io` (notably `docs/app/data.js`, `docs/tv/app.js`, `docs/tv/index.html`) and upstream `mahvareh-online/mahvareh-online`. This is a **source of candidate feeds and UX ideas**, not an authorised mirror or a drop-in replacement for our architecture. Their browser TV app is static, remote-driven, and reads country/language M3U feeds. The initial reference review did not verify playback. This P1A checkpoint independently tested only the small dated batch linked above; its results do not validate the rest of the upstream catalogue.

**Goal:** Improve *reliable* live-channel discovery and navigation in the existing Amin TV while keeping its native Media3 player, health monitor, Persian-language UI and family-friendly focus. Do not equate catalogue quantity, an HTTP 200 probe, or a displayed channel card with successful TV playback.

### A. Source discovery and review

1. Build an **off-device, bounded audit tool/report**, with no new Android dependency, to compare existing channel IDs/names and known sources against the reference project's public playlist inputs:
   - `iptv-org` Persian/language/country M3U feeds, especially relevant Persian and international news/entertainment channels;
   - Persiana playlist used by the reference project;
   - DarkNama/FaTv collections, where the independently published source and usage terms can be validated.
2. Use primary source URLs/official broadcaster pages for attribution; do not make a running app dependent on Mahvareh Online's GitHub Pages JavaScript or copy its generated catalogue blindly.
3. Build a reviewable candidate report (JSON/Markdown/CSV as convenient) with: channel name, stable existing ID or proposed ID, original source, canonical broadcaster, stream URL (redacted if credentials/tokens), stream type, status, Portugal test date/time, playback evidence, duplicates, rights/availability caveats, and proposed action: **existing-channel fallback / new candidate / reject / investigate**.
4. Deduplicate by stable channel identity as well as URL. Preserve all original channel IDs and existing stream priority. A discovered alternative may become a lower-priority source only **after** it is permitted and **actually decodes video with audio** under the intended Media3 playback path in Portugal. Check reasonable duration, not just HTTP status.
5. Reject paid, stolen, token-harvested, geoblock-bypassing or clearly unauthorised streams; no DRM defeat or unlicensed retransmission. Links labelled verified by third parties remain **unverified by Amin TV** until independently tested.
6. Do not mass-import worldwide playlists or expose hundreds of broken/dead tiles. Prefer a small batch of reliably working Persian/live-news channels and meaningful alternatives for existing failures.
7. For catalogue edits, preserve existing channel/programme identity and old-client compatibility, source attribution and exact ordering. Increment `channels.json` revision only when publishing an approved validated change.

**Acceptance:** reproducible source-audit utility, dated review report, and a *separate proposed catalogue diff*, with independently tested sources, duplicate counts and clear rejected/unverified entries. Never auto-publish the findings.

### B. Global live-channel search

1. Add simple, **D-pad accessible** search across existing live-channel records from all categories, including Persian and Latin spellings, using bounded in-memory search; do not require a web service or new scraped catalogue at runtime.
2. Respect Persian RTL and readable typography from several metres away. Search focus, Android TV keyboard, OK, Back and category return must be predictable. No interference with existing category tabs, channel switching, player focus or Continue Watching.
3. Results should include only items eligible under the **existing visibility/health rules**; do not make known unavailable channels playable merely because they match search. If no results, show an understandable Persian empty state; clear/back restores previous focus and category.
4. Use current icons/cards, existing theme and accessible focus highlight; avoid redesigning home screen or an additional heavyweight UI framework.

**Acceptance:** emulator remote-key tests for entering, typing, filtering, clearing and exiting search, RTL/English searches, empty states, visibility policy, and regression tests on existing navigation.

### C. Manual backup-source selection on failure

1. Preserve and prefer the existing **automatic source failover** and `ChannelMonitor` /`StreamProbe` logic. Add a lightweight **«منبع دیگر» / «امتحان منبع دیگر»** action in a relevant failure/player surface **only for channels with multiple permitted configured sources**.
2. Display user-friendly choices with no private tokens or raw technical URLs; move to an alternative source only when the viewer explicitly selects it, or reuse the existing automatic failure behaviour.
3. Maintain actual playback validation and ensure an HTTP 200, manifest response or a source label is never portrayed as successful decoding. Handle timeout, exhausted sources and disconnected internet gracefully; do not create an infinite cycling loop.
4. Preserve successful-source preference, next/previous channel, player Back, and history/health logic. Log only non-sensitive diagnostic categories; do not expose credentials in UI/logs.

**Acceptance:** tests for channels with 0/1/multiple alternatives, alternative failures/success, disconnect/reconnect, remote actions and no regression of current automatic failover.

### D. Architecture and operational constraints

- Keep **Media3 for native HLS/DASH**. Mahvareh Online self-hosts `hls.js` to avoid filtered CDN dependencies in a browser; **we do not need to import `hls.js`** into the native Android TV player. Review this lesson only if a real external JavaScript CDN dependency exists in our existing web surfaces.
- Their static TV web app supports remote navigation and favourites; borrow *design principles* only. Maintain Amin TV's native APK, local user state and existing health monitoring.
- Verify permissions/licences before copying any third-party code or data. Treat source URLs and M3U text as untrusted input.
- Prefer changes in two reviewable parts: **(1) offline discovery/report + candidate catalogue diff** and **(2) search/manual-source-selection Android changes**. Keep development on a branch; **no unapproved production catalogue publication, stable APK release, or installation on family's box**.
- Record independent Portugal tests (including date, actual media decode, and device type), ABI/size changes, Gradle tests and remaining physical Xiaomi checks. Do not claim real-device coverage from emulator results alone.

**Priority within this work:** source audit + candidate report first; then implement search; then manual fallback. If full physical-device verification of 3.9.2 is not authorised/available, proceed safely with emulator-based development and record P0 as open rather than blocking all work.

**Done when:** reviewable report and tested candidate sources exist, search and manual fallback pass meaningful emulator tests, and an ARMv7-compatible development APK is built without changes to the installed family application. Mark production rollout complete only after explicit approval and relevant physical-box checks.

## P1B — Golden Cinema / Cinematic Art Deco visual refresh (IMPLEMENTED IN DEVELOPMENT; acceptance pending)

**4 December development checkpoint:** native Golden Cinema is implemented on `feature/golden-cinema-ui`, version 3.12.0/code 21, stacked on P1A `4eca2c9` / PR #5. Shared gradients/stepped frames, expressive vectors, 1.035x/180ms reduced-motion-aware focus and Persian text spacing cover home, grids, Settings, existing search/source controls and playback UI. Approved main catalogue revision 13 is carried byte-for-byte, preserving the concurrent owner exclusion. Player engines, stores, intro, theme tokens, production identity/signing and updater are preserved.

**Recorded local checks:** 36 JVM tests in each variant, seven audit tests, both lint variants with zero errors, and 19 API 34 TV checks at each of 1080p/720p passed. Clean QA APK 5720586 bytes, minimum API 26, no packaged native libraries; matched growth 10341 bytes. Startup median 2357→2594ms, idle PSS 59826→62913KiB, focus P90 36.18→35.92ms, frame P95 50.57→57.98ms. These are software-emulator observations, not physical Xiaomi results.

See [dated checks and matched performance](docs/golden-cinema-verification.md), [before/after gallery](docs/golden-cinema-gallery.md) and [implementation](docs/golden-cinema-design.md). An isolated ARMv7-compatible development APK is prepared for review. **Full P1B is not DONE:** owner visual approval and real low-end ARMv7 acceptance remain open. No Xiaomi connection/installation is permitted by the current task; earlier QA permission does not apply. No stable release or catalogue publication.


**Approved direction: 2026-12-04.** The current buttons and navigation feel too plain. Create a distinctive, expressive, richly styled **cinematic Art Deco** identity inspired by Amin Player, with the warmth and glamour of an old theatre. The owner explicitly **does not want minimalist/flat buttons**. This is a focused visual/interaction improvement, **not** a player, catalogue or architectural rewrite.

### Visual language

1. **Buttons and category tiles:** use layered charcoal/bronze surfaces, carefully restrained bevelled depth, elegant thin gold framing, subtle upper-edge light, warm gradients and finely drawn geometric Art Deco accents. Rich, artistic and tactile, but not visually noisy. Avoid generic Android rectangles, generic material buttons or overly flat monochrome cards.
2. **Focused state:** the currently D-pad-selected control must be immediately obvious from several metres away: bright gold outline + gentle warm glow + slight enlargement (target ~1.03–1.05x, subject to avoiding clipping). Do **not** use gold glow indiscriminately on every tile. Ensure contrast without relying on motion or colour alone.
3. **Motion:** light, reversible, GPU-friendly focus transitions, target roughly 150–200 ms (or instant when reduced motion is enabled). No continuous particles, expensive blur, real-time shaders, full-screen compositing, animated wallpaper, looping videos or texture-heavy effects.
4. **Typography:** beautiful Persian RTL typesetting, preferably a bundled/licensed lightweight subset of Vazirmatn if practical; larger readable labels for elderly viewers, strong white or warm ivory primary text and gold secondary accents. Support long titles and Persian/English mixed text without awkward truncation.
5. **Iconography and personality:** coherent and expressive artwork for `پخش زنده` (classic television), `فیلم و مستند` (cinema/reel), `سریال‌ها` (classic archives), `جست‌وجو` (discovery), and `تنظیمات`. Prefer small vector drawables over large bitmaps. Retain the current logo, gold-forge intro and its sound unless specifically approved otherwise.
6. **Screens to cover:** homepage top menu and category buttons, category/channel tiles, tabs/chips, focus and selected states, settings actions, search UI if implemented, playback controls and failure/retry/source-choice buttons. Do not change information architecture or category order. Preserve existing selectable theme options; the Golden Cinema look should be coherent in the default theme without forcibly overwriting other saved theme preferences.

### Xiaomi ARMv7 performance and accessibility gate

- Primary target: **existing low-memory 32-bit Xiaomi Android TV box**, Android TV 8+ support and `armeabi-v7a`. No new large graphics framework, web wrapper or native dependencies simply for ornament.
- Prefer Android native drawable shapes, small vectors, precomposed static assets, and inexpensive scale/alpha/elevation transitions. Avoid per-frame object allocations and image decoding during focus changes. Avoid overdraw and clipping of focus rings.
- Capture **before/after** evidence on the same emulator/hardware configuration: cold-start time, navigation responsiveness/focus transitions, frame pacing/dropped frames (where measurable), memory consumption and APK size. Define and document realistic measurement methodology; no unmeasured "60 FPS" claims.
- Require no materially worse startup, memory or navigation responsiveness, no focus loss, no increased player buffering and minimal APK growth. If a rich visual element degrades low-end performance, simplify or disable that element while retaining the artistic appearance.
- Keep text readable from approximately 2–3 metres. Support Android reduced-motion setting; a clearly visible non-animated focus state is mandatory.
- Work on an isolated feature branch; do not install on the mother's device or modify a production release/canonical `channels.json` without owner permission. Test in Android TV emulator first; label physical Xiaomi tests **NOT TESTED** until actually run with approval.

### Non-regression and acceptance

- Do not change: `com.enigma.aminlivetv` package ID, signing identity, update mechanism, programme/channel IDs, catalogue parsing/ordering, Media3/YouTube playback, remote key semantics, Persian subtitle behaviour, Continue Watching, favourites, series episode progress, source health checks/failover or privacy controls.
- Verify visual focus and navigation across home, grids, category tabs, settings, playback, Back, OK, Up/Down/Left/Right; include mixed-script and long Persian text scenarios. Check accessibility and saved-theme persistence. Use screenshots or short emulator captures for review.
- Run relevant unit tests, lint, debug builds and an ARMv7-compatible development APK; compare APK size and performance to a baseline. Produce dated visual evidence, measured results, explicit untested items and a rollback path.
- **DONE only after** an expressive cinematic UI passes meaningful emulator tests and owner-approved low-end device verification. A successful build alone is insufficient. Do not publish a stable release without explicit approval.

**Sequencing:** The visual branch may proceed independently of P1A source discovery. If P1A search/manual-fallback UI lands first, style those controls in the same visual system; otherwise avoid speculative edits to non-existent controls. Avoid combining a large functional/catalogue rewrite with this visual change.

## P1C — Persian live captions pilot for two English news channels (components implemented; live acceptance blocked)

**4 December development checkpoint:** `feature/live-persian-news-subtitles` is stacked on Golden `28f122f`, preserving P1A/P1B and the exact revision-13 catalogue. Real pinned local Whisper/NLLB inference, bounded timestamped HLS audio ingestion, paired/pinned TLS transport, Android Keystore storage and a native RTL overlay/remote toggle are implemented. An authorised owned-speech HLS trial exercises both allowlisted IDs; this is explicitly **not live DW/France24 translation**. DW's official HLS independently decodes video/audio in Portugal on the emulator. France24's legacy feed fails the existing cleartext policy; its current official page embeds YouTube. Permitted broadcaster ASR/translation input has not been established, so no production source or working-looking live placeholder is published. See [P1C verification](docs/p1c/verification.md) and [backend setup/costs](backend/live-captions/README.md) for measured timing, checks, APK and remaining gates. No family-device access or stable release.

**Requested 2026-12-04.** Limit this experimental feature strictly to **DW English (`dw-english`)** and **France 24 English (`france24-english`)**. Both channel IDs are already in the current catalogue but have no verified native stream yet; their official live pages or official YouTube broadcasts are candidates, **not demonstrated embedded playable sources**. Do not silently add an unverified stream as `verified`.

**Objective:** optional near-live Persian captions over a running English-language TV news programme, with the original sound unchanged. This is **speech recognition + translation + subtitle overlay**, *not* synthetic Persian voiceover and not a replacement for existing recorded-video YouTube captions.

1. **First verify live sources from Portugal** through Amin TV's intended player. Prefer an authorised broadcaster-provided native HLS/DASH source that Media3 can render with audio; otherwise investigate official YouTube embedding, but note that the current YouTube IFrame API does **not** expose decoded audio samples or translated caption text to Amin TV. If no permissible audio/caption source is available, mark that channel blocked rather than claiming success.
2. **Off-device processing:** feed authorised live audio (or a provider-authorised live caption source) to an ASR service, then translate incremental English transcripts to readable Persian. Test ModelScope/FunASR/other viable services against actual endpoint capabilities, rate limits, streaming behaviour, credentials, cost and availability; **ModelScope's free notebook is not guaranteed to be an always-on realtime GPU server**.
3. **Transport:** use a narrowly scoped secure caption service producing ordered, time-stamped subtitle events; implement bounded buffering, retry/timeout, cancellation on channel change/Back and no collection of private user activity. Keep credentials and billing keys out of the APK. Avoid retransmitting third-party programme audio without permission.
4. **TV rendering:** native Persian RTL overlay with clear large text; toggle labelled `زیرنویس زنده فارسی` shown **only** on the two enabled channels; off by default. Allow the viewer to turn it off immediately. Retain the original audio, no audio ducking. Hide stale captions after connection loss and indicate a short, readable `زیرنویس در دسترس نیست` state rather than freezing incorrect text.
5. **Timing:** aim for roughly 3–8 seconds end-to-end delay as a **design target only**; measure actual transcript lag, translation latency, dropped/duplicated captions, reconnection time and readability in a controlled trial. Differentiate live-capture delay from stream player latency.
6. **Resource limits:** the old 32-bit Xiaomi TV box only receives and draws caption text. No local ASR, translation model, Python, notebook, new heavy SDK, or media transcoding on the device. Preserve ARMv7, low memory, remote keys, existing Media3/YouTube playback, local viewing state and catalogue health rules.
7. **Testing:** start with a short, approved live-source pilot for DW English; add France 24 only if the workflow is repeatable. Run emulator remote/focus/offline tests, memory/APK comparison and a documented real end-to-end caption session. Physical Xiaomi tests require explicit owner approval.
8. **Release gate:** do not ship a user-facing toggle that merely shows placeholder text or silently depends on a stopped notebook. No stable APK or unapproved installation on the family box. Do not mark DONE without actual playable source, authorised audio input, translated captions and measured timing.

**Remaining live-acceptance blockers:** establish permitted DW audio/translation use and a matching reviewed native source; find a currently working permissible France24 native/audio path without YouTube extraction or weakened cleartext policy; arrange owner-approved reachable hosting and physical ARMv7 QA. Local inference needs no paid API/quota, but the computer must remain on. Owned-media content-to-display measured about 22.5 seconds, not the 3–8 second target. P1C is not DONE and no family installation is authorised.

## Channel catalogue preference — 2026-12-04 (DONE in revision 13)

At the owner's request, **`iran-international` must not appear in Amin TV's channel list**. Catalogue revision **13** retains its stable ID for compatibility but sets `streams: []` and `status: "unavailable"`; the editorial note explicitly distinguishes removal by preference from an assertion about the broadcaster's operational status. Do not automatically re-import this channel from IPTV-org, Mahvareh Online, Persiana, DarkNama, or any future discovery tool without explicit owner approval. Preserve this exclusion in all future catalogue revisions and source-audit reports.

## P2 — Optional off-device yt-dlp discovery assistant (PLANNED; not implemented)

**Purpose:** help maintainers discover and review new **official** content faster. It is a research / catalogue-maintenance tool, **not a new playback engine**.

1. Prototype a small script/tool on a developer computer or CI runner that uses `yt-dlp` metadata extraction **without downloading media**. Do **not** install Python, `yt-dlp`, or an associated runtime in the Android TV APK.
2. Examine authorised sports, documentary, wildlife, nature, science, film and series YouTube sources. Produce a bounded candidate report with stable video ID, title, uploader, duration, upload date, playlist/channel, available formats and caption-language metadata where available.
3. Prefer full-length programmes, complete matches and event replays. Filter duplicates, Shorts, highlights, trailers and unconfirmed material; explicitly label uncertain entries for manual review.
4. **Do not conflate dates:** a YouTube upload timestamp is not proof of when a video link was added to another website. Do not fabricate first-seen/added dates.
5. Check source legitimacy, relevant rights, **Portugal availability** and actual playback in the official YouTube IFrame player. Metadata-only or extracted stream URLs do not prove embed compatibility. Do not bypass DRM, geographic controls or owners' embed settings.
6. Produce a **reviewable proposal**, not an automatic publication: stable YouTube IDs / official playlist references and a suggested `channels.json` patch. Never add transient signed media URLs.
7. Require human approval before catalogue publication; preserve all existing IDs, ordering and source attribution; increment the revision only for validated published changes.
8. Run `node scripts/validate-sports-catalogue.cjs` for relevant Sports changes and appropriate Gradle checks. Keep the existing Media3 native player and official `YouTubePlayer.kt` subtitle/auto-translation logic unchanged.

**Acceptance:** a documented prototype with candidate report, reproducible checks, and an optional reviewed catalogue patch; **no change in ARMv7 APK size or player behaviour**. Log which links were actually tested and which remain candidates.

## P3 — TV usability and content polish (PLANNED, after source stability)

**5 December 3.14 checkpoint:** owner-requested home/series/fullscreen fixes implemented and merged via PR #9. Final runtime `5d77043` passed 43 JVM tests/variant, zero lint errors and all **22 API30 TV checks at each resolution** ([CI](https://github.com/Skyspiriit/Amin-Live-TV/actions/runs/47522838826)). Actual native 4:3 and licensed widescreen A/V, remote controls/Back/source focus, pause/watchdog and a signed 3.13→3.14 data-preserving emulator upgrade passed. Home-card focus is now immediate to reduce drawing work: software frame P95 34.88→35.04ms with 598→50 sampled frames; key acknowledgement P90 14.09→30.51ms, startup 2127→2322ms, PSS 53182→55049KiB. These are bounded software observations, not physical acceptance/60fps. Original APK ~4.63MB, API26/no native libraries, ARMv7 eligible by packaging. Existing catalogue unchanged. **Real YouTube resume/end/captions and physical Xiaomi performance/readability/audio/updater remain open**; returned embedding error150 affected old/new/reference videos. See [full evidence](docs/cinema-player-3.14.md).

CI follow-up: the duplicate 3.14 tag build had one 720p search-clear assertion failure (`irib` remained); an unchanged rerun passed 22/22, with all final release/main/tag jobs green. Preserve this intermittent check in the evidence. If it repeats, collect window/IME/focus state rather than merely extending sleeps or retrying until green. No released APK/tag change was needed.

- Improve remote focus, long Persian titles, legibility at a distance, loading feedback and empty/error states **only where a real issue is confirmed**.
- Maintain the Amin Player-inspired gold visual identity without major redesign or unnecessary animation.
- Continue reducing dead tiles and duplicate content while keeping catalogue history stable.

**Done when:** a focused change passes remote-navigation and regression tests on the Android TV emulator and, when relevant, the physical Xiaomi box.

## P3A — UI/UX Pro Max guided design pilot (PUBLISHED in original v3.15.0)

**Publication/auto-update confirmed:** [normal original-signed v3.15.0](https://github.com/Skyspiriit/Amin-Live-TV/releases/tag/v3.15.0), code 24, source `2492225`, APK **4,641,945 bytes**. Public download matches the tested SHA-256 and original certificate. The family's existing **3.14.0/code 23** automatically downloaded/verified the release after app restart and displayed its ready-to-install banner. **No installation was initiated; installed version and install timestamps remain unchanged.** Release-head cloud checks and signed-release verification passed. See [final verification](docs/releases/v3.15.0-verification.json). Physical new-version performance/remote/audio acceptance follows the owner's update; do not install on that box without a new instruction.

**Release authorization — 6 December:** owner approved normal publication as **3.15.0/code 24** and testing the existing physical app, but **no installation/update on the family box**. Baseline physical Xiaomi is Android 11/ARMv7 running 3.14/code 23; official France 24 YouTube and native Maah TV playback, D-pad/control/Back input were checked. This does not constitute new-feature testing on that hardware. Original-key 3.14→3.15 upgrade/data preservation passed on the disposable emulator (91.25-second bookmark and history/preferences retained). Signed candidate is **4,641,945 bytes**; original certificate and revision-13 catalogue match. Publish a correctly named normal release for the installed updater, then check notification without accepting installation. See [current release checkpoint](docs/DEVELOPMENT_STATUS.md) and [release notes](docs/releases/v3.15.0.md). The preview's former no-release gate below is historical; physical new-version/performance/audible-output acceptance remains pending until the owner updates.

**6 December implementation:** branch `feature/p3a-series-playback`, baseline `9721317`. Balanced series artwork/continuation stage, explicit **همه قسمت‌ها**, six-column recycled chapter cards (four on narrower screens), prominent Persian numbers and saved/watched text. The owner's added playback scope implements natural-end series autoplay with exit/background cancellation, plus a native live-channel OK list over uninterrupted fullscreen video. LEFT or **کنترل پخش** retains access to the existing playback controls; MENU/source failover and subtitles remain intact.

See [design decisions, acceptance checks and verification](docs/p3a-pilot.md) and [actual matched before/after screenshots](docs/p3a/gallery.md). Both variants build, 43 JVM tests per variant and catalogue/audit checks pass; corrected 28-test API 34 regressions and separate fresh-process resume checks passed at 1080p and 720p. Actual Hezartou YouTube playback/resume/restart/natural-end → episode 2 also passed; caption-off configuration is verified, while a cached YouTube track getter cannot prove rendered caption visibility. Final live-row sizing checks and cloud results are recorded in the pilot report. No new runtime dependency or native library; release-format APK size **4,633,753 bytes**, QA development APK **6,023,104 bytes**. Production package/code/signing and catalogue revision 13 are unchanged. Physical Xiaomi/Android 8/ARMv7 performance, audible TV output and family remote acceptance remain pending. **No production release or family-device install; owner visual approval is the next gate.**

**Reference:** `nextlevelbuilder/ui-ux-pro-max-skill`, particularly `.claude/skills/ui-ux-pro-max/SKILL.md`. This is a **design-review and decision-support skill**, not an Android TV UI library. Its searchable style, RTL, UX, interaction and accessibility guidance may inform our decisions; suggestions do not override existing project requirements.

**Scope — small pilot only:** Select **one existing internal series-detail / episode-selection screen** (or one clearly identified alternative screen if the series screen has no actionable defect). Review the actual 3.14.0 UI and owner feedback, then apply only practical guidance: compact episodes, a useful last-watched/next-episode action, predictable `همه قسمت‌ها`, strong Persian RTL readability, and obvious D-pad focus. Retain the **Golden Cinema / Amin Player-inspired artistic identity**; do not replace it with generic minimalism, boilerplate gradients or long full-width episode boxes.

**Execution rules**
1. Read the skill's relevant instructions and use **targeted** `ux` / `style --rtl` searches; optionally check `jetpack-compose` stack guidance for transferable principles, but **the app uses native Android Views/Kotlin** — do not migrate to Compose, React, WebView, or install the skill/runtime in the TV APK.
2. Before implementation, capture the current UI and define **three concrete, visible improvements** and objective pass/fail checks. Prefer fewer, better components, not decoration for its own sake.
3. Implement a focused change on a development branch. Preserve episode catalogue/order, viewing progress, playback/fullscreen, subtitles, player controls, saved data, automatic failover, themes and existing navigation semantics.
4. Keep Xiaomi **Android 8 / 32-bit ARMv7** performance as a hard gate. Use only lightweight built-in drawables/vectors; no heavy motion, GPU effects, new UI frameworks or sizeable runtime dependencies. Compare screen readability, D-pad focus/Back, startup/responsiveness where relevant, memory and APK size against the current baseline.
5. Produce actual **before/after emulator screenshots** of the same view and a short comparison explaining which skill suggestions were accepted/rejected. Run applicable tests; clearly label physical Xiaomi tests as **NOT TESTED** until authorised. Do not publish, install or change the production catalogue.
6. Only after owner visual review of this **single Amin TV experiment** should the skill be considered for other screens or other projects (including Amin Player and Morphent).

**Acceptance:** an unmistakably better, compact and usable real screen without regression or meaningful low-end resource cost; evidence includes before/after screenshots, D-pad/playback tests, and a concise measured report. **A design document or minor border recolour alone is not completion.**

## Deferred / out of scope

- Live Arabic/Persian transcription, broader live-channel translation and paid processing. The narrow, free local English-to-Persian P1C prototype above is the scoped exception; live-news rollout still requires its acceptance gates.
- VPN implementation, OpenRung, Amin VPN and changes to **Amin Player**.
- Iran-specific VPN or geo-restriction testing until the owner requests it.
- Heavy on-device scraping, on-device `yt-dlp`, automatic unrestricted catalogue publishing or any workaround for content rights / DRM.

## Work and release protocol

1. **Read this ROADMAP first**, then the relevant source files and dated verification reports. Confirm the current branch/version/revision before implementation.
2. Choose **one priority** and work on a dedicated branch. Keep the change narrow; reuse current architecture.
3. Update status and acceptance evidence here **when work is completed**, with a link to relevant test documentation. Do not mark a task DONE just because code was committed or an APK built.
4. For catalogue updates: validate old-client compatibility, stable IDs, regional/player playback evidence, source legality, and revision ordering. For app updates: run relevant unit/instrumented tests, lint/build, ABI/signature/version checks and regression paths.
5. Preserve the existing signing and update flow; **do not deploy to the family TV or publish a stable release without explicit approval**.
6. Report concisely: what changed, what actually passed, what was not tested, APK/catalogue impact, and the next blocker.

### Next decision

**Immediate checkpoint: owner-authorised 3.14 UI/player delivery.** Publish the original-key update after final checks, preserving catalogue revision 13. The owner then checks the family's updater; no family-device access/install is authorised here. Close real YouTube playback/resume and low-end ARMv7 acceptance only after a separately permitted physical test. P1C live-input/hosting gates and P0 hardware acceptance remain open; historical development-only restrictions are superseded only for this explicitly approved UI/player release.


**P1A checkpoint in this branch:** implementation/tests are complete for owner review. The separate catalogue proposal is not applied. Physical QA was authorised but the box went offline before installation. Coordinate P1B styling with the new search/source controls through the existing `CinematicUi`; do not combine this with a player/catalogue rewrite. [P1A evidence](docs/p1a/verification.md).
