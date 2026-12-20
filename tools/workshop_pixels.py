"""Original workshop sprites and texture atlases. Run from the project root."""
from PIL import Image, ImageDraw
from pathlib import Path
from pixel_equipment import PAL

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
    im.save(p)
    if im.size==(16,16):sheet.append(im.copy())
def box(x,y,u,z,k):pen.rectangle((x,y,u,z),k)
def ln(k,*points):pen.line(points,k)
def pt(x,y,k):pen.point((x,y),k)
def poly(k,*points):pen.polygon(points,k)
def jewel(x,y,p):
    poly(p[0],(x,y-2),(x+2,y),(x,y+2),(x-2,y))
    ln(p[3],(x-1,y),(x+1,y));ln(p[4],(x,y-1),(x,y+1));pt(x,y,p[5])
def rim(color):
    mask=im.getchannel('A')
    for y in range(16):
        for x in range(16):
            if not mask.getpixel((x,y)) and any(mask.getpixel((xx,yy)) for xx,yy in [(x-1,y),(x+1,y),(x,y-1),(x,y+1)] if 0<=xx<16 and 0<=yy<16):
                pt(x,y,color)

for name,p,q in [('azure_scale',a,g),('magic_steel',d,t)]:
    dragon=p==a
    begin()
    box(3,5,12,12,p[2]);box(4,3,11,7,p[3]);box(5,2,10,4,p[4])
    box(4,5,6,10,p[4]);box(9,4,11,9,p[2])
    box(5,9,10,13,(0,0,0,0));box(6,8,9,8,p[0])
    ln(q[3],(2,7),(7,8),(13,7));ln(q[4],(7,8),(7,10))
    for x,u in [(3,-1),(12,1)]:
        ln(p[4],(x,8),(x,13));pt(x,13,q[4])
        if dragon:
            ln(q[3],(x-u,6),(x+u,4),(x+2*u,1));ln(q[5],(x+u,3),(x+2*u,1))
        else:ln(s[4],(x,5),(x,2))
    jewel(7,6,t if dragon else c);rim(p[0]);save(name+'_helmet')
    begin()
    for flip in [0,1]:
        def X(x):return 15-x if flip else x
        for y in range(2,14):
            x0=1 if y<6 else 4 if y>11 else 3
            for x in range(x0,8):
                if y<4 and x>5:continue
                col=2+int(x<6)+int(y%3==0)-int(flip)
                pt(X(x),y,p[col])
        ln(q[3],(X(5),2),(X(6),4),(X(7),5));ln(q[4],(X(1),5),(X(5),5))
        ln(p[4],(X(1),3),(X(4),3))
        for y in (7,10):
            ln(p[1],(X(3),y),(X(7),y+2));pt(X(4),y-1,p[5])
        ln(q[3],(X(4),12),(X(7),13))
        if dragon:pt(X(1),2,g[4])
    jewel(7,7,q);rim(p[0]);save(name+'_chestplate')
    begin()
    box(3,2,12,5,p[3]);box(3,3,12,4,q[2]);ln(q[5],(4,3),(10,3))
    for x in [3,9]:
        box(x,5,x+3,13,p[2]);box(x,5,x+1,12,p[3])
        for y in [5,8,11]:
            ln(p[1],(x,y),(x+2,y+1),(x+3,y));pt(x,y+1,p[4])
        box(x,12,x+3,12,q[3])
    jewel(7,4,q);rim(p[0]);save(name+'_leggings')
    begin()
    for x in [2,9]:
        box(x+1,5,x+4,12,p[2]);box(x+1,6,x+2,10,p[4])
        box(x,10,x+4,13,p[3]);box(x,12,x+4,13,p[1])
        ln(q[4],(x+1,5),(x+4,5));ln(q[3],(x+1,8),(x+3,9),(x+4,8))
        ln(p[5],(x,11),(x+2,10));pt(x+1,12,q[3])
    rim(p[0]);save(name+'_boots')

begin()
poly(d[3],(1,9),(8,3),(14,5),(14,8),(7,13),(1,12))
poly(d[5],(1,9),(8,3),(14,5),(7,10));poly(d[4],(4,8),(9,4),(13,5),(7,9))
poly(d[2],(7,10),(14,5),(14,8),(7,13))
ln(t[3],(1,10),(7,11),(14,6));ln(t[5],(3,10),(6,11));rim(d[0]);save('magic_steel')
begin()
poly(a[2],(2,5),(7,1),(13,3),(13,9),(8,14),(4,11))
poly(a[4],(3,5),(7,2),(12,3),(8,12))
for y in (5,8):
    ln(a[1],(4,y),(8,y+3),(12,y-1));ln(t[5],(5,y),(8,y+2))
ln(g[4],(2,5),(7,1),(13,3),(13,9),(8,14),(4,11),(2,5))
ln(g[5],(3,4),(7,1));jewel(8,6,g);rim(g[0]);save('reinforced_scale')
begin()
box(3,2,12,13,s[2]);box(2,3,13,12,s[3]);box(3,3,12,12,s[1])
ln(g[4],(4,4),(10,4),(12,7),(10,10),(8,9),(9,6),(6,7),(5,10),(7,12))
ln(t[3],(4,5),(4,10),(7,12),(11,12))
pt(10,6,t[5]);pt(6,3,g[5]);rim(s[0]);save('azure_upgrade_smithing_template')
begin()
for y in (7,4,1):
    poly(w[2],(2,y+3),(6,y),(12,y),(14,y+3),(10,y+6),(4,y+5))
    ln(g[3],(2,y+3),(5,y+5),(11,y+5),(14,y+3));ln(g[5],(2,y+2),(6,y),(12,y))
    if y==1:
        box(5,3,11,4,t[2]);ln(t[5],(6,3),(10,3))
