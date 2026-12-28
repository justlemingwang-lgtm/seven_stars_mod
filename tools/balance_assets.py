"""Resources for the Nether trade road. Run with python -B tools/balance_assets.py."""
from pathlib import Path
from PIL import Image,ImageDraw
import json,random,zipfile,io
R=Path(__file__).resolve().parents[1]/"src/main/resources"
D=R/"data/sevenstars"
A=R/"assets/sevenstars"
M="sevenstars:"
def save(path,obj):
    path=Path(str(path)+".json")
    path.parent.mkdir(exist_ok=True,parents=True)
    path.write_text(json.dumps(obj,ensure_ascii=False,indent=2)+"\n","utf8")
def tag(path,*keys):
    file=R/"data"/(path+".json")
    data=json.loads(file.read_text("utf8")) if file.exists() else dict(replace=False,values=[])
    for key in keys:
        if M+key not in data["values"]:data["values"].append(M+key)
    save(file.with_suffix(""),data)
def ing(k):return dict(item=M+k[1:] if k.startswith("+") else "minecraft:"+k)
def loose(k,items,n=1,result=None):
    save(D/"recipes"/k,dict(type="minecraft:crafting_shapeless",ingredients=[ing(i) for i in items.split()],result=dict(item=M+(result or k),count=n)))
def grid(k,rows,keys,res,n=1):
    save(D/"recipes"/k,dict(type="minecraft:crafting_shaped",pattern=rows,key={k:ing(i) for k,i in keys.items()},result=dict(item=M+res,count=n)))
loose("water_copper","copper_ingot copper_ingot quartz +qi_crystal_shard",2)
loose("copy_level_core","+level_core +magic_steel +magic_steel glass glass +qi_coil",2,"level_core")
loose("recover_level_core","+level_guard +magic_steel +magic_steel glass glass +qi_coil",1,"level_core")
grid("level_guard",["QCQ","GLG","QCQ"],dict(Q="+qi_crystal_shard",C="+water_copper",G="glass",L="+level_core"),"level_guard")
loose("cloud_shuttle","feather feather string string +qi_coil +magic_steel quartz quartz")
loose("moving_stamp","+magic_steel +magic_steel +magic_steel piston piston +qi_crystal_block ender_pearl gilded_blackstone")
loose("pixiu","ender_chest hopper gold_ingot gold_ingot gold_ingot +qi_coil +qi_coil +water_copper")
loose("river_gourd","sponge bucket bucket +magic_steel +magic_steel +qi_coil glass_bottle")
loose("diverter","copper_ingot copper_ingot copper_ingot +qi_coil lever comparator")
for plan,add,base,mat,res in [("winch_plan","chain","crossbow","+qi_coil","winch_crossbow"),("ferry_plan","warped_fungus","golden_boots","+magic_steel","ferry_boots")]:
    loose(plan,"paper redstone redstone quartz quartz "+add)
    save(D/"recipes"/res,dict(type="minecraft:smithing_transform",template=ing("+"+plan),base=ing(base),addition=ing(mat),result=ing("+"+res)))
trim="balance_armor_trim_smithing_template"
grid("copy_balance_trim",["DTD","DBD","DDD"],dict(T="+"+trim,D="diamond",B="polished_blackstone"),trim,2)
save(D/"trim_pattern/balance",dict(asset_id=M+"balance",template_item=M+trim,description=dict(translate="trim_pattern.sevenstars.balance")))
save(D.parent/"minecraft/recipes/sevenstars_balance_trim",dict(type="minecraft:smithing_trim",template=ing("+"+trim),base=dict(tag="minecraft:trimmable_armor"),addition=dict(tag="minecraft:trim_materials")))
tag("minecraft/tags/items/trim_templates",trim)
tag("minecraft/tags/items/trimmable_armor","ferry_boots")
tag("minecraft/tags/items/piglin_loved","ferry_boots","balance_seal")
tag("curios/tags/items/sevenstars_defense","level_guard")
blocks="stranded_buoy inlaid_weight balance_sentry diverter mooring copper_winch woven_cloud".split()
tag("minecraft/tags/blocks/mineable/pickaxe",*blocks)
tag("minecraft/tags/blocks/guarded_by_piglins","inlaid_weight")
items=("balance_scroll level_guard level_core water_copper balance_seal "+trim+" winch_plan ferry_plan cloud_shuttle moving_stamp pixiu river_gourd winch_crossbow ferry_boots arbiter_spawn_egg").split()
for k in blocks:
    save(A/"blockstates"/k,dict(variants={f"facing={d}":dict(model=M+"block/"+k,y=i*90) for i,d in enumerate(["north","east","south","west"])}))
    save(A/"models/block"/k,dict(parent="minecraft:block/orientable",textures=dict(front=M+"block/"+k,side=M+"block/"+k+"_side",top=M+"block/"+k+"_top")))
    save(A/"models/item"/k,dict(parent=M+"block/"+k))
    pools=[] if k=="woven_cloud" else [dict(rolls=1,entries=[dict(type="minecraft:item",name=M+{"inlaid_weight":"balance_seal","balance_sentry":"qi_coil"}.get(k,k))])]
    save(D/"loot_tables/blocks"/k,dict(type="minecraft:block",pools=pools))
