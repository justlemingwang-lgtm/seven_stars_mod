"""Native-resolution Seven Stars sprites. Run from the repository root with Pillow."""
from pathlib import Path
import json
from PIL import Image, ImageDraw

ROOT = Path("src/main/resources/assets/sevenstars")
PAL = {
    'stone': '212533 353e4d 485460 536271 657480 84909c',
    'purple': '1b162b 29203f 3a3054 50416e 705998 a284c7',
    'teal': '0f2934 174854 20636b 29868b 55b6ac 99e6ce',
    'wood': '261921 482832 6a4036 875339 ac7344 d5a159',
    'gold': '51262a 884527 b46b29 eaa638 ffd869 fff1ae',
    'ice': '102646 1b4570 257fb0 45b8e8 83e8ff e8ffff',
    'jade': '10292f 0c4c55 128286 27c6af 7cf8da defff1',
    'bone': '30232e 604342 967263 c6a47a e9d4a4 fff6d2',
    'red': '341428 671630 9c2132 d5342c ff7043 ffcc79',
    'violet': '221632 432461 633697 9257d9 ca8cff f5dfff',
    'steel': '161624 303042 535970 838fa1 c0ced5 f4ffff'
}
for key, ramp in PAL.items():
    PAL[key] = ['#'+c for c in ramp.split()]
sprites = {}


def canvas():
    global img, pen
    img = Image.new('RGBA', (16,16))
    pen = ImageDraw.Draw(img)


