# P1B — Golden Cinema implementation

4 December 2026. Branch `feature/golden-cinema-ui`, development version 3.12.0/code 21. Functional parent: P1A `4eca2c9` / PR #5, including main roadmap `d739409`. This is a stacked review checkpoint, not a production release. The current task explicitly forbids connecting to, installing on or modifying the family's Xiaomi, even a QA copy.

## Native visual language

`DecoDrawable` renders a chamfered theatre-door frame, a three-stop charcoal/bronze metal gradient, an inset fine keyline, stepped corner returns, an upper glint and a dark lower bevel. Focus adds two translucent concentric strokes and a solid illuminated edge. These are native paths and cached linear gradients, without blur, fullscreen compositing, wallpaper, bitmap assets or graphics libraries. Geometry, paths, Paint and shaders are retained; `draw()` allocates no objects. The static background uses one stage wash and thin architectural corner lines instead of the previous two full-screen radial washes.

Existing `cinema`, `turquoise` and `pomegranate` tokens and preference keys remain exact. The default has warm gold/bronze; alternate saved themes retain their cyan/copper identity. Normal, highlighted, pressed, disabled and focused surfaces are distinct. Five new native vector drawings coordinate live TV, cinema, series archive, discovery/search and settings. Existing category-specific symbols remain recognisable. No new font, texture, audio, video, runtime dependency or native library is added.

Ordinary cards need only **three draw calls**: the beveled gradient fill, the outer edge, and one combined path for inset engraving/corner returns. The focused state adds two translucent glow strokes. The gradient itself supplies the upper glint and lower shading; separate highlight/shadow draw passes are unnecessary. No raster surface cache is added.

`CinematicUi` retains bundled OFL Vazirmatn Regular/Bold and first-strong RTL text. Golden Settings and the source-choice dialog explicitly use the bundled family; the unchanged window theme avoids an unnecessary global font override. Elderly-facing primary text sizes and the existing layout/routes remain; long labels use at most two lines, with ellipsis and full accessible names. Section rules are decorative backgrounds and do not alter the shortcut scroll targets.

## Focus and spacing

Native focus grows a control to **1.035x over 180ms**, using a cached decelerating interpolator. Reversal cancels the previous transition from its current value. System animations disabled means immediate scale and the same unmistakable static border; no continuous animator runs. Existing focus listeners are chained, including the search keyboard's hide behavior.

During a transition, Android's native `withLayer()` temporarily caches only that control so decorated paths are not replayed for every scaled frame. It restores the prior layer at completion/cancellation; reduced motion never creates a layer. There is no permanent grid/window cache. The reversal test also checks that both controls return to `LAYER_TYPE_NONE` after settling. This is a bounded native control cache, not a fullscreen graphics effect.

Depth comes from the beveled gradient and warm edge. Native elevation stays zero: convex-path cast shadows can add a costly blurred mask on older/software GPUs. No shadow-mask allocation or fullscreen lighting effect is used for focus.

Adapter selection is handled separately from individual-control focus: the existing GridView/ListView retains all key/click/selection handling, while the selected child gets only visual activation and scale. Losing parent focus removes the visual lift. Six-dp grid edge padding and existing 12dp gutters reserve poster growth; episode rows reserve 18dp horizontal inset and an 8dp divider. The adapter selector stays transparent; the activated child draws the sole focus frame, avoiding doubled borders. Initial/recycled child activation is reconciled after native layout. Grid/list clipping is disabled within the padded viewport. Tests measure transformed rectangles against neighbouring items. Existing 128/216dp channel cards become 160/248dp to reserve two actual Vazirmatn lines plus official-source metadata; Iranian posters remain 224dp with a 120dp image and 22dp metadata. Home cards remain 70dp, with less inner vertical padding. Episode rows remain compact and chronological, with an explicit restored-selection inset.

## Coverage and preservation

Shared presentation covers home shortcuts/category/Continue Watching cards, grids, Iranian posters and chronological episode rows, tabs, Settings and theme previews, live search/input/results, native/YouTube titles, documentary pause/Next, live strip, failure Retry and numbered source choices. Raw URLs and source-selection callbacks remain untouched. Controls retain their existing placement, including the YouTube caption/branding clearance.

No new catalogue/source edit: the concurrent approved main revision 13 is carried byte-for-byte, including the owner's Iran International exclusion. No player-engine change, new P1A functionality, history/progress migration, updater change, intro rendering/audio change, key mapping or Player/VPN change. Release identity and signing configuration remain original. Only the debug build uses `com.enigma.aminlivetv.golden.qa` / **Amin TV Golden Preview**, separate from production and earlier previews. CI artifacts contain the installable debug-signed development APK; production signing secrets are not needed or uploaded. An unsigned release build validates compatibility but is not distributed as an installable release.

## Review gates

See [verification and matched performance](golden-cinema-verification.md) and [actual screenshots](golden-cinema-gallery.md). Full P1B acceptance remains open until the owner approves visual review and separately authorises low-end ARMv7 hardware testing. Emulator speed cannot establish Xiaomi frame rate or real-room readability.
