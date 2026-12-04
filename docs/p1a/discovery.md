# P1A source audit

Generated 2026-12-04T13:57:54.602Z. Catalogue revision 12 is unchanged. Upstream verification claims are not Amin TV playback evidence.

| Feed | Rows | Snapshot / failure |
| --- | ---: | --- |
| [iptv-fas](https://iptv-org.github.io/iptv/languages/fas.m3u) | 201 | 04dc5b05bba433144a774121fa6e6a5aebf343591bd5120669629e337a505c5c |
| [iptv-ir](https://iptv-org.github.io/iptv/countries/ir.m3u) | 182 | 7be0bfd4b43a9af980870932c912ea226eb97a6820e15680c7df895a7999eb50 |
| [persiana](https://raw.githubusercontent.com/Samhouston010/persiana-tv-epg/main/final.m3u) | 188 | afd37a89aa7fc8ef4eb802e17047067a02a9e85687f14f9cf037562962438ca9 |
| [darknama](https://raw.githubusercontent.com/DarkNamaTv/FaTv/main/data/channels.json) | 574 | 1e86c40f8acf287f459eee1d3ee19269622f2139d8050e5b97d3dc17d5047f15 |
| [iptv-news](https://iptv-org.github.io/iptv/categories/news.m3u) | 1067 | dc9f1dab2b14d5653bbefc52423db537cd58c529b808642e3f52e52c0ab512fe |
| [iptv-sports](https://iptv-org.github.io/iptv/categories/sports.m3u) | 523 | 5f11f37a99c5cb217e3e470cc0fbfd52ebbe44ed111ca6cd5efc64977552e5e2 |

{"rows":2735,"uniqueUrls":2229,"duplicateUrls":506,"identities":2152,"existingUrlMatches":172,"existingIdentityMatches":503,"rejected":637}

| Candidate | Existing/proposed ID | Status | Action | Attribution / caveat |
| --- | --- | --- | --- | --- |
| IRIB 1 (1080p) | tv1 | Portugal A/V decode passed | existing source retained | [undefined](https://telewebion.com/live/tv1) Existing official source; compare actual playback without headers. |
| IRIB 3 (1082p) | tv3 | Portugal A/V decode passed | existing source retained | [undefined](https://telewebion.com/live/tv3) Existing source, not a new channel. |
| تلوبیون اسپرت 1 | sport1 | Portugal A/V decode passed | existing-channel fallback | [undefined](https://telewebion.com/live/sport1) Sports rights can vary per event; no permanent region guarantee. |
| Persiana Family | persiana-family | Portugal A/V decode passed | investigate | [undefined](https://www.persianagroup.tv/live.html?ch=family) Portugal A/V passed; official site could not be fetched securely. Retain the current approved source; investigate this alternate before proposing it. |
| TRT World | trt-world | Portugal A/V decode passed | new candidate | [undefined](https://www.trtworld.com/live) Exact stream URL independently found in TRT World own public website; Portugal A/V passed. |
| Al Jazeera English (1080p) | aljazeera-english | Portugal A/V decode passed | investigate | [undefined](https://www.aljazeera.com/video/live/) Portugal A/V passed and official live page exists; this exact app-CDN endpoint was not corroborated in the retrieved page. Retain the official YouTube route and investigate. |
| DW English (1080p) | dw-english | not playback verified | investigate | [undefined](https://www.dw.com/en/live-tv/channel-english) Amagi/distributor stream is not proven to be the same official DW public-player feed; investigate. |
| France 24 English (1080p) | france24-english | not playback verified | reject | [undefined](https://www.france24.com/en/live) Third-party proxy; no broadcaster authorisation evidence. Do not test/import this proxy. |
| NHK World | nhk-world-japan | not playback verified | investigate | [undefined](https://www3.nhk.or.jp/nhkworld/en/live/) PBS distribution endpoint; current distribution permissions and Portugal availability need confirmation. |
| Red Bull TV (1080p) | red-bull-tv | not playback verified | investigate | [undefined](https://www.redbull.com/int-en/live) Rakuten/Wurl distribution feed; do not assume third-party redistribution rights. |
| آی‌فیلم فارسی | ifilm | Media3 playback failed in this run | investigate | [undefined](https://www.ifilmtv.ir/) Broadcaster-owned endpoint; confirm Persian programme identity before catalogue review. |
| Manoto | manoto | rejected | reject | [undefined](https://www.manototv.com/) Token-bearing mirror rejected; no token reuse or extraction. |

Full URLs, fingerprints, duplicate counts, provenance and bounded playback evidence are in discovery.json. Raw feed snapshots are local build outputs, not APK assets. No findings are published to the catalogue automatically.
