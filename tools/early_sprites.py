"""Native 16-pixel materials, relics and effects. Generate from the project root."""
import json
from PIL import Image, ImageDraw
import pixel_equipment as art
from pixel_equipment import ROOT, PAL, rect as box, poly as shape, dot, line, diamond, canvas

s,g,b,r,q,t,v,w,k = [PAL[p] for p in ('steel','gold','bone','red','ice','jade','violet','wood','stone')]


def asset(path, data):
    (ROOT/(path+'.json')).write_text(json.dumps(data,indent=2)+'\n','utf8')


def item(name, folder='item'):
    art.outline()
    art.save(name,folder)


def gleam(x,y,p):
    diamond(x,y,1,p[4])
    dot(x,y,p[5])


def rune(x,y,p):
    line([(x,y-3),(x-3,y+2),(x+3,y+2),(x,y-3)],p[4])
    dot(x,y,p[5])


def gem(name,p):
    canvas()
    shape([(2,9),(4,5),(10,1),(13,4),(12,9),(6,14),(2,13)],p[1])
    shape([(3,9),(4,5),(10,1),(8,7),(4,12)],p[3])
    shape([(8,7),(11,2),(12,4),(10,9),(5,13)],p[2])
    line([(3,9),(5,5),(10,2)],p[5])
    line([(3,10),(8,7),(11,8)],p[4])
    line([(8,7),(10,3)],p[4])
    dot(8,10,p[4]);dot(7,11,p[4])
    return name


def minerals():
    item(gem('qicrystal',t))
    gem('frost_marrow_crystal',q)
    shape([(8,13),(13,7),(14,10),(12,13)],q[2])
    line([(8,13),(13,7),(13,10)],q[5])
    dot(10,13,q[4]);item('frost_marrow_crystal')
    canvas()
    for i,(x,y,h) in enumerate([(3,8,2),(5,6,3),(7,4,4),(9,4,3),(11,6,2),(13,8,1)]):
        box((x-1,y,x,y+h+2),q[1]);line([(x-1,y),(x-1,y+h)],q[3])
        dot(x,y,q[5]);dot(x,y+h+1,q[4])
    line([(2,11),(7,13),(13,11)],q[2])
    gleam(7,6,q);item('frost_shell_fragment')
    canvas()
    shape([(1,11),(4,9),(7,5),(10,7),(14,11),(10,13),(4,13)],q[2])
    shape([(2,11),(7,5),(12,10),(8,9),(5,11)],q[4])
    line([(2,11),(5,9),(7,6),(9,8)],q[5])
    for x,y in [(3,5),(10,3),(12,6),(6,12),(10,10),(3,12)]:dot(x,y,q[5])
    item('frost_powder')
    canvas()
    shape([(2,6),(6,2),(12,3),(11,6),(14,9),(8,14),(2,12)],v[1])
    shape([(2,6),(6,2),(12,3),(9,6),(12,9),(7,12),(3,10)],v[2])
    line([(2,6),(6,2),(12,3)],v[4])
    line([(5,8),(9,5),(8,8),(10,8),(6,11)],g[4]);gleam(6,7,g)
    item('star_rune_shard')
    canvas()
    shape([(3,4),(13,2),(10,10),(5,14)],t[1])
    shape([(3,4),(10,6),(5,13)],t[3])
    line([(3,4),(13,2),(10,6),(3,4)],t[5])
    line([(10,6),(6,12)],t[4]);dot(7,6,t[5]);item('triangle_fragment')
    canvas()
    shape([(2,6),(8,1),(13,6),(12,11),(7,14),(3,11)],k[1])
    shape([(2,6),(8,1),(7,9),(3,11)],t[3])
    shape([(8,1),(13,6),(7,9)],t[2])
    line([(3,6),(7,9),(13,6)],g[4]);line([(7,9),(7,13)],g[2])
    line([(2,6),(8,1),(12,5)],t[5]);gleam(7,6,t)
    item('triangle_core')


