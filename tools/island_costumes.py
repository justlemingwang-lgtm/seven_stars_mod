"""Hand-pixelled faces, textile motifs, worn plate and small emissive details.
The UV layouts follow IslandRenderers.Shape. Each row has a separate cuboid unwrap.
"""
import math,random

# In order: skin or shroud, cloth, bone, recess, aged trim, accent, pale metal, second cloth.
PALETTES={
    'hanging_mage':'696279 39394d bfb7a3 282632 a48e68 d9ab6c d0c5aa 734f56',
    'ancient_ghost':'3d6361 283841 b5b598 19202a af874a 9ae6bf dac08b 555071',
    'burning_ghost':'594048 37303a af7e61 241f29 b96e4b e2a65a e4bc85 723f38',
    'ghost':'739193 4c6877 bcd0bc 203449 87b7ad bbffe4 c3deca 365366',
    'handwalker':'879891 505f66 bbad9e 34303c aa8e67 c28063 c3cbca 726072',
    'grave_robber':'98745a 5c5140 d8b689 302c2d b38c4e f5c66e b4b5aa 714738',
    'hanging_ape':'ac714b 835235 e6b074 412d28 df9e64 fde1ae fff2ce 6b493c',
}
# d deep cloth, b background, r lining, s/l light and dark bone,
# m metal, g rim, e/E luminous inlay, h white chip, K deep recess.
MASKS={
'hanging_mage':[
    'dmmggggmmd',
    'mgsmlrlsgm',
    'ssglKggsss',
    'KsmlssmlsK',
    'KKKKllKKKK',
    'KeEKmmKEeK',
    'mslKssKlsm',
    'dssmKKmssd',
    'bmKsssKKmb',
    'bdslKKlsdb'],
'ancient_ghost':[
    'gmmmmmmmmg',
    'mdgsmmsgdm',
    'mssgmmlssm',
    'lsmllllmsl',
    'dKKKssKKKd',
    'deEelmeEed',
    'mllsKKsllm',
    'bslsKKslsb',
    'dmKssssKmd',
    'bdmlmlmldb'],
'burning_ghost':[
    'bdrmddmrdb',
    'drmgdmdgmd',
    'blledrslld',
    'KllsmgllsK',
    'KdKKlsKKdK',
    'geEerreEeg',
    'mslKKKKlsm',
    'dmdreermdd',
    'bldKgmKdld',
    'bdrmddmrdb'],
'ghost':[
    'bbdbdddrrb',
    'bdlllslldb',
    'rlssslssld',
    'dsslslsssb',
    'lKKKssKKKl',
    'deEKllKEed',
    'lsllKKllsd',
    'blsKKKKsld',
    'dmlslslsmb',
    'bbdmrddrbb']}
FACES={
'handwalker':[
    'dbbbbbdb','mmgrrgmm','llskssls','KdlssldK',
    'sKKllKKs','lEslmsEl','bdrmmrdb','rrbmmbrr'],
'grave_robber':[
    'dmbmmmbd','dllllsld','KddssddK','lmKllKml',
    'lsemlKsl','blllmlrb','drrddrbd','rbrmrrdr'],
'hanging_ape':[
    'dbbaabbd','baassabb','asllllsa','lsKssKsl',
    'sKhs shKs'.replace(' ',''),'assllssa','bslddlsb','dbssssbd']}
SURCOAT=[
 'mgbrddrbgm','rmgbrdrgmr','brmgbrgmrb','dbrmggrbbd','bbdrggrdbb','bdgrmmrgdb',
 'dgmbrbrmgd','bmdgbrgmdb','mbdmggmdbm','dbrmddmrbd','mmlmggmlmm','drmmggmmrd']
MAIL=[
 'mmggggmmmg','gmdrmmrdmg','dmgrddrgmd','bdmgssgmdb','gmdmeemdmg','rmgmddmgmr',
 'bdbmggmbdb','mgbrmmrbgm','dmggmmggmd','bmdrggrdmb','ggmmggmmgg','rmddggddmr']
RIBS=[
 'bmlbllllmb','dlsmddmsld','rlmssssmlr','lddmlsmddl','mllsee sllm'.replace(' ',''),
 'drbsmmsbrd','bmmlsslmmb','rsldssdlsr','bmbdll dbmb'.replace(' ',''),'ddrmssmrbd','brrlddlrrb','ddbrmmrbdd']
SLEEVE=['dmmb','mggm','bmmr','drbd','rbbr','bddb','drbr','mrrm','gmmg','dmmd']
SHOULDER=['dmgmmd','mggggm','glmmmg','mdggdm','dmbbmd']
ROBE=['mggrmddmrggm','bmgrmggmr gmb'.replace(' ',''),'rbmldrrdlmbr','brgmdrrdmgrb',
      'dmrmlgglmrmd','mgrrbmm brrgm'.replace(' ',''),'gmdgmrrmgdmg','bmrmdggdmrmb']
