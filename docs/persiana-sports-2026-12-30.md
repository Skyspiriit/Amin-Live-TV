# Catalogue revision 14: Persiana Sports 1–4 (30 December 2026)

Owner-approved catalogue-only update. No APK change: installed apps from 3.15.0 pick it up through the
normal remote catalogue update (revision 14 > 13).

## Change

Only these four existing entries changed; every other byte of revision 13 is unchanged.

| ID | Name | Stream |
|---|---|---|
| `persiana-sport` | پرشیانا ورزش ۱ | `https://live.persianasports.net/hls/psports1.m3u8` |
| `persiana-sports-2` | پرشیانا ورزش ۲ | `https://live.persianasports.net/hls/psports2.m3u8` |
| `persiana-sports-3` | پرشیانا ورزش ۳ | `https://live.persianasports.net/hls/psports3.m3u8` |
| `persiana-women-sports` | پرشیانا ورزش بانوان | `https://live.persianasports.net/hls/psports4.m3u8` |

Each changed from `unavailable` with no streams to `verified` with one stream. `persianasports.net` is
Persiana Sports' own domain (the official site persianasports.com moves visitors between the .com and
.net addresses). The older `abntv.live` candidates from `VERIFICATION-0.3.0.md` are not used.

## Evidence (in-app playback, Portugal)

- Network: Vodafone Portugal (country PT), owner's laptop.
- App: QA build (`com.enigma.aminlivetv.captions.qa`, 3.15.0 code with this catalogue bundled) on the
  disposable read-only Google TV emulator `amin_gtv_1080p` (API 30, 1080p). Not tested on the family box.
- Each channel opened from the Sports grid and played about 35 s through Amin TV's Media3 player.
  Log: `AminPlayback: Playing <id> on source 1` for all four; no source switch, no error.
- Screenshots showed live video with the matching on-screen logo: SPORTS.1 (Davis Cup tennis),
  SPORTS.2 (snooker), SPORTS.3 (cycling), WOMEN SPORTS.4 (handball, marked LIVE).
- HLS: plain H.264 MPEG-TS, 4–5 s segments, no encryption, no special headers needed. The server
  reports `X-Viewer-Country`, so availability can depend on country; it served Portugal.

## Checks

`node scripts/check-cinematic-catalogue.cjs`, `node scripts/validate-sports-catalogue.cjs`,
`node --test tools/p1a-audit/audit.test.cjs`, `testDebugUnitTest testReleaseUnitTest lintDebug lintRelease`:
all pass. The unapplied P1A proposal (`docs/p1a/catalogue-proposal.patch.json`, touches `sport1` only) was
rebased onto the revision-14 base hash; it remains unapplied and unapproved.

## Leads reviewed and not used

- `sdm.telewebion.com`: does not resolve outside Iran.
- `cp11.adabmedia.com` (`tv3test`, `varzeshtest`): third-party relay that also serves paid beIN channels.
- `stream.live12.ir`: unofficial football restream site.
- شبکه سه and شبکه ورزش already play from Telewebion in Portugal (tested 25 December 2026, release 3.15.0).
