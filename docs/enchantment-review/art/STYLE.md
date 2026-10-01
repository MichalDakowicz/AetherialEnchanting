# Artifact pixel-art direction

[Sprite reference](README.md) · [Artifact designs](../04-artifacts.md)

## Approved direction

**Skybound Heart candidate A is approved. All item sprites remain native 16×16.**
32×32 sprites and higher-resolution drawing sources are prohibited for this project.
The approved Heart is preserved exactly. The remaining artifacts, ingredients, and rune base
have been redrawn with the same deliberate pixel clusters, clear silhouettes, and material depth.

Matching vanilla dimensions and colors alone did not make the first set convincing.
The Heart's approval establishes drawing direction; other sprites remain subject to visual review.

## Drawing requirements

- Generate artwork only through deterministic code, with editable drawing sources in `tools/`.
- Draw directly on a single 16×16 square grid. Each map character is one source pixel.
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

The discarded larger candidate is removed from both source code and preview outputs.
No image-generation source pixels are used in any sprite.
[generate_artifact_sprites.py](../../../tools/generate_artifact_sprites.py) rebuilds textures and previews.
[artifact_pixelmaps.py](../../../tools/artifact_pixelmaps.py) holds the other 23 editable drawings.

## Next visual review

[Core preview](core-artifacts-preview.png) shows the approved Heart beside these five revised sprites.
These entries remain editable design references; their visual approval is pending.

| Artifact | Current drawing direction | Visual status |
| --- | --- | --- |
| Still Hourglass | Beveled stone caps and posts; narrow glass; violet sand | Redrawn; review pending |
| Hunter's Prism | Faceted amethyst lens around a green eye | Redrawn; review pending |
| Soul Anchor | Shaded gold hook and loop; small echo inset | Redrawn; review pending |
| Rebound Core | Open pale wind curl around a separate blue core | Redrawn; review pending |
| Essence Vessel | Faceted blue glass with amethyst stopper and casing | Redrawn; review pending |

## Change plan

| Field | Record |
| --- | --- |
| Goal | Commit the design documentation and reproducible linked assets; promote approved candidate A unchanged; redraw remaining sprites with the same native 16px approach; permanently forbid 32px artwork |
| Files | All pending docs, AGENTS.md, CLAUDE.md, drawing generator, obsolete study cleanup, 24 item textures, and art previews/reports |
| Branch | docs/enchantment-design-review |
| Validation | Build before commits; exact approved Heart match; native 16x16, binary alpha, material palettes, integer preview blocks, clear corners, unique output, blank rune well, local links, deterministic regeneration |
| Intended commits | docs: record enchantment classifications and artifact designs; art: preserve approved 16px Skybound Heart and sprite sources; art: refine remaining artifact pixel maps |
