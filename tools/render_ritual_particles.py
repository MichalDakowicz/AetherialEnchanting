"""Particle motion study from the actual Java plans, not a Minecraft screenshot or performance test."""
import io
import json
from pathlib import Path
import math
import subprocess
import sys
import zipfile
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
ART = ROOT / "docs/ritual-design/art"
OUT = ROOT / "build/particle-preview"
OUT.mkdir(parents=True, exist_ok=True)
source = ROOT / "src/main/java/aetherial/ritual"
subprocess.run(["javac", "-d", str(OUT), *[str(source / (n + ".java")) for n in
    ("RitualKind", "RitualScene", "RitualMotif", "EnchantmentEffects", "RitualChoreography", "RitualPresentation", "RunePresentation", "RitualTiming")],
    str(source.parent / "enchant/EnchantmentProfile.java"), str(ROOT / "tools/RitualParticlePreview.java")], check=True)
identities = "--enchantments" in sys.argv
runes = "--runes" in sys.argv
data = json.loads(subprocess.check_output(["java", "-cp", str(OUT), "RitualParticlePreview",
    *(["runes"] if runes else ["enchantments"] if identities else [])]))
sprites = {}
vanilla = {"FLAME": "flame", "SOUL_FIRE": "soul_fire_flame", "SOUL": "sculk_soul_0", "SMOKE": "generic_0",
           "ELECTRIC": "glow", "SCULK_POP": "sculk_charge_pop_0", "WAX": "glow", "SCRAPE": "glow", "SNOW": "generic_0", "ENCHANT": "sga_a", "SPORE": "generic_0"}
for brush, definition in {"CRIT": "crit", "HEART": "heart", "COMPOSTER": "composter", "SPLASH": "splash",
                          "NAUTILUS": "nautilus", "ASH": "ash"}.items():
    with zipfile.ZipFile(ROOT / "build/moddev/artifacts/minecraft-patched-26.2.0.63.jar") as jar:
        vanilla[brush] = json.loads(jar.read(f"assets/minecraft/particles/{definition}.json"))["textures"][0].split(":")[-1]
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
    rune_targets = [Image.open(io.BytesIO(jar.read(f"assets/minecraft/textures/item/{name}.png")))
        .convert("RGBA").resize((32, 32), Image.Resampling.NEAREST)
        for name in ("diamond_chestplate", "diamond_chestplate", "bow", "diamond_chestplate", "diamond_chestplate")]
rune_art = Image.open(ROOT / "src/main/resources/assets/aetherial/textures/item/rune_base.png").convert("RGBA")
sprites["SPARK"] = Image.open(ROOT / "src/main/resources/assets/aetherial/textures/particle/ritual_spark.png").convert("RGBA")
sprites["GLYPH"] = Image.open(ROOT / "src/main/resources/assets/aetherial/textures/particle/ritual_glyph_0.png").convert("RGBA")
lifetimes = {"SPARK": 9, "GLYPH": 22, "ENCHANT": 28, "FLAME": 22, "SOUL_FIRE": 22,
             "SOUL": 18, "SMOKE": 18, "ELECTRIC": 3, "SCULK_POP": 8, "WAX": 24, "SCRAPE": 24, "SNOW": 24, "SPORE": 24}
lifetimes.update(CRIT=8, HEART=16, COMPOSTER=8, SPLASH=18, NAUTILUS=28, ASH=24)
sizes = {"SPARK": 16, "GLYPH": 32, "SMOKE": 32, "SOUL": 32}
titles = ["Glyph Loom", "Living Folio", "Unbinding Thread", "Borrowed Crown", "Crown Sundering",
          "Warded Severance", "Stitchwork", "Sealed Constellation", "Forge Breath", "Arcing charge", "Phantom wing binding",
          "Stasis held grains", "Soulbound soul knot", "Renewal growth", "Frost Walker crystals", "Echo delayed rings"]
