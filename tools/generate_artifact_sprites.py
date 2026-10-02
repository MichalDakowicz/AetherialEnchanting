"""Draw native 16x16 artifacts and the coarse-grid 32x32 rune exception.

All shapes and shading are integer-coordinate code. Material colors were studied
in the project's pinned Minecraft 26.2 textures; no generated image is read.
"""
from __future__ import annotations

import hashlib
import io
import json
import zipfile
from collections import Counter
from dataclasses import dataclass
from pathlib import Path

from PIL import Image, ImageColor, ImageDraw, ImageFont

from artifact_pixelmaps import (
    MATERIAL_KEYS, PIXEL_MAPS, RUNE_REFERENCE_CHASSIS, RUNE_VEIN_MAIN, RUNE_VEIN_BRANCHES,
)

ROOT = Path(__file__).resolve().parents[1]
ART = ROOT / "docs/enchantment-review/art"
TEXTURES = ROOT / "src/main/resources/assets/aetherial/textures/item"
MINECRAFT = ROOT / "build/moddev/artifacts/minecraft-patched-26.2.0.63.jar"
SIZE = 16
RUNE_SIZE = 32
RUNE_GLYPH_BOX = (8, 8, 23, 21)

# Use measured vanilla colors rather than a fantasy palette. The original attempts
# used dense highlights and neon cyan; these smaller ramps keep material and shape
# readable beside the actual vanilla items instead of competing with them.
RAMPS = {
    "stone": ("#1b2632", "#32333d", "#4f4b4f", "#696969", "#8f8f8f", "#b3b3b3"),
    "calcite": ("#b3b3b3", "#c9c9c4", "#d9dbd7", "#edece6", "#f0f5f4", "#ffffff"),
    "amethyst": ("#54398a", "#6f4fab", "#8d6acc", "#b38ef3", "#cfa0f3", "#fecbe6", "#fffdd5"),
    "sea": ("#082054", "#0b3a4d", "#0f5875", "#2180a1", "#1f96b1", "#1dc2d1"),
    "wind": ("#8494af", "#abb1bb", "#d3dbff", "#ebefff"),
    "gold": ("#752802", "#b26411", "#dc9613", "#fad64a", "#fffde0"),
    "copper": ("#6d3421", "#9c4e31", "#c15a36", "#e77c56", "#fc9982"),
    "green": ("#2e430c", "#447224", "#69b038", "#acb038"),
    "fire": ("#953300", "#cd5600", "#ffa300", "#ffcb00", "#ffffb5"),
    "red": ("#2d0000", "#720000", "#aa0f01", "#ff0000"),
    "amber": ("#d56b2b", "#ea8e16", "#fabf29", "#fade29"),
    "bark": ("#281e0b", "#493615", "#684e1e", "#896727"),
    "feather": ("#969696", "#bebebe", "#d3d3d3", "#ffffff"),
    "echo": ("#0d1217", "#034150", "#009295", "#29dfeb"),
    "prismarine": ("#468974", "#5ea496", "#79b7ab", "#9bcbbf"),
    "membrane": ("#6f516c", "#826d72", "#a99b87", "#dcd9c0"),
}
PALETTE = {
    f"{family}{index}": ImageColor.getrgb(value) + (255,)
    for family, values in RAMPS.items() for index, value in enumerate(values)
}
RUNE_FACE_COLORS = {PALETTE[f"calcite{index}"] for index in (2, 3, 4, 5)} | {
    PALETTE[f"amethyst{index}"] for index in range(4)
}


def draw_pixel_map(name):
    materials, source = PIXEL_MAPS[name]
    legend = {}
    for family in materials.split():
        keys = MATERIAL_KEYS[family]
        assert len(keys) == len(RAMPS[family]), (name, family)
        for index, key in enumerate(keys):
            assert key not in legend, (name, key)
            legend[key] = PALETTE[f"{family}{index}"]
    rows = source.strip().splitlines()
    assert len(rows) == SIZE, (name, len(rows))
    image = Image.new("RGBA", (SIZE, SIZE))
    for y, row in enumerate(rows):
        assert len(row) <= SIZE, (name, y, len(row))
        for x, key in enumerate(row):
            if key != ".":
                assert key in legend, (name, x, y, key)
                image.putpixel((x, y), legend[key])
    return image


