"""Compile the farming atlas permutations and the 16px device sprites."""
import io, json, zipfile
from pathlib import Path
from PIL import Image
assets = Path("src/main/resources/assets")
root = assets/"sevenstars/textures"
atlas = assets/"minecraft/atlases/blocks.json"
client = zipfile.ZipFile(Path.home()/".gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client.jar")
data = json.loads(atlas.read_text())
data["sources"] = [s for s in data["sources"] if "sevenstars_garden" not in s.get("permutations", {})]

def write(f, obj):
    f.write_text(json.dumps(obj, indent=2)+"\n")

def permutation(name, paths, ramp):
    colors = set()
    for path in paths:
        with client.open("assets/minecraft/textures/block/"+path+".png") as f:
            colors.update(Image.open(io.BytesIO(f.read())).convert("RGB").getdata())
    colors = sorted(colors, key=lambda c:(sum(c),c))
    palette = [tuple(bytes.fromhex(value)) for value in ramp.split()]
    def sample(c):
        u = (sum(c)-sum(colors[0]))/max(1,sum(colors[-1])-sum(colors[0]))*(len(palette)-1)
        i = min(int(u),len(palette)-2)
        return tuple(round(a+(b-a)*(u-i)) for a,b in zip(palette[i],palette[i+1]))
    base = "palettes/garden_"+name
    for suffix, values in [("_key",colors),("",list(map(sample,colors)))]:
        row = Image.new("RGB",(len(values),1))
        row.putdata(values)
        row.save(root/(base+suffix+".png"))
    data["sources"].append(dict(type="minecraft:paletted_permutations",
        textures=["minecraft:block/"+path for path in paths],palette_key="sevenstars:"+base+"_key",
        permutations={"sevenstars_garden":"sevenstars:"+base}))

permutation("earth",["dirt","farmland","farmland_moist"],"2f2337 493047 674256 895663 99766b 5a9a8a 85e6bc")
permutation("solar",["gold_block"],"86432c c07233 e99d40 ffd36b fff3c9 fffff5")
write(atlas,data)
for name, base in [("magic_soil","dirt"),("magic_farmland","farmland"),("magic_farmland_wet","farmland_moist"),("solar_block","gold_block")]:
    ref = lambda id: "minecraft:block/"+id+"_sevenstars_garden"
    field = name.startswith("magic_farmland")
    write(assets/("sevenstars/models/block/"+name+".json"),dict(
        parent="minecraft:block/"+("template_farmland" if field else "cube_all"),
        textures=dict(top=ref(base),dirt=ref("dirt")) if field else dict(all=ref(base))))
write(assets/"sevenstars/models/item/solar_nugget.json",dict(parent="minecraft:item/generated",textures=dict(layer0="minecraft:item/gold_nugget_sevenstars_sun")))

pal=dict(zip("123456789abcdefghi","1c3038 30535c 478282 70a398 b4d6b5 9b562d db8b36 ffc55a fff4bf 126569 21b594 62edb6 a5ffe6 513876 8455ae d39fff fbf2ff 495561".split()))
def sprite(name, rows, size=(16,16)):
    im=Image.new("RGBA",size)
    for x,y,art in rows:
        for j,line in enumerate(art.split("/")):
            for i,c in enumerate(line):
                if c!=".":im.putpixel((x+i,y+j),tuple(bytes.fromhex(pal[c]))+(255,))
    im.save(root/(name+".png"))

def tile(name,pattern):
    rows=pattern.split("/")
    assert all(len(row)==16 for row in rows) and len(rows)==16,name
    sprite("block/"+name,[(0,0,pattern)])

for strong in (False,True):
    name=("rapid_" if strong else "")+"growth_engine"
    frame = ["4554444444444553","5512333333332154","5122222222222213"]+["4321111111111232"]*10+["3122222222222212","3412333333332132","2322222222222221"]
    if strong:frame=[row.translate(str.maketrans("2345","6678")) for row in frame]
    for on in (False,True):
        plant="...7..7.../....88..../.bcc..ccb./..cdbbdc../...acba.../bb..cc..bb/.dc.cc.cd./..cbcbbc../....bb..../..788887.."
        if not on:plant=plant.translate(str.maketrans("abcd","1234"))
        sprite("block/"+name+("_lit" if on else ""),[(0,0,"/".join(frame)),(3,3,plant)])
    sprite("block/"+name+"_top",[(0,0,"/".join(frame)),(3,3,"..777777../.76aaaa67./76abccba67/7abhhhbba7/7achhhbca7/7achhhbca7/7abbhhbba7/76abccba67/.76aaaa67./..777777..")])
tile("emergency_support","4554445544554453/5222222222222224/4254333333334523/4235311111135323/4231531111351323/4231153113511323/4231118bb8111323/423111bccb111323/423111bccb111323/4231118bb8111323/4231153113511323/4231531111351323/4235311111135323/4254333333334523/4222222222222223/3333333333333332")
tile("rematch_beacon","7888888888888886/8bbbaaaaaaaabbb7/8bcbaaaaaaaabcb7/8bbaaaacca aaabb7/8aaaaacddcaaaaa7/8aaaacc99ccaaaa7/8aaacc9999ccaaa7/8aacc99gg99ccaa7/8aacc99gg99ccaa7/8aaacc9999ccaaa7/8aaaacc99ccaaaa7/8aaaaacddcaaaaa7/8bbaaaaccaaaabb7/8bcbaaaaaaaabcb7/7bbbaaaaaaaabbb6/6777777777777776".replace(" ",""))
sprite("item/solar_visor",[(0,3,"...788888887.../.786666666687./876.........678/78..8888888..87/78889dd9dd98887/89ddbcc8ccbdd98/8dcbbca7acbbcd8/7cbaa76.67aabc7/.77776...67777.")])
sprite("item/triangle_support",[(1,1,"......44....../.....4cc3...../.....3db2...../....53aa42..../....427742..../...42188.42.../...42.67..42.../..42..67...42../..42778887742../.4231122112342./.42...67....42./588888998888884/322222332222223/32...........32")])
sprite("models/armor/solar_visor",[(32,11,"77777777888888887777777777777777/666666667d9cc9d76666666666666666/........7cbaabc7......../........776..677")],(64,32))
sprite("mob_effect/arcane_power",[(1,1,"......fe....../......gf....../.....fggf...../....efggfe..../..e..effe..e../.efe..ff..efe./fgggffggffgggf/efffeeggeefffe/..e..effe..e../....efggfe..../.....fggf...../......ff....../......ee......")],(18,18))
