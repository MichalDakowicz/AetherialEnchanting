"""Render the Inscription tome as a small pixel-art inventory icon."""

from pathlib import Path
from PIL import Image, ImageDraw

root = Path(__file__).resolve().parents[1]
target = root / "src/main/resources/assets/aetherial/textures/item/aetherial_tome.png"
target.parent.mkdir(parents=True, exist_ok=True)

im = Image.new("RGBA", (16, 16))
d = ImageDraw.Draw(im)

# Leather cover, bronze rim, pale pages and an illuminated central sigil.
d.polygon([(2, 3), (4, 1), (13, 2), (14, 4), (13, 14), (4, 14), (2, 12)], fill="#241b32")
d.line([(3, 3), (4, 2), (12, 3), (13, 4), (12, 13), (4, 13), (3, 12), (3, 3)], fill="#c69b62")
d.rectangle((4, 4, 11, 11), fill="#45305e")
d.line([(5, 12), (12, 12)], fill="#e9ddc6")
d.line([(4, 13), (12, 13)], fill="#a89378")
d.line([(6, 2), (6, 12)], fill="#7b537f")
d.polygon([(9, 5), (11, 8), (9, 11), (7, 8)], fill="#d6b5ff")
d.point((9, 8), fill="#ffffff")
d.point((12, 5), fill="#ffdfa1")
im.save(target)
