"""Generate original 16px geode/wood pixel art, block models, and offline previews.

Vanilla materials supply grain and palette, not the final designs. All added shapes use an 8x8 design grid
expanded to even 2x2 pixel cells, so square channels and paired seams center between pixels 7 and 8.
"""

import io
import json
import math
import re
import zipfile
from functools import lru_cache
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont


ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/aetherial"
MINECRAFT = ROOT / "build/moddev/artifacts/minecraft-patched-26.2.0.63.jar"
SIZE = 16
BLOCKS = (
    "aetherial_altar", "unbinding_stone", "pedestal", "shelf",
    "brazier", "warding_obelisk", "book_storage", "ritual_storage", "rune_inscriber",
)
PATTERNS = []
MATERIALS = {
    "b": ("smooth_basalt", 1.0), "d": ("smooth_basalt", 0.65),
    "c": ("calcite", 1.0), "C": ("calcite", 1.07), "g": ("calcite", 0.72),
    "a": ("amethyst_block", 1.0), "A": ("amethyst_block", 1.12),
    "w": ("spruce_planks", 1.0), "W": ("oak_planks", 1.0),
    "k": ("spruce_planks", 0.58), "p": ("calcite", 0.92),
    "h": ("calcite", 0.8), "P": ("calcite", 1.04),
}


@lru_cache(maxsize=None)
def vanilla(name, folder="block"):
    if not MINECRAFT.is_file():
        raise FileNotFoundError("Run gradlew createMinecraftArtifacts before regenerating geode art")
    with zipfile.ZipFile(MINECRAFT) as archive:
        image = Image.open(io.BytesIO(archive.read(f"assets/minecraft/textures/{folder}/{name}.png")))
        image = image.convert("RGBA")
    return image.crop((0, 0, image.width, image.width))


def save(image, name, folder="block"):
    target = ASSETS / "textures" / folder / (name + ".png")
    target.parent.mkdir(parents=True, exist_ok=True)
    image.save(target, optimize=False)


def pattern(name, rows, base="calcite", symmetric=False, folder="block"):
    assert len(rows) == 8 and all(len(row) == 8 for row in rows), name
    if symmetric:
        assert all(row == row[::-1] for row in rows), "off-center motif: " + name
    image = vanilla(base).copy() if base else Image.new("RGBA", (16, 16))
    masks = {}
    for cy, row in enumerate(rows):
        for cx, material in enumerate(row):
            if material == ".":
                continue
            source, light = MATERIALS[material]
            source = vanilla(source)
            mask = masks.setdefault(material, Image.new("1", (16, 16)))
            for y in range(cy * 2, cy * 2 + 2):
                for x in range(cx * 2, cx * 2 + 2):
                    color = source.getpixel((x, y))
                    image.putpixel((x, y), tuple(min(255, round(c * light)) for c in color[:3]) + (255,))
                    mask.putpixel((x, y), 1)
    PATTERNS.append((name, masks))
    save(image, name, folder)
    return image


def altar():
    pattern("aetherial_altar", ["cccccccc", "gggggggg", "baabbaab", "baaccaab",
                              "baaccaab", "baabbaab", "gggggggg", "cccccccc"], "smooth_basalt", True)
    pattern("aetherial_altar_top", ["cccccccc", "cbbbbbbc", "cbaaaabc", "cbaccabc",
                                  "cbaccabc", "cbaaaabc", "cbbbbbbc", "cccccccc"], "calcite", True)
    pattern("altar_support", ["bbbbbbbb", "ccbbbbcc", "ccbaabcc", "ccbaabcc",
                             "ccbaabcc", "ccbaabcc", "ccbbbbcc", "bbbbbbbb"], "smooth_basalt", True)
    pattern("altar_corner", ["cccccccc", "ccaaaacc", "ccaaaacc", "bbbbbbbb",
                            "bbbbbbbb", "ccaaaacc", "ccaaaacc", "cccccccc"], "calcite", True)


