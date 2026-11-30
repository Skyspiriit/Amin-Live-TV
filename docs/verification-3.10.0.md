# Amin TV 3.10.0 Phase 1 verification

**30 November 2026 — release candidate for visual review; not published.**

Baseline: latest `main` at `d8aaa60`; its production application is 3.9.2/code 18 (`8d37208`). Dedicated branch: `feature/cinematic-ui-3.10`. Player 1.37 supplied the exact reference palettes; the newer Player 1.39 font source was also reviewed. Player/VPN source and the separate unmerged episode-interface PR #2 remain untouched.

## Build and identity

- Debug preview, instrumentation APK and signed release candidate built with JDK 17, Gradle 8.13 and SDK/Build Tools 35.
- Release candidate: **3.10.0 / versionCode 19**, `com.enigma.aminlivetv`, **4,572,429 bytes (4.36 MiB)**. It is 647,043 bytes smaller than the published 3.9.2 APK. No new runtime dependency or architecture restriction was added; the existing ARMv7-compatible platform player remains.
- Release APK SHA-256: `2ba0c818a7250a4f703c918b4f28ca9bec7210a23f41a10aa879e531eef7f253`.
- Signature verified with the existing certificate, matching the checksum-verified published 3.9.2 APK: `ce108de5ce0ebdb7e5d118dc60ac8a2a87899f2553cdb3e9eb6abea1dfe16b3d`. Package/version and alignment checks passed. The production candidate is not debuggable.
- Preview package is **`com.enigma.aminlivetv.qa`**, label **Amin TV Preview**; it cannot replace production. Ordinary previews suppress production APK update offers. Local test-catalogue updater fixtures remain supported.
- Existing signing material was used locally; no key or credential was copied into source, public artifacts, cloud environments or GitHub secrets.

## Automated checks

| Check | Result |
| --- | --- |
| Existing unit tests plus three theme/migration tests | **25 passed in debug and 25 in release** |
| Debug/release lint | **Zero errors**; warning counts and full reports are retained with the build artifacts |
| Catalogue guard | Revision 12 remains byte-for-byte identical: `0feb14ef663c828a14a186febb0b693fe8f2944df16703162f6fd52969870aba` |
| Existing Sports preservation/evidence validator | Passed; historical source verification remains historical, not a new per-video availability claim |
| Android TV API 34, 1920×1080, density 320 | **Six UI tests passed** |
| Android TV API 34, 1280×720, density 213 | **The same six UI tests passed** |

The UI tests cover equal category-card geometry, initial/RTL D-pad movement, remembered grid position, Back to the originating tile, all available category routes, documentary tab switching, all three themes, both saved intro switches, Settings focus restoration, series artwork cards, existing episode-list size, Back to the selected title, exact bookmark retention, and intro skip/disabled startup. Existing parser/unit tests retain chronological episode ordering.

The first UI run found that dismissing Settings returned focus to Continue Watching. The application now explicitly restores Settings focus. The test fixture also explicitly enters D-pad mode after screenshot setup used touch input. Final complete reruns passed at both resolutions. No production preference reset was used.

The GitHub build workflow now produces a verified isolated preview and reports, plus separate API 30 TV navigation jobs at both resolutions. Its current results and downloadable artifacts are visible in the review PR's checks; local API 34 results above are not relabelled as cloud results.

The first API 30 cloud attempt stopped at the emulator-identity launcher guard before executing UI tests. API 30 reports `ro.kernel.qemu`; the launcher now accepts that or `ro.boot.qemu` and continues to reject physical serials. The fix changes CI tooling only, with no application or signed-binary change.

The subsequent API 30 runs passed all six tests at both resolutions, but their artifact step could not access the external screenshot folder. Running explicitly confirmed Android 11's scoped-storage access restriction. CI now builds/installs the isolated APKs, runs AndroidJUnitRunner, checks the six-test success result and exports QA-private screenshots through the debuggable application's own UID before teardown. This introduces no new app/storage permission and does not change the production APK.

## Actual official YouTube playback — emulator QA app

`hezartou/s1e1`, video `D_VP8L4z0X0`, decoded non-ad 1280×720 frames through the existing official embedded player.

