"""Ancient Goat Temple. Run python -B tools/generate_goat_temple.py [--check].

The south stair meets the mountain at y=4. The other four layers bury the
footing. Coordinates below use x relative to the nave and y to the approach.
"""
from collections import deque
import gzip

from generate_sky_arena import write_payload, tag_list

from generate_first_star_sites import (AIR, CHECK, DATA, DIRECTIONS, MOD, Site,
                                       loot, read_template, resource, tag_compound,
                                       tag_int, tag_string, write_template)

NAME = "ancient_goat_temple"
BASE, AXIS = 4, 21
BRICK = MOD + "star_cursed_bricks"
CRACK = MOD + "cracked_star_cursed_bricks"
RUNE = MOD + "star_rune_tiles"
ALTAR = MOD + "goat_horn_altar"
STONE, TILE, TRIM = "deepslate_bricks", "deepslate_tiles", "polished_deepslate"
RIM = "waxed_oxidized_cut_copper"
GOLD = "waxed_cut_copper"
BONE, LIGHT = "bone_block", "pearlescent_froglight"
CHESTS = [(-12, 6, 7), (12, 6, 7), (0, 13, 8)]
CAGE, SHRINE = (0, 6, 12), (0, 20, 13)
GUARDS = [(-5, 6, 20), (5, 6, 18), (-4, 13, 20), (4, 13, 20)]


def local(x, y, z):
    return x + AXIS, y + BASE, z