def extraction():
    pattern("unbinding_stone", ["bbbbbbbb", "gggggggg", "bccaaccb", "bcbaabcb",
                               "bcbaabcb", "bccaaccb", "dddddddd", "bbbbbbbb"], "smooth_basalt", True)
    pattern("unbinding_stone_top", ["bbbbbbbb", "bcccaccb", "bcbbabcb", "bcb.a.cc",
                                   "cc.a.bcb", "bcbabbcb", "bccacccb", "bbbbbbbb"], "calcite")


def rune_inscriber():
    pattern("rune_inscriber", ["cccccccc", "gggggggg", "ccbaabcc", "ccbaabcc",
                              "ccbaabcc", "ccbaabcc", "gggggggg", "cccccccc"], "calcite", True)
    pattern("rune_inscriber_top", ["bbbbbbbb", "bccccccb", "bccaaccb", "bcaaaacb",
                                  "bccaaccb", "bccaaccb", "bccccccb", "bbbbbbbb"], "calcite", True)
    # A separate stone texture prevents the pillar's vertical inlay appearing on the horizontal foot/rim.
    pattern("rune_inscriber_base", ["bbbbbbbb", "bccccccb", "bcbbbbcb", "bcbbbbcb",
                                   "bcbbbbcb", "bcbbbbcb", "bccccccb", "bbbbbbbb"], "smooth_basalt", True)


def pedestal():
    pattern("pedestal", ["cccccccc", "gggggggg", "ccbaabcc", "ccbaabcc",
                        "ccbaabcc", "ccbaabcc", "gggggggg", "cccccccc"], "calcite", True)
    pattern("pedestal_top", ["cccccccc", "cggggggc", "cgbbbbgc", "cgbaabgc",
                            "cgbaabgc", "cgbbbbgc", "cggggggc", "cccccccc"], "calcite", True)
    # A vertical crystal seam cannot double as a horizontal foot: its cropped center becomes a purple stripe.
    pattern("pedestal_base", ["cccccccc", "gggggggg", "cbbbbbbc", "cbbbbbbc",
                             "cbbbbbbc", "cbbbbbbc", "gggggggg", "cccccccc"], "calcite", True)


def brazier():
    pattern("brazier", ["cccccccc", "gggggggg", "bbcaacbb", "ddcaacdd",
                       "bbcaacbb", "ddcaacdd", "bbbbbbbb", "cccccccc"], "smooth_basalt", True)
    pattern("brazier_rim", ["cccccccc", "cgcaacgc", "cgcaacgc", "cccccccc",
                           "cccccccc", "cgcaacgc", "cgcaacgc", "cccccccc"], "calcite", True)
    # Netherrack is the central fuel patch beneath vanilla fire; the stone bowl remains a single mod block.
    image = vanilla("smooth_basalt").copy()
    source = vanilla("netherrack")
    image.paste(source.crop((2, 2, 14, 14)), (2, 2))
    save(image, "brazier_fuel")


def ward():
    pattern("warding_obelisk", ["cccccccc", "bbbbbbbb", "bccaaccb", "bccaaccb",
                              "bcb..bcb", "bccaaccb", "bccaaccb", "bbbbbbbb"], "smooth_basalt", True)
    pattern("warding_obelisk_top", ["bbbbbbbb", "bccccccb", "bcaaaacb", "bcaaaacb",
                                  "bcaaaacb", "bcaaaacb", "bccccccb", "bbbbbbbb"], "smooth_basalt", True)
    # The neck and steps previously sampled the front's interrupted crystal seam, splitting their top faces.
    pattern("warding_obelisk_base", ["bbbbbbbb", "bccccccb", "bcbbbbcb", "bcbbbbcb",
                                   "bcbbbbcb", "bcbbbbcb", "bccccccb", "bbbbbbbb"], "smooth_basalt", True)


