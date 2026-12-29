"""Rebuild the sanctuary data pack, palette tables and original pixel overlays.
Run with Python 3.8+ and Pillow after Forge has cached the 1.20.1 client.
"""
from pathlib import Path
import json, zipfile, io, math, re, os
from PIL import Image, ImageDraw
root=Path(__file__).resolve().parents[1]
res=root/'src/main/resources'
data=res/'data/sevenstars'
assets=res/'assets/sevenstars'
vanilla=res/'data/minecraft'
S='sevenstars:'
M='minecraft:'
def write(path,obj):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(obj,ensure_ascii=False,indent=2)+'\n','utf8')
def load(path):
    return json.loads(path.read_text('utf8'))
def tag(kind,key,values):
    p=vanilla/'tags'/kind/(key+'.json')
    obj=load(p) if p.exists() else dict(replace=False,values=[])
    for v in values:
        if S+v not in obj['values']:obj['values'].append(S+v)
    write(p,obj)

def climate(id,t,h,bias=0):
    return dict(biome=id,parameters=dict(temperature=t,humidity=h,continentalness=0,erosion=0,depth=0,weirdness=0,offset=bias))
land=S+'land_of_radiance'
points=[climate(M+'nether_wastes',0,0),climate(M+'soul_sand_valley',0,-.5),
        climate(M+'crimson_forest',.4,0),climate(M+'warped_forest',0,.5,.375),
        climate(M+'basalt_deltas',-.5,0,.175),climate(land,.33,-.44,.12)]
write(vanilla/'dimension/the_nether.json',dict(type=M+'the_nether',generator=dict(type=M+'noise',
      settings=M+'nether',biome_source=dict(type=M+'multi_noise',biomes=points))))
tag('worldgen/biome','is_nether',['land_of_radiance'])
def spawn(id,weight,lo,hi):return dict(type=M+id,weight=weight,minCount=lo,maxCount=hi)
ores='spring_open glowstone_extra glowstone ore_magma spring_closed ore_gold_nether ore_quartz_nether ore_ancient_debris_large ore_debris_small'
write(data/'worldgen/biome/land_of_radiance.json',dict(has_precipitation=False,temperature=2,downfall=0,
    effects=dict(fog_color=0xe2a356,sky_color=0xffe4a2,water_color=0x43aed6,water_fog_color=0x254667,
      ambient_sound=M+'ambient.crimson_forest.loop',particle=dict(options=dict(type=M+'white_ash'),probability=.003)),
    carvers=dict(air=[M+'nether_cave']),features=[[]]*7+[[M+i for i in ores.split()],[],[M+'spring_lava',S+'sun_garden']],
    spawn_costs={},spawners=dict(monster=[spawn('piglin',15,1,3),spawn('magma_cube',5,1,2),spawn('zombified_piglin',10,1,3)],
                                  creature=[spawn('strider',60,1,2)])))
write(data/'worldgen/configured_feature/sun_garden.json',dict(type=S+'sun_garden',config={}))
write(data/'worldgen/placed_feature/sun_garden.json',dict(feature=S+'sun_garden',placement=[]))
write(data/'worldgen/structure/holy_cathedral.json',dict(type=S+'cathedral',biomes=land,step='surface_structures',spawn_overrides={}))
write(data/'worldgen/structure_set/holy_cathedral.json',dict(structures=[dict(structure=S+'holy_cathedral',weight=1)],
      placement=dict(type=M+'random_spread',salt=56743291,spacing=15,separation=6)))
def entry(id,lo=1,hi=None,weight=1,ench=False):
    fs=[]
    if lo!=1 or hi:fs.append(dict(function=M+'set_count',count=dict(type=M+'uniform',min=lo,max=hi or lo)))
    if ench:fs.append(dict(function=M+'enchant_randomly'))
    if id=='potion':fs.append(dict(function=M+'set_potion',id=M+'fire_resistance'))
    if id=='mending':
        id='book'
        fs.append(dict(function=M+'enchant_randomly',enchantments=[M+'mending']))
    return dict(type=M+'item',name=id if ':' in id else M+id,weight=weight,functions=fs)
def pool(*opts,rolls=1,chance=1):
    return dict(rolls=rolls,entries=list(opts),conditions=[] if chance==1 else [dict(condition=M+'random_chance',chance=chance)])
def loot(kind,name,*pools):
    write(data/'loot_tables'/kind/(name+'.json'),dict(type=M+dict(blocks='block',chests='chest',entities='entity')[kind],pools=list(pools)))
shard=S+'dawn_shard'
ingot=S+'solar_ingot'
loot('chests','cathedral_0',pool(entry('bread',3,6)),pool(entry('arrow',8,16)),pool(entry(S+'lantern_fruit',2,5)),
     pool(entry('iron_ingot',6,12,35),entry('gold_ingot',4,8,25),entry('glowstone_dust',12,24,20),entry('potion',weight=12),entry(S+'qi_coil',weight=8),rolls=2))
loot('chests','cathedral_1',pool(entry(S+'magic_steel',2,4)),pool(entry(shard,4,8)),
     pool(entry('crossbow',weight=30,ench=True),entry('diamond_sword',weight=25,ench=True),entry(S+'morning_bow',weight=20),
          entry(ingot,2,3,15),entry(S+'guard_spear',weight=10)))
loot('chests','cathedral_2',pool(entry('book',ench=True)),pool(entry('paper',8,16)),
     pool(entry(S+'qi_crystal_shard',6,12,40),entry(shard,5,9,25),entry(S+'sun_lens',weight=25),entry('mending',weight=10)))
trim='corona_armor_trim_smithing_template'
loot('chests','cathedral_3',pool(entry(S+trim)),pool(entry(ingot,2,4)),pool(entry('diamond',2,4,35),
     entry('diamond_chestplate',weight=25,ench=True),entry('golden_apple',1,2,20),entry('ancient_debris',weight=12),entry('netherite_scrap',weight=8),rolls=2))
