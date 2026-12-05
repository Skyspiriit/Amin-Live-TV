# P1A source provenance

Reviewed 4 December 2026. No upstream application code, scraper, logos or decryption material were copied. The tool is independently written with Node built-ins.

- [Mahvareh Pages source](https://github.com/mahvareh-online/mahvareh-online.github.io/tree/77a896ef52574ff5a1c080803425a5d6cdd8793b): `docs/app/data.js`, `docs/tv/app.js`, `docs/tv/index.html`.
- [Mahvareh upstream](https://github.com/mahvareh-online/mahvareh-online/tree/12e13aff466b14e9367ac17d900ef9eb61a6bc97): README and `tgcloud/lib/catalog.js`. Neither repository advertised a licence in the GitHub metadata reviewed. Their URLs/UX ideas are discovery references, not permission to copy code or redistribute video.
- [IPTV-org](https://github.com/iptv-org/iptv): public language/country/news/sports playlists; Unlicense/CC0 for repository data is not a licence to the linked broadcasts.
- [Persiana aggregation repository](https://github.com/Samhouston010/persiana-tv-epg): public `final.m3u`. It describes official Telewebion API inputs but is itself an aggregator, not blanket broadcaster authorisation.
- [DarkNama/FaTv](https://github.com/DarkNamaTv/FaTv): public `data/channels.json`. Its README describes APK/feed extraction and encrypted mirrors; no permission or extraction instructions were followed. We did not open key/IV reports, decrypt feeds, impersonate headers or copy scraped logos. Broadcaster URLs require independent checks.

The browser TV app loads local `hls.min.js`; Amin TV retains native Media3 and imports no hls.js/browser framework. Its name-search alternate strategy is not reused: Amin TV's alternatives stay within the exact selected channel's configured sources.

[TRT World's own public page](https://www.trtworld.com/) contained `https://tv-trtworld.medya.trt.com.tr/master.m3u8`, matching the candidate. The exact page response/final URL, UTC time and SHA-256 are in [official-page evidence](official-pages.json). The [Telewebion Sport 1 page](https://telewebion.com/live/sport1) and broadcaster-controlled Telewebion source are attributed in the proposed source. Measured streams carry no supplied cookies, Referer override or private tokens.

Persiana's site could not be fetched securely in this run. Al Jazeera's public live page was fetched, but the exact candidate app-CDN URL was not corroborated there. Those links remain candidates despite passing decode. No unauthorised source is promoted merely because it played.

Raw feed snapshots remain in ignored local build output; the report records their retrieval dates and hashes. Re-running with `--fetch` intentionally creates a newly dated audit, since live feeds change. Offline reproduction of old counts requires those cached snapshots. Published evidence is the small reviewed selection and measurements, not the thousands of raw entries.
