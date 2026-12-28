"""Generate the post-dragon recipes, tags, models and localized guide pages."""
from pathlib import Path
import json
from PIL import Image
import gear_inlays
root=Path('src/main/resources')
data=root/'data/sevenstars'
assets=root/'assets/sevenstars'
m='sevenstars:'
def save(path,obj):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(obj,ensure_ascii=False,indent=2)+'\n','utf8')
def item(id):
    return dict(item=id if ':' in id else 'minecraft:'+id)
def shaped(name,rows,keys,count=1,result=None):
    save(data/'recipes'/f'{name}.json',dict(type='minecraft:crafting_shaped',pattern=rows.split('/'),
        key={k:item(v) for k,v in keys.items()},result=dict(item=m+(result or name),count=count)))
S=m+'magic_steel'
C=m+'qi_coil'
Q=m+'qi_crystal_shard'
T=m+'azure_upgrade_smithing_template'
shaped('reinforced_scale',' Q /DSD/ Q ',dict(Q=Q,D='diamond',S=m+'azure_dragon_scale'))
shaped('copy_azure_template','DTD/DQD/DDD',dict(D='diamond',T=T,Q=m+'qi_crystal_block'),2,'azure_upgrade_smithing_template')
shaped('qi_coil',' C /CQC/ S ',dict(C='copper_ingot',Q=Q,S=S),2)
shaped('qi_condenser','SFS/CGC/SRS',dict(S=S,F=m+'frost_marrow_crystal',G='glass',C=C,R='redstone_block'))
shaped('fluid_tank','ISI/G G/ISI',dict(I='iron_ingot',S=S,G='glass'))
shaped('binding_chain',' IC/ISI/CI ',dict(I='chain',C=C,S=m+'shieldbreaker_bone'))
shaped('qi_jetpack','SRS/CTC/B B',dict(S=S,R=m+'star_rune_shard',C=C,T='blast_furnace',B='blaze_rod'))
names={
    'reinforced_scale':('强化青龙鳞片','Reinforced Azure Scale'),
    'azure_upgrade_smithing_template':('青龙升级锻造模板','Azure Upgrade Smithing Template'),
    'magic_steel':('魔钢合金','Magic Steel'),
    'qi_coil':('导气线圈','Qi Coil'),
    'binding_chain':('缚物铁索','Binding Chain'),
    'qi_jetpack':('喷“气”背包','Qi Jetpack'),
    'liquid_qi_bucket':('液化气桶','Bucket of Liquid Qi')}
for kind,pattern,zh in [('helmet','SSS/S S','头盔'),('chestplate','S S/SSS/SSS','胸甲'),('leggings','SSS/S S/S S','护腿'),('boots','S S/S S','靴子')]:
    name='azure_scale_'+kind
    names[name]=('青龙鳞'+zh,'Azure Scale '+kind.title())
    save(data/'recipes'/f'{name}.json',dict(type='minecraft:smithing_transform',template=item(T),base=item('netherite_'+kind),
        addition=item(m+'reinforced_scale'),result=item(m+name)))
    name='magic_steel_'+kind
    names[name]=('魔钢'+zh,'Magic Steel '+kind.title())
    shaped(name,pattern,dict(S=S))
for kind,pattern,zh in [('sword','S/S/I','剑'),('pickaxe','SSS/ I / I ','镐'),('axe','SS/SI/ I','斧'),('shovel','S/I/I','锹'),('hoe','SS/ I/ I','锄')]:
    name='magic_steel_'+kind
    names[name]=('魔钢'+zh,'Magic Steel '+kind.title())
    shaped(name,pattern,dict(S=S,I='stick'))
# Let the client apply the material ramps to its own sprites, just like trim palettes.
# Only map metal shades. Wood, alpha, and all other pixels come from the active pack.
armor=['helmet','chestplate','leggings','boots']
tools=['sword','axe','pickaxe','shovel','hoe']
material_models={}
sources=[]
def palette(key,colors):
    path=assets/'textures/palettes'/(key+'.png')
    path.parent.mkdir(parents=True,exist_ok=True)
    swatches=colors.split()
    strip=Image.new('RGB',(len(swatches),1))
    strip.putdata([tuple(bytes.fromhex(c)) for c in swatches])
    strip.save(path)
    return m+'palettes/'+key