loot('entities','lost_sorcerer',pool(entry(S+'spell_fragment'),chance=.5),pool(entry('glowstone_dust',2,4)),pool(entry(shard),chance=.25))
loot('entities','light_guard',pool(entry('gold_nugget',4,9)),pool(entry(shard,1,2)),pool(entry(ingot),chance=.2),pool(entry(S+'guard_spear'),chance=.05))

names=dict(holy_netherrack='圣光地狱岩',holy_nether_brick='圣光地狱砖',holy_nether_bricks='圣光地狱砖块',
    chiseled_holy_nether_bricks='錾制圣光地狱砖块',dawnstone='晨白石',dawnstone_bricks='晨白石砖',dawnstone_pillar='晨白石柱',
    budding_prism='棱晶芽体',small_prism_bud='小型棱晶芽',medium_prism_bud='中型棱晶芽',large_prism_bud='大型棱晶芽',
    prism_cluster='棱晶簇',glow_bloom='萤石花',holy_log='圣光原木',stripped_holy_log='去皮圣光原木',holy_wood='圣光木',
    stripped_holy_wood='去皮圣光木',holy_planks='圣光木板',holy_leaves='圣光树叶',holy_sapling='圣光树苗',
    lantern_fruit='灯果',sanctuary_lamp='圣光之灯 · 殿堂',holy_lamp='圣光之灯',dawn_shard='晨辉晶片',clear_oil='明油',
    solar_blank='日轮合金坯',solar_ingot='日轮合金锭',sun_lens='聚光镜',corona_core='日冕核心',guard_spear='守卫长矛',
    dawn_sword='曙誓·破晓剑',sun_spear='曙誓·巡日长矛',morning_bow='曙誓·晨星短弓',vesper_shield='曙誓·晚祷盾',
    magma_boat='熔海行舟',magma_chest_boat='熔海行舟 · 运输船',corona_armor_trim_smithing_template='锻造模板 · 日冕')
names.update(holy_sign='圣光木告示牌',holy_hanging_sign='悬挂式圣光木告示牌')
colors='white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black'.split()
for col,zh in zip(colors,'白 橙 品红 淡蓝 黄 黄绿 粉红 灰 淡灰 青 紫 蓝 棕 绿 红 黑'.split()):
    names[col+'_rose_window']=zh+'色日轮彩窗'
for prefix,label in [('holy','圣光木'),('holy_nether_brick','圣光地狱砖'),('dawnstone','晨白石')]:
    for suffix,title in [('stairs','楼梯'),('slab','台阶')]+([('button','按钮'),('pressure_plate','压力板'),('door','门'),('trapdoor','活板门'),('fence','栅栏'),('fence_gate','栅栏门')] if prefix=='holy' else [('wall','墙')]):
        names[prefix+'_'+suffix]=label+title
single='holy_nether_brick dawn_shard clear_oil solar_blank solar_ingot sun_lens corona_core guard_spear dawn_sword sun_spear morning_bow vesper_shield magma_boat magma_chest_boat'.split()+[trim]
blocks=set(names)-set(single)
recipes=[]
def recipe(name,obj):
    recipes.append(name)
    write(data/'recipes'/(name+'.json'),obj)
def full(id):return id if ':' in id else (S if id in names or id in ['magic_steel','magic_steel_sword','qi_coil','qi_crystal_shard'] else M)+id
def craft(item,ingredients,count=1,pattern=None,name=None):
    out=dict(item=full(item),count=count)
    if pattern:
        value=dict(type=M+'crafting_shaped',pattern=pattern.split('/'),key={k:dict(item=full(i)) for k,i in ingredients.items()},result=out)
    else:value=dict(type=M+'crafting_shapeless',ingredients=[dict(item=full(i)) for i in ingredients.split()],result=out)
    recipe(name or item,value)
craft('clear_oil','lantern_fruit lantern_fruit glass_bottle')
craft('solar_blank','magic_steel magic_steel gold_ingot gold_ingot dawn_shard dawn_shard clear_oil',2)
craft('sun_lens','glass_pane glass_pane glass_pane glass_pane quartz quartz dawn_shard dawn_shard qi_crystal_shard')
craft('holy_lamp',dict(S='dawnstone',G='glowstone',L='sun_lens',C='corona_core',I='solar_ingot'),1,'SLS/ICI/SGS')
craft('magma_boat',dict(P='holy_planks',M='magic_steel',C='magma_cream'),1,'M M/PCP/PPP')
craft('magma_chest_boat','magma_boat chest')
craft('guard_spear','magic_steel magic_steel holy_planks holy_planks gold_ingot')
craft('sun_spear','guard_spear solar_ingot solar_ingot solar_ingot sun_lens qi_coil')
craft('dawn_sword','solar_ingot solar_ingot magic_steel_sword dawn_shard dawn_shard')
craft('morning_bow','bow holy_planks holy_planks solar_ingot solar_ingot sun_lens')
craft('vesper_shield','shield dawnstone dawnstone solar_ingot solar_ingot dawn_shard dawn_shard')
craft(trim,dict(D='diamond',T=trim,B='holy_netherrack'),2,'DTD/DBD/DDD','copy_corona_trim')
craft('dawnstone','quartz quartz calcite holy_netherrack',4)
craft('holy_nether_bricks',dict(B='holy_nether_brick'),1,'BB/BB')
recipe('holy_nether_brick',dict(type=M+'smelting',ingredient=dict(item=S+'holy_netherrack'),result=S+'holy_nether_brick',experience=.1,cookingtime=200))
for prefix in ('holy','holy_nether_brick','dawnstone'):
    base=dict(holy='holy_planks',holy_nether_brick='holy_nether_bricks',dawnstone='dawnstone')[prefix]
    for suffix,pattern,count in [('slab','PPP',6),('stairs','P  /PP /PPP',4)]+([('door','PP/PP/PP',3),('trapdoor','PPP/PPP',2),('pressure_plate','PP',1),('button','P',1),('fence','PSP/PSP',3),('fence_gate','SPS/SPS',1)] if prefix=='holy' else [('wall','PPP/PPP',6)]):
        item=prefix+'_'+suffix
        craft(item,dict(P=base,S='stick') if 'S' in pattern else dict(P=base),count,pattern)
        if prefix!='holy':recipe('cut_'+item,dict(type=M+'stonecutting',ingredient=dict(item=S+base),result=S+item,count=2 if suffix=='slab' else 1))
