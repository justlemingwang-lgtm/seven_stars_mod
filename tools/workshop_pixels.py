"""Original workshop sprites and texture atlases. Run from the project root."""
from PIL import Image, ImageDraw
from pathlib import Path
from pixel_equipment import PAL, shade_facets

root=Path("src/main/resources/assets/sevenstars/textures")
s,t,v,g,w,r,c,b=(PAL[k] for k in ['steel','jade','violet','gold','wood','red','ice','bone'])
a=['#0c2033','#103654','#165376','#17899a','#4bd6c8','#affff1']
d=['#161430','#292448','#493977','#6653a2','#9489d0','#ded5ff']
sheet=[]
def begin(size=(16,16)):
    global im,pen
    im=Image.new('RGBA',size)
    pen=ImageDraw.Draw(im)
def save(key,folder='item'):
    p=root/folder/(key+'.png')
    p.parent.mkdir(parents=True,exist_ok=True)
    if folder=='item':shade_facets(im)
    im.save(p)
    if im.size==(16,16):sheet.append(im.copy())
def box(x,y,u,z,k):pen.rectangle((x,y,u,z),k)
def ln(k,*points):pen.line(points,k)
def pt(x,y,k):pen.point((x,y),k)
def poly(k,*points):pen.polygon(points,k)
def jewel(x,y,p):
    poly(p[0],(x,y-2),(x+2,y),(x,y+2),(x-2,y))
    ln(p[3],(x-1,y),(x+1,y));ln(p[4],(x,y-1),(x,y+1));pt(x,y,p[5])
begin()
poly(a[2],(2,5),(7,1),(13,3),(13,9),(8,14),(4,11))
poly(a[4],(3,5),(7,2),(12,3),(8,12))
for y in (5,8):
    ln(a[1],(4,y),(8,y+3),(12,y-1));ln(t[5],(5,y),(8,y+2))
ln(g[4],(2,5),(7,1),(13,3),(13,9),(8,14),(4,11),(2,5))
ln(g[5],(3,4),(7,1));jewel(8,6,g);save('reinforced_scale')
begin()
for y in (7,4,1):
    poly(w[2],(2,y+3),(6,y),(12,y),(14,y+3),(10,y+6),(4,y+5))
    ln(g[3],(2,y+3),(5,y+5),(11,y+5),(14,y+3));ln(g[5],(2,y+2),(6,y),(12,y))
    if y==1:
        box(5,3,11,4,t[2]);ln(t[5],(6,3),(10,3))
save('qi_coil')
# Spell shield. The brass coil around the Qi crystal lights up when raised.
for raised in (False,True):
    begin()
    plate={'s':a[2], 'm':a[3], 'h':a[4], 'w':a[5], 'v':d[2], 'p':d[1],
           'b':g[2], 'g':g[4], 'z':g[5], 'f':t[5], 'c':t[4], 'j':t[2],
           'r':t[4] if raised else g[3], 'l':t[5] if raised else g[4]}
    rows=['....hhww','...hmszg','..whvgmp','..hgvpsr','..mvrplj','..msprjc',
          '..hsljcf','..wmrjcf','..hslpjc','..msprpj','..mvrplp','...hvpsr',
          '...shgvp','....smgr','.....smh','......ss']
    for y,line in enumerate(rows):
        for x,key in enumerate(line):
            if key=='.':continue
            pt(x,y,plate[key])
            other={'w':'h','h':'m','m':'s','z':'g','g':'b','f':'c','c':'j'}.get(key,key)
            pt(15-x,y,plate[other])
    save('magic_shield_blocking' if raised else 'magic_shield')
begin()
for i in range(4):
    x,y=2+i*3,12-i*3
    ln(s[2],(x-1,y),(x+2,y-3),(x+4,y-1),(x+1,y+2),(x-1,y))
    ln(s[5],(x-1,y),(x+2,y-3));ln(g[3],(x,y-1),(x+2,y+1))
