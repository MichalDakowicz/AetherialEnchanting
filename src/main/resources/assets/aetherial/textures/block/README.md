# Provisional block art

Code-generated pixel textures and vanilla cuboid models make the existing roster readable while final art is
still open. Block textures are native 16×16 RGBA, based on Minecraft's calcite, smooth basalt and amethyst.
Unmodified surfaces reference vanilla sprites directly; small custom inclusions preserve their existing grain.
There are no image-generation assets.

| Block | Material and visual cue | Model |
| --- | --- | --- |
| `aetherial_altar` | calcite ritual surface with amethyst inlay, basalt base | raised table and stepped base |
| `unbinding_stone` | basalt casing, calcite tablet and amethyst fault | low extraction tablet |
| `pedestal` | calcite, small recessed amethyst offering pad | plinth, narrow column and offering tray |
| `shelf` | calcite case, basalt cap, vanilla colored book spines | cube with separate front, side and top |
| `brazier` | basalt bowl, calcite rim, amethyst fuel and vanilla fire | four legs, open bowl and two cutout flame planes |
| `warding_obelisk` | basalt, calcite seams and amethyst core | narrow stepped ward |
| `book_storage` | calcite cabinet, basalt recess and cream page edges | cube with separate front, side and top |
| `ritual_storage` | calcite/basalt case with four vanilla reagent symbols | cube with separate front, side and top |

The library and both stores show their fronts on north and south; they have no facing property. Five shaped
blocks use matching stone/metal selection and collision boxes from `AeBlockShapes`. Flame planes are decorative
and noncolliding. The altar and pedestal still reach one block high beneath their existing floating items.

From the repository root, with Python and Pillow installed and the pinned Minecraft artifact available:

```powershell
python tools/generate_block_art.py
.\gradlew.bat runData runServerData
.\gradlew.bat build
```

Never run datagen or rebuild while a dev client is open. On a fresh checkout, first run
`.\gradlew.bat createMinecraftArtifacts` to provide the vanilla texture bases. The generator creates all block PNGs
and main-resource model JSONs, validates texture references, UVs and matching Java collision boxes, and updates
`docs/placeholder-art-preview.png`. It also creates vanilla-style Tome, essence-bottle and guidebook sprites;
the existing UI remains unchanged. The Tome and storage generator entry points share these drawing functions
so they cannot restore the previous textures accidentally. Generated assets are committed; Python and the
local Minecraft artifact are not runtime dependencies.

`AeModels` emits references to these main-resource models instead of replacing them with generated cubes.
Minecraft 26.2 selects cutout rendering from alpha; models carry no `render_type`. All elements and UVs stay
inside 0–16. Side UVs preserve vanilla texel density on narrower geometry. Future geometry edits must update
`AeBlockShapes` together with the model definitions.

The preview is an offline orthographic pixel projection, not a Minecraft screenshot. Client checks still needed:
place blocks beside full blocks and each other, inspect fire from all sides, check selection/collision against
the visible shapes, and confirm the floating altar/pedestal items clear their surfaces. Inspect inventory models
and held items too. Final materials, geometry, animation and client lighting remain provisional.
