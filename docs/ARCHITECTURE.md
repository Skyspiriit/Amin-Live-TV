# Amin TV architecture

Golden Cinema development preview: **3.12.0/code 21**, based on P1A `4eca2c9` / PR #5 and main roadmap `d739409`. Public production remains 3.9.2. The current task forbids connecting to or modifying the family device.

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
| `LiveChannelSearch` | Bounded local Persian/English normalisation/filtering, existing health rules and stable IDs |
| `YouTubePlayer`, `DocumentaryQueue`, `SubtitlePolicy` | Unchanged official embedded player, external handoff, documentary rounds and caption rules |
| `IntroView` | Unchanged native gold-pour renderer and original hammer sound |
| `ReleaseCheck` / `AppUpdate` | Existing production updater; ordinary QA builds suppress production APK offers |

Production identity remains **`com.enigma.aminlivetv`**, certificate SHA-256 **`ce108de5ce0ebdb7e5d118dc60ac8a2a87899f2553cdb3e9eb6abea1dfe16b3d`**. Historical P1A previews used **`com.enigma.aminlivetv.p1a.qa`**. This branch uses **`com.enigma.aminlivetv.golden.qa`**, label **Amin TV Golden Preview**, and a debug certificate. Neither preview can replace production.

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

See [Golden design](golden-cinema-design.md), [matched benchmark/tests](golden-cinema-verification.md) and [screenshots](golden-cinema-gallery.md). Rendering uses cached native paths/linear gradients, five small vector assets and no new runtime/native dependency. Adapter focus visuals chain existing listeners; all search, player, remote and persistence callbacks retain their behavior. The debug package is `com.enigma.aminlivetv.golden.qa`; production identity/signing remain unchanged. Physical ARMv7 acceptance is pending and explicitly forbidden for this task.
