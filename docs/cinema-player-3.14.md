# Cinematic home, compact series and fullscreen playback — 3.14.0

Owner-requested implementation, 5 December 2026. Branch `feature/cinema-fullscreen-314`, based on published original-app `main` `1a21800`. Production candidate: **3.14.0/code 23**, `com.enigma.aminlivetv`, original certificate. Publication is explicitly authorised; **family-device access/installation is not**. The three photos mentioned in the request were not present in the available attachments; implementation follows the written issues and the read-only Amin Player reference.

## Structural changes

- Home collections use static illustrated backdrops (television, globe, stadium, film reel, landscape, planet, theatre buildings and tickets), readable lower titles and compact counts. Live, recorded and series rows have different proportions; the two series collections use wide cards. Continue Watching, section shortcuts, search, Settings, hidden-channel health rules and category order remain.
- Reference: Amin Player's `tv.css` collection/detail presentation, especially backdrop artwork separated from RTL text, clear typographic hierarchy and warm cinema palette. No Player files change. Golden Cinema theme tokens, original intro, focus treatment and saved theme selection remain.
- A series opens a compact artwork/header, a single 350×104dp start/resume/next card and **«همه قسمت‌ها»**. All episode choices live in a separate recycling multi-column `GridView`, in the unchanged catalogue's season/episode order, with watched/bookmark indicators. Back from this grid restores the All Episodes action. No parser/schema/catalogue changes, hidden renumbering or store migration.
- Series video now occupies the entire black `FrameLayout`. Title, status and controls are independent overlays; no title/control row consumes video height. Official YouTube IFrame API remains the only embedded YouTube engine. Its built-in optional controls are disabled in favour of remote-accessible native actions; provider restrictions/branding and official-app fallback remain.
- Shared `PlaybackOverlay` reveals controls with OK, consumes both halves of that revealing key, resets its **3,000ms** deadline on interaction, and returns focus to the playback root on hide. The next OK activates the focused action. Error and series-completion choices stay visible so they can be acted on. YouTube actions sit near the top to leave lower captions/branding clear; native controls sit at the bottom. Nothing remains permanently visible during normal playback.
- Series actions: pause/play, restart, all episodes, the existing explicit caption opt-in and next episode. Media Play/Pause/Next keys work as well. Back samples and retains the current bookmark before returning. Iranian captions and translation remain off on initial open/resume/episode switches; documentary subtitle policy is unchanged.
- Native `PlayerView` explicitly uses **FIT**. There is no zoom, crop or stretch setting. New native pause controls distinguish user pause from stalled playback, so the existing 24-second failover watchdog cannot switch sources during an intentional pause. Up/Down keep their original previous/next-channel direction, including when controls are shown. Failure actions and manual source choice remain bounded and remote-operable. Foreground return reconstructs closed native playback/controls correctly.

## Cost and preservation

Native Views/Canvas only; no runtime dependency, downloaded home hero, new animation, bitmap wallpaper, network provider, VPN or backend change. Illustration gradients are cached on bounds changes. The small 4:3/audio regression fixture is instrumentation-only and excluded from app APKs.

Catalogue revision **13** is byte-for-byte unchanged (SHA-256 `68e406bab6ee9baf431157a69426e86eba7b5eeec10510d732f589ba857d62e6`): 257 retained channel/programme IDs, 38 Iranian series, 1,134 playable episode records and the owner's Iran International exclusion. Existing fractional-second series bookmarks, documentary rounds, viewing/history, health, successful-source preferences, theme/intro and updater stores retain their formats.

## Verification checkpoint

Build/unit/lint: **43 JVM tests in debug and 43 in release**, zero failures, both lint variants **zero errors** (33 debug / 32 release warnings), catalogue/Sports preservation and **seven audit tests** passed. Clean signed builds passed; final application source **`5d77043`** was tested and merged through PR #9 as **`ad461af`** with an identical tree. The first TV run exposed an obsolete single-label assertion plus an actual Up/Down overlay regression; both were fixed, with no suppression of failed checks.