def material(key,parts,base,colors):
    assert len(base.split())==len(colors.split())
    suffix='sevenstars_'+key
    sources.append(dict(type='minecraft:paletted_permutations',
                        textures=['minecraft:item/'+name for name in parts],
                        palette_key=palette(key+'_source',base),
                        permutations={suffix:palette(key,colors)}))
    for name,target in parts.items():
        parent='handheld' if name.removeprefix('iron_') in tools else 'generated'
        material_models[target]=dict(parent='minecraft:item/'+parent,
            textures=dict(layer0='minecraft:item/'+name+'_'+suffix))

iron='181818 191919 2d2d2d 353535 444444 585858 5e5e5e 6b6b6b 727272 828282 969696 a8a8a8 bebebe c1c1c1 c6c6c6 d8d8d8 ffffff'
steel={'iron_'+part:'magic_steel_'+part for part in armor+tools}
steel['iron_ingot']='magic_steel'
material('steel',steel,iron,
    '3e365b 3e365b 524970 4c4369 5f557e 69608b 655b86 766e9a 7d74a4 887fb3 948cc3 a49cd2 adaada b4b0e0 bcb9e4 cfd1f2 f3f7ff')
armor_shades='191919 2d2d2d 6b6b6b 969696 c6c6c6 d8d8d8 ffffff'
material('azure',{'iron_'+part:'azure_scale_'+part for part in armor},armor_shades,
    '145065 1b6279 237e93 26a8aa 58d4c1 88e9d4 dffff0')
material('qi',{'iron_helmet':'qi_helmet'},armor_shades,
    '375966 446b75 5c8b93 75b3b4 a7d8ce cdf2e5 f5fffd')
material('cooldown',{'iron_chestplate':'cooldown_chestplate'},armor_shades,
    '57412e 715036 936237 bb894e e7b976 f7d99c fff9de')
material('liquid_qi',{'water_bucket':'liquid_qi_bucket'},
    '234fcc 2e58d3 345fda 446fe9 5a82f3','107a80 11999a 1eb6aa 41d9bd 89f2db')
material('azure_upgrade',{'netherite_upgrade_smithing_template':'azure_upgrade_smithing_template'},
    '340e0e 511515 652828 723232 854242 209ab8 4bc9c9 60e8e8',
    '154c61 1b6474 247d86 309a99 5fbab0 b5702f f1bd58 fff1aa')
# The stone variant has one extra reflected-light shade (526b50).
# Leave the stone and deepslate pixels to the client's block atlas.
ore_bases=['minecraft:block/emerald_ore','minecraft:block/deepslate_emerald_ore']
sources.append(dict(type='minecraft:paletted_permutations',textures=ore_bases,
    palette_key=palette('qi_ore_source','375b3e 526b50 007b18 1c9829 17c544 17dd62 41f384 d9ffeb'),
    permutations=dict(sevenstars_qi_ore=palette('qi_ore','395654 536c69 0c646a 128286 18ad9b 27c6af 7cf8da defff1'))))
for prefix,base in zip(('', 'deepslate_'),ore_bases):
    save(assets/'models/block'/(prefix+'qi_crystal_ore.json'),
         dict(parent='minecraft:block/cube_all',textures=dict(all=base+'_sevenstars_qi_ore')))
gear_inlays.generate()
for name in material_models:
    if name.startswith(('magic_steel_', 'azure_scale_')):
        material_models[name]['textures']['layer1']=m+'item/'+name+'_inlay'
atlas=root/'assets/minecraft/atlases/blocks.json'
if atlas.exists():
    generated={source['palette_key'] for source in sources}
    sources.extend(source for source in json.loads(atlas.read_text('utf8'))['sources']
                   if source.get('palette_key') not in generated)
