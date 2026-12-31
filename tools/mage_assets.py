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

start(64,64)
cloth(0,0,32,18)
fill(8,8,8,10,'d')
stamp(8,9,'cccccccc/11111111/.bc..cb./.aa..aa./dccccccd')
fill(24,0,8,6,'c');fill(25,2,2,3,'d')
cloth(32,0,32,18);fill(32,8,32,1,'8')
stamp(43,7,'bb/cc/aa')
pen.rectangle((40,10,47,17),fill=(0,0,0,0))
cloth(0,22,16,16);cloth(16,20,28,18);cloth(0,38,28,26);cloth(40,38,24,8)
cloth(44,22,16,12);cloth(30,47,34,17)
fill(0,54,28,2,'7')
stamp(6,44,'8......8/78....87/778..877/.788887./..7bb7../...cc.../...aa.../...77.../...77.../...77.../777bb777/..7aa7..')
stamp(39,50,'..8../..b../.bcb./..b../..8..')
save('entity/wandering_mage')
