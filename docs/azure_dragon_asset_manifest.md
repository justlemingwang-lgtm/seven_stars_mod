# 青龙 Boss 最终美术资源清单

青龙实体已有独立模型、贴图、动作和技能光效。下方的方块、物品、界面、粒子和音频清单另行跟踪。

## Blockbench 模型源文件

- `src/main/resources/assets/sevenstars/models/entity/azure_dragon.bbmodel`

青龙采用鹿角、长须、四爪和分节长尾。肩侧的刃鳍沿用翼部骨骼名。两把大剑分别绑定到左右前爪，在追斩期间显现。主要骨骼如下。

- `root`
- `head`
- `neck`
- `body`
- `left_wing`
- `right_wing`
- `wing_blades`
- `left_sword`
- `right_sword`
- `tail_1`
- `tail_2`
- `tail_3`
- `front_left_leg`
- `front_right_leg`
- `back_left_leg`
- `back_right_leg`

Blockbench 文件内含以下动作。

- `idle`
- `movement`
- `physical_breath`
- `stomp`
- `turning_tail`
- `phase_two_transition`
- `azure_breath`
- `divine_tail`
- `bull_slash_windup`
- `bull_slash_chase`
- `bull_slash_left`
- `bull_slash_right`
- `phase_three_transition`
- `charge`
- `aerial_slam`
- `bite`
- `defeated`

游戏内由 `AzureDragonLayer` 创建模型，`AzureDragonPose` 按技能时钟计算姿势，`AzureDragonAnimations` 绑定模型骨骼。服务端的分部碰撞箱与客户端共享姿势计算。喷火会实时瞄准，Blockbench 中的示范动作使用固定俯角。模型无需 GeckoLib。

### 重新生成

在项目根目录执行以下命令。需要 Python 3、Pillow 和 JDK 17 或更高版本。几何与 UV 的源数据位于 `tools/azure_dragon.py`。重新生成会覆盖导出的 Java 模型、五张贴图及 Blockbench 文件，请先另存手工修改。直接编辑 Blockbench 文件不会自动更新游戏。

```powershell
python -B tools/azure_dragon.py
python -B tools/azure_ritual.py
.\gradlew.bat compileJava
python -B tools/export_azure_dragon.py
.\gradlew.bat build
```

导出工具通过 `tools/SampleAzureDragon.java` 逐刻采样，检查喷火起点、摆尾时序、扫过的角度及双剑显隐，再精简关键帧。可编辑的模型文件不打进模组 JAR。

## 实体贴图

- `src/main/resources/assets/sevenstars/textures/entity/azure_dragon.png`
- `src/main/resources/assets/sevenstars/textures/entity/azure_dragon_emissive.png`
- `src/main/resources/assets/sevenstars/textures/entity/azure_dragon_ribbon.png`

基础贴图和发光层均为 256×256。发光层覆盖眼睛、星痕、唇线、刃鳍和剑锋。吐息火流使用 64×16 的循环纹理，由 `AzureDragonEffects` 绘制。

## 三阶段升空演出

二阶段转三阶段持续 160 刻。青龙无敌升空，脚下凝聚法阵，光束升起后触发震屏和天色渐暗，随后过渡到岩浆色。时序由 `AzureDragonAscension` 统一控制，法阵使用 `azure_dragon_seal.png` 和 `azure_dragon_stars.png`。

## 攻击动作

青龙不再发送出招提示文字或绘制地面预警。摆尾时停步转身，瞄准出招时玩家所在的方向，随后蓄力横扫。普通摆尾半径 9 格，神龙摆尾半径 11 格。服务端根据起手距离，预留 14 刻反应时间和从静止开始在普通平地向外疾跑的时间。不同方向的命中时刻跟随尾巴扫过的角度，每位玩家每次摆尾最多受击一次。Blockbench 示范使用 4 格起手距离，游戏内转向由实体控制。

猛牛青龙斩前 40 刻停步凝剑，之后追击并交替挥出 8 刀。每刀间隔 5 刻，攻击范围为正前方左右各 62 度、半径 6.5 格。

