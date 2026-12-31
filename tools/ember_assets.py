"""Pixel patterns for the ember nest. Compiles to Minecraft sprite and model resources."""
from pathlib import Path
import random
import json
from PIL import Image

root=Path(__file__).resolve().parents[1]/'src/main/resources/assets/sevenstars'
def save(name,data):
    f=root/(name+'.json')
    f.parent.mkdir(exist_ok=True,parents=True)
    f.write_text(json.dumps(data,indent=2)+'\n')
colors=['241922','3e2832','63303a','8e3032','ba3e29','e35821','f78329','ffb13d','ffe883','fff8ce',
        '292733','433d49','625565','82727b','b59b88','f4d298']
def rgb(code):
    return tuple(bytes.fromhex(colors[int(code,16)]))+(255,)
def art(surface,x,y,pattern):
    for dy,line in enumerate(pattern.split('/')):
        for dx,c in enumerate(line):
            if c!='.':surface.putpixel((x+dx,y+dy),rgb(c))
def texture(im,name):im.save(root/('textures/'+name+'.png'))
def new(size=16):return Image.new('RGBA',(size,size))
def item(name,pattern):
    im=new()
    rows=pattern.split('/')
    assert max(map(len,rows))<=16 and len(rows)<=16
    art(im,(16-max(map(len,rows)))//2,(16-len(rows))//2,pattern)
    texture(im,'item/'+name)
    save('models/item/'+name,dict(parent='minecraft:item/generated',textures={'layer0':'sevenstars:item/'+name}))
item('red_scale','.......6....../.....66775..../....6544875.../...653334775../..6524234585../.67323432454../.75234323344../.74332332453../.5432342543.../..43234543..../..3234543...../...34543....../....433......./....32........')
item('red_fang','.....ddffee.../....dffeedcc../....ffeeddcb../....feeddcb.../....feddcb..../...feeddb...../...feedd....../..feedc......./..fedc......../.feec........./.fed........../.ed.........../dd............')
item('red_reverse_scale','.......77....../.....675576..../....67533576.../...6753cc3576../..6753c88c3576./..753c8998c357./.873c899998c378/.753c899998c357/..753c8998c357./..6753c88c3576./...6753cc3576../....67533576.../.....675576..../......6776...../.......87......')
item('dragon_clasp','....77776..../..776555677../.76ccbbbcc67./.65c.....c56./.bc...d...cb./.bc..d8d..cb./.bccd878dccb./..cc87878cc../...cc878cc.../....cb8bc..../....dcccd....')
item('dragon_fetter','....cc.dcc..../..dcb.cbadc.../.cba..cb..dc../.db...ccb.cb../..cb...cccb.../...dc.76676.../....c75c557.../...cc6c878c6../..db.6589856../.cb..7658757../.dc..c67576cc./..ccc.bc...cdc/......dc..c..b/.......ccdc.cb/..........ccb.')
item('red_cleaver','.........66...f./........6475.ff./......654375ff../......543255d.../.......432dc6.../.....6542dc657../....6542dc63267./...7542dc4322267/..8754dc33344578/.8764dc36667889./..75dc7588899.../...dc6..8889..../..dc.........../.dc............/dc............../c...............')
h=json.loads((root/'models/item/red_cleaver.json').read_text())
h['parent']='minecraft:item/handheld'
save('models/item/red_cleaver',h)
rng=random.Random(4183)
im=Image.new('RGBA',(128,64))
for i,shades in enumerate(['2345','3456','567e','0abc','0123','cdef','6789','1234','2346','0579','abde','4568']):
    for y in range(16):
        for x in range(32):
            n=((x+2*(y//4))%4)
            v=(y%4)-(n in (1,2))
            shade=0 if v<0 else 3 if v==2 else 2 if rng.random()<.57 else 1
            if i in (3,5,10,11):shade=(x//2+y//6)%4
            if i==9:shade=3 if x%8 in (3,4) else 1 if y%8 in (3,4,5) else 0
            if i==7:shade=2 if x%4==0 else 1 if (x+y)%4 else 0
            im.putpixel((i%4*32+x,i//4*16+y),rgb(shades[shade]))
texture(im,'entity/red_dragon')
for index,name in enumerate(('dragon_sentinel','plated_sentry','flame_magus','flame_novice')):
    im=new(64)
    a,b,c,d=['2345','abcd','1234','3456'][index]
    for x,y,w,h in ((0,0,32,16),(0,16,16,16),(16,16,24,16),(40,16,16,16)):
        for u in range(w):
            for v in range(h):
                col=rng.choice([a,b,b,c]) if v%4 else d
                if y==16 and v>=13:col=rng.choice('aab1')
                if x==40 and v in (6,7,12):col='6' if u%3 else '7'
                im.putpixel((x+u,y+v),rgb(col))
    art(im,8,8,['33465433/44377344/23011032/07900970/13566531/13354331/21211212/12122121',
        'bbcddcbb/ccdeedcc/aba77aba/a000000a/b770077b/cabccbac/babccbab/abccccba',
        '23377332/32388323/31077013/10700701/07800870/10233201/21011012/32100123',
        '34566543/45233254/54111145/31122113/26822862/31233213/33122133/24333342'][index])
    art(im,20,20,'6b....b6/.761167./..6776../...88.../..6886../.67bb76./..6776../...66.../cc6776cc/bb6886bb/..6776../...66...')
    if index==1:art(im,40,8,'..7cc7../.7cddc7./.c....c./cc....cc/c......c/c......c/cc....cc/.cc..cc.')
    if index==2:art(im,40,8,'7..88..7/67.77.76/567..765/..6776../........')
    texture(im,'entity/'+name)
for name in ('red_dragon','red_whelp','plated_sentry','dragon_sentinel','flame_magus','flame_novice'):
    save('models/item/'+name+'_spawn_egg',dict(parent='minecraft:item/template_spawn_egg'))

# A separate, sparse scratch mask over the clay supplied by the active resource pack.
sides=('up','down','west','east','north','south')
for i in range(4):
    mask=new()
    marks=[(2,4),(11,2),(7,11),(13,13),(4,8),(9,6),(6,3),(3,13),(11,10),(1,8),(6,7),(9,9)]
    for x,y in marks[:3+i*3]:
        mask.putpixel((x,y),(129,138,151,255))
        mask.putpixel((x+1,y),(144,153,167,255))
        mask.putpixel((x+1,y+1),(177,187,201,255))
    texture(mask,'block/clay_flecks_'+str(i))
    name='suspicious_clay'+('_'+str(i) if i else '')
    layers=[]
    for key,offset in [('clay',0),('marks',.01)]:
        layers.append({'from':[-offset]*3,'to':[16+offset]*3,'faces':{s:dict(uv=[0,0,16,16],texture='#'+key,cullface=s) for s in sides}})
    save('models/block/'+name,dict(parent='minecraft:block/block',render_type='minecraft:cutout',
        textures=dict(clay='minecraft:block/clay',particle='#clay',marks='sevenstars:block/clay_flecks_'+str(i)),elements=layers))

for name in ('charred_netherrack','ash_soul_sand','dragon_altar','flame_maw','hammer_trap','ember_grate','ember_valve'):
    ground=name in ('charred_netherrack','ash_soul_sand')
    for lit in range(1 if ground else 2):
        im=new()
        for y in range(16):
            for x in range(16):
                if ground:
                    base=(rng.choice([52,56,61,64,67,74]) if name.startswith('ash') else rng.choice([46,52,59,63,71,75]))
                    rgb0=(base+12,base+3,base,255) if name.startswith('ash') else (base+9,base-13,base-11,255)
                    im.putpixel((x,y),rgb0)
                else:
                    k='abbbc'[rng.randrange(5)]
                    if min(x,15-x,y,15-y)==0:k='c' if x+y<16 else 'a'
                    if x in (1,14) and y in (1,14):k='e'
                    im.putpixel((x,y),rgb(k))
        if ground:
            if name.startswith('ash'):
                for x,y in ((1,2),(7,0),(9,9),(1,10)):
                    art(im,x,y,'..ccc./.cbabc/.b0b0b/.cbbbc/..aba.')
            else:
                for x,y in ((1,1),(10,8),(4,11)):
                    art(im,x,y,'..1a./.1211/11..a/2....')
        else:
            pattern={'flame_maw':'67......76/567....765/.057..750./.076..670./..000000../.00666600./.06788760./..788887..',
                     'dragon_altar':'6...77...6/76.7667.67/6766006676/.76088067./..078870../..078870../.76088067./6766006676/76.7667.67/6...77...6',
                     'hammer_trap':'cccccccccc/ccdeeeedcc/cdeeeeeedc/ccdeeeedcc/aaaaccaaaa/...bccb.../...bccb.../...bccb.../...cddc...',
                     'ember_grate':'c00c00c00c/c55c55c55c/c66c66c66c/c77c77c77c/c88c88c88c/c77c77c77c/c66c66c66c/c55c55c55c/c00c00c00c',
                     'ember_valve':'...6666.../..76cc67../.67.cc.76./66..cc..66/6ccc88ccc6/6ccc88ccc6/66..cc..66/.67.cc.76./..76cc67../...6666...'}[name]
            art(im,3,3,pattern if lit else pattern.translate(str.maketrans('5678','2346')))
        path=name+('_lit' if lit else '')
        texture(im,'block/'+path)
        save('models/block/'+path,dict(parent='minecraft:block/cube_all',textures={'all':'sevenstars:block/'+path}))
    if ground or name=='dragon_altar':
        variants={'':dict(model='sevenstars:block/'+name)}
    else:
        variants={f'facing={face},power={s}':dict(model='sevenstars:block/'+name+('_lit' if s==1 else ''),y=y)
                  for n,face in enumerate(('north','east','south','west')) for s in range(16) for y in [n*90]}
    save('blockstates/'+name,dict(variants=variants))
    save('models/item/'+name,dict(parent='sevenstars:block/'+name))