def relics():
    canvas()
    shape([(1,12),(7,1),(8,1),(14,12),(12,14),(3,14)],k[1])
    shape([(2,12),(7,2),(8,2),(13,12)],t[1])
    line([(1,12),(7,1),(8,1),(14,12),(1,12)],g[3])
    line([(2,11),(7,2)],g[5]);line([(3,13),(12,13)],g[2])
    line([(4,11),(7,5),(8,5),(11,11),(4,11)],t[4])
    gleam(7,9,t)
    for x,y in [(7,2),(2,12),(13,12)]:
        diamond(x,y,1,g[4]);dot(x,y,t[1])
    item('triangle_armor')
    canvas()
    shape([(3,5),(7,3),(12,5),(11,10),(7,14),(4,11)],v[1])
    line([(3,5),(7,3),(12,5),(11,10),(7,14),(4,11),(3,5)],g[3])
    for x,d in [(1,1),(14,-1)]:
        for i,h in enumerate([2,4,6,7,8]):
            box((x+d*i,h,x+d*i,h+2),b[2])
            dot(x+d*i,h,b[5]);dot(x+d*i,h+1,b[4])
    diamond(7,9,2,g[3]);gleam(7,9,v);dot(7,12,b[4])
    item('goat_horn_armor')
    canvas()
    box((2,5,13,11),s[2]);box((3,3,12,8),s[3]);box((4,2,11,5),s[4])
    box((4,9,11,11),s[0]);box((3,4,4,8),s[4])
    line([(2,7),(7,8),(13,7)],g[2]);line([(3,6),(7,7),(12,6)],g[4])
    diamond(7,6,2,t[2]);gleam(7,6,t)
    for x in (2,12):box((x,9,x+1,12),s[3]);dot(x,12,g[4])
    item('qi_helmet')
    canvas()
    shape([(1,3),(4,2),(7,5),(8,5),(11,2),(14,3),(14,7),(12,7),(12,13),(3,13),(3,7),(1,7)],s[2])
    for x in (1,11):box((x,3,x+3,5),s[4]);line([(x,6),(x+3,6)],t[3])
    for y in (7,9,11):line([(3,y),(12,y)],s[3])
    diamond(7,9,4,g[1]);diamond(7,9,3,g[4]);diamond(7,9,2,t[1]);line([(7,7),(7,9),(9,9)],t[5])
    item('cooldown_chestplate')
    canvas()
    box((2,2,12,13),b[2]);box((3,5,13,12),b[4])
    shape([(2,2),(12,1),(13,10),(3,12)],v[1])
    line([(2,2),(12,1),(13,10),(3,12),(2,2)],g[3])
    line([(4,3),(5,10)],v[4]);diamond(8,6,3,t[2]);gleam(8,6,g)
    line([(10,11),(10,14),(11,13),(12,14),(12,11)],r[3])
    item('seven_stars_codex')
    for n in ['triangle_armor','goat_horn_armor','qi_helmet','cooldown_chestplate','seven_stars_codex','black_mane']:
        asset('models/item/'+n,dict(parent='minecraft:item/generated',textures={'layer0':'sevenstars:item/'+n}))


def remains():
    for name,p in [('pegasus_mane',b),('black_mane',s)]:
        canvas()
        for x,y,h in [(2,6,4),(4,5,7),(6,5,8),(8,4,6),(10,4,5)]:
            line([(x,y+h),(x+2,y+h-3),(x+2,y),(10,3)],p[1])
            line([(x,y+h-1),(x+1,y+h-3),(x+1,y),(10,3)],p[3])
            line([(x,y+2),(x+1,y),(9,3)],p[4])
        box((9,2,12,4),g[2]);line([(10,2),(12,4)],g[5]);dot(12,1,p[3])
        item(name)
    canvas()
    for x,y in [(4,4),(6,6),(8,8),(10,10)]:
        box((x-1,y-1,x+1,y+1),b[3]);dot(x,y,b[5])
    for x,y in [(2,4),(5,2),(10,13),(13,10)]:
        box((x-1,y-1,x+1,y+1),b[3]);box((x-1,y-1,x,y),b[5])
    line([(8,6),(7,8),(9,8),(8,10)],w[1]);item('cracked_claw_bone')
    canvas()
    shape([(3,12),(7,8),(8,3),(13,4),(12,9),(8,12),(2,13)],b[2])
    shape([(3,12),(7,8),(8,4),(11,5),(9,9)],b[4])
    line([(3,12),(7,8),(8,4)],b[5]);line([(8,3),(13,4)],r[2]);item('hound_fang')
    canvas()
    shape([(2,5),(6,2),(12,4),(11,10),(8,9),(6,13),(4,10)],b[2])
    shape([(2,5),(6,2),(11,4),(7,8),(4,9)],b[4])
    line([(3,5),(6,3),(10,4)],b[5]);line([(7,3),(6,6),(8,6),(7,9)],b[1])
    box((10,11,12,13),b[3]);dot(10,11,b[5]);item('shieldbreaker_bone')
    canvas()
    shape([(2,9),(9,2),(10,5),(13,4),(12,10),(7,14)],s[2])
    shape([(2,9),(9,2),(8,6),(5,11)],s[4])
    line([(3,9),(9,3)],s[5]);line([(6,11),(12,6)],s[3]);line([(3,9),(7,13)],w[3])
    dot(9,11,r[2]);dot(10,10,r[3]);item('dull_blade_fragment')
    canvas()
    for x,y,u in [(2,8,11),(3,6,8),(4,4,7),(5,3,6),(6,2,5),(7,2,5),(8,1,4),
                  (9,1,4),(10,2,6),(11,3,7),(12,5,9),(13,6,12),(12,10,13),(11,11,14)]:
        line([(x,y),(x,u)],b[3]);dot(x,y,b[5]);dot(x,u,b[1])
        if x%3==1:line([(x,y+1),(x,u-1)],b[2])
    box((2,11,5,13),g[2]);line([(2,11),(5,11)],g[5]);dot(3,12,v[4]);item('complete_goat_horn')
    canvas()
    diamond(7,8,5,b[2]);diamond(7,8,4,v[1]);diamond(7,8,3,v[3]);gleam(7,8,v)
    for x in (2,12):
        line([(x,3),(x,9),(7,13)],g[3]);dot(x,3,b[5])
    item('goat_horn_core')
    for broken in (False,True):
        canvas()
        for x,y in [(3,11),(3,8),(4,5),(6,3),(9,3),(11,5),(12,8),(12,11)]:
            if broken and x<7:continue
            box((x-1,y-1,x+1,y+1),g[2]);line([(x-1,y-1),(x+1,y-1)],g[4]);dot(x,y,g[1])
        if broken:line([(8,2),(9,4)],b[5]);dot(7,6,g[3])
        else:gleam(7,7,q)
        item('star_hoof_fragment' if broken else 'complete_star_hoof')
    canvas()
    for y in (9,11,13):
        box((5,y-1,10,y),w[2]);line([(5,y),(10,y-1)],b[4])
    shape([(5,8),(3,4),(6,6),(8,1),(9,5),(12,3),(11,7),(8,9)],t[2])
    shape([(6,8),(8,4),(9,7),(8,9)],t[5]);item('soul_lamp_wick')