## 本地客户端测试

Curios 是双端必需依赖。开发环境启用 Mixin refmap 重映射，使用 ForgeGradle 生成的 `build/createSrgToMcp/output.srg`。

开发客户端使用本机的 Forge 版 IMBlocker 5.4.6.1。原始文件位于 `run/dev-libs/imblocker-5.4.6.1.jar`，配置位于 `run/config/imblocker.json`。运行 `runClient` 时，Gradle 的 `prepareDevIMBlocker` 任务在 `build/dev-libs` 生成开发副本。该副本只移除 `WindowMixin` 中面向整数缩放参数的回调，保留 Minecraft 1.20.1 使用的双精度回调，避免重映射时两个回调匹配同一个方法。无需在 `run/mods` 放第二份。正式模组 JAR 不包含 IMBlocker。

## 方块贴图

- `src/main/resources/assets/sevenstars/textures/block/azure_seal_chain.png`
- `src/main/resources/assets/sevenstars/textures/block/azure_seal_chain_broken.png`
- `src/main/resources/assets/sevenstars/textures/block/azure_soul_container_side.png`
- `src/main/resources/assets/sevenstars/textures/block/azure_soul_container_side_active.png`
- `src/main/resources/assets/sevenstars/textures/block/azure_soul_container_side_summoned.png`
- `src/main/resources/assets/sevenstars/textures/block/azure_soul_container_top.png`
- `src/main/resources/assets/sevenstars/textures/block/azure_soul_container_bottom.png`
- `src/main/resources/assets/sevenstars/textures/block/azure_butcher_spawn_rune.png`

对应方块状态和模型 JSON 已建立：完整/断裂锁链、未启动/召唤中/已召唤容器、屠夫召唤符文。收到贴图后只需把现有模型中的原版占位纹理路径换为以上路径。

## 物品贴图

- `src/main/resources/assets/sevenstars/textures/item/azure_dragon_scale.png`
- `src/main/resources/assets/sevenstars/textures/item/lost_star_magic_token.png`

锁链、灵魂容器和召唤符文的物品形态直接复用对应方块模型，不需要重复绘制物品贴图。

## GUI 与 HUD 贴图

- `src/main/resources/assets/sevenstars/textures/gui/qinglong_illusion_overlay.png`
- `src/main/resources/assets/sevenstars/textures/gui/armor_disabled.png`

`qinglong_illusion_overlay.png` 应为可平铺或全屏拉伸的半透明火焰/岩浆边缘覆盖，不能完全遮挡中心视野。`armor_disabled.png` 建议为 `16x16` 或 `32x32`。

## 击败动画

击败青龙后保留七星阵和封印解开的粒子。攻击和转阶段不生成预警粒子。

## 最终音频文件

- `src/main/resources/assets/sevenstars/sounds/entity/azure_dragon/ambient.ogg`
- `src/main/resources/assets/sevenstars/sounds/entity/azure_dragon/hurt.ogg`
- `src/main/resources/assets/sevenstars/sounds/entity/azure_dragon/roar.ogg`
- `src/main/resources/assets/sevenstars/sounds/entity/azure_dragon/breath.ogg`
- `src/main/resources/assets/sevenstars/sounds/entity/azure_dragon/stomp.ogg`
- `src/main/resources/assets/sevenstars/sounds/entity/azure_dragon/tail.ogg`
- `src/main/resources/assets/sevenstars/sounds/entity/azure_dragon/phase_transition.ogg`
- `src/main/resources/assets/sevenstars/sounds/entity/azure_dragon/defeated.ogg`
- `src/main/resources/assets/sevenstars/sounds/entity/azure_dragon/star_reveal.ogg`
- `src/main/resources/assets/sevenstars/sounds/block/azure_seal_chain_break.ogg`

全部声音事件与中英文字幕已经注册；在正式音频交付前，`sounds.json` 合法引用原版声音事件。
