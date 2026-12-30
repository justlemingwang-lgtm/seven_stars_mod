"""Generate Seven Stars creature rigs and their unfolded box-UV pixel art. Run from project root."""
from pathlib import Path
from math import radians
from PIL import Image, ImageColor

ASSETS = Path('src/main/resources/assets/sevenstars/textures/entity')
MODEL = Path('src/main/java/com/example/examplemod/client/model')
SIZE, PX = 128, 2
SIDES = [(-1, 'right'), (1, 'left')]
bones = {}
tiles = {}


def bone(name, p=(0, 0, 0), r=(0, 0, 0), parent='root'):
    assert name not in bones
    bones[name] = (parent, p, r, [])

    def box(mat, x, y, z, w, h, d):
        key = mat, w, h, d
        tiles[key] = None
        bones[name][3].append((key, (x, y, z)))
    return box


def rune_beetle():
    box = bone('shell',(0,20,1))
    box('coal',-4,-1,-4,8,3,9)
    for side, sign in enumerate((-1,1)):
        box('patina',-5 if sign<0 else 0,-3,-4,5,3,8)
        for n in range(3):
            leg = bone('leg'+str(3*side+n),(3*sign,21,3*n-2),(0,sign*(n-1)*22,sign*12))
            leg('gold',-2 if sign<0 else 0,-1,-1,2,2,2)
            leg('coal',-3 if sign<0 else 2,-1,-1,1,4,2)
    for n in range(3):
        box('gem',n-2.5,-3.5,2*n-2,5-2*n,1,1)
    head = bone('head',(0,21,-3))
    head('shroud',-3,-2,-3,6,4,3)
    for sign, name in SIDES:
        head('ember',sign*2-0.5,-1,-3.5,1,1,1)
        jaw = bone(name,(2*sign,1,-2),(0,-sign*15,0),'head')
        jaw('gold',-0.5,-1,-3,1,2,3)


def lamp_keeper():
    box = bone('torso',(0,12,0))
    box('clay',-4,-2,-2,8,7,4)
    box('patina',-4.5,3,-2.5,9,2,5)
    box('gold',-1,3,-3,2,2,1)
    box('sigil',-2,5,-2.5,4,4,1)
    head = bone('head',(0,10,0))
    head('clay',-4,-7,-3,8,7,6)
    head('patina',-4.5,-7.5,-3.5,9,2,7)
    head('ink',-3,-5,-3.5,6,2,1)
    for n in range(3):
        head('gold',n-2.5,-7-n,-4,5-2*n,1,1)
    head('gem',-0.5,-6,-4,1,2,1)
    for sign, name in SIDES:
        head('mist',sign*1.5-1,-5,-4,2,1,1)
        leg = bone(name+'_leg',(sign*2,17,0))
        leg('clay',-1.5,0,-1.5,3,6,3)
        leg('coal',-1.5,5,-2.5,3,2,4)
        arm = bone(name+'_arm',(sign*5,12,0))
        arm('clay',-1.5,-1,-1.5,3,8,3)
        arm('patina',-2,-2,-2,4,3,4)
        arm('gold',-1.5,5,-2,3,1,4)
    lamp = bone('lantern',(0,7,-1),parent='left_arm')
    lamp('chain',-0.5,0,-0.5,1,3,1)
    lamp('gold',-2,2,-2,4,1,4)
    lamp('gem',-1.5,3,-1.5,3,3,3)
    lamp('gold',-2,6,-2,4,1,4)