class Temple(Site):
    def __init__(self):
        super().__init__(NAME, 43, 45, 40, 17370421, [], 48)
        self.blocks.clear()

    def put(self, x, y, z, block, **props):
        self.set(*local(x, y, z), block, **props)

    def box(self, x, y, z, X, Y, Z, block, **props):
        self.fill(*local(x, y, z), *local(X, Y, Z), block, **props)

    def masonry(self):
        return self.pick(BRICK, BRICK, BRICK, BRICK, CRACK)

    def pendant(self, x, y, z, length=1):
        self.box(x, y-length, z, x, y-1, z, "chain", axis="y")
        self.put(x, y-length-1, z, "soul_lantern", hanging="true")

    def pier(self, x, y, z, height):
        for i in range(1, height+1):
            block = {1: TRIM, 2: RUNE, height-1: GOLD, height: TILE}.get(i, "stripped_mangrove_log")
            self.put(x, y+i, z, block)

    def foundation(self):
        # Chamfered podium, with an apron that narrows towards the stair.
        for x in range(-20, 21):
            a = abs(x)
            for z in range(1, 45):
                if a + max(0, 6-z, z-35) > 20 or (z > 39 and a > 7):
                    continue
                height = min(5, 44-z)
                for y in range(-BASE, height+1):
                    self.put(x, y, z, TRIM if y in (0, 4) else STONE if y < 0 else self.masonry())
                # Keep the mountain around the footprint intact.
                self.box(x, height+1, z, x, 30 if z < 30 else 23, z, AIR)
                if z >= 40:
                    if a < 5:
                        self.put(x, height+1, z, "polished_deepslate_stairs", facing="north")
                    else:
                        self.put(x, height+1, z, RUNE if a == 5 else TILE)
                        self.put(x, height+2, z, "deepslate_tile_slab")
                elif z >= 29 and a <= 6:
                    self.put(x, 5, z, RUNE if a == 4 or (a == 0 and z % 3 == 0) else TRIM)
                elif a == 20 or z == 1 or (z == 39 and a >= 6) or a + max(0, 6-z, z-35) == 20:
                    self.put(x, 6, z, TILE)
                    if (x+z) % 4 == 0:
                        self.put(x, 7, z, "chiseled_deepslate")
                        self.put(x, 8, z, "soul_lantern")
                    else:
                        self.put(x, 7, z, "deepslate_tile_slab")
        for x in (-15, -11, -7, 7, 11, 15):
            self.box(x, 0, 40, x, 4, 40, TRIM)
            self.put(x, 3, 40, RUNE)
            self.put(x, 5, 40, "polished_deepslate_slab")
        for side in (-1, 1):
            for z in (6, 12, 18, 24, 30, 35):
                self.box(side*21, 0, z, side*21, 4, z, TRIM)
                self.put(side*21, 3, z, RUNE)
                self.put(side*21, 5, z, "polished_deepslate_slab")
            for z, y in [(43, 3), (39, 6), (33, 6)]:
                x = side * 6
                for n, block in enumerate((TRIM, RUNE, "chiseled_deepslate", "soul_lantern")):
                    self.put(x, y+n, z, block)

    def roof(self, cx, cz, y, rx, rz, courses):
        # Overhanging tile courses turn upwards at the four corners.
        for dx in range(-rx, rx+1):
            for dz in range(-rz, rz+1):
                a, b = rx-abs(dx), rz-abs(dz)
                layer = min(a, b)
                if layer >= courses:
                    continue
                x, z = cx+dx, cz+dz
                lip = max(0, 2-max(a, b))
                h = y + layer + lip
                edge = RIM if layer == 0 else TILE
                self.box(x, y-1+layer, z, x, h-1, z, edge)
                if a == b:
                    self.put(x, h, z, GOLD if not a else RIM)
                    self.put(x, h+1, z, "deepslate_tile_slab")
                else:
                    direction = ("west" if dx > 0 else "east") if a < b else ("north" if dz > 0 else "south")
                    self.put(x, h, z, "deepslate_tile_stairs", facing=direction)
                if a == b == 0:
                    self.pendant(x, y-1, z, 2)

    def chamber(self, y, rx, rz):
        # Tiered sanctuary with high lancet windows and alternating ribs.
        for x in range(-rx, rx+1):
            for z in range(16-rz, 17+rz):
                a, b = abs(x), abs(z-16)
                wall = a == rx or b == rz
                inlay = max(a, b) in (3, 4, 8) and (min(a, b) <= 1 or a == b or max(a,b) == 4)
                self.put(x, y, z, RUNE if inlay else TRIM if a <= 2 or max(a,b) <= 3 else STONE)
                if not wall:
                    continue
                d = a if b == rz else b
                for i in range(1, 7):
                    block = self.masonry()
                    if i in (1, 6):
                        block = TILE
                    elif d % 4 == 2:
                        block = "purple_stained_glass" if y > 5 else "tinted_glass"
                    elif d % 4 == 0:
                        block = RUNE if i in (2, 5) else TRIM
                    self.put(x, y+i, z, block)
        for side in (-1, 1):
            for t in (-1, 1):
                self.pier(side*(rx-1), y, 16+t*(rz+1), 5)
                self.pier(side*(rx+1), y, 16+t*4, 5)
                self.pier(side*4, y, 16+t*5, 6)
                self.put(side*4, y+4, 16+t*5, "shroomlight")
            self.pier(side*4, y, 17+rz, 5)
            self.pier(side*4, y, 15-rz, 5)
            for t in (-1, 1):
                self.pier(side*(rx+1), y, 16+t*(rz-1), 5)
                self.put(side*rx, y+3, 16+t*6, LIGHT)
        if y < 19:
            # Close the gap between the inner eave and the smaller floor above.
            for x in range(1-rx, rx):
                for dz in range(1-rz, rz):
                    if abs(x) == rx-1 or abs(dz) == rz-1:
                        self.put(x, y+7, 16+dz, TILE)
        # The lower eaves meet the next storey. The crown caps the top hall.
        self.roof(0, 16, y+6, rx+2, rz+2, 3 if y < 19 else 6)

    def stair(self, x, y, z, dz):
        for i in range(7):
            k = z + dz*i
            level = y+i+1
            self.box(x-1, y+1, k, x+1, level-1, k, STONE)
            self.box(x-1, level, k, x+1, level+3, k, AIR)
            self.box(x-1, level, k, x+1, level, k, "polished_deepslate_stairs",
                     facing="south" if dz == 1 else "north")
            for j in (x-2, x+2):
                self.put(j, level, k, RUNE)
                self.put(j, level+1, k, "polished_deepslate_slab")

    def towers(self):
        for side in (-1, 1):
            x = side * 13
            self.box(x-3, 6, 31, x+3, 6, 37, TILE)
            self.box(x-2, 7, 32, x+2, 9, 36, BRICK)
            self.box(x-3, 10, 31, x+3, 10, 37, RIM)
            for dx in (-2, 2):
                for z in (32, 36):
                    self.pier(x+dx, 10, z, 5)
                    self.box(x+dx, 7, z, x+dx, 9, z, TRIM)
            for i in (-1, 0, 1):
                self.put(x+i, 8, 37, LIGHT if not i else RUNE)
            self.roof(x, 34, 15, 4, 4, 5)
            self.box(x, 20, 34, x, 21, 34, "chiseled_deepslate")
            self.put(x, 22, 34, "lightning_rod")
            self.box(x, 14, 34, x, 17, 34, "chain", axis="y")
            self.put(x, 13, 34, GOLD)
            self.put(x, 12, 34, "ochre_froglight")
            self.put(x, 11, 34, RUNE)
            for dx, dz in DIRECTIONS.values():
                self.put(x+dx, 12, 34+dz, "waxed_cut_copper_stairs",
                         facing="east" if dx < 0 else "west" if dx else "north" if dz > 0 else "south")

    def ram(self):
        # Relief on the south facade. The horns curl back towards the eyes.
        self.box(-3, 6, 29, 3, 9, 29, AIR)
        self.box(-2, 10, 29, 2, 10, 29, AIR)
        for side in (-1, 1):
            self.pier(side*4, 5, 30, 6)
            self.put(side*3, 10, 30, GOLD)
            self.pendant(side*4, 10, 31)
        for i, width in enumerate((1, 1, 2, 3, 3, 3, 2, 1)):
            y = 13+i
            self.box(-width, y, 27, width, y, 31, BRICK)
            for x in range(-width, width+1):
                dark = (i == 3 and abs(x) == 2) or (i == 0 and abs(x) == 1)
                self.put(x, y, 32, TILE if dark else BONE)
                if abs(x) < width and i < 5:
                    self.put(x, y, 33, BONE)
        self.put(0, 18, 33, "amethyst_block")
        self.put(0, 19, 33, RUNE)
        for side in (-1, 1):
            self.put(side*2, 16, 33, LIGHT)
            self.put(side*2, 17, 33, TILE)
            self.put(side, 13, 33, TILE)
            # x, bottom, top. Leave a visible hole inside each horn.
            for a, low, high in [(3,18,21), (4,19,22), (5,21,23), (6,22,23),
                                 (7,22,23), (8,21,22), (9,19,21), (10,17,20),
                                 (9,16,18), (8,15,16), (7,15,15), (6,15,16), (6,17,17)]:
                front = 33 if a <= 5 else 32 if high >= 19 else 33
                for y in range(low, high+1):
                    material = GOLD if a == 4 else BONE
                    self.box(side*a, y, 31, side*a, y, front, material)
            self.put(side*6, 18, 33, "end_rod", facing="up")

    def sanctuary(self):
        # The Dipper over the altar doubles as the hall's northern light source.
        self.box(-5, 21, 8, 5, 25, 8, TILE)
        for x, h in [(-5, 24), (-3, 23), (-2, 23), (0, 23), (1, 22),
                     (2, 23), (3, 23), (4, 24), (4, 22), (3, 21)]:
            self.put(x, h, 8, RUNE)
        for x, h in [(-5, 25), (-4, 24), (-2, 24), (0, 22), (1, 21), (4, 21), (4, 25)]:
            self.put(x, h, 8, LIGHT)
        # Seven recessed stars inside a square border, and a skylight above it.
        for x, z in [(-3, 12), (-2, 15), (0, 16), (2, 15), (3, 12), (1, 11), (-1, 11)]:
            self.put(x, 19, z, LIGHT)
        self.box(-2, 19, 12, 2, 19, 14, RUNE)
        self.put(*SHRINE, ALTAR)
        for side in (-1, 1):
            x = side*3
            self.put(x, 20, 10, MOD+"goat_horn_pedestal")
            self.box(x, 21, 10, x, 22, 10, BONE)
            self.put(x+side, 22, 10, BONE)
            self.put(x+side, 23, 10, BONE)
            self.put(x+side, 24, 10, "end_rod", facing="up")
            self.pendant(side*3, 30, 16, 5)
        self.box(-6, 30, 11, 6, 30, 21, TILE)
        for x in range(-4, 5):
            for z in range(12, 21):
                d = abs(x)+abs(z-16)
                if d <= 4:
                    self.put(x, 30, z, RUNE if d == 4 else "purple_stained_glass")
        for side in (-1, 1):
            for x in (-6, 6):
                self.put(x, 31, 16+side*5, GOLD)
                self.put(x, 32, 16+side*5, "lightning_rod")
        for side in (-1, 1):
            for r in range(1, 6):
                self.put(side*r, 31, 16, RIM)
                self.put(0, 31, 16+side*r, RIM)
        for y, r, block in [(31, 1, TILE), (32, 1, RIM), (33, 0, GOLD), (34, 0, LIGHT), (35, 0, "lightning_rod")]:
            self.box(-r, y, 16-r, r, y, 16+r, block)

    def build(self):
        self.foundation()
        for storey in [(5, 14, 13), (12, 12, 11), (19, 10, 9)]:
            self.chamber(*storey)
        self.towers()
        self.ram()
        self.sanctuary()
        for side in (-1, 1):
            self.stair(side*10, 5, 21, -1)
            self.stair(side*6, 12, 11, 1)
            for x, y, z in [(side*8, 6, 7), (side*9, 13, 10), (side*3, 13, 9)]:
                self.put(x, y, z, "chiseled_deepslate")
                self.put(x, y+1, z, "soul_lantern")
            for x, y, z in [(side*10, 6, 23), (side*6, 13, 9), (side*6, 20, 19)]:
                self.put(x, y-1, z, LIGHT)
        self.put(*CAGE, "spawner")
        for pos in CHESTS:
            self.put(*pos, "chest", facing="south", type="single")
        for x, y, z in GUARDS:
            i, j, k = local(x, y, z)
            self.guards.append({
                "pos": tag_list(6, [i+0.5, float(j), k+0.5]),
                "blockPos": tag_list(3, [i, j, k]),
                "nbt": tag_compound({"id": tag_string(MOD+"ancient_cultist"),
                                     "PersistenceRequired": (1, 1), "Rotation": tag_list(5, [0., 0.])})})

        root = self.root()
        for row in root["blocks"][1][1]:
            pos = tuple(row["pos"][1][1])
            if pos == local(*SHRINE):
                row["nbt"] = tag_compound({"id": tag_string(ALTAR), "temple_altar": (1, 1)})
            elif pos == local(*CAGE):
                row["nbt"] = tag_compound({
                    "id": tag_string("minecraft:mob_spawner"),
                    "SpawnData": tag_compound({
                        "entity": tag_compound({"id": tag_string(MOD+"ancient_cultist")}),
                        "custom_spawn_rules": tag_compound({
                            "block_light_limit": tag_compound({"min_inclusive": tag_int(0), "max_inclusive": tag_int(10)})})}),
                    "MinSpawnDelay": (2, 320), "MaxSpawnDelay": (2, 520), "Delay": (2, 100),
                    "SpawnCount": (2, 1), "MaxNearbyEntities": (2, 3),
                    "SpawnRange": (2, 3), "RequiredPlayerRange": (2, 9)})
            elif pos in [local(*point) for point in CHESTS]:
                row["nbt"] = tag_compound({"id": tag_string("minecraft:chest"),
                                           "LootTable": tag_string(MOD+"chests/"+NAME)})
        return root


