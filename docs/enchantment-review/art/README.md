# Artifact and rune sprite reference

[Artifact designs](../04-artifacts.md) · [Design index](../README.md)

This set contains **20 artifact sprites, three special-ingredient sprites, and one reusable rune base**.
Artifacts and ingredients are drawn through deterministic code at native **16×16** resolution.
The rune carrier is the sole **32×32** exception authorized by the user: its calcite tablet and amethyst
vein use doubled 16px pixels, while its broad face permits finer glyphs.
Project artwork must always be code-generated. Image generation tools, hosted image APIs, and their
generated images are prohibited for this project.

These files supply art only. Item registration, individual Rune glyphs, recipes, loot, and application
mechanics remain separate work.

**All 20 artifacts, three ingredients, and the shared R00 rune base are approved.**
Skybound Heart candidate A remains the style reference. The rune is the single calcite tablet and
unbranched amethyst strike. The approved Storm Plume uses the user's final native 16×16 edit.
The [pixel-art direction](STYLE.md) records the approved reference, native 16×16 rule, and rune-only exception.
[Approved Heart preview](style-study/skybound-heart-reference.png).
The larger candidate and its source were removed.

## Preview sheets

- [Artifact sprites](artifacts-preview.png): strongest-first order, enlarged without smoothing and with actual-size copies.
- [Core artifacts](core-artifacts-preview.png): approved Heart beside the next five artifacts.
- [Special ingredients](ingredients-preview.png): Seeker's Eye, Heartwood Resin, and Storm Plume.
- [Rune base](rune-base-preview.png): one icon-free calcite rune with an unbranched diagonal amethyst strike.
- [Supplied rune reference](reference/rune-tablets.png): the user's tablet and central-symbol direction.
- [Individual previews](review/): enlarged views of selected artifacts and ingredients.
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

The artifact designs are original code drawings. The rune reconstructs the supplied reference's stone
in an editable native cell map. Vanilla references supply material colors and shading scale; the generator
does not paste vanilla item images into the artifact sprites or load the supplied screenshot to render the rune.
The darker stone ramp uses colors measured from smooth basalt, stone, and calcite.
The rune's separate calcite ramp contains all six colors from the pinned calcite block texture; its vein
uses the existing amethyst-shard ramp. Both references appear in the vanilla study. Darker vanilla stone
colors shade the tablet's exposed side and outline.
The ocean casing uses prismarine colors. Core materials remain consistent with the mod's stone/amethyst direction.

## Rune structure

The rune uses the **supplied reference's rounded stone chassis and bevel**, including its bright lower
lip and thick shaded underside. The icon and its cast shadow are removed, leaving a clean stone face.
The same shading planes are recolored to **calcite white**, using the pinned calcite palette with darker
vanilla stone colors for the outline and underside.
An **unbranched amethyst strike** crosses from upper right to lower left. The three coarse cells forming
the central side line are removed; the diagonal strike remains.
The [supplied tablet reference](reference/rune-tablets.png) supplies the shape directly; the independently
tilted slab is superseded.

The base uses a **32×32 canvas**. Both stone and vein are painted as uniform **2×2 blocks** from one 16px map,
so the uninscribed tablet retains a 16×16 appearance. The reference's native cells are reconstructed in code;
the generator does not rotate, smooth, or resize its screenshot into an item texture.
The broad face reserves a **16×14 glyph area at x=8–23, y=8–21**, with one fine pixel of surrounding clearance.
The mineral vein belongs to the base; a glyph may cover it within this area while leaving the outer stone intact.

[rune_base.png](../../../src/main/resources/assets/aetherial/textures/item/rune_base.png) contains the
uninscribed calcite/amethyst tablet.
The main review preview shows one finished rune. The repeated row and three-stage comparison are removed.
[The target example](rune-glyph-example.png) and [feather example](rune-glyph-feather.png) demonstrate
symbol readability on both pale stone and purple mineral. Their dark blue edges and teal fill keep the
symbols distinct from the base. Only glyphs use the fine pixel grid.
Neither example registers an item nor assigns an enchantment carrier.

## Generator and editable sources

[generate_artifact_sprites.py](../../../tools/generate_artifact_sprites.py) paints and validates native pixels,
contains the approved Heart drawing and material ramps, and exports sprites and previews.
[artifact_pixelmaps.py](../../../tools/artifact_pixelmaps.py) contains the remaining 23 editable drawings,
including the separate `RUNE_REFERENCE_CHASSIS` and `RUNE_VEIN_PIXELS` maps before doubling.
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
All approved textures are regenerated from code. The Heart retains its exact reference hash; Storm Plume
retains the exact bytes of the user's final PNG, checked against its editable pixel map.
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
The generator verifies the reference silhouette, unchanged bevel shading outside the vein, opaque glyph face
and surrounding clearance, uniform 2×2 stone/vein blocks, and unchanged base pixels outside each example glyph.
The tablet contains no internal transparent gaps.
Corrected artifact silhouettes are checked for horizontal symmetry.
A second regeneration must produce identical output bytes. Preview enlargements verify that every square
display block equals its native source pixel. The rune carrier and its glyph examples are the only 32×32 outputs.
Offline previews establish asset appearance; appearance in a running Minecraft client remains untested.

The former image-tool export path and its copied source art were removed from the project.
The current shape reference is [rune-tablets.png](reference/rune-tablets.png).

## Change record

| Field | Record |
| --- | --- |
| Goal | Record approval of all current art and use the final user-supplied Storm Plume PNG |
| Files | Generator approval metadata and M03 byte source, Storm Plume pixel map and texture, previews, manifest, reports, and art documentation |
| Branch | feat/reviewed-enchants-runes-artifacts |
| Validation | M03 matches the attached 318-byte PNG; the other 23 native sprites retain their bytes; two regenerations produce identical 44 PNG hashes; all manifest entries are approved |
| Intended commit | docs: record approval of artifact and rune artwork |