def pegasus():
    b = bone('body')
    b('snow', -5, 1, -10, 10, 10, 21)
    b('snow', -4.5, 0, -9, 9, 3, 18)
    b('harness', -5.1, 0.8, -7, 10, 10, 3)
    b('gold', -2, 4, -10.5, 4, 4, 1)
    b('gem', -1, 5, -11, 2, 2, 1)
    n = bone('neck', (0, 5, -7), (30, 0, 0))
    n('snow', -3, -12, -4, 6, 14, 7)
    n('mane', -1.5, -14, 2, 3, 15, 4)
    for i in range(4):
        n('starlight', -1, -12 + 3*i, 5, 2, 4, 3)
    b = bone('head', (0, -5, -13), (19, 0, 0))
    b('snow', -3, -4, -5, 6, 6, 7)
    b('snow', -2.5, -3, -9, 5, 5, 5)
    b('muzzle', -2.5, -2, -10, 5, 4, 2)
    b('gold', -2.55, -3.1, -8, 5, 5, 1)
    b('mane', -2, -5, -3, 4, 2, 6)
    b('gold', -1, -4.5, -5.5, 2, 3, 1)
    b('gem', -0.5, -4, -6, 1, 2, 1)
    for s, side in SIDES:
        b('ear', s*2 - 0.5, -7, -1, 1, 4, 2)
        b('horse_eye', s*2.65 - 0.5, -2.7, -4.5, 1, 2, 2)
        for rear in [False, True]:
            leg = bone(('back_' if rear else 'front_')+side, (s*3.6, 7, 7 if rear else -7))
            leg('snow', -2, -2, -2, 4, 9, 4)
            leg('snow', -1.5, 6, -1.5, 3, 9, 3)
            leg('gold', -1.6, 12, -1.6, 3, 2, 3)
            leg('hoof', -2, 14, -2.5, 4, 3, 4)
        wing = bone('wing_'+side, (s*4, 2, -5), (6, -s*14, -s*48))
        wing('harness', min(0, s*10), -1, 0, 10, 3, 4)
        for i in range(6):
            feather = bone('plume_'+side+str(i), (s*(1+1.6*i), 0.45-i*0.13, 2),
                           (2+i*5, s*(2+4*i), 0), 'wing_'+side)
            feather('feather', -1, 0, 0, 2, 1, 9+i)
            feather('plume', -1, -0.7, 0, 2, 1, 4+i)
            feather('gold', -0.5, -0.88, 1, 1, 1, 2)
    t = bone('tail', (0, 2, 10), (24, 0, 0))
    t('mane', -2, 0, -1, 4, 11, 4)
    t('starlight', -1.5, 10, -0.5, 3, 5, 3)
    t('plume', -1, 14, 0, 2, 3, 2)


def hound():
    b = bone('body')
    b('coal', -3, 12, -6, 6, 6, 14)
    b('ruff', -4, 10, -7, 8, 9, 6)
    b('scarlet', -3.5, 11, -7.5, 7, 7, 2)
    b('gold', -1, 16, -8, 2, 3, 1)
    b = bone('head', (0, 13, -7))
    b('coal', -3, -3, -5, 6, 6, 6)
    b('ash', -2, 0, -8, 4, 3, 4)
    b('ink', -1.5, -0.55, -8.3, 3, 2, 1)
    for s, side in SIDES:
        eye = bone('eye_'+side, (s*1.87, -1.1, -5), (0, 0, -s*17), 'head')
        eye('ember', -1, -0.4, -0.2, 2, 1, 1)
        b('ivory', s*1.38-0.5, 1.6, -8.15, 1, 2, 1)
        ear = bone('ear_'+side, (s*2, -1.9, -1), (0, 0, s*23), 'head')
        ear('hound_ear', -1, -4, -1, 2, 4, 2)
        ear('ink', -0.5, -5, -0.5, 1, 2, 1)
        for i in range(3):
            fur = bone('ruff_'+side+str(i), (s*3, 11+i*2, -6), (-10, s*14, -s*28))
            fur('ruff', -1, -1, 0, 2, 4, 5)
        for rear in [False, True]:
            leg = bone(('back_' if rear else 'front_')+side, (s*2.25, 16, 5 if rear else -4))
            leg('coal', -1.5, -1, -1.5, 3, 5, 3)
            leg('ash', -1, 3, -1, 2, 4, 2)
            leg('paw', -1.5, 6, -2.6, 3, 2, 4)
    tail = bone('tail', (0, 13, 6), (35, 0, 0))
    tail('ruff', -1.5, -1.5, 0, 3, 3, 7)
    tail('coal', -1, -1, 7, 2, 2, 3)
    tail('scarlet', -0.5, -0.5, 10, 1, 1, 2)


def silverfish():
    for i, width in enumerate([4, 5, 5, 4, 3, 2, 1]):
        b = bone('segment'+str(i), (0, 22.2 + abs(i-2)*0.06, -5 + i*1.98))
        b('frost', -width/2, -1, -1, width, 2, 2)
        if i < 5:
            b('ice', -width/2-0.5, -2.2, -0.8, width+1, 2, 2)
            ridge = bone('ridge'+str(i), (0, -2, 0), (-31, 0, 0), 'segment'+str(i))
            ridge('shard', -0.5, -2-(i%2), 0, 1, 3+(i%2), 1)
        for s, side in SIDES:
            if i < 5:
                b('navy', s*(width/2+0.65)-1, 0.56, -0.6, 2, 1, 1)
            if i == 0:
                b('gem', s*1.22-0.5, -1.17, -1.46, 1, 1, 1)
                whisker = bone('antenna_'+side, (s*1, -1.2, 0), (-30, -s*37, 0), 'segment0')
                whisker('shard', -0.5, -0.5, -4, 1, 1, 4)


