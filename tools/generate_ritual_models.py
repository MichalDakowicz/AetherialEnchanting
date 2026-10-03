"""Author ritual trace rigs deterministically; native texture stays 16x16.

Blockbench MCP imports this specification to build editable projects and export
GeckoLib geometry/animations. Local exports also allow CI and offline regeneration.
"""
from pathlib import Path
import base64
import io
import json
import math
import uuid
import zipfile
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/aetherial"
OUT = ROOT / "tools/rituals"
FACES = ("north", "south", "east", "west", "up", "down")
PALETTE = ("#b38ef3", "#fffdd5", "#fad64a", "#d3dbff", "#ffa300", "#826d72", "#29dfeb", "#54398a")
RIGS = []


def key(time, value):
    return {"time": time, "value": value}


def rig(name, title):
    value = {"id": name, "title": title, "bones": [], "clips": []}
    RIGS.append(value)
    bone(value, "root", None)
    return value


def bone(rig, name, parent="root", pivot=(0, 0, 0)):
    value = {"name": name, "parent": parent, "pivot": list(pivot), "cubes": []}
    rig["bones"].append(value)
    return value


def cube(bone, origin, size, color=0):
    # A one-pixel face sample gives trace rods a deliberate flat material.
    # Box UV would stretch long rods beyond a native 16px atlas.
    bone["cubes"].append({"origin": list(origin), "size": list(size), "color": color})


def rod(bone, start, end, color=0, width=.5):
    vector = [end[i] - start[i] for i in range(3)]
    length = math.sqrt(sum(v*v for v in vector))
    # Stepped beads preserve Minecraft's hard pixels and make every trace editable
    # through the MCP's format-neutral cube tools without compound cube rotations.
    steps=max(1,math.ceil(length/.7))
    for i in range(steps+1):
        center=[start[k]+vector[k]*i/steps for k in range(3)]
        cube(bone,[v-width/2 for v in center],[width]*3,color)


def ring(bone, radius, y=0, color=0, count=8):
    for i in range(count):
        a, b = 2*math.pi*i/count, 2*math.pi*(i+1)/count
        rod(bone, (radius*math.cos(a), y, radius*math.sin(a)),
            (radius*math.cos(b), y, radius*math.sin(b)), color)


def clip(rig, bones):
    # One second is normalized work time. Runtime maps it to each existing duration.
    rig["clips"].append({"name": "animation." + rig["id"] + ".perform", "length": 1,
                         "loop": "hold_on_last_frame", "bones": bones})


def appear(end=1):
    return [key(0, [.04]*3), key(.18, [1]*3), key(.78, [1]*3), key(end, [.04]*3)]


def loom():
    r = rig("glyph_loom", "R01 · Glyph Loom")
    channels = {}
    for i in range(3):
        b = bone(r, f"shuttle_{i}")
        for j in range(9):
            a = 2*math.pi*j/9 + i*2*math.pi/3
            cube(b, (10*math.cos(a), -8+j*2, 10*math.sin(a)), (.7, .7, .7), i%2)
        channels[b["name"]] = {"rotation": [key(0, [0, i*120, 0]), key(1, [0, i*120+180, 0])],
                                "scale": appear()}
    clip(r, channels)


def folio():
    r = rig("living_folio", "R02 · Living Folio")
    channels = {}
    for side in (-1, 1):
        b = bone(r, "page_left" if side<0 else "page_right", pivot=(0, -5, 0))
        for y in (-5, 7):
            cube(b, (min(0,side*11), y, -8), (11,.5,.5), 1)
        cube(b, (side*11, -5, -8), (.5,12,.5), 0)
        for y in (-2, 1, 4):
            cube(b, (min(side*2,side*8), y, -8), (6,.4,.4), 0)
        channels[b["name"]] = {"rotation": [key(0,[0,side*80,0]),key(.3,[0,side*15,0]),key(.7,[0,side*-60,0]),key(1,[0,side*-100,0])], "scale": appear()}
    clip(r, channels)


def unbind():
    r = rig("unbinding_thread", "R03 · Unbinding Thread")
    channels = {}
    for lane in range(3):
        b = bone(r, f"thread_{lane}")
        for i in range(7):
            cube(b, (-4+i*1.5, lane*3-3, math.sin(i)*1.5), (.7,.7,.7), lane%2)
        channels[b["name"]] = {"position": [key(0,[0,0,0]),key(.8,[lane*4-4,3,12]),key(1,[lane*4-4,3,14])],
                                "scale": appear()}
    clip(r, channels)


def crown(name, extract):
    r = rig(name, "R05 · Crown Sundering" if extract else "R04 · Borrowed Crown")
    channels = {}
    for i in range(6):
        a = 2*math.pi*i/6
        x,z = 11*math.cos(a),11*math.sin(a)
        b = bone(r, f"crown_{i}", pivot=(x,9,z))
        cube(b,(x-.7,7,z-.7),(1.4,4+i%2,1.4),2)
        cube(b,(x-1,7,z-1),(2,.5,2),4)
        channels[b["name"]] = {"position": [key(0,[0,-4,0]),key(.55,[x*.25,i%2,z*.25]),
                                key(.8,[x*.3,2,z*.3]),key(1,[0,-8,0] if not extract else [x*.5,5,z*.5])],
                                "scale": appear()}
    clip(r,channels)


