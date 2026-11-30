# Phase 1 cinematic UI design

Requested 30 November 2026; branch `feature/cinematic-ui-3.10`. Functional baseline: production 3.9.2 plus the newer documentation on `main` at `d8aaa60`. The current Player release is 1.39; Player **1.37 remains the primary visual reference** as requested. Neither Player nor any VPN project is modified.

## Reference tokens

Colors are copied from [Player 1.37 AppThemes.kt](https://github.com/Skyspiriit/Amin-Player/blob/v1.37/app/src/main/java/com/enigma/farsilandtv/AppThemes.kt) and [tv.css](https://github.com/Skyspiriit/Amin-Player/blob/v1.37/app/src/main/assets/tv.css).

| Theme | Background | Panel | Raised / selected | Text | Muted | Accent / focus |
| --- | --- | --- | --- | --- | --- | --- |
| سینمای طلایی | `#141114` | `#1F1A1B` | `#2C251E` / `#3B3127` | `#FBF3E4` | `#CFC1A8` | `#F2B544` / `#FFD062` |
| شب فیروزه‌ای | `#08142A` | `#0E1F3B` | `#15305A` / `#1E3E6F` | `#EEF7FF` | `#A9C3DD` | `#2FE0D0` / `#66F6E8` |
| انار مخملی | `#1B0A11` | `#27101A` | `#3D1824` / `#4D2131` | `#FBEFDF` | `#DFC6B0` | `#D98B52` / `#F4AB72` |

Legacy mappings: `golden`/`saffron` → `cinema`; `emerald`/`lapis`/`turquoise` → `turquoise`; `violet`/`ruby` → `pomegranate`. Unknown values use cinema. Only `appearance/theme` is migrated. Animation/sound switches and every other store retain their values.

## Presentation

- A 64dp header keeps the existing gold TV mark, compact section shortcuts, Settings and a subdued Persian date/clock. Section shortcuts still jump to the first category in their section.
- Continue Watching stays near the top as 280×92dp landscape cards with the existing title artwork/logo and episode/channel identity. There is no fabricated progress percentage when the stored bookmark has no duration.
- Category cards share four equal-width slots and 70dp height, including the two series entries. Section order and all existing category hubs are preserved. Empty/source-less tiles remain hidden by the existing rules.
- Channel/programme grids use denser consistent cards, scaled logos, restrained source labels, two-line Persian titles and the same focus outline. International series use artwork cards. Existing ordering, health rules and saved selection are unchanged.
- The Iranian library uses five-column artwork cards at the tested TV viewport, with titles and the existing complete/partial/ongoing information. The chronological episode selector is only restyled in this phase; no new gap records, renumbering, data schema or episode-count assumptions are introduced.
- Native and YouTube title overlays share type, corners, translucent surfaces and margins. Documentary actions retain their upper placement, clear of YouTube captions and bottom branding; the opposite title bubble has a bounded width. The live strip uses 52dp items and the shared translucent scrim; native channel information remains visible with it; using the remote during YouTube playback reveals the current tile title again.
- Settings has three compact color previews, the two original startup switches and an explicit close action. Back restores focus to Settings.

## Rendering and accessibility

Bundled Regular/Bold Vazirmatn matches the family’s latest Persian typography. Primary labels remain 18–26sp; compact navigation/secondary metadata use smaller type. Text uses first-strong RTL direction and mixed-direction version labels are isolated correctly.

The existing line icons are reused. Normal borders are thin; focus gets the reference theme's stronger border and a small 120ms lift. Reduced-motion settings are respected. Static lighting shaders are cached when bounds change; no per-frame shader allocation, blur framework, new video asset or runtime library is added. Three obsolete fantasy JPEGs (792,766 bytes) are removed. The original startup renderer, TV mark and hammer audio remain unchanged.

Native layouts retain Android’s D-pad focus handling, remembered grid positions and Back behavior. The candidate must pass the two-resolution navigation tests before review. Seating-distance readability, overscan and rendering on the real Xiaomi still require device acceptance.