def humanoid(kind):
    butcher, wraith = kind == 'butcher', kind == 'wraith'
    echo, altar = kind == 'echo', kind == 'altar'
    ghost = echo or wraith
    metal = 'iron' if butcher or wraith else 'silver' if echo else 'gold'
    robe = dict(butcher='hide', wraith='shroud', echo='veil', altar='crimson', ancient='indigo')[kind]
    face = dict(butcher='skull', wraith='scream', echo='mirror', altar='idol', ancient='mask')[kind]
    b = bone('body')
    b(robe, -4, 0, -2.5, 8, 12, 5)
    b('belt', -4.5, 9, -3.08, 9, 2, 6)
    b(metal, -1.5, 8.7, -3.3, 3, 3, 1)
    if butcher:
        b('apron', -4, 2, -3.5, 8, 14, 1)
        b('scarlet', -4.5, 0, -3.22, 9, 2, 6)
        b('iron', -3.5, 2.55, -3.68, 2, 2, 1)
        b('iron', 1.5, 2.55, -3.68, 2, 2, 1)
        b('hide', -5, 0.1, -2, 10, 9, 5)
    else:
        b('souls' if wraith else 'stole', -3, 0, -2.8, 6, 9, 1)
        b('collar' if not ghost else 'silver', -5, -0.6, -3, 10, 2, 6)
        b('ember' if altar else 'gem', -1, 1, -3.6, 2, 2, 1)
        b(robe, -4.5, 11, -3, 9, 5 if ghost else 9, 6)
        b('banner' if not ghost else 'souls', -2, 11, -3.25, 4, 7 if ghost else 10, 1)
        b('sigil' if not ghost else 'souls', -3, 1, 2.3, 6, 14, 1)
    h = bone('head', (0, 0, 0))
    h(robe, -4, -8, -4, 8, 8, 8)
    h(face, -3, -7, -4.45, 6, 7, 1)
    if butcher:
        h('ivory', -1, -3, -5.3, 2, 4, 2)
        h('ink', -1, 0.1, -5.4, 2, 1, 1)
    if altar:
        h('harness', -5, -8, -4.5, 10, 2, 9)
        h('gold', -1.5, -10.5, -3, 3, 4, 2)
        h('ember', -1, -10, -3.3, 2, 2, 1)
    if kind == 'ancient':
        h('indigo', -4.5, -8.5, -5, 9, 2, 10)
        h('gold', -1, -8, -5.25, 2, 2, 1)
        h('indigo', -3, -9.5, -1, 6, 2, 6)
    if wraith:
        h('shroud', -4.5, -8.4, -5, 9, 2, 10)
        h('shroud', -3, -9.4, -2, 6, 2, 8)
    for s, side in SIDES:
        if butcher or altar:
            horn = bone('horn_'+side, (s*3.6, -6.8, 0), (15, 0, s*(48 if butcher else 25)), 'head')
            horn('horn', -1.5, -5, -1.5, 3, 6, 3)
            if butcher:
                horn('horn', -1, -5, 1, 2, 2, 5)
                horn('horn', -1, -4, 4, 2, 5, 2)
                horn('ivory', -0.5, 0, 3, 1, 2, 2)
            else:
                horn('gold', -1, -6, -1, 2, 2, 2)
                horn('ivory', -0.5, -8, -0.5, 1, 3, 1)
        elif ghost:
            t = bone('wisp_'+side, (s*3.4, -5, -3.6), (10, 0, -s*9), 'head')
            t(robe, -1, -2, -1, 2, 9, 2)
            t('mist', -0.5, 6, -0.5, 1, 4, 1)
            if echo:
                t('silver', -0.5, -6, 0, 1, 5, 1)
        else:
            h('collar', s*3.5-0.5, -7, -4.6, 1, 7, 1)
        arm = bone('arm_'+side, (s*(6.5 if butcher else 6), 1.5, 0), (-11 if not ghost else -39, 0, -s*6))
        arm(robe, -2, -1.5, -2, 4, 10, 4)
        arm(metal, -2.5, 6, -2.5, 5, 2, 5)
        arm('ash' if not ghost else 'mist', -1.5, 8, -1.5, 3, 3, 3)
        if altar or butcher:
            arm('iron' if butcher else 'collar', -2.5, -2, -3, 5, 4, 6)
            arm(metal, -2.5, 1, -3.1, 5, 1, 6)
        if wraith:
            cape = bone('cape_'+side, (s*3, 1, 2), (23, 0, -s*14))
            cape('shroud', -2.5, 0, 0, 5, 15, 1)
            cape('mist', -1.5, 14, 0.1, 3, 4, 1)
            arm('shroud', -2.5, -2, -2.5, 5, 5, 5)
            for i in range(3):
                arm('iron', -1.5+i, 10, -1.5, 1, 3+i%2, 1)
                arm('chain', s*2-0.5, 7+i*3, 1.15, 1, 3, 2)
        if side == 'right' and butcher:
            arm('hide', -0.5, 9, -10, 1, 1, 13)
            arm('gold', -1, 8.5, -4.5, 2, 2, 1)
            arm('cleaver', -0.5, 9, -13, 1, 6, 8)
            arm('silver', -0.5, 14.9, -13, 1, 1, 8)
        if not ghost:
            leg = bone('leg_'+side, (s*2.1, 12, 0))
            leg('hide' if butcher else 'navy', -2, 0, -2, 4, 11, 4)
            leg('hoof', -2, 9, -3, 4, 3, 5)
        else:
            for i in range(3):
                rag = bone('rag_'+side+str(i), (s*(1+1.75*i), 14, 0.11*i), (11, 0, -s*7))
                length = [7, 5, 8][i] - (1 if echo else 0)
                rag(robe, -1, 0, -2, 2, length, 4)
                rag('mist', -0.5, length-1, -1, 1, 2, 2)


