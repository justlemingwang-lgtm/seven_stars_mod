"""Generate original, transparent item and armor ornaments on Minecraft's pixel grids."""
from pathlib import Path
from PIL import Image

ROOT = Path("src/main/resources/assets/sevenstars/textures")
# Recess, bezel, reflected light, jade, moonstone and electrum.
COLORS = {
    'v': '514478', 'p': '7862ab', 'l': 'b5a5ed', 'w': 'f2edff',
    'd': '126071', 't': '13a99e', 'j': '56edd1', 'i': 'd8fff4',
    'r': 'a35f32', 'g': 'df972b', 'y': 'ffda68', 'h': 'fff1ac',
}
INK = {k:tuple(bytes.fromhex(c))+(255,) for k,c in COLORS.items()}


def motif(image, x, y, rows, mirror=None):
    for dy,row in enumerate(rows.split('/')):
        for dx,c in enumerate(row):
            if c == '.':
                continue
            image.putpixel((x+dx,y+dy),INK[c])
            if mirror is not None:
                image.putpixel((mirror-x-dx,y+dy),INK[c])


def icon(name, *parts):
    image=Image.new('RGBA',(16,16))
    for part in parts:
        motif(image,*part)
    image.save(ROOT/'item'/f'{name}_inlay.png')


def icons():
    # Keep the end of each wooden grip free. A small gold ferrule joins shaft and head.
    icon('magic_steel_sword',
         (2,7,'l/.w/.vy../..dij/...jtg/....rpw/......p'),
         (7,3,'.....j/....t/...d/..t/.j/i'),
         (1,13,'.y/gt'))
    icon('magic_steel_pickaxe',(6,2,'wll/..vi/..dtj/....dp/.....l/......w'),(9,6,'yg/.r'))
    icon('magic_steel_axe',(7,2,'..w/..l.p/.pvi/.djt/.vd/..pwl'),(8,7,'yg/.r'))
    icon('magic_steel_shovel',(9,2,'...w/..j/.t/.d/v.p/.l'),(8,7,'yg/.r'))
    icon('magic_steel_hoe',(7,2,'wl/.vi/..jt/...dp/....l'),(8,7,'yg/.r'))

    # Star-cut gemstones and split silver settings.
    icon('magic_steel_helmet',(5,4,'..dt/.vijv/wldtll'),(3,6,'p/l',15))
    icon('magic_steel_chestplate',(2,3,'wl/..p/..vl/...p',15),
         (5,6,'..dt/.dijv/.vjt/d.vv.d'),(4,10,'pl/.w',15))
    icon('magic_steel_leggings',(4,3,'pll/w.v',15),(7,3,'ij/td'),(4,8,'v/lj/.d',15))
    icon('magic_steel_boots',(3,7,'wlp/.ij/.dv',15),(2,11,'ll',15))

    # Gold brow, paired pauldrons, overlapping scales and jade belt clasp.
    icon('azure_scale_helmet',(3,4,'.y/g..y/.gy',15),(7,4,'hh/ig/rd'))
    icon('azure_scale_chestplate',(2,3,'hy/g.y/..g/...y',15),
         (6,6,'.yy/gijr/.td/.gr'),(4,9,'t/.dy/y..g/.g',15))
    icon('azure_scale_leggings',(4,3,'hyy/g.r',15),(7,3,'ij/gg'),(4,7,'y/.g/d/.t',15))
    icon('azure_scale_boots',(3,7,'hyy/.g/d.t',15),(2,11,'hy/.g',15))