for item in ['dawnstone_bricks','dawnstone_pillar','chiseled_holy_nether_bricks']:
    recipe('cut_'+item,dict(type=M+'stonecutting',ingredient=dict(item=S+('dawnstone' if 'dawnstone' in item else 'holy_nether_bricks')),result=S+item,count=1))
for prefix in ['','stripped_']:craft(prefix+'holy_wood',dict(L=prefix+'holy_log'),3,'LL/LL')
for log in ['holy_log','stripped_holy_log','holy_wood','stripped_holy_wood']:craft('holy_planks',log,4,name='planks_from_'+log)
craft('holy_sign',dict(P='holy_planks',S='stick'),3,'PPP/PPP/ S ')
craft('holy_hanging_sign',dict(C='chain',L='stripped_holy_log'),6,'C C/LLL/LLL')
for c in colors:craft(c+'_rose_window',dict(P=c+'_stained_glass_pane',S='dawn_shard'),8,'PPP/PSP/PPP')
for key,ids in dict(standing_signs=['holy_sign'],wall_signs=['holy_wall_sign'],ceiling_hanging_signs=['holy_hanging_sign'],wall_hanging_signs=['holy_wall_hanging_sign']).items():
    tag('blocks',key,ids)
tag('items','signs',['holy_sign'])
tag('items','hanging_signs',['holy_hanging_sign'])
for key,ids in dict(planks=['holy_planks'],logs=['holy_log','stripped_holy_log','holy_wood','stripped_holy_wood'],
        leaves=['holy_leaves'],saplings=['holy_sapling'],small_flowers=['glow_bloom'],wooden_fences=['holy_fence'],
        fence_gates=['holy_fence_gate'],wooden_buttons=['holy_button'],wooden_pressure_plates=['holy_pressure_plate'],
        wooden_trapdoors=['holy_trapdoor'],wooden_doors=['holy_door'],wooden_slabs=['holy_slab'],wooden_stairs=['holy_stairs'],
        walls=['holy_nether_brick_wall','dawnstone_wall'],slabs=['holy_nether_brick_slab','dawnstone_slab'],
        stairs=['holy_nether_brick_stairs','dawnstone_stairs']).items():
    for kind in ['items','blocks']:tag(kind,key,ids)
tag('blocks','mineable/pickaxe',sorted(n for n in blocks if any(k in n for k in ('holy_nether','prism','dawnstone','lamp'))))
tag('blocks','mineable/axe',['holy_fence_gate','holy_fence','holy_pressure_plate','holy_button','holy_trapdoor','holy_door'])
for dim in ['overworld','nether','end']:tag('blocks','infiniburn_'+dim,['holy_netherrack'])
tag('items','trim_templates',[trim])
write(data/'trim_pattern/corona.json',dict(asset_id=S+'corona',template_item=S+trim,description=dict(translate='trim_pattern.sevenstars.corona')))
silk=dict(condition=M+'match_tool',predicate=dict(enchantments=[dict(enchantment=M+'silk_touch',levels=dict(min=1))]))
shear=dict(condition=M+'match_tool',predicate=dict(items=[M+'shears']))
for name in sorted(blocks-{'sanctuary_lamp'}):
    item=entry(S+name)
    if name=='holy_door':item['conditions']=[dict(condition=M+'block_state_property',block=S+name,properties=dict(half='lower'))]
    if name.endswith('_slab'):
        item['functions']=[dict(function=M+'set_count',count=2,conditions=[dict(condition=M+'block_state_property',block=S+name,properties=dict(type='double'))])]
    if name=='holy_leaves' or name=='glow_bloom':
        item['conditions']=[dict(condition=M+'any_of',terms=[silk,shear])]
        other=entry(S+'holy_sapling') if name=='holy_leaves' else entry('glowstone_dust',1,2)
        if name=='holy_leaves':other['conditions']=[dict(condition=M+'random_chance',chance=.13)]
        item=dict(type=M+'alternatives',children=[item,other])
    if 'prism' in name and name!='budding_prism':
        item['conditions']=[silk]
        if name=='prism_cluster':
            other=entry(shard,4)
            other['functions'].append(dict(function=M+'apply_bonus',enchantment=M+'fortune',formula=M+'ore_drops'))
            item=dict(type=M+'alternatives',children=[item,other])
    loot('blocks',name,pool(item))

skills=dict(radiant_wave=('辉芒 · 强化光波','9 格直射，伤害 8、削气 16，保留显形亡魂增伤、封三角及灯与彩窗交互。'),
            holy_sun=('圣光普照','零耗气，冷却 22 秒。自身 6 秒减伤 25% 和气涌 IV。12 格内其他生物立即回 12 气，获得 6 秒气涌 II，敌我均有效。'),
            star_beam=('日冕贯星','蓄力 0.9 秒，潜行取消。成功释放耗气 72，贯穿 18 格内至多 5 名目标，首个伤害 22、削气 48，后续 14、24。'))