# Four-step local ramps are interpolated per texel, with separate trim, eye and textile motifs.
colors = {
    'clay':'461f21 954534 c97b51 ffcd8a', 'patina':'112632 1e555e 4e9988 a1dfc5',
    'snow':'7295bc c3d6e9 f4f6ff ffffff', 'mane':'141b4b 333777 665ec1 95cffe',
    'starlight':'202960 525ec7 8eabff c6ffff', 'plume':'384e98 78adf4 b2e7ff f1fcff',
    'feather':'607fbd a4bdec d8eeff ffffff', 'ear':'9f7796 fbd0cb e8e5ff ffffff',
    'muzzle':'52647f 828aa6 bed1e3 f0e6fd', 'horse_eye':'111a33 213360 258abd 9cffff',
    'harness':'151c4a 373570 823d90 e88ea2', 'gold':'813814 c47a22 ffd55a fffab0',
    'gem':'053864 0c96b0 46f4f5 f5ffff', 'silver':'394d72 7fa2c9 c8edff ffffff',
    'coal':'0e0d20 202135 3b4052 586180', 'ruff':'07071a 141325 28223c 46375c',
    'ash':'211f33 4f4856 7b7282 aaa3a1', 'ink':'050518 0c0912 171626 363243',
    'ivory':'785144 b19171 f7e5ba fff7dc', 'scarlet':'5c1028 9c152c e03326 ff9242',
    'ember':'97111f f9491f ffad22 fff796', 'navy':'08142f 172544 283e63 5b7894',
    'frost':'132b61 245598 328dc6 94eeff', 'ice':'286eb0 5aa6e6 aafaff f6ffff',
    'diamond':'10344a 167d88 46e3dc dbffff',
    'shard':'3cb1d8 72e4ff c5f6ff ffffff', 'hide':'201526 43282a 724135 aa7252',
    'iron':'201929 423748 726878 b9a8a2', 'horn':'271621 51332e 92654b dba376',
    'indigo':'141027 282048 413779 7164a6', 'crimson':'310f23 651730 a32a33 de5442',
    'shroud':'0e1428 1f3047 375569 658a97', 'veil':'101439 253876 4269b2 67c7eb',
    'mist':'2e4c80 398fac 77d3df c9ffff', 'apron':'493034 875c4b bda07a e0c697'
}
ramps = {name:[ImageColor.getrgb('#'+h) for h in ramp.split()] for name,ramp in colors.items()}


