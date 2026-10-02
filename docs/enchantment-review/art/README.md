# Artifact and rune sprite reference

[Artifact designs](../04-artifacts.md) · [Design index](../README.md)

This set contains **20 artifact sprites, three special-ingredient sprites, and one reusable rune base**.
Artifacts and ingredients are drawn through deterministic code at native **16×16** resolution.
The rune carrier is the sole **32×32** exception authorized by the user: its calcite tablet uses doubled
16px pixels, while its branching amethyst veins and glyphs use individual 1px strokes.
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
- [Rune base](rune-base-preview.png): icon-free reference chassis, calcite recolor, and calcite with full-distance 1px amethyst lightning veins.
- [Supplied rune reference](reference/rune-tablets.png): the user's tablet and central-symbol direction.
- [Individual review queue](STYLE.md#next-visual-review): one preview per corrected artifact or ingredient.
- [Vanilla study](vanilla-study.png): the pinned game's reference items at enlarged and actual sizes.

## Vanilla analysis

The drawing study uses the project's pinned Minecraft 26.2 artifact, not recolored generated concepts.
[vanilla-study.json](vanilla-study.json) records the jar, item paths, observed color counts, and material ramps.
References include amethyst and echo shards, ender pearl, totem, Wind Charge, Breeze Rod, spyglass, compass,
gold/copper ingots, Blaze Powder, Heart of the Sea, feather, Phantom Membrane, resin-like honeycomb,
small natural materials, and the calcite block texture for the rune's six-color stone palette.

| Observed vanilla property | Applied drawing choice |
| --- | --- |
| Native item textures are 16×16 | Draw artifacts and ingredients directly at 16×16; keep the rune's stone coarse within its authorized 32px canvas |
| Most studied items use 4–13 opaque colors; Blaze Powder uses more | Use measured material ramps; each sprite has at most 16 opaque colors |
| Broad dark/mid/light pixel clusters carry form | Shade material planes and bevels; use small highlights rather than dense decorative detail |
| Heart of the Sea uses muted blue; Wind Charge is mainly pale grey | Keep essence blue restrained and wind grey/lilac rather than neon cyan |
| Feather, shard, pearl, ingot, and tools have compact distinct shapes | Use recognizable wings, anchor, hourglass, lens, bell, spindle, bead, and split stone |
| Transparent space matters at inventory size | Preserve hard silhouettes with alpha values of only 0 and 255 |

Artifact and ingredient designs are original code drawings. The rune reproduces the user's supplied stone
chassis and bevel after removing its icon and shadow. Vanilla references supply material colors and shading
scale; the generator does not paste vanilla item images into the artifact sprites.
The darker stone ramp uses colors measured from smooth basalt, stone, and calcite.
The rune's separate calcite ramp contains all six colors from the pinned calcite block texture; its vein
uses the existing amethyst-shard ramp. Both references appear in the vanilla study. Darker vanilla stone
colors shade the tablet's exposed side and outline.
The ocean casing uses prismarine colors. Core materials remain consistent with the mod's stone/amethyst direction.

## Rune structure

The rune uses the **stone chassis from the supplied reference**, with its colored icon and cast shadow removed.
Its stepped round outline, upper bevel, bright lower lip, and thick shaded underside are reconstructed
as native pixel cells in code. These surface planes provide depth without tilting the silhouette.
The [comparison preview](rune-base-preview.png) shows the clean grey reference, calcite recolor, and finished
calcite/amethyst base side by side.

The recolor preserves the reference's shade layout:

| Reference shade | Surface role | Calcite recolor |
| --- | --- | --- |
| 0 | Dark backing/outline | Vanilla stone grey, `#696969` |
| 1 | Upper/left outer edge | Vanilla stone grey, `#8f8f8f` |
| 2 | Lower bevel shadow | Calcite `#b3b3b3` |
| 3 | Inner edge and underside | Calcite `#c9c9c4` |
| 4 | Plain front face | Calcite `#edece6` |
| 5 | Bright lower bevel | Calcite `#f0f5f4` |
| 6 | Lower-lip highlight | Calcite `#ffffff` |

A **full-distance amethyst lightning vein** runs from the upper-right rim to the lower-left edge.
Its main path begins at **(23, 2)** and ends at **(8, 29)** on the 32px canvas. Six jagged branches spread
across both sides of the stone. Every path is drawn at **1px width**, with integer-coordinate steps and
hard edges. Violet facets use the pinned amethyst-shard palette; cracks darken where they cross shaded
stone edges. The vein is part of the stone, without an added glow or glyph.

The base uses a **32×32 canvas**. Stone cells are uniform **2×2 blocks** from a 16px map, preserving the
chunky 16×16 appearance. The user's finer-grid exception includes the **1×1 amethyst veins** and glyphs.
Veins are drawn on a separate 32px layer after the stone is doubled. The generator does not resize the
supplied screenshot into art; its softened display edges are discarded when the native cell map is recovered.
The face reserves a **16×14 glyph area at x=8–23, y=8–21**, with one fine pixel of surrounding clearance.

[rune_base.png](../../../src/main/resources/assets/aetherial/textures/item/rune_base.png) contains only the
calcite/amethyst stone.
[The target example](rune-glyph-example.png) and [feather example](rune-glyph-feather.png) remain separate
readability previews. Their dark blue edges and teal fill distinguish them from the base. Veins and glyphs
use the fine pixel grid. Neither example registers an item nor assigns an enchantment carrier.

## Generator and editable sources

[generate_artifact_sprites.py](../../../tools/generate_artifact_sprites.py) paints and validates native pixels,
contains the approved Heart drawing and material ramps, and exports sprites and previews.
[artifact_pixelmaps.py](../../../tools/artifact_pixelmaps.py) contains the remaining 23 editable drawings,
including the rune's coarse 16px stone and separate fine-grid vein paths.
`RUNE_REFERENCE_CHASSIS` stores the icon-free reference's seven shade levels; `rune_chassis()` maps them to
reference greys or calcite. `RUNE_VEIN_MAIN` and `RUNE_VEIN_BRANCHES` contain editable 32px integer coordinates;
`rune_vein_layer()` draws them at 1px width. The generator preserves the reference silhouette and every
recolored stone pixel outside this separate vein layer.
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
The generator verifies the rune's opaque glyph face and surrounding clearance, uniform 2×2 stone cells,
and unchanged base pixels outside each example glyph. Its silhouette matches the reference chassis;
all pixels outside the 1px vein layer match the reference's calcite recolor. The stone contains no internal transparent gaps.
Corrected artifact silhouettes are checked for horizontal symmetry.
A second regeneration must produce identical output bytes. Preview enlargements verify that every square
display block equals its native source pixel. The rune carrier and its glyph examples are the only 32×32 outputs.
Offline previews establish asset appearance; appearance in a running Minecraft client remains untested.

The former image-tool export path and its copied source art were removed from the project.
The current shape reference is [rune-tablets.png](reference/rune-tablets.png).
[rune-stone.png](reference/rune-stone.png) is retained only as the superseded geometry reference.

## Change record

| Field | Record |
| --- | --- |
| Goal | Keep the reference calcite stone coarse and restore full-distance branching amethyst lightning veins at single-pixel width |
| Files | Project art rules, rune/reference and vein drawing sources, generator, rune item PNG, glyph examples, art reports/previews, and artifact/index references |
| Branch | docs/enchantment-design-review |
| Validation | Reference silhouette and stone shading; uniform 2x2 calcite outside the separate 1px vein layer; connected full-distance main vein and branches; 23 unchanged native 16px sprites; alpha, palettes, reproducibility, links, and build |
| Intended commit | art: draw full-length rune veins at single-pixel width |
