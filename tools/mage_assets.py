"""Palette sprites and unfolded UV panels for the travelling mage."""
from pathlib import Path
from PIL import Image,ImageDraw
root=Path('src/main/resources/assets/sevenstars/textures')
pal=dict(zip('123456789abcdef',['242243','37305d','504983','7565a4','a597cb','864e32','df9b46','ffd978','fff2bd','20697a','44c4bd','99fff2','875639','b8815e','ecc292']))
def start(w=16,h=16):
    global im,pen
    im=Image.new('RGBA',(w,h));pen=ImageDraw.Draw(im)
def fill(x,y,w,h,c):
    pen.rectangle((x,y,x+w-1,y+h-1),'#'+pal[c])
def stamp(x,y,pattern):
    for j,row in enumerate(pattern.split('/')):
        for i,c in enumerate(row):
            if c!='.':fill(x+i,y+j,1,1,c)
def save(name):
    (root/name).parent.mkdir(parents=True,exist_ok=True)
    im.save(root/(name+'.png'))

icons={
'mage_helmet':(1,1,'.......55/......543/.....44322/....443322/....4333221/...44332221/..87777b7766/..7777bcb766/.544333a22221/54443332222111/.21111111111'),
'mage_chestplate':(1,1,'..44......44/.4437....7332/544337..733322/48833388333882/343388bc883322/222.3aba32.111/....33a322/....433322/....887766/....33b322/...433a3221/...433a3221/..7433a32276/..8766.76666'),
'mage_leggings':(2,1,'488888777776/43777bb77662/43332aa32221/433332222221/43332..32221/43332..32221/43332..32221/43332..32221/43332..32221/78876..78876/33b32..33b32/23321..23321/12211..12211'),
'mage_boots':(1,3,'.88776..88776/.43b32..43b32/.43332..43332/.33322..33322/.33222..33222/443322..443322/788776..788776/211111..211111'),
'scroll_page_1':(2,1,'..888888877/.89999999876/899999999876/78a8888a876/7899a999876/789aba99876/7899b999876/7899a999876/78999999876/7888a888876/78999998876/78888777776/.666666666'),
'mana_fruit':(2,1,'......7..ab/.....7.abb/..aaa7aaa/.abbbaabba/abc9cbccbaa/abccbbbbba1/abbbbbbaaa1/.abbaaaa11/..aabbaa1/...aaba1/....aa1')}
for item,(x,y,pattern) in icons.items():
    start();stamp(x,y,pattern);save('item/'+item)
start();stamp(3,3,'...a..a/...baab/..abbcba/.abccbcba/abcc99bcba/.abccbcba/..abbcba/...baab/...a..a')
save('mob_effect/mana_fruit')
for age in range(4):
    start()
    for x,y in [(7,14),(3,12),(10,10),(5,8),(1,6),(8,5),(4,3),(11,3),(7,1)][:3+age*2]:
        fill(x+1,y,1,16-y,'a')
        stamp(x-1,y-1,'bb..b/.bab/.aa')
    if age>=2:
        for x,y in [(4,10),(9,6),(2,5),(10,12),(6,3)][:2 if age==2 else 5]:
            stamp(x,y,'4c3/352/.2' if age==2 else 'bc3/cb2/.3')
    save('block/mana_fruit_'+str(age))

