"""Draw the altar's exact 280x229 pixel frame and a labelled layout preview.

The frame is intentionally quiet behind text: the motion and colour belong to the
selection, offerings, and commit, while the stone and metal keep them legible.
"""

from pathlib import Path
from random import Random

from PIL import Image, ImageDraw, ImageFont


ROOT = Path(__file__).resolve().parents[1]
TEXTURE = ROOT / "src/main/resources/assets/aetherial/textures/gui/altar_panel.png"
PREVIEW = ROOT / "docs/altar-inscription-preview.png"
SIZE = (280, 229)

stone = (17, 15, 31)
stone_light = (30, 25, 49)
recess = (12, 11, 25)
violet = (166, 111, 236)
gold = (181, 147, 92)
dim_gold = (98, 79, 64)


def line(draw, points, color, width=1):
    draw.line(points, fill=color, width=width)


def diamond(draw, x, y, r, color):
    draw.polygon([(x, y-r), (x+r, y), (x, y+r), (x-r, y)], outline=color)


def build():
    image = Image.new("RGBA", SIZE, stone + (255,))
    pixels = image.load()
    rng = Random(65022)
    for y in range(2, 219):
        for x in range(2, 278):
            grain = rng.choice((-2, -1, 0, 0, 0, 1, 2))
            pixels[x, y] = tuple(max(0, channel + grain) for channel in stone) + (255,)

    d = ImageDraw.Draw(image)
    d.rectangle((0, 0, 279, 220), outline=(7, 6, 17), width=1)
    d.rectangle((1, 1, 278, 219), outline=dim_gold, width=1)
    d.rectangle((3, 3, 276, 217), outline=(60, 48, 74), width=1)
    d.rectangle((5, 5, 274, 215), outline=(36, 31, 58), width=1)

    # Corners are carved in pairs, giving the frame a crafted, asymmetrical light.
    for x, sx in ((9, 1), (270, -1)):
        for y, sy in ((9, 1), (211, -1)):
            line(d, [(x, y + sy*11), (x, y), (x + sx*11, y)], gold)
            line(d, [(x + sx*3, y + sy*9), (x + sx*3, y + sy*3),
                     (x + sx*9, y + sy*3)], (85, 60, 102))
            diamond(d, x + sx*2, y + sy*2, 2, violet)

    # Header and restrained sigil under the title.
    d.rectangle((7, 6, 272, 38), fill=(22, 18, 39))
    line(d, [(8, 18), (271, 18)], dim_gold)
    line(d, [(8, 38), (271, 38)], (91, 64, 124))
    line(d, [(8, 39), (271, 39)], (38, 29, 64))
    diamond(d, 140, 18, 3, gold)
    for x in (127, 153):
        line(d, [(x-9, 18), (x+9, 18)], dim_gold)

    # Content and inventory recesses. A thin lighter edge mimics etched stone.
    d.rectangle((7, 41, 272, 134), fill=recess)
    d.rectangle((7, 41, 272, 134), outline=(65, 48, 86))
    line(d, [(9, 43), (270, 43)], (34, 28, 57))
    d.rectangle((7, 138, 272, 224), fill=(12, 11, 24))
    d.rectangle((7, 138, 272, 224), outline=(68, 52, 83))

    # One larger rune marks the divide; the old dotted track and side lozenges crowded the working space.
    diamond(d, 141, 137, 4, violet)

    TEXTURE.parent.mkdir(parents=True, exist_ok=True)
    image.save(TEXTURE)
    return image


