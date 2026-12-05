# Cinematic Phase 1 — visual review

All new screenshots below are from the disposable **Android TV API 34 x86 emulator**, not the physical Xiaomi. They are unedited screen captures. Source playlists can change their thumbnails. QA navigation screenshots contain a synthetic 137.25-second bookmark to exercise Continue Watching.

## Matched signed-upgrade comparison

These two screens retain the same actual live/series continuation data across the signed upgrade. The saved saffron theme migrates to Golden Cinema.

| 3.9.2 before | 3.10.0 candidate after |
| --- | --- |
| ![Before upgrade](images/cinematic-3.10/before-upgrade-continue-1080.png) | ![After upgrade](images/cinematic-3.10/after-upgrade-continue-1080.png) |

## Main screens at 1080p

| Screen | Before | After |
| --- | --- | --- |
| Home | [3.9.2](images/cinematic-3.10/before-home-1080.png) | [Golden Cinema](images/cinematic-3.10/1080p-home-cinema.png) |
| Settings | [Seven themes](images/cinematic-3.10/before-settings-1080.png) | [Three reference themes](images/cinematic-3.10/1080p-settings-cinema.png) |
| News grid | [3.9.2](images/cinematic-3.10/before-news-1080.png) | [Candidate](images/cinematic-3.10/1080p-news-grid.png) |
| Iranian library | [Rows](images/cinematic-3.10/before-series-1080.png) | [Artwork cards](images/cinematic-3.10/1080p-series-library.png) |
| Episode list | [3.9.2](images/cinematic-3.10/before-episodes-1080.png) | [Restyled existing list](images/cinematic-3.10/1080p-series-detail.png) |

## Themes and 720p review

| Theme | 1080p home | 720p home | Settings |
| --- | --- | --- | --- |
| سینمای طلایی | [1080p](images/cinematic-3.10/1080p-home-cinema.png) | [720p](images/cinematic-3.10/720p-home-cinema.png) | [720p](images/cinematic-3.10/720p-settings-cinema.png) |
| شب فیروزه‌ای | [1080p](images/cinematic-3.10/1080p-home-turquoise.png) | [720p](images/cinematic-3.10/720p-home-turquoise.png) | [720p](images/cinematic-3.10/720p-settings-turquoise.png) |
| انار مخملی | [1080p](images/cinematic-3.10/1080p-home-pomegranate.png) | [720p](images/cinematic-3.10/720p-home-pomegranate.png) | [720p](images/cinematic-3.10/720p-settings-pomegranate.png) |

720p comparisons: [old home](images/cinematic-3.10/before-home-720.png), [old series](images/cinematic-3.10/before-series-720.png), [new series](images/cinematic-3.10/720p-series-library.png), [old episode list](images/cinematic-3.10/before-episodes-720.png), [new episode list](images/cinematic-3.10/720p-series-detail.png).

## Other preserved category routes and playback

[Iranian channels](images/cinematic-3.10/1080p-grid-domestic.png) · [Sports](images/cinematic-3.10/1080p-grid-sports.png) · [Films/entertainment](images/cinematic-3.10/1080p-grid-film.png) · [Movies](images/cinematic-3.10/1080p-grid-movies.png) · [Documentaries](images/cinematic-3.10/1080p-grid-documentaries.png) · [Wildlife tab](images/cinematic-3.10/1080p-grid-documentary-tab.png) · [Science](images/cinematic-3.10/1080p-grid-science.png) · [Other topics](images/cinematic-3.10/1080p-grid-other-topics.png) · [International series](images/cinematic-3.10/1080p-grid-international-series.png).

[Native live playback](images/cinematic-3.10/after-native-playback-1080.png) · [Official YouTube episode](images/cinematic-3.10/after-series-playback-1080.png) · [Documentary controls](images/cinematic-3.10/after-documentary-playback-1080.png) · [Preserved gold-pour intro](images/cinematic-3.10/after-intro-1080.png).

The corresponding 720p grid captures are in the same directory with the `720p-` prefix. See [verification](verification-3.10.0.md) for what was actually exercised, including playback and upgrade limits. Owner visual approval is still required before production publication.