PAPER=['rgr','sss','srs','rrs','srs','srr','srs','rrr','srs','sss','rmr']
LEGS=['bbrd','rmmb','bgmr','brbd','drrb','lmlm','mlml','lmlm','bmmd','dddb']
PARKA=['blmsmmsmlb','rbdlssldbr','rrbdlldbrr','mrrbddbrrm','gmrrbbrrmg','bmgmrrmggb',
       'bbrgmmlrdb','dbrrgmmrbb','dbdmrggmdb','bbmrrdmgrb','dmmbggbmmd','gmmgddgmmg']

def make(name,palette,sprite):
    cols=PALETTES.get(name,palette).split()
    r=random.Random(name)
    def tone(c,n):
        return tuple(max(0,min(255,value+n)) for value in bytes.fromhex(c))
    def base(x,y):
        row,v=divmod(y,32)
        pat=((x//2*7+v//3*11+row)%7-3)
        delta=pat*3+r.choice([-8,-4,-2,0,1,5,8])
        if row==4:delta+=12 if (x+v*3)%6==0 else -6
        if row in (0,1,7):delta+=round(math.sin(x*.84+v*.31)*6)
        if name=='sky_whale':
            if (x*37+v*23)%97<2:delta+=48
            delta+=round(9*math.cos(x*.28+v*.5))
            if row in (0,1):
                m=(v+round(2*math.sin(x*.48)))%14
                if m==4 and x%9<6:delta+=21
                elif m==5:delta-=12
                if (x+v*7)%119==0:return tone(cols[5],-12)
            if row==2 and x%4==0:delta-=14
        if name=='reverse_rain_fish' and row==0:
            if v%5==2:delta+=28
            if (x+v//3)%4==0:delta-=19
        if name=='burning_ghost' and row in (0,1,7):
            if ((x+v//3)*7+v)%23==0:return tone(cols[4],-9)
        return tone(cols[row],delta)
    skin=[[base(x,y) for x in range(128)] for y in range(256)]
    glow={}
    def paint(x,y,ch):
        pal={'K':(3,-12),'d':(3,1),'b':(1,6),'r':(7,3),'l':(2,-35),'s':(2,3),
             'm':(4,-22),'g':(4,18),'e':(5,-27),'E':(5,7),'h':(6,16),'a':(0,0),'k':(0,-20)}
        index,f=pal[ch]
        skin[y][x]=tone(cols[index],f+r.randint(-4,4))
        if ch in 'Ee' and name not in ('hanging_ape','grave_robber'):
            glow[x,y]=tone(cols[index],-33 if ch=='E' else -62)
    def cube(row,art,depth,fill='b',kind='cloth'):
        w,h=len(art[0]),len(art)
        v=32*row
        assert all(len(line)==w for line in art),(row,art)
        for y in range(depth+h):
            for x in range((w+depth)*2):
                face=depth<=x<depth+w
                if y>=depth and face:
                    c=art[y-depth][x-depth]
                elif y<depth:
                    c='m' if kind=='plate' else fill
                elif kind=='head':
                    c=r.choice([fill,fill,'a','k','b'])
                    if y-depth==1 and name not in ('hanging_ape','ghost'):c='m'
                    if y-depth>h-3:c='d'
                elif kind=='plate':
                    c='g' if y-depth==1 else 'm' if y-depth in (0,h-1) else r.choice('braab')
                else:
                    c=r.choice([fill,fill,fill,'a','b','r','d'])
                    if y-depth in (h-2,h-1):c='m' if (x+y)%4 else 'g'
                    if kind=='garment' and (x+y*2)%7==3:c='r'
                paint(64+x,v+y,c)
    if name in PALETTES:
        if name in MASKS:cube(0,MASKS[name],8,'b','head')
        cloth=MAIL if name=='ancient_ghost' else RIBS if name in ('ghost','burning_ghost') else PARKA if name=='grave_robber' else SURCOAT
        cube(1,cloth,6,'a','garment')
        cube(2,SLEEVE,4,'b')
        cube(3,SHOULDER,6,'a','plate')
        cube(4,ROBE,8,'a','garment')
        cube(5,PAPER,1,'r')
        if name in FACES:
            grid=FACES[name]
            if name in ('handwalker','hanging_ape'):grid=grid[::-1]
            cube(6,grid,8,'a','head')
        cube(7,LEGS,4,'b')
    if name in MASKS:
        for y in range(160,192):
            for x in range(48):glow[x,y]=tone(cols[5],-47)
    sprite('entity/'+name,128,256,lambda x,y:skin[y][x])
    if name in MASKS:sprite('entity/'+name+'_eyes',128,256,lambda x,y:glow.get((x,y)))