if identities:
    titles = ["Fire Aspect: flame coil", "Protection: ward shell", "Fire Protection: ember barrier",
              "Sharpness: blade arcs", "Mending: repair stitches", "Frost Walker: ice spokes",
              "Channeling: falling charge", "Arcing: branching charge", "Phantom Mantle: wings",
              "Stasis: held clock", "Soulbound: soul knot", "Renewal: living roots"]
if runes:
    titles = ["Phantom Mantle: wing binding", "Stasis: time suspended", "Aim Assist: targeting lens",
              "Soulbound: soul knot", "Renewal: living roots"]
cache = {}
CARD_HEIGHT = 360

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
    sheet = Image.new("RGBA", (360 * 3, CARD_HEIGHT * math.ceil(len(data) / 3)), "#111923")
    for i, scene in enumerate(data):
        tile = Image.new("RGBA", (360, CARD_HEIGHT), "#111923")
        draw = ImageDraw.Draw(tile)
        cx, cy = 180, 140
        now = int(scene["duration"] * .55) if normalized else tick
        total = (scene["duration"] + scene["infusion"] + scene["seal"] + scene["return"]) / 20
        draw.text((cx - 165, cy - 140), f"{titles[i]} ({total:g}s)", fill="#edf4ff")
        draw.polygon([(cx - 60, cy + 108), (cx, cy + 84), (cx + 60, cy + 108), (cx, cy + 133)], fill="#425264")
        draw.polygon([(cx - 60, cy + 108), (cx, cy + 133), (cx, cy + 159), (cx - 60, cy + 135)], fill="#273747")
        draw.polygon([(cx, cy + 133), (cx + 60, cy + 108), (cx + 60, cy + 135), (cx, cy + 159)], fill="#344657")
        height, _ = scene["poses"][min(now, len(scene["poses"]) - 1)]
        item_y = cy + (2.23 - height) * 73
        tile.alpha_composite(rune_targets[i] if runes else item, (cx - 16, round(item_y - 16)))
        if runes:
            x, y, z, scale = scene["rune_orbits"][min(now, len(scene["rune_orbits"]) - 1)]
            if scale > 0:
                carrier = rune_art.copy()
                carrier.putalpha(carrier.getchannel("A").point(lambda alpha: round(alpha * scale)))
                px, py = cx + (x - z) * 57, item_y - y * 73 + (x + z) * 17
                tile.alpha_composite(carrier, (round(px - carrier.width / 2), round(py - carrier.height / 2)))
        particles = []
        for birth in range(max(0, now - 32), min(now + 1, len(scene["frames"]))):
            age = now - birth
            for brush, color, x, y, z, vx, vy, vz in scene["frames"][birth]:
                if age >= lifetimes[brush]:
                    continue
                if brush in ("ENCHANT", "NAUTILUS"):
                    fraction = 1 - age / lifetimes[brush]
                    x, y, z = x + vx * fraction, y + vy * fraction - (1 - fraction)**4 * 1.2, z + vz * fraction
                else:
                    drag = (1 - .96**age) / .04
                    x, y, z = x + vx * drag, y + vy * drag, z + vz * drag
                birth_height = scene["poses"][birth][0]
                px, py = cx + (x - z) * 57, cy + (2.23 - birth_height - y) * 73 + (x + z) * 17
                particles.append((x + z, px, py, brush, color, age))
        for _, px, py, brush, color, age in sorted(particles):
            image = sprite(brush, color, age)
            tile.alpha_composite(image, (round(px - image.width / 2), round(py - image.height / 2)))
        ended = now - scene["duration"]
        status = ("raise / work / gather" if ended < 0 else "infusing item" if ended < scene["infusion"]
                  else "sealing item" if ended < scene["infusion"] + scene["seal"]
                  else "lowering onto altar" if ended < scene["infusion"] + scene["seal"] + scene["return"]
                  else "settled")
        draw.text((cx - 165, cy + 185), status, fill="#92b1ca")
        sheet.alpha_composite(tile, ((i % 3) * 360, (i // 3) * CARD_HEIGHT))
    if not identities and not runes:
        bottom = sheet.height - 100
        draw = ImageDraw.Draw(sheet)
        draw.text((390, bottom), "Motion study from Java emission plans", fill="#edf4ff")
        draw.text((390, bottom + 20), "Vanilla physics approximated", fill="#92b1ca")
        draw.text((390, bottom + 40), "Minecraft rendering still needs review", fill="#92b1ca")
    else:
        footer = Image.new("RGBA", (sheet.width, sheet.height + 30), "#111923")
        footer.alpha_composite(sheet)
        ImageDraw.Draw(footer).text((16, sheet.height + 10),
            "Actual Java emission plans; vanilla physics approximated. Minecraft rendering still needs review.", fill="#92b1ca")
        sheet = footer
    return sheet.convert("RGB")

prefix = "rune-rituals" if runes else "enchantment-effects" if identities else "particle-motion-study"
frame(0, True).save(ART / f"{prefix}.png")
frames = [frame(t) for t in range(0, max(len(scene["frames"]) for scene in data), 2)]
frames[0].save(ART / f"{prefix}.gif", save_all=True, append_images=frames[1:], duration=100, loop=0, disposal=2)
if identities or runes:
    frame(30).save(OUT / "enchantment-infusion.png")
    frame(44).save(OUT / "enchantment-return.png")
    print(f"Rendered {len(data)} {'rune ceremonies' if runes else 'enchantment identities'} from actual Java plans; vanilla physics approximated")
    sys.exit(0)
highlights = []
for full in frames:
    strip = Image.new("RGB", (1080, CARD_HEIGHT + 30), "#111923")
    for j, index in enumerate((8, 9, 10)):
        x, y = (index % 3) * 360, (index // 3) * CARD_HEIGHT
        strip.paste(full.crop((x, y, x + 360, y + CARD_HEIGHT)), (j * 360, 0))
    ImageDraw.Draw(strip).text((16, CARD_HEIGHT + 12), "Code motion study; vanilla physics approximated. Minecraft rendering still needs review.", fill="#92b1ca")
    highlights.append(strip)
highlights[0].save(ART / "particle-highlights.gif", save_all=True, append_images=highlights[1:], duration=100, loop=0, disposal=2)
finale = Image.new("RGB", (1440, CARD_HEIGHT + 30), "#111923")
example = data[8]
work, infusion, seal, descent = (example[k] for k in ("duration", "infusion", "seal", "return"))
for j, tick in enumerate((work + 4, work + infusion, work + infusion + seal + descent // 2,
                          work + infusion + seal + descent + 4)):
    finale.paste(highlights[tick // 2].crop((0, 0, 360, CARD_HEIGHT)), (j * 360, 0))
ImageDraw.Draw(finale).text((16, CARD_HEIGHT + 12),
    "Infusion / seal / descent / settled. Java pose and emission plans; Minecraft rendering still needs review.", fill="#92b1ca")
finale.save(ART / "particle-finale-study.png")
comparison = []
for full in frames:
    strip = Image.new("RGB", (1440, CARD_HEIGHT + 30), "#111923")
    for j, index in enumerate((0, 9, 3, 10)):
        x, y = (index % 3) * 360, (index // 3) * CARD_HEIGHT
        strip.paste(full.crop((x, y, x + 360, y + CARD_HEIGHT)), (j * 360, 0))
    ImageDraw.Draw(strip).text((16, CARD_HEIGHT + 12),
        "Standard 2.6s / Aetherial 6.4s / over-level 8.3s / core 12s. Minecraft physics approximated.", fill="#92b1ca")
    comparison.append(strip)
comparison[0].save(ART / "particle-tier-timing.gif", save_all=True, append_images=comparison[1:], duration=100, loop=0, disposal=2)
print(f"Rendered {len(data)} particle motion studies from actual Java emission plans; vanilla physics approximated")
