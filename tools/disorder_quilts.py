"""Bake the patchwork as face UVs. Minecraft picks one layout per block position."""
import json
from pathlib import Path

ASSETS = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/sevenstars'
SIDES = ('south', 'east', 'north', 'west', 'up', 'down')
# Repeated numbers form connected, stepped pieces. The two stems are small accents.
PATCHES = [
    ('0011/0211/3222/3344', (5, 9, 12), ('oak', 'spruce', 'birch', 'mangrove', 'cherry')),
    ('0112/0012/3011/3322', (3, 7, 12), ('dark_oak', 'acacia', 'jungle', 'birch')),
    ('0001/2011/2213/2333', (4, 7, 11), ('spruce', 'cherry', 'oak', 'dark_oak')),
    ('0111/0211/0223/4433', (5, 8, 11), ('mangrove', 'oak', 'jungle', 'spruce', 'warped')),
    ('0012/0112/3322/3332', (4, 10, 13), ('cherry', 'birch', 'acacia', 'oak')),
    ('0001/2201/2111/2333', (3, 8, 12), ('jungle', 'dark_oak', 'spruce', 'mangrove')),
    ('0011/0021/3321/3441', (5, 8, 13), ('birch', 'oak', 'crimson', 'dark_oak', 'acacia')),
    ('0112/0112/0032/0333', (4, 9, 13), ('acacia', 'mangrove', 'cherry', 'spruce')),
]
LEAF = {
    'oak': ('oak', 0), 'spruce': ('spruce', 1), 'birch': ('birch', 2),
    'cherry': ('cherry', None), 'jungle': ('jungle', 0), 'dark_oak': ('dark_oak', 1),
    'mangrove': ('mangrove', 1), 'acacia': ('acacia', 2),
    'crimson': ('flowering_azalea', None), 'warped': ('azalea', None),
}

def rectangles(rows, cuts, planks):
    grid = [list(row) for row in rows.split('/')]
    xs = (0, *cuts, 16)
    ys = (0, 4, 8, 12, 16) if planks else (0, cuts[0], 8, cuts[2], 16)
    for y in range(4):
        for x in range(4):
            k = grid[y][x]
            if k is None:
                continue
            right = x + 1
            while right < 4 and grid[y][right] == k:
                right += 1
            bottom = y + 1
            while bottom < 4 and all(n == k for n in grid[bottom][x:right]):
                bottom += 1
            for row in grid[y:bottom]:
                row[x:right] = [None] * (right - x)
            yield int(k), xs[x], ys[y], xs[right], ys[bottom]

def material(kind, wood):
    if kind == 'leaves':
        return LEAF[wood][0] + '_leaves'
    if kind == 'planks':
        return wood + '_planks'
    return ('stripped_' if kind == 'stripped' else '') + wood + (
        '_stem' if wood in ('warped', 'crimson') else '_log')

def model(kind, patch, suffix):
    rows, cuts, woods = patch
    log = kind in ('log', 'stripped')
    textures = {'particle': '#f0'}
    for i, wood in enumerate(woods):
        tex = 'minecraft:block/' + material(kind, wood)
        textures['f'+str(i)] = tex
        if log:
            textures['t'+str(i)] = tex + '_top'
    # Inherit the exact bark seams, even when an axe strips a horizontal log.
    if kind == 'stripped':
        return dict(parent='sevenstars:block/disorder_log'+suffix, textures=textures)
    elements = []
    for f, side in enumerate(SIDES):
        for k, u, v, r, b in rectangles(rows, cuts, kind == 'planks'):
            if f in (1, 3, 5):
                u, r = 16-r, 16-u
            lo, hi = [([u,16-b,15],[r,16-v,16]), ([15,16-b,16-r],[16,16-v,16-u]),
                      ([16-r,16-b,0],[16-u,16-v,1]), ([0,16-b,u],[1,16-v,r]),
                      ([u,15,v],[r,16,b]), ([u,0,16-b],[r,1,16-v])][f]
            ref = ('#t' if log and f >= 4 else '#f') + str(k)
            face = dict(uv=[u,v,r,b], texture=ref, cullface=side)
            if kind == 'leaves' and LEAF[woods[k]][1] is not None:
                face['tintindex'] = LEAF[woods[k]][1]
            elements.append({'from': lo, 'to': hi, 'faces': {side: face}})
    result = dict(parent='minecraft:block/block', textures=textures, elements=elements)
    if kind == 'leaves':
        result['render_type'] = 'minecraft:cutout_mipped'
    return result

def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    if 'elements' in data:
        elements = data.pop('elements')
        text = json.dumps(data, indent=2)[:-2] + ',\n  "elements": [\n    '
        text += ',\n    '.join(json.dumps(e, separators=(',', ':')) for e in elements) + '\n  ]\n}'
    else:
        text = json.dumps(data, indent=2)
    path.write_text(text+'\n', encoding='utf-8')

def build():
    for kind, name in [('log','disorder_log'), ('stripped','stripped_disorder_log'),
                       ('planks','disorder_planks'), ('leaves','disorder_leaves')]:
        axes = {'axis=y': {}, 'axis=x': dict(x=90, y=90), 'axis=z': dict(x=90)} if kind in (
            'log', 'stripped') else {'': {}}
        variants = {key: [] for key in axes}
        for i, patch in enumerate(PATCHES):
            suffix = '_'+str(i) if i else ''
            ref = 'sevenstars:block/'+name+suffix
            write(ASSETS/'models/block'/(name+suffix+'.json'), model(kind, patch, suffix))
            for key, transform in axes.items():
                variants[key].append(dict(model=ref, **transform))
        write(ASSETS/'blockstates'/(name+'.json'), dict(variants=variants))
        write(ASSETS/'models/item'/(name+'.json'), dict(parent='sevenstars:block/'+name))

if __name__ == '__main__':
    build()
