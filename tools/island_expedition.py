"""Rebuild the foundry and island material pack. Uses Forge's local 1.20.1 client only
to enumerate palette keys. Models reference the player's Minecraft sprites at runtime."""
import io, json, zipfile
from pathlib import Path
from PIL import Image, ImageDraw

root=Path(__file__).resolve().parents[1]/'src/main/resources'
a=root/'assets/sevenstars'
d=root/'data/sevenstars'
m,s='minecraft:','sevenstars:'
def read(p):return json.loads(p.read_text(encoding='utf-8'))
def out(path,obj):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(obj,indent=2,ensure_ascii=False)+'\n',encoding='utf-8')
def sprite(name,img):
    p=a/'textures'/(name+'.png')
    p.parent.mkdir(parents=True,exist_ok=True)
    img.save(p)
def item(name,base,held=False):
    out(a/'models/item'/(name+'.json'),dict(parent=m+'item/'+('handheld' if held else 'generated'),textures=dict(layer0=base)))
def block(name,model,axis=False,cross=False):
    ref=s+'block/'+name
    directions={'':dict(model=ref)} if not axis else {
        'axis=y':dict(model=ref),'axis=x':dict(model=ref,x=90,y=90),'axis=z':dict(model=ref,x=90)}
    out(a/'blockstates'/(name+'.json'),dict(variants=directions))
    out(a/'models/block'/(name+'.json'),model)
    if cross:item(name,model['textures']['cross'])
    else:out(a/'models/item'/(name+'.json'),dict(parent=ref))

# Metal variants keep every sprite's original pixels and handle colours.
jar=zipfile.ZipFile(Path.home()/'.gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client.jar')
atlas=a.parent/'minecraft/atlases/blocks.json'
sources=read(atlas)
sources['sources']=[v for v in sources['sources'] if not v.get('palette_key','').startswith(s+'palettes/isles_')]
def rgb(h):return tuple(bytes.fromhex(h))
silver='394366 52618e 788eb9 97bfd5 b1dfeb d7f3f5 f4ffff'.split()
def grade(color,t):
    stop=t*(len(color)-1)
    i=min(len(color)-2,int(stop))
    return tuple(round(l+(r-l)*(stop-i)) for l,r in zip(rgb(color[i]),rgb(color[i+1])))
def palette(name,src,pal,keep=lambda c:True):
    keys=set()
    for tex in src:
        im=Image.open(io.BytesIO(jar.read('assets/minecraft/textures/'+tex+'.png'))).convert('RGBA')
        keys.update(c[:3] for c in im.getdata() if c[3] and keep(c))
    keys=sorted(keys,key=lambda c:(sum(c),c))
    base='palettes/isles_'+name
    for suffix,colors in [('_key',keys),('',[grade(pal,i/(len(keys)-1)) for i in range(len(keys))])]:
        img=Image.new('RGB',(len(keys),1))
        img.putdata(colors)
        sprite(base+suffix,img)
    sources['sources'].append(dict(type=m+'paletted_permutations',textures=[m+tex for tex in src],
        palette_key=s+base+'_key',permutations={'sevenstars_mithril':s+base}))
tools=['sword','pickaxe','axe','shovel','hoe']
armor=['helmet','chestplate','leggings','boots']
palette('tools',['item/iron_'+k for k in tools+armor+['ingot','nugget']],silver,lambda c:c[0]==c[1])
palette('metal',['block/iron_block'],'6479a0 a1c0d8 b9dfed d6f2f7 f2ffff'.split())
palette('ore',['block/iron_ore','block/deepslate_iron_ore'],'414365 50698d 7babc0 a1deef e2ffff'.split(),lambda c:c[0]>c[2]+10)
palette('raw',['item/raw_iron','block/raw_iron_block'],silver)
palette('relic',['block/ancient_debris_top','block/ancient_debris_side','item/netherite_scrap'],
    '211b30 332538 51365d 624373 806284 9e838d e4bd83'.split())
out(atlas,sources)
def alt(tex):return m+tex+'_sevenstars_mithril'
for k in tools+armor+['ingot','nugget']:
    item('mithril_'+k,alt('item/iron_'+k),k in tools)
item('raw_mithril',alt('item/raw_iron'))
item('disorder_scrap',alt('item/netherite_scrap'))
rocks=['mithril_ore','deepslate_mithril_ore','raw_mithril_block','mithril_block']
for k in rocks:
    block(k,dict(parent=m+'block/cube_all',textures=dict(all=alt('block/'+k.replace('mithril','iron')))))
block('disorder_debris',dict(parent=m+'block/cube_column',textures=dict(
    end=alt('block/ancient_debris_top'),side=alt('block/ancient_debris_side'))))

