"""Compile the pixel masks and block models for Echo Ore and the field scarecrow."""
from pathlib import Path
import json
from PIL import Image

assets = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/sevenstars'


def texture(name, art, colors):
    image = Image.new("RGBA", (16, 16))
    for y, row in enumerate(art.splitlines()):
        assert len(row) == 16, row
        for x, key in enumerate(row):
            if key != '.':
                image.putpixel((x, y), (*bytes.fromhex(colors[int(key)]), 255))
    image.save(assets / f'textures/block/{name}.png')


def model(name, elements, textures, **opts):
    data = dict(parent='minecraft:block/block', textures=textures, elements=elements, **opts)
    (assets / f'models/{name}.json').write_text(json.dumps(data, indent=2) + '\n', encoding='utf-8')


veins = """................
....10......0...
...231....0211..
..0310....14210.
...00......00...
.......1........
......242....00.
.21..14321...13.
.10.1320121..10.
.....12021......
......111..01...
...00..0..1231..
..1421....1310..
..2300.....00...
...0....210.....
................"""
face = """2221322232232122
3232323323232232
3232323323232232
2322232232223232
3221022332201223
3220441221440223
2221440220441222
3232112332112323
3232223223222323
3230222222220323
2320040404040022
2223104444401223
3232221001222323
2323232332232232
2222232222232222
1211221221221121"""
texture("watcher", face, ["352035","8a4123","c96920","f7a433","aaffed"])
all_sides = ('up','down','north','south','west','east')
for suffix, colors in [('', ['143034','18505b','157078','2e9d93','72dbc9']),
                       ('_lit',['166084','1ba39c','27e6c1','87ffdf','edfffc'])]:
    name = "echo_ore" + suffix
    texture(name, veins, colors)
    cubes = []
    for layer in [False, True]:
        offset = .012 if layer else 0
        faces = {}
        for side in all_sides:
            surface = 'vein' if layer else 'end' if side in ('up','down') else 'rock'
            faces[side] = dict(uv=[0,0,16,16],texture='#'+surface,cullface=side)
        cubes.append({'from':[-offset]*3, 'to':[16+offset]*3, 'faces':faces})
    model('block/'+name, cubes, dict(particle='#rock',rock='minecraft:block/deepslate',
          end='minecraft:block/deepslate_top', vein='sevenstars:block/'+name), render_type='minecraft:cutout')

materials = dict(particle='#hay',hay='minecraft:block/hay_block_side', straw='minecraft:block/hay_block_top',
                 post='minecraft:block/stripped_spruce_log', steel='sevenstars:block/magic_steel_block',
                 pumpkin='minecraft:block/pumpkin_side', face='sevenstars:block/watcher',
                 ribbon='minecraft:block/cyan_wool', pin='minecraft:block/gold_block')
lower = [
    ('steel',3,0,3,13,2,13), ('post',6,2,6,10,9,10), ('steel',5,3,5,11,5,11),
    ('hay',3,8,4,13,16,12), ('steel',2.75,10,3.75,13.25,12,12.25),
    ('pin',7,10,3.25,9,12,3.75), ('ribbon',9,12,3,11,16,4),
]
upper = [
    ('post',-3,1,7,19,3,9), ('straw',-2,0,6,3,4,10), ('straw',13,0,6,18,4,10),
    ('ribbon',-1,-.2,5.8,0,4.2,10.2), ('ribbon',16,-.2,5.8,17,4.2,10.2),
    ('hay',3,0,4,13,3,12), ('ribbon',2.75,2,3,13.25,4,13),
    ('ribbon',9,0,3,11,2,4), ('pumpkin',4,4,4,12,12,12),
    ('straw',1,12,1,15,13,15), ('straw',4,13,4,12,15,12),
    ('ribbon',3.9,13,3.9,12.1,14,12.1), ('straw',6,15,6,10,16,10),
]


def pieces(parts, item_offset=None):
    for material, *xyz in parts:
        faces = {}
        for side in all_sides:
            front = material == 'pumpkin' and side == 'north'
            faces[side] = dict(texture='#face' if front else '#'+material)
            if front or material in ('straw','hay','pin','steel') or min(xyz)<0 or max(xyz)>16:
                faces[side]['uv'] = [0,0,16,16]
        if item_offset is not None:
            xyz = [value*.5 + (item_offset if i%3 == 1 else 4) for i,value in enumerate(xyz)]
        yield {'from':xyz[:3], 'to':xyz[3:], 'faces':faces}


for half, parts in [('lower',lower),('upper',upper)]:
    model('block/magic_scarecrow_'+half, list(pieces(parts)), materials)
model('item/magic_scarecrow', [*pieces(lower,0), *pieces(upper,8)], materials)