topics=dict(sun_hall='下界的圣光之地\n沿发光的地狱岩寻找双塔。拆除西塔二楼、北耳堂、东高台和南侧地窖的笼子，击杀守卫与术士，光波射中中央灯芯。空手点灯查看进度。',
    sun_trial='圣光之源 · 法厄同\n离灯 16 格外可断其补气。躲开追扫后横移避刺，腾空时先躲光束，再离开红圈。日车近圈跳跃，远圈借柱。紫阵锁定后有 1.6 秒撤离。命中封防 15 秒，水平守气形态除外。首领削气有 50% 穿透。\n首胜后选光波按 X 切招。手持日轮合金锭右击灯座再用光波复战。',
    sun_garden='棱晶与灯果\n棱晶芽体旁放萤石加快生长。成熟簇掉晨辉晶片。圣光树苗可在泥土、菌岩与圣光地狱岩上种植。右击成熟灯果采收，比较器读成熟度。',
    sun_kiln='日轮合金\n合金坯在魔法熔炉烧制 8 秒，每锭消耗 4 热量。圣光之灯覆盖半径 16 格，每秒额外回 12 气。佩戴防具减半，水平守气除外。红石信号关闭家用灯。',
    sun_arms='曙誓\n巡日长矛蓄力投掷，再按召回。破晓剑满蓄力命中后 4 秒内接光波穿透一次。晨星短弓潜行满弓用普通箭和 6 气照明，晚祷盾挡住投射物后潜行使用闪光。')
chapters=[('sun','圣光之地','corona_core',list(topics)[:2],list(skills),recipes[:12]),
          ('garden','圣光木与晨白石','holy_sapling',list(topics)[2:],[],recipes[12:-16]),
          ('glass','日轮彩窗','yellow_rose_window',[],[],recipes[-16:])]
common={'biome.sevenstars.land_of_radiance':'圣光之地','trim_pattern.sevenstars.corona':'日冕',
        'message.sevenstars.offer_sun':'以光波射中灯芯，用一枚日轮合金锭再次挑战。',
        'message.sevenstars.sun_seal':'断曜圣裁：防具已被封印 15 秒',
        'message.sevenstars.sun_reserve':'断曜圣裁：水平守气形态抵御了封印',
        'message.sevenstars.sun_reward':'获得日冕核心。光波已强化，选中光波后按 X 切招。',
        'message.sevenstars.sun_hall':'尚有 %s 个刷怪笼，%s 名守敌。清场后以光波击中灯芯。'}
for n,title in names.items():common[('block' if n in blocks else 'item')+'.sevenstars.'+n]=title
for e,title in [('lost_sorcerer','失智术士'),('light_guard','圣光守卫'),('phaethon','圣光之源 · 法厄同')]:
    common['entity.sevenstars.'+e]=title
    common['item.sevenstars.'+e+'_spawn_egg']=title+'刷怪蛋'
for e in ['magma_boat','magma_chest_boat']:common['entity.sevenstars.'+e]=names[e]
for k,(title,desc) in skills.items():
    common['skill.sevenstars.'+k]=title
    common['skill.sevenstars.'+k+'.desc']=desc
    common['codex.sevenstars.effect.'+k]=desc
for k,body in topics.items():common['codex.sevenstars.topic.'+k]=body
lines=[]
for id,title,icon,ts,ss,rs in chapters:
    common['codex.sevenstars.chapter.stage5.'+id+'.title']=title
    lines.append('            new Chapter(5, "stage5.'+id+'", "'+icon+'", List.of(')
    entries=[kind+'("'+name+'")' for kind,seq in [('topic',ts),('skill',ss),('craft',rs)] for name in seq]
    for i in range(0,len(entries),3):lines.append('                    '+', '.join(entries[i:i+3])+(',' if i+3<len(entries) else ')),'))
java=root/'src/main/java/com/example/examplemod/codex/CodexIndex.java'
txt=java.read_text('utf8')
txt=re.sub('            // Sanctuary begin.*?            // Sanctuary end\n','',txt,flags=re.S)
index=txt.index('            new Chapter(5, "stage5.road"')
java.write_text(txt[:index]+'            // Sanctuary begin\n'+'\n'.join(lines)+'\n            // Sanctuary end\n'+txt[index:],'utf8')
for lang in ['zh_cn','en_us']:
    p=assets/'lang'/(lang+'.json')
    txt=p.read_text('utf8')
    vals=common.copy()
    if lang=='en_us':
        for k in vals:
            if k.startswith(('block.','item.','entity.','biome.','trim_pattern.','skill.')) and not k.endswith('.desc'):
                vals[k]=k.split('.')[-1].replace('_',' ').title()
        vals.update({'message.sevenstars.offer_sun':'Fire Light Wave at the lamp to spend one solar ingot and challenge again.',
                     'message.sevenstars.sun_hall':'Spawners left: %s. Defenders: %s. Clear the hall and hit the lamp with Light Wave.',
                     'message.sevenstars.sun_seal':'Solar Verdict sealed defenses for 15s',
                     'message.sevenstars.sun_reserve':'Level in reserve mode resisted Solar Verdict',
                     'message.sevenstars.sun_reward':'Light Wave empowered. Select it and press X to cycle spells.'})
        for k,desc in {
            'radiant_wave':'Fire a nine-block ray for 8 damage and 16 Qi drain. Retains all Light Wave interactions.',
            'holy_sun':'No cost. 22s cooldown. Gain 25% damage reduction and Qi Surge IV for 6s. All other creatures within 12 blocks recover 12 Qi and gain Qi Surge II for 6s.',
            'star_beam':'Charge for 0.9s. Sneak to cancel. Spend 72 Qi on release to pierce up to five targets within 18 blocks. Deal 22 damage and drain 48 Qi from the first target, then 14 damage and 24 Qi drain.'
        }.items():
            vals['skill.sevenstars.'+k+'.desc']=vals['codex.sevenstars.effect.'+k]=desc
        for k,title in [('sun','Land of Radiance'),('garden','Holy Wood and Dawnstone'),('glass','Rose Windows')]:
            vals['codex.sevenstars.chapter.stage5.'+k+'.title']=title
        for k,desc in {
            'sun_hall':'The Cathedral\nBreak the spawners in the west tower, north transept, east choir and south crypt. Defeat the defenders, then fire Light Wave at the lamp.',
            'sun_trial':'Phaethon\nLure him outside the 16-block lamp. Sidestep the sweep and thrust. Dodge the aerial beam, then leave the red circle. Jump the inner spokes or hide behind columns. Leave the violet seal within 1.6s. It disables defenses for 15s except Level in reserve mode. Half of his Qi drain pierces defenses.\nCycle Light Wave with X. Offer a solar ingot to challenge again.',
            'sun_garden':'Prisms and fruit\nGlowstone speeds prism growth. Plant holy saplings on dirt, nylium or holy netherrack. Harvest ripe lantern fruit by hand or with dispensed shears.',
            'sun_kiln':'Solar ingots\nEach blank takes 8s and 4 heat in a magic kiln. Lamps grant 12 Qi per second within 16 blocks. Defensive charms halve the bonus except in reserve mode. Redstone disables the home lamp.',
            'sun_arms':'Dawn Oath\nThrow the spear and use again to recall it. Follow a charged sword hit with Light Wave. Sneak at full draw for a light arrow or use the shield after blocking a projectile to release a flash.'
        }.items():vals['codex.sevenstars.topic.'+k]=desc
    for k,v in vals.items():
        if '"'+k+'"' not in txt:txt=txt.rstrip()[:-1].rstrip()+',\n  "'+k+'": '+json.dumps(v,ensure_ascii=False)+'\n}\n'
        else:
            txt=re.sub('^  "'+re.escape(k)+'": .*?(,?)$',lambda m:'  "'+k+'": '+json.dumps(v,ensure_ascii=False)+m[1],txt,flags=re.M)
    p.write_text(txt,'utf8')