# Original armour layer, with engraved seams, bevelled plates and cuffs on the standard biped UV.
for part in [1,2]:
    im=Image.new('RGBA',(64,32))
    draw=ImageDraw.Draw(im)
    def panel(x,y,w,h,slot):
        def area(x0,y0,x1,y1,n):
            draw.rectangle((x+x0,y+y0,x+x1,y+y1),fill='#'+silver[n])
        area(0,0,w-1,h-1,1)
        area(1,1,w-2,h-2,3)
        area(1,0,w-2,0,4)
        if h>=5:
            area(1,2,1,h-3,4)
            area(w-2,2,w-2,h-3,2)
        area(1,1,w-2,1,5)
        if slot=='head':
            area(1,4,6,7,0)
            draw.rectangle((x+1,y+4,x+6,y+7),fill=(0,0,0,0))
            area(3,2,4,3,1);area(3,2,3,2,6)
        if slot=='torso':
            for i in range(4):
                area(i,3+i,7-i,3+i,1)
                area(i,2+i,7-i,2+i,4)
            area(3,4,4,5,6);area(1,9,6,9,1)
        if slot=='limb':
            area(0,4,w-1,4,1);area(0,5,w-1,5,2)
            area(1,h-2,w-2,h-2,5)
    def uv(x,y,w,h,z,typ):
        for xx in [x+z,x+z+w]:panel(xx,y,w,z,'top')
        for xx,ww in [(x,z),(x+z,w),(x+z+w,z),(x+z+w+z,w)]:
            panel(xx,y+z,ww,h,typ if xx==x+z or typ=='limb' else 'side')
    if part==1:
        uv(0,0,8,8,8,'head');uv(16,16,8,12,4,'torso')
        uv(40,16,4,7,4,'limb');uv(0,16,4,12,4,'limb')
        draw.rectangle((0,20,15,25),fill=(0,0,0,0))
    else:
        uv(0,16,4,12,4,'limb')
        draw.rectangle((16,28,39,31),fill='#52618e')
        draw.rectangle((23,29,24,30),fill='#d7f3f5')
    sprite('models/armor/mithril_layer_'+str(part),im)

# Tile each exposed face in UV space. No adjacent or overlapping internal faces.
def quilt(kind,variant):
    leafy=kind=='leaves'
    planks=kind=='planks'
    woods=['oak','birch','spruce','cherry','mangrove','acacia']
    leaves=['oak_leaves','spruce_leaves','birch_leaves','cherry_leaves','flowering_azalea_leaves','azalea_leaves']
    elements=[]
    textures={}
    parts=[(0,0,6,8),(6,0,16,5),(6,5,11,12),(11,5,16,12),(0,8,6,16),(6,12,16,16)]
    if leafy:parts=[(0,0,9,6),(9,0,16,6),(0,6,6,11),(6,6,16,11),(0,11,10,16),(10,11,16,16)]
    if planks:parts=[(0,0,16,4),(0,4,10,8),(10,4,16,8),(0,8,16,12),(0,12,5,16),(5,12,16,16)]
    for f,side in enumerate(('south','east','north','west','up','down')):
        top=f>=4 and not (planks or leafy)
        for j,(u,v,r,b) in enumerate(parts):
            k=(j*5+f*2+variant*5)%6
            if variant&1:u,r=16-r,16-u
            if variant&2:v,b=16-b,16-v
            ident=('t' if top else 'f')+str(k)
            tex=leaves[k] if leafy else ('stripped_' if kind=='stripped' else '')+woods[k]+('_planks' if planks else '_log')+('_top' if top else '')
            textures[ident]=m+'block/'+tex
            lo,hi=[([u,16-b,15],[r,16-v,16]),([15,16-b,16-r],[16,16-v,16-u]),
                   ([16-r,16-b,0],[16-u,16-v,1]),([0,16-b,u],[1,16-v,r]),
                   ([u,15,v],[r,16,b]),([u,0,16-b],[r,1,16-v])][f]
            face=dict(uv=[u,v,r,b],texture='#'+ident,cullface=side)
            if leafy and k<3:face['tintindex']=k
            elements.append({'from':lo,'to':hi,'faces':{side:face}})
    textures['particle']='#f4' if leafy else '#f0'
    model=dict(parent=m+'block/block',textures=textures,elements=elements)
    if leafy:model['render_type']=m+'cutout_mipped'
    return model
