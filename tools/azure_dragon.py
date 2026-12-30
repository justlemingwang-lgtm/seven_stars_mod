"""Build the Qinglong cuboids and pixel atlas. Run from the project root with Python 3 + Pillow."""
from pathlib import Path
from math import pi, radians, sin
from PIL import Image

ASSETS = Path("src/main/resources/assets/sevenstars")
JAVA = Path("src/main/java/com/example/examplemod/client/model")
SIZE = 256
bones = {}
tiles = {}


def bone(name, parent="root", pos=(0, 0, 0), rot=(0, 0, 0)):
    bones[name] = parent, pos, rot, []
    return name


def box(part, material, x, y, z, w, h, d):
    key = material, w, h, d
    tiles[key] = None
    bones[part][3].append((key, (x - w / 2, y, z)))


def tuft(parent, name, pos, rot, length, width=3, material="mane"):
    part = bone(name, parent, pos, rot)
    box(part, material, 0, -width/2, -1, width, width, length)
    box(part, "gold" if material == "horn" else "silk", 0, -width/2-0.12, length-1,
        max(1, width-1), max(1, width-1), length//2)
    return part


# All animated spinal segments point down local +Z. Units are tenths of a block.
bone("root", None)
for i, width in enumerate([16, 17, 17, 16, 15, 14, 14, 13, 13, 12, 11, 10, 9, 8, 7, 6, 13, 13, 14, 15]):
    name = (["chest", "ribs", "body", "waist", "hips"][i] if i < 5 else
            "tail_" + str(i-4) if i < 16 else "neck" + ("_"+str(i-15) if i > 16 else ""))
    part = bone(name, pos=(0, -21, (i-2)*8 if i < 16 else (13-i)*8))
    h = width-2
    box(part, "scales", 0, -h/2, -5, width, h, 10)
    box(part, "belly", 0, h/2-1, -4.6, width-3, 3, 9)
    box(part, "ridge", 0, -h/2-1.5, -4.5, max(3,width-6), 2, 9)
    tuft(part, "crest_"+str(i), (0, -h/2-1, -2), (40, 0, 0), 7 if width > 10 else 5)
    if width >= 12:
        for s in (-1,1):
            tuft(part, ("l" if s>0 else "r")+"_hackle_"+str(i),
                 (s*(width/2-2),-h/2,-2), (23,19*s,0), 7,2)
    if i in [0, 1, 2, 3, 4, 5, 6]:
        for s in (-1, 1):
            box(part, "star", s*width/2, -4, -3, 1, 6, 6)

for i in range(-2, 3):
    tuft("tail_11", "plume_"+str(i+2), (0, -1, 2), (12-abs(i)*9, i*16, 0),
         13-abs(i)*2, 4, "silk" if i%2 else "mane")

# Long muzzle, flared nostrils, layered cheek ruffs, branched antlers and articulated beard.
head = bone("head", pos=(0,-26,-52))
box(head, "face", 0,-12,-11, 18,12,15)
box(head, "ridge", 0,-14,-8, 12,3,12)
box(head, "face", 0,-7,-20, 12,6,11)
box(head, "nose", 0,-8,-22, 14,5,5)
box(head, "lip", 0,-2,-21, 14,2,13)
box(head, "mouth", 0,-0.5,-20, 12,1,13)
box(head, "gold", 0,-13,-12, 4,5,3)
box(head, "gold", 0,-15,-9, 3,3,9)
box(head, "horn", 0,-16,-6, 2,2,8)
box(head, "star", 0,-13,-12.6, 2,3,1)
jaw = bone("jaw", head, (0,0,-6))
box(jaw, "belly", 0,1,-15, 12,3,17)
box(jaw, "mouth", 0,0,-14, 11,1,15)
box(jaw, "tongue", 0,-0.4,-12, 7,1,9)
tuft(jaw, "beard", (0,3,-12), (-64,0,0), 10,4)
for side, s in [("left",1), ("right",-1)]:
    box(head, "nostril", 4.5*s,-9.4,-23, 4,4,4)
    box(head, "ivory", 5.6*s,-1,-21.3, 2,5,2)
    box(head, "ivory", 5.6*s,-1,-14, 1,3,2)
    box(jaw, "ivory", 5*s,-2,-10, 1,3,2)
    box(head, "eye", 7.2*s,-9,-12.1, 5,5,7)
    brow = bone(side+"_brow",head,(5*s,-9.3,-12.5),(12,0,-24*s))
    box(brow, "gold", 3*s,-2,-1, 8,3,7)
    tuft(brow, side+"_brow_tip", (6*s,-1,3), (12,14*s,0), 7,2,"horn")
    antler = bone(side+"_antler",head,(6*s,-11,-3),(0,19*s,23*s))
    box(antler,"horn",0,-10,-2, 3,11,4)
    box(antler,"horn",0,-11,1, 3,3,11)
    box(antler,"gold",0,-17,9, 2,7,3)
    box(antler,"horn",0,-15,4, 2,5,2)
    box(antler,"gold",0,-13,-3, 2,5,2)
    tuft(head,side+"_ear",(8*s,-9,1),(24,38*s,0),8,4,"face")
    for k in range(4):
        tuft(head, side+"_ruff_"+str(k), (s*(6 if k == 0 else 9),-12+k*4,-5),
             (42-k*23,s*(16+k*4),0), 11+(k%2)*2, 5-k//2)
    tuft(jaw,side+"_beard",(4*s,3,-10),(-47,23*s,0),6,2)
    whisker = bone(side+"_whisker",head,(6*s,-3,-20),(-12,92*s,0))
    for k, (angle, pitch, length) in enumerate([(0,0,11),(-42,4,12),(-47,28,14),(-24,8,11),(22,-46,8)]):
        if k:
            whisker = bone(side+"_curl_"+str(k), whisker, (0,0,last-0.4),(pitch,angle*s,0))
        box(whisker,"gold" if k < 2 else "silk",0,-0.5,-0.4,1,1,length+1)
        last = length

    # Bunched shoulders, reverse jointed legs, three front talons and a dewclaw.
    for front in (True, False):
        key = ("front_" if front else "back_")+side
        leg = bone(key+"_leg","chest" if front else "hips",(s*6,2,0),(28 if front else -27,0,-s*29))
        box(leg,"scales",0,-3,-4,7,12,8)
        box(leg,"gold",0,6,-4.5,8,2,9)
        shin = bone(key+"_shin",leg,(0,8,0),(-53 if front else 53,0,s*18))
        box(shin,"ridge",0,-1,-2.5,5,10,5)
        tuft(shin,key+"_spur",(s*2,1,2),(30,17*s,0),6)
        paw = bone(key+"_paw",shin,(0,8,0),(25 if front else -26,0,s*11))
        box(paw,"face",0,0,-5,7,4,8)
        for n in (-1,0,1):
            box(paw,"gold",n*3,0,-8+abs(n),2,3,5)
            box(paw,"ivory",n*3,2,-10+abs(n),2,3,3)
        box(paw,"ivory",-s*4,1,1,2,3,4)

    # Mirrored greatswords. Their grip pivots and scales with the front claws.
    sword = bone(side+"_sword", "front_"+side+"_paw", (0,2,-4))
    box(sword,"grip",0,-1.5,-8,3,3,15)
    box(sword,"gold",0,-2.5,6,5,5,3)
    box(sword,"gold",0,-2.5,-10,15,5,3)
    for sign in (-1,1):
        box(sword,"horn",sign*7,-2,-13,3,4,5)
        box(sword,"edge",sign*3,-1,-37,2,2,26)
        box(sword,"edge",sign*2,-1,-42,2,2,5)
    box(sword,"blade",0,-1.5,-37,6,3,27)
    box(sword,"blade",0,-1.5,-42,4,3,5)
    box(sword,"edge",0,-1,-46,2,2,4)
    box(sword,"gold",0,-1.9,-30,1,4,19)
    box(sword,"star",0,-3,-14,5,6,6)

bone("wing_blades","ribs",(0,-3,0))
for side,s in [("left",1),("right",-1)]:
    wing = bone(side+"_wing","wing_blades",(6*s,0,0),(0,s*48,0))
    for k in range(3):
        fin = bone(side+"_fin_"+str(k),wing,(s*2,-2+k*2,2*k),(22-14*k,-k*16*s,0))
        length = 31-4*k
        box(fin,"fin",0,-2,-2,4,5,length)
        box(fin,"edge",s*2,-2.5,-1,1,3,length)
        box(fin,"mane",-s*2,-1.5,-1,3,5,length-7)
        box(fin,"gold",s*2,-3,-2,2,6,4)
        box(fin,"silk",s*2,1.1,3,1,2,length//2)
        box(fin,"edge",0,-2,length-2,2,3,7)
        box(fin,"gold",0,-1.5,length+5,1,2,3)
    box(wing,"gold",0,-4,-2,7,9,6)

# Box UVs follow ModelPart.Cube. Each material is painted in face-local pixels.
atlas = Image.new("RGBA",(SIZE,SIZE))
light = Image.new("RGBA",atlas.size)
ramps = {
    "jade":"06233b 093e50 075c64 0b7f77 12a789 4ed9aa a3f9cd",
    "blue":"081735 0c2850 10446c 11658c 219daa 42ded1 a2fff0",
    "gold":"502039 803931 b55725 de8b30 f9be50 ffe58c fff7c0",
    "cream":"723a34 a9683a cd9652 e8ba72 f4d396 ffe8ba fffbde",
    "red":"300e29 5a1331 872039 b93343 e34940 ff8239 ffc561",
}
ramps = {name:[bytes.fromhex(c) for c in colors.split()] for name,colors in ramps.items()}


def pigment(kind, face, x, y, w, h):
    depth = x if face == "east" else w-1-x if face == "west" else y
    salt = (x*17 + y*19 + x*y*11)%23
    glow = False
    pal = "jade"
    v = 4 + (face=="top") - (face=="bottom") - (salt<4)
    if kind in ("scales","face","ridge"):
        # Stagger overlapping rows of crescent scales towards the tail.
        a,b = (y,depth) if face in ("west","east") else (x,y)
        u = (a+2*(b//4))%5
        rim = [1,2,3,2,1][u]
        d = (b%4-rim)%4
        pal = "blue" if kind=="ridge" else "jade"
        v = [1,3,4,5 if u in (1,2,3) else 3][d] + (face=="top") - (salt<3) - (kind=="face" and d==3)
        if face in ("west","east") and y>h-4 and kind=="scales":
            v = 1 if y==h-1 else 2 if y==h-2 else 4
    elif kind=="belly":
        pal = "cream"
        v = [2,4,5,4][depth%4] if face!="north" else 4
    elif kind in ("gold","horn","ivory","silk"):
        pal = {"gold":"gold","horn":"gold","ivory":"cream","silk":"jade"}[kind]
        v = (6 if y==0 else 3 if y==h-1 else 5 if x%4 else 4)
        if kind in ("ivory","silk"): v = 6 if salt>4 else 5
    elif kind in ("fin","mane"):
        pal = "blue"
        v = 2+(depth//3+y*3)%3 + (y==0) - (y==h-1)
        if kind=="fin" and (depth+y*2)%10<2: v = 5
    elif kind=="blade":
        pal = "blue"
        v = 3 + int(x==0 or x==w-1) + int((y+x)%7==0)
        if y%9 in (1,2) and 1<=x<w-1: v = 5
    elif kind=="grip":
        pal,v = ("gold",4) if depth%4==0 else ("red",2)
    elif kind=="edge":
        pal,v,glow = "blue", 6 if y==0 else 5, True
    elif kind=="eye":
        # Bright iris surrounded by a dark socket. Pupils face the muzzle on both sides.
        pal,v = "blue",0
        if face in ("north","west","east") and 1<=y<=3:
            a = depth if face!="north" else x
            if face=="north" or a<w-1:
                pal,v,glow = "gold",6 if y==1 else 4,True
                if (a in (1,2) and face!="north") or (face=="north" and a==2): v=0; glow=False
                if a==1 and y==1: v=6; glow=True
    elif kind=="star":
        pal = "gold"
        dx,dy = abs(x-w/2+.5),abs(y-h/2+.5)
        v = 6 if min(dx,dy)<1 or w<4 else 3
        glow = v==6
        if dx+dy>=4: pal,v="blue",1
    elif kind in ("mouth","tongue","lip"):
        pal,v = "red", {"lip":4,"tongue":4,"mouth":1}[kind]
        if kind=="lip":
            pal,v,glow = "gold", (5 if y==0 else 3), y==0
    elif kind in ("nose","nostril"):
        pal,v = "blue",2+(y==0)+(salt<4)
        if kind=="nostril" and face in ("top","north") and 0<x<w-1: v=0 if y<3 else 5
    return tuple(ramps[pal][max(0,min(6,v))]), glow


def paint():
    # A bit per texel lets smaller faces fill gaps between the long blades and fins.
    rows = [0]*SIZE
    for key in sorted(tiles,key=lambda k: -(k[1]+k[3])):
        kind,w,h,d = key
        width = 2*(d+w)
        mask = (1 << width)-1
        for v in range(SIZE-h-d+1):
            blocked = 0
            for row in rows[v:v+h+d]:
                blocked |= row
            u = 0
            while u+width <= SIZE and (blocked >> u) & mask:
                u += ((blocked >> u) & mask).bit_length()
            if u+width <= SIZE:
                break
        else:
            raise ValueError(f"No room for {key}")
        for y in range(v,v+h+d):
            rows[y] |= mask << u
        tiles[key] = u,v
        for face,ox,oy,fw,fh in [("top",d,0,w,d),("bottom",d+w,0,w,d),
                                 ("west",0,d,d,h),("north",d,d,w,h),
                                 ("east",d+w,d,d,h),("south",2*d+w,d,w,h)]:
            for x in range(fw):
                for y in range(fh):
                    color,glow = pigment(kind,face,x,y,fw,fh)
                    xy = u+ox+x,v+oy+y
                    atlas.putpixel(xy,color)
                    if glow: light.putpixel(xy,color)
    for img,suffix in [(atlas,""),(light,"_emissive")]:
        img.save(ASSETS/f"textures/entity/azure_dragon{suffix}.png")


def export_layer():
    from model_surfaces import separate
    lift = separate(bones)
    lines = ["""package com.example.examplemod.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;

// Generated together with the box UV atlas by tools/azure_dragon.py.
final class AzureDragonLayer {
    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();"""]
    parents = {b[0] for b in bones.values()}
    def floats(nums):
        return ", ".join(f"{n:.6g}F" for n in nums)
    for name,(parent,p,r,boxes) in bones.items():
        target = parent or "mesh.getRoot()"
        assign = "var "+name+" = " if name in parents else ""
        lines.append(f'        {assign}{target}.addOrReplaceChild("{name}", CubeListBuilder.create()')
        for i,(key,xyz) in enumerate(boxes):
            u,v = tiles[key]
            extra = lift.get((name,i),'')
            lines.append(f"                .texOffs({u}, {v}).addBox({floats((*xyz,*key[1:]))}{extra})")
        lines[-1] += ","
        lines.append(f"                PartPose.offsetAndRotation({floats((*p,*map(radians,r)))}));")
    lines.append(f"        return LayerDefinition.create(mesh, {SIZE}, {SIZE});\n    }}\n}}\n")
    (JAVA/"AzureDragonLayer.java").write_text("\n".join(lines),encoding="utf8")


if __name__=="__main__":
    paint()
    export_layer()
    # Scrolling, seamless strip for the twisting flame cores and slashes.
    ribbon = Image.new("RGBA",(64,16))
    for u in range(64):
        for v in range(16):
            t = u*pi/32
            r = abs(v-7.5 + sin(3*t) + 0.55*sin(7*t))
            alpha = max(0, min(1, 1-r/(6+sin(5*t)+sin(t))))
            ribbon.putpixel((u,v),(255,255,255,round(alpha*7)*36))
    ribbon.save(ASSETS/"textures/entity/azure_dragon_ribbon.png")
