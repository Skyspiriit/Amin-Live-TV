# Amin TV — cinematic Phase 1

Read `ROADMAP.md`, `docs/DEVELOPMENT_STATUS.md`, `docs/ARCHITECTURE.md`, `docs/cinematic-design-3.10.md` and the verification report before changes.

- Continue the existing app. Work only on its visual quality, usability and lightweight rendering in this checkpoint.
- Amin Player 1.37 is a read-only reference; no Player, VPN, subtitle-translation or content expansion work.
- Preserve production package/certificate, catalogue bytes/IDs/order, viewing stores, playback engines, health monitoring and updater compatibility.
- Phase 2 episode/gap architecture is separate. PR #2 remains unmerged; do not overwrite or automatically merge its overlapping work.
- Use the dedicated branch and prepare a review PR. Do not merge, tag or publish production before owner visual approval.
- Ordinary previews must use `com.enigma.aminlivetv.qa`. Never replace or interrupt the family's production installation. Do not infer physical-device permission from emulator results.
- Keys and credentials stay outside source, logs, artifacts and cloud development environments.
- Run the catalogue preservation checks, both JVM/lint variants and Android TV UI tests at 1080p and 720p. Update development status at tested checkpoints.