def cabinets():
    # Books occupy square-edged compartments; wood grain and amethyst repairs distinguish these from stone.
    image = pattern("shelf", ["wwaaaaww", "WkkkkkkW", "WkkkkkkW", "WWWWWWWW",
                            "WWWWWWWW", "WkkkkkkW", "WkkkkkkW", "wwaaaaww"], "spruce_planks", True)
    d = ImageDraw.Draw(image)
    for y in (2, 10):
        for x, color in ((2, "#91533e"), (4, "#5d477e"), (6, "#7c853e"),
                         (8, "#52718a"), (10, "#aa8c54"), (12, "#694b5c")):
            d.rectangle((x, y, x + 1, y + 3), fill=color)
    save(image, "shelf")
    pattern("book_storage", ["wwaaaaww", "WkkkkkkW", "WppkkppW", "WwwkkwwW",
                           "WppkkppW", "WwwkkwwW", "WkkkkkkW", "wwaaaaww"], "spruce_planks", True)
    for name in ("shelf", "book_storage"):
        pattern(name + "_side", ["wwWWWWww", "wWkkkkWw", "wWwwwwWw", "aawwwwaa",
                                "aawwwwaa", "wWwwwwWw", "wWkkkkWw", "wwWWWWww"], "spruce_planks", True)
        pattern(name + "_top", ["wwWWWWww", "wWwwwwWw", "WwwwwwwW", "WwwaawwW",
                               "WwwaawwW", "WwwwwwwW", "wWwwwwWw", "wwWWWWww"], "spruce_planks", True)
    pattern("ritual_storage", ["ccaaaacc", "cbbbbbbc", "cbddddbc", "cbddddbc",
                             "cbddddbc", "cbddddbc", "cbbbbbbc", "cccccccc"], "smooth_basalt", True)
    pattern("ritual_storage_side", ["cccccccc", "bccccccb", "bcbaabcb", "bcbaabcb",
                                  "bcbaabcb", "bcbaabcb", "bccccccb", "bbbbbbbb"], "smooth_basalt", True)
    pattern("ritual_storage_top", ["aaccccaa", "aaccccaa", "ccbbbbcc", "ccbaabcc",
                                 "ccbaabcc", "ccbbbbcc", "aaccccaa", "aaccccaa"], "calcite", True)
    pattern("ritual_storage_inner", ["bbbbbbbb", "bddddddb", "bdbaabdb", "bdbaabdb",
                                   "bdbaabdb", "bdbaabdb", "bddddddb", "bbbbbbbb"], "smooth_basalt", True)
    pattern("ritual_drawer_panel", ["gggggggg", "cbbbbbbc", "cbddddbc", "cbddddbc",
                                  "cbddddbc", "cbddddbc", "cbbbbbbc", "gggggggg"], "smooth_basalt", True)


def guidebook():
    rows = ["..hhhh..", ".aCCCCb.", ".ACggCp.", ".aCCCCp.",
            ".aCggCp.", ".aCCCCp.", ".abPPPb.", "..bbbb.."]
    image = pattern("guidebook", rows, None, folder="item")
    pigments = {"b": (71, 69, 78), "h": (167, 165, 161), "C": (231, 228, 216),
                "g": (139, 139, 139), "p": (201, 186, 161), "P": (238, 228, 205),
                "a": (128, 96, 181), "A": (182, 140, 221)}
    # Full-strength calcite grain broke the old cover into unrelated rock-like patches. Quiet that grain
    # on a continuous cover; a separate shaded page block and uninterrupted binding carry the book shape.
    for cy, row in enumerate(rows):
        for cx, material in enumerate(row):
            if material == ".":
                continue
            grain = 0.35 if material in "aA" else 0.10
            for y in range(cy * 2, cy * 2 + 2):
                for x in range(cx * 2, cx * 2 + 2):
                    natural = image.getpixel((x, y))
                    color = tuple(round(base * (1 - grain) + value * grain)
                                  for base, value in zip(pigments[material], natural[:3]))
                    image.putpixel((x, y), color + (255,))
    save(image, "guidebook", "item")


def minecraft_style_tome():
    # The selected version is the earlier purple vanilla-style book, not the bronze-edged original.
    image = vanilla("enchanted_book", "item").copy()
    for y in range(16):
        for x in range(16):
            r, g, b, a = image.getpixel((x, y))
            if a and r > g * 1.25 and r > b * 1.05:
                image.putpixel((x, y), (round(r * 0.78), round(r * 0.55), r, a))
    d = ImageDraw.Draw(image)
    d.line((8, 5, 10, 7, 8, 9, 6, 7, 8, 5), fill="#ad85d4")
    d.point((8, 7), fill="#e5caf6")
    save(image, "aetherial_tome", "item")


