"""Author the three first-star structures, loot tables and worldgen entries.
Run python -B tools/generate_first_star_sites.py [--check] from the project root.
Local y=0 is the surface block. +z points out through the main entrance.
"""
from collections import deque
import json
from math import hypot
from pathlib import Path
import random
import sys

from generate_sky_arena import (DATA_VERSION, read_template, write_template, tag_int,
                                tag_compound, tag_list, tag_string, decoded_blocks)

ROOT = Path(__file__).resolve().parents[1]
DATA = ROOT / "src/main/resources/data/sevenstars"
MOD = "sevenstars:"
AIR = "minecraft:air"
CHECK = "--check" in sys.argv
DIRECTIONS = dict(north=(0,-1), south=(0,1), east=(1,0), west=(-1,0))


def vanilla(name):
    return name if ":" in name else "minecraft:" + name


def resource(path, value):
    file = DATA / (path + ".json")
    if CHECK:
        assert json.loads(file.read_text("utf8")) == value, file
    else:
        file.parent.mkdir(exist_ok=True, parents=True)
        file.write_text(json.dumps(value, indent=2) + "\n", "utf8")


def loot(item, lo=1, hi=1, chance=1):
    entry = {"type":"minecraft:item", "name":vanilla(item)}
    if hi > 1:
        entry["functions"] = [{"function":"minecraft:set_count",
              "count":{"type":"minecraft:uniform", "min":lo, "max":hi}}]
    pool = {"rolls":1, "entries":[entry]}
    if chance < 1:
        pool["conditions"] = [{"condition":"minecraft:random_chance", "chance":chance}]
    return pool