for k in items:
    model=dict(parent="minecraft:item/generated",textures=dict(layer0=M+"item/"+k))
    if k=="arbiter_spawn_egg":model=dict(parent="minecraft:item/template_spawn_egg")
    if k=="ferry_boots":model["textures"]=dict(layer0="minecraft:item/golden_boots",layer1=M+"item/"+k)
    if k=="winch_crossbow":
        model=dict(parent="minecraft:item/crossbow",textures=dict(layer0="minecraft:item/crossbow_standby",layer1=M+"item/"+k),
            overrides=[dict(predicate={"pulling":1,**({"pull":v} if v else {})},model="minecraft:item/crossbow_pulling_"+str(i)) for i,v in enumerate([0,.58,1])]+[
                dict(predicate=dict(charged=1),model="minecraft:item/crossbow_arrow"),dict(predicate=dict(charged=1,firework=1),model="minecraft:item/crossbow_firework")])
    save(A/"models/item"/k,model)

# Palette indices are read solely to match the running game's trim recolouring contract.
jar=Path.home()/".gradle/caches/forge_gradle/minecraft_repo/versions/1.20.1/client.jar"
with zipfile.ZipFile(jar) as z:
    palette=Image.open(io.BytesIO(z.read("assets/minecraft/textures/trims/color_palettes/trim_palette.png"))).convert("RGBA")
    perms=json.loads(z.read("assets/minecraft/atlases/armor_trims.json"))["sources"][0]["permutations"]
save(A.parent/"minecraft/atlases/armor_trims",dict(sources=[dict(type="minecraft:paletted_permutations",textures=[M+"trims/models/armor/balance",M+"trims/models/armor/balance_leggings"],palette_key="minecraft:trims/color_palettes/trim_palette",permutations=perms)]))
def image(im,k):
    file=A/"textures"/(k+".png");file.parent.mkdir(exist_ok=True,parents=True);im.save(file)
