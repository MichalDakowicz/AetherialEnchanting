"""Check exported rig references, keyframe coverage, native atlas size and repeatable generation."""
import hashlib
import json
import subprocess
import sys
from pathlib import Path
from PIL import Image, ImageDraw

ROOT=Path(__file__).resolve().parents[1]
ASSETS=ROOT/"src/main/resources/assets/aetherial"
SPEC=ROOT/"tools/rituals/specification.json"
rigs=json.loads(SPEC.read_text())
paths=[SPEC,ASSETS/"textures/ritual/trace.png",ROOT/"tools/rituals/vanilla-references.png"]
for r in rigs:
    geo=ASSETS/f"geckolib/models/ritual/{r['id']}.geo.json"
    animation=ASSETS/f"geckolib/animations/ritual/{r['id']}.animation.json"
    project=ROOT/f"tools/rituals/{r['id']}.bbmodel"
    paths.extend((geo,animation,project))
    g=json.loads(geo.read_text())["minecraft:geometry"][0]
    names={b["name"] for b in g["bones"]}
    assert len(names)==len(g["bones"])
    for b in g["bones"]:
        assert b.get("parent","root") in names
        for c in b.get("cubes",[]):
            assert all(v>0 for v in c["size"])
            for uv in c["uv"].values():
                assert all(0<=v<=16 for v in uv["uv"])
    a=json.loads(animation.read_text())
    assert a["geckolib_format_version"]==2
    for clip in a["animations"].values():
        assert set(clip["bones"])<=names
        assert clip["animation_length"]==1
        for channels in clip["bones"].values():
            for values in channels.values():
                assert all(0<=float(t)<=1 for t in values)
    bb=json.loads(project.read_text())
    assert bb["animations"] and bb["meta"]["model_format"]=="geckolib_model"
assert Image.open(ASSETS/"textures/ritual/trace.png").size==(16,16)
before={p:hashlib.sha256(p.read_bytes()).digest() for p in paths}
subprocess.run([sys.executable,str(ROOT/"tools/generate_ritual_models.py")],check=True)
assert all(before[p]==hashlib.sha256(p.read_bytes()).digest() for p in paths),"regeneration drift"
art=ROOT/"docs/ritual-design/art"
if all((art/(r["id"]+".png")).exists() for r in rigs):
    sheet=Image.new("RGB",(384*3,340*4),"#15131c")
    draw=ImageDraw.Draw(sheet)
    for i,r in enumerate(rigs):
        x,y=(i%3)*384,(i//3)*340
        frame=Image.open(art/(r["id"]+".png")).convert("RGBA")
        frame=frame.crop(frame.getbbox())
        factor=max(1,min(336//frame.width,280//frame.height))
        frame=frame.resize((frame.width*factor,frame.height*factor),Image.Resampling.NEAREST)
        sheet.paste(frame,(x+(384-frame.width)//2,y+40+(280-frame.height)//2),frame)
        draw.text((x+18,y+15),r["title"],fill="#edece6")
    sheet.save(art/"ritual-contact-sheet.png")
print(f"Validated {len(rigs)} rigs, clips and editable projects; byte-identical regeneration")
