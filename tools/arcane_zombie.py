"""Compile the hand-pixeled skin and luminous markings on the 64x64 humanoid UV map."""
from pathlib import Path
from PIL import Image

dest = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/sevenstars/textures/entity'
palette = dict(zip('0123456789ABCDEFGH', (
    '202635 274244 385c54 4c7661 659272 89a97b '
    '29283d 3c3553 514471 68548a 85659c 3e2c38 '
    '7e4c3e b37344 e3ac60 8743ae de8aff fff0f9').split()))
skin = Image.new('RGBA', (64,64))
glow = Image.new('RGBA', (64,64))


def stamp(x,y,rows):
    for j,row in enumerate(rows.split('/')):
        for i,c in enumerate(row):
            if c=='.': continue
            value = tuple(bytes.fromhex(palette[c]))+(255,)
            skin.putpixel((x+i,y+j),value)
            if c in 'GH':
                glow.putpixel((x+i,y+j),value)


def part(u,v,w,h,d,front,side,back,cap,bottom):
    for x,y,width,height,rows in [
        (u+d,v,w,d,cap), (u+d+w,v,w,d,bottom),
        (u,v+d,d,h,side), (u+d,v+d,w,h,front),
        (u+d+w,v+d,d,h,'/'.join(row[::-1] for row in side.split('/'))),
        (u+2*d+w,v+d,w,h,back)]:
        assert len(rows.split('/')) == height and all(len(s)==width for s in rows.split('/'))
        stamp(x,y,rows)


part(0,0,8,8,8,
    '23334543/34334432/243F3443/11000112/0HG22GH0/24211243/32100023/22211222',
    '22334232/32433423/33223442/213F2342/20G11221/33214332/32332232/12221122',
    '23332232/33443333/22343322/33322443/32323122/21233232/12322211/12111122',
    '23343332/34433432/34434343/34445443/23434333/33433442/23333234/23243332',
    '11222111/12122221/12222121/12112221/11122111/12212122/12112221/11212111')
# Broken circlet on the outer layer. Transparent patches expose the skin underneath.
stamp(40,8,'..DFGFC./CCDGHGDC/B..FGF.B/...C..../......../......../......../........')
stamp(32,9,'CCDCBCDC/BB..B..B')
stamp(48,9,'CDCBCCDCCBCCDCBC/B...B..B.B..B.BB')
part(16,16,8,12,4,
    'A8122189/89D11D98/798DD897/688G8876/78GHG887/898G8987/879F8788/77888767/BCCDDCCB/CDCEEDDC/676BB776/62967612',
    '7889/6887/7786/6777/6887/7676/6778/6677/BCCB/CCCC/6767/7166',
    '89999998/78888887/678FF876/78F99F87/8F8GG8F8/78F99F87/778FF877/68788776/BCCCCCCB/CCCDDDCC/67676777/61772176',
    '88877888/98766789/89877898/99888999','66666666/67766776/66777676/66766676')
part(40,16,4,12,4,
    '999A/8989/CDDC/6877/7337/2343/3323/2FG2/21G2/3FG3/3323/1232',
    '8998/9887/CDDC/7786/8782/3322/3323/2332/FGF2/3323/2312/1221',
    '9988/8897/CDDC/8876/3787/4232/3233/332F/2FG2/233F/3223/2122',
    '8898/8998/89A9/9998','1212/2223/2322/1212')
part(0,16,4,12,4,
    '6778/7767/6788/6877/7767/2326/3422/3232/BCDC/CBBC/BCBB/0BB0',
    '6777/6677/7876/6776/6677/7726/2122/2332/BCDC/BBBC/BCBC/00B0',
    '7767/6776/6787/6767/6676/6776/6727/2222/BCCB/BCBB/BBBC/0BB0',
    '6767/6676/7766/7776','0000/0BB0/0BB0/0000')
skin.save(dest/'arcane_zombie.png')
glow.save(dest/'arcane_zombie_eyes.png')
