"""Verify native particle assets, catalogue coverage and byte-identical sprite regeneration."""
from pathlib import Path
import hashlib
import json
import re
import subprocess
import sys
import zipfile
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/aetherial"
types = ("ritual_spark", "ritual_glyph")
paths = []
for name in types:
    definition = ASSETS / f"particles/{name}.json"
    paths.append(definition)
    textures = json.loads(definition.read_text())["textures"]
    assert len(textures) == (1 if name == "ritual_spark" else 4)
    for identifier in textures:
        namespace, relative = identifier.split(":", 1)
        assert namespace == "aetherial"
        path = ASSETS / f"textures/particle/{relative}.png"
        image = Image.open(path).convert("RGBA")
        assert image.size == (16, 16)
        assert image.getbbox() is not None
        assert min(image.getchannel("A").getextrema()) == 0
        paths.append(path)
before = {p: hashlib.sha256(p.read_bytes()).digest() for p in paths}
subprocess.run([sys.executable, str(ROOT / "tools/generate_ritual_particles.py")], check=True)
assert all(hashlib.sha256(p.read_bytes()).digest() == before[p] for p in paths), "sprite regeneration drift"
catalogue = json.loads((ROOT / "docs/ritual-design/vanilla-particle-catalogue.json").read_text())
with zipfile.ZipFile(ROOT / "build/moddev/artifacts/minecraft-patched-26.2.0.63-sources.jar") as z:
    source = z.read("net/minecraft/core/particles/ParticleTypes.java").decode()
    ids = re.findall(r"public static final .*?\s+\w+ = register\(\s*\"([^\"]+)\"", source)
assert set(ids) == {r["id"] for r in catalogue} and len(ids) == len(catalogue)
assert not (ASSETS / "geckolib").exists()
assert "com.geckolib" not in "\n".join(p.read_text(encoding="utf-8") for p in (ROOT / "src/main/java").rglob("*.java"))
print(f"Validated {len(paths) - 2} native sprites, two definitions, full {len(ids)}-type catalogue and deterministic regeneration")