save(atlas,dict(sources=sources))
for name in sorted(set(names)|set(material_models)):
    model=material_models.get(name,dict(parent='minecraft:item/generated',textures=dict(layer0=m+'item/'+name)))
    save(assets/'models/item'/f'{name}.json',model)
for name in ['fluid_tank','qi_condenser']:
    save(assets/'blockstates'/f'{name}.json',dict(variants={'':dict(model=m+'block/'+name)}))
    save(assets/'models/block'/f'{name}.json',dict(parent='minecraft:block/cube_bottom_top',textures=dict(
        top=m+'block/'+name+'_top',bottom=m+'block/'+name+'_top',side=m+'block/'+name)))
    save(assets/'models/item'/f'{name}.json',dict(parent=m+'block/'+name))
    save(data/'loot_tables/blocks'/f'{name}.json',dict(type='minecraft:block',pools=[dict(rolls=1,entries=[dict(
        type='minecraft:item',name=m+name,functions=[dict(function='minecraft:copy_nbt',source='block_entity',
        ops=[dict(source='Contents',target='BlockEntityTag.Contents',op='replace')])])],conditions=[dict(condition='minecraft:survives_explosion')])]))
save(assets/'blockstates/liquid_qi.json',dict(variants={'':dict(model=m+'block/liquid_qi')}))
save(assets/'models/block/liquid_qi.json',dict(textures=dict(particle='minecraft:block/water_still')))
save(data/'curios/slots/back.json',dict(size=1,operation='SET',order=44,icon='curios:slot/empty_back_slot',validators=['curios:tag']))
save(data/'curios/entities/jetpack.json',dict(entities=['minecraft:player'],slots=['back']))
def tag(namespace,kind,key,values):
    path=root/'data'/namespace/'tags'/kind/(key+'.json')
    old=json.loads(path.read_text('utf8')) if path.exists() else dict(replace=False,values=[])
    old['values']+= [x for x in values if x not in old['values']]
    save(path,old)
tag('curios','items','back',[m+'qi_jetpack'])
tag('minecraft','point_of_interest_type','acquirable_job_site',[m+'antiquarian',m+'mage'])
for key in ['mineable/pickaxe','needs_iron_tool']:
    tag('minecraft','blocks',key,[m+'fluid_tank',m+'qi_condenser'])
tag('minecraft','items','trimmable_armor',[m+n for n in names if n.endswith(('_helmet','_chestplate','_leggings','_boots'))])
tag('forge','items','ingots/magic_steel',[S])
tag('forge','items','ingots',['#forge:ingots/magic_steel'])
tag('forge','fluids','liquid_qi',[m+'liquid_qi',m+'flowing_liquid_qi'])
tag('forge','items','buckets/liquid_qi',[m+'liquid_qi_bucket'])
strings={'item.sevenstars.'+key:value for key,value in names.items()}
strings.update({
'block.sevenstars.qi_condenser':('液化气装置','Qi Condenser'),
'block.sevenstars.fluid_tank':('流体储罐','Fluid Tank'),
'block.sevenstars.liquid_qi':('液化气','Liquid Qi'),
'fluid_type.sevenstars.liquid_qi':('液化气','Liquid Qi'),
'entity.minecraft.villager.sevenstars.antiquarian':('古物商人','Antiquarian'),
'entity.minecraft.villager.sevenstars.mage':('魔法师','Mage'),
'smithing.sevenstars.base':('下界合金盔甲','Netherite Armor'),
'smithing.sevenstars.azure':('青龙升级','Azure Upgrade'),
'key.sevenstars.jetpack':('喷气背包推进','Jetpack thrust'),
'message.sevenstars.reservoir':('%s  %s / %s mB','%s  %s / %s mB'),
'message.sevenstars.pack_fuel':('液化气 %s / 1000 mB','Liquid Qi %s / 1000 mB'),
'message.sevenstars.cool_pack':('喷嘴冷却中，1.5 秒后恢复','Nozzles cooling for 1.5 s'),
'message.sevenstars.tank_full':('装置剩余容量不足，本次未耗气','Not enough space. No Qi spent.'),
'tooltip.sevenstars.jetpack':('装备于背部。手持背包右击储罐加注。','Wear on your back. Use on a tank to refill.'),
'tooltip.sevenstars.chain':('学会铁索后，右击拉回，潜行右击连接载具。','Learn Iron Chain. Use to pull, sneak-use to couple vehicles.'),
'message.sevenstars.chain_learn':('需先学会铁索法术','Learn Iron Chain first'),
'message.sevenstars.chain_cancel':('已取消选取','Selection cleared'),
'message.sevenstars.chain_vehicle':('请选择矿车或船只','Choose a minecart or boat'),
'message.sevenstars.chain_first':('已选牵引端，再选后车或再次选择以解开','Lead selected. Select a trailer or repeat to detach.'),
'message.sevenstars.chain_join':('载具已连接','Vehicles coupled'),
'message.sevenstars.chain_detach':('已解开该载具的连接','Vehicle uncoupled'),
'message.sevenstars.chain_distance':('请靠近至 12 格内，并检查连接方向、占用和障碍','Check distance (12 blocks), line of sight, direction and free ends'),
'message.sevenstars.chain_miss':('前方 32 格内没有可拉取的目标','No target within 32 blocks'),
'message.sevenstars.kiln_fuel':('放入铁锭或魔法黏土，用青龙烈焰供热。切换原料前请取出存货。','Insert iron or magic clay and Azure Flame. Empty the kiln before changing inputs.'),
'message.sevenstars.kiln_stock':('原料 %s  ·  热量 %s  ·  成品 %s','Input %s  ·  Heat %s  ·  Output %s'),
'codex.sevenstars.smithing':('锻造台 · 模板、底材、强化材料','Smithing table · template, base, addition'),
})