def items():
    image = vanilla("experience_bottle", "item").copy()
    for y in range(16):
        for x in range(16):
            r, g, b, a = image.getpixel((x, y))
            if a and g > r * 1.15 and g > b * 1.1:
                light = max(r, g, b)
                image.putpixel((x, y), (round(light * 0.78), round(light * 0.55), light, a))
    save(image, "essence_bottle", "item")
    guidebook()
    minecraft_style_tome()


def texture(reference):
    namespace, location = reference.split(":")
    folder, name = location.split("/", 1)
    if namespace == "minecraft":
        return vanilla(name, folder)
    return Image.open(ASSETS / "textures" / (location + ".png")).convert("RGBA")


def box(start, end, side, top=None, bottom=None, full_top=False):
    faces = {face: {"texture": "#" + side} for face in ("north", "south", "east", "west")}
    faces["up"] = {"texture": "#" + (top or side)}
    faces["down"] = {"texture": "#" + (bottom or side)}
    if full_top:
        # Complete inlays belong on the ritual surface. Side UVs follow physical coordinates so calcite
        # grain stays at vanilla texel density instead of squeezing a full block texture onto a thin rim.
        faces["up"]["uv"] = [0, 0, 16, 16]
    return {"from": start, "to": end, "faces": faces}


def models():
    definitions = {}
    definitions["rune_inscriber"] = [
        box([2, 0, 2], [14, 2, 14], "stone"),
        box([4, 2, 4], [12, 10, 12], "side"),
        box([1, 10, 1], [15, 12, 15], "stone"),
        box([2, 12, 2], [14, 14, 14], "stone", "top", full_top=True),
    ]
    definitions["aetherial_altar"] = [
        box([1, 0, 2], [5, 2, 14], "stone"), box([11, 0, 2], [15, 2, 14], "stone"),
        box([2, 2, 3], [4, 10, 13], "stone"), box([12, 2, 3], [14, 10, 13], "stone"),
        box([4, 4, 6], [12, 6, 10], "stone"), box([0, 10, 0], [16, 12, 16], "side"),
        box([1, 12, 1], [15, 14, 15], "side", "top", full_top=True),
    ] + [box([x, 12, z], [x + 2, 16, z + 2], "corner") for x in (0, 14) for z in (0, 14)]
    definitions["ritual_storage"] = [
        box([1, 0, 1], [15, 2, 15], "stone", "inside"),
        box([1, 2, 1], [15, 14, 3], "side", "rim"),
        box([1, 2, 13], [15, 14, 15], "side", "rim"),
        box([1, 2, 3], [3, 14, 13], "side", "rim"),
        box([13, 2, 3], [15, 14, 13], "side", "rim"),
        box([0, 14, 0], [2, 16, 16], "stone", "rim"),
        box([14, 14, 0], [16, 16, 16], "stone", "rim"),
        box([2, 14, 0], [14, 16, 2], "stone", "rim"),
        box([2, 14, 14], [14, 16, 16], "stone", "rim"),
    ]
    definitions["ritual_storage"][1]["faces"]["north"] = {"texture": "#front", "uv": [0, 0, 16, 16]}
    definitions["ritual_storage"][1]["faces"]["south"]["texture"] = "#inside"
    definitions["ritual_storage"][2]["faces"]["north"]["texture"] = "#inside"
    definitions["ritual_storage"][3]["faces"]["east"]["texture"] = "#inside"
    definitions["ritual_storage"][4]["faces"]["west"]["texture"] = "#inside"
    definitions["unbinding_stone"] = [
        box([2, 0, 2], [14, 2, 14], "stone"),
        box([3, 2, 3], [13, 8, 13], "side", full_top=True),
        box([1, 8, 1], [15, 10, 15], "stone", "top", full_top=True),
    ]
    definitions["pedestal"] = [
        box([3, 0, 3], [13, 2, 13], "stone"), box([4, 2, 4], [12, 3, 12], "stone"),
        box([6, 3, 6], [10, 12, 10], "side", full_top=True),
        box([4, 12, 4], [12, 13, 12], "stone"),
        box([2, 13, 2], [14, 16, 14], "stone", "top", full_top=True),
    ]
    definitions["brazier"] = [
        box([x, 0, z], [x + 2, 5, z + 2], "stone") for x in (3, 11) for z in (3, 11)
    ] + [
        box([2, 5, 2], [14, 7, 14], "stone", "coals", full_top=True),
        box([1, 7, 1], [3, 11, 15], "side", "rim"),
        box([13, 7, 1], [15, 11, 15], "side", "rim"),
        box([3, 7, 1], [13, 11, 3], "side", "rim"),
        box([3, 7, 13], [13, 11, 15], "side", "rim"),
        {"from": [4, 7, 8], "to": [12, 16, 8], "shade": False,
         "faces": {f: {"uv": [0, 0, 16, 16], "texture": "#flame"} for f in ("north", "south")}},
        {"from": [8, 7, 4], "to": [8, 16, 12], "shade": False,
         "faces": {f: {"uv": [0, 0, 16, 16], "texture": "#flame"} for f in ("east", "west")}},
    ]
    definitions["warding_obelisk"] = [
        box([3, 0, 3], [13, 2, 13], "stone"), box([4, 2, 4], [12, 4, 12], "stone"),
        box([5, 4, 5], [11, 12, 11], "side", "top", full_top=True),
        box([6, 12, 6], [10, 14, 10], "stone"), box([7, 14, 7], [9, 16, 9], "stone", "top", full_top=True),
    ]
    materials = {
        "aetherial_altar": "altar_support", "unbinding_stone": "unbinding_stone",
        "pedestal": "pedestal_base", "brazier": "brazier", "warding_obelisk": "warding_obelisk_base",
        "ritual_storage": "ritual_storage_side", "rune_inscriber": "rune_inscriber_base",
    }
    for name in BLOCKS:
        textures = {"side": name, "top": name + "_top", "particle": name}
        if name == "brazier":
            textures.update(top="brazier_rim", rim="brazier_rim", coals="brazier_fuel",
                            flame="minecraft:block/fire_0")
        if name == "aetherial_altar":
            textures["corner"] = "altar_corner"
        if name == "ritual_storage":
            textures.update(front=name, side=name + "_side", inside="ritual_storage_inner", rim=name + "_top")
        if name in definitions:
            textures["stone"] = materials[name]
            elements = definitions[name]
        else:
            textures.update(front=name, side=name + "_side", bottom=name + "_top")
            elements = [box([0, 0, 0], [16, 16, 16], "side", "top", "bottom", full_top=True)]
            for face in ("north", "south"):
                elements[0]["faces"][face]["texture"] = "#front"
            for face, data in elements[0]["faces"].items():
                data["cullface"] = face
        model = {"parent": "minecraft:block/block",
                 "textures": {key: value if ":" in value else "aetherial:block/" + value
                              for key, value in textures.items()},
                 "elements": elements}
        target = ASSETS / "models/block" / (name + ".json")
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(json.dumps(model, indent=2) + "\n", encoding="utf-8")


