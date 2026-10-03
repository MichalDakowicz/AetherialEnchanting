"""Compare Phantom Mantle inventory layers using the pinned vanilla 16x16 sprites.

This is a flat pixel composition, not a captured Minecraft render. No shipped texture is modified.
Run from any directory: python tools/preview_mantle_icon.py
"""

from io import BytesIO
from pathlib import Path
import re
import zipfile

from PIL import Image, ImageDraw


ROOT = Path(__file__).resolve().parents[1]
JAR = ROOT / "build/moddev/artifacts/minecraft-patched-26.2.0.63.jar"
OUTPUT = ROOT / "docs/enchantment-review/art/phantom-mantle-icon.png"
SCALE = 10


def aligned(wings, offset):
    assert wings.size == (16, 16)
    first_row = wings.getbbox()[1]
    cropped = wings.copy()
    for x in range(16):
        cropped.putpixel((x, first_row), (0, 0, 0, 0))
    shifted = Image.new("RGBA", wings.size)
    shifted.paste(cropped, (0, offset))
    for y in range(16):
        for x in range(16):
            expected = wings.getpixel((x, y - offset)) if y >= offset and y - offset > first_row else (0, 0, 0, 0)
            assert shifted.getpixel((x, y)) == expected
    return shifted


def main():
    source = (ROOT / "src/main/java/aetherial/client/PhantomMantleIcon.java").read_text(encoding="utf-8")
    fraction = re.search(r"float PIXEL = ([0-9.]+)F / ([0-9.]+)F;", source)
    assert fraction, "Missing runtime pixel constant"
    offset = int(float(fraction[1]) / float(fraction[2]) * 16)
    assert offset == 1, "Preview expects the requested one-pixel shift"
    with zipfile.ZipFile(JAR) as jar:
        def texture(name):
            return Image.open(BytesIO(jar.read(f"assets/minecraft/textures/item/{name}.png"))).convert("RGBA")

        wings = texture("elytra")
        broken = texture("elytra_broken")
        assert wings.getbbox()[1] == broken.getbbox()[1] == 2
        rows = [("Wings", None, wings), ("Broken wings", None, broken)]
        for armor in ["chainmail", "iron", "diamond", "netherite"]:
            rows.append((armor.title(), texture(f"{armor}_chestplate"), wings))
        rows.append(("Netherite / broken", texture("netherite_chestplate"), broken))

    row_height = 16 * SCALE + 24
    canvas = Image.new("RGB", (520, 56 + len(rows) * row_height), (26, 30, 36))
    draw = ImageDraw.Draw(canvas)
    draw.text((12, 10), "Phantom Mantle - native 16px composition, enlarged 10x", fill="white")
    draw.text((180, 32), "Before", fill="white")
    draw.text((360, 32), "After", fill="white")
    for row, (label, chestplate, underlay) in enumerate(rows):
        y = 56 + row * row_height
        draw.text((12, y + 76), label, fill=(214, 219, 225))
        for x, art in [(180, underlay), (360, aligned(underlay, offset))]:
            icon = art.copy()
            if chestplate is not None:
                icon.alpha_composite(chestplate)
            backdrop = Image.new("RGBA", (16, 16), (54, 60, 69, 255))
            backdrop.alpha_composite(icon)
            canvas.paste(backdrop.resize((16 * SCALE, 16 * SCALE), Image.Resampling.NEAREST), (x, y))
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    canvas.save(OUTPUT)
    print(f"Verified healthy/broken native sprites; removed row 2, shifted remaining wings {offset}px down")
    print(OUTPUT)


if __name__ == "__main__":
    main()