for legs in (False,True):
    im=Image.new("RGBA",(64,32));d=ImageDraw.Draw(im)
    def stripe(x,y,w,i):d.line((x,y,x+w-1,y),palette.getpixel((i,0)))
    if not legs:
        for x in (8,16,24,0):stripe(x,10,8,2);stripe(x+3,11,2,5)
        for x in (20,32,44):
            width=4 if x==44 else 8
            for y in (21,23):
                stripe(x,y,width//2-1,1);stripe(x+width//2+1,y,width//2-1,3)
            stripe(x+width//2-1,22,2,5)
            if width==8:
                for i in range(4):stripe(x+3,24+i,2,2+i)
        stripe(4,29,4,1)
    else:
        stripe(16,20,24,3)
        for i in (4,8,12):
            for y in (21,23,25):stripe(i,y,3 if y==21 else 2,1+(y-21))
    image(im,"trims/models/armor/balance"+("_leggings" if legs else ""))


pal=["#173448","#215465","#338489","#55bfa9","#a1f0cd","#e1fff8","#73492d","#ad642f","#db923c","#ffca52","#fff197","#835040","#bc7750","#eea362","#fcda9e","#72dce6"]
def rect(x,y,u,v,i):d.rectangle((x,y,u,v),pal[i])
def bar(x,y,u,v,i):d.line((x,y,u,v),pal[i])
def dot(x,y,i):d.point((x,y),pal[i])
def gem(x,y,c):
    rect(x-1,y-2,x+1,y+2,c);rect(x-2,y-1,x+2,y+1,c)
    rect(x-1,y-1,x+1,y+1,c+1);dot(x,y-1,c+2);dot(x+1,y,c+2)
def scale(y):
    rect(7,y-2,8,y+6,8);bar(2,y,13,y,9);rect(7,y-1,8,y,10)
    for x in (3,12):
        bar(x,y+1,x-2,y+4,8);bar(x,y+1,x+2,y+4,7);rect(x-2,y+4,x+2,y+4,10);bar(x-1,y+5,x+1,y+5,8)
for k in items[:-1]:
    im=Image.new("RGBA",(16,16));d=ImageDraw.Draw(im)
    if k in ("level_core","level_guard",trim,"balance_seal"):
        for i,r in enumerate([7,6,5]):
            d.ellipse((7-r,7-r,8+r,8+r),fill=pal[([7,9,1] if k!="level_guard" else [1,3,0])[i]])
        if k.startswith("balance"):
            scale(5);rect(5,12,10,12,10)
        else:
            for x in (2,12):rect(x,5,x+1,10,8);bar(x,5,x,9,10)
            for x in range(4,12):
                y=8+(x//2)%2
                bar(x,y,x,11,2);dot(x,y,4)
            if k=="level_core":gem(8,7,3)
            else:bar(5,6,10,6,15);bar(7,3,7,5,9)
    if k in ("balance_scroll","winch_plan","ferry_plan"):
        rect(2,2,13,13,11);rect(3,3,12,12,14)
        for y in (1,12):
            rect(1,y,14,y+2,7);bar(2,y,13,y,9);rect(4,y,11,y+1,2);bar(5,y,11,y,4)
        if k=="balance_scroll":
            rect(3,4,12,11,1);scale(5)
        elif k=="winch_plan":
            bar(9,4,9,9,1);bar(5,8,5,10,2);bar(6,11,8,11,1);dot(7,5,2)
        else:
            rect(5,5,9,10,2);rect(8,8,11,10,2);bar(5,7,8,7,9);bar(5,10,11,10,1)
    if k=="water_copper":
        for x in range(1,15):
            y=6-x//4;bar(x,y,x,y+6,11);bar(x,y,x,y+4,12);dot(x,y,14);dot(x,y+3+x%4//2,3)
        dot(4,7,5);dot(12,5,4)
    if k=="moving_stamp":
        rect(2,9,13,14,1);rect(1,10,14,12,8);bar(2,10,13,10,10);rect(3,7,12,9,2);bar(3,7,12,7,4)
        rect(6,2,9,7,7);gem(8,4,8);gem(8,10,2)
    if k=="pixiu":
        for x in (2,11):
            rect(x,1,x+2,7,7);bar(x,2,x,6,10)
        rect(2,5,13,12,7);rect(3,4,12,13,8);rect(4,5,11,13,9);rect(5,10,10,14,0)
        for x in (4,10):
            rect(x,7,x+1,8,1);dot(x,7,4);bar(x,10,x,12,10)
        rect(6,9,9,10,6);gem(8,4,2);bar(6,14,9,14,8)
    if k=="river_gourd":
        rect(6,0,9,3,8)
        for x,y,r in [(7,5,3),(7,10,5)]:
            for j,c in enumerate([6,8,9]):d.ellipse((x-r+j,y-r+j,x+r+1-j,y+r-j),fill=pal[c])
        rect(4,7,11,8,1);bar(5,7,11,7,4);bar(11,8,14,12,2);rect(13,12,14,14,3)
        gem(7,11,2);dot(6,4,10)
    if k=="cloud_shuttle":
        for i in range(1,15):
            r=min(3,i-1,14-i)
            bar(i,15-i-r,i,15-i+r,2)
            dot(i,15-i-r,4);dot(i,15-i+r,8)
        bar(4,11,11,4,10);gem(8,7,8);dot(8,7,5)
        for x,y in [(3,6),(1,8),(8,12),(9,10)]:bar(x,y,x+2,y,15)
    if k=="ferry_boots":
        for x in (2,10):bar(x,9,x+3,9,2);bar(x+1,8,x+2,8,4);dot(x+1,10,10)
    if k=="winch_crossbow":
        bar(8,6,10,8,1);bar(8,5,11,8,9);bar(12,3,12,6,3);dot(11,6,4)
    image(im,"item/"+k)
for k in blocks:
    for ext in ("","_side","_top"):
        im=Image.new("RGBA",(16,16));d=ImageDraw.Draw(im)
        base=11 if k in ("mooring","stranded_buoy","copper_winch","diverter") else 6 if k=="inlaid_weight" else 0
        rand=random.Random(k+ext)
        for x in range(16):
            for y in range(16):
                c=base+(0 if x==15 or y==15 else 3 if y==0 or x==0 else rand.choice([1,1,1,2]))
                dot(x,y,c)
        if k=="woven_cloud":
            rect(0,0,15,15,5)
            for i in range(9):
                x,y=rand.randrange(16),rand.randrange(16)
                bar(x,y,x+rand.randrange(3,9),y,4 if i%2 else 15)
            for x in (1,14):bar(x,0,x,15,9)
        elif ext and k!="inlaid_weight":
            for i in (3,12):bar(i,1,i,14,base);bar(1,i,14,i,base+3)
            if k=="diverter" and ext=="_top":d.polygon([(7,2),(12,7),(9,7),(9,13),(6,13),(6,7),(3,7)],pal[1])
        else:
            rect(1,2,14,13,base);rect(2,3,13,12,1)
            if k=="inlaid_weight":scale(5)
            elif k=="mooring":
                bar(7,4,7,11,10);bar(5,6,9,6,9);bar(4,9,6,11,9);bar(8,11,11,8,9)
            elif k=="stranded_buoy":
                rect(3,5,12,10,3);rect(4,6,11,9,15);bar(4,6,10,6,5);bar(7,4,7,7,9)
            elif k=="copper_winch":
                d.ellipse((3,3,12,12),outline=pal[9],width=2);bar(4,4,11,11,8);bar(4,11,11,4,10);gem(7,8,2)
            else:
                rect(4,5,11,10,0);gem(7,7,3 if k=="balance_sentry" else 8)
                for i in (3,11):bar(i,4,i,11,9)
        image(im,"block/"+k+ext)
im=Image.new("RGBA",(64,64));d=ImageDraw.Draw(im)
for x,y,w,h in [(0,0,32,16),(16,16,24,16),(0,16,16,16),(40,16,16,16),(16,48,16,16),(32,48,16,16)]:
    rect(x,y,x+w-1,y+h-1,1)
    for i in range(0,w,4):
        rect(x+i,y+5,x+i+2,y+12,2)
        bar(x+i,y+5,x+i+2,y+5,3)
    for j,c in [(6,8),(7,9),(12,0),(13,8),(14,6),(15,0)]:bar(x,y+j,x+w-1,y+j,c)
rect(8,8,15,15,0);bar(8,8,15,8,9);rect(11,9,12,14,8)
for x in (9,13):bar(x,11,x+1,11,5);bar(x,12,x+1,12,3)
for x in (20,32):
    for j in range(4):bar(x+j,23+j,x+7-j,23+j,8+j%2)
    gem(x+3,26,3)
for x in (40,52):rect(x,9,x+3,11,8);rect(x,10,x+3,10,10)
image(im,"entity/arbiter")


def lang(en):
    l={}
    def put(k,zh,eng):l[k]=eng if en else zh
    for group,keys,names in [
        ("item",items,"天平卷轴 水平 水平芯 水纹铜片 衡印 衡纹盔甲纹饰锻造模板 绞盘改装图 引渡改装图 织云梭 移山印 归仓貔貅 翻江葫芦 绞盘弩 引渡金靴 悬衡执令使刷怪蛋"),
        ("block",blocks,"搁浅的铜浮筒 镶金秤砣 验货弩 双向分流阀 靠岸桩 铜绞盘 织云")]:
        for k,name in zip(keys,names.split()):
            put(group+".sevenstars."+k,name,k.replace("_"," ").title())
    put("entity.sevenstars.arbiter","悬衡执令使","Keeper of the Scales")
    put("trim_pattern.sevenstars.balance","衡纹盔甲纹饰","Balance Armor Trim")
    put("series.sevenstars.balance","天平","Balance")
    put("hud.sevenstars.guard_mode","·格挡"," · Guard")
    put("hud.sevenstars.reserve_mode","·守气"," · Reserve")
    put("message.sevenstars.level_guard","水平 · 格挡　免疫普通削气，可主动格挡","Level · Guard — blocks normal Qi drain and enables parries")
    put("message.sevenstars.level_reserve","水平 · 守气　免疫封禁，气盾优先抵扣削气","Level · Reserve — seal immunity. Incoming drain spends reserve first.")
    put("message.sevenstars.level_locked","封禁期间无法切换水平形态。","Cannot switch Level modes during a seal.")
    put("message.sevenstars.level_passive","守气形态无法主动格挡。","Switch to Guard mode to parry.")
    put("hud.sevenstars.level","预备气 %s  格挡 %s/2","Reserve %s  Guards %s/2")
    put("hud.sevenstars.balance","  天平蓄势","  Strike ready")
    put("hud.sevenstars.fist","  %s 组合拳","  %s Twin Fist")
    put("codex.sevenstars.stage5","悬衡古道","Nether Trade Road")
    for k,n,e in [("road","下界古道与运金船","The Nether trade road"),("arts","天平与水平","Balance and Level"),("tools","远征四宝与分流阀","Expedition tools"),("smith","原版改装与衡纹","Gear upgrades")]:
        put("codex.sevenstars.chapter.stage5."+k+".title",n,e)
    for k,zh,eng in [
        ("balance","天平","Balance"),("level_guard","水平","Level"),("balance_fist","天平水平拳","Twin Fist")]:
        put("skill.sevenstars."+k,zh,eng)
    for k,zh,eng in [
        ("balance","强化接下来 5 秒内的下一次近战攻击。命中支付 20 气，伤害 ×1.25、削气 20。对方气更多时削气 26。己方气更多时额外花至多 10 气，每多花 1 气再提高 5% 伤害。命中先封格挡形态的水平再削气。空挥也结束强化。","Prime your next melee attack for 5s. Pay 20 on hit for 1.25× damage and 20 drain. Against higher Qi drain 26. With more Qi spend up to 10 extra for a further 5% damage per point. Seals Guard mode before drain. Missing ends the effect."),
        ("level_guard","格挡形态免疫常规削气。按防具键正面格挡 0.8 秒，成功两次后再按，强化格挡 1 秒，预备气补至 60，获得 8 点伤害吸收 8 秒，冷却 6 秒。被封禁 15 秒时清盾。 按 X 切换水平。切换招式或组合拳优先时用潜行＋X。守气形态保留气盾，免疫封禁，无法主动格挡。所有外来削气先扣预备气，耗尽后扣本气。预备气不能用于施法，卸下水平会清盾。","Guard blocks regular Qi drain. Parry for 0.8s. After two blocks, use again for 1s, 60 reserve and 8 absorption for 8s. Cooldown 6s. A 15s seal clears reserve. Press X to switch. Sneak + X when switching attacks takes priority. Reserve mode prevents seals but disables parries and drain immunity. Incoming drain spends reserve before Qi. Reserve cannot pay for spells. Unequipping clears it."),
        ("balance_fist","有预备气时取得天平强化，切换到大招自动出拳。消耗 30 气，向前 6 格造成 20 伤害、削气 40。有效防具只挡一半削气，穿透部分先扣预备气，再封格挡形态的水平 15 秒并清盾。守气形态承受完整削气，免疫封禁。与天平共享冷却。","Prime Balance with reserve, then switch to Ultimate to punch automatically. Pay 30 Qi. Deal 20 damage and drain 40 in a 6-block cone. Active defenses stop half. Deduct reserve before sealing Guard for 15s and clearing it. Reserve mode takes full drain and resists seals. Shares cooldown with Balance.")]:
        put("skill.sevenstars."+k+".desc",zh,eng);put("codex.sevenstars.effect."+k,zh,eng)
    for line in """need_chain|先在沉没战船学会铁索。|Learn Iron Chain on the sunken warship first.
fist_requires|有气盾时先发动天平，再切换大招。|Prime Balance while shielded before switching to Ultimate.
hook_on|绞盘弩 · 钩索模式|Winch mode
hook_off|绞盘弩 · 装填模式|Crossbow mode
no_road|附近没有找到古道。|No site found nearby.
balance_foundry|指南针指向悬衡铸场，约 Y %s|Balance Foundry near Y %s
three_basin_sluice|指南针指向三槽熔闸，约 Y %s|Three Basin Sluice near Y %s
pump|抽排 · %s  %s mB|Pump · %s  %s mB
pour|倾倒 · %s  %s mB|Pour · %s  %s mB
bound|已绑定仓库|Linked warehouse
unbound|已切回随身仓库|Portable inventory selected
sample0|%s · 停止自动收发|%s · Off
sample1|%s · 自动归仓|%s · Send
sample2|%s · 自动补货|%s · Restock
cargo|已收纳 %s 件  %s|Stored %s  %s
collision|无法放置，请检查 %s|Blocked at %s
corner|已选第一角，潜行点第二角。|First corner selected. Sneak-use the other corner.
confirm|再次点击确认，对空潜行使用取消。|Repeat to confirm. Sneak-use air to cancel.
blocked|无法搬运，请检查范围、权限和容器。|Check bounds, permissions and unopened loot.
rot|旋转 %s°|Rotation %s°""".splitlines():
        k,z,e=line.split("|");put("message.sevenstars."+k,z,e)
    for row in """nether_route|古道不分先后|下界的新区块里，沿断轨、残链和铜浮筒寻找古道。驿站有遮蔽与补给。学会铁索后，拿普通指南针潜行点激活的下界门框或靠岸桩，再点切换目标。|Find broken rails, chains and ruined jetties in new Nether chunks. With Iron Chain learned, sneak-use a compass on an active portal frame or mooring. Repeat to change destination.
foundry|悬衡铸场|沿烟囱和斜梁找金色秤砣，采下带秤纹的底座得到衡印。撰写台第五阶制卷，衡印可重复使用。拿到卷轴后学过铁索才可学习，写入七星卷轴只占一格。高处矿车可用铁索拉回。|Mine the scale emblem beneath a gold weight. Write a tier five scroll without consuming the seal. Learn Iron Chain first, then inscribe one slot. Use a binding chain to recover the cart.
sluice|三槽熔闸|沿三道熔岩泄口找蓝光铜浮筒。右击取一枚水平芯和两片水纹铜片，也能挖走再潜行点地拆开。水平芯可复制，用成品水平代替芯时会保留防具。|Follow the three lava channels. Use the glowing buoy for one core and two copper plates, or mine it and sneak-use it. Duplicate the core with a spare core or reusable Level.
depot|失衡货栈|断崖边的驳船有横江锁尉、执令使和验货弩。蓝光瞄准后 1.2 秒开火，造成 5 点伤害和 16 穿透削气。躲进掩体或拆弩。船长室有衡纹模板。|Find the suspended barge. Hide from the blue sights or mine the sentries. After 1.2s each deals 5 damage and 16 piercing drain. The captain keeps a trim template.
arbiter|悬衡执令使|执令使会正面格挡并蓄势，绕背避开格挡。连续送上两次攻击会让它取得气盾，双臂展开时避开正面或用天平封禁它。探索不要求击杀。|Flank the Keeper. Two blocked hits enable a shield and a Twin Fist. Dodge the wide stance or seal it with Balance. Killing it is optional.
shuttle|织云梭|瞄准对岸使用，铺三格宽的桥。对空长按续铺，坠落时向下使用生成 5×5 平台。副手放整块建材可自动消耗。潜行回收自己的云，保留生物脚下的云。|Aim across a gap or hold to extend a three-wide bridge. Look down while falling for a 5×5 pad. Use full blocks in the offhand. Sneak to reclaim your clouds.
moving|移山印|点箱子或机器直接搬走。潜行选两个对角，再潜行点方块确认，最大 16³。对空右击旋转，点地预览，再点同处放下。潜行对空取消。先开过战利品箱再搬运。|Move machines and chests. Sneak-select corners and confirm for up to 16³. Use air to rotate, ground to preview and again to place. Sneak-use air to cancel. Open loot first.
moving_more|整船搬家|可以连续装入多组建筑，用铁砧命名印章后再收纳。潜行对空轮换货物。对船、矿车使用可连同非玩家乘客收走。放不下时保留原货物。|Name the stamp before packing. Sneak-use air to cycle stored loads. Use boats or carts to pack their non-player passengers too. Occupied sites keep the cargo stored.
pixiu|归仓貔貅|轻点打开随身双箱。潜行点箱桶跨维度绑定，长按吸取附近掉落物。满仓转入随身仓。主手持貔貅，副手放样品，潜行对空依次切换自动归仓、补货和关闭。空副手解除绑定。|Tap for storage. Sneak-use a chest or barrel to bind across dimensions. Hold to collect drops. Sneak-use air with an offhand sample for deposit, restock or off. Empty offhand unlinks.
gourd|翻江葫芦|长按抽取准星附近的连通液体。潜行使用切换到倾倒，再切回抽排时轮换液种。点储罐按当前模式转移。每个源方块对应 1000 mB，各液体独立储存。|Hold to pump connected liquids. Sneak-use to pour and again to cycle fluid. Use tanks to transfer in either direction. Each source is 1000 mB. Fluids stay separate.
valve|双向分流阀|放在储罐下，每半秒从上方抽取最多 250 mB。无红石时送往箭头前方，通电反向，接收端满时停止。|Place under a tank. Every half second send up to 250 mB forward, or backward when powered. Stops if full.
hook|绞盘弩|空弩潜行使用切换钩索。瞄准 24 格内可见的木按钮或铜绞盘使用，消耗一点耐久。已装填时照常发射。|Sneak-use the unloaded crossbow to toggle hook mode. Trigger a visible wooden button or copper winch within 24 blocks for one durability.
ferry|引渡金靴|猪灵仍认可金靴。骑炽足兽能看到附近靠岸桩，潜行下兽时向前短跳，冷却 5 秒。仍会被熔岩灼伤。|Gold boots pacify piglins. Ride a strider to spot moorings. Sneak to leap ashore with a 5s cooldown. Lava still burns.
trim|衡纹|在锻造台依次放衡纹模板、可纹饰盔甲和纹饰材料。船长室模板可用七颗钻石和磨制黑石复制。|Smith the Balance template, trimmable armor and a trim material. Copy the template with seven diamonds and polished blackstone.""".splitlines():
        k,title,z,e=row.split("|")
        put("codex.sevenstars.topic."+k,title+"\n"+z,k.replace("_"," ").title()+"\n"+e)
    for k,site in zip(("nether_route","foundry","sluice","depot"),("chain_waystation","balance_foundry","three_basin_sluice","tilted_depot")):
        l["codex.sevenstars.topic."+k]+=("\n\nWith commands in the Nether" if en else "\n\n有指令权限时，在下界执行")+"\n/locate structure sevenstars:"+site
    put("hud.sevenstars.estimate","天平 %s  耗气 %s  削气 %s","Balance %s  Cost %s  Drain %s")
    path=A/"lang"/("en_us.json" if en else "zh_cn.json")
    lines=path.read_text("utf8").splitlines()
    put("message.sevenstars.no_defense","请先在防具栏装备羊角、三角、陶碗或水平。","Equip a horn, triangle, bowl or Level first.")
    old=json.loads(path.read_text("utf8"))
    put("codex.sevenstars.topic.collapse",*[old["codex.sevenstars.topic.collapse"].replace("6%","4%").replace("2～4","6～10").replace("2–4","6–10")]*2)
    left=[x for x in lines[1:-1] if x.strip() and x.split('"')[1] not in l]
    path.write_text("{\n"+"\n".join(left).rstrip(",")+",\n"+json.dumps(l,ensure_ascii=False,indent=2)[2:]+"\n","utf8")
lang(False)
lang(True)