def default_uv(element, face):
    x0, y0, z0 = element["from"]
    x1, y1, z1 = element["to"]
    return {
        "up": [x0, z0, x1, z1], "down": [x0, 16 - z1, x1, 16 - z0],
        "north": [16 - x1, 16 - y1, 16 - x0, 16 - y0],
        "south": [x0, 16 - y1, x1, 16 - y0],
        "west": [z0, 16 - y1, z1, 16 - y0],
        "east": [16 - z1, 16 - y1, 16 - z0, 16 - y0],
    }[face]


def validate():
    for name, masks in PATTERNS:
        for mask in masks.values():
            for y in range(0, 16, 2):
                for x in range(0, 16, 2):
                    assert len({mask.getpixel((x + dx, y + dy)) for dx in (0, 1) for dy in (0, 1)}) == 1, name
    for path in (ASSETS / "textures/block").glob("*.png"):
        with Image.open(path) as image:
            assert image.mode == "RGBA" and image.size == (16, 16), path
            assert set(image.getchannel("A").getdata()) <= {0, 255}, path
    for name in BLOCKS:
        model = json.loads((ASSETS / "models/block" / (name + ".json")).read_text())
        for reference in model["textures"].values():
            assert texture(reference).size == (16, 16), reference
        for element in model["elements"]:
            assert all(0 <= a <= b <= 16 for a, b in zip(element["from"], element["to"])), element
            for face, data in element["faces"].items():
                assert data["texture"][1:] in model["textures"], data
                assert all(0 <= value <= 16 for value in data.get("uv", default_uv(element, face))), data
    # Geometry lives in JSON and Java for different consumers; compare them so editing art cannot leave
    # an invisible collision box behind. Decorative zero-thickness flame planes intentionally have no box.
    java = (ROOT / "src/main/java/aetherial/block/AeBlockShapes.java").read_text(encoding="utf-8")
    names = {"aetherial_altar": "ALTAR", "unbinding_stone": "UNBINDING_STONE", "pedestal": "PEDESTAL",
             "brazier": "BRAZIER", "warding_obelisk": "WARDING_OBELISK", "ritual_storage": "RITUAL_STORAGE",
             "rune_inscriber": "RUNE_INSCRIBER"}
    for name, field in names.items():
        section = re.search(r"VoxelShape " + field + r" = Shapes\.or\((.*?)\);", java, re.S).group(1)
        collision = [tuple(float(v.strip()) for v in values.split(","))
                     for values in re.findall(r"Block\.box\(([^)]+)\)", section)]
        model = json.loads((ASSETS / "models/block" / (name + ".json")).read_text())
        solid = [tuple(element["from"] + element["to"]) for element in model["elements"]
                 if all(a < b for a, b in zip(element["from"], element["to"]))]
        assert sorted(collision) == sorted(solid), "Model/collision mismatch: " + name
    for name in ("aetherial_tome", "essence_bottle", "guidebook"):
        with Image.open(ASSETS / "textures/item" / (name + ".png")) as image:
            assert image.size == (16, 16) and image.mode == "RGBA", name


