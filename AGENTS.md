# Amin TV — P1A implementation

Read `ROADMAP.md`, `docs/DEVELOPMENT_STATUS.md`, `docs/ARCHITECTURE.md`, `docs/cinematic-design-3.10.md` and the verification report before changes.

- Continue the existing app. Implement ROADMAP P1A: off-device source audit, global live search and explicit alternative-source selection. Preserve the cinematic interface from PR #4.
- Amin Player 1.37 is a read-only reference; no Player, VPN, subtitle-translation or content expansion work.
- Preserve production package/certificate, catalogue bytes/IDs/order, viewing stores, playback engines, health monitoring and updater compatibility.
- Phase 2 episode/gap architecture is separate. PR #2 remains unmerged. This branch is stacked on PR #4 and incorporates the main-branch e3143d3 roadmap; neither PR is merged automatically.
- Use the dedicated branch and prepare a review PR. Do not merge, tag or publish production before owner visual approval.
- Ordinary previews must use `com.enigma.aminlivetv.qa`. Never replace or interrupt the family's production installation. Do not infer physical-device permission from emulator results.
- Keys and credentials stay outside source, logs, artifacts and cloud development environments.
- Run the catalogue preservation checks, both JVM/lint variants and Android TV UI tests at 1080p and 720p. Update development status at tested checkpoints.
