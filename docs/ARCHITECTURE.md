# Amin TV architecture

Phase 1 candidate: **3.10.0 / code 19**, based on `main` commit `d8aaa60` (production application code `8d37208`, release 3.9.2/code 18). Production has not been replaced.

One Kotlin Android application with native Activity/View screens. JDK 17, Gradle 8.13, AGP 8.13.2, Kotlin 2.2.21, SDK 35, minimum Android 26. Runtime dependencies remain Media3 1.8.0 player/HLS/DASH/UI. The new AndroidX dependencies are instrumentation-only.

| Component | Responsibility |
| --- | --- |
| `MainActivity` | Home, category grids/tabs, native playback overlays, remote navigation and update notices |
| `AppTheme` | Three exact Amin Player palettes; migration of the existing `appearance/theme` key |
| `CinematicUi` | Bundled Persian typography, shared surfaces, focus, static theme lighting and playback title styling |
| `IranianSeriesActivity` | Poster library, existing chronological episode list, playback controls and progress lifecycle |
| `IranianSeries` / `SeriesProgress` | Unchanged stable episode/video IDs, exact-position bookmarks and continuation |
| `CatalogueStore` / `CatalogueParser` | Unchanged bundled/cache-first catalogue and bounded remote refresh |
| `LivePlayer`, `ChannelHistory`, `ChannelMonitor`, `StreamProbe` | Unchanged Media3 playback, first-frame confirmation, source failover and channel health |
| `YouTubePlayer`, `DocumentaryQueue`, `SubtitlePolicy` | Unchanged official embedded player, external handoff, documentary rounds and caption rules |
| `IntroView` | Unchanged native gold-pour renderer and original hammer sound |
| `ReleaseCheck` / `AppUpdate` | Existing production updater; ordinary QA builds suppress production APK offers |

Production identity remains **`com.enigma.aminlivetv`**, certificate SHA-256 **`ce108de5ce0ebdb7e5d118dc60ac8a2a87899f2553cdb3e9eb6abea1dfe16b3d`**. Debug previews use **`com.enigma.aminlivetv.qa`**, label **Amin TV Preview**, and a debug certificate. They cannot replace production.

## Data and compatibility

`channels.json` remains byte-for-byte identical to production revision 12: SHA-256 `0feb14ef663c828a14a186febb0b693fe8f2944df16703162f6fd52969870aba`. No channel, programme, episode, sorting, source, visibility or subtitle fields change. There are still 38 Iranian series and 1,134 playable episode records.

Preserve `viewing`, `iranian-series-progress`, `channel-health`, `documentary-rounds`, `appearance`, `update`, and the internal cached catalogue. Bookmark series/episode/video IDs and fractional seconds are unchanged. The only migration replaces a legacy theme string with its closest supported palette; all other preferences survive.

The catalogue still refreshes from public `main/channels.json`. Production GitHub discovery, APK verification and Android installation confirmation retain their existing flow. Building a candidate does not make the TV download it.

## Visual reference and boundaries

Theme tokens come directly from Amin Player v1.37 (`b41eb253`), `AppThemes.kt` and `tv.css`. Vazirmatn uses the same pinned upstream version as Player 1.39, in Android-compatible TrueType form; the license and source checksums are bundled. Amin Player is read-only, with no runtime dependency or source change.

Phase 1 changes presentation, not the episode model/selector architecture. Separate unmerged PR #2 contains the later episode-card/gap work; it is not merged into this candidate. Coordinate overlapping `IranianSeriesActivity`/build changes explicitly before integrating it. No VPN or content discovery work belongs in this phase.