for name,k in [('disorder_log','log'),('stripped_disorder_log','stripped'),('disorder_planks','planks'),('disorder_leaves','leaves')]:
    block(name,quilt(k,0),k in ('log','stripped'))
    # Different blocks in one crown should not all show the pink patch in the same corner.
    if k!='planks':
        state=a/'blockstates'/(name+'.json')
        variants=read(state)['variants']
        options=[dict(model=s+'block/'+name)]
        for n in range(1,4 if k=='leaves' else 3):
            ref=name+'_'+str(n)
            out(a/'models/block'/(ref+'.json'),quilt(k,n))
            options.append(dict(model=s+'block/'+ref))
        for axis,old in variants.items():
            variants[axis]=[{**old,**v} for v in options]
        out(state,dict(variants=variants))
sap=Image.new('RGBA',(16,16))
for y,line in enumerate([
'        32','       3432','   1  23312','  121  21   65',' 12311 7   5656',' 1121  78 5565','    7  78  55','   997 78 7','  9a997787  43',
'  999  77 34342','       78  322','     567877','    565788','     5578','       87','      8788']):
    for x,v in enumerate(line):
        if v!=' ':sap.putpixel((x,y),rgb(['','386840','6d9639','99bd4c','ccde78','c16b83','f2b6c1','745039','be9b74','377562','76bc83'][int(v,16)])+(255,))
sprite('block/disorder_sapling',sap)
block('disorder_sapling',dict(parent=m+'block/cross',textures=dict(cross=s+'block/disorder_sapling'),render_type=m+'cutout'),cross=True)
g=Image.open(a/'textures/item/river_gourd.png').convert('RGBA')
for y in range(16):
    for x in range(16):
        r,b,c,alpha=g.getpixel((x,y))
        if alpha:g.putpixel((x,y),grade('39264a 683e86 b16bb7 e2abdb fbf3d8'.split(),(r+b+c)/765)+(alpha,))
for x,y in [(12,3),(12,2),(12,4),(11,3),(13,3),(14,6)]:g.putpixel((x,y),(255,231,143,255))
sprite('item/creative_river_gourd',g)
item('creative_river_gourd',s+'item/creative_river_gourd')

# Violet binding and a seven-star brass clasp, for the creative catalogue only.
book=Image.new('RGBA',(16,16))
ink=dict(zip('123456789abc','34294b 51356d 7456a5 b889df 8c5343 de8b41 f8cf68 fff8d1 5488a8 88ebed c4acad f2dec4'.split()))
for y,row in enumerate([
        '          8     ',
        '    557668a857  ',
        '   57843438361  ',
        '  563a33432351  ',
        '  5633933a3261  ',
        '  5723a99a3271  ',
        '  563233393261  ',
        '  55323a933251  ',
        '  5623a3222261  ',
        '  57a332223671  ',
        '  566665566651  ',
        '  51bcccccbb11  ',
        '  5cccbb5bccb1  ',
        '  16bbb61bbb51  ',
        '   1555511551   ']):
    for x,key in enumerate(row):
        if key in ink:book.putpixel((x,y),rgb(ink[key])+(255,))
sprite('item/creative_seven_stars_tome',book)
item('creative_seven_stars_tome',s+'item/creative_seven_stars_tome')

def tag(space,tab,key,*values):
    p=d.parent/space/'tags'/tab/(key+'.json')
    table=read(p) if p.exists() else dict(replace=False,values=[])
    for v in values:
        value=v if ':' in v else s+v
        if value not in table['values']:table['values'].append(value)
    out(p,table)
def shared(key,*ids):
    for side in ('items','blocks'):tag('minecraft',side,key,*ids)
logs=['disorder_log','stripped_disorder_log']
for k in ['logs','logs_that_burn']:shared(k,*logs)
for k in ['leaves','saplings','planks']:shared(k,'disorder_sapling' if k=='saplings' else 'disorder_'+k)
for k,ids in [('mineable/pickaxe',rocks+['disorder_debris']),('mineable/axe',logs+['disorder_planks']),
              ('mineable/hoe',['disorder_leaves']),('needs_iron_tool',rocks),('needs_diamond_tool',['disorder_debris'])]:
    tag('minecraft','blocks',k,*ids)
tag('minecraft','blocks','replaceable_by_trees','disorder_leaves')
for category,k,ids in [('ingots','mithril',['mithril_ingot']),('nuggets','mithril',['mithril_nugget']),
                       ('raw_materials','mithril',['raw_mithril']),('ores','mithril',rocks[:2]),
                       ('ores','disorder',['disorder_debris']),('storage_blocks','mithril',['mithril_block']),
                       ('storage_blocks','raw_mithril',['raw_mithril_block'])]:
    for side in (['items','blocks'] if category in ['ores','storage_blocks'] else ['items']):
        tag('forge',side,category+'/'+k,*ids)
        tag('forge',side,category,'#forge:'+category+'/'+k)