def cage():
    r = rig("warded_severance", "R06 · Warded Severance")
    channels = {}
    for i,(x,z) in enumerate(((-10,-10),(-10,10),(10,-10),(10,10))):
        b = bone(r,f"ward_{i}")
        cube(b,(x,-8,z),(.7,20,.7),3)
        for y in (-8,12):
            cube(b,(min(0,x),y,z),(10,.6,.6),0)
            cube(b,(x,y,min(0,z)),(.6,.6,10),0)
        channels[b["name"]] = {"position": [key(0,[x*.4,-10,z*.4]),key(.3,[0,0,0]),key(.8,[0,0,0]),key(1,[0,3,0])], "scale":appear()}
    b=bone(r,"curse_knot")
    ring(b,3,0,7,4)
    channels["curse_knot"]={"rotation":[key(0,[0,0,0]),key(.8,[0,180,90]),key(1,[0,270,90])],"scale":appear()}
    clip(r,channels)


def stitch():
    r=rig("stitchwork","R10 · Stitchwork")
    channels={}
    for i in range(5):
        b=bone(r,f"seam_{i}")
        rod(b,(-7,i*2-5,-4),(7,i*2-5,4),1,.45)
        channels[b["name"]]={"scale":[key(0,[.04]*3),key(i*.1+.2,[1]*3),key(.8,[1]*3),key(1,[.04]*3)]}
    clip(r,channels)


def stars():
    r=rig("sealed_constellation","R11 · Sealed Constellation")
    channels={}
    for i in range(5):
        a=2*math.pi*i/5
        b=bone(r,f"star_{i}")
        cube(b,(math.cos(a)*10-.7,math.sin(a)*8-.7,-8),(1.4,1.4,1.4),1)
        channels[b["name"]]={"scale":appear(),"rotation":[key(0,[0,0,-30]),key(.75,[0,0,0]),key(1,[0,0,30])]}
    clip(r,channels)


def forge():
    r=rig("forge_breath","Auto-Smelt · Forge Breath")
    b=bone(r,"forge_mouth")
    for x in (-9,9): cube(b,(x,-7,-7),(.8,10,.8),4)
    cube(b,(-9,3,-7),(18,.8,.8),2)
    channels={"forge_mouth":{"scale":appear()}}
    for i in range(5):
        b=bone(r,f"ember_{i}")
        cube(b,(-8+i*4,-7,4),(.7,3+i%3,.7),4)
        channels[b["name"]]={"position":[key(0,[0,0,0]),key(.7,[0,4,-4]),key(1,[0,7,-7])],"scale":appear()}
    clip(r,channels)


def surge():
    r=rig("arcing_surge","Arcing · Charged Circuit")
    channels={}
    for i in range(3):
        b=bone(r,f"fork_{i}")
        points=[(-11+i*11,-7,8),(-8+i*8,-2,7),(-10+i*10,2,5),(-4+i*4,5,2)]
        for a,z in zip(points,points[1:]): rod(b,a,z,6,.65)
        t=.3+i*.14
        channels[b["name"]]={"scale":[key(0,[.04]*3),key(t,[.04]*3),key(t+.06,[1]*3),key(t+.14,[.08]*3),key(1,[.04]*3)]}
    clip(r,channels)


def wings():
    r=rig("phantom_mantle","Phantom Mantle · Wing Binding")
    channels={}
    for side in (-1,1):
        b=bone(r,"wing_left" if side<0 else "wing_right",pivot=(side*2,2,0))
        rod(b,(side*2,2,0),(side*18,8,0),5,.8)
        for i in range(4):
            rod(b,(side*(5+i*3),3+i,0),(side*(5+i*3),-7+i*3,1),3,.65)
        channels[b["name"]]={"rotation":[key(0,[0,side*80,0]),key(.3,[0,side*5,0]),key(.72,[0,side*-12,0]),key(1,[0,side*90,0])],"scale":appear()}
    clip(r,channels)


def write(path, value):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(value,indent=2)+"\n",encoding="utf-8")


