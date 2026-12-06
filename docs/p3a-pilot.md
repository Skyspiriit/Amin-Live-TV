# P3A series interface and remote playback pilot

Baseline: main `9721317` (3.14.0 runtime). This report records the original development-only pilot. **Subsequent owner approval** promotes it to normal 3.15.0/code 24 publication; see [current release checkpoint](DEVELOPMENT_STATUS.md). Family-device installation/update and catalogue revisions remain forbidden. Its installed 3.14 baseline may be operated for testing; new-version physical acceptance remains pending.

## Before implementation: three visible improvements and acceptance checks

1. Replace the sparse, right-aligned stack with a balanced cinematic series stage: landscape artwork, compact title metadata and a useful episode continuation card. Preserve Golden Cinema tokens and Vazirmatn; no new assets or dependencies.
2. Make episode identity and saved position legible at TV distance, with one-click continuation and a separate **همه قسمت‌ها** action. DOWN from continuation reaches that action; BACK from the grid restores it. No fabricated completion percentages (the saved schema has no duration).
3. Use compact chapter cards in a recycled RTL grid, with prominent Persian episode numbers, explicit watched/resume text and chronological stable episode IDs. Verify ordering, selection, text bounds and focus spacing at 1920×1080/320dpi and 1280×720/213dpi.

Matched evidence uses **هزارتو**, episode 1 completed and episode 2 at **315.5 seconds**, same catalogue, palette and emulator before and after. Capture the baseline before production UI edits.

## Requested design guidance

Read [UI/UX Pro Max SKILL.md](https://github.com/nextlevelbuilder/ui-ux-pro-max-skill/blob/10c940056cce709c05df020b40e7113d62b3a30e/.claude/skills/ui-ux-pro-max/SKILL.md) at `10c940056cce709c05df020b40e7113d62b3a30e`, quick-reference accessibility/interaction/performance and native pro-rules. Targeted `keyboard focus modal --domain ux` returned relevant visible-focus and focus-restoration guidance. Apply those principles to TV D-pad controls, not web APIs.

The RTL style search `cinematic editorial luxury` returned exaggerated minimalism; retry `art deco` returned pixel art. Both are off-topic, so neither is adopted as a design system. Retain the repository's existing artistic cinema identity. Reject website frameworks, phone breakpoints, downloaded fonts, blur layers and new animation dependencies. Adapt the checklist to landscape TV, existing three dark palettes, native controls and bounded bitmap loading. Keep immediate focus feedback for constrained hardware.

## Playback scope

Natural series completion should advance once to the next existing episode; manual exit, stop, pause or backgrounding must never initiate an episode. Keep the existing exact-position store and captions-off default. Live-channel OK should open a compact list over uninterrupted playback; navigation must not tune until OK, and BACK must first dismiss the list. Existing controls, subtitle behavior and automatic failover remain accessible.

## Results

Implemented the three changes above, natural-end series autoplay and a recycled native live-channel overlay. Existing in-app controls remain accessible with LEFT or **کنترل پخش**, and MENU still opens available source/caption options. The list uses the current category/search playback context, existing health rules and stable channel IDs; browsing/current-channel selection never restarts video.

No catalogue/model/store migration, new UI framework, dependency, animation system, GPU effect, downloaded font, VPN/provider/backend or Amin Player change. Existing bounded `Logos` loading supplies the one landscape image; chapter cards do not request episode thumbnails. Production remains 3.14.0/code 23 with its original package/signing configuration. The preview suffix is `-p3a-preview`; no original signing key is used.

### Verification record

- Both Android build variants, 43 JVM tests per variant, exact catalogue preservation and seven source-audit tests passed. Lint has no errors (28 debug/26 release warnings).
- The first API 34 28-test run found three real text-height failures in the title/episode cards. The font metrics were corrected; assertions were preserved. All 28 tests then passed at both 1080p and 720p, including source failover, subtitle settings, history, remote/Back/focus navigation, fullscreen 4:3 and licensed film A/V, a 26.5-second pause, all palettes, 1.15× text and reduced motion. Final-APK checks also passed after giving long mixed Persian/English channel names two complete text lines, including actual native A/V and fullscreen/pause/source controls at 1080p and live-list navigation at 720p.
- Licensed real A/V fixtures verified one-shot natural-end autoplay, saved-next bookmark, final-episode behavior, stale-end/manual-stop race, pause, Back, activity recreation and background cancellation. Separate tests actually stopped the process and checked a new PID, the exact persisted timestamp and a captions-off start request at both resolutions. The debug fixture is emulator/loopback-only and absent from the release-format APK.
- **Actual official YouTube also worked on 6 December**, unlike the historical 3.14 error-150 session. Hezartou episode 1 played, sought, paused/resumed, saved on Back and resumed after force-stop; restart and natural EOF after seeking near the end advanced automatically to episode 2 (`BEFCZSkcJWc`). One observed sample saved **141.339880 seconds** and resumed at **142.107557 seconds** after playback had started. The first repeated external test also exposed an emulator test-isolation error: its featured card correctly resumed episode 2 while the test checked episode 1. The setup now clears only that QA title and asserts the intended video ID. The existing official-player start parameter is whole-second; fractional local data remains intact, and subsecond YouTube seek accuracy is not claimed.
- An experimental caption assertion was rejected after it misidentified retained track metadata as visible captions: the getter still reported a track after unloading. [YouTube's documented module options](https://developers.google.com/youtube/iframe_api_reference#onApiChange) do not provide a caption-visibility getter. The experimental runtime reset was reverted; **existing caption behavior remains unchanged**. Tests assert the episode off/translation configuration and the existing timed-text suppression flag, and report track metadata only as a diagnostic. Screenshots are visual evidence, not a guarantee about every YouTube preference or caption track.

### Evidence and remaining gates

[Actual matched before/after gallery](p3a/gallery.md). Build/test logs and an installable isolated development APK are supplied with the review checkpoint. CI also runs the 28-test suite and separate process-persistence sequence at both API 30 TV resolutions; cloud status is visible on the PR.

### Main modified files

| Files | Purpose |
|---|---|
| `IranianSeriesActivity.kt` | Detail stage, chapter cards, natural-end autoplay and cancellation/Stop handling |
| `LiveChannelList.kt`, `MainActivity.kt` | Native overlay, focus/Back handling and reuse of existing tuning/controls |
| `SeriesEpisodePlayer.kt`, `YouTubePlayer.kt` | Small lifecycle/test seam; production IFrame/caption behavior unchanged |
| Debug fixture Activity/manifest | Emulator-only licensed A/V verification, absent from release |
| `P3a*Test.kt`, `CinemaPlayerTest.kt`, `CinemaYouTubeTest.kt` | UI, real A/V, fresh-process, autoplay/live-list and optional official YouTube acceptance |
| TV check scripts, build workflow | Repeatable two-resolution suite/process checks and clearly named preview artifact |
| Roadmap, architecture, development status and gallery | Continuation context, decisions, evidence and approval gates |

Physical Xiaomi/Android 8/ARMv7 responsiveness, actual TV audio output, older WebView caption behavior and the family's real remote remain **untested**. Packaging has no native libraries and remains ARMv7-compatible, but x86 emulator success is not a physical performance guarantee. YouTube availability/preferences can change, and its own branding/controls can appear; they are not removed or covered. No external YouTube app resume accuracy is claimed. **No production release, tag, main merge or family-device install. Stop for owner visual review before expanding the pilot.**
