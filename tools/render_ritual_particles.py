"""Particle motion study from the actual Java plans, not a Minecraft screenshot or performance test."""
import io
import json
from pathlib import Path
import math
import subprocess
import zipfile
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
ART = ROOT / "docs/ritual-design/art"
OUT = ROOT / "build/particle-preview"
OUT.mkdir(parents=True, exist_ok=True)
source = ROOT / "src/main/java/aetherial/ritual"
subprocess.run(["javac", "-d", str(OUT), *[str(source / (n + ".java")) for n in
    ("RitualKind", "RitualScene", "RitualMotif", "RitualChoreography")], str(ROOT / "tools/RitualParticlePreview.java")], check=True)
data = json.loads(subprocess.check_output(["java", "-cp", str(OUT), "RitualParticlePreview"]))
sprites = {}
vanilla = {"FLAME": "flame", "SOUL_FIRE": "soul_fire_flame", "SOUL": "sculk_soul_0", "SMOKE": "generic_0",
           "ELECTRIC": "glow", "SCULK_POP": "sculk_charge_pop_0", "WAX": "glow", "SCRAPE": "glow", "SNOW": "generic_0", "ENCHANT": "sga_a", "SPORE": "generic_0"}
with zipfile.ZipFile(ROOT / "build/moddev/artifacts/minecraft-patched-26.2.0.63.jar") as jar:
    for brush, filename in vanilla.items():
        path = f"assets/minecraft/textures/particle/{filename}.png"
        if path not in jar.namelist():
            definition = {"SOUL": "sculk_soul", "ELECTRIC": "electric_spark", "SCULK_POP": "sculk_charge_pop", "WAX": "wax_on",
                          "SCRAPE": "scrape", "SNOW": "snowflake", "ENCHANT": "enchant", "SMOKE": "smoke"}.get(brush, filename)
            filename = json.loads(jar.read(f"assets/minecraft/particles/{definition}.json"))["textures"][0].split(":")[-1]
            path = f"assets/minecraft/textures/particle/{filename}.png"
        sprites[brush] = Image.open(io.BytesIO(jar.read(path))).convert("RGBA")
    item = Image.open(io.BytesIO(jar.read("assets/minecraft/textures/item/iron_sword.png"))).convert("RGBA").resize((32, 32), Image.Resampling.NEAREST)
sprites["SPARK"] = Image.open(ROOT / "src/main/resources/assets/aetherial/textures/particle/ritual_spark.png").convert("RGBA")
sprites["GLYPH"] = Image.open(ROOT / "src/main/resources/assets/aetherial/textures/particle/ritual_glyph_0.png").convert("RGBA")
lifetimes = {"SPARK": 9, "GLYPH": 22, "ENCHANT": 28, "FLAME": 22, "SOUL_FIRE": 22,
             "SOUL": 18, "SMOKE": 18, "ELECTRIC": 3, "SCULK_POP": 8, "WAX": 24, "SCRAPE": 24, "SNOW": 24, "SPORE": 24}
sizes = {"SPARK": 16, "GLYPH": 32, "SMOKE": 32, "SOUL": 32}
titles = ["Glyph Loom", "Living Folio", "Unbinding Thread", "Borrowed Crown", "Crown Sundering",
          "Warded Severance", "Stitchwork", "Sealed Constellation", "Forge Breath", "Arcing charge", "Phantom wing binding",
          "Stasis held grains", "Soulbound soul knot", "Renewal growth", "Frost Walker crystals", "Echo delayed rings"]
cache = {}