def model_preview(name):
    # Orthographic pixel projection previews silhouettes/UVs without claiming to reproduce Minecraft lighting.
    model = json.loads((ASSETS / "models/block" / (name + ".json")).read_text())
    if name == "ritual_storage":
        # Face the north drawer toward this preview camera; game placement uses its real facing state.
        for element in model["elements"]:
            x0, y0, z0 = element["from"]
            x1, y1, z1 = element["to"]
            element["from"], element["to"] = [16 - x1, y0, 16 - z1], [16 - x0, y1, 16 - z0]
            swapped = {"north": "south", "south": "north", "east": "west", "west": "east"}
            element["faces"] = {swapped.get(face, face): data for face, data in element["faces"].items()}
    image = Image.new("RGBA", (192, 192))
    d = ImageDraw.Draw(image)
    d.ellipse((35, 144, 161, 175), fill=(0, 0, 0, 65))
    scale = 4.9

    def project(p):
        x, y, z = p
        return (96 + (x - z) * scale * math.sqrt(3) / 2, 106 + (x + z) * scale / 2 - y * scale)

    faces = []
    for element in model["elements"]:
        x0, y0, z0 = element["from"]
        x1, y1, z1 = element["to"]
        corners = {
            "up": [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)],
            "south": [(x0, y1, z1), (x1, y1, z1), (x1, y0, z1), (x0, y0, z1)],
            "east": [(x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1)],
        }
        for face in ("up", "south", "east"):
            if face not in element["faces"]:
                continue
            points = corners[face]
            depth = sum(p[0] + p[2] + p[1] * 1.5 for p in points) / 4
            faces.append((depth, face, element, points))
    for _, face, element, points in sorted(faces, key=lambda entry: entry[0]):
        data = element["faces"][face]
        reference = model["textures"][data["texture"][1:]]
        with texture(reference).copy() as face_image:
            u0, v0, u1, v1 = data.get("uv", default_uv(element, face))
            width = max(1, round(u1 - u0))
            height = max(1, round(v1 - v0))
            face_image = face_image.crop((int(u0), int(v0), int(u1), int(v1)))
            face_image = face_image.resize((width, height), Image.Resampling.NEAREST)
            shade = 1.0 if element.get("shade") is False else {"up": 1.0, "south": 0.72, "east": 0.86}[face]
            p0, p1, _, p3 = points
            for y in range(height):
                for x in range(width):
                    color = face_image.getpixel((x, y))
                    if not color[3]:
                        continue
                    polygon = []
                    for a, b in ((x, y), (x + 1, y), (x + 1, y + 1), (x, y + 1)):
                        polygon.append(project(tuple(p0[i] + (p1[i] - p0[i]) * a / width
                                                     + (p3[i] - p0[i]) * b / height for i in range(3))))
                    d.polygon(polygon, fill=tuple(round(c * shade) for c in color[:3]) + (255,))
    return image