def pages():
    for name,p in [('ancient_goat_page',v),('hunter_page',r),('triangle_stone_circle_page',t),
                   ('goat_horn_spike_scroll_fragment',g),('broken_scroll',q),('spell_fragment',q),('ancient_cloth',v)]:
        canvas()
        cloth = name=='ancient_cloth'
        base = v if cloth else b
        shape([(2,2),(11,1),(13,4),(12,9),(13,12),(9,11),(8,14),(5,12),(3,13)],base[3])
        shape([(3,3),(10,2),(12,5),(11,10),(8,10),(7,12),(4,11)],base[4])
        line([(3,3),(10,2),(12,4)],base[5])
        for y in (9,11):line([(5,y),(9,y-1)],base[2])
        if cloth:
            line([(4,3),(5,12)],g[3]);line([(9,2),(10,10)],g[4])
            for x in (4,6,9,12):dot(x,13,g[3])
        elif name=='hunter_page':
            for x in (5,7,9):line([(x,4),(x-1,8)],p[2])
        elif name=='triangle_stone_circle_page':
            line([(5,8),(8,4),(10,8),(5,8)],t[2])
        elif name=='spell_fragment':
            line([(4,7),(6,4),(10,4),(8,8),(5,8),(7,5)],v[2])
            dot(9,7,t[3]);dot(10,6,t[3])
        elif name=='broken_scroll':
            box((2,1,12,3),w[3]);line([(3,1),(11,1)],g[4])
            diamond(7,7,3,q[2]);gleam(7,7,q)
            for x in (2,12):line([(x,1),(x,3)],g[3])
        else:
            for x,d in [(4,1),(10,-1)]:line([(x,6),(x,4),(x+d,6),(7,7)],p[1])
            diamond(7,7,1,p[2])
        item(name)


def food():
    canvas()
    shape([(2,7),(6,4),(13,3),(14,10),(7,13),(2,11)],w[3])
    for y in (7,10):
        line([(3,y),(7,y+2),(13,y-1)],b[5])
    shape([(2,7),(8,3),(13,3),(13,6),(7,9)],q[4])
    line([(2,7),(8,3),(13,3)],q[5]);dot(6,6,q[2]);gleam(10,4,q)
    item('frost_crystal_cake_slice')
    canvas()
    shape([(1,2),(6,4),(11,10),(14,9),(14,14),(10,13),(5,7),(1,6)],t[2])
    diamond(7,8,4,t[1]);diamond(7,8,3,t[3]);gleam(6,7,t)
    line([(2,3),(4,5)],t[5]);line([(12,11),(13,13)],t[4]);item('qi_crystal_candy')
    canvas()
    shape([(2,10),(6,7),(7,4),(11,2),(14,5),(10,10),(6,13),(2,13)],w[2])
    shape([(2,10),(8,5),(11,2),(13,5),(6,11)],r[2])
    for x,y in [(3,10),(8,5),(7,9),(10,5)]:
        line([(x,y),(x+1,y),(x+2,y-2)],w[5])
    dot(4,12,r[3]);item('hound_jerky')
    canvas()
    shape([(2,6),(4,4),(7,5),(11,4),(13,6),(12,11),(10,14),(7,13),(5,14),(2,10)],r[2])
    shape([(2,7),(4,5),(7,6),(11,5),(12,8),(9,11),(5,12),(3,10)],r[3])
    line([(7,5),(8,2),(10,1)],w[2]);line([(7,4),(4,2),(6,2)],t[3])
    gleam(5,7,g);line([(7,12),(10,9),(11,6)],g[4]);dot(10,12,g[5])
    item('star_mane_apple')


