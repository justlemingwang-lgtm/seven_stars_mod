"""Draw the forge tiles, UI sprites and armor panels, then emit their Minecraft definitions."""
from pathlib import Path
import json,random,zlib,struct
root=Path(__file__).resolve().parents[1]/'src/main/resources'
a=root/'assets/sevenstars'
d=root/'data/sevenstars'
def put(file,obj):
    file.parent.mkdir(parents=True,exist_ok=True)
    file.write_text(json.dumps(obj,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
def png(path,rows):
    w,h=len(rows[0]),len(rows)
    def chunk(key,v):
        return struct.pack('>I',len(v))+key+v+struct.pack('>I',zlib.crc32(key+v))
    raw=b''.join(b'\0'+b''.join(bytes.fromhex(c)+b'\xff' if c else bytes(4) for c in row) for row in rows)
    target=a/('textures/'+path+'.png')
    target.parent.mkdir(parents=True,exist_ok=True)
    target.write_bytes(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>2I5B',w,h,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(raw,9))+chunk(b'IEND',b''))
pal=dict(zip('123456789abcdefg','25273d 363750 4d4a69 635777 978aa4 805344 b3774c e1b567 f7df9d 235365 418686 81c7c1 d0f9ee b66c6b 804564 f19461'.split()))
def stamp(im,x,y,pattern):
    for j,line in enumerate(pattern.split('/')):
        for i,key in enumerate(line):
            if key!='.':im[y+j][x+i]=pal[key]
def panel(im,x,y,w,h,color):
    for j in range(h):
        for i in range(w):im[y+j][x+i]=pal[color]
def sprite(name,design):
    im=[[None]*16 for _ in range(16)]
    w,h=max(map(len,design.split('/'))),len(design.split('/'))
    assert w<=16 and h<=16,(name,w,h)
    stamp(im,(16-w)//2,(16-h)//2,design)
    png(name,im)
    if name.startswith('item/'):
        put(a/('models/'+name+'.json'),dict(parent='minecraft:item/generated',textures={'layer0':'sevenstars:'+name}))
icons={
'archmage_helmet':'.........98/........9843/.......85431/......543321/.....534321/....4333321/...98bbbbba7/..877acdca766/..6543aca3221/.986433b32176/987755444334776/..3222111222',
'archmage_chestplate':'..55......54/.bc48....84ba/dc3478..8734ca/bba349bb943aba/343.4bdb44.322/222.3aca32.111/....328722/....43b722/....897786/...438cc722/...438ba322/...8a3a32b7/..8c33222ac6/.7a432..323b6/.8762....2766',
'archmage_leggings':'898887778876/4388cccc8762/433bbddba321/a333abb3222a/b8322..2237b/3c822..227b2/43872..27822/44322..33222/43322..33221/77876..77876/3bca2..3bca2/33b22..33b22/32221..32221/22111..22111',
'archmage_boots':'.89876..89876/.3bca2..3bca2/.43b32..43b32/.34322..34322/.84322..84322/87b322..87b322/54acb2..54acb2/878776..878776/211111..211111',
'scroll_page_2':'..888888877/.89999999876/8999b99b9876/78abbbbbba76/7899a99a9876/7899a99a9876/7899a99a9876/7899a99a9876/789bbbbbb876/78889bb89876/78999cd99876/788887777776/.6666666666',
'resistance_core':'......8/.....898/..8.8c7c7.8/.87bbcaacb78/..7bdabacb7/.8bca8c8acb7/89dabc9cbaac8/.7bca8c8acb7/..7bcabacb7/.876bcaacb67/..7.7c7c7.7/.....676/......6',
'fourfold_armor':'..8...5745...8/..98783333787/..388a8dc8873/...33bb1ba22/.889.31a12.788/9cb340771343bc8/bbab88bdb88bbaa/24a.448c233.a32/.72.3988723.76/...ab443223a/..78344323276/..74332.22276/..8762...2766/...4b2...2a2/..7b831.138a6/..97661.16676'.replace('340','343'),
'witchfire_icon':'.......d/......cb/.....cba...c/....cbaa..bc/..8.baa4.acb/..f.a443caba/.bf744244ba/.ce433bc344a/caa32bcdba4a/ba43acddca32/aa43bdddb321/.a32acdc322/.1322ab3221/...11111'
}
for name,art in icons.items():sprite('item/'+name,art)
sprite('mob_effect/fragile','..ee..ee/.efgeeege/egffeegege/efee1gffee/.ee1eeeee/..ee1eee/...1eee/...1ee/....e')
for layer in (1,2):
    im=[[None]*64 for _ in range(32)]
    def weave(x,y,w,h):
        for j in range(h):
            for i in range(w):
                im[y+j][x+i]=pal['23444323'[(i+(j//3)%2)%8]]
        for j in range(h-3,h):panel(im,x,y+j,w,1,'a72'[j-h+3])
        for i in range(1,w,4):stamp(im,x+i,y+h-3,'b/8')
    if layer==1:
        weave(0,0,32,16)
        panel(im,0,9,32,1,'8')
        for y in range(11,16):im[y][8:16]=[None]*8
        stamp(im,9,8,'77bb77/8bccb8/.9dd9./..cc..')
        weave(40,16,16,16)
        panel(im,40,21,16,1,'7')
        stamp(im,44,20,'8998/acca/.bb./.78./..8')
    weave(0,16,16,16);weave(16,16,24,16)
    stamp(im,20,20,'98....89/.87..78./.ab88ba./..bccb../..adca../...bb.../...78.../...87.../778cc877/.77ba77.')
    stamp(im,32,20,'...77.../..7cc7../.7caab7./7ca88ab7/.7baab7./..7bb7../...87.../...cc.../..c..b..')
    stamp(im,4,24,'8..8/.cc./.ba./.88./7777/4bc3/7ab6')
    png('models/armor/archmage_layer_'+str(layer),im)
# Sixteen hand-directed material cells. One tile spans one face, whatever the angle of the part.
atlas=[[None]*64 for _ in range(64)]
for n in range(16):
    def pixel(x,y):
        noise=((x*5+y*17+x*y*3)%23)-11
        t=244+noise
        edge=min(x,15-x,y,15-y)
        if n==1:t=176+noise+(35 if edge==1 else 12 if edge==0 else 45 if (x+y)//3%5==1 else 20)
        if n==2:t=134+noise+(94 if edge in (1,2) else 64 if edge==0 or (x//3+y//3)%3==0 else 32)
        if n==3:t=147+noise+(78 if y%5==0 else 54 if (x+y//4*2)%6<=1 else 21)
        if n==4:t=176+noise+(64 if (x//3+y//2)%3==0 or y<3 else 18)
        if n==5:t=155+noise+(81 if abs(x-7.5)+abs(y-7.5) in (3,4,7,8) or edge==0 else 31)
        if n==6:t=137+noise+(81 if (x+y//3)%6==0 else 55 if (y//2+x//2)%4==2 else 28)
        if n in (7,8,9,10):
            k=[0,2,5,3,8,7,9,13,6,9,5,11,8,5,2,1][(x+n*3)%16]
            if 15-y>k+1:return None
            t=152+min(92,y*6)+noise
        if n==11:t=225+noise if edge or y<3 else 146
        return ('%02x'%min(255,t))*3
    for y in range(16):
        for x in range(16):atlas[16*(n//4)+y][16*(n%4)+x]=pixel(x,y)
png('entity/disorder_arms',atlas)
side=[[pal['42332'[(x+2*y)%5]] for x in range(16)] for y in range(16)]
for n in (0,3,12,15):panel(side,0,n,16,1,'7' if n%3==0 else '2')
stamp(side,3,4,'8...cc...8/.8.bddb.8./..bccccb../.acb77bca./.acb77bca./..bccccb../.7.bccb.7./7...bb...7')
png('block/sealed_anvil_side',side)
top=[[pal['2334'[(x+2*y)%4]] for x in range(16)] for y in range(16)]
for x in range(16):
    for y in range(16):
        u,v=abs(x-7.5),abs(y-7.5)
        if max(u,v)==7.5:top[y][x]=pal['7']
        if max(u,v)==5.5 or u+v==6:top[y][x]=pal['b']
        if u==v and u>2:top[y][x]=pal['8']
        if u+v<=3:top[y][x]=pal['d' if u==v else '9']
png('block/sealed_anvil_top',top)
put(a/'models/block/sealed_anvil.json',{'parent':'minecraft:block/cube_bottom_top','textures':{'bottom':'minecraft:block/polished_deepslate','top':'sevenstars:block/sealed_anvil_top','side':'sevenstars:block/sealed_anvil_side'}})
put(a/'blockstates/sealed_anvil.json',{'variants':{'':{'model':'sevenstars:block/sealed_anvil'}}})
for name in ['fourfold_armor','flame_incarnate']:
    put(a/('models/item/'+name+'_spawn_egg.json'),{'parent':'minecraft:item/template_spawn_egg'})
put(d/'recipes/extend_scroll_2.json',{'type':'sevenstars:extend_scroll'})
for part in ['helmet','chestplate','leggings','boots']:
    put(d/('recipes/archmage_'+part+'.json'),{'type':'minecraft:smithing_transform','template':{'item':'sevenstars:resistance_core'},
        'base':{'item':'sevenstars:mage_'+part},'addition':{'item':'sevenstars:solar_ingot'},'result':{'item':'sevenstars:archmage_'+part}})
put(d/'worldgen/structure/sealed_foundry.json',{'type':'sevenstars:sealed_foundry','biomes':['sevenstars:reverse_rain'],'step':'surface_structures','spawn_overrides':{}})
put(d/'worldgen/structure_set/sealed_foundry.json',{'structures':[{'structure':'sevenstars:sealed_foundry','weight':1}],
    'placement':{'type':'minecraft:random_spread','locate_offset':[8,0,8],'spacing':3,'separation':2,'salt':7382621}})
def loot(name,entries):
    records=[{'type':'minecraft:item','weight':w,'name':i,'functions':[{'function':'minecraft:set_count','count':{'type':'minecraft:uniform','min':lo,'max':hi}}]} for i,w,lo,hi in entries]
    put(d/('loot_tables/chests/foundry_'+name+'.json'),{'type':'minecraft:chest','pools':[{'rolls':{'type':'minecraft:uniform','min':3,'max':5},'entries':records}]})
loot('crate',[('minecraft:copper_ingot',9,5,15),('minecraft:chain',6,2,6),('minecraft:iron_ingot',7,4,12),('sevenstars:magic_steel',4,1,3),('sevenstars:solar_ingot',2,1,2),('minecraft:diamond',2,1,3)])
loot('archive',[('minecraft:emerald',9,4,12),('minecraft:echo_shard',4,1,2),('minecraft:experience_bottle',9,3,9),('sevenstars:ancient_cloth',6,1,4),('sevenstars:qi_crystal_shard',8,3,11),('minecraft:enchanted_golden_apple',1,1,1)])