rim(w[0]);save('qi_coil')
begin()
for i in range(4):
    x,y=2+i*3,12-i*3
    ln(s[2],(x-1,y),(x+2,y-3),(x+4,y-1),(x+1,y+2),(x-1,y))
    ln(s[5],(x-1,y),(x+2,y-3));ln(g[3],(x,y-1),(x+2,y+1))
ln(t[3],(10,3),(14,1),(14,6),(12,8),(11,6))
pt(13,3,t[5]);rim(s[0]);save('binding_chain')
begin()
for x in [2,10]:
    box(x,3,x+3,12,d[2]);box(x,3,x+1,10,s[3]);box(x+1,5,x+2,9,t[3])
    box(x+1,6,x+1,8,t[5])
    for y in [4,10]:box(x,y,x+3,y,g[3])
    ln(g[5],(x,13),(x+3,13))
box(6,2,9,11,d[2]);box(6,3,9,4,d[4]);jewel(7,7,g);rim(s[0]);save('qi_jetpack')
begin()
poly(s[3],(2,4),(13,4),(12,12),(10,14),(5,14),(3,12))
box(3,3,12,7,s[4]);box(4,4,11,7,t[3]);ln(t[5],(4,5),(8,5),(10,6))
ln(s[5],(4,8),(5,12));ln(s[1],(2,7),(5,9),(11,9),(13,7));box(10,8,11,11,t[3])
rim(s[0]);save('liquid_qi_bucket')
for kind in ('sword','pickaxe','shovel','axe','hoe'):
    begin()
    ln(w[2],(2,14),(11,5));ln(g[3],(1,14),(11,4));ln(d[2],(1,13),(10,4))
    for i in (3,5):pt(i,15-i,t[4])
    if kind=='sword':
        poly(d[3],(4,9),(12,1),(14,1),(14,3),(6,11))
        ln(d[5],(4,9),(12,1),(14,1));ln(t[3],(6,10),(13,3))
        ln(g[3],(2,7),(8,13));ln(g[5],(2,7),(3,8));jewel(5,10,t)
    if kind=='pickaxe':
        poly(d[3],(4,2),(9,2),(13,6),(13,11),(10,7),(8,5))
        ln(d[5],(4,2),(9,2),(13,6));ln(t[4],(10,4),(13,7),(13,11));jewel(10,5,g)
    if kind=='hoe':
        poly(d[3],(4,3),(8,2),(13,7),(11,9),(8,5))
        ln(d[5],(4,3),(8,2),(13,7));ln(t[4],(6,4),(8,4),(12,8));pt(12,3,g[5])
    if kind=='shovel':
        poly(d[3],(7,5),(11,1),(14,2),(14,5),(10,9),(7,8))
        ln(d[5],(7,5),(11,1),(14,2));ln(t[3],(10,9),(14,5));ln(d[4],(9,7),(12,4))
    if kind=='axe':
        poly(d[3],(5,2),(10,1),(14,5),(13,9),(11,7),(9,7),(6,5))
        ln(d[5],(5,2),(10,1),(14,5));ln(t[4],(6,4),(10,3),(14,7));jewel(10,6,g)
    rim(d[0]);save('magic_steel_'+kind)


for name,p in [('fluid_tank',s),('qi_condenser',d)]:
    begin()
    box(0,0,15,15,p[0]);box(1,1,14,14,p[2]);box(2,2,13,13,p[1])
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
for name,p,q in [('azure_scale',a,g),('magic_steel',d,t)]:
    for layer in [1,2]:
        begin((64,32))
        if layer==1:
            # Cubic armor UV. The helmet opens up at the eyes and the chin.
            band(0,0,32,16,p)
            box(8,12,15,15,(0,0,0,0))
            for x in (8,15):
                box(x,11,x,15,q[2]);pt(x,11,q[5])
            for y in [8,11]:
                ln(q[3],(0,y),(31,y));ln(q[4],(8,y),(15,y))
            jewel(11,10,q)
            for x in [2,18,24]:ln(q[3],(x,10),(x+2,12),(x+4,10))
        band(0,16,16,16,p);band(16,16,24,16,p)
        if layer==1:
            band(40,16,16,16,p)
            for y in (21,25,30):box(40,y,55,y,q[3])
            for x in (20,32):
                for y in [21,24,27]:
                    ln(p[1],(x,y),(x+3,y+2),(x+7,y))
                    ln(p[4],(x,y-1),(x+3,y+1),(x+7,y-1))
                jewel(x+3,24,q)
            box(16,30,39,30,q[3])
            box(0,28,15,28,q[3]);box(0,31,15,31,p[0])
        else:
            box(16,20,39,21,q[3]);box(16,22,39,23,p[0]);jewel(23,21,q)
            box(0,25,15,25,q[2]);box(0,29,15,29,q[3])
            ln(q[4],(4,25),(5,26),(7,25))
        save(name+'_layer_'+str(layer),'models/armor')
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
preview=Image.new('RGB',(6*21,4*21),'#1b2531')
for i,img in enumerate(sheet):preview.paste(img,((i%6)*21+2,(i//6)*21+2),img)
preview.resize((882,588),Image.Resampling.NEAREST).save('docs/workshop_sprites.png')
