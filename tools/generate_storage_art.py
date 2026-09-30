"""Render the ordinary-book storage texture and its altar-tab icon as crisp pixel art."""

from pathlib import Path

from PIL import Image, ImageDraw


root = Path(__file__).resolve().parents[1]
textures = root / "src/main/resources/assets/aetherial/textures"


def save_block_texture() -> None:
    # Keep one source of block art: the previous local drawing silently restored the old 16px cabinet.
    from generate_block_art import cabinets

    cabinets()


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
