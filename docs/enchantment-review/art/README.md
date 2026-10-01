# Artifact and rune sprite reference

[Artifact designs](../04-artifacts.md) · [Design index](../README.md)

This set contains **20 artifact sprites, three special-ingredient sprites, and one reusable rune base**.
Artifacts and ingredients are drawn through deterministic code at native **16×16** resolution.
The rune carrier is the sole **32×32** exception authorized by the user: its stone frame uses doubled
16px pixels, while its larger central well permits finer glyphs.
Project artwork must always be code-generated. Image generation tools, hosted image APIs, and their
generated images are prohibited for this project.

These files supply art only. Item registration, individual Rune glyphs, recipes, loot, and application
mechanics remain separate work.

**Skybound Heart candidate A is approved and now supplies its item texture.**
The [pixel-art direction](STYLE.md) records the approved reference, native 16×16 rule, and rune-only exception.
[Approved Heart preview](style-study/skybound-heart-reference.png).
All remaining sprites have been redrawn in that direction and await visual review.
The larger candidate and its source were removed.

## Preview sheets

- [Artifact sprites](artifacts-preview.png): strongest-first order, enlarged without smoothing and with actual-size copies.
- [Core artifacts](core-artifacts-preview.png): approved Heart beside the next five artifacts for a small visual review.
- [Special ingredients](ingredients-preview.png): Seeker's Eye, Heartwood Resin, and Storm Plume.
- [Rune base](rune-base-preview.png): blank base plus preview-only feather and target glyphs in the enlarged well.
- [Individual review queue](STYLE.md#next-visual-review): one preview per corrected artifact or ingredient.
- [Vanilla study](vanilla-study.png): the pinned game's reference items at enlarged and actual sizes.

## Vanilla analysis

The drawing study uses the project's pinned Minecraft 26.2 artifact, not recolored generated concepts.
[vanilla-study.json](vanilla-study.json) records the jar, item paths, observed color counts, and material ramps.
References include amethyst and echo shards, ender pearl, totem, Wind Charge, Breeze Rod, spyglass, compass,
gold/copper ingots, Blaze Powder, Heart of the Sea, feather, Phantom Membrane, resin-like honeycomb,
and small natural materials.

| Observed vanilla property | Applied drawing choice |
| --- | --- |
| Native item textures are 16×16 | Draw artifacts and ingredients directly at 16×16; keep the rune's stone coarse within its authorized 32px canvas |
| Most studied items use 4–13 opaque colors; Blaze Powder uses more | Use measured material ramps; each sprite has at most 16 opaque colors |
| Broad dark/mid/light pixel clusters carry form | Shade material planes and bevels; use small highlights rather than dense decorative detail |
| Heart of the Sea uses muted blue; Wind Charge is mainly pale grey | Keep essence blue restrained and wind grey/lilac rather than neon cyan |
| Feather, shard, pearl, ingot, and tools have compact distinct shapes | Use recognizable wings, anchor, hourglass, lens, bell, spindle, bead, and split stone |
| Transparent space matters at inventory size | Preserve hard silhouettes with alpha values of only 0 and 255 |

The item designs are original code drawings. Vanilla references supply material colors, shading scale,
and silhouette guidance; the generator does not paste vanilla item images into the artifact sprites.
The stone ramp uses colors measured from smooth basalt, stone, and calcite.
The ocean casing uses prismarine colors. Core materials remain consistent with the mod's stone/amethyst direction.

## Rune structure

The rune is a thick hexagonal stone slab with a raised outer bevel and a darker, flat central well.
A dark upper inner wall and a lighter lower inner lip make the center look recessed.
Visible side thickness sits behind the front face.

The base uses a **32×32 canvas** with a stone frame painted in uniform **2×2 blocks** from a 16px drawing.
The flat well reserves a **14×12 glyph area at x=9–22, y=9–20**, with one fine pixel of clearance on all sides.
Its continuous rim and inner-wall shading stay visible when a glyph is added.
The center is deliberately blank in [rune_base.png](../../../src/main/resources/assets/aetherial/textures/item/rune_base.png).
[The target example](rune-glyph-example.png) and [feather example](rune-glyph-feather.png) demonstrate
symbol readability only. Neither registers an item nor assigns an enchantment carrier.

## Generator and editable sources

[generate_artifact_sprites.py](../../../tools/generate_artifact_sprites.py) paints and validates native pixels,
contains the approved Heart drawing and material ramps, and exports sprites and previews.
[artifact_pixelmaps.py](../../../tools/artifact_pixelmaps.py) contains the remaining 23 editable drawings,
including the rune's coarse 16px frame before doubling.
Each map character represents one native pixel; dots and omitted trailing columns are transparent.
`MATERIAL_KEYS` maps characters to each vanilla material ramp in order.
Run from the repository root:

```powershell
python tools/generate_artifact_sprites.py
```

Pillow is required. The generator rebuilds all 24 item PNGs, preview sheets, the manifest, and validation
report directly from code. It does not read source artwork, contact an image API, or require an image model.
The measured palettes are embedded so sprite regeneration also works without the local Minecraft jar;
the vanilla comparison sheet is refreshed when that jar is present.

Edit a sprite's pixel map to adjust shape and shading; edit a material ramp to adjust its shared colors.
The approved Heart must retain its exact reference hash unless the user requests a redesign.
To add a later artifact, add a pixel map, renderer, and Asset entry in strongest-first order while retaining existing IDs.
[manifest.json](manifest.json) maps stable IDs to renderer names, designs, and output files.
[validation.json](validation.json) records native size, color count, binary transparency, and PNG hashes.

## Sprite files

| ID | Name | Native texture |
| --- | --- | --- |
| A01 | Skybound Heart | [skybound_heart.png](../../../src/main/resources/assets/aetherial/textures/item/skybound_heart.png) |
| A02 | Still Hourglass | [still_hourglass.png](../../../src/main/resources/assets/aetherial/textures/item/still_hourglass.png) |
| A03 | Hunter's Prism | [hunters_prism.png](../../../src/main/resources/assets/aetherial/textures/item/hunters_prism.png) |
| A04 | Soul Anchor | [soul_anchor.png](../../../src/main/resources/assets/aetherial/textures/item/soul_anchor.png) |
| A05 | Rebound Core | [rebound_core.png](../../../src/main/resources/assets/aetherial/textures/item/rebound_core.png) |
| A06 | Essence Vessel | [essence_vessel.png](../../../src/main/resources/assets/aetherial/textures/item/essence_vessel.png) |
| A07 | Nullstone | [nullstone.png](../../../src/main/resources/assets/aetherial/textures/item/nullstone.png) |
| A08 | Deepcore Geode | [deepcore_geode.png](../../../src/main/resources/assets/aetherial/textures/item/deepcore_geode.png) |
| A09 | Verdant Spindle | [verdant_spindle.png](../../../src/main/resources/assets/aetherial/textures/item/verdant_spindle.png) |
| A12 | Crimson Chalice | [crimson_chalice.png](../../../src/main/resources/assets/aetherial/textures/item/crimson_chalice.png) |
| A13 | Forked Stormstone | [forked_stormstone.png](../../../src/main/resources/assets/aetherial/textures/item/forked_stormstone.png) |
| A14 | Usurper's Coin | [usurpers_coin.png](../../../src/main/resources/assets/aetherial/textures/item/usurpers_coin.png) |
| A10 | Stormglass | [stormglass.png](../../../src/main/resources/assets/aetherial/textures/item/stormglass.png) |
| A15 | Rift Pearl | [rift_pearl.png](../../../src/main/resources/assets/aetherial/textures/item/rift_pearl.png) |
| A16 | Echo Bell | [echo_bell.png](../../../src/main/resources/assets/aetherial/textures/item/echo_bell.png) |
| A17 | Horizon Dial | [horizon_dial.png](../../../src/main/resources/assets/aetherial/textures/item/horizon_dial.png) |
| A18 | Clockwork Scarab | [clockwork_scarab.png](../../../src/main/resources/assets/aetherial/textures/item/clockwork_scarab.png) |
| A11 | Emberheart | [emberheart.png](../../../src/main/resources/assets/aetherial/textures/item/emberheart.png) |
| A19 | Abyssal Iris | [abyssal_iris.png](../../../src/main/resources/assets/aetherial/textures/item/abyssal_iris.png) |
| A20 | Furnace Ember | [furnace_ember.png](../../../src/main/resources/assets/aetherial/textures/item/furnace_ember.png) |
| M01 | Seeker's Eye | [seekers_eye.png](../../../src/main/resources/assets/aetherial/textures/item/seekers_eye.png) |
| M02 | Heartwood Resin | [heartwood_resin.png](../../../src/main/resources/assets/aetherial/textures/item/heartwood_resin.png) |
| M03 | Storm Plume | [storm_plume.png](../../../src/main/resources/assets/aetherial/textures/item/storm_plume.png) |
| R00 | Rune Base | [rune_base.png](../../../src/main/resources/assets/aetherial/textures/item/rune_base.png) |

## Validation and implementation

All 23 artifact/ingredient sprites are 16×16 RGBA; the rune base is 32×32 RGBA. Every sprite has opaque
or transparent pixels, clear corners, a small material palette, and a unique PNG hash.
The generator verifies the rune's blank glyph area and surrounding clearance, uniform 2×2 stone blocks,
and unchanged frame pixels outside each example glyph. Corrected silhouettes are checked for horizontal symmetry.
A second regeneration must produce identical output bytes. Preview enlargements verify that every square
display block equals its native source pixel. The rune carrier and its glyph examples are the only 32×32 outputs.
Offline previews establish asset appearance; appearance in a running Minecraft client remains untested.

The former image-tool export path and its copied source art were removed from the project.
The supplied geometry reference remains [rune-stone.png](reference/rune-stone.png).

## Change record

| Field | Record |
| --- | --- |
| Goal | Correct four flagged artifact silhouettes, redraw all three ingredients, and enlarge the rune's recessed glyph well while preserving coarse stone pixels |
| Files | Project art rules, generator/pixel maps, eight item PNGs, glyph examples, art references/reports/previews, and artifact reference |
| Branch | docs/enchantment-design-review |
| Validation | Exact approved Heart match; unchanged unrelated sprites; four centered silhouettes; 23 native 16px sprites and rune-only 32px; coarse frame and clear glyph bounds; alpha, palettes, preview blocks, reproducibility, links, and build |
| Intended commit | art: correct sprite shapes and expand rune glyph well |
