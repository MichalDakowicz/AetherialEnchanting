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
| Shape | The [supplied reference's](reference/rune-tablets.png) rounded chassis and bevel, with its bright lower lip and thick shaded underside |
| Stone | Calcite-white recolor of the same shading planes; a clean face replaces the icon and its shadow |
| Mineral | Embedded amethyst vein crossing from upper right to lower left, with one short side seam; no glow |
| Grid | 32×32 canvas; every stone and vein source pixel is doubled to a uniform 2×2 block |
| Glyph space | 16×14 fine pixels at x=8–23, y=8–21, with one fine pixel of surrounding clearance |
| Symbols | No icon on the base or three-stage review preview; separate glyph example files demonstrate future symbol space |
| Status | Current visual review; the independently tilted slab is superseded |

## Next visual review

Review one entry at a time. The user's new rune direction makes R00 the current review.
A03 and the remaining corrected sprites retain their pending status.

| Order | Entry / preview | Current correction | Visual status |
| --- | --- | --- | --- |
| 1 | [R00 Rune base](rune-base-preview.png) | Supplied reference chassis, icon removed, calcite recolor, amethyst vein, and 16×14 glyph space | Revised; current review |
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
| Goal | Reconstruct the supplied rune's exact chassis and bevel without an icon, recolor it to calcite white, and add an embedded amethyst vein |
| Files | Rune source/generator, rune texture, glyph examples, six-tablet recolor row, comparison preview/reports, art/artifact/index references, current project art rules, and the existing removal of the obsolete hexagonal reference; preserve other workspace edits |
| Branch | docs/enchantment-design-review |
| Validation | Reference silhouette and bevel; no icon or icon shadow; pinned calcite/amethyst and shadow colors; 23 unchanged 16px sprites; rune-only 32px with uniform 2x2 stone/vein blocks; glyph clearance, binary alpha, repeatability, links, and build |
| Intended commit | art: recolor reference rune in calcite |