def validate(temple, root):
    path = DATA/"structures"/(NAME+".nbt")
    if not CHECK:
        write_template(path, root)
    assert gzip.decompress(path.read_bytes()) == b"\x0a\0\0" + write_payload(10, root), "Outdated temple NBT"
    saved = read_template(path)
    tiles = {}
    for row in saved["blocks"]:
        pos = tuple(row["pos"])
        state = saved["palette"][row["state"]]
        tiles[pos] = state["Name"], tuple(sorted(state.get("Properties", {}).items()))
    assert tiles == temple.blocks
    assert saved["size"] == list(temple.size)
    assert [tuple(e["blockPos"]) for e in saved["entities"]] == [local(*p) for p in GUARDS]
    nbt = {tuple(b["pos"]): b["nbt"] for b in saved["blocks"] if "nbt" in b}
    assert nbt[local(*SHRINE)]["id"] == ALTAR
    assert nbt[local(*CAGE)]["SpawnData"]["entity"]["id"] == MOD+"ancient_cultist"
    for x, y, z in CHESTS:
        assert nbt[local(x, y, z)]["LootTable"] == MOD+"chests/"+NAME
        assert tiles[local(x, y+1, z)][0] == AIR

    # Walk in from the approach using only level ground or correctly oriented stairs.
    def name(x, y, z):
        return tiles.get(local(x, y, z), (AIR,))[0]

    for y, radius in [(12, 13), (19, 11)]:
        for i in range(1-radius, radius):
            for side in (-1, 1):
                assert name(i, y, 16+side*(radius-1)) != AIR
                assert name(side*radius, y, 16+i) != AIR
    start = (0, 1, 44)
    seen = {start}
    queue = deque([start])
    while queue:
        x, y, z = queue.popleft()
        for facing, (dx, dz) in DIRECTIONS.items():
            for dy in (0, 1):
                i, j, k = p = (x+dx, y+dy, z+dz)
                floor = name(*p)
                if p in seen or floor == AIR or floor.endswith(("slab", "lantern", "chest")):
                    continue
                if dy and (not floor.endswith("stairs") or dict(tiles[local(*p)][1])["facing"] != facing):
                    continue
                if name(i, j+1, k) == name(i, j+2, k) == name(x, j+2, z) == AIR:
                    seen.add(p)
                    queue.append(p)
    for x, y, z in CHESTS+[SHRINE]:
        assert (x, y-1, z+1) in seen, (x, y, z)
    for x, y, z in GUARDS:
        assert (x, y-1, z) in seen, (x, y, z)
    for x, y, z in [SHRINE]+GUARDS:
        assert all(name(x, y+i, z) == AIR for i in (1, 2, 3))
    for side in (-1, 1):
        for x, y, z, dz in [(10, 5, 21, -1), (6, 12, 11, 1)]:
            for i in range(7):
                for lane in (-1, 0, 1):
                    assert (x*side+lane, y+i+1, z+i*dz) in seen
    print(f"{saved['size']}, {len(tiles)} blocks. Both stairs, 4 guards, 3 chests, spawner and altar checked.")


if __name__ == "__main__":
    temple = Temple()
    validate(temple, temple.build())
    resource("loot_tables/chests/"+NAME, {"type": "minecraft:chest", "pools": [
        loot(MOD+"star_rune_shard", 1, 2), loot(MOD+"qi_crystal_shard", 2, 4),
        loot(MOD+"ancient_cloth", 1, 2, .6), loot("iron_ingot", 3, 6, .75),
        loot("golden_apple", chance=.2), loot(MOD+"ancient_goat_page", chance=.18),
        loot(MOD+"goat_horn_spike_scroll_fragment", chance=.22)]})