ln(t[3],(10,3),(14,1),(14,6),(12,8),(11,6))
pt(13,3,t[5]);save('binding_chain')
begin()
for x in [2,10]:
    box(x,3,x+3,12,d[2]);box(x,3,x+1,10,s[3]);box(x+1,5,x+2,9,t[3])
    box(x+1,6,x+1,8,t[5])
    for y in [4,10]:box(x,y,x+3,y,g[3])
    ln(g[5],(x,13),(x+3,13))
box(6,2,9,11,d[2]);box(6,3,9,4,d[4]);jewel(7,7,g);save('qi_jetpack')
for name,p in [('fluid_tank',s),('qi_condenser',d)]:
    begin()
    box(0,0,15,15,p[2]);ln(p[3],(0,15),(0,0),(15,0));box(1,1,14,14,p[2]);box(2,2,13,13,p[1])
    for x in (1,14):ln(p[4],(x,1),(x,14))
    for y in (1,14):ln(p[3],(1,y),(14,y))
    for x in (1,13):
        for y in (1,13):box(x,y,x+1,y+1,w[3]);pt(x,y,g[4])
    if name=='fluid_tank':
        box(4,3,11,12,a[1]);box(4,6,11,12,a[2]);box(4,6,11,6,t[4]);box(5,4,5,10,c[4])
        for y in (4,6,8,10,12):ln(s[4],(10,y),(11,y))
    else:
        for x in (3,11):
            box(x,4,x+1,11,w[3])
            for y in (4,6,8,10):pt(x,y,g[4])
        box(6,4,9,11,a[1]);jewel(7,6,t);ln(c[4],(7,9),(8,10))
    save(name,'block')
    box(3,3,12,12,p[1]);box(4,4,11,11,p[3]);box(5,5,10,10,p[0])
    for x in (6,9):box(x,6,x,9,g[3])
    box(7,6,8,9,t[2]);pt(7,6,t[5]);save(name+'_top','block')

def band(x,y,width,h,p):
    for i in range(width):
        for j in range(h):
            value=2+int(i%6<3)+int(j%4==0)-int(j%4==3)
            pt(x+i,y+j,p[value])
begin((64,32))
band(0,0,22,14,d);band(24,0,14,12,d);band(0,14,16,14,t)
for i in range(16):pt(i,20,t[4]);pt(i,24,t[2])
band(24,14,6,6,t);band(40,0,20,8,g);band(40,9,12,6,s);band(40,15,16,6,w)
save('qi_jetpack','entity')
for key,p,q in [('antiquarian',w,g),('mage',d,t)]:
    begin((64,64))
    # Villager model. Keep the face and nose clear.
    band(0,38,40,26,p)
    for u in (8,24):
        box(u,44,u+7,63,p[2]);box(u+3,44,u+4,63,p[1]);box(u,61,u+7,62,q[3])
        ln(q[3],(u,44),(u+3,49),(u+7,44));jewel(u+3,50,q)
    box(0,54,39,55,q[2]);box(9,53,14,55,q[4])
    band(44,22,16,12,p);band(40,38,16,8,p)
    box(0,10,31,11,q[3]);box(0,8,31,9,p[3]);jewel(11,10,q)
    if key=='antiquarian':
        box(7,54,11,59,b[1]);box(8,55,10,56,b[3]);pt(9,57,g[5])
        ln(b[2],(8,46),(15,54))
    else:
        for y in (57,59):
            for x in (9,14,25,30):pt(x,y,t[4])
    for path in ('entity/villager/profession','entity/zombie_villager/profession'):save(key,path)
preview=Image.new('RGB',(4*21,((len(sheet)+3)//4)*21),'#1b2531')
for i,img in enumerate(sheet):preview.paste(img,((i%4)*21+2,(i//4)*21+2),img)
preview.resize((preview.width*7,preview.height*7),Image.Resampling.NEAREST).save('docs/workshop_sprites.png')
