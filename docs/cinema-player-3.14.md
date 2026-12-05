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

The first clean candidate passed 43 JVM tests per variant, both lint variants with zero errors, catalogue/Sports validation and seven source-audit tests. The initial TV run exposed an obsolete single-label assertion plus an actual Up/Down overlay regression; both were fixed. A subsequent **22/22 API 34 TV 1080p** run passed, including real decoded 4:3 video/audio, a complete visible perimeter/side bars, first-OK behavior, three-second hiding/deadline reset, 26.5-second stable pause with no backup request, resume and Back. The final clean build, both-resolution checks, real official YouTube acceptance and signed upgrade are recorded below when completed. Earlier intermediate checks do not imply final acceptance.

Physical Xiaomi/ARMv7 execution, audible output on a real TV, overscan/viewing-distance readability and prolonged thermal/memory behaviour remain **not tested**. Software x86 TV emulators are not physical Xiaomi tests. A network acceptance on a representative official episode is not a permanent guarantee for every catalogue video; owner embed restrictions and external YouTube resume limitations still apply.

## Reproduce

- JDK 17/SDK 35: `assembleDebug assembleDebugAndroidTest assembleRelease testDebugUnitTest testReleaseUnitTest lintDebug lintRelease`.
- `node scripts/check-cinematic-catalogue.cjs`; `node scripts/validate-sports-catalogue.cjs`; `node --test tools/p1a-audit/audit.test.cjs`.
- Deterministic emulator regressions: `scripts/check-cinematic-tv.sh 1080p` / `720p`, now **22 tests** per resolution; runner refuses physical serials.
- Optional network-only `CinemaYouTubeTest` methods require `-e realYouTube true` on the isolated debug package. Run `saveRealPlaybackWithTemporaryControlsAndCaptionsOff`, force-stop **only that QA package**, then `resumeAfterProcessRestartThenRestartAndNaturalNext`. These query the official IFrame API, not extracted media. Natural completion is accelerated with the official seek API and reported as such.
- Private original-key upgrade harness: opt-in `-PproductionUpgradeTest=true`, `ProductionUpgradeTest` with `-e originalUpgrade true -e fromVersionCode 22`, seed on the old original APK, install the new APK in place, then verify. Never publish that test APK or keys.