def cloth(x,y,w,h):
    for j in range(h):
        for i in range(w):
            fill(x+i,y+j,1,1,'2343'[(i//2+(i*j%11==3))%4])
    fill(x,y+h-2,w,1,'7')
    fill(x,y+h-1,w,1,'2')
    for i in range(2,w,5):fill(x+i,y+h-2,1,1,'8')
for layer in (1,2):
    start(64,32)
    if layer==1:
        cloth(0,0,32,16)
        fill(8,11,8,5,'1')
        fill(8,12,8,4,'1')
        # Clear the face opening under the circlet.
        pen.rectangle((8,11,15,15),fill=(0,0,0,0))
        fill(0,9,32,1,'8'); stamp(11,8,'bb/cc/aa')
        cloth(40,16,16,16);fill(40,21,16,1,'7')
    cloth(16,16,24,16)
    cloth(0,16,16,16)
    fill(16,28,24,1,'7')
    if layer==1:
        stamp(20,20,'77....77/.77..77./..7887../...bb.../...cc.../...aa.../...77.../...77.../777bb777/..7aa7..')
        fill(0,28,16,1,'7')
    save('models/armor/mage_layer_'+str(layer))

# WanderingTraderRenderer, 64x64. Rows use the vanilla trader's cutouts:
# the hat is a narrow hood trim, the coat is open, and the hat rim is empty.
def panel(x,y,rows):
    pixels=[line.replace(' ','') for line in rows.strip().splitlines()]
    assert all(len(row)==len(pixels[0]) for row in pixels)
    stamp(x,y,'/'.join(pixels))

pal.update(h='583636',i='714336',j='94593e',k='c28567',l='d99b7b',
           m='76492d',n='503150',o='342442',p='302b57',q='443974')
start(64,64)
# Head, face and protruding nose. The eyes sit at y=14, below a single brow.
panel(8,0,"""
33333333 kkkkkkkk
33444433 kkjjjjkk
34454443 kjjjjjjk
34444443 kjjjjjjk
34444443 kjjjjjjk
34444333 kjjjjjjk
33444333 kkjjjjkk
33333333 kkkkkkkk
""")
panel(0,8,"""
34444333 34444443 33344443 33444433
33333332 33344333 23333333 33333333
22222222 767bc767 22222222 22222222
pp22222p 222aa222 p22222pp 22222222
aaaaaaaa ajjjjjja aaaaaaaa aaaaaaaa
aaaaaaaa khoooohk aaaaaaaa aaaaaaaa
aaaaaaab k9blkb9k baaaaaaa aaaaaaaa
aaaaaaab bkjkkjkb baaaaaaa aaaaaaaa
aaaaaaaa abbbbbba aaaaaaaa aaaaaaaa
22223336 7aaaaaa7 63332222 22222222
""")
stamp(26,0,'jjih/jjih')
stamp(24,2,'ijkkjijj/ijkkjijj/ijkkjijj/hijjiihh')
panel(32,11,"""
p2222222 26788762 2222222p p222222p
p2222233 67....76 3322222p 222qq222
22222334 7......7 43322222 22333322
22223344 8......8 44332222 23344332
22233444 8......8 44433222 23333332
pp233332 7......7 233332pp p222222p
""")
# Trousers and boots.
stamp(4,22,'ppppoooo/ppppoooo/ppppoooo/ppppoooo')
panel(0,26,"""
pppq q33q qppp ppqp
ppq3 3443 3qpp pqqp
pqq3 3443 33qp pqqp
pq33 34q3 33qp pqqp
pqq3 3443 33qp pqqp
ppq3 3443 3qpp pqqp
aaba abba abaa aaaa
mmmm mjjm mmmm mmmm
hiii ijji iiih hhhh
h66i 7886 i66h i66i
hiii jjjj iiih hhih
oooo oooo oooo oooo
""")
# Tunic visible between the two edges of the mantle.
stamp(22,20,'/'.join(['2aaaaaa2oooooooooo']*6))
panel(16,26,"""
pppppp 2aa33aa2 pppppp pppppppp
pppppp 22abba22 pppppp pppppppp
pppppp 237cc732 pppppp pppppppp
pppppp 237bb732 pppppp pppppppp
pppppp 23377332 pppppp pppppppp
pppppp 233aa332 pppppp pppppppp
pppppp 233aa332 pppppp pppppppp
pppppp 233aa332 pppppp pppppppp
pppppp 233aa332 pppppp pppppppp
pppppp 233aa332 pppppp pppppppp
hhhhhh hm7887mh hhhhhh hhhhhhhh
iiiiii im7bb7mi iiiiii iiiiiiii
""")
# Upper sleeves and crossed forearms, including the hand seam.
stamp(48,22,'34432223/44433323/44543333/34443443')
panel(44,26,"""
3344 4544 3333 3333
2344 4443 3322 2233
2233 3433 2222 2222
2233 3344 3322 2222
3334 4443 3322 2223
3333 4444 3322 2233
2234 4443 3322 2222
2334 4433 3322 2222
""")
stamp(44,38,'333ij3337akjka77/333ij3337akjka77/344ij4438akjka78/344ij4438aljla78')
panel(40,42,"""
3333 7akjkk a7 3333 33337333
3444 8blkll b8 4443 33337333
3444 8bkljk b8 4443 33337333
2333 7akjjk a7 3332 22226222
""")
# Open coat, embroidered star on back, satchel clasp on hip.
stamp(6,38,'/'.join(['7......7']*6))
panel(0,44,"""
3222pp7......7 2pp223 36....63
32223347....74 332223 34788743
2pp23447....74 432pp2 34477443
2pp23447....74 432pp2 34433443
2pp23347....74 332pp2 34333343
2p223337....73 322pp2 333bb333
22223337....73 332222 33abba33
22323337....73 332322 3abccba3
23mmh337....73 323322 33abba33
hi787ih7....7h iiiihi ii7887ii
hmj6jih8....8i iimiih ii7667ii
2hiji337....73 332322 333aa333
22223347....74 332222 333bb333
22233447....74 433222 334aa433
22333447....74 433322 33433433
33343438....83 434333 34433443
aabaabb8....8b baabaa aabbbbaa
67767778....87 776776 67788776
""")
save('entity/wandering_mage')
