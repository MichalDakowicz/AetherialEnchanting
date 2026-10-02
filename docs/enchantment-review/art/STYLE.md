# Artifact pixel-art direction

[Sprite reference](README.md) · [Artifact designs](../04-artifacts.md)

## Approved direction

**All current artifact, ingredient, and rune-base sprites are approved.** Artifacts and ingredients remain native 16×16.
The rune carrier is the sole user-authorized 32×32 exception. Its calcite tablet and amethyst vein use
doubled 16px pixels; only its glyph workspace uses the finer grid. Other 32×32 sprites remain prohibited.
**Rune base R00 is also approved:** one calcite tablet with an unbranched diagonal amethyst strike.
The approved Heart and rune base are preserved exactly. The other artifacts and ingredients use
deliberate pixel clusters, clear silhouettes, and material depth. Storm Plume follows the user's final
native 16×16 edit exactly, with a matching deterministic pixel map.

Matching vanilla dimensions and colors alone did not make the first set convincing.
The Heart's approval establishes drawing direction for future additions.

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
  silhouettes and shading should still be checked at native and enlarged sizes for future additions.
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
| Mineral | Unbranched amethyst strike crossing from upper right to lower left; the central three-cell side line is removed |
| Grid | 32×32 canvas; every stone and vein source pixel is doubled to a uniform 2×2 block |
| Glyph space | 16×14 fine pixels at x=8–23, y=8–21, with one fine pixel of surrounding clearance |
| Symbols | One icon-free rune in the review preview; separate glyph example files demonstrate future symbol space |
| Status | Approved by the user on 2026-10-02; the single rune and unbranched strike are accepted |

## Approved corrected sprites

The following corrections were part of the now approved set. Their individual previews remain for reference.

| Order | Entry / preview | Current correction | Visual status |
| --- | --- | --- | --- |
| 1 | [A03 Hunter's Prism](review/A03.png) | Restore lower-right outline; center every silhouette row; keep a complete iris around a centered pupil | Approved |
| 2 | [A04 Soul Anchor](review/A04.png) | Align loop, shaft, and both hook arms on one axis | Approved |
| 3 | [A17 Horizon Dial](review/A17.png) | Remove right-side stretch; center round casing and hanging loop | Approved |
| 4 | [A19 Abyssal Iris](review/A19.png) | Remove top/bottom protrusions; retain an almond-shaped eye casing | Approved |
| 5 | [M01 Seeker's Eye](review/M01.png) | Redraw as a loose eye with pale sclera and small purple shell | Approved |
| 6 | [M02 Heartwood Resin](review/M02.png) | Redraw as amber coating a chipped heartwood fragment | Approved |
| 7 | [M03 Storm Plume](review/M03.png) | Final user-supplied 16×16 pale feather with a continuous silhouette | Approved |

Rune stone and vein pixels remain uniformly 2×2. Only example glyphs use single pixels on the reserved face.
The vein remains part of the base beneath a symbol. Example symbols do not assign rune powers.

## Change plan

| Field | Record |
| --- | --- |
| Goal | Record approval of all current art and incorporate the final user-supplied Storm Plume PNG |
| Files | Art STYLE.md and README.md, generator approval metadata, Storm Plume pixel map and texture, manifest and previews |
| Branch | feat/reviewed-enchants-runes-artifacts |
| Validation | All 23 other native PNG bytes unchanged; Storm Plume matches the attachment byte for byte; full regeneration and documentation links |
| Intended commit | docs: record approval of artifact and rune artwork |