# The jar is sampled for a list of swatches only. Actual sprites stay in the player's resource pack.
jar=Path(os.environ.get('GRADLE_USER_HOME',Path.home()/'.gradle'))/'caches/forge_gradle/minecraft_repo/versions/1.20.1/client.jar'
client=zipfile.ZipFile(jar)
def sprite(name):
    return Image.open(io.BytesIO(client.read('assets/minecraft/textures/'+name+'.png'))).convert('RGBA')
def save(im,name):
    p=assets/'textures'/(name+'.png')
    p.parent.mkdir(parents=True,exist_ok=True)
    im.save(p)
atlas=res/'assets/minecraft/atlases/blocks.json'
sources=[s for s in load(atlas)['sources'] if not s.get('palette_key','').startswith(S+'palettes/sun_')]
def rgb(c):return tuple(bytes.fromhex(c))
def ramp(t,colors):
    t=max(0,min(.9999,t))*(len(colors)-1)
    return tuple(round(a+(b-a)*(t-int(t))) for a,b in zip(rgb(colors[int(t)]),rgb(colors[int(t)+1])))
def palette(tex,key,colors):
    ns=tex.split()
    vals=sorted({(r,g,b) for name in ns for r,g,b,a in sprite(name).getdata() if a},key=lambda x:(sum(x),x))
    low=min(map(sum,vals));high=max(map(sum,vals))
    out=[ramp((sum(c)-low)/max(1,high-low),colors.split()) for c in vals]
    path='palettes/sun_'+key
    for name,pixels in [(path+'_key',vals),(path,out)]:
        im=Image.new('RGB',(len(vals),1));im.putdata(pixels);save(im,name)
    sources.append(dict(type=M+'paletted_permutations',textures=[M+t for t in ns],palette_key=S+path+'_key',
                        permutations={'sevenstars_sun':S+path}))
def pal(name):return M+name+'_sevenstars_sun'
def blockset(ids,key,colors):palette(' '.join('block/'+s for s in ids.split()),key,colors)
blockset('netherrack','netherrack','49222a 843c30 b05d39 d38d50 ffda82 fff3ba')
blockset('nether_bricks chiseled_nether_bricks','bricks','46202a 693037 9c5542 c4844c f7c87f')
blockset('budding_amethyst small_amethyst_bud medium_amethyst_bud large_amethyst_bud amethyst_cluster','prism','83443b b76631 e9a03e ffdb71 fff1ae fffef5')
blockset('calcite quartz_pillar quartz_pillar_top quartz_bricks','dawn','ab8974 d5b693 eedbbb fbf2dd fffcf5')
blockset('birch_log birch_log_top','bark','654039 975542 d5ab83 f0dcbe fff6df')
blockset('stripped_birch_log stripped_birch_log_top birch_planks birch_trapdoor birch_door_top birch_door_bottom','wood','815039 bb7950 e5aa63 ffd682 fff4c0')
blockset('azalea_leaves azalea_side azalea_top oak_sapling','leaves','133e42 205450 367762 789a55 eec36c')
blockset('dandelion','bloom','846134 b58b24 e49736 ffd55e fffff2')
blockset('cave_vines cave_vines_lit','fruit','274540 38795c b59331 ffd64e fff2a4')
blockset('sea_lantern','lamp','995432 c08447 f5c866 fff2ba ffffe6')
palette('item/nether_brick item/amethyst_shard item/gold_ingot item/gold_nugget item/iron_sword item/bow item/bow_pulling_0 item/bow_pulling_1 item/bow_pulling_2 item/echo_shard item/blaze_rod item/sunflower item/fire_charge item/spyglass item/honey_bottle item/birch_boat item/birch_chest_boat item/rib_armor_trim_smithing_template'.replace('item/sunflower ',''),
        'forged','674139 945030 c57839 eca942 ffdf87 fff4d2 fffff7')
write(atlas,dict(sources=sources))
trimatlas=res/'assets/minecraft/atlases/armor_trims.json'
tr=load(trimatlas)
for suffix in ['','_leggings']:
    id='trims/models/armor/corona'+suffix
    if S+id not in tr['sources'][0]['textures']:tr['sources'][0]['textures'].append(S+id)
    colorset=list(sprite('trims/color_palettes/trim_palette').getdata())
    img=Image.new('RGBA',(64,32));pen=ImageDraw.Draw(img)
    for x,y,w,h in ([(4,20,4,12),(20,20,8,12)] if suffix else [(8,8,8,8),(20,20,8,12),(44,20,4,12),(4,20,4,12)]):
        for i in range(w):
            j=round(abs(i-(w-1)/2))
            pen.point((x+i,y+1+j),colorset[min(6,2+j)])
            pen.point((x+i,y+h-2),colorset[3])
            if i%3==0:pen.line((x+i,y+3+j,x+i,y+h-4),colorset[5])
    save(img,id)