def effects():
    for name,p in [('qi_surge',t),('qi_exhaustion',v),('cracked_claw_combo',r)]:
        canvas()
        if p==r:
            for x in (3,7,11):
                shape([(x,12),(x,8),(x+3,3),(x+2,8)],p[3])
                line([(x,9),(x+3,3)],p[5])
        else:
            for y in (2,7):
                h=4 if p==t else -4
                if h<0:y+=4
                for i in (2,1,0):line([(3,y+h+i),(7,y+i),(12,y+h+i)],p[4-i])
            dot(7,1 if p==t else 14,p[5])
        item(name,'mob_effect')


def fixtures():
    for name in ('duel_bell','mooring_post'):
        canvas()
        box((0,0,15,15),k[0]);box((1,1,14,14),k[2]);box((2,2,13,13),w[0])
        for x in (1,14):
            for y in (1,14):dot(x,y,g[3])
        if name=='duel_bell':
            box((6,2,9,4),g[2]);box((7,12,8,13),g[4])
            shape([(3,11),(5,6),(6,4),(10,4),(12,10),(12,11)],g[2])
            box((6,5,9,10),g[3]);line([(3,11),(12,11)],g[4])
            line([(5,8),(6,5),(9,5)],g[5]);line([(10,5),(9,7),(11,8),(9,10)],w[1])
        else:
            box((3,6,12,9),s[3]);box((6,4,9,12),s[2])
            box((4,3,11,5),g[3]);line([(4,3),(11,3)],g[5])
            for y in (7,9,11):line([(5,y),(10,y-1)],t[4]);dot(6,y,t[5])
        art.save(name,'block')
        asset('blockstates/'+name,{'variants':{'':{'model':'sevenstars:block/'+name}}})
        asset('models/block/'+name,dict(parent='minecraft:block/cube_all',textures={'all':'sevenstars:block/'+name}))
        asset('models/item/'+name,dict(parent='sevenstars:block/'+name))
    asset('models/item/chain_warden_spawn_egg',dict(parent='minecraft:item/template_spawn_egg'))


def warden():
    # UV islands for WardenModel, at one texel per model pixel.
    atlas=Image.new('RGB',(80,64),s[0])
    draw=ImageDraw.Draw(atlas)
    def band(x,y,X,Y,p,a):
        for j in range(y,Y):
            for i in range(x,X):
                draw.point((i,j),p[a+((i*13+j*17+i*j)%11<2)])
    band(0,0,32,16,s,1)
    for u,vv,width,hue in [(0,16,32,r),(0,36,20,s),(20,36,20,r)]:
        for y in range(vv,vv+20,4):
            band(u,y,u+width,y+3,hue,2)
            for x in range(u+1,u+width,4):
                draw.point((x,y),g[4]);draw.point((x+1,y+2),hue[1])
    band(32,0,80,15,s,1);band(32,15,80,28,g,2);band(32,28,80,36,r,2)
    for x,p in [(0,t),(26,g)]:
        band(x,50,x+24,58,p,3)
        for kx in range(x,x+24,3):draw.point((kx,56),p[5])
    for x in (9,13):
        draw.rectangle((x,11,x+1,11),fill=t[4]);draw.point((x,11),t[5])
    draw.line((9,13,14,13),g[2])
    for x in (10,12,14):draw.point((x,14),s[4])
    draw.line((9,24,15,30),g[3]);draw.line((15,24,9,30),g[3])
    atlas.save(ROOT/'textures/entity/chain_warden.png')


if __name__=='__main__':
    relics()
    minerals()
    remains()
    pages()
    food()
    effects()
    fixtures()
    warden()
    sheet=Image.new('RGB',(8*20,20*((len(art.sprites)+7)//8)),'#192635')
    for i,sprite in enumerate(art.sprites.values()):
        sheet.paste(sprite,(i%8*20+2,i//8*20+2),sprite)
    sheet.resize((sheet.width*6,sheet.height*6),Image.Resampling.NEAREST).save('docs/early_sprites.png')
    print(len(art.sprites),'native sprites and warden atlas')