def skybound_heart():
    # Candidate A was approved exactly; the small pixel map is the source of
    # truth rather than a resized image or an approximate polygon redraw.
    left = ("........", "....ooo.", "...olhho", "..olhsso",
            "..ohso..", ".olhso..", ".olhso..", "olhmso..",
            "olhmso..", "oshomso.", "oohlho..", ".oshlmo.",
            ".ooohlmo", "...oshlm", "....oosh", "......oo")
    colors = {"o": "stone1", "s": "wind0", "m": "wind1", "l": "wind2", "h": "wind3",
              "D": "amethyst0", "M": "amethyst1", "A": "amethyst2", "L": "amethyst3",
              "H": "amethyst4", "P": "amethyst5", "W": "amethyst6"}
    image = Image.new("RGBA", (SIZE, SIZE))
    for y, row in enumerate(left):
        assert len(row) == 8
        for x, key in enumerate(row):
            if key != ".":
                image.putpixel((x, y), PALETTE[colors[key]])
                shade = {"h": "l", "l": "m", "m": "s"}.get(key, key)
                image.putpixel((15 - x, y), PALETTE[colors[shade]])
    for y, row in {6: ".....DD..DD.....", 7: "....DLADDLAD....",
                   8: "....DPHLAAMD....", 9: "....DLHLAAMD....",
                   10: ".....DAAAMD.....", 11: "......DAMD......", 12: ".......DD......."}.items():
        assert len(row) == SIZE
        for x, key in enumerate(row):
            if key != ".":
                image.putpixel((x, y), PALETTE[colors[key]])
    return image


def still_hourglass():
    return draw_pixel_map("still_hourglass")


def hunters_prism():
    return draw_pixel_map("hunters_prism")


def soul_anchor():
    return draw_pixel_map("soul_anchor")


def rebound_core():
    return draw_pixel_map("rebound_core")


def essence_vessel():
    return draw_pixel_map("essence_vessel")


def nullstone():
    return draw_pixel_map("nullstone")


def deepcore_geode():
    return draw_pixel_map("deepcore_geode")


def verdant_spindle():
    return draw_pixel_map("verdant_spindle")


def crimson_chalice():
    return draw_pixel_map("crimson_chalice")


def forked_stormstone():
    return draw_pixel_map("forked_stormstone")


def usurpers_coin():
    return draw_pixel_map("usurpers_coin")


def stormglass():
    return draw_pixel_map("stormglass")


def rift_pearl():
    return draw_pixel_map("rift_pearl")


def echo_bell():
    return draw_pixel_map("echo_bell")


def horizon_dial():
    return draw_pixel_map("horizon_dial")


def clockwork_scarab():
    return draw_pixel_map("clockwork_scarab")


def emberheart():
    return draw_pixel_map("emberheart")


def abyssal_iris():
    return draw_pixel_map("abyssal_iris")


def furnace_ember():
    return draw_pixel_map("furnace_ember")


def seekers_eye():
    return draw_pixel_map("seekers_eye")


def heartwood_resin():
    return draw_pixel_map("heartwood_resin")


def storm_plume():
    return draw_pixel_map("storm_plume")


def rune_base():
    # Doubling the vein with the stone made it too thick. The user permits fine
    # mineral paths as well as glyphs; only the stone keeps the coarse item grid.
    image = rune_chassis(calcite=True)
    image.alpha_composite(rune_vein_layer())
    return image


def rune_vein_layer():
    layer = Image.new("RGBA", (RUNE_SIZE, RUNE_SIZE))
    draw = ImageDraw.Draw(layer)
    for path in (*RUNE_VEIN_BRANCHES, RUNE_VEIN_MAIN):
        assert all(type(x) is int and type(y) is int and 0 <= x < RUNE_SIZE and 0 <= y < RUNE_SIZE
                   for x, y in path)
    for path in RUNE_VEIN_BRANCHES:
        draw.line(path, fill=PALETTE["amethyst1"], width=1)
    draw.line(RUNE_VEIN_MAIN, fill=PALETTE["amethyst2"], width=1)
    for point in ((20, 10), (18, 15), (15, 20)):
        layer.putpixel(point, PALETTE["amethyst3"])
    stone = rune_chassis(calcite=True)
    dark_edge = {PALETTE[name] for name in ("stone3", "stone4", "calcite0", "calcite1")}
    for y in range(RUNE_SIZE):
        for x in range(RUNE_SIZE):
            if layer.getpixel((x, y))[3]:
                assert stone.getpixel((x, y))[3] == 255, "Vein leaves the reference stone"
                if stone.getpixel((x, y)) in dark_edge:
                    layer.putpixel((x, y), PALETTE["amethyst0"])
    return layer