for tool in tools:tag('minecraft','items',tool+'s','mithril_'+tool)
for k,name in zip(['stone','deepslate'],rocks):
    for side in ['blocks','items']:tag('forge',side,'ores_in_ground/'+k,name)
def loot(k,*pools):out(d/'loot_tables/blocks'/(k+'.json'),dict(type=m+'block',pools=pools))
def drop(k,**extra):return dict(type=m+'item',name=k if ':' in k else s+k,**extra)
def pool(*entries,**other):return dict(rolls=1,entries=entries,**other)
safe=dict(condition=m+'survives_explosion')
silk=dict(condition=m+'match_tool',predicate=dict(enchantments=[dict(enchantment=m+'silk_touch',levels=dict(min=1))]))
for k in logs+rocks[2:]+['disorder_sapling','disorder_planks','disorder_debris']:
    loot(k,pool(drop(k),conditions=[safe]))
for k in rocks[:2]:
    loot(k,pool(dict(type=m+'alternatives',children=[drop(k,conditions=[silk]),drop('raw_mithril',functions=[
        dict(function=m+'apply_bonus',enchantment=m+'fortune',formula=m+'ore_drops'),dict(function=m+'explosion_decay')])])))
shear=dict(condition=m+'any_of',terms=[silk,dict(condition=m+'match_tool',predicate=dict(items=[m+'shears']))])
def chance(*v):return dict(condition=m+'table_bonus',enchantment=m+'fortune',chances=list(v))
def uniform(lo,hi):return dict(type=m+'uniform',min=lo,max=hi)
def count(lo,hi):return dict(function=m+'set_count',count=uniform(lo,hi))
loot('disorder_leaves',pool(dict(type=m+'alternatives',children=[drop('disorder_leaves',conditions=[shear]),
    drop('disorder_sapling',conditions=[safe,chance(.05,.0625,.0833,.1)])])),
    pool(drop(m+'stick',functions=[count(1,2)]),conditions=[safe,dict(condition=m+'inverted',term=shear),chance(.02,.022,.025,.03,.1)]))
def chest(k,entries):
    out(d/'loot_tables'/('chests/foundry_'+k+'.json'),dict(type=m+'chest',pools=[dict(rolls=uniform(3,5),entries=[
        drop(n,weight=w,**(dict(functions=[count(lo,hi)]) if hi>1 else {})) for n,w,lo,hi in entries])]))
chest('locker',[(m+'cooked_beef',8,3,7),(m+'golden_carrot',4,2,5),(m+'leather',6,2,5),(m+'arrow',7,8,20),
      (m+'iron_leggings',3,1,1),(m+'chain',4,2,6),('mithril_boots',2,1,1),('magic_steel_nugget',5,2,7)])
chest('vault',[('mithril_ingot',9,3,8),(m+'emerald',6,4,9),('magic_steel',5,2,4),('qi_crystal_shard',5,3,7),
      ('solar_ingot',3,1,3),(m+'diamond',3,1,4),('disorder_scrap',1,1,1),('mithril_chestplate',2,1,1)])
def recipe(key_id,typ,**params):out(d/'recipes'/(key_id+'.json'),dict(type=m+typ,**params))
def result(k,n=1):return dict(item=s+k,count=n)
for k in logs:
    recipe('planks_from_'+k,'crafting_shapeless',ingredients=[dict(item=s+k)],result=result('disorder_planks',4))
for k in ['raw_mithril']+rocks[:2]+['disorder_debris']:
    for typ in ('smelting','blasting'):
        recipe(k+'_'+typ,typ,category='misc',ingredient=dict(item=s+k),result=s+('disorder_scrap' if k=='disorder_debris' else 'mithril_ingot'),
            experience=2 if k=='disorder_debris' else .7,cookingtime=100 if typ=='blasting' else 200)
for k,v in [('mithril_nugget','mithril_ingot'),('mithril_ingot','mithril_block'),('raw_mithril','raw_mithril_block')]:
    recipe(v+'_packing','crafting_shaped',pattern=['###']*3,key={'#':dict(item=s+k)},result=result(v))
    recipe(v+'_unpacking','crafting_shapeless',ingredients=[dict(item=s+v)],result=result(k,9))
for k,pattern in zip(tools+armor,[['#','#','I'],['###',' I ',' I '],['##','#I',' I'],['#','I','I'],
                                 ['##',' I',' I'],['###','# #'],['# #','###','###'],['###','# #','# #'],['# #','# #']]):
    key={'#':dict(tag='forge:ingots/mithril')}
    if k in tools:key['I']=dict(item=m+'stick')
    recipe('mithril_'+k,'crafting_shaped',pattern=pattern,key=key,result=result('mithril_'+k))
