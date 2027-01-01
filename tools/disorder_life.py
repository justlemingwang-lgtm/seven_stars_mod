"""Deterministic UV palettes, animated mirage blocks, worldgen and loot for the island habitats."""
from pathlib import Path
import json, math, struct, zlib
from island_costumes import make
ROOT=Path(__file__).resolve().parents[1]/'src/main/resources'
a=ROOT/'assets/sevenstars'
d=ROOT/'data/sevenstars'
def get(f):
    return json.loads(f.read_text(encoding='utf8'))
def put(f,v):
    f.parent.mkdir(parents=True,exist_ok=True)
    f.write_text(json.dumps(v,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
def sprite(path,w,h,brush):
    def chunk(n,v):
        return struct.pack('>I',len(v))+n+v+struct.pack('>I',zlib.crc32(n+v))
    def pixel(x,y):
        v=brush(x,y)
        if v==None:return bytes(4)
        if isinstance(v,str):v=bytes.fromhex(v)
        return bytes(v)+b'\xff'
    raw=b''.join(b'\0'+b''.join(pixel(x,y) for x in range(w)) for y in range(h))
    f=a/('textures/'+path+'.png')
    f.parent.mkdir(parents=True,exist_ok=True)
    f.write_bytes(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>2I5B',w,h,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(raw,9))+chunk(b'IEND',b''))
def shade(c,n):
    return [max(0,min(255,x+n)) for x in bytes.fromhex(c)]
mobs={
 'sky_whale':('渡空鲸','Drift Whale','475f86 526f9b e4dbbd 212f49 80c3c9 ffe8ac 85af79 c4b28f'),
 'reverse_rain_fish':('逆雨鱼','Rainclimber','408aa1 70ada9 f1deb3 1b465a e0a051 fff9cf 74898b ccac85'),
 'hanging_ape':('倒悬猿','Hanging Monkey','ba8353 896346 fed2a4 412c27 e8bb83 fcf6de 7c553e 85532b'),
 'ghost':('鬼魂','Ghost','95c4bf 6da6ae b4d8c8 233750 68ada8 eaffcd 709dbe 50828f'),
 'burning_ghost':('灼燃鬼魂','Burning Ghost','994939 573744 e5a660 3d272c ed803c ffe8a1 a6695c c96937'),
 'ancient_ghost':('远古鬼魂','Ancient Ghost','665782 423d64 a7a8ca 282037 d5a858 99f8ee b7c5a3 705a95'),
 'grave_robber':('掘墓人','Grave Robber','9b906c 635544 b99e71 393433 b99352 fce589 b9bcb1 774f37'),
 'handwalker':('倒立者','Handwalker','acbdb2 768881 e2cbb8 4e505e b8aa85 f2e9d6 c2d5d2 8b7766'),
 'hanging_mage':('倒吊术士','Inverted Sorcerer','6c628e 46425d b08188 2e243f 96c4bd e1ffe7 b5a689 857396')
}
for name,(cn,en,pal) in mobs.items():
    make(name,pal,sprite)
    put(a/f'models/item/{name}_spawn_egg.json',{'parent':'minecraft:item/template_spawn_egg'})
def ns(item):
    return item if ':' in item else 'minecraft:'+item
def pool(n,items):
    entries=[]
    for value in items:
        item,weight,low,high=(value.split('/')+['1']*3)[:4]
        e={'type':'minecraft:item','name':ns(item),'weight':int(weight)}
        if low!='1' or high!='1':
            e['functions']=[{'function':'minecraft:set_count','count':{'type':'minecraft:uniform','min':int(low),'max':int(high)}}]
        entries.append(e)
    return {'rolls':n,'entries':entries}
for key,stock in {
 'burial_offerings':'bone/8/2/5 rotten_flesh/3/1/3 copper_ingot/4/1/6 gold_nugget/5/3/8 emerald/2 sevenstars:qi_crystal_shard/2/1/3 iron_ingot/2/1/3 amethyst_shard/2/2/4',
 'burial_ancient':'echo_shard/2/1/2 diamond/2/1/2 spectral_arrow/4/4/12 gold_ingot/6/2/6 sevenstars:magic_steel/4/1/2 sevenstars:qi_crystal_shard/4/3/8 skull_pottery_sherd/2 soul_lantern/2',
 'robber_cache':'iron_shovel/1 brush/1 torch/5/4/12 cooked_beef/5/2/6 lead/1 gold_ingot/3/2/6 emerald/3/2/4 bone/2/3/9',
 'barracks_archives':'paper/5/5/16 book/4/1/5 emerald/4/2/5 compass/2 clock/1 name_tag/2 fire_charge/2/3/6 sevenstars:qi_crystal_shard/3/2/6',
 'hanging_attic':'scaffolding/3/6/14 honeycomb/3/2/6 cherry_sapling/2/1/3 glow_berries/4/3/12 lead/2 chain/3/3/8 emerald/3/1/4 bundle/1'
}.items():
    put(d/f'loot_tables/chests/{key}.json',{'type':'minecraft:chest','pools':[pool(3 if key.startswith('burial') else 5,stock.split())]})
for key,stock in {'ghost':'bone/2/0/2 sevenstars:qi_crystal_shard/2/1/2','ancient_ghost':'echo_shard/1 amethyst_shard/2/2/5 sevenstars:qi_crystal_shard/3/2/5',
 'burning_ghost':'blaze_powder/3/1/3 charcoal/3/1/4','grave_robber':'emerald/2/1/2 iron_nugget/3/3/6',
 'handwalker':'iron_ingot/1/1/2 iron_nugget/3/2/6','hanging_mage':'glowstone_dust/2/1/3 sevenstars:qi_crystal_shard/3/1/3',
 'reverse_rain_fish':'salmon/1'}.items():
    put(d/f'loot_tables/entities/{key}.json',{'type':'minecraft:entity','pools':[pool(1,stock.split())]})
for key,biome,salt in [('witchfire_maze','witchfire_forest',7382619),('abandoned_graveyard','desolate_isle',9721387)]:
    for category in ['structure','structure_set']:
        template=get(d/f'worldgen/{category}/collapsed_barracks.json')
        if category=='structure':
            template.update(type='sevenstars:'+key,biomes=['sevenstars:'+biome])
        else:
            template['structures'][0]['structure']='sevenstars:'+key
            template['placement']['salt']=salt
        put(d/f'worldgen/{category}/{key}.json',template)
def populations(**groups):
    result={}
    for group,items in groups.items():
        result[group]=[dict(type=ns(k),weight=w,minCount=low,maxCount=high) for k,w,low,high in items]
    return result
meadow=[('cow',9,2,4),('sheep',12,2,4),('chicken',8,2,4),('pig',9,2,3),('rabbit',6,2,3),('fox',3,1,2)]
fish=[('salmon',8,2,4),('cod',6,2,5)]
for name,groups in {
'isle_of_life':populations(creature=meadow,water_ambient=fish),
'reverse_rain':populations(creature=[('frog',10,2,4),('chicken',2,2,3)],water_ambient=fish+[('sevenstars:reverse_rain_fish',17,3,5)],monster=[('sevenstars:handwalker',8,1,2)]),
'inverted_canyon':populations(creature=[('rabbit',8,2,3),('sheep',4,2,3)],monster=[('sevenstars:hanging_mage',7,1,1)]),
'desolate_isle':populations(creature=[('rabbit',6,1,3)]),
'shattered_isles':populations(creature=[('chicken',7,1,3),('rabbit',6,1,2)]),
'witchfire_forest':populations(monster=[('magma_cube',3,1,1),('enderman',1,1,1)])
}.items():
    f=d/f'worldgen/biome/{name}.json'
    biome=get(f);biome['spawners']=groups
    put(f,biome)
for climate,b in [('warm','desolate_isle'),('cold','shattered_isles')]:
    put(ROOT/f'data/minecraft/tags/worldgen/biome/spawns_{climate}_variant_frogs.json',{'replace':False,'values':['sevenstars:'+b]})
blocks={'old_headstone':('风化墓碑','Weathered Headstone'),'witchfire_sigil':('魔焰迷阵法阵','Witchfire Sigil'),
        'mirage_trim':('焰纹','Fire Tracery'),
        'mirage_floor':('幻火地面','Mirage Floor'),'mirage_wall':('幻火之墙','Mirage Wall'),
        'mirage_shift':('易位焰','Shifting Flame'),'mirage_ascent':('升腾焰','Rising Flame'),
        'mirage_return':('归途焰','Returning Flame'),'phantom_trial':('魔火试炼','Witchfire Trial')}
for i,lang in enumerate(['zh_cn','en_us']):
    file=a/f'lang/{lang}.json'
    v=get(file)
    for k,pair in mobs.items():
        v['entity.sevenstars.'+k]=pair[i]
        v['item.sevenstars.'+k+'_spawn_egg']=pair[0]+'刷怪蛋' if i==0 else pair[1]+' Spawn Egg'
    for k,pair in blocks.items(): v['block.sevenstars.'+k]=pair[i]
    for k,pair in {
        'structure.sevenstars.abandoned_graveyard':('荒废墓园','Abandoned Graveyard'),
        'structure.sevenstars.witchfire_maze':('魔焰迷阵','Witchfire Labyrinth'),
        'item.sevenstars.reverse_rain_fish_bucket':('逆雨鱼桶','Bucket of Rainclimber'),
        'effect.sevenstars.inverted_sight':('倒悬视界','Inverted Sight'),
        'message.sevenstars.maze_obstructed':('法阵上方有东西阻挡了幻火','Something obstructs the flames above the sigil')
    }.items(): v[k]=pair[i]
    # Keep the spelling and Unicode escapes of the existing translation entries.
    previous=get(file)
    extra={k:value for k,value in v.items() if k not in previous}
    if extra:
        file.write_text(file.read_text(encoding='utf8').rstrip()[:-1].rstrip()+',\n'+json.dumps(extra,ensure_ascii=False,indent=2)[2:]+'\n',encoding='utf8')

# Pixel routes use the same silhouettes on top, bottom and sides for upside-down visitors.
def flame(name,x,py):
    f,y=divmod(py,16)
    t=2*math.pi*f/16
    dx,dz=abs(x-7.5),abs(y-7.5)
    if name=='witchfire_sigil':
        r=math.hypot(dx,dz)
        if 5.65<r<7.1 or dx+dz<2 or dx+dz==4 or max(dx,dz)==7.5 and min(dx,dz)<1:return 'ffe8a4' if (f+x+y)%8<3 else 'ff9543'
        return '994244' if (dx+dz)%3==0 else '4f2836'
    if name=='mirage_trim':
        if abs(dx-dz)<1 or dx+dz in (6,7):return 'fea962' if (f+x)%8<5 else 'ffe7ab'
        return '852c36' if y%4 else 'af3e3b'
    colors={
      'mirage_wall':'421d39 6d203b bd3441 e8542a ff8d32 ffd371 fff4ac',
      'mirage_floor':'35132c 611e37 842237 a9302b e24d32 f07935 f6bc76',
      'mirage_shift':'30134b 60249a 802dad ac52dc d572ef f491fd fbd4ff',
      'mirage_ascent':'0a3355 185587 197ab0 2faebb 44d7c8 8ffbcf d3ffe4',
      'mirage_return':'172b65 293875 47479c 8566e9 969fff b8daff e4f7ff',
      'phantom_trial':'69203e 982144 bc4036 e67e2d e6a233 ffdf70 ffffee'
    }[name].split()
    u=(x+int(1.55*math.sin(y*.44-t*2+math.sin(x*.7))))%16
    c=math.cos(u*math.pi*.375+t)+.6*math.sin(u*math.pi*.625-t*2)+.4*math.cos(y*.75+t*3+x)
    heat=(y/15)*3.3+1.35*c+1.1
    if name=='mirage_wall':
        if heat<.7 and y>0 and x not in (0,15):return None
        if y>12:heat+=.6
    elif name=='mirage_floor':
        heat=heat*.52+(.7 if dx==7.5 or dz==7.5 else 0)
    else:
        heat*=.52
        if name=='mirage_ascent' and any(k<=y-dx<k+2 for k in (1,7)):return 'f3ffdf'
        if name=='mirage_shift' and (dx+dz in (4,5) or dx+dz==1):return 'ffdbfc'
        if name=='mirage_return' and (5<=math.hypot(dx,dz)<=6.5 or dx<1 or dz<1 and dx<3):return 'e3f7ff'
        if name=='phantom_trial' and (dx+dz in (3,7) or dx==dz):return 'fff3ca'
    return colors[max(0,min(6,round(heat)))]
def shape(lo,hi,tex):
    return {'from':lo,'to':hi,'faces':{face:{'texture':'#'+tex} for face in ['north','south','east','west','up','down']}}
def curtain(band,x,py):
    # Each side contains a single 64 px tall flame spanning four stacked blocks.
    stage,part=divmod(band,4)
    f,y=divmod(py,16)
    t=math.pi*f/8
    v=(15-y+16*part)/64
    u=math.pi*x/8
    hues=['32142d 60233b a42f33 e25128 fc8734 ffbe5d fff2ad',
          '192345 224065 215578 278493 4abaae 8bede3 d2fff4',
          '2d143b 4c2155 713278 984398 e16ba8 fba895 fff5c3'][stage].split()
    wave=u+.55*math.sin(8*v-t)+.12*math.sin(19*v+t*2)
    a=math.sin(wave*2+t)+.44*math.sin(wave*5-t)+.31*math.sin(wave*3+2*t)
    val=1.06-v+.15*a+.09*math.cos(v*25-3*t)
    if val<.06 and v>.8:return None
    if v>.15 and (x*13+int(v*64)-f*4)%61==0:val+=.28
    return hues[max(0,min(6,int(val*5.5)))]
for key in blocks:
    model='sevenstars:block/'+key
    variants={'':{'model':model}}
    if key=='old_headstone':
        variants={'facing='+direction:{'model':model,'y':rot} for direction,rot in [('south',0),('north',180),('west',90),('east',270)]}
        put(a/f'models/item/{key}.json',{'parent':model})
        put(a/f'models/block/{key}.json',{'parent':'minecraft:block/block','textures':{'particle':'minecraft:block/deepslate_bricks','base':'minecraft:block/mossy_stone_bricks','rim':'minecraft:block/polished_deepslate','face':'minecraft:block/chiseled_deepslate','rune':'minecraft:block/weathered_copper'},
          'elements':[shape([1,0,2],[15,3,14],'base'),shape([2,3,4],[14,5,12],'rim'),shape([3,5,5],[13,14,11],'face'),shape([4,14,5],[12,16,11],'rim'),shape([7,7,11],[9,14,11.5],'rune'),shape([5,11,11.5],[11,12,12],'rune')]})
        put(d/f'loot_tables/blocks/{key}.json',{'type':'minecraft:block','pools':[pool(1,['sevenstars:'+key])]})
    elif key=='mirage_wall':
        variants={}
        for band in range(12):
            file=key+'_'+str(band)
            variants['band='+str(band)]={'model':'sevenstars:block/'+file}
            sprite('block/'+file,16,256,lambda x,y:curtain(band,x,y))
            put(a/f'textures/block/{file}.png.mcmeta',{'animation':{'frametime':2,'interpolate':False}})
            put(a/f'models/block/{file}.json',{'parent':'minecraft:block/cube_all','render_type':'minecraft:cutout','textures':{'all':'sevenstars:block/'+file}})
    else:
        sprite('block/'+key,16,256,lambda x,y:flame(key,x,y))
        put(a/f'textures/block/{key}.png.mcmeta',{'animation':{'frametime':2,'interpolate':False}})
        put(a/f'models/block/{key}.json',{'parent':'minecraft:block/cube_all','render_type':'minecraft:cutout','textures':{'all':model}})
    put(a/f'blockstates/{key}.json',{'variants':variants})
sprite('mob_effect/inverted_sight',18,18,lambda x,y: 'b6edd5' if abs(x-8.5)+abs(y-8.5)*1.6<8 and not (abs(x-8.5)<3 and abs(y-8.5)<3) else '947fc9' if x+y in (15,16,17) and 1<x<16 else None)
# Vanilla bucket base, new fish on the second item layer.
sprite('item/rainfish_inlay',16,16,lambda x,y:'edd686' if (x,y) in ((4,8),(5,7),(10,8),(10,9),(11,7),(11,10)) else '236073' if (x,y)==(5,8) else '81dfd8' if 4<=x<10 and 7<=y<=9 else None)
put(a/'models/item/reverse_rain_fish_bucket.json',{'parent':'minecraft:item/generated','textures':{'layer0':'minecraft:item/water_bucket','layer1':'sevenstars:item/rainfish_inlay'}})