write(trimatlas,tr)
def model(name,parent,tex,kind='block',**extra):
    write(assets/'models'/kind/(name+'.json'),dict(parent=(M+kind+'/' if ':' not in parent else '')+parent,textures=tex,**extra))
def icon(n,tex,hand=False,**kwargs):
    model(n,'handheld' if hand else 'generated',dict(layer0=tex),'item',**kwargs)
def state(n,variants):
    write(assets/'blockstates'/(n+'.json'),dict(variants=variants))
def ref(n,**args):return dict(model=S+'block/'+n,**args)
def simple(n):state(n,{'':ref(n)})
def bpal(n):return pal('block/'+n)
def cube(n,base,overlay=None,layer='solid'):
    simple(n)
    if not overlay:
        model(n,'cube_all',dict(all=base),render_type=M+layer)
        return
    path='block/'+n+'_glow'
    save(overlay,path)
    sides=['north','south','up','down','west','east']
    elements=[]
    for tex in ('base','light'):
        faces={s:dict(texture='#'+tex,cullface=s,**(dict(forge_data=dict(block_light=15,sky_light=15)) if tex=='light' else {})) for s in sides}
        # The two faces share a cutout pass. Offset the overlay slightly to avoid z fighting.
        pad=0 if tex=='base' else .008
        elements.append({'from':[-pad]*3,'to':[16+pad]*3,'shade':tex=='base','faces':faces})
    model(n,'block',dict(base=base,light=S+path,particle=base),render_type=M+layer,elements=elements)
def mask():return Image.new('RGBA',(16,16))
rock=mask();pen=ImageDraw.Draw(rock)
for line in [[(0,6),(2,6),(2,5),(4,5),(4,4),(6,4)],[(4,5),(5,6),(5,8),(7,8)],[(12,12),(13,11),(15,11)],[(13,11),(13,9),(14,8)]]:
    pen.line(line,'#ffc854')