class Site:
    def __init__(self, name, width, depth, height, salt, biomes, spacing):
        self.name = name
        self.size = (width, height, depth)
        self.biomes, self.salt, self.spacing = biomes, salt, spacing
        self.rng = random.Random(salt)
        self.blocks, self.guards = {}, []
        self.chest = None
        self.pools = []
        self.fill(0, 1, 0, width-1, 3, depth-1, "air")
        for x in range(width):
            for z in range(depth):
                self.set(x,0,z,self.pick("grass_block","grass_block","coarse_dirt","grass_block"))

    def pick(self,*choices):
        return self.rng.choice(choices)

    def set(self,x,y,z,name,**props):
        assert all(0 <= a < b for a,b in zip((x,y,z),self.size)), (x,y,z)
        self.blocks[x,y,z] = (vanilla(name), tuple(sorted(props.items())))

    def fill(self,x,y,z,X,Y,Z,name,**props):
        for i in range(x,X+1):
            for j in range(y,Y+1):
                for k in range(z,Z+1):
                    self.set(i,j,k,name,**props)

    def timber(self,x,z,h,wood="spruce"):
        self.set(x,1,z,"mossy_cobblestone")
        self.fill(x,2,z,x,h,z,wood+"_log",axis="y")

    def roof(self,x,z,X,Z,y,wood,gaps):
        # Pitched roof with a plank ridge, stair overhangs, and missing tiles.
        for i in range(x,X+1):
            d = min(i-x,X-i)
            for k in range(z,Z+1):
                if (i,k) in gaps: continue
                if i*2 == x+X:
                    self.set(i,y+d,k,wood+"_slab")
                else:
                    self.set(i,y+d,k,wood+"_stairs",facing="east" if i*2 < x+X else "west")

    def cache(self,x,z,items):
        self.chest = (x,1,z)
        self.set(x,1,z,"chest",facing="south",type="single")
        self.pools = items + [loot(MOD+"qi_crystal_shard",4,6),loot(MOD+"spell_fragment",1,2)]

    def guard(self,name,x,z):
        self.guards.append({"pos":tag_list(6,[x+.5,1.,z+.5]),"blockPos":tag_list(3,[x,1,z]),
            "nbt":tag_compound({"id":tag_string(MOD+name),"PersistenceRequired":(1,1),
                                "Rotation":tag_list(5,[float(self.rng.randrange(360)),0.])})})

    def root(self):
        # Jigsaw uses knownShape. Write connections even on chunks' outer edges.
        for (x,y,z),(name,_) in list(self.blocks.items()):
            if name.endswith("_fence") or name=="minecraft:iron_bars":
                props = {}
                for key,(dx,dz) in DIRECTIONS.items():
                    other=self.blocks.get((x+dx,y,z+dz),(AIR,))[0]
                    props[key] = str(other==name or other.endswith(("_log","_planks","cobblestone","_bricks"))).lower()
                self.set(x,y,z,name,**props)
        palette, ids, blocks = [],{},[]
        for pos,state in sorted(self.blocks.items(),key=lambda e:(e[0][1],e[0][2],e[0][0])):
            if state not in ids:
                name,props = state
                p = {"Name":tag_string(name)}
                if props: p["Properties"]=tag_compound({k:tag_string(v) for k,v in props})
                ids[state]=len(palette)
                palette.append(p)
            row={"pos":tag_list(3,list(pos)),"state":tag_int(ids[state])}
            if pos==self.chest:
                row["nbt"]=tag_compound({"id":tag_string("minecraft:chest"),
                            "LootTable":tag_string(MOD+"chests/"+self.name)})
            blocks.append(row)
        return {"DataVersion":tag_int(DATA_VERSION),"size":tag_list(3,list(self.size)),
                "blocks":tag_list(10,blocks),"palette":tag_list(10,palette),"entities":tag_list(10,self.guards)}

    def save(self):
        name, key = self.name, MOD+self.name
        path=DATA/"structures"/(name+".nbt")
        root=self.root()
        if not CHECK: write_template(path,root)
        resource("loot_tables/chests/"+name,{"type":"minecraft:chest","pools":self.pools})
        resource("tags/worldgen/biome/has_structure/"+name,{"replace":False,"values":[vanilla(b) for b in self.biomes]})
        resource("worldgen/structure/"+name,dict(type="minecraft:jigsaw",biomes="#sevenstars:has_structure/"+name,
            step="surface_structures",spawn_overrides={},terrain_adaptation="beard_thin",start_pool=key,size=1,
            start_height={"absolute":0},project_start_to_heightmap="WORLD_SURFACE_WG",
            max_distance_from_center=48,use_expansion_hack=False))
        resource("worldgen/structure_set/"+name,dict(structures=[dict(structure=key,weight=1)],
            placement=dict(type="minecraft:random_spread",spacing=self.spacing,separation=self.spacing//2,salt=self.salt)))
        resource("worldgen/template_pool/"+name,dict(name=key,fallback="minecraft:empty",
            elements=[dict(weight=1,element=dict(element_type="minecraft:single_pool_element",
                location=key,processors="minecraft:empty",projection="rigid"))]))
        saved=read_template(path)
        tiles=decoded_blocks(saved)
        assert tiles=={p:b[0] for p,b in self.blocks.items()}
        assert len(saved["entities"])==len(self.guards)
        assert [b["nbt"]["LootTable"] for b in saved["blocks"] if "nbt" in b]==[MOD+"chests/"+name]
        assert tiles[self.chest]=="minecraft:chest" and tiles[self.chest[0],2,self.chest[2]]==AIR
        # Check walkability from the entrance to each encounter and the front of the chest.
        w,h,d=self.size
        queue=deque([(w//2,d-1)])
        visited=set()
        while queue:
            x,z=queue.popleft()
            if (x,z) in visited or not (0<=x<w and 0<=z<d): continue
            if any(tiles.get((x,y,z),AIR)!=AIR for y in (1,2)): continue
            visited.add((x,z))
            queue.extend((x+a,z+b) for a,b in DIRECTIONS.values())
        assert (self.chest[0],self.chest[2]+1) in visited,name
        for guard in saved["entities"]:
            x,y,z=guard["blockPos"]
            assert (x,z) in visited and guard["nbt"]["PersistenceRequired"]
            if guard["nbt"]["id"].endswith("pegasus"):
                assert all((x+i,z+j) in visited for i in (-1,0,1) for j in (-1,0,1))
        print(name,self.size,len(tiles),"blocks,",len(visited),"walkable,",len(saved["entities"]),"guards")


def stable():
    s=Site("abandoned_stable",21,17,12,4938617,
           ["plains","sunflower_plains","meadow","savanna","windswept_hills"],28)
    s.fill(1,4,1,12,10,12,"air")
    for x in range(2,19):
        for z in range(2,16):
            if 5<=x<=9 or z in (6,7) or x>=12:
                s.set(x,0,z,s.pick("dirt_path","coarse_dirt","dirt","gravel"))
            elif z<11:s.set(x,0,z,"oak_planks")
    # Open nave, tie stalls and a small tack loft over the back wall.
    for x in (2,12):
        s.fill(x,1,2,x,1,10,"oak_planks")
        s.fill(x,2,2,x,2,10,"oak_fence")
        for z in (2,6,10):s.timber(x,z,5,"oak")
        s.fill(x,5,2,x,5,10,"stripped_oak_log",axis="z")
    s.fill(3,1,2,11,4,2,"oak_planks")
    for x in (5,9):
        s.timber(x,2,7,"oak")
        s.timber(x,10,5,"oak")
        for z in (5,8):
            s.fill(2 if x==5 else 9,1,z,5 if x==5 else 12,1,z,"oak_fence")
    for z in (2,6,10):
        s.fill(2,5,z,12,5,z,"stripped_oak_log",axis="x")
        for x in range(3,12):
            y=5+min(x-2,12-x)
            if z!=6:s.fill(x,6,z,x,y-1,z,"oak_planks")
            s.set(x,y,z,"oak_log",axis="x")
    s.fill(3,4,3,11,4,4,"spruce_planks")
    s.fill(3,5,3,4,5,4,"hay_block")
    s.roof(1,1,13,11,5,"spruce",{(3,7),(3,8),(4,7),(11,4),(12,4),(13,4),(13,5),(1,9)})
    s.set(7,7,10,MOD+"star_hoof_charm_block")
    s.set(7,4,10,"lantern",hanging="true")
    s.fill(3,1,9,4,1,10,"hay_block")
    s.set(3,2,9,"hay_block")
    s.set(10,1,9,"water_cauldron",level="3")
    s.set(4,1,3,"crafting_table")
    s.set(3,3,6,"cobweb")
    s.set(4,3,2,"glass_pane",east="true",west="true")
    for z in (2,14):
        s.fill(13,1,z,19,1,z,"oak_fence")
    s.fill(19,1,2,19,1,14,"oak_fence")
    for x in (2,12):s.fill(x,1,11,x,1,14,"oak_fence")
    s.fill(2,1,14,5,1,14,"oak_fence")
    s.fill(9,1,14,12,1,14,"oak_fence")
    for x in (5,9):
        s.timber(x,14,2,"oak")
        s.set(x,3,14,"lantern")
    s.set(12,1,12,"air")
    s.set(12,1,13,"air")
    s.fill(16,1,3,18,1,4,"hay_block")
    s.set(17,2,3,"hay_block")
    s.guard("star_mane_pegasus",16,9)
    s.cache(10,3,[loot(MOD+"pegasus_mane",2,4),loot(MOD+"star_hoof_fragment",1,2),
            loot("golden_carrot",2,4),loot("saddle"),loot(MOD+"star_rein_bell",chance=.35),
            loot(MOD+"pegasus_step_scroll")])
    s.save()


def observatory():
    s=Site("frozen_observatory",19,19,15,4938629,
           ["snowy_plains","snowy_taiga","ice_spikes","grove","snowy_slopes","frozen_peaks"],22)
    for x in range(19):
        for z in range(19):
            a,b=x-9,z-9
            r=hypot(a,b)
            if r>8.6:
                s.set(x,0,z,"snow_block")
                if abs(a)<2 and b>0:s.set(x,0,z,"polished_andesite")
                continue
            s.fill(x,1,z,x,13,z,"air")
            tile=s.pick("stone_bricks","stone_bricks","cracked_stone_bricks","andesite")
            if r<6.5: tile="polished_deepslate"
            if 5.2<r<6.3:tile="packed_ice"
            if abs(a)==abs(b) and abs(a)<4 or a*b==0 and r<5:tile="calcite"
            s.set(x,0,z,tile)
            if r<7 or abs(a)<=1 and b>0:continue
            # A fractured circular parapet, slit windows and two concentric ledges.
            if a>4 and b < -2:
                s.fill(x,1,z,x,s.rng.randrange(1,4),z,"cracked_stone_bricks")
                continue
            s.fill(x,1,z,x,5,z,"stone_bricks")
            s.set(x,1,z,"deepslate_tiles")
            if (a+b)%4==0:s.fill(x,2,z,x,4,z,"light_blue_stained_glass")
            s.set(x,5,z,"polished_deepslate")
            s.set(x,6,z,"snow_block" if (a+b)%3 else "packed_ice")
    # Meridian arches carry a broken copper dome with an open sight line.
    for a in (-5,5):
        for b in (-5,5):
            x,z=9+a,9+b
            s.fill(x,1,z,x,7,z,"chiseled_stone_bricks")
            s.set(x,8,z,MOD+"frost_marrow_candle")
    for z in (4,14):
        for x in range(4,15):
            y=10-max(0,abs(x-9)-2)
            s.set(x,y,z,"weathered_cut_copper")
            if x in (4,14):continue
            s.set(x,y+1,z,"cut_copper_slab")
    for x in (4,14):
        for z in range(5,14):
            y=10-max(0,abs(z-9)-2)
            if x==14 and z in (6,7):continue
            s.set(x,y,z,"weathered_cut_copper")
            s.set(x,y+1,z,"cut_copper_slab")
    for x in (7,11):
        s.fill(x,1,16,x,6,16,"polished_deepslate")
        s.set(x,2,16,MOD+"frost_marrow_candle")
    s.fill(7,5,16,11,5,16,"weathered_cut_copper")
    s.set(9,5,16,MOD+"qi_crystal_lamp")
    # A freestanding orrery. Stars inlaid in the floor trace the Dipper.
    for dx,dy in [(0,0),(1,0),(2,1),(3,2),(3,3),(3,4),(2,5),(1,6),(0,6)]:
        for sign in (-1,1):s.set(9+sign*dx,1+dy,9,"cut_copper")
    s.set(9,4,9,MOD+"qi_crystal_lamp")
    s.fill(9,5,9,9,6,9,"chain")
    s.set(9,8,9,"lightning_rod",facing="up")
    for x,z in ((5,10),(6,8),(8,8),(10,10),(12,10),(13,12),(11,13)):
        s.set(x,0,z,MOD+"qi_crystal_lamp")
    for x,z in ((4,8),(5,6),(12,5),(13,6),(14,6),(14,10),(5,12)):
        y=s.rng.randrange(1,4)
        s.fill(x,1,z,x,y,z,"blue_ice")
        s.set(x,y+1,z,"packed_ice")
    s.fill(7,1,3,11,2,3,"bookshelf")
    s.set(7,1,4,"cartography_table")
    s.set(11,1,4,MOD+"frost_marrow_candle")
    for x,z in ((6,10),(12,12),(10,6)):s.guard("frost_shell_silverfish",x,z)
    s.cache(9,4,[loot(MOD+"frost_shell_fragment",2,4),loot(MOD+"frost_powder",2,4),
            loot(MOD+"frost_marrow_crystal"),loot("lapis_lazuli",5,9),
            loot(MOD+"ice_dipper_gauge",chance=.35),loot(MOD+"ice_dipper_shot_scroll")])
    s.save()


def kennel():
    s=Site("abandoned_kennel",21,17,11,4938653,
           ["forest","birch_forest","flower_forest","dark_forest","taiga","old_growth_pine_taiga"],26)
    s.fill(1,4,1,19,9,10,"air")
    for x in range(1,20):
        for z in range(1,16):
            if z<=10 or abs(x-10)<2:
                s.set(x,0,z,s.pick("coarse_dirt","gravel","mossy_cobblestone","podzol"))
    # Two cell blocks, with open gates facing the courtyard.
    for offset in (2,14):
        end=offset+4
        outer=offset if offset==2 else end
        inner=end if offset==2 else offset
        s.fill(offset,1,2,end,3,2,"spruce_planks")
        s.fill(outer,1,2,outer,3,10,"spruce_planks")
        s.fill(offset,1,10,end,3,10,"spruce_planks")
        s.fill(offset,1,6,end,2,6,"spruce_fence")
        s.fill(inner,1,2,inner,2,10,"iron_bars")
        for z in (4,8):
            s.fill(inner,1,z,inner,2,z,"air")
            s.set(outer,2,z,"iron_bars",north="true",south="true")
            s.set(offset+2,1,z,"brown_carpet")
            s.set(offset+1,1,z+1,"hay_block")
        for x in (offset,end):
            for z in (2,6,10):s.timber(x,z,4)
            s.fill(x,4,2,x,4,10,"spruce_log",axis="z")
        for z in (2,6,10):
            s.fill(offset,4,z,end,4,z,"spruce_log",axis="x")
            for x in range(offset+1,end):
                s.fill(x,5,z,x,4+min(x-offset,end-x),z,"spruce_planks")
        s.roof(offset-1,1,end+1,11,4,"dark_oak",
               {(offset+1,5),(offset,5),(offset-1,5),(offset+3,9),(offset+4,9)})
        s.set(offset+2,2,10,MOD+"claw_trophy_rack")
        s.set(offset+1,3,3,"cobweb")
        s.set(inner,3,6,"spruce_log")
        s.set(inner,3,4,"chain")
        s.set(inner,3,8,"chain")
        s.fill(offset,1,11,offset,1,14,"spruce_fence")
        s.fill(end,1,11,end,1,14,"spruce_fence")
    s.fill(6,1,2,14,3,2,"mossy_cobblestone")
    s.fill(7,4,2,13,4,2,"spruce_log",axis="x")
    s.fill(7,4,3,13,4,4,"dark_oak_slab")
    s.fill(8,1,3,8,3,3,"bone_block")
    s.fill(12,1,3,12,3,3,"bone_block")
    s.set(10,3,2,MOD+"claw_trophy_rack")
    s.set(9,1,3,"smithing_table")
    s.set(11,1,3,"grindstone",face="floor",facing="south")
    s.set(8,1,6,"water_cauldron",level="2")
    s.set(7,1,7,"bone_block",axis="z")
    s.set(12,1,10,"mossy_cobblestone")
    for x in (8,12):
        s.timber(x,14,4)
        s.set(x,5,14,"dark_oak_slab")
    s.fill(2,1,14,7,1,14,"spruce_fence")
    s.fill(13,1,14,18,1,14,"spruce_fence")
    s.fill(9,4,14,11,4,14,"spruce_log",axis="x")
    s.set(10,3,14,"lantern",hanging="true")
    for x,z in ((8,9),(12,7),(10,5)):s.guard("black_mane_hound",x,z)
    s.cache(10,3,[loot(MOD+"black_mane",2,4),loot(MOD+"cracked_claw_bone",1,2),
            loot(MOD+"hound_fang",1,2),loot("bone",4,8),loot("leather",2,3),
            loot(MOD+"qi_hunter_collar",chance=.35),loot(MOD+"hound_claw_scroll")])
    s.save()


if __name__=="__main__":
    stable()
    observatory()
    kennel()
