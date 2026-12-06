# Amin TV — P1C live Persian news captions

## Active original-app release authorization — 6 December 2026

The owner approved testing and publishing the P3A pilot as the next original-app release: **3.15.0/code 24**. He explicitly allows operating the existing Xiaomi installation, but **do not install or update anything on the family device**; leave its original 3.14.0 installed for his updater check. This overrides earlier no-access/no-release checkpoint restrictions below. Verify new code on emulators/cloud; distinguish those results from baseline installed-app tests on the physical box. Preserve the original package/certificate, catalogue revision 13 and all data formats. Use the existing private local key without exposing it. Publish the exact asset `Amin-Live-TV-v3.15.0.apk` as a normal GitHub release after checks. No VPN, Amin Player, backend/provider or unrelated work.

## Active UI/player task — 5 December 2026

The owner requests a structural cinematic home redesign, compact series detail plus a separate chronological episode grid, and true fullscreen aspect-preserving playback with three-second remote overlays. Implement/test on a dedicated branch and publish a normal original-key update (3.14.0/code 23) after checks. This explicit publication request supersedes historical preview-only restrictions below. Never connect to/install on the family box. Keep Amin Player read-only; preserve catalogue revision 13 byte-for-byte, all stores/IDs, subtitle defaults, working failover and the production package/certificate. No new runtime dependency or VPN/backend changes. Update tests for the intentionally changed layouts, exercise real video/remote controls on disposable emulators, document limitations and capture actual rendered screenshots.

## Current release authorization — 5 December 2026

The owner explicitly requested publishing an update for the original app so the family's installed copy can discover it. Prepare/release 3.13.0 with the original package/key and preserved data; this supersedes the older no-production-publication checkpoint restrictions below. Do not install/access the physical family box. Production keeps the unready live-caption pilot controls hidden; the tested backend/QA preview remain available for development. Do not merge unrelated series/cloud-interface work. Validate the signed APK and update eligibility before publishing. Private key/password stay local, outside source/logs/artifacts; use the existing authorised local signing/publishing setup.

Read `ROADMAP.md`, `docs/DEVELOPMENT_STATUS.md`, `docs/ARCHITECTURE.md`, `docs/cinematic-design-3.10.md` and the verification report before changes.

- Implement the requested P1C off-device English ASR/Persian translation pilot for `dw-english` first, then `france24-english`. Inherit Golden/P1A without redesigning or overwriting them.
- Do not modify Amin Player, VPN or unrelated projects. No paid services, stable release, production catalogue publication or family-device installation/access in this checkpoint.
- Preserve production package/certificate, catalogue bytes/IDs/order, viewing stores, playback engines, health monitoring and updater compatibility.
- Phase 2 episode/gap architecture is separate. PR #2 remains unmerged. This branch is stacked on P1A PR #5 (`4eca2c9`), which includes cinematic PR #4. Concurrent main `5b5da3f` is reconciled, including the original P1B roadmap `d739409` and published catalogue revision 13; no PR is merged automatically.
- Keep catalogue revision 13 and the Iran International exclusion intact. Any verified pilot source configuration must stay separate and reviewable; do not silently publish sources or label untested feeds verified.
- Use the dedicated branch and prepare a review PR. Do not merge, tag or publish production before owner visual approval.
- P1C previews use a separate `com.enigma.aminlivetv.captions.qa` package. Use only a named disposable emulator. Do not connect to, operate, install or update the family's Xiaomi without new explicit permission.
- All models/audio processing stay in the off-device backend; no heavy libraries or API secrets in the APK. Default captions off, only the two supported IDs, bounded events and lifecycle cancellation. Do not expose a working-looking toggle backed by placeholders. Test real ASR/translation with authorised media if a permitted live audio source is blocked; label those results accurately.
- Keys and credentials stay outside source, logs, artifacts and cloud development environments.
- Run the catalogue preservation checks, both JVM/lint variants and Android TV UI tests at 1080p and 720p. Update development status at tested checkpoints.