for key,cn,en in [
('forge','青龙锻造','Azure Smithing'),('steel','魔钢工具与盔甲','Magic Steel'),('flight','储罐与飞行','Tanks and Flight'),('guilds','缚物与交易','Towing and Trade')]:
    strings['codex.sevenstars.chapter.stage4.'+key+'.title']=(cn,en)
for key,cn,en in [
('azure_forge','青龙锻造\n首胜共得 9 枚鳞片及 1 张升级模板，旧档登录补发新增份额。再次参与胜利获得 4 枚鳞片和 1 张模板。先复制模板，保留最后一张。\n\n用强化鳞片将下界合金盔甲逐件升级，保留附魔。全套护甲值 24、韧性 16，用强化鳞片修理。',
'Azure smithing\nFirst victory grants 9 scales and an upgrade template. Returning winners receive the extra supplies. Repeat wins give 4 scales and a template. Copy the template before spending the last one.\n\nUpgrade netherite pieces at a smithing table. Enchantments carry over. Full set grants 24 armor and 16 toughness. Repair with reinforced scales.'),
('steel','魔钢冶炼\n搭好河岸古窑篇的魔法熔炉。右击炉口投入铁锭和青龙烈焰，每 5 秒炼成 1 锭。每份烈焰提供 16 热量，铁锭消耗 1，黏土消耗 8，空手取货。\n\n魔钢全套护甲值 22、韧性 12。四件齐穿时气上限提高 20%，失效时暂停。工具和盔甲均用魔钢修理。',
'Magic steel\nBuild the Magic Kiln from the kiln chapter. Use iron ingots and Azure Flame. Each ingot takes 5 s. One flame supplies 16 heat, iron costs 1 and clay 8. Empty hand extracts.\n\n22 armor, 12 toughness. Wear all four pieces for 20% extra max Qi while armor is active. Repair tools and armor with magic steel.'),
('liquefy','施法液化\n用霜髓晶制造装置。6 格内对准装置释放耗气法术，推荐光波，气转成液体，消耗 1 气产 5 mB。共生死不参与。容量不足不会扣气。\n\n装置缓存 2 桶，自动向下输出。储罐装 10 桶同种液体。用桶或流体管道存取，铁镐采下可保留液体。比较器读取液位。',
'Condensing Qi\nAim at the condenser within 6 blocks and cast a paid spell such as Light Wave. Each Qi spent becomes 5 mB instead of casting outward. Bond is excluded. No charge if full.\n\nBuffers two buckets and outputs below. Tanks hold ten buckets of one fluid. Use buckets or pipes. Mine with an iron pick to retain contents. Supports comparators.'),
('jetpack','喷“气”背包\n用星纹石片、导气线圈和烈焰棒制作。手持背包右击装置或储罐加注，装备在 Curios 背部栏后也能空手补充。上限 1000 mB。\n\n按住推进键（默认 V）朝视线方向上升。每秒消耗 20 气和 100 mB 液化气，缺一停机。连续推进 2 秒后冷却 1.5 秒，注意留出落地余量。',
'Qi jetpack\nUse the pack on a tank or condenser to refill up to 1000 mB. Wear it in the Curios back slot and refill with an empty hand.\n\nHold thrust (V by default) to climb facing forward. Uses 20 Qi and 100 mB per second. Either running out cuts thrust. Two seconds of thrust require 1.5 s cooling. Leave room to land.'),
('binding','缚物铁索\n学会铁索后，用破盾骨和导气线圈做工具。右击拉回准星前 32 格内的单个实体，包括掉落物。障碍物会挡住铁索。\n\n潜行右击前车，再选 12 格内的后车，船和矿车可混连。由前车牵引，超过 24 格断开。连续选同一辆车两次解开，潜行对空使用取消选择。',
'Binding Chain\nLearn Iron Chain and craft the tool with a Shieldbreaker Bone and coils. Use to pull a single visible entity, including dropped items, within 32 blocks.\n\nSneak-use the lead boat or minecart, then a trailer within 12 blocks. The front pulls the rear. Breaks beyond 24 blocks. Select the same vehicle twice to detach or use on air to cancel.'),
('guilds','村庄新职业\n撰写台吸引古物商人。可买刷子、陶片、四种遗迹纹饰模板和嗅探兽蛋。多余魔法陶片可换绿宝石，陶碗和铁索仍需自行探索。\n\n魔法熔炉炉口吸引魔法师。交易气晶、法术残卷、霜髓晶等。生命上限 40，会消耗气施放光波与冰术保护村庄。',
'Village trades\nAntiquarians claim writing tables. Buy brushes, sherds, four trail trims and sniffer eggs. Trade spare magic pottery sherds for emeralds. Bowl and chain progression still requires exploration.\n\nMages claim kiln controllers, trade rare spell materials and defend villages with light and frost powered by Qi. Their maximum health is 40.')]:
    strings['codex.sevenstars.topic.'+key]=(cn,en)
