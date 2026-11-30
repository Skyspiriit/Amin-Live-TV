# Amin Live TV — Development Roadmap

Last reviewed: 2026-11-30  
Repository: `Skyspiriit/Amin-Live-TV`  
Current documented baseline: **3.9.2**, catalogue **revision 12**.

> This file is the source of truth for future development priorities. The README explains the released product; release notes and verification reports document what was actually delivered. **Planned does not mean implemented.** Update this roadmap when a task starts, is blocked, or has passed its acceptance tests.

## Current owner-requested checkpoint — cinematic Phase 1

**30 November 2026: implemented as a 3.10.0/code 19 candidate for visual review, not production.** Refine the home, grids, series artwork library, playback overlays and Settings using Player's three exact palettes; preserve all content/data/player behavior and the gold-pour intro. Use a dedicated branch, isolated preview and the original certificate for a signed candidate. No catalogue additions, VPN or Phase 2 episode architecture.

Local checks passed: 25 JVM tests per variant, both lint variants with zero errors, six UI tests at each TV resolution, actual YouTube/documentary playback and a compatible signed emulator upgrade retaining data. Physical Xiaomi acceptance is pending. [Verification](docs/verification-3.10.0.md) · [Visual review](docs/cinematic-gallery-3.10.md).

**Next:** owner visual review, then separately approved physical QA and production publication. Do not publish or install on the family device automatically. Keep the separate unmerged episode-interface PR #2 intact.

## Product direction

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

- Improve remote focus, long Persian titles, legibility at a distance, loading feedback and empty/error states **only where a real issue is confirmed**.
- Review the owner-requested cinematic Phase 1 candidate; preserve its lightweight three-theme design after acceptance.
- Continue reducing dead tiles and duplicate content while keeping catalogue history stable.

**Done when:** a focused change passes remote-navigation and regression tests on the Android TV emulator and, when relevant, the physical Xiaomi box.

## Deferred / out of scope

- Live Arabic/Persian transcription and real-time subtitle translation; server-side ASR and paid processing.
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

**Review the cinematic Phase 1 candidate first.** Physical acceptance and production publication need owner approval. Content discovery and the dedicated Phase 2 episode architecture remain later checkpoints.