# Mirrored 12 x 14 mask panels, read from the brow down.
masks = {
    'skull': ['.bbbbb','bbhhbb','bhbbbb','bbbsbb','sbbbbb','s...sb','..rr..','..yy..','s...sb','bsbsbb','.bbb..','..bb.b','..sb.b','...s.s'],
    'mask': ['.ggbgg','.gbbbg','bgggbb','bbsggb','sbbbbb','.sbbbb','....ss','..cc..','ss...b','bbbsbb','.bgbbs','.bbgbb','..bbgb','...bgg'],
    'idol': ['.ggrrg','.rggrg','ggggrr','sggggr','rssggg','.rrssg','...rr.','.yyy..','g...sg','ggsggg','.grgrg','.sggsg','..grsg','...ggg'],
    'mirror': ['...ccc','..ccch','.ccshh','.ssssc','ss..sc','...ssc','..hh..','.hhc..','....sc','.ssscs','..scsc','..sc.s','...s.c','.....c'],
    'scream': ['..ssss','.ssbbb','ssbbbs','sbbssb','sb...s','s..cc.','..chc.','..cc.s','s...sb','.ssbb.','.sbs..','..bs..','..sb..','...s..']
}
aliases = dict(hound_ear='coal', paw='coal', hoof='navy', belt='hide', collar='crimson',
               chain='iron', cleaver='iron', stole='navy', banner='crimson', sigil='navy', souls='shroud')