def export(r):
    bones=[]
    for b in r["bones"]:
        value={"name":b["name"],"pivot":b["pivot"]}
        if b["parent"]: value["parent"]=b["parent"]
        value["cubes"]=[]
        for c in b["cubes"]:
            u=c["color"]*2
            shape={k:v for k,v in c.items() if k!="color"}
            shape["uv"]={f:{"uv":[u,0],"uv_size":[1,1]} for f in FACES}
            value["cubes"].append(shape)
        bones.append(value)
    write(ASSETS/f"geckolib/models/ritual/{r['id']}.geo.json",{"format_version":"1.12.0","minecraft:geometry":[
        {"description":{"identifier":"geometry."+r["id"],"texture_width":16,"texture_height":16,
                        "visible_bounds_width":4,"visible_bounds_height":3,"visible_bounds_offset":[0,0,0]},"bones":bones}]})
    animations={}
    for c in r["clips"]:
        animations[c["name"]]={"loop":"hold_on_last_frame","animation_length":c["length"],"bones":{
            bn:{channel:{str(k["time"]):k["value"] for k in keys} for channel,keys in values.items()}
            for bn,values in c["bones"].items()}}
    write(ASSETS/f"geckolib/animations/ritual/{r['id']}.animation.json",
          {"format_version":"1.8.0","geckolib_format_version":2,"animations":animations})
    elements=[]
    groups={}
    stable=lambda suffix:str(uuid.uuid5(uuid.NAMESPACE_URL,"aetherial/ritual/"+r["id"]+"/"+suffix))
    for b in r["bones"]:
        p=b["pivot"]
        group={"name":b["name"],"uuid":stable(b["name"]),"origin":[-p[0],p[1],p[2]],"children":[]}
        groups[b["name"]]=group
        for i,c in enumerate(b["cubes"]):
            x,y,z=c["origin"]; sx,sy,sz=c["size"]; u=c["color"]*2
            uid=stable(b["name"]+f"/{i}")
            pivot=c.get("pivot",(0,0,0)); rot=c.get("rotation",(0,0,0))
            elements.append({"name":b["name"]+f"_{i}","uuid":uid,"type":"cube","box_uv":False,
                "from":[-x-sx,y,z],"to":[-x,y+sy,z+sz],"origin":[-pivot[0],pivot[1],pivot[2]],
                "rotation":[-rot[0],-rot[1],rot[2]],"autouv":0,
                "faces":{f:{"uv":[u,0,u+1,1],"texture":0} for f in FACES}})
            group["children"].append(uid)
        if b["parent"]: groups[b["parent"]]["children"].append(group)
    texture=base64.b64encode((ASSETS/"textures/ritual/trace.png").read_bytes()).decode()
    bbclips=[]
    for c in r["clips"]:
        animators={}
        for name,channels in c["bones"].items():
            keys=[]
            for channel,values in channels.items():
                for i,k in enumerate(values):
                    v=list(k["value"])
                    if channel=="position": v[0]=-v[0]
                    if channel=="rotation": v[0],v[1]=-v[0],-v[1]
                    keys.append({"channel":channel,"time":k["time"],"uuid":stable(f"{c['name']}/{name}/{channel}/{i}"),
                                 "interpolation":"linear","data_points":[dict(zip(("x","y","z"),map(str,v)))]})
            animators[stable(name)]={"name":name,"type":"bone","keyframes":keys}
        bbclips.append({"uuid":stable(c["name"]),"name":c["name"],"loop":"hold","length":c["length"],
                        "snapping":20,"animators":animators})
    write(OUT/f"{r['id']}.bbmodel",{"meta":{"format_version":"5.0","model_format":"geckolib_model","box_uv":False},
        "name":r["id"],"model_identifier":r["id"],"geckolib_modid":"aetherial","geckolib_model_type":"Object",
        "resolution":{"width":16,"height":16},"elements":elements,"outliner":[groups["root"]],"animations":bbclips,
        "textures":[{"name":"trace.png","id":"0","uuid":stable("texture"),"width":16,"height":16,
                     "uv_width":16,"uv_height":16,"source":"data:image/png;base64,"+texture}]})


def main():
    # Pin source references: no image-generation API, no untracked art inputs.
    jar=ROOT/"build/moddev/artifacts/minecraft-patched-26.2.0.63.jar"
    with zipfile.ZipFile(jar) as z:
        refs=[]
        for name in ("amethyst_shard","gold_ingot","phantom_membrane","echo_shard"):
            refs.append(Image.open(io.BytesIO(z.read(f"assets/minecraft/textures/item/{name}.png"))).convert("RGBA"))
    sheet=Image.new("RGBA",(64,16))
    for i,img in enumerate(refs): sheet.paste(img,(i*16,0))
    OUT.mkdir(parents=True,exist_ok=True)
    sheet.resize((512,128),Image.Resampling.NEAREST).save(OUT/"vanilla-references.png")
    texture=Image.new("RGBA",(16,16))
    d=ImageDraw.Draw(texture)
    for i,color in enumerate(PALETTE): d.rectangle((i*2,0,i*2+1,15),fill=color)
    path=ASSETS/"textures/ritual/trace.png"
    path.parent.mkdir(parents=True,exist_ok=True)
    texture.save(path)
    loom(); folio(); unbind(); crown("borrowed_crown",False); crown("crown_sundering",True)
    cage(); stitch(); stars(); forge(); surge(); wings()
    for r in RIGS: export(r)
    write(OUT/"specification.json",RIGS)
    print(f"Generated {len(RIGS)} rigs and clips; 16x16 trace atlas")


if __name__=="__main__": main()
