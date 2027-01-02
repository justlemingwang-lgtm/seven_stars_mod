<div align="center">

# 七星 · Seven Stars Magic

*一本写到半途的魔法师手记*

**Minecraft 1.20.1**　·　**Forge**　·　**Java 17**　·　[翻阅七星秘典](docs/seven_stars_codex.md)

</div>

![青龙从天空竞技场升起，脚下的星阵放出一道贯穿云层的青光](docs/gallery/azure-ascension.png)

> 给下一位拿到残卷的人
>
> 翻到青龙那一页时，请把书迎着光举起来。纸上有几个小孔，旁边还沾着一点烧焦的墨。<br>
> 我花了很久才认出，那是从云上俯瞰三角石镇时，镇里还亮着的几盏灯。

## 第一笔

村里的图书管理员把七星残卷卖给我的时候，顺手送了我一小瓶墨水。那晚我把撰写台搬到窗边，借着气晶的微光，写下了第一道法术。

**光波**只飞得出五格。从窗口到院子里的老橡树，刚好五格。

后来我在废弃犬舍捡到一页爪痕交错的旧纸，在冻土下找到一座观星台。每多带回一页纸，出门前就得在撰写台边多坐一会儿。那点气，够我放出六把飞剑，也够我在最要紧的时候踏着天马跃过一道深沟。

直到有一天，青龙之眼从我手里飞了出去。它越过山顶，还在往上飞。

## 五格之外

<p align="center">
  <img src="docs/gallery/holy-cathedral.png" width="49%" alt="圣光殿堂的金色穹顶下，法厄同守在灯前">
  <img src="docs/gallery/red-dragon.png" width="49%" alt="赤龙焚岳在黑石铺成的龙巢中展开双翼">
</p>

下界的船夫认得两种火光。金色的那一种从岩缝里透出来，沿着它走，能看见圣光殿堂的双塔。另一种映红了整片熔海，船夫每次都在离岸很远的地方收桨。

我先去了教堂。等长廊里的脚步声终于停下，我在中庭看见了一盏灯。

从我站的地方到灯芯，刚好五格。

## 雨落向天空

![失序之域的碎月悬在倾斜的林海上方，裂纹延伸至夜空深处](docs/disorder_sky.png)

穿过那道用龙鳞点燃的门，我在一座斜向星空的岛上醒来。雨珠从脚边一颗颗升起，把衣摆打湿了，帽檐还是干的。

我趴在井口往下看，听见一声开门的轻响。有人提着灯走过村道。他的靴底贴着我脚下的土地，我们之间隔着整整一座岛。

<p align="center">
  <img src="docs/disorder_village_ingame.png" width="49%" alt="屋顶朝向虚空的倒挂村庄">
  <img src="docs/disorder_forest.png" width="49%" alt="绯红菌和诡异菌之间常年燃烧的魔火">
</p>

那位村民用一张卷轴残页换走了我的绿宝石。临走前，他指着远处烧了许多年的森林，叫我留心树冠上偶尔多出来的那一层楼。

## 停锤之后

<p align="center">
  <img src="docs/gallery/rail-port.png" width="49%" alt="破碎群岛之间，断成两截的铁轨通往一台龙门吊">
  <img src="docs/gallery/survivor.png" width="49%" alt="勘察所坍塌的横梁下，一盏矿灯还亮着">
</p>

断轨货港的吊机还能用。我把一张纸铺在砧上，爬上检修台，拉下了那根生锈的拉杆。

铁砧落下，几座浮岛一起响了一声。

等回声散尽，黄旗底下又传来两声。很轻，很急。我把手里的纸塞进口袋，翻到了那道平时用来开矿的法术。

## 铠甲里的雷声

<p align="center">
  <img src="docs/disorder_gate_ingame.png" width="49%" alt="逆雨中仍有灯光的封印铸造厂">
  <img src="docs/disorder_storm_ingame.png" width="49%" alt="四件魔甲合拢，紫色雷光击中铸造厂地面">
</p>

我把耳朵贴在铸造厂的大门上，听见四种脚步声。推开门，只有几件旧盔甲散在地上。

写到这里，夹在书里的震纹拓片又抖了一下。

**往后的事，留给你来写。**

---

### 启程

使用 **Minecraft 1.20.1**、**Forge 47.x** 和 **Java 17**。把七星和 **Curios API** 的 Forge 版放入 `mods` 文件夹。Curios 选用 **5.14.1** 或更高的 5.x 版本，可选装 **JEI 15** 查阅配方。

第一次进入世界时，翻开背包里的 **七星秘典**。想沿着自己的足迹往前走，就从卷一《初窥星术》读起。捡到陌生物件时，书末的万象图鉴可以按名字查找。

[七星秘典](docs/seven_stars_codex.md)　·　[失序之域见闻](docs/disorder_field_notes.md)　·　[断轨货港手记](docs/disorder_quake.md)

<details>
<summary>从源码构建</summary>

用 JDK 17 在仓库根目录运行 Gradle Wrapper。成品位于 `build/libs/`。

| 环境 | 构建模组 | 启动开发客户端 |
| --- | --- | --- |
| Windows PowerShell | `.\gradlew.bat build` | `.\gradlew.bat runClient` |
| Linux / macOS | `./gradlew build` | `./gradlew runClient` |

[Forge 开发环境说明](docs/forge_setup.txt)

</details>
