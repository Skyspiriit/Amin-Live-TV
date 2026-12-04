# P1A bounded source audit

Node 22 or newer; built-in modules only. This folder is not an Android source/asset directory.

```sh
node --test tools/p1a-audit/audit.test.cjs
node tools/p1a-audit/audit.cjs --fetch
# Reproduce a report using the saved feed snapshots without refreshing:
node tools/p1a-audit/audit.cjs
```

Six explicit upstream feeds are capped at 4 MiB each and 5,000 M3U entries per feed. FaTv sources are
capped at eight per record. Fetched bytes and timestamps/checksums are cached in ignored
`build/p1a-audit/`. Code and M3U directives from upstream are never executed. Userinfo, subscription
paths and token queries are redacted; exact URL fingerprints preserve duplicate accounting even when
the display URL is redacted. HTTP, private destinations, VIP flags and Referer/player requirements
are surfaced rather than silently imported. Browser CORS restrictions do not prove Media3 failure.

`review.json` is a deliberately small, manually reviewed shortlist. The report compares URL and
Persian/English identity with the existing catalogue. A third party's playlist/HTTP verification is
never decode evidence. No catalogue edit, revision bump, runtime network dependency or publication
occurs. Report/proposal files live in `docs/p1a/`; raw snapshots stay out of Git/APKs.

Real playback collection is an explicit opt-in instrumentation run of `P1aLiveAuditTest`, using the
same `LivePlayer` and Media3 1.8.0 as the app. Supply at most ten approved, public HTTPS sources as
base64 JSON in the `auditSources` instrumentation argument. Each object has `id`, `name`, `url`.
It requires the isolated `com.enigma.aminlivetv.p1a.qa` package. Physical runs additionally require
`allowPhysicalQa=true` and the expected Xiaomi model; owner permission is required first.

The audit stores source fingerprints, UTC timestamps, region-check result, hardware type, decoded
video frames/audio output buffers and at least 20 seconds of active playback. It saves results in
the QA app's internal `files/p1a-checks/playback-evidence.json`. Export via the QA app's own debug UID:

```sh
adb -s DEVICE exec-out run-as com.enigma.aminlivetv.p1a.qa cat files/p1a-checks/playback-evidence.json
```

Copy that JSON to `docs/p1a/playback-evidence.json` and rerun the audit. Only records with matching
URL fingerprints, Portugal egress, Media3 A/V thresholds, no playback error and independently
reviewed broadcaster provenance can enter the separate proposal. A result being collected does
not mean that particular source passed. HTTP 403 alone does not establish a geographic restriction.

`docs/p1a/catalogue-proposal.json` is a proposal, not a live catalogue. Review permissions, channel
identity, existing route behavior and current availability before approving publication. Snapshot
hashes/timestamps allow comparisons to be reproduced; future live availability can change.