def sprite(brush, color, age):
    # Integer scaling preserves the native pixel edges; opacity models the custom provider's overlapping fade.
    lifetime = lifetimes[brush]
    opacity = min(1, age / 2) * (1 - age / lifetime) * .9 if brush in ("SPARK", "GLYPH") else (1 - age / lifetime) * .8
    key = brush, color, int(opacity * 12)
    if key not in cache:
        image = sprites[brush].copy()
        if brush in ("SPARK", "GLYPH", "ELECTRIC", "WAX", "SCRAPE", "ENCHANT", "SPORE"):
            rgb = ((color >> 16) & 255, (color >> 8) & 255, color & 255)
            pixels = [image.getpixel((x, y)) for y in range(image.height) for x in range(image.width)]
            image.putdata([(*(round(pixel[k] * rgb[k] / 255) for k in range(3)), round(pixel[3] * key[2] / 12)) for pixel in pixels])
        else:
            image.putalpha(image.getchannel("A").point(lambda v: round(v * key[2] / 12)))
        factor = max(1, sizes.get(brush, 16) // image.width)
        cache[key] = image.resize((image.width * factor, image.height * factor), Image.Resampling.NEAREST)
    return cache[key]

def frame(tick, normalized=False):
    sheet = Image.new("RGBA", (360 * 3, 330 * math.ceil(len(data) / 3)), "#111923")
    draw = ImageDraw.Draw(sheet)
    for i, scene in enumerate(data):
        cx, cy = (i % 3) * 360 + 180, (i // 3) * 330 + 155
        now = int(scene["duration"] * .55) if normalized else tick
        draw.text((cx - 165, cy - 140), titles[i], fill="#edf4ff")
        draw.polygon([(cx - 60, cy + 79), (cx, cy + 55), (cx + 60, cy + 79), (cx, cy + 104)], fill="#425264")
        draw.polygon([(cx - 60, cy + 79), (cx, cy + 104), (cx, cy + 130), (cx - 60, cy + 106)], fill="#273747")
        draw.polygon([(cx, cy + 104), (cx + 60, cy + 79), (cx + 60, cy + 106), (cx, cy + 130)], fill="#344657")
        sheet.alpha_composite(item, (cx - 16, cy - 16))
        particles = []
        for birth in range(max(0, now - 32), min(now + 1, scene["duration"] + 1)):
            age = now - birth
            for brush, color, x, y, z, vx, vy, vz in scene["frames"][birth]:
                if age >= lifetimes[brush]:
                    continue
                if brush == "ENCHANT":
                    fraction = 1 - age / lifetimes[brush]
                    x, y, z = x + vx * fraction, y + vy * fraction - (1 - fraction)**4 * 1.2, z + vz * fraction
                else:
                    drag = (1 - .96**age) / .04
                    x, y, z = x + vx * drag, y + vy * drag, z + vz * drag
                px, py = cx + (x - z) * 57, cy - y * 73 + (x + z) * 17
                particles.append((x + z, px, py, brush, color, age))
        for _, px, py, brush, color, age in sorted(particles):
            image = sprite(brush, color, age)
            sheet.alpha_composite(image, (round(px - image.width / 2), round(py - image.height / 2)))
        status = "gather / work / release" if now <= scene["duration"] else "server success release"
        draw.text((cx - 165, cy + 155), status, fill="#92b1ca")
    bottom = sheet.height - 100
    draw.text((390, bottom), "Motion study from Java emission plans", fill="#edf4ff")
    draw.text((390, bottom + 20), "Vanilla physics approximated", fill="#92b1ca")
    draw.text((390, bottom + 40), "Minecraft rendering still needs review", fill="#92b1ca")
    return sheet.convert("RGB")

frame(0, True).save(ART / "particle-motion-study.png")
frames = [frame(t) for t in range(0, 125, 2)]
frames[0].save(ART / "particle-motion-study.gif", save_all=True, append_images=frames[1:], duration=100, loop=0, disposal=2)
highlights = []
for full in frames:
    strip = Image.new("RGB", (1080, 360), "#111923")
    for j, index in enumerate((8, 9, 10)):
        x, y = (index % 3) * 360, (index // 3) * 330
        strip.paste(full.crop((x, y, x + 360, y + 330)), (j * 360, 0))
    ImageDraw.Draw(strip).text((16, 342), "Code motion study; vanilla physics approximated. Minecraft rendering still needs review.", fill="#92b1ca")
    highlights.append(strip)
highlights[0].save(ART / "particle-highlights.gif", save_all=True, append_images=highlights[1:], duration=100, loop=0, disposal=2)
print(f"Rendered {len(data)} particle motion studies from actual Java emission plans; vanilla physics approximated")