def rune_chassis(calcite=False):
    # Store the recovered native cells in code rather than resizing the supplied
    # screenshot: its softened display edges would corrupt the Minecraft pixel grid.
    colors = (tuple(PALETTE[name] for name in
                    ("stone3", "stone4", "calcite0", "calcite1", "calcite3", "calcite4", "calcite5"))
              if calcite else tuple(ImageColor.getrgb(value) + (255,) for value in
                                    ("#393838", "#525252", "#5c5c5c", "#6e6d6d", "#888788", "#9c9a9a", "#b4b3b3")))
    image = Image.new("RGBA", (SIZE, SIZE))
    rows = RUNE_REFERENCE_CHASSIS.strip().splitlines()
    assert len(rows) == SIZE
    for y, row in enumerate(rows):
        assert len(row) == SIZE
        for x, key in enumerate(row):
            if key != ".":
                image.putpixel((x, y), colors[int(key)])
    return enlarge_sprite(image, 2)


@dataclass(frozen=True)
class Asset:
    id: str
    name: str
    filename: str
    renderer: object
    design: str
    native_size: int = SIZE


ASSETS = (
    Asset("A01", "Skybound Heart", "skybound_heart", skybound_heart, "Approved candidate A: curled pale wings around a faceted amethyst heart"),
    Asset("A02", "Still Hourglass", "still_hourglass", still_hourglass, "Stone frame, muted sea-blue glass, violet sand"),
    Asset("A03", "Hunter's Prism", "hunters_prism", hunters_prism, "Angular amethyst lens around a green eye"),
    Asset("A04", "Soul Anchor", "soul_anchor", soul_anchor, "Compact gold anchor with a restrained echo inset"),
    Asset("A05", "Rebound Core", "rebound_core", rebound_core, "Open pale wind curl around a blue core"),
    Asset("A06", "Essence Vessel", "essence_vessel", essence_vessel, "Small sea-blue glass vessel with an amethyst stopper"),
    Asset("A07", "Nullstone", "nullstone", nullstone, "Quiet basalt slab with two dark sculk seams"),
    Asset("A08", "Deepcore Geode", "deepcore_geode", deepcore_geode, "Broken stone shell and broad mineral clusters"),
    Asset("A09", "Verdant Spindle", "verdant_spindle", verdant_spindle, "Diagonal spindle with resin bands and vine"),
    Asset("A12", "Crimson Chalice", "crimson_chalice", crimson_chalice, "Plain gold goblet with a dark red bowl"),
    Asset("A13", "Forked Stormstone", "forked_stormstone", forked_stormstone, "Two stone branches with pale wind channels"),
    Asset("A14", "Usurper's Coin", "usurpers_coin", usurpers_coin, "Worn oval coin with mismatched metal halves"),
    Asset("A10", "Stormglass", "stormglass", stormglass, "Small blue bead containing a pale feather"),
    Asset("A15", "Rift Pearl", "rift_pearl", rift_pearl, "Violet pearl with a dark fracture and blue slit"),
    Asset("A16", "Echo Bell", "echo_bell", echo_bell, "Small bronze bell with an amethyst clapper"),
    Asset("A17", "Horizon Dial", "horizon_dial", horizon_dial, "Pocket dial with a dark face and pale needle"),
    Asset("A18", "Clockwork Scarab", "clockwork_scarab", clockwork_scarab, "Copper beetle with mechanical legs and redstone"),
    Asset("A11", "Emberheart", "emberheart", emberheart, "Magma core contained in broken dark stone"),
    Asset("A19", "Abyssal Iris", "abyssal_iris", abyssal_iris, "Prismarine eye casing with a blue iris"),
    Asset("A20", "Furnace Ember", "furnace_ember", furnace_ember, "Narrow Blaze ember in a charred shell"),
    Asset("M01", "Seeker's Eye", "seekers_eye", seekers_eye, "Loose eye with pale sclera and a Shulker-colored shell"),
    Asset("M02", "Heartwood Resin", "heartwood_resin", heartwood_resin, "Raw amber on a chipped heartwood fragment"),
    Asset("M03", "Storm Plume", "storm_plume", storm_plume, "Pale storm feather with layered barbs and a cool shaft"),
    Asset("R00", "Rune Base", "rune_base", rune_base, "Reference calcite rune with coarse stone cells and full-distance branching amethyst veins drawn at single-pixel width", RUNE_SIZE),
)

