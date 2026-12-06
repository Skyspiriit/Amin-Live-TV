# Amin TV architecture

**Current work:** owner-approved promotion of P3A to original **3.15.0/code 24**, preserving package/signing/data formats. Publication is authorized; **installing/updating the family box is forbidden**. Only its installed 3.14 baseline can be physically tested. See [current development status](DEVELOPMENT_STATUS.md); the [P3A development checkpoint below](#p3a-development-checkpoint--6-december-2026) records the historical preview-only gate.

Published original-app baseline is now **3.14.0/code 23**, release source `235725a`, runtime `5d77043` merged through PR #9. [Public binary / actual updater evidence](releases/v3.14.0-verification.json). Catalogue/store formats and package/certificate are unchanged. The old original 3.13 app detected/installed the public release on an emulator with synthetic data retained. Physical family-device access/install remains forbidden; real YouTube acceptance remains blocked in this emulator environment and is not reported as passed.

Current UI/player candidate **3.14.0/code 23** is based on published `main` `1a21800`. `CinemaCardArt` supplies static native home illustrations; `PlaybackOverlay` owns independent transient video chrome with a three-second remote-interaction deadline. `IranianSeriesActivity` now has library → compact detail → recycling episode grid, plus full-viewport playback. Bookmark/catalogue models are unchanged. `LivePlayer` explicitly distinguishes user pause from stream stalls; `PlayerView` uses FIT. See [3.14 design and checks](cinema-player-3.14.md). The debug package remains the existing isolated `.captions.qa` identity, now labelled **Amin TV UI Preview**; the production identity/key is unchanged. Normal signed publication is authorised, family-device access/install is not.

Original-app release checkpoint: **3.13.0/code 22**, incorporating Golden Cinema `28f122f`, P1A `4eca2c9` and the P1C components. Owner-authorised publication on 5 December uses the original package/certificate. Preview identity remains separate; live-caption setup/toggle controls are debug-only until the live-input gates are resolved. No connection to or modification of the family device is authorised.

One Kotlin Android application with native Activity/View screens. JDK 17, Gradle 8.13, AGP 8.13.2, Kotlin 2.2.21, SDK 35, minimum Android 26. Runtime dependencies remain Media3 1.8.0 player/HLS/DASH/UI. The new AndroidX dependencies are instrumentation-only.

| Component | Responsibility |
| --- | --- |
| `MainActivity` | Home, category grids/tabs, native playback overlays, remote navigation and update notices |
| `AppTheme` | Three exact Amin Player palettes; migration of the existing `appearance/theme` key |
| `CinematicUi`, `DecoDrawable`, `DecoRule` | Native cached Art Deco gradients/paths, 180ms/1.035x focus, adapter selection visuals, bundled Persian typography, stage lighting and playback titles |
| `IranianSeriesActivity` | Poster library, existing chronological episode list, playback controls and progress lifecycle |
| `IranianSeries` / `SeriesProgress` | Unchanged stable episode/video IDs, exact-position bookmarks and continuation |
| `CatalogueStore` / `CatalogueParser` | Unchanged bundled/cache-first catalogue and bounded remote refresh |
| `LivePlayer`, `SourceChoice`, `ChannelHistory`, `ChannelMonitor`, `StreamProbe` | Existing automatic Media3 failover and health; explicit one-attempt source choices with unchanged stores |
| `LiveCaptionTimeline`, `LiveCaptionConnection`, `LiveCaptionUi` | Bounded programme-clock cues, private pinned HTTPS polling/Keystore pairing, optional RTL overlay; only the two news IDs |
| `backend/live-captions` | Separate Python HLS/audio → pinned local ASR/MT → TLS text service; never built into the APK |
| `LiveChannelSearch` | Bounded local Persian/English normalisation/filtering, existing health rules and stable IDs |
| `YouTubePlayer`, `DocumentaryQueue`, `SubtitlePolicy` | Unchanged official embedded player, external handoff, documentary rounds and caption rules |
| `IntroView` | Unchanged native gold-pour renderer and original hammer sound |
| `ReleaseCheck` / `AppUpdate` | Existing production updater; ordinary QA builds suppress production APK offers |

Production identity remains **`com.enigma.aminlivetv`**, certificate SHA-256 **`ce108de5ce0ebdb7e5d118dc60ac8a2a87899f2553cdb3e9eb6abea1dfe16b3d`**. Historical P1A/Golden previews used `.p1a.qa` / `.golden.qa`. This branch uses **`com.enigma.aminlivetv.captions.qa`**, label **Amin TV Captions Preview**, and a debug certificate. It cannot replace production. Signing configuration and production release workflow are unchanged; no production key is loaded for this checkpoint.

## Data and compatibility

`channels.json` remains byte-for-byte identical to production revision 13: SHA-256 `68e406bab6ee9baf431157a69426e86eba7b5eeec10510d732f589ba857d62e6`. No channel, programme, episode, sorting, source, visibility or subtitle fields change. There are still 38 Iranian series and 1,134 playable episode records.

Preserve `viewing`, `iranian-series-progress`, `channel-health`, `documentary-rounds`, `appearance`, `update`, and the internal cached catalogue. Bookmark series/episode/video IDs and fractional seconds are unchanged. The only migration replaces a legacy theme string with its closest supported palette; all other preferences survive.

The catalogue still refreshes from public `main/channels.json`. Production GitHub discovery, APK verification and Android installation confirmation retain their existing flow. Building a candidate does not make the TV download it.

## Visual reference and boundaries

Theme tokens come directly from Amin Player v1.37 (`b41eb253`), `AppThemes.kt` and `tv.css`. Vazirmatn uses the same pinned upstream version as Player 1.39, in Android-compatible TrueType form; the license and source checksums are bundled. Amin Player is read-only, with no runtime dependency or source change.

Phase 1 changes presentation, not the episode model/selector architecture. Separate unmerged PR #2 contains the later episode-card/gap work; it is not merged into this candidate. Coordinate overlapping `IranianSeriesActivity`/build changes explicitly before integrating it. No VPN or content discovery work belongs in this phase.

## P1A boundaries

Search is another native MainActivity screen using the existing adapter and shared history/monitor. The parser now retains the existing optional English name and internally distinguishes programme aliases; JSON/schema and saved data formats do not change. Source selection passes stable configured priorities, never raw URLs in the UI. Automatic mode stays unchanged; manual mode returns after a failed explicit attempt and updates preference only on real playback. Source-audit tools and media fixtures are off-device/test-only. See [P1A verification](p1a/verification.md).

## P1B rendering checkpoint

The following describes the inherited Golden baseline; this branch adds the P1C components below.

See [Golden design](golden-cinema-design.md), [matched benchmark/tests](golden-cinema-verification.md) and [screenshots](golden-cinema-gallery.md). Rendering uses cached native paths/linear gradients, five small vector assets and no new runtime/native dependency. Adapter focus visuals chain existing listeners; all search, player, remote and persistence callbacks retain their behavior. The debug package is `com.enigma.aminlivetv.golden.qa`; production identity/signing remain unchanged. Physical ARMv7 acceptance is pending and explicitly forbidden for this task.

## P1C caption boundary

Media3 exposes only a read-only HLS programme-clock snapshot; source fingerprints and the reusable timeline window are cached outside the 100ms display loop. Playback engines, automatic failover, audio configuration and stores retain their behavior. Menu adds the caption action only on the two native news IDs; the remote Caption key toggles directly. Existing arrows, short OK and Back retain their mappings. Captions start off and cancel on channel/source/exit/app stop. Existing recorded YouTube/series caption policy is untouched.

The private `live-caption-service/encrypted` preference contains an AES-GCM/Android-Keystore-protected pairing record. No user-data migration or embedded token/key. The caption-specific pinned TLS client does not modify Media3/system trust. At most 32 bounded cues are synchronized to HLS programme time and expire using monotonic device time. Unknown programme clocks, paused/buffering video, failed transport and stale cues show no old text. Source changes close polling rather than continuing backend work for another feed.

Backend sources are an owner-reviewed allowlist with permission/attribution, separate from the unchanged public catalogue. Python/PyAV/Whisper/NLLB run off-device; only text is sent to TV. Models and private keys remain outside GitHub/APK. The owned test stream is explicitly labelled «محتوای آزمایشی — خبر زنده نیست». Live broadcaster translation remains blocked; [P1C evidence](p1c/verification.md) distinguishes actual DW A/V from authorised test-media ASR/translation. See [backend setup](../backend/live-captions/README.md).
## P3A development checkpoint — 6 December 2026

Branch `feature/p3a-series-playback`, based on `9721317`. This checkpoint is a development preview only; **no production release or family-device install is authorized**. The production version/code/package/signing configuration remain 3.14.0/23/`com.enigma.aminlivetv`; debug uses `.captions.qa` and suffix `-p3a-preview`.

The series detail uses a balanced landscape-artwork/continuation stage and a separate six-column recycled chapter grid (four on narrower screens). `SeriesProgress`, episode IDs and catalogue parsing are unchanged. Natural completion saves the finished episode before posting a generation-guarded next-episode transition. Leaving, stopping, pausing the Activity and destroying the player invalidate pending transitions. The next episode uses its existing bookmark and defaults captions off.

`SeriesEpisodePlayer` is a small lifecycle/testing interface: the sole production implementation remains `YouTubePlayer` and the official IFrame API. A non-exported debug Activity substitutes existing Media3 only for licensed loopback test media on a verified emulator; it is absent from release builds and never bypasses YouTube restrictions.

`LiveChannelList` is a recycled native list over the original fullscreen video rectangle. Opening/browsing/dismissing it does not touch the player. Only selecting a different eligible, visible live channel tunes. OK opens it; UP/DOWN selects; BACK closes; LEFT or its **کنترل پخش** button accesses the existing transient playback controls. Existing MENU/source selection, caption policy and failover remain in their current implementations. YouTube on-demand/documentary fallback keeps its existing OK/next-documentary behavior.

---
