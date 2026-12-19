"""Architectural pass for the original town footprint. Coordinates are template-local."""
AIR = "minecraft:air"
STONE = "sevenstars:triangle_stone_bricks"
RUNE = "sevenstars:triangle_rune_tiles"
PILLAR = "sevenstars:triangle_core_pillar"
WORN = "sevenstars:cracked_triangle_stone_bricks"
LAMP = "sevenstars:qi_crystal_lamp"
SLATE = "minecraft:deepslate_tiles"
TRIM = "minecraft:polished_deepslate"
CAP = "minecraft:chiseled_deepslate"
COPPER = "minecraft:waxed_oxidized_cut_copper"
BRASS = "minecraft:waxed_cut_copper"


def landmark(t):
    # Open sanctuary over a triangular pavement, with three stepped beacon towers.
    for x in range(31):
        for z in range(31):
            edge = min(x, z, 30-x, 30-z)
            dx = abs(x-15)
            for y in range(1,12):
                t.put(x,y,z,AIR)
            block = WORN if (x*37+z*13)%17 == 0 else STONE
            if edge in (0,3) or dx == 3: block = TRIM
            if dx <= 1: block = SLATE
            if 6 <= z <= 22 and (dx == (z-6)*5//8 or z == 22 and dx <= 10): block = RUNE
            if abs(x-15)+abs(z-16) in (3,4): block = COPPER
            if dx == 0 and z%4 == 0: block = RUNE
            t.put(x,0,z,block)
            if edge == 0 and dx > 3 and abs(z-15)>3:
                t.put(x,1,z,STONE if (x+z)%6 else CAP)
                if (x+z)%6 == 0: t.put(x,2,z,"minecraft:deepslate_brick_slab")
    for cx,cz,h in [(15,6,10),(5,22,8),(25,22,8)]:
        for y in range(1,h+1):
            radius = 2 if y==1 else 1 if y in (2,3,h-2,h) else 0
            for a in range(-radius,radius+1):
                for b in range(-radius,radius+1):
                    if abs(a)+abs(b)>radius+1: continue
                    block = {1:TRIM,2:CAP,3:COPPER,h-2:BRASS,h-1:LAMP,h:SLATE}.get(y,PILLAR)
                    t.put(cx+a,y,cz+b,block)
        t.put(cx,h+1,cz,"minecraft:deepslate_tile_slab")
    # The north threshold meets the code-built spiral. Keep the south approach open.
    for x in range(31):
        for y in range(1,6):
            if abs(x-15)<=4: t.put(x,y,0,TRIM if y in (1,5) else STONE)
    for x in (12,18):
        for y in range(1,7): t.put(x,y,1,CAP if y in (1,5) else LAMP if y==4 else PILLAR)
    for x in range(10,21):
        for z in range(3):
            t.put(x,6,z,SLATE)
            if 12 <= x <= 18: t.put(x,7,z,COPPER)
    t.put(15,5,1,RUNE)
    for x in (9,21):
        for z in (9,15,26):
            t.put(x,1,z,CAP)
            t.put(x,2,z,"minecraft:soul_lantern")


def repair_fixtures(t):
    def at(x,y,z):
        return t.blocks.get((x,y,z),(None,))[0]
    for (x,y,z),(block,props,nbt) in list(t.blocks.items()):
        if block in ('minecraft:chest','minecraft:netherite_block','sevenstars:soul_calming_lamp',
                     'minecraft:brewing_stand','sevenstars:triangle_rune_tiles') and y>1 and at(x,y-1,z)==AIR:
            t.put(x,y-1,z,TRIM if block!='minecraft:brewing_stand' else 'minecraft:polished_blackstone_bricks')
        if block == 'minecraft:lever' and at(x,y,z-1)==AIR:
            for j in range(1,y+1): t.put(x,j,z-1,TRIM)
        if block in ('minecraft:chain','minecraft:soul_lantern','minecraft:lantern') and y>1:
            if block != 'minecraft:chain' and at(x,y-1,z) not in (AIR,'minecraft:chain'): continue
            ceiling = y+1
            while at(x,ceiling,z)==AIR: ceiling += 1
            if ceiling-y>8 or at(x,ceiling,z) is None: continue
            for j in range(y+1,ceiling): t.put(x,j,z,'minecraft:chain',{'axis':'y','waterlogged':'false'})
            if block != 'minecraft:chain':
                t.put(x,y,z,block,{'hanging':'true','waterlogged':'false'})


def finish(t):
    w,h,d = t.size
    cx,cz = w//2,d//2
    doors = {p:v for p,v in t.blocks.items() if v[0]=='minecraft:jigsaw'}
    if t.name == 'entrance':
        landmark(t)
        t.blocks.update(doors)
        return
    # Use different stone, wood and copper bands to distinguish the districts.
    quiet = any(key in t.name for key in ('library','residential','living','archive','classroom','meditation'))
    forge = any(key in t.name for key in ('guard','prison','forge','workshop','control','barracks'))
    accent = 'minecraft:dark_oak_planks' if quiet else BRASS if forge else COPPER
    column = 'minecraft:stripped_dark_oak_log' if quiet else 'minecraft:polished_blackstone_bricks' if forge else PILLAR
    tall = h >= 14
    for x in range(w):
        for z in range(d):
            edge = min(x,z,w-1-x,d-1-z)
            dx,dz = abs(x-cx),abs(z-cz)
            bay = dx if z in (0,d-1) else dz
            if edge == 0:
                for y in range(1,h-1):
                    if t.blocks.get((x,y,z),(None,))[0] not in (STONE,TRIM): continue
                    block = WORN if (x*37+z*19+y*13)%23==0 else STONE
                    if y in (1,h-2) or tall and y%8==0: block = SLATE
                    if y==h-3: block = accent
                    if bay%6==3: block = CAP if y in (1,h-2) else column
                    if bay%6==0 and y%7==3: block = LAMP
                    t.put(x,y,z,block)
            if t.blocks.get((x,0,z),(None,))[0] == STONE:
                tile = STONE
                if edge==1: tile = SLATE
                elif edge==2: tile = accent
                elif dx==2 or dz==2: tile = TRIM
                elif dx%6==3 and dz%6==3: tile = CAP
                elif (x*41+z*79)%37==0: tile = WORN
                t.put(x,0,z,tile)
            # Coffered ceiling and corbels. No lowering above elevated stairs or galleries.
            if t.blocks.get((x,h-1,z),(None,))[0] == SLATE:
                if dx%6==3 or dz%6==3: t.put(x,h-1,z,TRIM)
                if dx%6==3 and dz%6==3: t.put(x,h-1,z,LAMP)
                if dx+dz==min(cx,cz)-2: t.put(x,h-1,z,accent)
            if tall or edge==0: continue
            if (dx%6==3 or dz%6==3) and h>=7:
                for drop in range(1, 1+(2 if edge==1 and h>=8 else 1)):
                    y = h-1-drop
                    if t.blocks.get((x,y,z),(None,))[0]==AIR:
                        t.put(x,y,z,accent if dx%6==dz%6==3 else TRIM)
            if edge==1 and (dx if z in (1,d-2) else dz)%6==3:
                if any(abs(px-x)+abs(pz-z)<=3 for px,py,pz in doors): continue
                if all(t.blocks.get((x,y,z),(None,))[0]==AIR for y in range(1,h-3)):
                    for y in range(1,h-2):
                        t.put(x,y,z,CAP if y in (1,h-3) else column)

    # The observation window used to run across the route to the sealed array.
    if t.name in ('observation_gallery','extension_observation'):
        for x in range(cx-1,cx+2):
            for y in range(1,4): t.put(x,y,2,AIR)
            t.put(x,4,2,accent)
    if t.name == 'control_hub':
        for z in (9,21):
            for x in range(cx-1,cx+2):
                for y in range(1,4): t.put(x,y,z,AIR)
                t.put(x,4,z,BRASS)
    if t.name in ('town_square','lower_hub','extension_crossroads','core_vault','sealed_array'):
        span = 5 if w<25 else 9
        for sx in (-1,1):
            for sz in (-1,1):
                x,z = cx+sx*span,cz+sz*span
                if all(t.blocks.get((x,y,z),(None,))[0]==AIR for y in range(1,h-3)):
                    for y in range(1,h-1):
                        t.put(x,y,z,CAP if y in (1,h-2) else LAMP if y==h-3 else column)
                    for dx,dz in ((1,0),(-1,0),(0,1),(0,-1)):
                        t.put(x+dx,h-2,z,accent)
    if t.name in ('library','extension_library','archive_annex'):
        for x in (cx-3,cx+3):
            for z in range(5,d-5):
                if z!=cz and t.blocks.get((x,1,z),(None,))[0]==AIR:
                    t.put(x,1,z,'minecraft:dark_oak_planks')
            t.put(x,2,5,'minecraft:lantern')
    if t.name in ('town_square','extension_crossroads'):
        # Bracketed pavilion, open below the beams on all four approaches.
        for x in range(cx-5,cx+6):
            for z in range(cz-5,cz+6):
                r=max(abs(x-cx),abs(z-cz))
                if r in (4,5):
                    t.put(x,6,z,SLATE if r==5 else BRASS)
                    if r==4: t.put(x,7,z,COPPER)
                if r==3: t.put(x,7,z,SLATE)
                if r==2: t.put(x,8,z,TRIM)
                if r==5 and (x==cx or z==cz): t.put(x,6,z,RUNE)
        for x in (cx-4,cx+4):
            for z in (cz-4,cz+4):
                for dx,dz in ((0,1),(1,0),(-1,0),(0,-1)):
                    t.put(x+dx,5,z+dz,BRASS)
                for y in range(1,6): t.put(x,y,z,CAP if y in (1,5) else PILLAR)
                t.put(x,7,z,CAP)
        for offset in (-2,2):
            for i in range(5,cx):
                t.put(i,0,cz+offset,COPPER)
                t.put(w-1-i,0,cz+offset,COPPER)
    if t.name in ('sealed_array','core_vault','extension_core_room'):
        # Suspended copper frame around the central seal.
        radius = 7 if t.name=='sealed_array' else 5
        for k in range(-radius,radius+1):
            y=h-4
            for x,z in ((cx+k,cz-radius),(cx-radius,cz+k),(cx+radius,cz+k),(cx+k,cz+radius)):
                if t.blocks[x,y,z][0]==AIR: t.put(x,y,z,BRASS if k%3 else COPPER)
                if abs(k)==radius and t.blocks[x,y+1,z][0]==AIR:
                    for j in range(y+1,h-1): t.put(x,j,z,'minecraft:chain')
    if t.name.startswith('treasure_room_'):
        # Frame each chest on a stone plinth, leaving a full block above its lid.
        for x,z in ((10,3),(17,10),(10,17),(3,10)):
            dx,dz=(1,0) if x==cx else (0,1)
            for side in (-2,2):
                for y in range(1,5): t.put(x+side*dx,y,z+side*dz,CAP if y==1 else PILLAR)
            for k in range(-2,3): t.put(x+k*dx,5,z+k*dz,BRASS if k else RUNE)
    repair_fixtures(t)
    # Keep approaches clear without deleting loot, special blocks or authored stairs.
    for x,y,z in doors:
        ax,az = (1 if x==0 else -1 if x==w-1 else 0),(1 if z==0 else -1 if z==d-1 else 0)
        for n in (1,2):
            for k in (-1,0,1):
                for up in (0,1,2):
                    p = x+ax*n+az*k,y+up,z+az*n+ax*k
                    if t.blocks.get(p,(None,))[0] in (STONE,TRIM,SLATE,CAP,PILLAR,WORN,column,accent,'minecraft:chain'):
                        t.put(*p,AIR)
    assert all(t.blocks[p]==v for p,v in doors.items()), t.name

