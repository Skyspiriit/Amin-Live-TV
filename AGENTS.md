# Amin TV — P1B Golden Cinema

Read `ROADMAP.md`, `docs/DEVELOPMENT_STATUS.md`, `docs/ARCHITECTURE.md`, `docs/cinematic-design-3.10.md` and the verification report before changes.

- Implement only P1B native Golden Cinema / Art Deco styling. P1A is the functional baseline; style its controls without changing source/search behavior. Measure matched before/after emulator performance.
- Amin Player 1.37 is a read-only reference; no Player, VPN, subtitle-translation or content expansion work.
- Preserve production package/certificate, catalogue bytes/IDs/order, viewing stores, playback engines, health monitoring and updater compatibility.
- Phase 2 episode/gap architecture is separate. PR #2 remains unmerged. This branch is stacked on P1A PR #5 (`4eca2c9`), which includes cinematic PR #4. Concurrent main `5b5da3f` is reconciled, including the original P1B roadmap `d739409` and published catalogue revision 13; no PR is merged automatically.
- Keep `channels.json` byte-identical to approved main revision 13 (`68e406bab6ee9baf431157a69426e86eba7b5eeec10510d732f589ba857d62e6`). Preserve the owner's Iran International exclusion and stable ID. P1C captions remain documentation only in this checkpoint.
- Use the dedicated branch and prepare a review PR. Do not merge, tag or publish production before owner visual approval.
- Golden previews must use `com.enigma.aminlivetv.golden.qa`. The current request forbids any installation or modification on the mother's device, including QA copies. Never connect to or operate that device for this task; use the named disposable emulator only.
- Keys and credentials stay outside source, logs, artifacts and cloud development environments.
- Run the catalogue preservation checks, both JVM/lint variants and Android TV UI tests at 1080p and 720p. Update development status at tested checkpoints.
