"""Regenerate the Nether trade road from the project root with python -B tools/balance_sites.py."""
from generate_first_star_sites import *
from math import cos,sin,pi

stone="polished_blackstone_bricks"
gold="gilded_blackstone"
wood="warped_planks"
copper="cut_copper"
lamp="shroomlight"
def entity(name,x,y,z,**nbt):
    site.guards.append({"pos":tag_list(6,[x+.5,y+.1,z+.5]),"blockPos":tag_list(3,[x,y,z]),
        "nbt":tag_compound(dict(id=tag_string(vanilla(name)),PersistenceRequired=(1,1),
              Rotation=tag_list(5,[0.,0.]),**nbt))})

def cache(x,y,z,table="supply"):
    setb(x,y,z,"chest",facing="south",type="single")
    metadata[x,y,z]=dict(id=tag_string("minecraft:chest"),LootTable=tag_string(MOD+"chests/road_"+table))

def cart(x,y,z):
    entity("chest_minecart",x,y,z,LootTable=tag_string(MOD+"chests/road_cart"))

def shed(x,y,z,w,h,d):
    fill(x,y,z,x+w,y,z+d,stone)
    for a in (x,x+w):
        for b in (z,z+d):
            fill(a,y+1,b,a,y+h,b,"polished_basalt")
            setb(a,y+1,b,copper)
            setb(a,y+h,b,gold)
    for a in range(-1,w+2):
        k=min(a,w-a)//2
        fill(x+a,y+h+k,z-1,x+a,y+h+k,z+d+1,wood if a%3 else "crimson_planks")
    setb(x+w//2,y+h-1,z,lamp)

def foundry(v):
    # Broken quay around a deep slag channel.
    fill(0,2,0,48,30,36,"air")
    fill(0,0,0,48,1,36,"basalt")
    for x in range(49):
        for z in range(37):
            if z<12 or x<6 or x>42 or z>29 and (x+v)%19>2:
                fill(x,2,z,x,5,z,site.pick(stone,stone,"blackstone","cracked_polished_blackstone_bricks"))
            elif z in (15,26) or x in (19,29):setb(x,2,z,"magma_block")
    for x in (4,44):
        fill(x,5,1,x+1,20,2,"polished_basalt")
        for y in range(7,21,4):fill(x,y,1,x+1,y,2,"nether_bricks")
        setb(x,21,1,"campfire")
    # Braced central gantry, inclined beam with two hanging pans.
    fill(22,2,8,26,6,29,stone)
    for z in (15,23):
        fill(23,6,z,25,27,z,"polished_basalt")
        for y in (7,15,23,26):fill(23,y,z,25,y,z,copper)
        for k in range(7):
            for sign in (-1,1):setb(24+sign*k,17+k,z,wood)
    fill(24,26,14,24,26,24,"gold_block")
    for x in range(4,45):
        y=25+(x-24)//5
        fill(x,y,17,x,y+1,21,stone)
        for z in (17,21):setb(x,y,z,copper if x%4 else lamp)
    for x,y in ((10,7),(38,12)):
        for a in (-4,4):
            for b in (-4,4):
                for i in range(y+1,25+(x-24)//5):
                    k=max(0,4-(i-y)//3)
                    setb(x+(k if a>0 else -k),i,19+(k if b>0 else -k),"chain")
        for dx in range(-4,5):
            for dz in range(-4,5):
                r=dx*dx+dz*dz
                if r<=32:setb(x+dx,y,19+dz,wood if r<16 else "polished_blackstone")
                if 16<=r<=20:setb(x+dx,y+1,19+dz,copper)
    x,z,y=[(10,19,11),(38,19,15),(36,6,7)][v]
    fill(x,y+1,z,x,23,z,"chain")
    fill(x-1,y,z-1,x+1,y+2,z+1,gold)
    fill(x-1,y+1,z-1,x+1,y+1,z+1,"gold_block")
    setb(x,y-1,z,MOD+"inlaid_weight",powered="true")
    setb(x,y,z,lamp)
    for z in (12,26):
        fill(3,5,z,24,5,z+1,"crimson_planks")
    shed(7,5,3,9,6,6)
    shed(30,5,3,11,6,6)
    for a in (9,12,14):setb(a,6,4,"blast_furnace",facing="south")
    setb(8,6,8,"anvil")
    cache(10,6,5)
    cache(40,6,7,"rich")
    if v==1:
        for i in range(40):
            a,b=site.rng.randrange(14,23),site.rng.randrange(2,10)
            fill(a,6,b,a,site.rng.randrange(6,10),b,site.pick("nether_quartz_ore","gravel","basalt"))
    if v==2:
        for a in (31,33,39):entity("piglin",a,6,8)
        fill(31,6,4,33,6,5,gold)
    else:
        for a in (31,33):setb(a,6,4,"smithing_table" if a==31 else "grindstone")
    # Powered incline and one loaded, recoverable cart.
    for x in range(5,44):
        h=max(0,x-22)
        h=min(13,h)
        setb(x,5+h,32,stone)
        setb(x,6+h,32,"powered_rail" if x==36 else "rail",shape="ascending_east" if 22<=x<35 else "east_west")
        if x%6==0:fill(x,2,32,x,5+h,32,"polished_basalt")
    setb(36,6,33,"chain")
    setb(36,18,33,MOD+"copper_winch")
    setb(37,19,32,stone)
    cart(36,19,32)
    entity(MOD+"arbiter",24,7,10)
    cache(24,27,16,"rich")

def sluice(v):
    fill(0,1,0,42,23,44,"air")
    fill(0,0,0,42,0,44,"basalt")
    fill(0,1,0,42,4,44,"obsidian" if v==1 else "lava")
    for x in (3,15,27,39):
        fill(x-2,1,2,x+2,17,15,stone)
        for y in (6,10,14):
            fill(x-2,y,2,x+2,y,15,"waxed_oxidized_cut_copper")
            fill(x-2,y,16,x+2,y,16,copper)
        for z in (5,14):setb(x,18,z,lamp)
        for i in range(12):
            fill(x-1,1,16+i,x+1,16-i,16+i,stone)
        fill(x-1,5,27,x+1,5,42,wood)
        fill(x,6,26,x,16,26,"chain")
    for x in (9,21,33):
        for z in range(4,26):
            y=14-(z-4)//3
            fill(x-3,1,z,x+3,y,z,"blackstone")
            for dx in (-3,3):setb(x+dx,y+1,z,"polished_basalt")
            fill(x-2,y+1,z,x+2,y+1,z,"obsidian" if v==1 and z>17 else "lava")
        fill(x-3,16,4,x+3,16,4,"polished_blackstone")
        fill(x-2,15,4,x+2,15,4,"iron_bars")
    for x in range(1,42):
        if v!=2 or x not in range(18,24):fill(x,17,6,x,17,10,wood)
        if v!=2 or x not in range(7,11):fill(x,5,30,x,5,33,"crimson_planks")
        if x%6==0:
            fill(x,1,30,x,6,30,"polished_basalt")
            setb(x,6,30,MOD+"mooring")
    shed(29,5,34,10,5,7)
    cache(37,6,36)
    cache(40,18,11,"rich")
    entity("strider",34,6,38,Saddle=(1,1))
    x,y,z=[(15,6,34),(27,6,29),(4,18,12)][v]
    fill(x-1,y,z,x+1,y+1,z+2,"waxed_oxidized_copper")
    for i in (0,2):fill(x-1,y+1,z+i,x+1,y+1,z+i,copper)
    setb(x,y+1,z+2,MOD+"stranded_buoy",powered="true")
    setb(x,y+2,z+1,"chain")
    setb(33,6,35,MOD+"fluid_tank")
    metadata[33,6,35]=dict(id=tag_string(MOD+"reservoir"),Contents=tag_compound(dict(FluidName=tag_string("minecraft:lava"),Amount=tag_int(2000))))
    cache(33,5,35,"cart")
    entity(MOD+"arbiter",16,18,8)


def station(v):
    fill(0,2,0,14,11,18,"air")
    fill(0,0,0,14,3,10,"blackstone")
    shed(2,3,2,10,5,7)
    fill(4,3,10,9,3,18,wood)
    for z in range(3,18):setb(7,4,z,"powered_rail" if z%4==0 else "rail")
    setb(6,4,8,MOD+"copper_winch")
    setb(9,3,16,MOD+"mooring")
    fill(11,4,10,11,7,10,"chain")
    setb(11,4,10,copper)
    setb(7,3,11,"hopper",facing="down")
    setb(7,2,11,"barrel",facing="south")
    setb(7,2,12,"air")
    setb(7,1,12,stone)
    cache(3,4,4)
    if v==0:cart(7,4,15)
    if v==1:
        setb(4,4,7,"furnace",facing="east")
        setb(4,5,7,"hopper")
        setb(4,6,7,"barrel")
        setb(4,3,7,"hopper",facing="east")
        setb(5,3,7,"barrel",facing="up")
        setb(10,4,4,"blast_furnace")
        setb(9,4,5,"anvil")
        setb(10,4,7,"campfire")
        setb(10,3,6,"netherrack")
        setb(10,4,6,"fire")
    if v==2:
        setb(10,4,5,"brewing_stand")
        setb(10,4,6,"cauldron")
        entity("strider",5,4,7,Saddle=(1,1))
        setb(4,4,7,"warped_fence")
        cache(11,4,8,"cart")

def depot(v):
    fill(0,3,0,32,17,28,"air")
    for x in range(1,32):
        w=min(8,2*min(x,32-x))
        h=6+int(x>24)+int(x>27)
        for dz in range(-w,w+1):
            y=h-3+int(abs(dz)>w-3)+int(abs(dz)>w-1)
            fill(x,y,14+dz,x,h,14+dz,wood if x%4 else "crimson_planks")
            if abs(dz)==w:setb(x,h+1,14+dz,copper if x%4 else gold)
        if x in (6,25):
            for z in (7,21):
                fill(x,h,z,x,17,z,"chain")
                setb(x,h+1,z,gold)
    fill(15,7,14,15,17,14,"stripped_warped_stem")
    fill(15,15,6,15,15,22,wood)
    for z in range(8,21):
        for y in range(10+abs(14-z)//3,15):
            if site.rng.random()<.14:continue
            setb(15+(y-10)//3,y,z,"yellow_wool" if z==14 else "cyan_wool")
    shed(4,6,10,7,5,8)
    cache(6,7,12,"captain")
    cache(24,7,18,"rich")
    for i in range(3):
        fill(18+i*2,7,9,19+i*2,7+(i+v)%3,10,"barrel")
    setb(5,7,17,"magma_block")
    setb(5,8,17,"red_glazed_terracotta")
    setb(6,7,17,"lectern",facing="north",has_book="true")
    metadata[6,7,17]=dict(id=tag_string("minecraft:lectern"),Book=tag_compound(dict(id=tag_string("minecraft:written_book"),Count=(1,1),
        tag=tag_compound(dict(title=tag_string("炉工手记"),author=tag_string("铸场记录员"),pages=tag_list(8,[json.dumps(dict(text="炉心回火，秤却未动。\n\n赤色的鳞片熔穿了甲板。验货的人说，一分气也没有少。"))]))))))
    setb(23,7,14,MOD+"balance_sentry")
    setb(23,6,14,"redstone_block")
    setb(12,6,17,"redstone_block")
    setb(12,7,17,MOD+"balance_sentry")
    entity(MOD+"chain_warden",19,7,17)
    entity(MOD+"arbiter",9,7,15)
    entity("piglin",21,7,12)
    fill(13,6,0,16,6,7,stone)
    fill(12,6,21,15,6,28,wood)

def trace(v):
    fill(0,1,0,6,7,8,"air")
    fill(1,0,1,5,1,7,"basalt")
    fill(2,2,1,4,2,6,wood)
    for x in (2,4):fill(x,3,4,x,6,4,"chain")
    for z in (1,2,3):setb(3,3,z,"rail")
    setb(3,3,5,copper if v else gold)
    setb(3,3,6,lamp)
    cache(2,3,5)

tables={
 "supply":[loot("iron_ingot",3,10),loot("rail",6,18),loot("quartz",3,12),loot("saddle",1,1,.32),loot("warped_fungus_on_a_stick",1,1,.35),loot(MOD+"qi_crystal_shard",2,5)],
 "cart":[loot("gold_ingot",4,10),loot("powered_rail",2,7),loot(MOD+"qi_coil",1,2,.55),loot(MOD+"magic_steel",1,3,.32)],
 "rich":[loot(MOD+"magic_steel",2,5),loot("diamond",1,4,.37),loot("ancient_debris",1,2,.14),loot("gold_ingot",5,12)],
 "captain":[loot(MOD+"balance_armor_trim_smithing_template"),loot("diamond",2,6),loot("ancient_debris",1,2,.23)]}
def prizes(bonus=False):
    choices=[]
    for weight,items in [
        (55,[("gold_ingot",4,8),("chain",6,10),("rail",16,24),("potion",1,1)]),
        (30,[(MOD+"magic_steel",2,4),(MOD+"qi_coil",2,2),("iron_pickaxe",1,1),("powered_rail",8,12)]),
        (12,[("diamond_pickaxe",1,1),("lodestone",1,1),("book",1,1),("gilded_blackstone",4,6)]),
        (3,[("ancient_debris",1,1),("netherite_scrap",1,1),("piglin_banner_pattern",1,1)])]:
        if bonus and weight==55:continue
        for key,a,b in items:
            entry=loot(key,a,b)["entries"][0]
            entry["weight"]=weight*12//len(items)
            if key=="potion":entry["functions"]=[dict(function="minecraft:set_potion",id="minecraft:fire_resistance")]
            if key.endswith("pickaxe") or key=="book":entry["functions"]=[dict(function="minecraft:enchant_randomly")]
            choices.append(entry)
    return dict(rolls=1,entries=choices)
for name,pools in tables.items():
    pools[:]=pools[:1] if name=="captain" else []
    pools.append(prizes())
    if name in ("rich","captain"):pools.append(prizes(True))
    if name=="supply":pools.extend([loot("warped_fungus_on_a_stick",1,1,.35),loot("saddle",1,1,.32)])
    if name=="cart":pools.append(loot(MOD+"qi_coil",1,2,.55))
    pools.append(dict(rolls=1,conditions=[dict(condition="minecraft:random_chance",chance=dict(supply=.06,cart=.22,rich=.32,captain=.52)[name])],
                      entries=[dict(type="minecraft:item",name=MOD+i) for i in ("cloud_shuttle","moving_stamp","pixiu","river_gourd")]))

    resource("loot_tables/chests/road_"+name,dict(type="minecraft:chest",pools=pools))

for n,(name,w,h,d,spacing,build) in enumerate([
 ("balance_foundry",49,32,37,38,foundry),("three_basin_sluice",43,24,45,36,sluice),
 ("chain_waystation",15,12,19,16,station),("tilted_depot",33,18,29,48,depot),
 ("chain_trace",7,8,9,0,trace),("buoy_trace",7,8,9,0,trace)]):
    salt=57034121+n
    if spacing:
        resource("worldgen/structure/"+name,dict(type=MOD+"road_site",site=name,biomes="#minecraft:is_nether",
            step="surface_structures",spawn_overrides={}))
        resource("tags/worldgen/structure/"+name,dict(replace=False,values=[MOD+name]))
        resource("worldgen/structure_set/"+name,dict(structures=[dict(structure=MOD+name,weight=1)],
            placement=dict(type="minecraft:random_spread",spacing=spacing,separation=spacing//2,salt=salt)))
    for v in range(3 if spacing else 1):
        site=Site(name,w,d,h,salt+v,[],spacing)
        site.blocks.clear()
        metadata={}
        setb,fill=site.set,site.fill
        build(v if spacing else n-4)
        root=site.root()
        for row in root["blocks"][1][1]:
            pos=tuple(row["pos"][1][1])
            if pos in metadata:row["nbt"]=tag_compound(metadata[pos])
        file=DATA/"structures"/(name+(f"_{v}" if spacing else "")+".nbt")
        write_template(file,root)
        tiles=decoded_blocks(read_template(file))
        assert tiles=={p:b[0] for p,b in site.blocks.items()}
        if n<2:assert list(tiles.values()).count(MOD+("inlaid_weight" if n==0 else "stranded_buoy"))==1
        print(file.name,len(tiles),len(metadata))