- **Local API 34 TV:** complete 22-test layout/navigation regressions passed at **1280×720** and **1920×1080**. Final native-player edge checks then passed at both resolutions (41.802s/44.234s); these add pause during initial buffering with an accelerated watchdog deadline, real decoded 4:3/audio, full visible perimeter/side bars, first-OK behavior, three-second hiding/deadline reset, a real **26.5-second** stable pause with no backup request, media resume, source-dialog focus and Back. An additional current 1080p pass includes actual licensed Sintel widescreen video/audio and fullscreen capture. The synthetic pattern and Sintel trailer are clearly test media, not catalogue-channel availability claims.
- **Cloud API 30 TV:** final [run 47522838826](https://github.com/Skyspiriit/Amin-Live-TV/actions/runs/47522838826) passed build, both JVM/lint variants, 13 caption-backend regressions and **22 navigation/player tests per resolution** on **`5d77043`**. The earlier runtime-source run 47519942618 also passed; intermediate superseded runs were cancelled. The final source includes the licensed-film capture/compositor settle and immediate home-focus assertion.
- **Original signed upgrade:** real **v3.13.0/code 22 → v3.14.0/code 23**, on the disposable API 34 TV emulator, passed. The original-key private harness verified saved viewing/history markers, episode/video IDs and the exact **91.25-second** bookmark, documentary history, intro preferences, theme migration and production caption-setup gating. This is an actual in-place APK upgrade with synthetic data; it is not an actual playing YouTube resume test. Private signed test APKs and keys are never published.

### YouTube acceptance limitation — do not report as passed

Network playback was attempted through the real, unmodified official IFrame player. **Hezartou `D_VP8L4z0X0`, Shahrzad `B2C_2VCzdd0` and Gol-e Sang `qZIfnhFEWOY` returned error 150** in this environment. Hezartou was checked on both the previous v3.13.0 QA player and the new player on the same emulator; the old player also marked it unavailable at position zero. Shahrzad and Gol-e Sang also failed under the **original-key production package**, so the restriction is not confined to the preview identity. A bounded diagnostic using Google's own IFrame reference video **`M7lc1UVf-VE` also returned unavailable/error 150**. An initial harness attempt injected OK before the window was ready; the harness now asserts focus/window readiness and the actual player screen before sampling.

[YouTube documents error 150 as the equivalent of an embedding-disallowed error](https://developers.google.com/youtube/iframe_api_reference#onError). These observations establish a returned restriction, not a definitive explanation of whether uploader, account, regional, WebView or other environment conditions caused every failure. Emulator WebView: **113.0.5672.136**. No user-agent spoofing, stream extraction, permission bypass, catalogue removal or false source-health claim was introduced.

**Real YouTube save/resume, process-restart playback, restart, natural completion/next and rendered caption behaviour could not be verified in this run.** The opt-in tests remain available and intentionally fail when playback is blocked. The reference diagnostic's `OK (1 test)` means the diagnostic collected an unavailable result, not a successful playback. Fractional bookmark persistence, continuation policies, episode order, focus and off-by-default caption policy passed their separate deterministic/data checks. Existing official-app fallback remains; exact resume in another app is not claimed. A permitted real-device session is needed to close this acceptance gap.

The original-package signed candidate is approximately **4.63 MB**, about **10.4 KB** larger than 3.13.0; development APK approximately **5.76 MB**. No packaged native libraries, minimum API 26, no ABI filter: **ARMv7-compatible by packaging**, not ARM execution/performance proof. Final public binary hash/size are recorded with release verification. [New emulator screenshots](cinema-player-gallery-3.14.md).

### Measured focus optimisation

Matched API34 x86 TV emulator: two cores/1536MiB, SwiftShader, 1920×1080/320dpi, cinema, intro off, identical revision-13 seeded health and no history artwork. One discarded warmup, nine process-cold starts, three PSS samples and 50 actual alternating D-pad keys per phase. The first animated-card candidate increased focus-frame P95 to 51.59ms. Illustrated home cards now apply the same 1.035× scale/gold frame **immediately**, without the 180ms animated texture/layer; other shared controls keep their existing reduced-motion-aware behaviour. The final home/series/Golden regression set passed **10/10** locally after tuning.

| Observation | 3.13 QA baseline | Final 3.14 QA |
| --- | ---: | ---: |
| Median process-cold start | 2127ms | 2322ms |
| Median idle PSS | 53182KiB | 55049KiB |
| Key-to-focus acknowledgement P90 | 14.09ms | 30.51ms |
| Window frame-duration P95 | 34.88ms | 35.04ms |
| Frames sampled across 50 keys | 598 | 50 |
| Lost metric callbacks | 0 | 0 |

The optimisation removes most animation-frame work; **key acknowledgement increased**, so do not claim every timing improved. Starts changed about 9.2%, PSS about 1.8MiB. Small sequential batches, host variation and changed animation workload limit causal/statistical conclusions. Both software runs exceed a 60Hz frame budget; zero lost callbacks does not mean zero dropped frames or prove 60fps. Benchmark APK byte counts describe intermediate incremental debug packaging, not a clean APK-size comparison; published clean production size is separate. [Raw baseline, initial candidate and tuned measurements](verification/cinema-player-3.14-performance.json). Physical low-end ARMv7 acceptance remains open.

Physical Xiaomi/ARMv7 execution, audible output on a real TV, overscan/viewing-distance readability and prolonged thermal/memory behaviour remain **not tested**. Software x86 TV emulators are not physical Xiaomi tests. A network acceptance on a representative official episode is not a permanent guarantee for every catalogue video; owner embed restrictions and external YouTube resume limitations still apply.

## Reproduce

- JDK 17/SDK 35: `assembleDebug assembleDebugAndroidTest assembleRelease testDebugUnitTest testReleaseUnitTest lintDebug lintRelease`.
- `node scripts/check-cinematic-catalogue.cjs`; `node scripts/validate-sports-catalogue.cjs`; `node --test tools/p1a-audit/audit.test.cjs`.
- Deterministic emulator regressions: `scripts/check-cinematic-tv.sh 1080p` / `720p`, now **22 tests** per resolution; runner refuses physical serials.
- Optional network-only `CinemaYouTubeTest` methods require `-e realYouTube true -e seriesId shahrzad` on the isolated debug package. Run `saveRealPlaybackWithTemporaryControlsAndCaptionsOff`, force-stop **only that QA package**, then `resumeAfterProcessRestartThenRestartAndNaturalNext`. These query the official IFrame API, not extracted media. Natural completion would be accelerated with the official seek API; that stage was not reached during the blocked network checks. `comparePublishedPlayerOnSameVideo` is an explicit old-code-22 diagnostic. The private `ProductionYouTubeTest` source set supplies equivalent original-key checks and a separate official-reference diagnostic.
- Private original-key upgrade harness: opt-in `-PproductionUpgradeTest=true`, `ProductionUpgradeTest` with `-e originalUpgrade true -e fromVersionCode 22`, seed on the old original APK, install the new APK in place, then verify. Never publish that test APK or keys.
