"""Draw original vanilla-style artifact sprites directly at native 16x16 resolution.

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

ROOT = Path(__file__).resolve().parents[1]
ART = ROOT / "docs/enchantment-review/art"
TEXTURES = ROOT / "src/main/resources/assets/aetherial/textures/item"
MINECRAFT = ROOT / "build/moddev/artifacts/minecraft-patched-26.2.0.63.jar"
SIZE = 16

# Use measured vanilla colors rather than a fantasy palette. The original attempts
# used dense highlights and neon cyan; these smaller ramps keep material and shape
# readable beside the actual vanilla items instead of competing with them.
RAMPS = {
    "stone": ("#1b2632", "#32333d", "#4f4b4f", "#696969", "#8f8f8f", "#b3b3b3"),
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


class Sprite:
    def __init__(self) -> None:
        self.image = Image.new("RGBA", (SIZE, SIZE))
        self.draw = ImageDraw.Draw(self.image)

    def poly(self, points, fill, edge=None):
        self.draw.polygon(points, fill=PALETTE[fill], outline=PALETTE[edge] if edge else None)

    def rect(self, box, fill):
        self.draw.rectangle(box, fill=PALETTE[fill])

    def oval(self, box, fill, edge=None):
        self.draw.ellipse(box, fill=PALETTE[fill], outline=PALETTE[edge] if edge else None)

    def line(self, points, fill, width=1):
        self.draw.line(points, fill=PALETTE[fill], width=width)

    def dots(self, points, fill):
        for point in points:
            self.draw.point(point, fill=PALETTE[fill])

    def cut(self, box):
        self.draw.rectangle(box, fill=(0, 0, 0, 0))


def skybound_heart():
    # Candidate A was approved exactly; the small pixel map is the source of
    # truth rather than a resized image or an approximate polygon redraw.
    left = ("........", "....ooo.", "...olhho", "..olhsso",
            "..ohso..", ".olhso..", ".olhso..", "olhmso..",
            "olhmso..", "oshomso.", "oohlho..", ".oshlmo.",
            ".ooohlmo", "...oshlm", "....oosh", "......oo")
    colors = dict(zip("osmlhD MALHPW".replace(" ", ""),
                      ("stone1", "wind0", "wind1", "wind2", "wind3", "amethyst0",
                       "amethyst1", "amethyst2", "amethyst3", "amethyst4", "amethyst5", "amethyst6")))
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
    s = Sprite()
    s.rect((3, 1, 12, 3), "stone1")
    s.rect((4, 1, 11, 1), "stone4")
    s.rect((3, 12, 12, 14), "stone1")
    s.rect((4, 12, 11, 12), "stone3")
    s.rect((3, 4, 3, 11), "stone2")
    s.rect((12, 4, 12, 11), "stone1")
    s.poly(((5, 4), (10, 4), (10, 6), (8, 8), (10, 10), (10, 11),
            (5, 11), (5, 10), (7, 8), (5, 6)), "sea1")
    s.poly(((6, 4), (9, 4), (9, 6), (8, 7), (7, 7), (6, 6)), "sea3")
    s.line(((6, 5), (7, 5)), "wind2")
    s.line(((6, 6), (7, 7), (8, 8)), "amethyst3")
    s.rect((6, 10, 9, 11), "amethyst2")
    s.line(((7, 9), (8, 9)), "amethyst3")
    return s.image


def hunters_prism():
    s = Sprite()
    s.poly(((7, 1), (11, 5), (13, 8), (9, 13), (7, 14), (3, 10), (2, 7)), "amethyst0")
    s.poly(((7, 2), (11, 6), (10, 10), (7, 12), (4, 9), (3, 7)), "amethyst2")
    s.line(((6, 3), (4, 5), (3, 7)), "amethyst4")
    s.poly(((5, 6), (9, 5), (11, 7), (10, 10), (6, 11), (4, 8)), "amethyst0")
    s.poly(((6, 6), (9, 6), (10, 8), (9, 10), (6, 10), (5, 8)), "green1")
    s.rect((6, 7, 8, 9), "green2")
    s.rect((8, 7, 8, 9), "green0")
    s.dots(((6, 7),), "green3")
    return s.image


def soul_anchor():
    s = Sprite()
    s.oval((5, 1, 10, 5), "gold0")
    s.oval((6, 2, 9, 4), "gold2")
    s.cut((7, 3, 8, 3))
    s.rect((7, 5, 8, 12), "gold1")
    s.rect((6, 6, 9, 7), "gold2")
    s.line(((2, 9), (3, 11), (5, 13), (10, 13), (12, 11), (13, 9)), "gold0", 2)
    s.line(((3, 9), (4, 11), (6, 12), (9, 12), (11, 11), (12, 9)), "gold2")
    s.rect((2, 8, 3, 10), "gold1")
    s.rect((12, 8, 13, 10), "gold1")
    s.rect((7, 8, 8, 10), "echo2")
    s.dots(((7, 8),), "sea5")
    return s.image


def rebound_core():
    s = Sprite()
    # Open negative space and a curled tail echo Wind Charge's sparse silhouette;
    # a solid glowing orb would be indistinguishable from the vessel's sea heart.
    s.poly(((6, 2), (10, 2), (12, 4), (12, 6), (10, 7), (11, 8),
            (13, 8), (13, 11), (10, 13), (5, 13), (2, 10), (2, 6)), "wind0")
    s.line(((6, 3), (10, 3), (11, 4), (9, 5), (6, 5), (4, 7),
            (4, 10), (6, 12), (10, 12), (12, 10)), "wind2", 2)
    s.line(((6, 3), (9, 3)), "wind3")
    s.poly(((7, 6), (9, 6), (10, 8), (9, 10), (7, 10), (6, 8)), "sea1")
    s.rect((7, 7, 8, 8), "sea3")
    s.cut((11, 5, 12, 6))
    return s.image


def essence_vessel():
    s = Sprite()
    s.rect((6, 1, 9, 2), "amethyst0")
    s.rect((6, 1, 8, 1), "amethyst2")
    s.rect((6, 3, 9, 4), "wind0")
    s.poly(((4, 5), (11, 5), (13, 8), (12, 12), (10, 14), (5, 14),
            (3, 12), (2, 8)), "sea0")
    s.poly(((4, 6), (11, 6), (12, 8), (11, 12), (9, 13), (5, 13), (3, 10)), "sea2")
    s.line(((4, 7), (3, 9), (4, 11)), "wind2")
    s.rect((5, 5, 10, 5), "amethyst1")
    s.rect((5, 13, 10, 13), "amethyst1")
    s.poly(((6, 8), (7, 7), (8, 8), (9, 7), (10, 8), (9, 10), (8, 11), (6, 10)), "sea4")
    s.line(((6, 8), (7, 8)), "sea5")
    return s.image


def nullstone():
    s = Sprite()
    s.poly(((7, 1), (11, 3), (12, 7), (13, 10), (9, 14), (3, 12), (2, 8), (4, 4)), "stone0")
    s.poly(((7, 2), (10, 4), (10, 8), (11, 10), (8, 12), (4, 11), (3, 8), (5, 4)), "stone2")
    s.poly(((7, 2), (6, 5), (4, 8), (4, 10), (3, 8), (5, 4)), "stone3")
    s.line(((8, 5), (7, 7), (6, 9)), "echo1", 2)
    s.rect((8, 10, 9, 11), "echo1")
    s.dots(((7, 6), (8, 10)), "echo2")
    return s.image


def deepcore_geode():
    s = Sprite()
    s.poly(((4, 3), (8, 2), (9, 4), (12, 3), (14, 7), (13, 11),
            (10, 14), (5, 13), (2, 10), (1, 6), (3, 7)), "stone0")
    s.poly(((4, 4), (7, 3), (9, 5), (12, 4), (13, 7), (12, 10),
            (9, 12), (5, 11), (3, 9), (2, 7)), "stone3")
    s.poly(((5, 5), (8, 4), (10, 6), (11, 5), (12, 8), (10, 11), (6, 10), (4, 8)), "sea1")
    s.rect((5, 7, 6, 9), "sea3")
    s.rect((8, 5, 9, 9), "sea4")
    s.rect((10, 8, 11, 10), "sea3")
    s.rect((8, 5, 9, 5), "sea5")
    s.rect((5, 7, 6, 7), "sea4")
    s.dots(((3, 5), (4, 10), (10, 12)), "stone4")
    return s.image


def verdant_spindle():
    s = Sprite()
    s.poly(((11, 2), (13, 2), (13, 4), (5, 12), (2, 14), (2, 12)), "gold0")
    s.line(((12, 3), (4, 11)), "gold2", 2)
    s.line(((11, 3), (5, 9)), "gold3")
    s.rect((7, 6, 10, 8), "amber0")
    s.rect((7, 6, 9, 7), "amber2")
    s.rect((4, 9, 7, 11), "amber0")
    s.rect((5, 9, 6, 10), "amber1")
    s.line(((4, 11), (4, 8), (8, 8), (8, 4), (10, 4)), "green0")
    s.rect((2, 7, 4, 8), "green1")
    s.rect((9, 5, 11, 6), "green1")
    s.dots(((3, 7), (10, 5)), "green2")
    return s.image


def crimson_chalice():
    s = Sprite()
    s.poly(((3, 3), (12, 3), (11, 8), (9, 10), (6, 10), (4, 8)), "gold0")
    s.poly(((4, 4), (11, 4), (10, 8), (8, 9), (6, 8)), "gold1")
    s.rect((4, 3, 11, 4), "gold2")
    s.rect((5, 4, 10, 5), "red1")
    s.rect((5, 4, 7, 4), "red2")
    s.rect((7, 10, 8, 12), "gold1")
    s.rect((4, 13, 11, 14), "gold0")
    s.rect((5, 13, 10, 13), "gold2")
    s.line(((5, 6), (5, 7)), "gold3")
    return s.image


def forked_stormstone():
    s = Sprite()
    s.poly(((3, 2), (5, 3), (6, 7), (8, 10), (10, 7), (11, 3),
            (13, 4), (12, 9), (10, 11), (9, 14), (7, 14), (5, 10), (3, 7)), "stone0")
    s.line(((4, 3), (5, 7), (8, 11), (8, 13)), "stone3", 2)
    s.line(((12, 4), (11, 8), (9, 11)), "stone2", 2)
    s.line(((4, 4), (5, 7), (8, 11)), "wind1")
    s.line(((12, 5), (11, 8), (9, 10)), "wind0")
    s.dots(((4, 4), (5, 5)), "wind2")
    return s.image


def usurpers_coin():
    s = Sprite()
    s.oval((2, 3, 13, 12), "gold0")
    s.oval((3, 3, 12, 11), "gold2")
    s.oval((4, 4, 11, 10), "gold1")
    s.poly(((8, 4), (11, 5), (11, 9), (8, 10), (8, 8), (7, 7)), "stone2")
    s.line(((9, 5), (10, 6), (9, 7), (9, 9)), "stone4")
    s.rect((5, 5, 6, 7), "gold3")
    s.rect((6, 7, 7, 8), "gold2")
    s.line(((4, 4), (6, 3)), "gold3")
    return s.image


def stormglass():
    s = Sprite()
    s.oval((3, 2, 12, 12), "sea0")
    s.oval((4, 3, 11, 11), "sea2")
    s.line(((5, 3), (4, 5)), "sea4", 2)
    s.line(((5, 10), (10, 5)), "wind0", 2)
    s.poly(((6, 8), (6, 6), (9, 4), (10, 4), (10, 7), (7, 10), (5, 10)), "wind2")
    s.line(((5, 11), (10, 5)), "wind0")
    s.dots(((6, 6), (9, 4)), "wind3")
    return s.image


def rift_pearl():
    s = Sprite()
    s.oval((2, 2, 13, 13), "amethyst0")
    s.oval((3, 3, 12, 12), "amethyst1")
    s.oval((4, 3, 10, 10), "amethyst2")
    s.rect((4, 4, 5, 5), "amethyst4")
    s.line(((10, 3), (9, 5), (10, 7), (8, 9), (9, 11)), "echo0", 2)
    s.rect((8, 7, 9, 7), "sea4")
    return s.image


def echo_bell():
    s = Sprite()
    s.oval((6, 1, 9, 5), "gold0")
    s.oval((7, 2, 8, 4), "gold2")
    s.cut((7, 3, 8, 3))
    s.poly(((6, 5), (9, 5), (10, 7), (11, 9), (13, 11),
            (12, 12), (3, 12), (2, 11), (4, 9), (5, 7)), "gold0")
    s.poly(((6, 6), (9, 6), (10, 9), (11, 10), (4, 10), (5, 8)), "gold1")
    s.line(((6, 6), (5, 8)), "gold3")
    s.rect((3, 11, 12, 11), "gold2")
    s.rect((7, 12, 8, 14), "amethyst0")
    s.rect((7, 12, 8, 13), "amethyst2")
    return s.image


def horizon_dial():
    s = Sprite()
    s.rect((6, 1, 9, 3), "gold0")
    s.rect((7, 2, 8, 2), "gold2")
    s.oval((2, 3, 13, 14), "gold0")
    s.oval((3, 3, 12, 13), "gold2")
    s.oval((4, 4, 11, 12), "sea1")
    s.rect((5, 6, 5, 9), "sea2")
    s.rect((6, 5, 9, 5), "sea2")
    s.line(((5, 11), (10, 6)), "wind1", 2)
    s.line(((8, 8), (10, 6)), "wind3")
    s.rect((7, 8, 8, 9), "gold1")
    return s.image


def clockwork_scarab():
    s = Sprite()
    for y in (5, 8, 11):
        s.line(((2, y - 1), (3, y), (5, y)), "copper0", 2)
        s.line(((13, y - 1), (12, y), (10, y)), "copper0", 2)
        s.dots(((2, y - 1), (13, y - 1)), "copper2")
    s.line(((5, 3), (4, 1)), "copper0")
    s.line(((10, 3), (11, 1)), "copper0")
    s.poly(((6, 2), (9, 2), (11, 5), (11, 11), (9, 14),
            (6, 14), (4, 11), (4, 5)), "copper0")
    s.poly(((5, 5), (7, 4), (7, 12), (6, 12), (5, 10)), "copper2")
    s.poly(((8, 4), (10, 5), (10, 10), (9, 12), (8, 12)), "copper1")
    s.rect((6, 3, 9, 4), "copper1")
    s.rect((7, 5, 8, 7), "red1")
    s.rect((7, 5, 8, 5), "red2")
    s.rect((5, 6, 5, 8), "copper3")
    return s.image


def emberheart():
    s = Sprite()
    s.poly(((5, 2), (9, 2), (10, 4), (13, 5), (12, 9),
            (11, 13), (7, 14), (3, 12), (2, 7), (4, 5)), "stone0")
    s.poly(((5, 3), (8, 3), (9, 5), (11, 5), (11, 9), (9, 12),
            (6, 12), (4, 10), (3, 7), (5, 6)), "stone2")
    s.oval((5, 5, 10, 10), "fire0")
    s.oval((5, 5, 9, 9), "fire1")
    s.rect((6, 6, 8, 8), "fire2")
    s.rect((6, 6, 7, 6), "fire3")
    s.line(((5, 3), (6, 5)), "fire0")
    s.line(((10, 9), (11, 11)), "fire0")
    return s.image


def abyssal_iris():
    s = Sprite()
    s.poly(((2, 7), (4, 4), (7, 3), (11, 4), (14, 7), (12, 10),
            (8, 12), (4, 10)), "prismarine0")
    s.poly(((3, 7), (5, 5), (8, 4), (11, 5), (13, 7), (11, 9),
            (8, 11), (5, 9)), "prismarine2")
    s.line(((5, 5), (7, 4)), "prismarine3")
    s.oval((5, 5, 10, 10), "sea1")
    s.oval((6, 5, 10, 9), "sea4")
    s.rect((8, 6, 8, 9), "sea0")
    s.dots(((6, 6),), "wind2")
    return s.image


def furnace_ember():
    s = Sprite()
    s.poly(((10, 1), (12, 4), (11, 8), (8, 12), (5, 14),
            (2, 12), (3, 9), (6, 6), (7, 3), (8, 5)), "stone0")
    s.poly(((10, 2), (11, 4), (10, 8), (7, 11), (4, 13),
            (3, 11), (5, 8), (8, 6), (8, 4)), "fire0")
    s.poly(((10, 3), (10, 7), (7, 10), (5, 11), (6, 8), (9, 6)), "fire1")
    s.line(((9, 5), (8, 7), (6, 9)), "fire2", 2)
    s.dots(((9, 5), (8, 6)), "fire3")
    s.rect((3, 12, 5, 13), "stone2")
    return s.image


def seekers_eye():
    s = Sprite()
    s.poly(((5, 3), (10, 3), (12, 5), (12, 10), (10, 12),
            (5, 12), (3, 10), (3, 5)), "amethyst0")
    s.rect((5, 4, 10, 5), "amethyst2")
    s.rect((4, 6, 5, 9), "amethyst1")
    s.rect((10, 6, 11, 9), "amethyst1")
    s.rect((5, 10, 10, 11), "amethyst1")
    s.oval((5, 5, 10, 10), "feather1")
    s.oval((6, 6, 9, 9), "green2")
    s.rect((8, 6, 8, 9), "green0")
    s.dots(((6, 6),), "feather2")
    return s.image


def heartwood_resin():
    s = Sprite()
    s.poly(((5, 3), (9, 2), (12, 4), (13, 7), (12, 11),
            (9, 13), (5, 12), (2, 9), (2, 6), (4, 5)), "bark1")
    s.poly(((5, 4), (9, 3), (11, 5), (12, 7), (11, 10),
            (8, 12), (5, 11), (3, 9), (3, 6)), "amber0")
    s.oval((4, 4, 10, 10), "amber1")
    s.line(((5, 5), (7, 4), (9, 4)), "amber3", 2)
    s.rect((4, 7, 5, 8), "amber2")
    s.rect((7, 12, 9, 13), "bark2")
    return s.image


def storm_plume():
    s = Sprite()
    s.poly(((10, 1), (13, 2), (13, 5), (11, 7), (12, 8),
            (9, 11), (5, 12), (3, 14), (2, 13), (4, 10),
            (4, 7), (7, 4)), "membrane0")
    s.poly(((10, 2), (12, 3), (12, 5), (9, 7), (10, 8), (8, 10),
            (5, 11), (5, 7), (8, 4)), "membrane2")
    s.poly(((9, 3), (11, 3), (10, 5), (7, 8), (6, 8), (7, 5)), "membrane3")
    s.line(((3, 13), (11, 3)), "membrane1")
    s.dots(((5, 10), (8, 7)), "wind0")
    return s.image


def rune_base():
    s = Sprite()
    front = ((5, 1), (10, 1), (14, 6), (10, 12), (5, 12), (2, 6))
    # The slab's visible thickness belongs behind the face. The inner upper wall
    # is darker while its lower lip catches light, so the center reads inward.
    s.poly(tuple((x - 1, y + 2) for x, y in front), "stone0")
    s.poly(((1, 8), (4, 14), (9, 14), (10, 12), (5, 12), (2, 6)), "stone1")
    s.poly(front, "stone3", "stone1")
    s.line(((5, 2), (10, 2), (13, 6)), "stone4")
    s.line(((5, 2), (3, 5)), "stone5")
    s.line(((3, 7), (5, 11), (10, 11)), "stone2")
    well = ((5, 4), (10, 4), (12, 7), (10, 10), (5, 10), (3, 7))
    s.poly(well, "stone2")
    s.line(((4, 7), (5, 4), (10, 4), (11, 6)), "stone0")
    s.line(((4, 8), (5, 10), (10, 10), (11, 8)), "stone4")
    return s.image


@dataclass(frozen=True)
class Asset:
    id: str
    name: str
    filename: str
    renderer: object
    design: str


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
    Asset("M01", "Seeker's Eye", "seekers_eye", seekers_eye, "Loose eye in a compact Shulker-colored casing"),
    Asset("M02", "Heartwood Resin", "heartwood_resin", heartwood_resin, "Amber sap lump with a little bark"),
    Asset("M03", "Storm Plume", "storm_plume", storm_plume, "Membrane-colored feather with a cool shaft"),
    Asset("R00", "Rune Base", "rune_base", rune_base, "Thick hexagonal stone, raised bevel, recessed blank well"),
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


def sheet(entries, images, path, title, columns=5):
    cell_w, cell_h, top = 252, 236, 78
    rows = (len(entries) + columns - 1) // columns
    image = Image.new("RGBA", (columns * cell_w, top + rows * cell_h), "#191b23")
    d = ImageDraw.Draw(image)
    d.text((20, 13), title, font=font(22), fill="#eee9fa")
    d.text((20, 46), "Code drawn / native 16 x 16 / nearest-neighbor zoom / tiny copy is actual size",
           font=font(14), fill="#aeb5cb")
    for index, asset in enumerate(entries):
        x, y = index % columns * cell_w, top + index // columns * cell_h
        d.text((x + 16, y + 5), asset.id, font=font(12), fill="#a99bbe")
        d.text((x + 16, y + 24), asset.name, font=font(16), fill="#eee9fa")
        checkerboard(image, (x + 46, y + 54, x + 206, y + 214))
        image.alpha_composite(images[asset.id].resize((160, 160), Image.Resampling.NEAREST), (x + 46, y + 54))
        image.alpha_composite(images[asset.id], (x + 216, y + 190))
    image.save(path)


def rune_preview(base):
    image = Image.new("RGBA", (1000, 450), "#191b23")
    d = ImageDraw.Draw(image)
    d.text((20, 16), "RUNE BASE / raised stone rim, recessed center", font=font(22), fill="#eee9fa")
    example = base.copy()
    # Preview-only glyph demonstrates placement, without assigning a new carrier.
    glyph = ImageDraw.Draw(example)
    glyph.rectangle((7, 5, 8, 8), fill=PALETTE["sea4"])
    glyph.rectangle((6, 6, 9, 7), fill=PALETTE["sea4"])
    ART.joinpath("rune-glyph-example.png").write_bytes(png_bytes(example))
    for x, sprite, label in ((32, base, "Blank reusable base"), (348, example, "Example glyph placement")):
        checkerboard(image, (x, 76, x + 288, 364), 18)
        image.alpha_composite(sprite.resize((288, 288), Image.Resampling.NEAREST), (x, 76))
        d.text((x, 378), label, font=font(17), fill="#eee9fa")
        image.alpha_composite(sprite, (x + 252, 380))
    d.text((690, 100), "Hexagonal slab", font=font(18), fill="#eee9fa")
    d.text((690, 146), "Raised outer bevel", font=font(16), fill="#b5bed1")
    d.text((690, 180), "Dark upper inner wall", font=font(16), fill="#b5bed1")
    d.text((690, 214), "Light lower inner lip", font=font(16), fill="#b5bed1")
    d.text((690, 248), "Blank stone center", font=font(16), fill="#b5bed1")
    d.text((20, 423), "Opaque stone, transparent canvas. Glyph shown only as a layout example.",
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
    image = Image.new("RGBA", (1104, 82 + 176 * 4), "#191b23")
    draw = ImageDraw.Draw(image)
    draw.text((20, 15), "VANILLA STUDY / pinned Minecraft 26.2 textures", font=font(22), fill="#eee9fa")
    draw.text((20, 47), "Material colors and shape scale; artifact silhouettes are original drawings.",
              font=font(14), fill="#aeb5cb")
    for index, (name, sprite) in enumerate(tiles):
        x, y = index % 6 * 184, 82 + index // 6 * 176
        checkerboard(image, (x + 44, y + 10, x + 140, y + 106))
        image.alpha_composite(sprite.resize((96, 96), Image.Resampling.NEAREST), (x + 44, y + 10))
        image.alpha_composite(sprite, (x + 155, y + 85))
        draw.text((x + 9, y + 117), name.replace("_", " "), font=font(13), fill="#eee9fa")
        draw.text((x + 9, y + 141), f"{statistics[index]['colors']} colors", font=font(12), fill="#aeb5cb")
    image.save(ART / "vanilla-study.png")
    return {"jar": str(MINECRAFT.relative_to(ROOT)), "available": True, "items": statistics,
            "palettes": RAMPS}


def validate(asset, image):
    assert image.size == (16, 16) and image.mode == "RGBA", asset.filename
    pixels = list(image.getdata())
    assert {pixel[3] for pixel in pixels} == {0, 255}, asset.filename
    colors = {pixel[:3] for pixel in pixels if pixel[3]}
    assert len(colors) <= 16, (asset.filename, len(colors))
    assert not any(image.getpixel(point)[3] for point in ((0, 0), (15, 0), (0, 15), (15, 15))), asset.filename
    assert all(pixel in PALETTE.values() or pixel == (0, 0, 0, 0) for pixel in pixels), asset.filename
    return {"id": asset.id, "name": asset.name, "size": [16, 16], "mode": image.mode,
            "opaque_colors": len(colors), "opaque_pixels": sum(pixel[3] == 255 for pixel in pixels),
            "alpha_values": [0, 255], "sha256": hashlib.sha256(png_bytes(image)).hexdigest()}


def main():
    ART.mkdir(parents=True, exist_ok=True)
    TEXTURES.mkdir(parents=True, exist_ok=True)
    images, reports, records = {}, [], []
    for asset in ASSETS:
        sprite = asset.renderer()
        reports.append(validate(asset, sprite))
        images[asset.id] = sprite
        texture = TEXTURES / (asset.filename + ".png")
        texture.write_bytes(png_bytes(sprite))
        records.append({"id": asset.id, "name": asset.name, "item_id": "aetherial:" + asset.filename,
                        "renderer": asset.renderer.__name__, "design": asset.design,
                        "texture": texture.relative_to(ROOT).as_posix()})
    assert len({record["sha256"] for record in reports}) == len(reports), "Duplicate sprites"
    assert reports[0]["sha256"] == "bfee0db75368734a29d5316de2218eb1cfcdeef5254f29fa9d76ba42fd517d32", "Approved Heart changed"
    base = images["R00"]
    # A clear central glyph area is needed without painting over the recessed wall.
    assert all(base.getpixel((x, y)) == PALETTE["stone2"] for x in range(6, 10) for y in range(5, 9))
    sheet([asset for asset in ASSETS if asset.id.startswith("A")], images,
          ART / "artifacts-preview.png", "ARTIFACTS / original vanilla-style sprites")
    sheet([asset for asset in ASSETS if asset.id.startswith("M")], images,
          ART / "ingredients-preview.png", "SPECIAL INGREDIENTS", 3)
    rune_preview(base)
    sheet([ASSETS[0]], images, ART / "style-study/skybound-heart-reference.png", "APPROVED / Skybound Heart A", 1)
    study = study_vanilla()
    manifest = {"version": 2, "generator": "tools/generate_artifact_sprites.py", "date": "2026-10-01",
                "size": 16, "generation": "deterministic integer-coordinate drawing",
                "palette_reference": "pinned Minecraft 26.2 item and material textures",
                "assets": records}
    for name, data in (("manifest.json", manifest), ("validation.json", reports), ("vanilla-study.json", study)):
        (ART / name).write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")
    print(json.dumps({"sprites": len(reports), "artifacts": 20, "ingredients": 3, "rune_bases": 1,
                      "colors": {report["id"]: report["opaque_colors"] for report in reports},
                      "native_size": 16, "generator": manifest["generator"]}, indent=2))


if __name__ == "__main__":
    main()
