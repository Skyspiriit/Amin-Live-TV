# P1A implementation and verification

4 December 2026. **Development checkpoint, not a stable release.** Branch `feature/p1a-live-discovery-search`, stacked on cinematic PR #4 / `450bb4e`; main's `e3143d3` roadmap was read and incorporated. No review PR or production branch was merged. The documentation-only main update `d739409` arrived during implementation; it was reviewed and merged into this development branch with its separate P1B Art Deco plan preserved. P1B styling remains outside this task.

## Implemented

- Bounded, off-device Node audit of the six explicit Mahvareh upstream feeds; no new Android library, on-device scraping or runtime dependency on Mahvareh. Persian/English identity and exact URL fingerprints are compared with the catalogue. Credentials/tokens are redacted; VIP, HTTP and header-dependent sources are flagged.
- Native global live-channel search from the compact home menu, category grid and Search remote key. Persian/Arabic letter variants, marks, joiners, digits, English names and stable IDs are supported. It reuses existing typography, themes, cards and visibility/health rules. On-demand programme aliases are excluded.
- OK explicitly opens the TV keyboard; Back closes it and restores results, then exits to the originating category/home focus. Clear, empty state, selected-result restoration and player Back retain the query. Native Up/Down keep their existing direction and category order.
- Native Media3 failures retain automatic failover. Multi-source channels offer **منبع دیگر** with large numbered choices, no URLs/tokens and attempted-state labels. Remote Left/Right moves between failure actions; OK selects. The Menu key also opens configured choices while playing. Only an explicit selection changes source.
- Manual selection cancels pending automatic work and makes one bounded attempt. Its failure offers choices/retry; it does not cycle indefinitely, switch channel or mark all sources unavailable. Successful-source preference updates only after actual first-frame/playing confirmation. Health, viewing-store formats and session accounting remain unchanged.

## Checks

| Check | Result |
| --- | --- |
| JVM tests | 36 debug + 36 release passed, zero failures/errors |
| Android lint | Zero errors; 26 debug / 25 release warnings |
| Builds | Debug APK, release variant and instrumentation package built |
| Audit/security/proposal tests | 7 passed |
| Catalogue preservation / Sports validator | Passed; revision 12 is byte-for-byte unchanged |
| Proposed catalogue patch | Parses with the actual catalogue parser; existing IDs, source prefixes and all series remain |
| API 34 TV emulator, 1080p/density 320 | 15 passed |
| API 34 TV emulator, 720p/density 213 | 15 passed |
| Real public-source Media3 collection | 7 tested; 6 met A/V thresholds through Portugal egress |
| Physical Xiaomi P1A | Not installed/tested: connection went offline before installation |

The 15 tests comprise six existing cinematic/navigation/history tests, six P1A search/keyboard/Back/source-picker tests and three real Media3 fixture tests. Initial tests exposed the keyboard opening on focus; it now opens explicitly on OK and hides when leaving the field. Playback UI tests use a licensed local MP4 and a loopback HTTP failure/recovery server, keeping UI assertions independent of changing live feeds. They exercise automatic bad-to-good failover, bounded manual failure without silent fallback, retained successful preference, endpoint recovery via explicit Retry, failure-action focus and source selection. They do not simulate a physical Wi-Fi disconnection.

The independent API 30 cloud workflow builds an isolated preview and runs all 15 checks at both resolutions. Consult the review PR checks/artifacts for the final run; local API 34 observations are not relabelled as cloud results.

The first cloud build passed, but a separate emulator job hit Maven HTTP 429 before executing tests. CI now builds the app/instrumentation pair once, verifies both package identities and hashes, and distributes that exact-commit pair to the two emulator jobs. Only transient 429 build failures receive a bounded retry; code/test failures stop immediately. No application binary change was required.

## Source findings

The audit processed **2735 source rows**, 2229 distinct URL fingerprints and 506 duplicate rows. 637 rows were flagged by transport/credential/VIP policy. These are source-row counts, not a claim of thousands of unique or playable channels. Twelve shortlisted sources were reviewed.

TV1, TV3, Telewebion Sport 1, Persiana Family, TRT World and Al Jazeera English each decoded hundreds of video frames/audio buffers and accumulated over 20 seconds of active playback. The iFilm Press TV candidate failed with `ERROR_CODE_IO_NETWORK_CONNECTION_FAILED`. Measurements record UTC times, source fingerprints, actual player, device type and confirmed PT egress; speaker sound was not checked because the emulator has no audio output.

Only **TRT World (new news entry)** and the **ncdn Telewebion Sport 1 alternative** enter the separate proposal. TRT's exact URL was corroborated in its own website. Existing source priority/order stays intact; the Sport 1 candidate would be appended. Both the proposed operations and the generated catalogue pass parser/identity tests. No revision was incremented or proposal applied.

Persiana Family and Al Jazeera's tested app-CDN link passed A/V but remain under investigation for exact public-player provenance. DW/Amagi, NHK/PBS and Red Bull/Wurl distribution endpoints remain unverified. The France 24 third-party proxy is excluded pending authorisation; Manoto token-bearing mirrors are rejected. No raw tokens, decryption keys, subscription credentials, Referer impersonation, DRM or geoblock bypass was used. A connection failure is not proof of a geographic block.

[Discovery table](discovery.md) · [Full dated evidence](playback-evidence.json) · [Separate proposed operations](catalogue-proposal.patch.json) · [Source provenance](source-provenance.md).

## APK and data protection

Installable development APK: **5,912,926 bytes (5.64 MiB)**, `3.11.0-p1a-preview` / code 20, signed with the development certificate, label **Amin TV P1A Preview**. Package `com.enigma.aminlivetv.p1a.qa` cannot replace either production or the older QA app. SHA-256: `f954733d6bd57e99bc8083996c4c1fd08079294cb23627d9dca528ff62243482`.

Minimum Android 26; no packaged native-library ABI restriction, compatible by packaging with the Xiaomi's `armeabi-v7a` platform codecs. Actual P1A execution on that hardware remains pending. No new runtime dependency was introduced. The 4.37 MB licensed fixture exists only in the separate instrumentation test APK, not the development or release app APK. The probe Activity is debug-only. Debug cleartext is limited to loopback fixtures; production HTTPS policy is unchanged.

Production package/signing configuration and updater stay intact. All 38 series / 1,134 episodes and catalogue bytes are preserved, as are YouTube/subtitle/documentary/series implementations, theme palettes, intro, health monitoring and viewing-store formats. No VPN or Amin Player change. The family's 3.10.0/code 19 installation was not changed by P1A.

## Remaining acceptance

Owner authorised a separate Xiaomi test copy, but its debugging connection became unavailable before installation. Physical P1A navigation, ARMv7 codec behavior, speaker sound, seating-distance readability, network disconnect/reconnect, performance and long viewing remain open. No P1A install on the family box occurred. Not every existing channel or YouTube/series playback flow was re-viewed. Live checks are dated samples, not permanent availability/rights guarantees.

Review the development APK and proposed sources. The existing permission covers a separate physical QA copy once the box is reachable; catalogue publication and a stable release still require explicit approval. No production catalogue publication, stable tag/release or merge was performed.
