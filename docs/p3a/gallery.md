# P3A — actual emulator before/after

Captured from the unmodified baseline main `9721317` APK and then the development pilot on the same disposable API 34 Android TV emulator. The 1080p baseline capture preceded UI edits; the 720p baseline used that same original APK before installing the pilot. **هزارتو**, episode 1 completed, episode 2 saved at **315.5 seconds**, Golden Cinema palette, standard text scale. Images are unmodified emulator screenshots, not mockups. Catalogue revision 13 is identical. No physical Xiaomi screenshots or tests are claimed.

## Series detail — 1080p

Before: sparse artwork/header and a right-aligned text stack.

![Baseline series detail](screenshots/before-1080p-detail.png)

After: balanced landscape artwork and continuation stage, a clear separate episode action and Persian remote hints.

![P3A series detail](screenshots/after-1080p-detail.png)

## Episode grid — 1080p

Before: five columns of uniform text buttons.

![Baseline episode grid](screenshots/before-1080p-grid.png)

After: six columns of compact chapter cards; episode numbers, watched text and the saved **۵:۱۵** remain explicit. Catalogue numbering and order are unchanged.

![P3A episode grid](screenshots/after-1080p-grid.png)

## Matching 720p evidence

| Screen | Before | After |
|---|---|---|
| Series detail | [Actual 720p baseline](screenshots/before-720p-detail.png) | [Actual 720p pilot](screenshots/after-720p-detail.png) |
| Episode grid | [Actual 720p baseline](screenshots/before-720p-grid.png) | [Actual 720p pilot](screenshots/after-720p-grid.png) |

Additional automated screenshots cover all three palettes at **1.15× text scale** with system animations disabled. The first regression run exposed clipped native font metrics; the final layout allocates sufficient line height instead of weakening those assertions. Fullscreen/4:3 video and live-list evidence uses actual licensed test media, separately from official YouTube acceptance.

## Playback evidence — emulator only

The native list overlays actual decoded test video; opening/browsing it kept the same player and advancing video position. The fixture artwork is original 4:3 test media, not a live channel claim.

![Channel list over actual native test video](screenshots/live-channel-list.png)

Actual official Hezartou playback also passed save/resume and natural-end → next episode testing. The entire WebView fills the playback viewport. YouTube can show its own controls/branding, as below; Amin TV's separate transient controls are tested independently, and YouTube branding is not hidden or covered.

![Actual official YouTube playback](screenshots/real-youtube.png)
