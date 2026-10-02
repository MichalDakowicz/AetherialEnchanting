# Provisional block art

Code-generated pixel textures and cuboid models make the existing roster readable while final art is still
open. Textures are native 16×16 RGBA. Original channels, reliefs and seams use an 8×8 design grid expanded into
2×2 pixel cells, centered between pixels 7 and 8. No added one-pixel ornaments or diamond motifs. Minecraft's
calcite, smooth basalt and amethyst provide native material grain; wooden furniture also uses spruce and oak.
There are no image-generation assets.

| Block | Material and visual cue | Model |
| --- | --- | --- |
| `aetherial_altar` | square crystal channel, carved supports and corner caps | broad table, two separated feet, crossbar and four corner posts |
| `unbinding_stone` | basalt casing, dressed calcite and paired amethyst fault | low extraction tablet |
| `pedestal` | calcite bands and recessed square amethyst offering pad | plinth, narrow column and offering tray |
| `shelf` | wooden case, colored spines and amethyst repairs | cube with separate front, side and top |
| `brazier` | carved basalt/calcite bowl, netherrack fuel patch and vanilla fire | four legs, open bowl and two cutout flame planes |
| `warding_obelisk` | basalt relief, calcite seams and amethyst core | narrow stepped ward |
| `book_storage` | wooden cabinet, cream page stacks and amethyst repairs | cube with separate front, side and top |
| `ritual_storage` | calcite/basalt bin with crystal rim and live adaptive drawers | open center, floor, four walls and rim strips |
| `rune_inscriber` | calcite pillar, basalt foot/rim and engraved amethyst rune surface | stepped workstation with a raised writing tablet |

The shelf and book cabinet show their fronts on north and south. Ritual storage has a horizontal facing
property and places its drawer toward the player. Seven shaped blocks use matching selection and collision boxes
from `AeBlockShapes`; fire planes are decorative and noncolliding. Offerings rise from inside the storage cavity
and follow the existing arc toward pedestals. The altar and pedestal reach one block high beneath floating items.

The drawer renderer resolves actual item models and prints the total across each category's physical slots.
Empty categories occupy no field; the layout grows with occupied categories and centers an incomplete last
row. Inventory still accepts the current lapis, amethyst, diamond and Tome categories, with four slots each.
Layout has no four-field limit, ready for a future recipe roster. Reserved offerings remain counted until
they land, because they remain physically stored until then. Automation commits also synchronize the display.

The guidebook is a transparent stone-notebook sprite with a continuous dressed-calcite cover, engraved lines,
distinct pale page block, basalt edge and two-pixel amethyst binding. Its cover grain is subdued to preserve
the book shape at inventory size. The Tome retains the earlier purple Minecraft-style enchanted-book artwork
exactly at the user's request; the even-grid rule applies to the new geode art. Both have full item silhouettes;
item pictures are not baked into tiny block-texture symbols.

From the repository root, with Python and Pillow installed and the pinned Minecraft artifact available:

```powershell
python tools/generate_block_art.py
.\gradlew.bat runData runServerData
.\gradlew.bat build
```

Never run datagen or rebuild while a dev client is open. On a fresh checkout, first run
`.\gradlew.bat createMinecraftArtifacts` to provide the vanilla texture bases. The generator creates all block PNGs
and main-resource model JSONs, validates texture references, UVs and matching Java collision boxes, and updates
`docs/placeholder-art-preview.png`, `docs/placeholder-textures-preview.png` and a focused
`docs/placeholder-item-sprites-preview.png`. It also creates Tome,
essence-bottle and guidebook sprites;
the existing UI remains unchanged. The Tome and storage generator entry points share these drawing functions
so they cannot restore the previous textures accidentally. Generated assets are committed; Python and the
local Minecraft artifact are not runtime dependencies.

`AeModels` emits references to these main-resource models instead of replacing them with generated cubes.
Minecraft 26.2 selects cutout rendering from alpha; models carry no `render_type`. All elements and UVs stay
inside 0–16. Side UVs preserve vanilla texel density on narrower geometry. Future geometry edits must update
`AeBlockShapes` together with the model definitions.

Previews are offline illustrations, not Minecraft screenshots. Client checks still needed: place blocks beside
full blocks and each other, inspect fire and the storage cavity, check selection/collision against visible
shapes, and confirm floating items clear the altar/pedestal surfaces. Insert one through four reagent types,
remove types again, and check drawer direction, sprite size, totals and automation updates. Trigger a transfer
to watch offerings emerge through the hole. Inspect inventory models and held guidebook/Tome sprites too.
Final materials, geometry, animation and client lighting remain provisional.

Pedestal feet and the obelisk's stepped supports/collar use dedicated stone-only `*_base` textures. They cannot
reuse the vertical crystal-inlay faces: cropped UVs previously painted an amethyst stripe across pedestal
feet and split the obelisk's horizontal cap into mismatched halves. Intentional crystal pads and cores retain
their own textures; the model geometry and physical shapes are unchanged.