for xy in [(2,5),(5,8),(13,10),(9,2),(10,13),(6,4)]:pen.point(xy,'#fff4bb')
cube('holy_netherrack',bpal('netherrack'),rock,'cutout')
for n in ['holy_nether_bricks','chiseled_holy_nether_bricks']:
    mortar=mask();pen=ImageDraw.Draw(mortar)
    for y in (3,7,11,15):
        for x in range((y%8)//2,16,7):
            pen.line((x,y,x+3,y),'#d19750');pen.point((x+1,y),'#f6cd75')
    cube(n,bpal(n.replace('holy_','')),mortar,'cutout')
for n,base in [('dawnstone','calcite'),('dawnstone_bricks','quartz_bricks'),('holy_planks','birch_planks'),('holy_leaves','azalea_leaves')]:
    cube(n,bpal(base),layer='cutout_mipped' if n=='holy_leaves' else 'solid')
cube('budding_prism',bpal('budding_amethyst'))
for n in ['holy_lamp','sanctuary_lamp']:
    im=mask();pen=ImageDraw.Draw(im)
    pen.polygon([(7,1),(14,7),(14,8),(8,14),(7,14),(1,8),(1,7)],outline='#bc7937')
    pen.rectangle((5,5,10,10),outline='#f6ae46');pen.rectangle((7,7,8,8),fill='#fffdf4')
    if n=='sanctuary_lamp':
        for i in [0,14]:
            for j in [0,14]:pen.rectangle((i,j,i+1,j+1),fill='#4e827a')
    cube(n,bpal('sea_lantern'),im,'cutout')
model('holy_lamp_off','cube_all',dict(all=M+'block/redstone_lamp'))
state('holy_lamp',{'lit=true':ref('holy_lamp'),'lit=false':ref('holy_lamp_off')})
for c in colors:
    im=mask();pen=ImageDraw.Draw(im)
    pen.polygon([(7,0),(15,7),(15,8),(8,15),(7,15),(0,8),(0,7)],outline='#bf8948')
    pen.rectangle((5,5,10,10),outline='#ffdc82')
    pen.rectangle((7,7,8,8),fill='#fffdba')
    cube(c+'_rose_window',M+'block/'+c+'_stained_glass',im,'translucent')
for n in ['holy_log','stripped_holy_log','holy_wood','stripped_holy_wood','dawnstone_pillar']:
    base=n.replace('holy','birch').replace('wood','log').replace('dawnstone','quartz')
    model(n,'cube_column',dict(side=bpal(base),end=bpal(base if n.endswith('wood') else base+'_top')))
    state(n,{'axis=y':ref(n),'axis=x':ref(n,x=90,y=90),'axis=z':ref(n,x=90)})
for n in ['prism_cluster','small_prism_bud','medium_prism_bud','large_prism_bud','glow_bloom','holy_sapling']:
    base=dict(glow_bloom='dandelion',holy_sapling='oak_sapling').get(n,n.replace('prism','amethyst'))
    model(n,'cross',dict(cross=bpal(base)),render_type=M+'cutout')
    if 'prism' in n:state(n,{'facing='+d:ref(n,x=x,y=y) for d,x,y in [('up',0,0),('down',180,0),('north',90,0),('east',90,90),('south',90,180),('west',90,270)]})
    else:simple(n)
    icon(n,bpal(base))
for age in range(4):
    n='lantern_fruit_'+str(age)
    model(n,'cross',dict(cross=bpal('cave_vines_lit' if age==3 else 'cave_vines')),render_type=M+'cutout')
state('lantern_fruit',{'age='+str(i):ref('lantern_fruit_'+str(i)) for i in range(4)})
icon('lantern_fruit',bpal('cave_vines_lit'))
directions=['north','east','south','west']
for prefix,base,tex in [('holy','holy_planks','birch_planks'),('dawnstone','dawnstone','calcite'),('holy_nether_brick','holy_nether_bricks','nether_bricks')]:
    texture=bpal(tex)
    slab=prefix+'_slab'
    for suffix in ['','_top']:model(slab+suffix,'slab'+suffix,dict(top=texture,bottom=texture,side=texture))
    state(slab,{'type=top':ref(slab+'_top'),'type=bottom':ref(slab),'type=double':ref(base)})
    stairs=prefix+'_stairs'
    for suffix in ['','inner','outer']:
        model(stairs+('_'+suffix if suffix else ''),(suffix+'_' if suffix else '')+'stairs',dict(top=texture,bottom=texture,side=texture))
    variants={}
    for i,d in enumerate(directions):
        for half in ['top','bottom']:
            for shape in ['straight','outer_left','inner_left','outer_right','inner_right']:
                rot=i-1
                if shape.endswith('left'):rot-=1
                if half=='top' and shape!='straight':rot+=1
                suffix='' if shape=='straight' else '_'+shape.split('_')[0]
                variants[f'facing={d},half={half},shape={shape}']=ref(stairs+suffix,x=180 if half=='top' else 0,y=rot%4*90,uvlock=True)
    state(stairs,variants)
    fence=prefix=='holy'
    part='fence' if fence else 'wall'
    n=prefix+'_'+part
    for k in ['post','side','inventory']+([] if fence else ['side_tall']):
        model(n+'_'+k,('template_' if not fence and k!='inventory' else '')+part+'_'+k,{'texture' if fence else 'wall':texture})
    parts=[dict(apply=ref(n+'_post'),**({} if fence else dict(when=dict(up='true'))))]
    for i,d in enumerate(directions):
        for side in (['true'] if fence else ['low','tall']):
            parts.append(dict(when={d:side},apply=ref(n+'_side'+('_tall' if side=='tall' else ''),y=i*90,uvlock=True)))
    write(assets/'blockstates'/(n+'.json'),dict(multipart=parts))
    model(n,S+'block/'+n+'_inventory',{},'item')
tex=bpal('birch_planks')
for n,off,on in [('holy_button','button','button_pressed'),('holy_pressure_plate','pressure_plate_up','pressure_plate_down')]:
    model(n,off,dict(texture=tex));model(n+'_on',on,dict(texture=tex))
    states={}
    for v in ['false','true']:
        key='powered='+v;item=n+('_on' if v=='true' else '')
        if n=='holy_button':
            for face,x in [('floor',0),('wall',90),('ceiling',180)]:
                for i,d in enumerate(directions):states[f'face={face},facing={d},'+key]=ref(item,x=x,y=(i+(2 if face=='ceiling' else 0))%4*90)
        else:states[key]=ref(item)
    state(n,states)
model('holy_button',M+'block/button_inventory',dict(texture=tex),'item')
for name in ['holy_door','holy_trapdoor','holy_fence_gate']:
    variants={}
    for i,d in enumerate(directions):
        for opened in ['true','false']:
            key=f'facing={d},open={opened}'
            op=opened=='true'
            if name=='holy_fence_gate':
                for wall in ['true','false']:
                    suffix=('_wall' if wall=='true' else '')+('_open' if op else '')
                    model(name+suffix,'template_fence_gate'+suffix,dict(texture=tex))
                    variants[key+',in_wall='+wall]=ref(name+suffix,y=(i+2)%4*90,uvlock=True)
            elif name=='holy_trapdoor':
                for half in ['top','bottom']:
                    suffix='_open' if op else '_'+half
                    model(name+suffix,'template_orientable_trapdoor'+suffix,dict(texture=bpal('birch_trapdoor')),render_type=M+'cutout')
                    flip=op and half=='top'
                    variants[key+',half='+half]=ref(name+suffix,x=180 if flip else 0,y=(i+(2 if flip else 0))%4*90)
            else:
                for half in ['upper','lower']:
                    for hinge in ['left','right']:
                        suffix=('_top' if half=='upper' else '_bottom')+'_'+hinge+('_open' if op else '')
                        model(name+suffix,'door'+suffix,dict(top=bpal('birch_door_top'),bottom=bpal('birch_door_bottom')),render_type=M+'cutout')
                        rot=i-1+((1 if hinge=='left' else -1) if op else 0)
                        variants[key+',half='+half+',hinge='+hinge]=ref(name+suffix,y=rot%4*90)
    state(name,variants)
icon('holy_door',M+'item/birch_door')
model('holy_trapdoor',S+'block/holy_trapdoor_bottom',{},'item')
for n in ['holy_sign','holy_hanging_sign']:
    simple(n)
    model(n,'block',dict(particle=bpal('birch_planks')))
    state(n.replace('holy_','holy_wall_'),{'':ref(n)})
    icon(n,M+'item/'+n.replace('holy','birch'))
for n in sorted(blocks):
    if n.endswith('sign'):continue
    if n.endswith(('_wall','_fence','_bud')) or n in ['holy_door','holy_trapdoor','holy_button','prism_cluster','holy_sapling','glow_bloom','lantern_fruit']:continue
    model(n,S+'block/'+n,{},'item')
for n in ['lost_sorcerer','light_guard','phaethon']:model(n+'_spawn_egg','template_spawn_egg',{},'item')
for n,base in dict(holy_nether_brick='nether_brick',dawn_shard='amethyst_shard',clear_oil='honey_bottle',
    solar_ingot='gold_ingot',solar_blank='echo_shard',corona_core='fire_charge',magma_boat='birch_boat',
    magma_chest_boat='birch_chest_boat',corona_armor_trim_smithing_template='rib_armor_trim_smithing_template').items():
    icon(n,pal('item/'+base))
for name in ['guard_spear','sun_spear','vesper_shield','sun_lens','dawn_sword']:
    im=mask();p=ImageDraw.Draw(im)
    if 'spear' in name:
        p.line((1,15,14,2),'#9e5634',2);p.line((0,14,12,2),'#efd685')
        p.polygon([(9,5),(11,1),(15,0),(14,4),(10,6)],fill='#cd853f')
        p.line((10,5,15,0),'#fff7c8');p.line((10,4,13,1),'#ffdd77')
        p.line((7,4,11,8),'#b88249')
        if name=='sun_spear':
            p.line((6,3,8,5),'#fff3b3');p.line((10,7,12,9),'#fff3b3')
            p.line((7,7,4,7,4,10),'#b6442e');p.rectangle((8,5,9,6),fill='#46e6c6')
    elif name=='vesper_shield':
        p.polygon([(2,2),(7,0),(13,2),(13,10),(8,15),(7,15),(2,10)],fill='#487575',outline='#f9cd7a')
        p.line((4,3,4,10,7,13,11,10,11,3),'#a3cac1')
        p.line((7,1,7,13),'#dd9247');p.line((3,7,12,7),'#fff0ab')
        p.rectangle((5,5,9,9),fill='#eca43e',outline='#fff4c8')
    elif name=='sun_lens':
        p.ellipse((1,1,14,14),fill='#83bfb6',outline='#be7733')
        p.ellipse((2,2,13,13),outline='#ffdc87');p.line((4,7,7,4),'#fffde7',2);p.line((8,11,11,8),'#5b9490')
    else:
        p.line((4,8,7,11),'#ffed9d');p.line((5,9,2,9,1,8),'#d99247')
        p.line((6,10,6,13,7,14),'#d99247');p.point((5,10),'#49ffdd')
    save(im,'item/'+name)
    if name=='dawn_sword':model(name,'handheld',dict(layer0=pal('item/iron_sword'),layer1=S+'item/'+name),'item')
    else:icon(name,S+'item/'+name,'spear' in name)
overrides=[]
for stage in range(3):
    name='morning_bow_'+str(stage)
    model(name,M+'item/bow',dict(layer0=pal('item/bow_pulling_'+str(stage))),'item',overrides=[])
    overrides.append(dict(predicate=dict(pulling=1,pull=[0,.55,.88][stage]),model=S+'item/'+name))
model('morning_bow',M+'item/bow',dict(layer0=pal('item/bow')),'item',overrides=overrides)
# Custom UV paint on humanoid geometry. Distinct masks, cloth borders and crown.
for name,cloth,shade,metal,eye in [('lost_sorcerer','#7f3448','#4c213b','#d78c53','#b5f7e7'),
    ('light_guard','#3a7579','#224456','#e3bd7a','#ffcf45'),('phaethon','#c05936','#773143','#ffce72','#fffec7')]:
    im=Image.new('RGBA',(64,64));p=ImageDraw.Draw(im)
    def rect(x,y,w,h,col):p.rectangle((x,y,x+w-1,y+h-1),fill=col)
    for x,y,w,h in [(0,0,32,16),(16,16,24,16),(0,16,16,16),(40,16,16,16),(16,48,16,16),(32,48,16,16)]:
        rect(x,y,w,h,cloth)
        for i in range(w):
            if i%4==0:rect(x+i,y,1,h,shade)
        for j in [3,h-4,h-2]:rect(x,y+j,w,1,metal)
        for i in range(1,w,4):rect(x+i,y+h-3,2,1,'#ffdf91')
    rect(8,8,8,8,shade)
    rect(9,10,6,5,'#352748')
    rect(9,11,2,1,eye);rect(13,11,2,1,eye)
    for i in range(8):
        rect(8+i,8,1,1+(i in [0,3,4,7]),metal)
        rect(20+i,20+int(min(i,7-i)),1,3,metal)
        rect(20+i,26+int(min(i,7-i)),1,1,metal)
    rect(23,24,2,2,eye)
    if name!='lost_sorcerer':
        rect(11,12,2,4,metal);rect(8,15,8,1,metal)
        for x,y in [(44,20),(36,52)]:rect(x,y,4,4,metal);rect(x+1,y+1,2,1,'#ffecb2')
    else:
        rect(40,8,8,2,cloth);rect(40,9,1,7,shade);rect(47,9,1,7,shade)
    if name=='phaethon':
        for x in range(8):rect(x+40,8,1,1+(x%3==0),eye)
        rect(20,36,1,12,metal);rect(27,36,1,12,metal)
    save(im,'entity/'+name)

# Fail generation on typos in template references or missing atlas sprites.
def check():
    from itertools import chain
    atlas_names={texture+'_'+suffix for source in sources for texture in source.get('textures',[])
                 for suffix in source.get('permutations',{})}
    def verify(kind,id,ext):
        if id.startswith('#'):return
        ns,name=id.split(':') if ':' in id else ('minecraft',id)
        if kind=='textures' and id in atlas_names:return
        path='assets/'+ns+'/'+kind+'/'+name+ext
        assert path in client.namelist() or (res/path).exists(),path
    models=set()
    for n in sorted(blocks):
        state_data=load(assets/'blockstates'/(n+'.json'))
        for obj in chain(state_data.get('variants',{}).values(),[x['apply'] for x in state_data.get('multipart',[])]):
            models.add(obj['model'])
    models.update(S+'item/'+n for n in names)
    models.update(S+'item/'+n+'_spawn_egg' for n in ['lost_sorcerer','light_guard','phaethon'])
    visited=set()
    while models:
        id=models.pop()
        if id in visited:continue
        visited.add(id)
        verify('models',id,'.json')
        if not id.startswith(S):continue
        obj=load(assets/'models'/(id.split(':')[1]+'.json'))
        if 'parent' in obj:models.add(obj['parent'])
        for override in obj.get('overrides',[]):models.add(override['model'])
        for texture in obj.get('textures',{}).values():verify('textures',texture,'.png')
    print('Checked',len(blocks),'blockstates,',len(visited),'models and',len(recipes),'recipes.')
check()
