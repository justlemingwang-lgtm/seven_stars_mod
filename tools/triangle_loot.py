"""Each town cache has a guaranteed signature stack, themed rolls and an optional prize."""
import json


def stack(name, low=1, high=None, *, weight=1, enchant=False):
    entry = dict(type="minecraft:item", name=name if ":" in name else "minecraft:"+name)
    if weight != 1:
        entry["weight"] = weight
    if low != 1 or high:
        entry["functions"] = [dict(function="minecraft:set_count", count=low if not high else
                                   dict(type="minecraft:uniform", min=low, max=high))]
    if enchant:
        entry["functions"] = [dict(function="minecraft:enchant_with_levels", levels=22, treasure=True)]
    return entry


def roll(*entries, count=1, chance=1):
    pool = dict(rolls=count, entries=list(entries))
    if chance < 1:
        pool["conditions"] = [dict(condition="minecraft:random_chance", chance=chance)]
    return pool


def generate(directory):
    iron, gold = stack("iron_ingot",4,9), stack("gold_ingot",3,6)
    food, light = stack("cooked_beef",4,8), stack("torch",10,20)
    paper, xp = stack("paper",6,14), stack("experience_bottle",3,7)
    diamond, emerald = stack("diamond",1,3), stack("emerald",3,7)
    apple, book = stack("golden_apple"), stack("book",enchant=True)
    shard = stack("sevenstars:qi_crystal_shard",4,9)
    triangle = stack("sevenstars:triangle_fragment",2,4)
    wick = stack("sevenstars:soul_lamp_wick",1,3)
    spell = stack("sevenstars:spell_fragment",1,2)
    rune = stack("sevenstars:star_rune_shard",1,3)
    # File id, staple, supplies, rare drop, chance.
    caches = [
        ("corridor_chest",light,[food,iron,shard,triangle],apple,.15),
        ("residential_ruin",food,[stack("bread",4,8),stack("honey_bottle"),emerald,light],apple,.35),
        ("brewing_room",stack("nether_wart",5,10),[stack("blaze_powder",2,4),stack("glowstone_dust",6,12),
            stack("magma_cream",2,5),stack("fermented_spider_eye",2,4)],stack("ghast_tear",1,3),.45),
        ("maintenance_workshop",iron,[stack("copper_ingot",8,18),stack("redstone",10,20),
            stack("piston",2,4),stack("observer",1,3)],stack("iron_pickaxe",enchant=True),.5),
        ("guard_station",stack("arrow",12,24),[stack("shield"),stack("iron_sword",enchant=True),food,
            stack("bow",enchant=True)],stack("diamond_helmet",enchant=True),.18),
        ("prison",stack("chain",5,10),[iron,stack("bone",4,9),stack("cobweb",2,5),wick],stack("name_tag"),.4),
        ("research_room",shard,[rune,stack("amethyst_shard",4,10),xp,stack("lapis_lazuli",6,16)],spell,.45),
        ("library",book,[paper,stack("book",3,8),xp,stack("ink_sac",3,7)],spell,.35),
        ("archive_annex",spell,[paper,book,xp,rune],stack("echo_shard",1,2),.35),
        ("forge_chamber",stack("iron_ingot",12,20),[gold,stack("coal",10,18),stack("iron_block"),shard],diamond,.65),
        ("map_room",stack("compass"),[paper,stack("map",2,4),stack("spyglass"),emerald],stack("recovery_compass"),.18),
        ("collapsed_cistern",stack("prismarine_crystals",5,10),[stack("sea_lantern",2,5),stack("nautilus_shell"),
            stack("prismarine_shard",4,9),stack("fishing_rod",enchant=True)],stack("sponge",1,3),.4),
        ("meditation_cells",xp,[wick,shard,stack("golden_carrot",4,9),rune],apple,.45),
        ("ossuary",stack("bone_block",3,7),[stack("bone",6,12),wick,stack("soul_sand",5,12),gold],stack("skeleton_skull"),.25),
        ("ritual_classroom",spell,[xp,rune,shard,book],triangle,.7),
        ("wraith_barracks",wick,[stack("iron_chestplate",enchant=True),triangle,iron,stack("arrow",16,32)],diamond,.4),
        ("lamp_shrine_dead_end",wick,[light,shard,stack("soul_torch",6,12)],triangle,.3),
        ("observation_gallery",stack("spyglass"),[stack("glass",6,12),paper,stack("amethyst_shard",5,12)],book,.25),
        ("sealed_materials",triangle,[wick,shard,rune,stack("echo_shard")],diamond,.55),
        ("treasure_materials",stack("iron_ingot",16,28),[gold,shard,triangle,emerald],diamond,.6),
        ("treasure_triangle",stack("sevenstars:triangle_fragment",4,7),[wick,shard,spell,rune],stack("sevenstars:triangle_core"),.3),
        ("treasure_supplies",stack("golden_apple",1,3),[food,xp,stack("golden_carrot",6,12),light],stack("enchanted_golden_apple"),.04),
    ]
    def write(name,*pools):
        (directory/(name+".json")).write_text(json.dumps(dict(type="minecraft:chest",pools=pools),
            ensure_ascii=False,indent=2)+"\n",encoding="utf8")
    for name,base,stock,rare,chance in caches:
        write(name,roll(base),roll(*stock,count=3),roll(rare,chance=chance))
    core,scroll = "sevenstars:triangle_core","sevenstars:triangle_scroll"
    write("treasure_rare",roll(stack("diamond",2,5,weight=3),stack(core,weight=2),stack(scroll)),
          roll(book,emerald,gold,xp,count=3),roll(stack("diamond_sword",enchant=True),chance=.35))
    write("core_vault",roll(stack(core,weight=3),stack(scroll)),roll(stack("diamond",3,6)),
          roll(triangle),roll(book,spell,apple,gold,xp,count=4))
    record = stack("written_book")
    record["functions"] = [dict(function="minecraft:set_nbt",tag="""{title:"残缺的封印记录",author:"三角石镇研究员",pages:['{"text":"镇魂灯并非驱散亡魂，而是令其短暂显形。封印核心仍在更深处。"}']}""")]
    write("sealed_archive",roll(record),roll(book),roll(xp,paper,spell,rune,count=3))
    return {name for name,*_ in caches} | {"treasure_rare","core_vault","sealed_archive"}