def pigment(mat, face, x, y, w, h):
    edge = min(x, w-1-x)
    dy = min(y, h-1-y)
    salt = (x*419 + y*251 + x*y*67 + (x*y)%17*313) % 101
    kind = aliases.get(mat, mat)
    v = 1.25 + (0.83 - y/h)*0.83 + (salt/100-0.5)*0.26
    v += {'top':0.6, 'bottom':-0.58}.get(face, 0)
    if edge == 0: v -= 0.33
    if y == 0: v += 0.36
    if y == h-1: v -= 0.45
    if mat=='diamond':
        if edge==0 or dy==0:v=.1
        elif edge==1 or y==1:v=2.8
        elif (x+y//2)%13<2:v=2.65
        elif h>=14 and y>h*.55:v=1.2 if y%5 else .4
    elif mat in masks:
        kind = 'ink'
        if face == 'north':
            glyph = masks[mat][y][edge]
            kind,v = {'.':('ink',0.5), 's':('ash',1.2), 'h':('silver',3), 'b':('ivory',2.2),
                      'c':('gem',2.3), 'g':('gold',2.1), 'r':('scarlet',1.9), 'y':('ember',2.5)}[glyph]
    elif mat in ('gold','iron','silver','horn','ivory','ice','shard','gem','ember'):
        v += ((x+y//2)%5==0)*0.42 + (x+y<w*0.7)*0.33
        if mat == 'horn': v += 0.44 if y%4==1 else -0.35
        if mat in ('gem','ember','shard'): v += 0.84
    elif mat in ('mane','starlight','indigo','crimson','shroud','veil','ruff','coal','mist'):
        v += ((x+y//5)*7 % 11 - 5)*0.073
        if mat in ('mane','starlight') and salt < 6: kind,v = 'silver',2.9
        if mat in ('indigo','crimson','shroud','veil') and y >= h-3 and h>7:
            kind = 'gold' if mat in ('indigo','crimson') else 'mist'
            v = 1.7 if y==h-2 else 0.7
    elif mat in ('stole','sigil','banner','souls','collar','harness','belt'):
        if edge < 2 or dy == 0:
            kind,v = ('mist' if mat=='souls' else 'gold'),(1.95 if edge==1 else 1.1)
        elif abs(edge-2 - abs(y%9-4)) <= 0 or (y%9==4 and edge==w//2-1):
            kind,v = ('gem' if mat=='souls' else 'gold'),2.2
    elif mat in ('plume','feather'):
        v += 0.38 if edge==1 else -0.38
        if x in (1,2) and y > h-5: kind = 'starlight'
    elif mat == 'horse_eye':
        v = 0.25 if edge==0 or y==0 else 2.25
        if x==1 and y==1: kind,v = 'snow',3
    elif mat == 'muzzle' and face=='north' and edge in (1,2) and y in (2,3):
        kind,v = 'ink',1
    elif mat == 'hound_ear' and edge==1 and y>=2: kind = 'scarlet'
    elif mat in ('paw','hoof') and y>=h-2 and x%2==0:
        kind = 'ivory' if mat=='paw' else 'gold'
    elif mat in ('cleaver','apron'):
        if mat=='apron' and (edge==0 or y==h-2): kind = 'hide'
        if mat=='cleaver' and x in (2,3) and y in (2,3): kind,v = 'ink',0
        elif y > h-2-(x*31%9) or (salt<8 and y>h*0.32):
            kind,v = 'scarlet',0.55+salt/100
    elif mat=='chain':
        v = 2.3 if y%4 in (0,1) else 0.3
    v = min(2.999,max(0,v))
    a,b = ramps[kind][int(v):int(v)+2]
    return tuple(round(i+(j-i)*(v-int(v))) for i,j in zip(a,b)) + (255,)


def paint(armored=False):
    global atlas
    atlas = Image.new('RGBA', (SIZE*PX, SIZE*PX))
    rows = [0]*SIZE
    for key in sorted(tiles, key=lambda k: -(k[1]+k[3])):
        mat,w,h,d = key
        if armored and (mat in ('iron','hoof') or mat=='hide' and w>1 or mat=='apron' and h==14):
            mat='diamond'
        width = 2*(w+d)
        mask = (1 << width)-1
        for v in range(SIZE-h-d+1):
            taken = 0
            for row in rows[v:v+h+d]:
                taken |= row
            u = 0
            while u+width <= SIZE and (taken >> u) & mask:
                u += ((taken >> u) & mask).bit_length()
            if u+width <= SIZE:
                break
        else:
            raise ValueError(key)
        for y in range(v,v+h+d):
            rows[y] |= mask << u
        tiles[key] = u,v
        for face,ox,oy,fw,fh in [('top',d,0,w,d),('bottom',d+w,0,w,d),
                                 ('west',0,d,d,h),('north',d,d,w,h),
                                 ('east',d+w,d,d,h),('south',2*d+w,d,w,h)]:
            for y in range(PX*fh):
                for x in range(PX*fw):
                    atlas.putpixel(((u+ox)*PX+x,(v+oy)*PX+y), pigment(mat,face,x,y,fw*PX,fh*PX))


def build(name):
    tiles.clear()
    bones.clear()
    bone('root', parent=None)
    if name in ANIMALS:
        ANIMALS[name]()
    else:
        humanoid(PEOPLE[name])
    paint()


def floats(values):
    return ', '.join(f'{v:.6g}F' for v in values)


def layer(name):
    from model_surfaces import separate
    lift = separate(bones)
    lines = [f'    public static LayerDefinition {name}() {{', '        MeshDefinition mesh = new MeshDefinition();',
             '        PartDefinition root = mesh.getRoot();']
    parents = {data[0] for data in bones.values()}
    for part,(parent,pos,rot,boxes) in bones.items():
        if not parent: continue
        decl = 'PartDefinition '+part+' = ' if part in parents else ''
        lines.append(f'        {decl}{parent}.addOrReplaceChild("{part}", CubeListBuilder.create()')
        for i,(key,xyz) in enumerate(boxes):
            u,v = tiles[key]
            extra = lift.get((part,i),'')
            lines.append(f'                .texOffs({u}, {v}).addBox({floats(xyz+key[1:])}{extra})')
        lines.append('                , PartPose.offsetAndRotation('+floats(pos+tuple(map(radians,rot)))+'));')
    lines += [f'        return LayerDefinition.create(mesh, {SIZE}, {SIZE});','    }','']
    return '\n'.join(lines).replace(')\n                , PartPose', '),\n                PartPose')


ANIMALS = {'rune_beetle':rune_beetle, 'lamp_keeper':lamp_keeper, 'star_mane_pegasus':pegasus, 'black_mane_hound':hound, 'frost_shell_silverfish':silverfish}
PEOPLE = {'ancient_cultist':'ancient', 'altar_cultist':'altar', 'cultist_echo':'echo',
          'goat_hunter_butcher':'butcher', 'tormented_wraith':'wraith'}


if __name__ == '__main__':
    java = """package com.example.examplemod.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;

// Generated by tools/seven_mobs.py together with the matching texture atlases.
public final class CreatureLayers {
    private CreatureLayers() {}

"""
    for name in [*ANIMALS, *PEOPLE]:
        build(name)
        atlas.save(ASSETS/(name+'.png'))
        if name=='goat_hunter_butcher':
            paint(armored=True)
            atlas.save(ASSETS/'goat_hunter_butcher_diamond.png')
        java += layer(name)+'\n'
        print(name, len(bones), 'bones,', sum(len(b[3]) for b in bones.values()), 'boxes')
    (MODEL/'CreatureLayers.java').write_text(java+'}\n', encoding='utf8')
    Image.new('RGBA', (4,4), 'white').save(ASSETS/'spell_white.png')