def shade_facets(surface):
    """Light the exposed pixels of the drawing without expanding the silhouette."""
    pixels=surface.load()
    def exposed(x,y):
        return not (0<=x<16 and 0<=y<16) or not pixels[x,y][3]
    for y in range(16):
        for x in range(16):
            if exposed(x,y): continue
            light=exposed(x,y-1)+exposed(x-1,y)
            dark=exposed(x,y+1)+exposed(x+1,y)
            if not (light or dark): continue
            r,g,b,a=pixels[x,y]
            # Group highlights, leave thin strokes and internal details intact.
            value=light-dark
            if value>0:
                pixels[x,y]=tuple(c+(255-c)*value//10 for c in (r,g,b))+(a,)
            elif value<0 and max(r,g,b)>105:
                pixels[x,y]=tuple(c*(10+value)//10 for c in (r,g,b))+(a,)


def save(name, folder='block'):
    if folder in ('item','mob_effect') and img.getextrema()[3][0]==0:
        shade_facets(img)
    sprites[folder+'/'+name] = img
    img.save(ROOT/'textures'/folder/(name+'.png'))


def model(folder, name, **textures):
    path = ROOT/'models'/folder/(name+'.json')
    data = json.loads(path.read_text(encoding='utf8'))
    data['textures'] = {k:'sevenstars:'+folder+'/'+v for k,v in textures.items()}
    path.write_text(json.dumps(data, indent=2)+'\n',encoding='utf8')


def rect(box,c): pen.rectangle(box,c)
def line(points,c): pen.line(points,c)
def dot(x,y,c): pen.point((x,y),c)
def poly(points,c): pen.polygon(points,c)
def border(k,c): pen.rectangle((k,k,15-k,15-k),outline=c)


def bevel(p):
    # Two lit faces and two shaded faces, broken into short pixel runs.
    for i in range(16):
        dot(i,0,p[4 if 2<=i<=7 else 3])
        dot(0,i,p[3 if i<10 else 2])
        dot(15,i,p[2 if i<9 else 1])
        dot(i,15,p[2 if i<4 else 1])


def tile(palette, bricks=False, planks=False):
    canvas()
    p = PAL[palette]
    for y in range(16):
        for x in range(16):
            noise = (17*x+67*y+11*x*y+23*(x//3)+31*(y//2))%101
            v = 3 + (noise > 85) - (noise < 19)
            if bricks or planks:
                j = (x+4*(y//4%2))%8
                if planks: v = 2+((x//4+y*7)%3==1)+(noise<11)
                if y%4==3 or (j==7 and not planks): v = 0 if not planks else 1
                elif y%4==0 or (j==0 and not planks): v = 4 if noise>22 else 3
                elif y%4==2: v -= 1
            dot(x,y,p[v])
    return p


def panel(palette, metal='gold'):
    p = tile(palette)
    m = PAL[metal]
    bevel(p); border(1,p[3]); border(2,p[1])
    for x in (1,13):
        for y in (1,13):
            rect((x,y,x+1,y+1),m[2]); dot(x,y,m[4])
    return p


def diamond(x,y,r,c):
    poly([(x,y-r),(x+r,y),(x,y+r),(x-r,y)],c)


def seal(color, motif):
    c = PAL[color]
    if motif=='triangle':
        for offset,tint in [(1,c[0]),(0,c[3])]:
            line([(7,3+offset),(8,3+offset),(13,12+offset),(2,12+offset),(7,3+offset)],tint)
        line([(6,5),(7,3),(8,3),(9,5)],c[5])
        rect((7,7,8,9),c[4]); rect((6,9,9,9),c[3])
        for x in (3,12): dot(x,12,c[5])
    elif motif=='star':
        for x,y in [(7,3),(8,12),(3,8),(12,7)]:
            line([(7,7),(x,y)],c[3])
        diamond(7,7,3,c[2]); diamond(7,7,2,c[4]); dot(7,7,c[5])
        for x,y in ((4,4),(11,4),(4,11),(11,11)): dot(x,y,c[4])
    elif motif=='eye':
        poly([(2,7),(6,4),(9,4),(13,7),(9,11),(6,11)],c[0])
        poly([(3,7),(6,5),(9,5),(12,7),(9,10),(6,10)],c[3])
        rect((7,5,8,10),c[0]); line([(5,7),(7,5)],c[5])
    elif motif=='horn':
        for s in (1,-1):
            x = 7 if s==1 else 8
            line([(x,11),(x-4*s,7),(x-4*s,4),(x-2*s,3)],c[2])
            line([(x,10),(x-3*s,7),(x-3*s,4)],c[4])
            dot(x-2*s,3,c[5])
        rect((6,10,9,12),PAL['red'][2]); rect((7,10,8,11),PAL['gold'][4])


def masonry():
    for name,material in [('triangle_stone_bricks','stone'),('star_cursed_bricks','purple'),('qi_crystal_bricks','teal')]:
        p=tile(material,bricks=True)
        save(name)
        if material!='teal':
            p=tile(material,bricks=True)
            for path in [[(5,0),(6,2),(4,5),(6,7),(5,10),(8,13),(8,15)],[(6,7),(9,6),(13,8),(15,7)],[(5,10),(2,12),(0,12)]]:
                line([(x+1,y) for x,y in path],p[4]); line(path,p[0])
            save('cracked_'+name)
    for name,p,c,symbol in [
        ('star_rune_tiles','purple','violet','star'),('triangle_rune_tiles','stone','jade','triangle'),
        ('qi_sapping_triangle_tile','stone','red','triangle'),('azure_butcher_spawn_rune','purple','red','eye'),
        ('goat_horn_altar','purple','bone','horn'),('goat_horn_pedestal','stone','bone','horn'),
        ('star_hoof_charm_block','wood','gold','star'),('frozen_observatory','teal','ice','star'),
        ('abandoned_kennel','wood','red','eye'),('abandoned_stable','wood','bone','horn')]:
        panel(p); seal(c,symbol); save(name)
        if name in ('azure_butcher_spawn_rune','abandoned_stable','abandoned_kennel','frozen_observatory'):
            model('block',name,all=name)
    p=tile('stone')
    for x in (1,5,10,14): line([(x,0),(x,15)],p[1])
    for y in (0,13):
        rect((0,y,15,y+2),p[0]); line([(0,y+1),(15,y+1)],PAL['teal'][3])
    diamond(7,7,4,p[0]); diamond(7,7,3,PAL['teal'][2]); diamond(7,7,1,PAL['jade'][4])
    save('triangle_core_pillar')
    for name,pal in [('qicrystal_ore','steel'),('deepslate_qicrystal_ore','stone')]:
        p=tile(pal)
        for x,y in [(2,3),(5,10),(11,1),(13,7),(10,13),(7,5),(1,14)]:
            line([(x-1,y+1),(x+1,y-1)],PAL['jade'][1])
            line([(x,y+1),(x+2,y-1)],PAL['jade'][3]); dot(x+1,y-1,PAL['jade'][5])
        save(name,'item')
    panel('teal','jade')
    for i in range(4): diamond(7,7,6-i,PAL['jade'][2+i])
    save('qicrystal_block','item')


def lights():
    for name,base,light in [('soul_calming_lamp','stone','teal'),('soul_calming_lamp_active','teal','jade'),
                            ('qi_crystal_lamp','teal','ice'),('frost_marrow_candle','stone','ice')]:
        p=panel(base)
        q=PAL[light]
        rect((3,3,12,12),q[1])
        if name=='frost_marrow_candle':
            rect((6,9,9,12),PAL['bone'][3]); line([(6,9),(6,12)],PAL['bone'][5])
            poly([(8,2),(10,6),(9,8),(6,8),(5,6)],q[3]); rect((7,6,8,8),q[5])
        else:
            for y in range(3,13):
                for x in range(3,13):
                    d=abs(x-7.5)+abs(y-7.5)
                    v=5 if d<=2 else 4 if d<=4 else 3 if d<=6 else 2
                    dot(x,y,q[v-(name=='soul_calming_lamp')])
            for x in (4,11):
                line([(x,3),(x,12)],p[0])
                dot(x,7,PAL['gold'][4])
            for y in (2,13): line([(6,y),(9,y)],PAL['gold'][3])
        save(name)
    panel('purple','teal'); save('azure_soul_container_bottom')
    for suffix,c in [('', 'teal'),('_active','jade'),('_summoned','red')]:
        name='azure_soul_container'+suffix
        panel('purple','gold'); seal(c,'eye')
        save(name+'_side')
        panel('purple','gold'); seal(c,'star'); save(name+'_top')
        model('block',name,side=name+'_side',top=name+'_top',bottom='azure_soul_container_bottom')
    for broken in (False,True):
        name='azure_seal_chain'+('_broken' if broken else '')
        canvas()
        for y in (-3,3,9,15):
            p=PAL['steel' if broken else 'gold' if y==3 else 'teal']
            pen.rounded_rectangle((5,y,10,y+7),radius=2,outline=p[1],width=2)
            line([(6,y+5),(6,y+1),(9,y+1),(9,y+6),(7,y+6)],p[3])
            line([(6,y+3),(6,y+1),(8,y+1)],p[5])
        if broken: rect((4,6,11,9),(0,0,0,0))
        save(name); model('block',name,cross=name,particle=name)


def carpentry():
    g,b,s=PAL['gold'],PAL['bone'],PAL['steel']
    for side in ('top','bottom','front','left','right','back'):
        p=tile('wood',planks=True)
        bevel(p)
        if side=='top':
            rect((2,2,10,12),b[2]); rect((3,3,9,11),b[4])
            for y in (5,7,9): line([(4,y),(8-(y%3),y)],b[2])
            rect((10,10,13,13),s[0]); rect((11,11,12,11),PAL['violet'][3])
            line([(9,10),(13,3)],s[1]); line([(10,8),(14,2)],s[5]); line([(12,7),(14,4)],s[4])
            rect((2,2,10,2),b[5])
        elif side!='bottom':
            rect((0,0,15,2),p[1]); line([(0,0),(15,0)],p[5])
            rect((2,4,13,11),p[0])
            for x in (0,13):
                rect((x,3,x+2,15),p[2]); line([(x+1,3),(x+1,14)],p[4])
                dot(x+1,4,g[4]); dot(x+1,13,g[4])
            if side in ('front','back'):
                for y in (4,8):
                    rect((3,y,12,y+2),p[3]); line([(3,y),(12,y)],p[4]); rect((7,y+1,8,y+1),g[4])
            else:
                for i,color in enumerate(['red','teal','gold','purple']):
                    x=4+i*2
                    rect((x,5+i%2,x+1,10),PAL[color][2]); line([(x,7),(x+1,7)],b[4])
        save('writing_table_'+side)
    p=tile('wood')
    for i in (0,2,4,6): border(i,p[1 if i==0 else 2])
    line([(2,0),(6,5),(5,7),(9,11)],p[0]); dot(8,8,PAL['red'][2]);save('chopping_stump')
    for name in ('cleaver_rack','claw_trophy_rack'):
        p=tile('wood',planks=True); bevel(p)
        for y in (3,11): rect((1,y,14,y+1),p[1])
        if name=='cleaver_rack':
            rect((2,7,12,8),p[4]); rect((7,5,13,10),s[1]); rect((8,6,12,9),s[3])
            rect((8,10,13,10),s[5]); dot(12,6,s[0]); line([(10,8),(12,10)],PAL['red'][2])
        else:
            for x in (3,7,11):
                poly([(x,4),(x+2,4),(x+2,9),(x,12)],b[2]); line([(x,11),(x+1,5)],b[4])
        save(name)


def equipment():
    g,s,b,r,q,t=map(PAL.get,['gold','steel','bone','red','ice','jade'])
    def rod(n):
        canvas()
        for i in range(1,n+1):
            dot(i,15-i,g[2] if i%3 else b[4])
            dot(i,16-i,b[1]); dot(i-1,15-i,b[2])
        dot(1,14,g[4])
    def emit(name,remap=False):
        save(name,'item')
        if remap: model('item',name,layer0=name)
    rod(6)
    poly([(4,8),(11,1),(14,4),(14,7),(8,13),(5,10)],s[2])
    poly([(5,8),(11,2),(14,5),(8,11)],s[3])
    line([(4,8),(11,1)],s[4]); line([(8,13),(14,7)],s[5])
    line([(8,12),(14,6)],s[4]); dot(12,4,s[0])
    for x,y in [(9,10),(10,11),(11,9),(14,6),(8,12)]: dot(x,y,r[2]);dot(x,y-1,r[1])
    line([(4,9),(7,12)],g[2]);dot(5,10,g[4]); emit('bloody_cleaver')
    rod(11)
    line([(8,5),(10,7)],g[4]);line([(7,6),(9,8)],g[2])
    poly([(8,5),(11,2),(14,1),(13,5),(10,7)],q[2])
    line([(8,5),(14,1)],q[5]); line([(10,6),(14,1)],q[4])
    line([(8,6),(5,5),(4,3)],g[3]);dot(6,5,g[5])
    line([(9,7),(11,10),(13,10)],g[3]); dot(9,6,g[5]); emit('star_hoof_spear')
    rod(9)
    line([(2,12),(7,7)],q[3])
    poly([(6,5),(8,6),(7,9),(10,8),(11,11),(12,7)],q[2])
    line([(6,5),(8,7),(11,9),(12,7)],q[4])
    poly([(8,5),(9,2),(13,1),(14,5),(11,7)],q[3])
    line([(8,5),(10,2),(13,1)],q[5]); line([(10,6),(13,2)],q[4])
    dot(11,4,q[5]); line([(6,7),(8,9)],g[3]); dot(7,8,g[5]);emit('frost_marrow_wand')
    rod(6)
    poly([(5,9),(7,5),(10,3),(14,2),(11,5),(10,8),(7,11)],s[2])
    line([(5,9),(7,5),(10,3),(14,2)],b[5]); line([(7,9),(9,5),(13,3)],b[3])
    line([(9,4),(9,6),(8,6),(10,8)],s[0])
    line([(3,7),(8,12)],r[2]); line([(3,6),(6,9)],r[4]); dot(6,10,g[4]);emit('cracked_claw_dagger')
    canvas()
    rect((6,1,9,4),g[3]);rect((7,2,8,3),s[1])
    poly([(3,11),(4,6),(6,4),(9,4),(11,6),(12,11)],g[2])
    rect((5,6,9,10),g[3]);line([(5,8),(6,5),(8,5)],g[5])
    rect((2,11,13,12),g[3]);line([(3,11),(11,11)],g[5]);rect((7,13,8,14),g[2])
    diamond(8,8,1,t[4]);emit('star_rein_bell')
    for name,p in [('ice_dipper_gauge',q),('qi_hunter_collar',r)]:
        canvas()
        pen.rounded_rectangle((2,2,13,13),radius=5,outline=p[2],width=3)
        pen.rounded_rectangle((2,2,13,13),radius=5,outline=p[4])
        if name=='ice_dipper_gauge':
            diamond(7,7,4,q[1]);line([(5,10),(10,4)],q[5]);dot(7,7,g[4])
        else:
            diamond(8,12,2,g[3]);dot(8,12,g[5]);dot(3,6,g[3]);dot(12,6,g[3])
        emit(name,True)
    for name,p in [('goat_horn_spike',b),('triangle_shard_projectile',t),('light_wave_projectile',q)]:
        canvas()
        poly([(2,10),(13,2),(9,13)],p[2]); line([(2,10),(13,2)],p[5]);line([(9,12),(13,2)],p[4])
        line([(6,10),(11,5)],p[3]); emit(name)
    for name,p,symbol in [('azure_dragon_scale',t,None),('azure_dragon_eye',t,'eye'),('lost_star_magic_token',g,'star')]:
        canvas()
        if symbol is None:
            poly([(3,4),(9,2),(13,5),(11,11),(6,14),(2,9)],p[2])
            line([(2,8),(6,12),(11,9),(13,5)],g[3])
            line([(3,6),(7,9),(12,5)],p[4]); line([(5,4),(9,3)],p[5])
        else: seal('jade' if p==t else 'gold',symbol)
        emit(name,True)


def scrolls(only=None):
    b,g=PAL['bone'],PAL['gold']
    glyphs = {
        'seven_stars_scroll': ('gold', ['..#..','#.#.#','.###.','#.#.#','..#..']),
        'light_wave': ('ice', ['....#','...#.','..#..','.#...','#....']),
        'seven_stars': ('violet', ['#..#.','.#..#','..##.','..#..','.#...']),
        'six_swords': ('teal', ['#.#.#','#.#.#','#.#.#','#####','..#..']),
        'golden_finger': ('gold', ['..#..','..#..','.#.#.','.#.#.','#####']),
        'azure_dragon_scroll': ('jade', ['#.#.#','.####','##...','..###','.##..']),
        'pegasus_scroll': ('ice', ['#####','.###.','####.','..##.','...#.']),
        'ice_dipper_scroll': ('ice', ['#.#.#','.###.','#####','.###.','#.#.#']),
        'hound_claw_scroll': ('red', ['.#.#.','.#.##','#.#.#','#.##.','..#..']),
        'goat_horn_scroll': ('bone', ['#...#','#...#','.#.#.','.###.','..#..']),
        'chop_scroll': ('red', ['..###','..###','.####','.#...','#....']),
        'triangle_scroll': ('jade', ['..#..','.#.#.','.#.#.','#...#','#####'])
    }
    for name,(color,glyph) in glyphs.items():
        if only is not None and name != only: continue
        canvas()
        c=PAL[color]
        rect((3,2,12,13),b[3]);rect((4,3,11,12),b[4]);rect((5,4,11,10),c[0])
        for y,row in enumerate(glyph):
            for x,cell in enumerate(row):
                if cell=='#': dot(6+x,5+y,c[5 if y<2 else 4])
        for y in (1,12):
            rect((2,y,13,y+2),b[1]);rect((3,y,12,y+1),c[2]);line([(4,y),(11,y)],c[3])
            for x in (2,13): dot(x,y+1,g[4])
        save(name,'item')


if __name__ == '__main__':
    masonry()
    lights()
    carpentry()
    equipment()
    scrolls()
    print(f'{len(sprites)} native 16x16 sprites')
    # Render the source pixels at integer scale for inspection.
    sheet=Image.new('RGB',(20*9,20*((len(sprites)+8)//9)), '#162132')
    for i,sprite in enumerate(sprites.values()):
        sheet.paste(sprite,(2+i%9*20,2+i//9*20),sprite)
    sheet.resize((sheet.width*6,sheet.height*6),Image.Resampling.NEAREST).save('docs/pixel_equipment.png')

