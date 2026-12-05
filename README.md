# Amin Live TV

**Original-app update: 3.14.0/code 23**, package `com.enigma.aminlivetv`, signed with the original certificate. [Published release/download](https://github.com/Skyspiriit/Amin-Live-TV/releases/tag/v3.14.0). The owner authorised publication on 5 December 2026 so the existing app can offer its normal update; the family device was not accessed or updated. The real old-client updater and retained data were verified on a disposable emulator.

The Persian Android TV app now has illustrated cinematic home collections, compact series detail plus a separate chronological episode grid, and fullscreen aspect-preserving video with three-second remote overlays. Golden Cinema, all three saved themes, bundled Vazirmatn, original intro, P1A search/source choices, Continue Watching and catalogue revision 13 remain. Large home cards use immediate 3.5%/gold focus to reduce drawing work; other controls keep the existing reduced-motion-aware transitions. No new runtime dependency.

[3.14 verification / limitations](docs/cinema-player-3.14.md) · [New screenshots](docs/cinema-player-gallery-3.14.md) · [Delivery evidence](docs/releases/v3.14.0-verification.json) · [Development status](docs/DEVELOPMENT_STATUS.md) · [Roadmap](ROADMAP.md).

## Updating the original app

Open the existing Amin TV app and return to its home screen. It checks GitHub Releases and downloads a newer compatible APK while browsing. Select the update action when ready, then accept Android's installation confirmation if requested. No uninstall or data reset is needed. Checks are deferred during playback; a fresh app launch starts another check. The updater does not discover GitHub Actions preview artifacts.

The production APK includes the home/series/fullscreen and Golden/search/source improvements. Actual native 4:3 and licensed widescreen playback and the original signed upgrade passed on emulators. **Real YouTube resume/end/captions were not verified in this run:** returned error150 affected old/new/reference embeds; see the linked limitations. Live Persian news translation remains experimental with setup/toggle controls hidden in production. No AI runtime/models are installed on the box. [Release notes](docs/releases/v3.14.0.md).

## Separate development preview

GitHub Actions also produces a debug-signed **Amin TV UI Preview**, retaining the isolated `com.enigma.aminlivetv.captions.qa` package. It is separate from the original app and cannot serve as its update. The original-key release is built through the authorised local signing setup; the key is not uploaded to source or CI. Minimum Android 26, no packaged native libraries/ABI filter. Physical low-end performance remains **NOT TESTED**.

Low-end physical acceptance remains pending separate device permission. The historical benchmark compares matched before/after builds on one named emulator; it does not claim Xiaomi speed or 60fps.

## Existing P1A controls

Open **جستجو** from the home menu or **جستجوی شبکه‌ها** in a grid. OK opens the native keyboard; Persian/English search, Clear, empty state and Back preserve the original health rules and return focus. Player Back restores the query and selected result.

Native automatic failover remains first. When alternatives exist, **منبع دیگر** or the Menu key offers numbered configured sources. An unsuccessful manual choice returns to Retry/choices without retry loops or a different channel. These controls receive the same Golden styling; their playback behavior is unchanged.

P1A's [off-device source audit](tools/p1a-audit/README.md), [reviewed proposals](docs/p1a/catalogue-proposal.patch.json) and [dated source evidence](docs/p1a/discovery.md) remain separate. No proposal is applied and the catalogue is byte-identical to revision 13. Historical source checks are not a new availability claim.

## Cinematic base

P1A preserves the home, grids, Iranian/international libraries, Settings and playback overlays prepared in 3.10.0. [Original before/after gallery](docs/cinematic-gallery-3.10.md), [design mapping](docs/cinematic-design-3.10.md), and [dated 3.10 verification](docs/verification-3.10.0.md) remain historical evidence. The later episode/gap architecture in PR #2 stays separate.

## Manual installation of the original-app update

1. Copy `Amin-Live-TV-v3.14.0.apk` from GitHub Releases to a USB drive and plug it into the box. Existing users can use the in-app update instead.
2. Open the drive from the box’s file manager and select the APK. If Android asks, allow the file manager to install unknown apps, then return to the APK and select **Install**. The setting’s name varies by model and firmware.
3. Open **Amin Live TV** from **Apps**. Choose a tile under **پخش زنده**, **فیلم و مستند** or **سریال‌ها**, and press OK.
4. While watching native TV, Up selects the previous station and Down the next. OK reveals controls; Left/Right selects an action and OK activates it. Controls hide after about three seconds. Back returns to the grid. **ادامهٔ تماشا** resumes the last successfully played station when still available. Series use the same reveal/activate controls; hidden-control Left/Right seeks ten seconds, while the episode actions offer restart/list/next.

If the box cannot open the USB file, install with [Android Platform Tools](https://developer.android.com/tools/releases/platform-tools) and [Xiaomi’s developer-options instructions](https://www.mi.com/global/support/article/KA-06513/). Connect only to your own TV on your local network. Confirm the pairing prompt on the TV.

```sh
adb devices
adb -s <tv-device-id> install -r --user 0 Amin-Live-TV-v3.14.0.apk
```

Always pass `--user 0`. Without it, ADB installs the app into every Android user, including the hidden work profile on Xiaomi boxes. That second copy then hides the main copy's switch in **Install unknown apps**, and in-app updates can't be allowed. See [UPDATE-PERMISSION-3.3.md](UPDATE-PERMISSION-3.3.md).

See [Xiaomi’s APK installation guide](https://www.mi.com/uk/support/article/KA-06405/).

## Persian series

Open **سریال‌های ایرانی** and choose a title. Its compact header has one highlighted start/resume/next episode; **همه قسمت‌ها** opens the separate chronological multi-column grid. **ادامهٔ تماشا** opens the saved episode directly. During playback press OK for pause, restart, all episodes, captions or next; Back saves the current episode/position. Captions start off. **قسمت‌های موجود** marks partial titles without renumbering entries. Progress is local to the embedded player; **تماشا در یوتیوب** uses the official external app if embedding is blocked, where Amin TV cannot track exact position. See the current emulator embedding limitation above.

The remote catalogue lists complete, consecutive runs under `iranianSeries`. Each entry has a stable `id`, a Persian `title` and an `episodes` array. Each episode has a stable `id`, a numeric `season` and `number`, and the exact YouTube `videoId`. Use `iranianSeriesInProgress` for a free, verified subset of a finished series (`"status": "partial"`) or an ongoing series (`"status": "ongoing"`). The app keeps the original episode numbers for those titles even when some are missing. Move a title to `iranianSeries` once the complete run is verified. Keep IDs stable when editing or moving a series. A replaced YouTube video starts from the beginning. [Series inventory and sources](docs/persian-series-inventory.md)

## App updates

The app checks the repository’s published GitHub releases in the background at startup. While browsing, it rechecks every six hours after a successful check and retries a failed check after 15 minutes. From 0.3.1, when a newer numbered release (tags `vX.Y.Z`; from 3.3 also `vX.Y`) has an APK, the app downloads it in the background. It installs the APK only if it is this app, newer, and signed with the same certificate. The home screen button then says «نسخهٔ … آماده است · برای نصب OK را بزنید». OK opens Android's install confirmation. Android puts the focus on **Cancel**, so press Right, then OK on **Install**. The first time only, the app opens Android's **Install unknown apps** page for itself (from 3.3). Turn on **Amin Live TV** and press Back. Android restarts the app after that change, and the install confirmation follows by itself. If the switch stays off, the app says so. Version 0.3.3 and earlier don't check first: Android shows its own prompt, choose **Settings**, turn it on, then reopen Amin Live TV. After an update installs, Android 11 returns to the TV's home screen. Open Amin Live TV again from there. Android doesn't let an app reopen itself. If a download fails, the button retries it. [GitHub releases](https://github.com/Skyspiriit/Amin-Live-TV/releases)

## Build

Open this folder in Android Studio with JDK 17, Android SDK Platform 35, and Android Build Tools 35.0.0.

```sh
./gradlew assembleDebug testDebugUnitTest testReleaseUnitTest lintDebug lintRelease
node scripts/check-cinematic-catalogue.cjs
node scripts/verify-preview.cjs
```

On Windows, use `gradlew.bat`. The isolated QA APK is in `app/build/outputs/apk/debug/`; verified delivery files are in `app/build/outputs/preview/`. On a disposable TV emulator, run `ANDROID_SERIAL=emulator-5554 bash scripts/check-cinematic-tv.sh 1080p` (or `720p`). Never point these synthetic-data tests at the family installation.

`Catalogue.kt` validates and stores the catalogue. `YouTubePlayer.kt` plays official YouTube content and hands blocked embeds to the YouTube app. `AppUpdate.kt` downloads, checks and installs new releases. `ChannelMonitor.kt` and `StreamProbe.kt` check channel health. `ChannelHistory.kt` controls visibility, scan priority and local history. `LivePlayer.kt` owns Media3 playback and failover, and `MainActivity.kt` owns the TV interface and resume state.

**Signed releases.** Pushing a tag that matches `versionName`, such as `v0.3.0`, runs `.github/workflows/release.yml`. It runs the unit tests and lint, signs the APK with the release key, checks that its certificate matches the previous release, and publishes the release with the notes in `docs/releases/<tag>.md`. It needs four repository secrets: `AMIN_LIVE_TV_KEYSTORE_BASE64` (the keystore file in base64), `AMIN_LIVE_TV_STORE_PASSWORD`, `AMIN_LIVE_TV_KEY_ALIAS` and `AMIN_LIVE_TV_KEY_PASSWORD`.

The supplied experimental APK uses an app-specific signing key. Use that same private key with a higher `versionCode` for in-place upgrades. Keep the key and its password in private storage. For a signed release build, set `AMIN_LIVE_TV_KEYSTORE`, `AMIN_LIVE_TV_STORE_PASSWORD`, `AMIN_LIVE_TV_KEY_ALIAS` and `AMIN_LIVE_TV_KEY_PASSWORD`, then run `./gradlew assembleRelease`. Android requires matching signatures for upgrades, so development APKs signed by a different key need a separate emulator or a fresh installation.

## Sports (3.9.2)

Sports remains a single grid: native live channels first, then official full-match and event-replay collections and «شطرنج فارسی». No entire sports uploads feeds are added: each new collection contains reviewed, stable YouTube video IDs, excluding shorts, highlights and blocked embeds. Selections were actually decoded in Amin TV's Android TV emulator from Portugal. Availability can change; physical Xiaomi testing is still required. See the [source review and results](docs/sports-sources-2026-11-24.md) and [release notes](docs/releases/v3.9.2.md).

The small 3.9.2 app update enables Sports programmes and curated lists in the existing YouTube player. Revision 12 remains safe for older clients, which skip the new Sports programmes and keep Persian Chess in its original group. Future Sports selections can be updated through the catalogue alone. The existing Persian subtitle policy applies to the moved chess playlist and new replay collections; native sports playback is unchanged. The Xiaomi installation was left untouched.

## Development roadmap

Future priorities, implementation status, acceptance criteria and next-version ideas (including optional off-device `yt-dlp`-assisted catalogue discovery) are maintained in [ROADMAP.md](ROADMAP.md). Planned items are not included in the current release until separately implemented and verified.

## Maintain the catalogue

[`channels.json`](channels.json) is the build input and the remote update file. The bundled revision is always available. The app checks the following HTTPS location asynchronously at startup and every 15 minutes while browsing. It saves only fully validated newer revisions and uses the last valid cache when that location is unreachable. An open grid updates when a revision arrives. During playback, a new revision takes effect when the viewer returns to the grid.

```
https://raw.githubusercontent.com/Skyspiriit/Amin-Live-TV/main/channels.json
```

The public GitHub endpoint requires no credentials on the TV.

From 3.9.2, official Sports collections go in `programmes2` with `group: "sports"` and a `youtubeVideos` array of 1–25 distinct, checked video IDs. This array cannot be combined with a channel or playlist. The player uses YouTube's official `loadPlaylist` API; the owner retains control over ads and playback permissions. To move an existing programme into Sports without breaking older clients, keep its original `group` and source fields and add `displayGroup: "sports"`. Do not put Sports playlists into the top-level `channels` array. Run `node scripts/validate-sports-catalogue.cjs` and the Gradle checks before publishing. The validation record is a dated test snapshot, not an ongoing availability monitor.

**Official YouTube playback.** Tiles marked «یوتیوب رسمی» play a broadcaster's own YouTube live broadcast or playlist in YouTube's embedded player inside the app. OK pauses, Up and Down change programme, and Back returns to the grid. When the owner doesn't allow embedding, the app opens that exact broadcast, or the playlist's newest video, in the official YouTube TV app instead. Back there returns to Amin Live TV. Tiles marked «سایت رسمی» open the broadcaster's live page in a browser. This only happens in apps older than 0.3.0, which don't read the YouTube fields. Unmarked tiles are native Media3 streams. No rehosted stream or copied token is used. See [VERIFICATION-0.3.0.md](VERIFICATION-0.3.0.md).

**Persian subtitles (0.3.3 and later).** Tiles in the documentary, wildlife, nature, science, movies and series groups turn on subtitles automatically. The app uses the video's own Persian captions if it has them. Otherwise it asks YouTube's player to translate the video's captions into Persian, preferring human-written English, then other human captions, then automatic captions. From 3.4 it also asks for automatic English captions directly, because the player doesn't switch those on by itself for most videos. Persian speech gets no subtitles. YouTube's player translates and draws the subtitles with the original timing, so nothing is downloaded or translated by the app. A video without captions plays without subtitles. Live news is unchanged: YouTube doesn't translate live captions. See [SUBTITLES-0.3.3.md](SUBTITLES-0.3.3.md) and [SUBTITLES-3.4.md](SUBTITLES-3.4.md).

- Increment `revision` for each published edit. Keep `schemaVersion` at 1 for this app.
- Keep existing IDs stable. Updates must retain every existing channel ID. To withdraw a channel with an expired feed, give it `unavailable` status, clear its stream list and record the check date.
- A single record may appear in multiple categories. The four category IDs are `domestic`, `news`, `sports` and `film`.
- A news record may add `youtubeChannel` (a `UC…` channel ID) to play that channel's current live broadcast. Keep `officialLiveUrl` for apps older than 0.3.0.
- The documentary groups live in the top-level `programmes` list, which apps older than 0.3.0 ignore. Each programme has an `id`, a Persian `name`, a `group` (`documentary`, `wildlife`, `nature` or `science`) and `sourceAttribution`. It also has either `channelRef` (the ID of a catalogue channel to play natively) or YouTube fields: `youtubeChannel` for a live broadcast and/or `youtubePlaylist` (a `PL…` or `UU…` ID). With both, the playlist is the fallback when nothing is live. Never put a group key in a channel's `categories`, because older apps would reject the whole catalogue.
- The `movies` and `series` groups (0.3.2 and later) go in a separate top-level `programmes2` list, using the same fields. Apps up to 0.3.1 ignore `programmes2`, but they reject the whole catalogue if `programmes` contains a group they don't know. From 0.3.2, an unknown group in either list is skipped. Before adding a playlist, check that its videos are full-length and play without signing in: age-restricted videos won't play on the TV. Also play it in the app itself: some owners allow embedding on websites but not in apps (error 150), and titles blocked in Portugal can move to the top of a playlist over time.
- From revision 3 onward, every `film` record needs a unique, nonnegative integer `filmOrder`. Use ranks in the 1000s for Persiana, 2000s for GEM and 3000s for other channels. Keep an existing channel's rank when its availability changes so it returns to the same place.
- Set `origin` to `domestic` for Iranian domestic services or `satellite` for other services. Only domestic news records and BBC Persian are eligible for the News grid. Like other stations, they need a trusted playable source to appear.
- Use clear, broadcaster-authorized HTTPS streams with the formats `hls`, `dash` or `progressive`. List each separately checked source with its attribution, ISO date and a unique priority. Lower numbers are tried first.
- Set a channel to `verified` only after successful video playback. Leave it `unverified` when listed or when playable integration remains untested. Use `unavailable` for a tested feed that fails and `restricted` when access or permission is required.

The player tries the last source that rendered video on that device first. It switches sources after a fatal error, a 16-second startup allowance, or 24 seconds without playback progress. It waits for internet recovery and retries the interrupted source when Android reports a device-wide outage.

The app records a viewing session after 30 seconds of actual playback. Recent viewing carries more weight than older viewing when scheduling checks. All viewing and health data stays on the TV. One bounded check runs at a time, with up to six channel checks in ten minutes. Every third check gives an eligible least-recently-checked channel a turn. Checks pause during playback and while the app is in the background or offline.

The menu and player’s channel strip show stations with a catalogue-verified stream or a locally confirmed playable stream. A confirmed failure across the configured sources removes the station from the menu. The monitor continues checking that station and restores it in its original order when a playable stream returns. An inconclusive check or connection outage keeps the previous visibility. A station without a configured source stays out of the menu until a catalogue refresh supplies one and it is verified.

[0.3.0 verification](VERIFICATION-0.3.0.md) · [GEM stream audit](GEM-VERIFICATION.md) · [Earlier discovery and verification](VERIFICATION.md)
