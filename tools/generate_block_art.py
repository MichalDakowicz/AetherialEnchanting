"""Generate vanilla-scale geode block art, cuboid models, and an offline preview.

Python + Pillow are development tools only. Minecraft's local patched artifact supplies the actual geode
texture bases; models reference untouched vanilla materials directly instead of packaging replacement art.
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
    "brazier", "warding_obelisk", "book_storage", "ritual_storage",
)


@lru_cache(maxsize=None)
def vanilla(name, folder="block"):
    if not MINECRAFT.is_file():
        raise FileNotFoundError("Run gradlew createMinecraftArtifacts before regenerating geode art")
    with zipfile.ZipFile(MINECRAFT) as archive:
        image = Image.open(io.BytesIO(archive.read(f"assets/minecraft/textures/{folder}/{name}.png")))
        image = image.convert("RGBA")
    # The game uses the full animated sprite; the offline preview shows one frame.
    return image.crop((0, 0, image.width, image.width))


def save(image, name, folder="block"):
    target = ASSETS / "textures" / folder / (name + ".png")
    target.parent.mkdir(parents=True, exist_ok=True)
    image.save(target, optimize=False)


def stone(name, material="calcite"):
    image = vanilla(material).copy()
    return image, ImageDraw.Draw(image)


def patch(image, material, bounds):
    image.paste(vanilla(material).crop(bounds), bounds[:2])


def inlay(image, pixels, material="amethyst_block"):
    base = vanilla(material)
    for x, y in pixels:
        image.putpixel((x, y), base.getpixel((x, y)))


def altar():
    image, d = stone("aetherial_altar")
    # Small mineral inclusions keep calcite recognizable; broad frames obscured the material in the first pass.
    inlay(image, [(7, 6), (8, 7), (7, 8), (8, 9)])
    save(image, "aetherial_altar")
    image, d = stone("altar_top")
    fault = [(x, y) for y in range(4, 12) for x in range(4, 12) if abs(x - 7) + abs(y - 7) <= 3]
    inlay(image, [(x, y) for y in range(3, 13) for x in range(3, 13)
                  if abs(x - 7) + abs(y - 7) == 4], "smooth_basalt")
    inlay(image, fault)
    save(image, "aetherial_altar_top")


def extraction():
    image, d = stone("unbinding_stone", "smooth_basalt")
    inlay(image, [(7, 4), (8, 5), (7, 6), (7, 7), (8, 8), (8, 9), (7, 10), (7, 11)], "calcite")
    save(image, "unbinding_stone")
    image, d = stone("unbinding_top", "smooth_basalt")
    patch(image, "calcite", (2, 2, 14, 14))
    inlay(image, [(8, 1), (7, 2), (7, 3), (8, 4), (8, 5), (7, 6), (7, 7), (8, 8),
                  (9, 9), (8, 10), (8, 11), (7, 12), (7, 13), (8, 14)])
    save(image, "unbinding_stone_top")


def pedestal():
    image, d = stone("pedestal")
    inlay(image, [(7, 7), (8, 7), (7, 8), (8, 8)])
    save(image, "pedestal")
    image, d = stone("pedestal_top")
    patch(image, "smooth_basalt", (5, 5, 11, 11))
    patch(image, "amethyst_block", (6, 6, 10, 10))
    save(image, "pedestal_top")


def brazier():
    image, d = stone("brazier", "smooth_basalt")
    patch(image, "calcite", (0, 0, 16, 2))
    inlay(image, [(4, 7), (4, 8), (11, 9), (11, 10)])
    save(image, "brazier")


def ward():
    image, d = stone("warding_obelisk", "smooth_basalt")
    patch(image, "calcite", (6, 2, 10, 14))
    inlay(image, [(7, 3), (8, 4), (7, 5), (8, 6), (7, 7), (8, 8), (7, 9), (8, 10), (7, 11), (8, 12)])
    save(image, "warding_obelisk")
    image, d = stone("ward_top", "smooth_basalt")
    patch(image, "calcite", (2, 2, 14, 14))
    patch(image, "amethyst_block", (4, 4, 12, 12))
    save(image, "warding_obelisk_top")


def item_mark(image, name, x, y, size=5):
    sprite = vanilla(name, "item")
    sprite = sprite.crop(sprite.getbbox()).resize((size, size), Image.Resampling.NEAREST)
    image.alpha_composite(sprite, (x, y))


def cabinets():
    for name in ("shelf", "book_storage", "ritual_storage"):
        image, d = stone(name)
        if name == "shelf":
            books = vanilla("bookshelf")
            # Vanilla book spines remain intact; only the wooden case becomes geode stone.
            image.paste(books.crop((1, 2, 15, 7)), (1, 2))
            image.paste(books.crop((1, 10, 15, 15)), (1, 10))
        elif name == "book_storage":
            patch(image, "smooth_basalt", (2, 2, 14, 14))
            for y in (3, 6, 9, 12):
                for x in (3, 9):
                    d.line((x, y, x + 3, y), fill="#785d40")
                    d.line((x, y + 1, x + 3, y + 1), fill="#ded9bd")
                    d.point((x + 3, y), fill="#b3a58a")
        else:
            patch(image, "smooth_basalt", (1, 1, 15, 15))
            for x, y, item in ((2, 2, "lapis_lazuli"), (9, 2, "amethyst_shard"),
                               (2, 9, "diamond"), (9, 9, "book")):
                patch(image, "calcite", (x, y, x + 5, y + 5))
                item_mark(image, item, x, y, 5)
        save(image, name)
        image, d = stone(name + "_side")
        # Basalt joints echo the geode's outer layer rather than adding decorative brass or wood borders.
        patch(image, "smooth_basalt", (0, 0, 2, 16))
        patch(image, "smooth_basalt", (14, 0, 16, 16))
        if name == "ritual_storage":
            inlay(image, [(7, 6), (8, 6), (6, 7), (7, 7), (8, 7), (9, 7),
                          (6, 8), (7, 8), (8, 8), (9, 8), (7, 9), (8, 9)])
        elif name == "book_storage":
            item_mark(image, "book", 5, 5, 6)
        save(image, name + "_side")
        image, d = stone(name + "_top", "smooth_basalt")
        if name == "ritual_storage":
            patch(image, "calcite", (3, 3, 13, 13))
            patch(image, "amethyst_block", (6, 6, 10, 10))
        save(image, name + "_top")


def items():
    image = vanilla("experience_bottle", "item").copy()
    # Retain vanilla glass/cork shading; purple liquid separates essence from green experience at a glance.
    for y in range(16):
        for x in range(16):
            r, g, b, a = image.getpixel((x, y))
            if a and g > r * 1.15 and g > b * 1.1:
                light = max(r, g, b)
                image.putpixel((x, y), (round(light * 0.78), round(light * 0.55), light, a))
    save(image, "essence_bottle", "item")
    image = vanilla("book", "item").copy()
    d = ImageDraw.Draw(image)
    d.line((8, 3, 8, 7), fill="#9273b9")
    d.point((8, 3), fill="#c6a0eb")
    save(image, "guidebook", "item")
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
    definitions["aetherial_altar"] = [
        box([2, 0, 2], [14, 2, 14], "stone"), box([4, 2, 4], [12, 4, 12], "stone"),
        box([5, 4, 5], [11, 11, 11], "side", full_top=True),
        box([3, 11, 3], [13, 12, 13], "stone"),
        box([0, 12, 0], [16, 16, 16], "side", "top", "stone", full_top=True),
    ]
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
        "aetherial_altar": "smooth_basalt", "unbinding_stone": "smooth_basalt",
        "pedestal": "calcite", "brazier": "smooth_basalt", "warding_obelisk": "smooth_basalt",
    }
    for name in BLOCKS:
        textures = {"side": name, "top": name + "_top", "particle": name}
        if name == "brazier":
            textures.update(top="minecraft:block/calcite", rim="minecraft:block/calcite",
                            coals="minecraft:block/amethyst_block", flame="minecraft:block/fire_0")
        if name in definitions:
            textures["stone"] = "minecraft:block/" + materials[name]
            elements = definitions[name]
        else:
            textures.update(front=name, side=name + "_side", bottom="minecraft:block/smooth_basalt")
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
             "brazier": "BRAZIER", "warding_obelisk": "WARDING_OBELISK"}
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
    sheet = Image.new("RGB", (1000, 810), "#191820")
    d = ImageDraw.Draw(sheet)
    font = ImageFont.load_default(size=16)
    small = ImageFont.load_default(size=13)
    d.text((24, 18), "AETHERIAL / GEODE BLOCK PLACEHOLDERS", font=font, fill="#ddd2e9")
    d.text((24, 45), "Vanilla 16px calcite, smooth basalt, amethyst. Offline preview; client lighting differs.",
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
        d.text((x + 139, y + 224), "16px\nvanilla", font=small, fill="#a49aaa")
    d.text((28, 674), "ITEMS", font=small, fill="#cfbddc")
    for index, name in enumerate(("aetherial_tome", "essence_bottle", "guidebook")):
        x = 34 + index * 310
        with Image.open(ASSETS / "textures/item" / (name + ".png")) as item:
            item = item.resize((80, 80), Image.Resampling.NEAREST)
            sheet.paste(item, (x, 703), item)
        d.text((x + 94, 733), name.replace("_", " "), font=font, fill="#ddd2e9")
    sheet.save(ROOT / "docs/placeholder-art-preview.png")


def main():
    altar()
    extraction()
    pedestal()
    brazier()
    ward()
    cabinets()
    items()
    models()
    validate()
    preview()
    print("Generated 8 block models, 16px geode textures, 3 item sprites, and offline preview; asset checks passed.")


if __name__ == "__main__":
    main()
