"""Draw the native 16px item glyphs, block tiles and model variants for the kiln route."""
import json
from random import Random
from pixel_equipment import PAL, ROOT, Image, ImageDraw

def asset(path,data):
    (ROOT/(path+'.json')).write_text(json.dumps(data,indent=2)+'\n','utf8')

def sprite(name,rows,colors,kind='item'):
    image=Image.new('RGBA',(16,16))
    assert len(rows)<=16
    for y,row in enumerate(rows):
        assert len(row)<=16,(name,row)
        for x,c in enumerate(row):
            if c=='.':continue
            shade=int(c,16)
            if shade==0:
                # Color the clay lip, individual links, and flames with their own material.
                above=y==0 or rows[y-1][x]=='.'
                left=x==0 or row[x-1]=='.'
                shade=3 if above and left else 2 if above or left else 1
            image.putpixel((x,y),tuple(bytes.fromhex(colors[shade][1:]))+(255,))
    image.save(ROOT/'textures'/kind/(name+'.png'))
    if kind=='item':asset('models/item/'+name,dict(parent='minecraft:item/generated',textures={'layer0':'sevenstars:item/'+name}))

clay=['#231625','#592d30','#934331','#cb6e42','#ed9c58','#ffdaa2']+PAL['jade']
sprite('pottery_bowl',[
'................','................','................','...0000000000...',
'.00455555555400.','0443219999123440','05218abbbba81250','0455444444445540',
'.03433333333330.','.029323aa323920.','..039aa33aa920..','...0233333320...',
'....01111110....','....03444320....','.....000000.....'],clay)
sprite('magic_pottery_sherd',[
'................','.........00.....','.......00450....','.....0045430....',
'...0045439300...','..054339a9230...','..0439aa93220...','...09b9332210...',
'...0a9343210....','....0934390.....','....04329a0.....','....0329a20.....',
'.....02110......','......000.......'],clay)
sprite('magic_clay',[
'................','................','.......000......','....00045400....',
'...0544333340...','..04339b993430..','..033aa3333220..','.043b933322210..',
'.03199222a990...','..022299a93230..','..0111112233320.','...022222211110.',
'....011111110...','.....0000000....'],clay)
sprite('bowl_core',[
'................','......0440......','.....04bb40.....','...004ba99400...',
'..0439b8879340..','..049b84548940..','.049a8455347940.','.04ba8455347840.',
'.03998744378930.','.03999877889930.','..039a98889930..','..003399993300..',
'....00233200....','......0110......'],clay)
sprite('azure_flame',[
'.........0......','........030.....','........040.....','.......0440.....',
'....0..04430....','...03.034430.0..','...033344430030.','..0344445544330.',
'..0344555544430.','.03445555554430.','.03455555554430.','..034455555430..',
'..023445554320..','...0234444320...','....00233200....','......0000......'],PAL['jade'])
chain=['............000.','..........004540','.........0430230','........04300230',
'.......00300340.','......04540330..','.....04302300...','....04300230....',
'...00300340.....','..04540330......','.04302300.......','04300230........',
'0300340.........','023330..........','.0000...........']
sprite('iron_chain',chain,PAL['steel'])
sprite('golden_bowl',[
'.......5........','...5..454...5...','..454..5...454..','...5000000005...',
'.00455555555400.','0443214444123440','0521345555431250','0455444444445540',
'.03433355333340.','.02432544523420.','..034325523420..','...0234433420...',
'....01111110....','....03555420....','.....000000.....'],PAL['gold'],'mob_effect')
rng=Random(27)
for name in ['suspicious_clay','magic_kiln','sealed_hull','sealed_rib','sealed_lamp','ship_hatch','ship_seal','trial_altar']:
    if name=='trial_altar':rng=Random(27)
    variants={}
    for variant in range(4 if name=='suspicious_clay' else 2 if name=='magic_kiln' else 1):
        img=Image.new('RGB',(16,16))
        pen=ImageDraw.Draw(img)
        s,j,g=PAL['steel'],PAL['jade'],PAL['gold']
        for y in range(16):
            for x in range(16):
                if name=='suspicious_clay':
                    color=['#717185','#878999','#90929f','#9b9fae','#aaaaaf'][rng.choice([1,2,2,3,3,3,4])]
                elif name=='magic_kiln':
                    color=clay[1 if y%4==3 or (x+(y//4)*4)%8==0 else rng.choice([2,2,3])]
                elif name=='sealed_hull':
                    color=['#152332','#263644','#354758','#415869'][0 if y%4==3 else rng.choice([1,1,2,2,3])]
                else:color=s[rng.choice([1,1,2])]
                pen.point((x,y),color)
        if name=='suspicious_clay':
            for i in range(7+variant*4):
                x,y=rng.randrange(15),rng.randrange(15)
                pen.line((x,y,x+1,y),fill='#635b60')
                pen.point((x,y+1),fill='#dcc2a1')
            if variant:pen.rectangle((8-variant,8-variant,7+variant,7+variant),clay[2],clay[1])
        elif name=='magic_kiln':
            for x in (0,14):pen.rectangle((x,0,x+1,15),s[1])
            pen.rectangle((3,3,12,12),s[0],g[2])
            pen.rectangle((5,2,10,4),s[0])
            for x in range(5,11):
                pen.line((x,11,x,11-rng.randrange(2,6)),j[3] if variant else s[2])
            pen.rectangle((6,10,9,11),j[5] if variant else s[1])
            pen.line((3,14,12,14),g[3])
        elif name=='sealed_rib':
            pen.line([(0,15),(0,0),(15,0)],s[3])
            pen.rectangle((2,0,13,15),outline=s[3])
            for x in (4,11):
                for y in (3,11):pen.rectangle((x,y,x+1,y+1),g[2])
        elif name!='sealed_hull':
            pen.line([(0,15),(0,0),(15,0)],s[3])
            pen.rectangle((2,2,13,13),outline=g[3])
            pen.polygon([(7,2),(13,8),(8,13),(2,7)],j[1],j[4])
            if name=='ship_hatch':
                for y in (6,9):pen.line((5,y,10,y),g[5])
            elif name=='trial_altar':
                pen.rectangle((2,2,13,13),j[0],g[3])
                for x,y in ((2,2),(11,2),(2,11),(11,11)):pen.rectangle((x,y,x+2,y+2),j[4],g[2])
                pen.line([(3,8),(5,11),(10,11),(12,8),(3,8)],g[5])
                pen.line((6,12,9,12),g[3])
                pen.polygon([(7,3),(9,6),(7,7),(6,6)],j[5])
            elif name=='ship_seal':
                pen.line([(4,7),(6,10),(9,10),(11,7),(4,7)],g[5])
            else:pen.rectangle((6,5,9,10),j[5])
        texture=name+('_'+str(variant) if variant else '')
        # Preserve the seeded palette stream. Clay uses the pack-aware overlay in ember_assets.
        if name!='suspicious_clay':
            img.save(ROOT/'textures/block'/(texture+'.png'))
            asset('models/block/'+texture,dict(parent='minecraft:block/cube_all',textures={'all':'sevenstars:block/'+texture}))
        key='dusted='+str(variant) if name=='suspicious_clay' else 'lit='+str(bool(variant)).lower() if name=='magic_kiln' else ''
        variants[key]={'model':'sevenstars:block/'+texture}
    asset('blockstates/'+name,{'variants':variants})
    asset('models/item/'+name,dict(parent='sevenstars:block/'+name))
