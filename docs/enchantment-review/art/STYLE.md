# Artifact pixel-art direction

[Sprite reference](README.md) · [Artifact designs](../04-artifacts.md)

## Approved direction

**Skybound Heart candidate A is approved. Artifacts and ingredients remain native 16×16.**
The rune carrier is the sole user-authorized 32×32 exception. Its calcite tablet and amethyst vein use
doubled 16px pixels; only its glyph workspace uses the finer grid. Other 32×32 sprites remain prohibited.
The approved Heart is preserved exactly. The remaining artifacts, ingredients, and rune base
have been redrawn with the same deliberate pixel clusters, clear silhouettes, and material depth.

Matching vanilla dimensions and colors alone did not make the first set convincing.
The Heart's approval establishes drawing direction; other sprites remain subject to visual review.

## Drawing requirements

- Generate artwork only through deterministic code, with editable drawing sources in `tools/`.
- Draw artifacts and ingredients directly on a single 16×16 square grid. Each map character is one
  source pixel. Draw the rune tablet and vein on the same coarse grid, then double its pixels into 32×32.
- Enlarge documentation previews only by a whole-number nearest-neighbor scale. Large preview
  sheets are presentation layouts, not higher-resolution source artwork.
- Build diagonal edges from horizontal and vertical pixel steps. Do not use antialiasing, smooth
  rotations, fractional coordinates, or larger source images reduced into sprites.
- Use coherent dark, midtone, light, and highlight clusters for material planes. Light comes from
  upper left; lower edges, inner seams, and recessed walls remain darker.
- Keep highlights restrained and connected to a readable plane. Palette counts verify files;
  silhouettes and shading still require visual review at native and enlarged sizes.
- Keep every artifact recognizable by its own silhouette and materials. The approved Heart's purple
  gem and pale wings guide drawing quality, not a requirement that every artifact use those colors.

## Skybound Heart reference

| Field | Approved design |
| --- | --- |
| Native dimensions | 16×16 |
| Source | Explicit one-character-per-pixel wing and gem maps |
| Shape | Curled pale wings, open upper gaps, prominent faceted purple heart |
| Lighting | Brighter left wing; cooler, shaded right wing; dark gem underside |
| Approval | Candidate A, confirmed by the user |
| Texture | [skybound_heart.png](../../../src/main/resources/assets/aetherial/textures/item/skybound_heart.png) |
| Frozen reference | [skybound-heart-16.png](style-study/skybound-heart-16.png) |
| Enlarged reference | [Approved Heart preview](style-study/skybound-heart-reference.png) |

The discarded 32px Heart candidate is removed from both source code and preview outputs.
No image-generation source pixels are used in any sprite.
[generate_artifact_sprites.py](../../../tools/generate_artifact_sprites.py) rebuilds textures and previews.
[artifact_pixelmaps.py](../../../tools/artifact_pixelmaps.py) holds the other 23 editable drawings.

## Rune direction

| Field | Current design |
| --- | --- |
| Shape | The [supplied rune](reference/rune-tablets.png) itself: same stepped round silhouette, beveled front, bright lower lip, and thick shaded underside |
| Stone | Calcite recolor of the reference's shade levels; plain chalk-white face, pale bevel, and grey shaded backing |
| Mineral | Small forked lightning vein near the upper-right edge: sharp zigzag bends, short branch, and darker crack tips; 15 coarse cells at x=9–12, y=2–8 |
| Grid | 32×32 canvas; every stone and vein source pixel is doubled to a uniform 2×2 block |
| Glyph space | 16×14 fine pixels at x=8–23, y=8–21, with one fine pixel of surrounding clearance |
| Symbols | Reference icon and its shadow removed; base has no glyph. Separate feather/target files remain readability examples |
| Status | Current visual review; reference reconstruction supersedes the tilted interpretation and earlier hexagonal frame |

## Next visual review

Review one entry at a time. The user's new rune direction makes R00 the current review.
A03 and the remaining corrected sprites retain their pending status.

| Order | Entry / preview | Current correction | Visual status |
| --- | --- | --- | --- |
| 1 | [R00 Rune base](rune-base-preview.png) | Reference chassis and bevel restored; icon removed; calcite recolor with a smaller forked lightning vein | Revised; current review |
| 2 | [A03 Hunter's Prism](review/A03.png) | Restore lower-right outline; center every silhouette row; keep a complete iris around a centered pupil | Corrected; review pending |
| 3 | [A04 Soul Anchor](review/A04.png) | Align loop, shaft, and both hook arms on one axis | Corrected; review pending |
| 4 | [A17 Horizon Dial](review/A17.png) | Remove right-side stretch; center round casing and hanging loop | Corrected; review pending |
| 5 | [A19 Abyssal Iris](review/A19.png) | Remove top/bottom protrusions; retain an almond-shaped eye casing | Corrected; review pending |
| 6 | [M01 Seeker's Eye](review/M01.png) | Redraw as a loose eye with pale sclera and small purple shell | Redrawn; review pending |
| 7 | [M02 Heartwood Resin](review/M02.png) | Redraw as amber coating a chipped heartwood fragment | Redrawn; review pending |
| 8 | [M03 Storm Plume](review/M03.png) | Solid pale feather, closed gaps, cool shaft, narrow dark edge | Redrawn; review pending |

Rune stone and vein pixels remain uniformly 2×2. Only example glyphs use single pixels on the reserved face.
The vein remains part of the base beneath a symbol. Example symbols do not assign rune powers.

## Change plan

| Field | Record |
| --- | --- |
| Goal | Reconstruct the supplied rune's chassis and bevel, remove its icon/shadow, recolor to calcite, and add a smaller forked lightning vein near the upper-right edge while leaving the center clearer |
| Files | Rune/reference pixel maps, generator, rune texture and glyph examples, art previews/reports, and art/artifact/index documentation |
| Branch | docs/enchantment-design-review |
| Validation | Reference chassis silhouette and shading layout; pinned vanilla calcite/amethyst colors; 23 unchanged native 16px sprites including the approved Heart; rune-only 32px with uniform 2x2 stone/vein blocks; opaque glyph face; alpha, palettes, repeatability, links, and build before commit |
| Intended commit | art: match rune reference with forked amethyst vein |
