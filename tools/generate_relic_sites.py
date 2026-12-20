"""Run python -B tools/generate_relic_sites.py [--check]. No game or world access."""
import json
import sys
from pathlib import Path
from collections import Counter
from generate_sky_arena import tag_string, tag_compound, read_template, write_template, decoded_blocks
from generate_first_star_sites import Site, resource, loot, MOD, DATA, CHECK

# One weighted roll selects a whole bundle. Each resource occurs at most once.
BUNDLES = [('i',37),('d',11),('g',9),('id',12),('ig',22),('dg',5),('idg',4)]
BASIC = {'i':('iron_ingot',32,64),'d':('diamond',12,16),'g':('gold_ingot',16,32)}
KILN = 'riverside_kiln'
SHIP = 'sunken_warship'
CORE = MOD+'bowl_core'
CLAY = MOD+'suspicious_clay'
HULL, RIB, LAMP = [MOD+'sealed_'+k for k in ('hull','rib','lamp')]


def tables():
    assert sum(w for _,w in BUNDLES)==100
    assert [sum(w for code,w in BUNDLES if key in code) for key in 'idg']==[75,32,40]
    entries=[]
    for code,weight in BUNDLES:
        name='chests/kiln/'+code
        resource('loot_tables/'+name,dict(type='minecraft:chest',pools=[loot(*BASIC[c]) for c in code]))
        entries.append(dict(type='minecraft:loot_table',name=MOD+name,weight=weight))
    book=loot('book',chance=.45)
    book['entries'][0]['functions']=[{'function':'minecraft:enchant_randomly'}]
    pools=[dict(rolls=1,entries=entries),loot('ancient_debris',1,3,.09),loot('echo_shard',3,5,.09),
           loot(MOD+'magic_clay',2,4),loot('brush'),loot('bone',2,7,.65),book,loot('gunpowder',1,5,.5),
           loot('paper',3,9,.68),loot('coal',1,4),loot('bricks',2,4)]
    resource('loot_tables/chests/'+KILN,dict(type='minecraft:chest',pools=pools))
    finds=[('spire_armor_trim_smithing_template',2),('coast_armor_trim_smithing_template',7),
           ('wayfinder_armor_trim_smithing_template',6),('angler_pottery_sherd',16),
           ('burn_pottery_sherd',14),('emerald',20),(MOD+'qi_crystal_shard',20),(MOD+'magic_clay',15)]
    choices=[dict(type='minecraft:item',name=k if ':' in k else 'minecraft:'+k,weight=w) for k,w in finds]
    resource('loot_tables/archaeology/kiln',dict(type='minecraft:archaeology',pools=[dict(rolls=1,entries=choices)]))


def ship_loot():
    def stack(name, lo=1, hi=1):
        return loot(name,lo,hi)['entries'][0]
    def enchanted(name, levels):
        return dict(stack(name),functions=[dict(function='minecraft:enchant_with_levels',levels=levels,treasure=False)])
    def pick(*entries):
        return dict(rolls=1,entries=list(entries))

    # Each chest is filled once. Only the trial's per-participant gift is renewable.
    for key,pools in {
        'bow':[loot('iron_ingot',8,16),loot('arrow',16,32),loot('cooked_cod',4,8),
               pick(enchanted('bow',20),enchanted('crossbow',20),stack('golden_apple',1,2))],
        'escort':[loot('gold_ingot',6,12),loot('gunpowder',6,14),loot(MOD+'qi_crystal_shard',2,5),
                  pick(stack('emerald',4,8),stack('diamond',2,4),stack('heart_of_the_sea'))],
        'captain':[loot('diamond',3,6),loot('experience_bottle',8,16),pick(enchanted('book',30)),
                   pick(enchanted('diamond_sword',24),enchanted('diamond_pickaxe',24),
                        stack('coast_armor_trim_smithing_template'),stack('ancient_debris'))]
    }.items():
        resource('loot_tables/chests/warship/'+key,dict(type='minecraft:chest',pools=pools))

    # One independent, weighted tier per clear, then exactly one equally likely entry within it.
    tiers={
        'arms':(45,[enchanted(k,20) for k in ('iron_sword','iron_pickaxe','bow','crossbow')]),
        'supplies':(30,[stack('diamond',2,4),stack('golden_apple',2,3),stack('experience_bottle',12,24),enchanted('book',28)]),
        'diamond':(20,[enchanted('diamond_'+k,26) for k in ('helmet','chestplate','leggings','boots')]),
        'treasure':(5,[stack('totem_of_undying'),stack('enchanted_golden_apple'),stack('ancient_debris',1,2)])
    }
    assert sum(weight for weight,_ in tiers.values())==100
    entries=[]
    for key,(weight,options) in tiers.items():
        path='gameplay/warship/'+key
        resource('loot_tables/'+path,dict(type='minecraft:gift',pools=[pick(*options)]))
        entries.append(dict(type='minecraft:loot_table',name=MOD+path,weight=weight))
    resource('loot_tables/gameplay/warship_trial',dict(type='minecraft:gift',pools=[loot('iron_ingot',6,12),pick(*entries)]))


