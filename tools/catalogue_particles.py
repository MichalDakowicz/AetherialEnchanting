"""Inventory every pinned vanilla particle and render its available sprite samples."""
from pathlib import Path
import io
import json
import math
import re
import zipfile
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
ARTIFACTS = ROOT / "build/moddev/artifacts"
DOC = ROOT / "docs/ritual-design"
ART = DOC / "art"
ART.mkdir(parents=True, exist_ok=True)
with zipfile.ZipFile(ARTIFACTS / "minecraft-patched-26.2.0.63-sources.jar") as source:
    registry = source.read("net/minecraft/core/particles/ParticleTypes.java").decode()
    providers = source.read("net/minecraft/client/particle/ParticleResources.java").decode()
entries = re.findall(r"public static final (.*?)\s+(\w+) = register\(\s*\"([^\"]+)\",\s*(true|false)", registry)
provider_map = dict(re.findall(r"this\.register\(ParticleTypes\.(\w+),\s*(.*?)\);", providers, re.S))
rows = []
sheet = Image.new("RGB", (200 * 7, 112 * math.ceil(len(entries) / 7)), "#111923")
draw = ImageDraw.Draw(sheet)
with zipfile.ZipFile(ARTIFACTS / "minecraft-patched-26.2.0.63.jar") as assets:
    for i, (option, constant, name, limiter) in enumerate(entries):
        assert constant in provider_map, f"missing provider: {constant}"
        path = f"assets/minecraft/particles/{name}.json"
        sprites = json.loads(assets.read(path)).get("textures", []) if path in assets.namelist() else []
        x, y = (i % 7) * 200, (i // 7) * 112
        draw.rectangle((x + 2, y + 2, x + 198, y + 110), outline="#263647")
        draw.text((x + 9, y + 8), name, fill="#edf4ff")
        draw.text((x + 9, y + 92), f"{len(sprites)} sprite(s)" if sprites else "special / terrain / item", fill="#8fb1c9")
        samples = sorted(set((0, len(sprites) // 2, len(sprites) - 1))) if sprites else []
        for j, k in enumerate(samples):
            namespace, texture = (sprites[k].split(":", 1) if ":" in sprites[k] else ("minecraft", sprites[k]))
            filename = f"assets/{namespace}/textures/particle/{texture}.png"
            if filename not in assets.namelist():
                continue
            sprite = Image.open(io.BytesIO(assets.read(filename))).convert("RGBA")
            factor = max(1, min(48 // sprite.width, 52 // sprite.height))
            sprite = sprite.resize((sprite.width * factor, sprite.height * factor), Image.Resampling.NEAREST)
            sheet.paste(sprite, (x + 9 + j * 60, y + 29), sprite)
        rows.append({"id": name, "constant": constant, "options": option, "provider": " ".join(provider_map[constant].split()),
                     "override_limiter": limiter == "true", "textures": sprites})
sheet.save(ART / "vanilla-particle-catalogue.png")
(DOC / "vanilla-particle-catalogue.json").write_text(json.dumps(rows, indent=2) + "\n")
lines = ["# Pinned Minecraft 26.2 particle catalogue", "", f"All {len(rows)} registered vanilla particle types, extracted from the pinned Minecraft artifact.",
         "Provider names and full sprite lists are recorded in [JSON](vanilla-particle-catalogue.json).",
         "[Sprite sheet](art/vanilla-particle-catalogue.png) shows first, middle and last available frames.",
         "Special, terrain and item particles require their provider/options; a sprite sample cannot show their motion.", "",
         "| Particle | Options | Provider | Sprite count |", "| --- | --- | --- | --- |"]
lines += [f"| `{r['id']}` | `{r['options']}` | `{r['provider']}` | {len(r['textures'])} |" for r in rows]
(DOC / "VANILLA-PARTICLES.md").write_text("\n".join(lines) + "\n", encoding="utf-8")
print(f"Catalogued all {len(rows)} vanilla types and {sum(len(r['textures']) for r in rows)} sprite references")
