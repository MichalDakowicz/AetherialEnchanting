"""Render the ordinary-book storage texture and its altar-tab icon as crisp pixel art."""

from pathlib import Path

from PIL import Image, ImageDraw


root = Path(__file__).resolve().parents[1]
textures = root / "src/main/resources/assets/aetherial/textures"


def save_block_texture() -> None:
    target = textures / "block/book_storage.png"
    target.parent.mkdir(parents=True, exist_ok=True)

    im = Image.new("RGBA", (16, 16), "#2a1715")
    d = ImageDraw.Draw(im)

    # A carved cabinet rather than another shelf: heavy frame, two book bays and an arcane lock.
    d.rectangle((0, 0, 15, 1), fill="#160e15")
    d.rectangle((0, 14, 15, 15), fill="#160e15")
    d.rectangle((0, 2, 1, 13), fill="#3d241c")
    d.rectangle((14, 2, 15, 13), fill="#160e15")
    d.line((2, 2, 13, 2), fill="#6a3d28")
    d.line((2, 13, 13, 13), fill="#6a3d28")
    d.rectangle((2, 3, 13, 12), fill="#1b1218")

    # Stored volumes sit behind the central ritual seal.
    d.rectangle((3, 5, 4, 11), fill="#70405f")
    d.rectangle((5, 4, 6, 11), fill="#49366d")
    d.rectangle((10, 4, 11, 11), fill="#49366d")
    d.rectangle((12, 6, 12, 11), fill="#70405f")
    d.point((3, 7), fill="#d2a75e")
    d.point((5, 6), fill="#d2a75e")
    d.point((10, 7), fill="#d2a75e")
    d.point((12, 8), fill="#d2a75e")

    # Violet diamond and open-book mark make the ritual purpose legible at one block away.
    d.polygon(((8, 3), (11, 7), (8, 12), (5, 7)), fill="#332044")
    d.line(((8, 3), (11, 7), (8, 12), (5, 7), (8, 3)), fill="#9567c1")
    d.polygon(((6, 7), (7, 6), (8, 7), (8, 10), (7, 9), (6, 9)), fill="#e4c98c")
    d.polygon(((8, 7), (9, 6), (10, 7), (10, 9), (9, 9), (8, 10)), fill="#f2dda7")
    d.point((8, 5), fill="#d8b2ff")
    im.save(target)


def save_tab_icon() -> None:
    target = textures / "gui/tab_storage.png"
    target.parent.mkdir(parents=True, exist_ok=True)

    im = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(im)

    # Open enchanted book only: the tab button already provides its own frame.
    d.polygon(((1, 5), (4, 3), (7, 4), (8, 6), (8, 13), (5, 10), (1, 11)), fill="#392842")
    d.polygon(((8, 6), (9, 4), (12, 3), (15, 5), (15, 11), (11, 10), (8, 13)), fill="#392842")
    d.polygon(((2, 5), (4, 4), (7, 5), (7, 11), (5, 9), (2, 10)), fill="#d9c28d")
    d.polygon(((9, 5), (12, 4), (14, 5), (14, 10), (11, 9), (9, 11)), fill="#eedba8")
    d.line((8, 6, 8, 13), fill="#9d66c8")
    d.point((5, 6), fill="#8f5fb5")
    d.point((11, 6), fill="#8f5fb5")
    d.point((8, 2), fill="#e1c0ff")
    d.point((6, 3), fill="#b982e8")
    d.point((10, 3), fill="#b982e8")
    im.save(target)


save_block_texture()
save_tab_icon()