def preview():
    item_y = 102 + math.ceil(len(BLOCKS) / 4) * 286
    sheet = Image.new("RGB", (1000, item_y + 136), "#191820")
    d = ImageDraw.Draw(sheet)
    font = ImageFont.load_default(size=16)
    small = ImageFont.load_default(size=13)
    d.text((24, 18), "AETHERIAL / GEODE BLOCK PLACEHOLDERS", font=font, fill="#ddd2e9")
    d.text((24, 45), "Original 16px textures. Calcite, basalt, amethyst + wood. Offline preview; client lighting differs.",
           font=small, fill="#a49aaa")
    for index, name in enumerate(BLOCKS):
        x, y = 16 + (index % 4) * 246, 82 + (index // 4) * 286
        d.rounded_rectangle((x, y, x + 235, y + 274), radius=8, fill="#24222d", outline="#383341")
        d.text((x + 12, y + 10), name.replace("aetherial_", "").replace("_", " ").upper(),
               font=small, fill="#cfbddc")
        rendered = model_preview(name)
        sheet.paste(rendered, (x + 22, y + 20), rendered)
        for i, suffix in enumerate(("", "_top")):
            path = ASSETS / "textures/block" / (name + suffix + ".png")
            if path.is_file():
                with Image.open(path) as texture:
                    texture = texture.resize((48, 48), Image.Resampling.NEAREST)
                    sheet.paste(texture, (x + 12 + i * 60, y + 215), texture)
        d.text((x + 139, y + 224), "16px\neven grid", font=small, fill="#a49aaa")
    d.text((28, item_y), "ITEMS", font=small, fill="#cfbddc")
    for index, name in enumerate(("aetherial_tome", "essence_bottle", "guidebook")):
        x = 34 + index * 310
        with Image.open(ASSETS / "textures/item" / (name + ".png")) as item:
            item = item.resize((80, 80), Image.Resampling.NEAREST)
            sheet.paste(item, (x, item_y + 29), item)
        d.text((x + 94, item_y + 59), name.replace("_", " "), font=font, fill="#ddd2e9")
    sheet.save(ROOT / "docs/placeholder-art-preview.png")


def texture_preview():
    drawer_y = 58 + math.ceil(len(BLOCKS) / 4) * 246
    sheet = Image.new("RGB", (1160, drawer_y + 520), "#191820")
    d = ImageDraw.Draw(sheet)
    font = ImageFont.load_default(size=15)
    small = ImageFont.load_default(size=12)
    d.text((20, 15), "16 x 16 TEXTURES / EVEN 2px DESIGN CELLS / NATIVE MATERIAL GRAIN", font=font, fill="#ddd2e9")
    for index, name in enumerate(BLOCKS):
        x, y = 20 + (index % 4) * 286, 54 + (index // 4) * 246
        d.text((x, y), name.replace("aetherial_", "").replace("_", " ").upper(), font=small, fill="#ddd2e9")
        candidates = [name, "brazier_fuel" if name == "brazier" else name + "_top"]
        for i, candidate in enumerate(candidates):
            path = ASSETS / "textures/block" / (candidate + ".png")
            if path.is_file():
                with Image.open(path) as image:
                    image = image.resize((112, 112), Image.Resampling.NEAREST)
                    sheet.paste(image, (x + i * 126, y + 25))
                d.text((x + i * 126, y + 143), "front" if i == 0 else "fuel bed" if name == "brazier" else "top",
                       font=small, fill="#9e94aa")
        d.text((x, y + 183), "16px grid: midpoint between 7 / 8", font=small, fill="#9e94aa")
    d.text((20, drawer_y), "ADAPTIVE DRAWER / REAL ITEM SPRITES + TOTALS / OFFLINE ILLUSTRATION", font=font, fill="#ddd2e9")
    # These panels use separate item sprites, like the live renderer, instead of shrinking icons into a block PNG.
    examples = (("amethyst_shard", 128), ("lapis_lazuli", 64), ("aetherial_tome", 3), ("diamond", 32))
    for count in range(1, 5):
        x, y = 20 + (count - 1) * 286, drawer_y + 39
        d.rectangle((x, y, x + 250, y + 220), fill="#24222d", outline="#514b61")
        columns = math.ceil(math.sqrt(count))
        rows = math.ceil(count / columns)
        width, height = 238 / columns, 206 / rows
        for index in range(count):
            row = index // columns
            row_size = min(columns, count - row * columns)
            cx = x + 125 - row_size * width / 2 + (index % columns + 0.5) * width
            cy = y + 7 + (row + 0.5) * height
            panel = texture("aetherial:block/ritual_drawer_panel").resize((round(width - 4), round(height - 4)),
                                                                         Image.Resampling.NEAREST)
            sheet.paste(panel, (round(cx - panel.width / 2), round(cy - panel.height / 2)))
            item, total = examples[index]
            sprite = texture("aetherial:item/aetherial_tome") if item == "aetherial_tome" else vanilla(item, "item")
            size = round(min(width * 0.60, height * 0.55))
            sprite = sprite.resize((size, size), Image.Resampling.NEAREST)
            sheet.paste(sprite, (round(cx - size / 2), round(cy - height * 0.13 - size / 2)), sprite)
            label = str(total)
            label_font = ImageFont.load_default(size=max(12, round(height * 0.15)))
            d.text((cx, cy + height * 0.23), label, anchor="mt", font=label_font, fill="#e2d8f0")
        d.text((x + 4, y + 227), f"{count} occupied type" + ("s" if count > 1 else ""), font=small, fill="#ddd2e9")
    d.text((20, drawer_y + 307), "ITEM SPRITES / TRANSPARENT SILHOUETTES", font=font, fill="#ddd2e9")
    for index, name in enumerate(("guidebook", "aetherial_tome", "essence_bottle")):
        x = 25 + index * 350
        image = texture("aetherial:item/" + name).resize((128, 128), Image.Resampling.NEAREST)
        sheet.paste(image, (x, drawer_y + 342), image)
        d.text((x + 142, drawer_y + 387), name.replace("_", " "), font=font, fill="#ddd2e9")
    sheet.save(ROOT / "docs/placeholder-textures-preview.png")


def item_preview():
    sheet = Image.new("RGB", (660, 270), "#191820")
    d = ImageDraw.Draw(sheet)
    font = ImageFont.load_default(size=14)
    d.text((20, 16), "ITEM SPRITES / 16 x 16 / CODE-GENERATED PIXEL ART", font=font, fill="#ddd2e9")
    for index, (name, title) in enumerate((("guidebook", "STONE NOTEBOOK"), ("aetherial_tome", "PURPLE TOME"))):
        x = 35 + index * 320
        sprite = texture("aetherial:item/" + name)
        image = sprite.resize((160, 160), Image.Resampling.NEAREST)
        sheet.paste(image, (x, 55), image)
        sheet.paste(sprite, (x + 205, 120), sprite)
        d.text((x, 231), title, font=font, fill="#ddd2e9")
    sheet.save(ROOT / "docs/placeholder-item-sprites-preview.png")


def main():
    altar()
    extraction()
    rune_inscriber()
    pedestal()
    brazier()
    ward()
    cabinets()
    items()
    models()
    validate()
    preview()
    texture_preview()
    item_preview()
    print(f"Generated {len(BLOCKS)} block models, 16px geode textures, 3 item sprites, and offline preview; asset checks passed.")


if __name__ == "__main__":
    main()