def worldgen(name,templates,biomes,spacing,salt):
    key=MOD+name
    resource('tags/worldgen/biome/has_structure/'+name,dict(replace=False,values=['minecraft:'+b for b in biomes]))
    resource('tags/worldgen/structure/'+name,dict(replace=False,values=[key]))
    resource('worldgen/structure/'+name,dict(type='minecraft:jigsaw',biomes='#sevenstars:has_structure/'+name,
        step='surface_structures',spawn_overrides={},terrain_adaptation='beard_thin' if name==KILN else 'none',
        start_pool=key,size=1,start_height={'absolute':0},
        project_start_to_heightmap='WORLD_SURFACE_WG' if name==KILN else 'OCEAN_FLOOR_WG',
        max_distance_from_center=64,use_expansion_hack=False))
    resource('worldgen/structure_set/'+name,dict(structures=[dict(structure=key,weight=1)],
        placement=dict(type='minecraft:random_spread',spacing=spacing,separation=spacing//2,salt=salt)))
    resource('worldgen/template_pool/'+name,dict(name=key,fallback='minecraft:empty',
        elements=[dict(weight=1,element=dict(element_type='minecraft:single_pool_element',location=MOD+part,
            processors='minecraft:empty',projection='rigid')) for part in templates]))


def save(name,root):
    path=DATA/'structures'/(name+'.nbt')
    if not CHECK:write_template(path,root)
    saved=read_template(path)
    expected={tuple(row['pos'][1][1]):root['palette'][1][1][row['state'][1]]['Name'][1]
              for row in root['blocks'][1][1]}
    assert expected==decoded_blocks(saved)
    return saved


def kiln():
    s=Site(KILN,19,17,12,742191,[],0)
    s.fill(1,4,1,17,10,14,'air')
    for x in range(1,18):
        for z in range(1,16):
            s.set(x,0,z,s.pick('mud_bricks','packed_mud','gravel','coarse_dirt','clay','terracotta'))
    # Collapsed outer firing chamber with surviving arch, cooling pool and broken flue.
    for x in range(2,11):
        s.fill(x,1,2,x,s.rng.randrange(3,6),2,'bricks')
    for z in range(3,10):
        for x in (2,10):
            s.fill(x,1,z,x,max(1,6-z//2-s.rng.randrange(2)),z,'bricks')
    for x in (3,4,8,9):
        s.fill(x,1,9,x,3,9,'terracotta')
        s.set(x,4,9,'brick_stairs',facing='east' if x<6 else 'west')
    s.fill(4,4,9,8,4,9,'bricks')
    s.fill(5,5,9,7,5,9,'brick_slab')
    s.fill(3,1,3,4,8,4,'bricks')
    for y in (4,7,9):s.fill(3,y,3,4,y,4,'polished_andesite')
    s.set(3,10,4,'brick_slab')
    for x,z in [(4,7),(8,4),(9,5),(5,3),(9,7),(3,6),(3,11),(9,11),(10,12)]:
        s.set(x,1,z,s.pick('brick_slab','granite_slab','red_sandstone_slab'))
    # Two missing bricks in the top ring. The chest supplies replacements.
    s.fill(5,0,5,7,2,7,'bricks')
    s.fill(6,1,6,6,3,6,'air')
    for x in (5,7):
        s.set(x,1,6,MOD+'qi_crystal_bricks')
        s.set(x,2,7,'air')
    s.set(6,1,7,MOD+'magic_kiln',lit='false')
    # Storage shed and a fallen timber beam.
    for x in (12,16):
        for z in (3,8):s.timber(x,z,4,'oak')
    s.fill(13,1,3,15,3,3,'oak_planks')
    s.fill(12,4,3,16,4,3,'oak_log',axis='x')
    s.fill(12,4,8,16,4,8,'oak_log',axis='x')
    s.roof(11,2,17,9,4,'spruce',{(12,6),(11,6),(13,6),(13,7),(12,7),(11,7)})
    s.set(14,3,8,'lantern',hanging='true')
    s.fill(12,1,6,14,1,6,'stripped_spruce_log',axis='x')
    s.set(13,1,4,'crafting_table')
    s.cache(15,4,[])
    s.fill(14,0,11,16,0,13,'water')
    s.fill(13,0,10,17,0,10,'bricks')
    s.fill(12,1,12,12,1,13,'mud_brick_slab')
    digs=[(4,0,12),(5,0,8),(8,0,7),(11,0,10),(14,0,7),(8,0,13)]
    for pos in digs:s.set(*pos,CLAY,dusted='0')
    templates=[]
    for i,core in enumerate(digs):
        name=KILN+'_'+str(i)
        templates.append(name)
        root=s.root()
        for row in root['blocks'][1][1]:
            pos=tuple(row['pos'][1][1])
            if pos in digs:
                find={'id':tag_string(CLAY)}
                if pos==core:
                    find['item']=tag_compound({'id':tag_string(CORE),'Count':(1,1)})
                else:find['LootTable']=tag_string(MOD+'archaeology/kiln')
                row['nbt']=tag_compound(find)
            if pos==(6,1,7):row['nbt']=tag_compound({'id':tag_string(MOD+'magic_kiln')})
        result=save(name,root)
        payload=[b['nbt'] for b in result['blocks'] if 'nbt' in b]
        assert sum(n.get('item')=={'id':CORE,'Count':1} for n in payload)==1
        assert sum(n.get('LootTable')==MOD+'archaeology/kiln' for n in payload)==5
        assert sum(n.get('LootTable')==MOD+'chests/'+KILN for n in payload)==1
        blocks=decoded_blocks(result)
        for x,_,z in digs:assert blocks[x,1,z]=='minecraft:air'
    worldgen(KILN,templates,['river','frozen_river','beach','stony_shore','snowy_beach'],18,82749463)
    print('6 kiln layouts, 1 core and 5 ancillary finds per site, weighted prizes 75/32/40')


def ship():
    ship_loot()
    # Local z increases from the raised ram to the stern. The dry hold keeps the
    # seal's original coordinate system, including the seven-block airlock.
    s=Site(SHIP,43,57,28,89271,[],0)
    s.blocks.clear()
    c,seal=13,36
    wood,beam,red,ash='spruce_planks','dark_oak_log','red_terracotta','polished_blackstone'
    def chain(x,y,z,axis):
        s.set(x,y,z,'chain',axis=axis,waterlogged='true')
    def slab(x,y,z,kind='dark_oak',top=False):
        s.set(x,y,z,kind+'_slab',type='top' if top else 'bottom',waterlogged='true')
    def timber(x,y,z,X,Y,Z):
        s.fill(x,y,z,X,Y,Z,beam,axis='x' if X>x else 'z' if Z>z else 'y')
    def breadth(z):
        return min(12, (z+1)*3//4, (57-z)*2//3+2)
    def sheer(z):
        return max(0, (14-z)//3, (z-42)//4)
    # The keel is narrow and the topsides flare; every underwater air cell
    # is enclosed in a second, unbreakable hull underneath the timber planks.
    for z in range(57):
        width=breadth(z)
        deck=11+sheer(z)
        for y in range(deck+1):
            if z*2+y<13 or (56-z)*2+y<9: continue
            half=max(0,width-(10,7,5,4,3,2,2,1,1,0,0,0)[min(y,11)])
            for dx in range(-half,half+1):
                x=c+dx
                r=abs(dx)
                if r<=8 and 14<=z<=46 and 4<=y<=11:
                    if r==8 or z in (14,32,46):
                        name=RIB if z%4==0 or y in (4,9,10) or dx%4==0 else HULL
                        if y==7 and ((r==8 and z%4==2) or (z in (14,46) and r==4)): name=LAMP
                    elif y in (4,11):
                        name=RIB if r in (0,7) or z%6==2 else HULL
                        if r in (3,6) and z%6==5:name=LAMP
                    else:name='air'
                    s.set(x,y,z,name)
                elif y==deck and r<width:
                    burnt=(z-23)**2+(dx-8)**2<20 or (z-42)**2+(dx+7)**2<14
                    s.set(x,y,z,s.pick(ash,'basalt','blackstone') if burnt else wood)
                elif r==half or y==0:
                    name=beam if y in (0,3,8,deck) or z%8==0 else red if y==9 else wood
                    if y==7 and z%4==2:name=ash
                    if name==beam:timber(x,y,z,x,y,z)
                    else:s.set(x,y,z,name)
                else:s.set(x,y,z,HULL)
        for sign in (-1,1):
            edge=c+sign*width
            if z not in (21,22,23,39,40) or sign<0:
                if z%4==0:
                    timber(edge,deck+1,z,edge,deck+1,z)
                    if z%8==0:s.set(edge,deck+2,z,LAMP)
                else:slab(edge,deck+1,z)
            # Blackened strakes and copper bands accent the waterline.
            if 5<=z<=52:
                slab(edge+sign,9,z,'dark_oak',True)
                if z%6==0:
                    s.set(edge+sign,9,z,'weathered_cut_copper')
                    s.set(edge+sign,10,z,ash)
            if 11<=z<=45 and z%4==1:
                s.set(edge,10,z,LAMP)
                slab(edge+sign,11,z)
    # Compartment, lantern ribs and a central aisle. No pillars on the cavalry lane.
    for x in (c-2,c+2):s.fill(x,5,32,x,8,32,LAMP)
    s.fill(c-1,5,32,c+1,7,32,RIB)
    for z in (15,19,23,27,31,35,40,45):
        s.fill(c-7,10,z,c+7,10,z,RIB)
        for dx in (-5,0,5):s.set(c+dx,10,z,LAMP)
        for sign in (-1,1):
            x=c+sign*7
            if z==23: continue
            s.fill(x,5,z,x,9,z,RIB)
            s.set(x,7,z,LAMP)
            s.set(x-sign,9,z,RIB)
    for sign in (-1,1):
        for z in (34,38,43):
            x=c+sign*5
            s.fill(x,5,z,x,10,z,RIB)
            s.set(x,8,z,LAMP)
        # Waterloggable blocks can retain ocean water during jigsaw placement.
        for z in (17,21,25,29):
            s.fill(c+sign*8,6,z,c+sign*8,8,z,RIB)
            s.set(c+sign*8,7,z,LAMP)
        for offset in range(3):
            s.set(c+sign*(1+offset),11,seal+3,LAMP if offset==0 else RIB)
    # Timber weather deck, raised firing positions, and the burnt holes exposing
    # the still-intact metal ceiling below. Keep the hatch court unobstructed.
    for z in range(14,41):
        for dx in range(-8,9):
            if z>=37 and abs(dx)<4: continue
            if (z-23)**2+(dx-5)**2<14 or (z-29)**2+(dx+6)**2<7:continue
            if z in (16,26,35) or abs(dx) in (4,8):
                slab(c+dx,12,z)
            else:slab(c+dx,12,z,'spruce')
    for z in (17,26,34):
        for sign in (-1,1):
            x=c+10*sign
            timber(x,12,z-1,x,12,z+1)
            s.set(x,13,z,ash)
            s.set(x+sign,13,z,'polished_basalt',axis='x')
            s.set(x+2*sign,13,z,ash)
    for x in (c-2,c+2):
        for z in (37,40):
            timber(x,12,z,x,12,z)
            s.set(x,13,z,LAMP)
    # Dragon-headed stem and upturned beak, with carved cheeks and gilded eyes.
    for z in range(10):
        y=11+sheer(z)
        timber(c,y+1,z,c,y+max(1,6-z),z)
        if z in (1,2,3):
            for sign in (-1,1):
                s.fill(c+sign,y+2,z,c+sign,y+4,z,red)
                if z==1:s.set(c+sign,y+4,z,'ochre_froglight')
                if z==3:timber(c+sign,y+5,z,c+sign,y+6,z)
    s.set(c,21,0,'cut_copper')
    # Battened, torn, wind-filled junk sails. Sloping head and aft-swept leech.
    def sail(z,top,span,port):
        timber(c,12,z,c,top,z)
        s.set(c,top+1,z,LAMP)
        for h in range(10):
            y=top-2-h
            for u in range(-span,span+1):
                if h < (span-u)//5 or h>9-(abs(u)+2)//4: continue
                x=c+port*u
                k=z-(span-abs(u))//4
                if h in (3,6,9):
                    timber(x,y,k,x,y,k)
                    if (span-abs(u))%4==0 and k<z: timber(x,y,k+1,x,y,k+1)
                elif (u,h) not in ((-3,4),(-4,5),(3,2),(2,2),(5,7),(0,8),(1,8)) and (h<7 or s.rng.random()>.22):
                    s.set(x,y,k,'red_wool' if h in (0,1,7) or abs(u)==span else
                          'brown_wool' if h>6 and u<0 else 'white_wool' if u%4 else 'light_gray_wool')
        for i in range(1,7):
            s.set(c+port*i,top-(i//4),z,'red_wool')
            if i<4:s.set(c+port*i,top-1,z,'red_wool')
    sail(19,25,8,-1)
    sail(33,23,6,1)
    # Suspended side stays and torn pennants.
    for z,span,top in ((19,8,20),(33,6,18)):
        for sign in (-1,1):
            x=c+sign*span
            timber(x,top,z,x,top+1,z)
            for y in range(13,top):chain(x,y,z,'y')
            timber(x,12,z,x,12,z)
        for dx in range(1,6):
            if dx in (3,4):continue
            s.set(c+dx,top-3,z,'brown_wool')
    # A two-storey stern pavilion. Leave the hatch in the open courtyard.
    for tier,(y,w,front,back) in enumerate(((13,6,42,50),(18,4,43,49))):
        for dx in range(-w,w+1):
            for z in range(front,back+1):
                x=c+dx
                if tier==0:s.fill(x,12,z,x,y,z,wood)
                else:s.set(x,y,z,wood)
                if abs(dx)==w or z in (front,back):
                    if dx%2==0 and z%2==0 or abs(dx)==w and z in (front,back):
                        s.fill(x,y+1,z,x,y+3,z,red)
                    else:
                        s.set(x,y+1,z,'dark_oak_planks')
                        s.set(x,y+2,z,'ochre_froglight' if (dx+z)%3==0 else 'dark_oak_trapdoor',
                              **({} if (dx+z)%3==0 else dict(open='true',facing='north',waterlogged='true')))
        for dx in range(-w-1,w+2):
            for z in range(front-1,back+2):
                corner=abs(dx)>=w and z in (front-1,back+1)
                rise=(w+1-abs(dx))//2 if tier else 0
                roof=y+4+rise+int(corner)
                if rise:s.fill(c+dx,y+4,z,c+dx,roof-1,z,'dark_oak_planks')
                if abs(dx)==w+1 or z in (front-1,back+1):
                    slab(c+dx,roof,z,'deepslate_tile')
                    if corner:s.set(c+dx,roof-1,z,'weathered_cut_copper')
                elif dx==0 and tier:timber(c,roof,z,c,roof,z)
                else:s.set(c+dx,roof,z,'deepslate_tiles')
    for sign in (-1,1):
        for i in range(2):
            s.set(c+sign*4,12+i,40+i,'spruce_stairs',facing='south',waterlogged='true')
    # The smaller, fire-damaged escort is chained broadside to the flagship.
    a=36
    for z in range(12,44):
        w=min(5,(z-11)//2,(45-z)//2)
        for y in range(4,12):
            half=max(0,w-max(0,(11-y)//2))
            for dx in range(-half,half+1):
                if abs(dx)<half-1 and y not in (4,9):continue
                burnt=(z-24)**2+(dx-1)**2<29
                if burnt and y>7 and abs(z-24)<y-6:continue
                if y==11 and z%3:continue
                name=s.pick(ash,'blackstone','coal_block') if burnt else beam if y in (4,8,10,11) else red if y==7 else wood
                s.set(a+dx,y,z,name)
    timber(a,9,28,a,16,28)
    timber(a-4,15,28,a+1,15,28)
    for i in range(4):
        s.fill(a-i,12+(i%2),28,a-i,14,28,'brown_wool' if i!=2 else 'red_wool')
        timber(a+i,10+i,32+i,a+i,11+i,32+i)
        if i:timber(a+i,10+i,31+i,a+i,10+i,31+i)
    # Three iron moorings, sagging links and the remains of a boarding bridge.
    for z in (18,28,37):
        for x in (c+11,a-4):
            timber(x,9,z,x,13,z)
            s.set(x,14,z,'weathered_cut_copper')
        for x in range(c+12,a-4):
            h=13-min(2,x-c-11,a-4-x)
            chain(x,h,z,'x')
            if h==12:chain(x,13,z,'x')
            if h==11 and x in (c+13,a-6):chain(x,12,z,'x')
        if z==28:
            for x in range(c+12,a-4):
                for dz in (-2,-1,0,1,2):
                    if dz and (x+dz)%7:slab(x,10,z+dz,'spruce',True)
    for y in (4,11):s.set(c,y,seal+3,MOD+'ship_hatch')
    s.set(c,4,seal,MOD+'ship_seal',facing='north')
    s.set(c,4,seal-13,MOD+'trial_altar')
    s.set(c,6,seal-22,MOD+'duel_bell')
    for side in (-8,8):s.set(c+side,5,seal-13,MOD+'mooring_post')
    for dx,dz in ((1,0),(-1,0),(0,1),(0,-1)):
        s.set(c+dx,4,seal-13+dz,LAMP)
    chests={(c-4,12,12):('bow','south'), (a+1,10,30):('escort','west'), (c+2,14,46):('captain','west')}
    for (x,y,z),(key,facing) in chests.items():
        assert (x,y-1,z) in s.blocks and (x,y,z) not in s.blocks and (x,y+1,z) not in s.blocks,key
        s.set(x,y,z,'chest',facing=facing,type='single',waterlogged='true')
    root=s.root()
    for row in root['blocks'][1][1]:
        pos=tuple(row['pos'][1][1])
        if pos in chests:
            row['nbt']=tag_compound({'id':tag_string('minecraft:chest'),
                'LootTable':tag_string(MOD+'chests/warship/'+chests[pos][0])})
        if pos==(c,4,seal):row['nbt']=tag_compound({'id':tag_string(MOD+'ship_seal')})
    saved=save(SHIP,root)
    blocks=decoded_blocks(saved)
    for row in saved['blocks']:
        x,y,z=row['pos']
        entry=saved['palette'][row['state']]
        if entry['Name']=='minecraft:chain':
            interior=5<=y<=10 and abs(x-c)<8 and 14<z<46
            assert not interior and entry['Properties']['waterlogged']=='true'
    stored={tuple(row['pos']):row['nbt']['LootTable'] for row in saved['blocks'] if 'LootTable' in row.get('nbt',{})}
    assert stored=={pos:MOD+'chests/warship/'+key for pos,(key,_) in chests.items()}
    assert blocks[c,4,seal-13]==MOD+'trial_altar'
    assert blocks[c,4,seal]==MOD+'ship_seal'
    assert all(blocks[c+dx,y,seal-4]==RIB for dx in (-1,0,1) for y in (5,6,7))
    # Check all adjacent faces, not just the bounding box. Replacing one seal block
    # with a waterloggable stair or a missing block would flood the entire hold.
    dry={'minecraft:air',HULL,RIB,LAMP,MOD+'ship_hatch',MOD+'ship_seal',MOD+'trial_altar',MOD+'duel_bell',MOD+'mooring_post'}
    for (x,y,z),name in blocks.items():
        if name!='minecraft:air':continue
        for dx,dy,dz in ((1,0,0),(-1,0,0),(0,1,0),(0,-1,0),(0,0,1),(0,0,-1)):
            assert blocks.get((x+dx,y+dy,z+dz)) in dry,(x,y,z)
    for x,z in [(-5,16),(5,16),(-4,10),(4,10),(0,18),(0,12),(-6,13),(6,13),
                (-5,16),(5,16),(-5,10),(5,10),(0,20),(0,6)]:
        for dx in (-1,0,1):
            for dz in (-1,0,1):
                for y in range(5,9):assert blocks[c+x+dx,y,seal-z+dz]=='minecraft:air',(x,z,y)
    for y in (4,11):
        assert blocks[c,y,seal+3]==MOD+'ship_hatch'
        assert all(blocks.get((c,h,seal+3),'minecraft:air')=='minecraft:air' for h in (y+1,y+2))
    # Every yardarm, plank and link must be connected back to the flagship.
    unseen={pos for pos,name in blocks.items() if name!='minecraft:air'}
    frontier=[(c,4,seal)]
    unseen.remove(frontier[0])
    for x,y,z in frontier:
        for pos in ((x+1,y,z),(x-1,y,z),(x,y+1,z),(x,y-1,z),(x,y,z+1),(x,y,z-1)):
            if pos in unseen:
                frontier.append(pos)
                unseen.remove(pos)
    assert not unseen,[(p,blocks[p]) for p in sorted(unseen)[:30]]
    worldgen(SHIP,[SHIP],['deep_ocean','deep_cold_ocean','deep_lukewarm_ocean','deep_frozen_ocean'],25,82749481)
    print('Warship altar, 3 chests, rewards, dry hold, airlocks and eight encounter positions checked')



if __name__=='__main__':
    tables()
    kiln()
    ship()