REFERENCES = (
    "amethyst_shard", "echo_shard", "ender_pearl", "totem_of_undying",
    "wind_charge", "breeze_rod", "ghast_tear", "phantom_membrane",
    "spyglass", "compass_16", "gold_ingot", "gold_nugget", "blaze_powder",
    "magma_cream", "heart_of_the_sea", "feather", "copper_ingot", "redstone",
    "honeycomb", "stick", "wheat_seeds", "flint",
)


def font(size):
    face = Path("C:/Windows/Fonts/segoeui.ttf")
    return ImageFont.truetype(str(face), size) if face.exists() else ImageFont.load_default()


def checkerboard(image, box, step=8):
    d = ImageDraw.Draw(image)
    x0, y0, x1, y1 = box
    for y in range(y0, y1, step):
        for x in range(x0, x1, step):
            color = "#262832" if ((x - x0) // step + (y - y0) // step) % 2 else "#303440"
            d.rectangle((x, y, min(x + step - 1, x1 - 1), min(y + step - 1, y1 - 1)), fill=color)


def enlarge_sprite(sprite, scale):
    assert sprite.width == sprite.height and sprite.width in (SIZE, RUNE_SIZE)
    assert type(scale) is int and scale > 0
    image = sprite.resize((sprite.width * scale, sprite.height * scale), Image.Resampling.NEAREST)
    for y in range(sprite.height):
        for x in range(sprite.width):
            block = image.crop((x * scale, y * scale, (x + 1) * scale, (y + 1) * scale))
            assert set(block.getdata()) == {sprite.getpixel((x, y))}
    return image


def sheet(entries, images, path, title, columns=5):
    cell_w, cell_h, top = 252, 236, 78
    rows = (len(entries) + columns - 1) // columns
    image = Image.new("RGBA", (columns * cell_w, top + rows * cell_h), "#191b23")
    d = ImageDraw.Draw(image)
    d.text((20, 13), title, font=font(15 if columns == 1 and len(title) > 18 else 22), fill="#eee9fa")
    subtitle = "Code drawn / 16 x 16" if columns == 1 else "Code drawn / native 16 x 16 / nearest-neighbor zoom / tiny copy is actual size"
    d.text((20, 46), subtitle, font=font(14), fill="#aeb5cb")
    for index, asset in enumerate(entries):
        x, y = index % columns * cell_w, top + index // columns * cell_h
        d.text((x + 16, y + 5), asset.id, font=font(12), fill="#a99bbe")
        d.text((x + 16, y + 24), asset.name, font=font(16), fill="#eee9fa")
        checkerboard(image, (x + 46, y + 54, x + 206, y + 214))
        image.alpha_composite(enlarge_sprite(images[asset.id], 10), (x + 46, y + 54))
        image.alpha_composite(images[asset.id], (x + 216, y + 190))
    image.save(path)


def rune_example(base, kind):
    glyphs = {
        "feather": (
            "...........ss", "..........slhs", ".........slhhs", "........slhhms",
            ".......slhhhms", "......slhhmms", ".....slhhmmss", "....slhhmms",
            "...slhhhmss", "...slhhmss", "..slhhms", ".slhmss",
            "..slms", "..sms",
        ),
        "target": (
            ".....gggggg.....", "...gg......gg...", "..g..........g..", ".g.....aa.....g.",
            ".g....ahha....g.", "g....ahhhha....g", "g...ahhhhhha...g", "g...ahhhhhha...g",
            "g....ahhhha....g", ".g....ahha....g.", ".g.....aa.....g.", "..g..........g..",
            "...gg......gg...", ".....gggggg.....",
        ),
    }
    # Cool dark outlines keep symbols readable on pale calcite and the purple
    # vein; the former white feather disappeared against the new stone face.
    colors = {"s": "sea1", "l": "sea4", "m": "sea2", "h": "sea4",
              "g": "sea1", "a": "sea2"}
    example = base.copy()
    x0, y0, x1, y1 = RUNE_GLYPH_BOX
    rows = glyphs[kind]
    if kind == "feather":
        # Cross the seam so the preview shows the glyph and the mineral streak
        # independently instead of hiding the streak beneath a parallel symbol.
        rows = tuple(row.ljust(x1 - x0 + 1, ".")[::-1] for row in rows)
    assert len(rows) == y1 - y0 + 1
    ink = set()
    for y, row in enumerate(rows):
        assert len(row) <= x1 - x0 + 1
        for x, key in enumerate(row):
            if key != ".":
                assert base.getpixel((x0 + x, y0 + y)) in RUNE_FACE_COLORS
                example.putpixel((x0 + x, y0 + y), PALETTE[colors[key]])
                ink.add((x0 + x, y0 + y))
    # Symbols may cover the mineral vein on the face, but finer pixels must
    # never alter the tablet silhouette or its coarse outer bevel.
    assert all(x0 <= x <= x1 and y0 <= y <= y1 for x, y in ink)
    assert all(example.getpixel((x, y)) == base.getpixel((x, y))
               for y in range(RUNE_SIZE) for x in range(RUNE_SIZE)
               if not (x0 <= x <= x1 and y0 <= y <= y1))
    return example


def rune_preview(base):
    image = Image.new("RGBA", (1180, 435), "#191b23")
    d = ImageDraw.Draw(image)
    d.text((20, 16), "RUNE / reference stone, calcite recolor, amethyst strike", font=font(22), fill="#eee9fa")
    d.text((20, 48), "Same reference chassis and bevel / 32px canvas / 2x2 stone cells / single-pixel branching veins",
           font=font(14), fill="#aeb5cb")
    feather, target = rune_example(base, "feather"), rune_example(base, "target")
    ART.joinpath("rune-glyph-example.png").write_bytes(png_bytes(target))
    ART.joinpath("rune-glyph-feather.png").write_bytes(png_bytes(feather))
    for x, sprite, label in ((28, rune_chassis(), "Reference / icon removed"),
                             (310, rune_chassis(True), "Calcite / same bevel"),
                             (592, base, "Calcite + amethyst strike")):
        checkerboard(image, (x, 94, x + 256, 350), 16)
        image.alpha_composite(enlarge_sprite(sprite, 8), (x, 94))
        d.text((x, 368), label, font=font(17), fill="#eee9fa")
        image.alpha_composite(sprite, (x + 220, 363))
    d.text((896, 104), "Reference bevel retained", font=font(17), fill="#eee9fa")
    d.text((896, 144), "Bright lower lip", font=font(16), fill="#b5bed1")
    d.text((896, 184), "Thick shaded underside", font=font(16), fill="#b5bed1")
    d.text((896, 224), "Full-distance 1px veins", font=font(16), fill="#b5bed1")
    d.text((896, 264), "16 x 14 glyph space", font=font(16), fill="#b5bed1")
    d.text((20, 413), "No icon on the item base. Separate glyph examples remain preview-only files.",
           font=font(14), fill="#8590a6")
    image.save(ART / "rune-base-preview.png")


def png_bytes(image):
    data = io.BytesIO()
    image.save(data, format="PNG", optimize=False)
    return data.getvalue()


def study_vanilla():
    if not MINECRAFT.exists():
        return {"jar": str(MINECRAFT.relative_to(ROOT)), "available": False,
                "note": "Embedded measured palettes keep drawing reproducible without the local jar."}
    tiles, statistics = [], []
    with zipfile.ZipFile(MINECRAFT) as archive:
        for name in REFERENCES:
            path = f"assets/minecraft/textures/item/{name}.png"
            sprite = Image.open(io.BytesIO(archive.read(path))).convert("RGBA")
            sprite = sprite.crop((0, 0, sprite.width, sprite.width))
            colors = Counter(pixel[:3] for pixel in sprite.getdata() if pixel[3] == 255)
            tiles.append((name, sprite))
            statistics.append({"name": name, "path": path, "colors": len(colors),
                               "opaque_pixels": sum(colors.values())})
        path = "assets/minecraft/textures/block/calcite.png"
        sprite = Image.open(io.BytesIO(archive.read(path))).convert("RGBA")
        colors = Counter(pixel[:3] for pixel in sprite.getdata() if pixel[3] == 255)
        assert set(colors) == {ImageColor.getrgb(value) for value in RAMPS["calcite"]}
        tiles.append(("calcite (block)", sprite))
        statistics.append({"name": "calcite", "path": path, "colors": len(colors),
                           "opaque_pixels": sum(colors.values())})
    image = Image.new("RGBA", (1104, 82 + 176 * 4), "#191b23")
    draw = ImageDraw.Draw(image)
    draw.text((20, 15), "VANILLA STUDY / pinned Minecraft 26.2 textures", font=font(22), fill="#eee9fa")
    draw.text((20, 47), "Material colors and shape scale; artifact silhouettes are original drawings.",
              font=font(14), fill="#aeb5cb")
    for index, (name, sprite) in enumerate(tiles):
        x, y = index % 6 * 184, 82 + index // 6 * 176
        checkerboard(image, (x + 44, y + 10, x + 140, y + 106))
        image.alpha_composite(enlarge_sprite(sprite, 6), (x + 44, y + 10))
        image.alpha_composite(sprite, (x + 155, y + 85))
        draw.text((x + 9, y + 117), name.replace("_", " "), font=font(13), fill="#eee9fa")
        draw.text((x + 9, y + 141), f"{statistics[index]['colors']} colors", font=font(12), fill="#aeb5cb")
    image.save(ART / "vanilla-study.png")
    return {"jar": str(MINECRAFT.relative_to(ROOT)), "available": True, "items": statistics[:len(REFERENCES)],
            "materials": statistics[len(REFERENCES):],
            "palettes": RAMPS}


def validate(asset, image):
    expected = RUNE_SIZE if asset.id == "R00" else SIZE
    assert asset.native_size == expected
    assert image.size == (expected, expected) and image.mode == "RGBA", asset.filename
    pixels = list(image.getdata())
    assert {pixel[3] for pixel in pixels} == {0, 255}, asset.filename
    colors = {pixel[:3] for pixel in pixels if pixel[3]}
    assert len(colors) <= 16, (asset.filename, len(colors))
    assert not any(image.getpixel(point)[3] for point in ((0, 0), (expected - 1, 0), (0, expected - 1), (expected - 1, expected - 1))), asset.filename
    assert all(pixel in PALETTE.values() or pixel == (0, 0, 0, 0) for pixel in pixels), asset.filename
    return {"id": asset.id, "name": asset.name, "size": list(image.size), "mode": image.mode,
            "opaque_colors": len(colors), "opaque_pixels": sum(pixel[3] == 255 for pixel in pixels),
            "alpha_values": [0, 255], "sha256": hashlib.sha256(png_bytes(image)).hexdigest()}


def main():
    ART.mkdir(parents=True, exist_ok=True)
    TEXTURES.mkdir(parents=True, exist_ok=True)
    images, reports, records = {}, [], []
    # Check the entire roster before writing so a mistyped map cannot leave a half-redrawn set.
    for asset in ASSETS:
        sprite = asset.renderer()
        reports.append(validate(asset, sprite))
        images[asset.id] = sprite
        texture = TEXTURES / (asset.filename + ".png")
        records.append({"id": asset.id, "name": asset.name, "item_id": "aetherial:" + asset.filename,
                        "renderer": asset.renderer.__name__, "design": asset.design,
                        "native_size": asset.native_size,
                        "visual_status": "approved candidate A" if asset.id == "A01" else "redrawn; awaiting review",
                        "texture": texture.relative_to(ROOT).as_posix()})
    assert len({record["sha256"] for record in reports}) == len(reports), "Duplicate sprites"
    assert reports[0]["sha256"] == "bfee0db75368734a29d5316de2218eb1cfcdeef5254f29fa9d76ba42fd517d32", "Approved Heart changed"
    base = images["R00"]
    reference, recolored = rune_chassis(), rune_chassis(True)
    assert base.getchannel("A").tobytes() == reference.getchannel("A").tobytes(), "Reference rune silhouette changed"
    amethyst = {PALETTE[f"amethyst{index}"] for index in range(4)}
    assert all(base.getpixel((x, y)) == recolored.getpixel((x, y))
               for y in range(RUNE_SIZE) for x in range(RUNE_SIZE)
               if base.getpixel((x, y)) not in amethyst), "Reference bevel shading changed"
    # The new reference has a broad face rather than a recessed well. Allow its
    # mineral seam beneath glyphs while keeping the bevel outside the ink box.
    x0, y0, x1, y1 = RUNE_GLYPH_BOX
    assert all(base.getpixel((x, y)) in RUNE_FACE_COLORS
               for x in range(x0, x1 + 1) for y in range(y0, y1 + 1))
    assert all(base.getpixel((x, y))[3] == 255
               for x in range(x0 - 1, x1 + 2) for y in range(y0 - 1, y1 + 2))
    for y in range(0, RUNE_SIZE, 2):
        for x in range(0, RUNE_SIZE, 2):
            assert len(set(recolored.crop((x, y, x + 2, y + 2)).getdata())) == 1
    vein = rune_vein_layer()
    assert all(base.getpixel((x, y)) == recolored.getpixel((x, y))
               for y in range(RUNE_SIZE) for x in range(RUNE_SIZE) if not vein.getpixel((x, y))[3])
    for name in ("hunters_prism", "soul_anchor", "horizon_dial", "abyssal_iris"):
        mask = draw_pixel_map(name).getchannel("A")
        assert mask.tobytes() == mask.transpose(Image.Transpose.FLIP_LEFT_RIGHT).tobytes(), name
    eye = Image.new("L", (SIZE, SIZE))
    green = {PALETTE["green" + str(index)] for index in range(4)}
    prism = images["A03"]
    for y in range(SIZE):
        for x in range(SIZE):
            if prism.getpixel((x, y)) in green:
                eye.putpixel((x, y), 255)
    assert eye.getbbox() == (5, 5, 11, 11), "Prism iris shifted or clipped"
    assert eye.tobytes() == eye.transpose(Image.Transpose.FLIP_LEFT_RIGHT).tobytes()
    assert eye.tobytes() == eye.transpose(Image.Transpose.FLIP_TOP_BOTTOM).tobytes()
    plume = images["M03"]
    for y in range(SIZE):
        occupied = [x for x in range(SIZE) if plume.getpixel((x, y))[3]]
        if occupied:
            assert occupied == list(range(min(occupied), max(occupied) + 1)), "Gap in plume"
    rune_mask = base.getchannel("A")
    for y in range(RUNE_SIZE):
        occupied = [x for x in range(RUNE_SIZE) if rune_mask.getpixel((x, y))]
        if occupied:
            assert occupied == list(range(min(occupied), max(occupied) + 1)), "Gap in rune tablet"
    for asset in ASSETS:
        (TEXTURES / (asset.filename + ".png")).write_bytes(png_bytes(images[asset.id]))
    sheet([asset for asset in ASSETS if asset.id.startswith("A")], images,
          ART / "artifacts-preview.png", "ARTIFACTS / revised native 16px sprites")
    sheet(ASSETS[:6], images, ART / "core-artifacts-preview.png", "CORE ARTIFACTS / 16px style review", 3)
    sheet([asset for asset in ASSETS if asset.id.startswith("M")], images,
          ART / "ingredients-preview.png", "SPECIAL INGREDIENTS", 3)
    rune_preview(base)
    review = ART / "review"
    review.mkdir(parents=True, exist_ok=True)
    for asset in ASSETS:
        if asset.id in {"A03", "A04", "A17", "A19", "M01", "M02", "M03"}:
            sheet([asset], images, review / (asset.id + ".png"), asset.id + " / review", 1)
    sheet([ASSETS[0]], images, ART / "style-study/skybound-heart-reference.png", "APPROVED / Skybound Heart A", 1)
    study = study_vanilla()
    manifest = {"version": 7, "generator": "tools/generate_artifact_sprites.py", "date": "2026-10-02",
                "default_native_size": SIZE, "native_size_exceptions": {"R00": RUNE_SIZE},
                "generation": "deterministic pixel maps; doubled reference stone cells with separate single-pixel full-distance amethyst veins",
                "rune_pixel_scales": {"stone": 2, "veins": 1, "glyphs": 1},
                "rune_shape_reference": "docs/enchantment-review/art/reference/rune-tablets.png",
                "rune_glyph_box": list(RUNE_GLYPH_BOX),
                "drawing_sources": ["tools/generate_artifact_sprites.py", "tools/artifact_pixelmaps.py"],
                "approved_reference": "Skybound Heart candidate A",
                "palette_reference": "pinned Minecraft 26.2 item and material textures",
                "assets": records}
    for name, data in (("manifest.json", manifest), ("validation.json", reports), ("vanilla-study.json", study)):
        (ART / name).write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")
    print(json.dumps({"sprites": len(reports), "artifacts": 20, "ingredients": 3, "rune_bases": 1,
                      "colors": {report["id"]: report["opaque_colors"] for report in reports},
                      "native_sizes": {"default": SIZE, "rune_only": RUNE_SIZE}, "generator": manifest["generator"]}, indent=2))


if __name__ == "__main__":
    main()