def preview(frame):
    image = Image.new("RGBA", (310, 229), (0, 0, 0, 0))
    image.paste(frame, (0, 0))
    d = ImageDraw.Draw(image)
    font = ImageFont.truetype("C:/Windows/Fonts/consola.ttf", 10)
    small = ImageFont.truetype("C:/Windows/Fonts/consola.ttf", 8)
    pale = (226, 216, 242)
    muted = (157, 143, 177)
    d.text((14, 7), "AETHERIAL ALTAR", font=font, fill=pale)
    d.text((14, 25), "INSCRIPTION", font=small, fill=gold)
    for i, mode in enumerate(("inscription", "extraction", "room")):
        y = 20 + i*30
        selected = mode == "inscription"
        d.rectangle((283, y, 309, y+27),
                    fill=(65, 43, 92) if selected else (28, 23, 44),
                    outline=violet if selected else (84, 67, 97))
        if selected:
            d.rectangle((283, y+4, 284, y+23), fill=(255, 212, 148))
        image.alpha_composite(tab_icon(mode), (288, y+6))
    d.ellipse((250, 18, 273, 41), outline=gold)
    d.rectangle((253, 21, 270, 38), fill=(48, 37, 61), outline=violet)
    d.text((258, 24), "S", font=font, fill=pale)

    d.rectangle((12, 47, 164, 59), fill=(23, 20, 39), outline=(99, 79, 125))
    d.text((17, 48), "Search enchantments...", font=small, fill=muted)
    for i, name in enumerate(("Sharpness", "Smite", "Bane of Arthropods", "Power")):
        y = 63 + 12*i
        if i == 0:
            d.rectangle((11, y-1, 167, y+10), fill=(58, 39, 81), outline=(132, 85, 180))
            diamond(d, 17, y+4, 3, violet)
        d.text((24, y), name, font=small, fill=pale if i == 0 else muted)

    line(d, [(175, 46), (175, 112)], (78, 58, 102))
    d.rectangle((181, 45, 267, 59), fill=(44, 34, 62), outline=(128, 97, 155))
    d.text((190, 47), "CRAFT GLYPH", font=small, fill=pale)
    d.text((181, 63), "SHARPNESS", font=small, fill=(255, 217, 157))
    d.text((207, 75), "LEVEL V", font=small, fill=(210, 170, 250))
    for x, y, color, count in ((181, 85, (49, 89, 182), "10/10"),
                               (225, 85, (160, 109, 216), "5/5"),
                               (181, 102, (150, 226, 232), "2/2")):
        d.rectangle((x, y, x+12, y+12), fill=color, outline=(221, 200, 244))
        d.text((x+14, y+6), count, font=small, fill=muted)
    d.text((14, 123), "165 ESSENCE / 220 XP", font=small, fill=pale)
    d.rounded_rectangle((192, 119, 271, 134), radius=2, fill=(75, 45, 112), outline=violet)
    d.text((208, 122), "INSCRIBE", font=small, fill=pale)

    for row in range(4):
        y = 143 + (row if row < 3 else row + 0.3)*18
        for col in range(9):
            x = 59 + col*18
            d.rectangle((x, y, x+16, y+16), fill=(30, 25, 47), outline=(72, 57, 89))
    for row in range(4):
        y = 143 + row*18
        d.rectangle((12, y, 28, y+16), fill=(30, 25, 47), outline=(72, 57, 89))
    d.rectangle((250, 202, 266, 218), fill=(30, 25, 47), outline=(72, 57, 89))

    PREVIEW.parent.mkdir(parents=True, exist_ok=True)
    image.resize((930, 663), Image.Resampling.NEAREST).save(PREVIEW)


def tab_icon(mode):
    icon = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(icon)
    if mode == "room":
        d.ellipse((2, 2, 14, 14), outline=gold)
        diamond(d, 8, 8, 4, violet)
        for x, y in ((8, 0), (8, 15), (0, 8), (15, 8)):
            d.point((x, y), fill=(235, 205, 152))
    elif mode == "extraction":
        d.polygon([(3, 3), (8, 1), (13, 3), (11, 9), (8, 12), (5, 9)],
                  outline=violet)
        d.line([(8, 4), (8, 14)], fill=gold)
        d.line([(5, 11), (8, 14), (11, 11)], fill=gold)
        d.point((8, 6), fill=(246, 231, 255))
    else:
        d.line([(2, 4), (7, 5), (8, 6), (9, 5), (14, 4)], fill=gold)
        d.line([(2, 4), (2, 12), (7, 13), (8, 14), (9, 13), (14, 12), (14, 4)], fill=gold)
        d.line([(8, 6), (8, 13)], fill=(196, 152, 231))
        diamond(d, 8, 3, 2, violet)
        d.point((8, 3), fill=(250, 241, 255))
    path = ROOT / f"src/main/resources/assets/aetherial/textures/gui/tab_{mode}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    icon.save(path)
    return icon


preview(build())
