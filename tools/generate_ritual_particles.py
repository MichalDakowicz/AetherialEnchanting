"""Native 16px ritual particles, with hard edges and a compact neutral palette for tinting."""
from pathlib import Path
import json
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/aetherial"
TEXTURES = ASSETS / "textures/particle"
TEXTURES.mkdir(parents=True, exist_ok=True)
WHITE = (255, 255, 255, 255)
DIM = (194, 217, 235, 100)

spark = Image.new("RGBA", (16, 16))
d = ImageDraw.Draw(spark)
d.rectangle((6, 4, 9, 11), fill=DIM)
d.rectangle((4, 6, 11, 9), fill=DIM)
d.rectangle((7, 4, 8, 11), fill=WHITE)
d.rectangle((4, 7, 11, 8), fill=WHITE)
d.rectangle((6, 6, 9, 9), fill=WHITE)
spark.save(TEXTURES / "ritual_spark.png")
glyphs = [
    [(4, 4, 4, 11), (4, 4, 10, 4), (4, 8, 8, 8), (8, 8, 8, 12)],
    [(4, 4, 10, 4), (7, 4, 7, 12), (4, 8, 10, 8)],
    [(4, 4, 4, 11), (4, 11, 10, 11), (10, 4, 10, 11), (4, 7, 10, 7)],
    [(4, 4, 10, 10), (4, 10, 10, 4), (7, 3, 7, 12)],
]
for i, strokes in enumerate(glyphs):
    glyph = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(glyph)
    for stroke in strokes:
        draw.line(stroke, fill=WHITE, width=1)
    glyph.save(TEXTURES / f"ritual_glyph_{i}.png")
particle_dir = ASSETS / "particles"
particle_dir.mkdir(parents=True, exist_ok=True)
for name, sprites in (("ritual_spark", ["ritual_spark"]), ("ritual_glyph", [f"ritual_glyph_{i}" for i in range(4)])):
    (particle_dir / f"{name}.json").write_text(json.dumps({"textures": [f"aetherial:{s}" for s in sprites]}, indent=2) + "\n")
preview = Image.new("RGB", (320, 64), "#111923")
for i, path in enumerate(sorted(TEXTURES.glob("ritual_*.png"))):
    image = Image.open(path).convert("RGBA")
    assert image.size == (16, 16)
    image = image.resize((64, 64), Image.Resampling.NEAREST)
    preview.paste(image, (i * 64, 0), image)
preview.save(ROOT / "docs/ritual-design/art/custom-particle-sprites.png")
print("Generated two particle families: one spark + four glyph sprites, all native 16x16")