for i,lang in enumerate(['zh_cn','en_us']):
    p=assets/'lang'/(lang+'.json')
    s=p.read_text('utf8')
    old=json.loads(s)
    k='codex.sevenstars.topic.dragon_three'
    new=old[k].split('\n\n')[0]+'\n\n'+['首胜获得失传星术凭证、9 枚青龙鳞片和升级模板。为陶碗留 2 枚鳞片，另留 1 枚制燃料。','First win grants a Lost Star Magic Token, 9 scales and a template. Save 2 scales for the bowl and 1 for fuel.'][i]
    changes={k:new}
    ice='codex.sevenstars.effect.ice_dipper_shot'
    note=['冰锥能扑灭路径上的普通火和灵魂火。',' The ice spike extinguishes fire and soul fire along its path.'][i]
    changes[ice]=old[ice] if old[ice].endswith(note) else old[ice]+note
    changes.update({k:v[i] for k,v in strings.items()})
    lines=[]
    for line in s.splitlines():
        k=line.strip().split('":',1)[0].lstrip('"')
        if k in changes:
            line='  '+json.dumps(k)+': '+json.dumps(changes.pop(k),ensure_ascii=False)+(',' if line.endswith(',') else '')
        lines.append(line)
    lines[1:1]=['  '+json.dumps(k)+': '+json.dumps(v,ensure_ascii=False)+',' for k,v in changes.items()]
    output='\n'.join(lines)+'\n'
    json.loads(output)
    p.write_text(output,'utf8')