- A synthetic 137.25-second QA bookmark opened with iframe start 137; the first playing sample was **138.209660 seconds**.
- Native **D-pad OK** paused playback. Both samples 1.8 seconds apart remained at **141.435173 seconds**.
- Back saved the same series, episode and video IDs and **141.435173 seconds**.
- After force-stopping/reopening the QA process, the same episode requested iframe start 141 and played at **142.084364 seconds** when sampled. Stored fractions are preserved; the existing YouTube start parameter uses whole seconds.
- Captions were not visibly displayed on either run; the existing series captions-off policy remained active.
- Seeking near the end and allowing natural completion offered **قسمت بعد**. D-pad OK opened `s1e2` / `BEFCZSkcJWc`, with the first playing sample at **0.558749 seconds**, captions still not visibly displayed. This is an accelerated completion check, not a full-duration viewing test.

## Documentary controls and saved round — emulator QA app

Existing tile `doc-arte-reportage` (DW selection) retained a **25-distinct-video** round through its approved existing playlist. The final caption-area correction was checked again using actual playback.

- Remote pause kept the current video and saved queue position.
- Remote **مستند بعدی** advanced from position 4 to 5 and played the next video.
- Back advanced the saved position from 5 to 6 and returned to the grid.
- A process restart/reopen retained the exact same round and began its next video near zero (**0.584705 seconds**).
- Accelerated natural completion advanced automatically to position 8 and played the next video near zero (**1.336318 seconds**).
- The original upper control placement leaves the lower YouTube caption/branding area clear; the opposite title is width-bounded. No subtitle or player policy changed.
- The existing documentary Persian-subtitle request remained enabled. This confirms policy, not the availability or translation quality of every video's captions.

Full 25-video live rollover, refresh failure, unavailable-source recovery and cross-tile repeat avoidance were not all re-exercised online. Existing unit tests cover distinct/capped rounds, unavailable exclusions, unseen/least-recent preference and exhaustion without wrapping. Queue/source-refresh code and subtitle policy are byte-for-byte unchanged. WildEarth live/fallback code is unchanged and was not independently played in this checkpoint.

## Actual production-signed upgrade — emulator only

The published **3.9.2/code 18** APK played native `sport1` and the first Hezartou episode, creating real Continue Watching data. Saffron was selected in its original settings.

The signed **3.10.0/code 19** candidate then installed with `install -r --user 0` on the disposable emulator, with no uninstall or data clearing. Live and series continuation survived. Saffron migrated to Golden Cinema; both intro switches remained on. The retained live station rendered frames again and the retained episode played again. The native playback confirmation requires both a rendered first frame and active playback. Exact fractional resume timing was measured in the separate QA test above, not introspected inside the non-debuggable signed release.

The final visual pass reduced the live channel strip to 52dp items with a lighter shared scrim. Both API 34 resolution suites, actual documentary playback/queue checks and the real signed upgrade/live playback check were repeated after the final caption-area correction.

## Startup and rendering

Intro renderer, TV mark and hammer audio are unchanged from production. Natural startup returned to the redesigned home in **2,082 ms**, drawing **12 frames** on the software-rendered emulator. This is a completion check, **not** a smoothness claim for Xiaomi hardware. Skip, disabled animation and saved sound switches passed. The emulator was launched with no audio; audible hammer output was not verified.

Three fantasy JPEGs are removed, fonts add 245,788 uncompressed bytes, static theme lighting shaders are cached, and there is no extra graphics surface, blur framework or video asset. Physical older-device frame rate, memory, overscan and seating-distance readability still require acceptance.

## Release/device boundaries and review

- **No physical Xiaomi install, update, playback or UI test was performed.** No physical device was attached when testing began; a new named disposable emulator was created instead.
- Not every live station, replay, caption track, network outage/failover or official external YouTube-app restriction was retested. External YouTube playback still cannot provide accurate in-app resume tracking.
- The updater implementation/production flow is preserved; an end-to-end download/install of 3.10 through GitHub cannot be tested before an approved publication exists.
- All 38 series / 1,134 episode records and every channel/programme ID, order and source are retained. Phase 2 episode/gap architecture and catalogue work are excluded.
- **Do not merge, tag, publish production or update the family device until owner approval.** Review the [before/after gallery](cinematic-gallery-3.10.md), candidate APK and [design mapping](cinematic-design-3.10.md).