def armor(name, azure):
    # The two UV sheets carry only the inlay pixels. The head opening stays clear.
    outer=Image.new('RGBA',(64,32))
    inner=Image.new('RGBA',(64,32))

    def pair(x,y,rows,axis):
        motif(outer,x,y,rows,axis)

    if azure:
        pair(8,8,'y.../gy../.ghy',23)
        motif(outer,11,9,'ij/td')
        pair(2,8,'...h/g.y/gy../.r',23)
        motif(outer,24,9,'gy....yg/..gyyg/..d..d')
        # Breastplate and mantle, front and back.
        pair(20,20,'hy/g.y/.g.y/..g',47)
        motif(outer,22,22,'.yy/gijr/.td/.gr')
        pair(20,25,'t/.d.t/y.t./.g.y',47)
        # Stepped gold scale ridges, tapering into a single dorsal line.
        pair(32,20,'h/y.t/.g.d/t.yg/.d./g.t./.y.g/..yg/...d',71)
        motif(outer,40,21,'hy..yy..yg.g...g/.g.g..yy..g.y.y/..g...gr.....g')
        motif(outer,44,24,'t..t')
        motif(outer,0,27,'..yyh..hy..gy..g/yg...yy..yg..yg')
        motif(outer,4,30,'y..y/.gg.')
        motif(inner,16,30,'gyygyy..yygygyygyy..yygy')
        for x in (22,34):
            motif(inner,x,29,'.yy/gijr/.td')
        motif(inner,0,23,'y..y....y..y/.gy.g..g.yy/..d..yy..d')
        motif(inner,4,25,'t..t/.dd./y..y/.gg')
    else:
        pair(8,9,'wl.v/.pv',23)
        motif(outer,11,8,'dt/ij/td')
        pair(2,9,'l..w/.pl/...v',23)
        motif(outer,24,9,'wl....lw/..pttp/...jj')
        pair(20,20,'wl/..p/v.l/..v',47)
        motif(outer,22,22,'.dt/dijv/vjtd/.td')
        pair(20,25,'..v/.l./w.../..vp',47)
        # A four-point star on the back, distinct from the gem on the front.
        pair(32,20,'l/.p.t/...j/..ti/vtji/..tj/...t/.p.v/w',71)
        motif(outer,40,21,'wl..v..v..lw..pl/..lp.ij.pl..vw/....vtdv')
        motif(outer,44,24,'w..w')
        motif(outer,0,27,'lw..wllw..wl..pl/..pv.ij.vp..wp/.....td')
        motif(outer,4,30,'l..l/.pp')
        motif(inner,16,30,'llpplv..vlppllpplv..vlpp')
        for x in (22,34):
            motif(inner,x,29,'.dt/vijv/.td')
        motif(inner,0,23,'wl..v..v..lw/..lp.ij.pl/....vtdv')
        motif(inner,4,25,'w..w/.lp/..p')
    folder=ROOT/'models/armor'
    folder.mkdir(parents=True,exist_ok=True)
    for layer,image in enumerate((outer,inner),1):
        image.save(folder/f'{name}_inlay_{layer}.png')
    return outer,inner


def preview(steel,azure):
    # Original flat display stands for reading front/back UVs without game assets.
    sheet=Image.new('RGB',(116,46),'#101a28')
    for index,(outer,inner) in enumerate((steel,azure)):
        ramp=('4f476e 706590 9489be b9b0de e4dffa' if not index else
              '154f62 216e7b 2aa59e 65d8bd 94efcf').split()
        colors=[tuple(bytes.fromhex(c)) for c in ramp]
        for back in (False,True):
            cx=16+index*56+int(back)*27
            def panel(x,y,width,height,uv=None,mirror=False,shade=0):
                for row in range(height):
                    for col in range(width):
                        tone=2+(col==1)+(row==0)-(col==width-1)-(row==height-1)+shade
                        color=colors[max(0,min(4,tone))]
                        if uv:
                            layer,u,v=uv
                            pixel=layer.getpixel((u+(width-1-col if mirror else col),v+row))
                            if pixel[3]:color=pixel[:3]
                        sheet.putpixel((cx+x+col,y+row),color)

            panel(-6,40,12,1,shade=-2)
            panel(-1,10,2,28,shade=-2)
            panel(-4,5,8,8 if back else 3,(outer,24 if back else 8,8))
            if not back:
                panel(-4,8,1,4,shade=-1)
                panel(3,8,1,4,shade=-1)
            panel(-4,14,8,9,(outer,32 if back else 20,20))
            panel(-4,23,8,3,(inner,32 if back else 20,29))
            for right in (False,True):
                x=4 if right else -8
                panel(x,14,4,5,(outer,52 if back else 44,20),right)
                panel(x+int(not right),19,3,7,shade=-2)
                x=0 if right else -4
                panel(x,26,4,7,(inner,12 if back else 4,22),right,shade=-1)
                panel(x,33,4,5,(outer,12 if back else 4,27),right)
                panel(x,38,4,1,shade=-1)
        for x in range(6,54):
            sheet.putpixel((x+56*index,2),colors[2])
    sheet.resize((812,322),Image.Resampling.NEAREST).save('docs/armor_inlays.png')


def generate():
    icons()
    preview(armor('magic_steel',False),armor('azure_scale',True))


if __name__=='__main__':
    generate()
