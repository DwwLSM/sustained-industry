[English](README.md) | [繁體中文（香港）](README.zh-HK.md) | [简体中文](README.zh-CN.md)

# 可持续发展（Sustained Industry · `sustained_industry`）— v0.1.0（预览版）

> **严格只加不改（Strict Additive）的可持续重工业产线与 $O(1)$ CPU 友好型大宗物流扩展模组 —— 面向 Minecraft `1.21.1`（NeoForge），可独立运行，并无缝软依赖联动 Create、Mekanism 与 JEI。**

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-62B47A?style=flat-square)](#依赖要求与安装步骤)
[![Loader](https://img.shields.io/badge/NeoForge-21.1.84+-E07A38?style=flat-square)](#依赖要求与安装步骤)
[![Java](https://img.shields.io/badge/Java-21%2B%20(兼容%20Java%2025)-5382A1?style=flat-square)](#依赖要求与安装步骤)
[![Contract](https://img.shields.io/badge/严格只加不改-零覆盖原版与模组-3FA99C?style=flat-square)](#核心设计理念)

---

## 快速导航

- 📖 **[完整中文玩家游玩手册（`docs/zh-cn/PLAYER_GUIDE.md`）](docs/zh-cn/PLAYER_GUIDE.md)** —— 快速上手路线、3 套最小可抄作业组合、多方块分层蓝图、逐项图鉴与排错 FAQ
- 📋 **[全配方与产率速查表（`docs/zh-cn/RECIPES.md`）](docs/zh-cn/RECIPES.md)** —— 工作台网格配图、五大重工业机器配方卡、概率产率与闭环换算
- 📜 **[更新日志（`CHANGELOG.md`）](CHANGELOG.md)** | ⚖️ **[开源协议（`LICENSE`）](LICENSE)**

---

## 核心设计理念

1. **严格只加不改（Strict Additive Contract）：** 绝不覆盖、修改或删除原版、Create 或 Mekanism 的任何既有配方、战利品表与村民交易。所有新增工艺只注册在 `sustained_industry:` 命名空间下，通过 NeoForge 标准通用标签（`c:raw_materials/*`、`c:dusts/*`、`c:ingots/*`、`c:sulfuric_acid`）及标准 Capability 无缝衔接。
2. **$O(1)$ CPU 友好型大宗物流（拯救服务端 MSPT 与客户端 FPS）：** 超大型工厂卡顿的元凶是上千槽位的线性遍历、高频管道轮询与传送带上的海量掉落物实体。本 Mod 从底层数据结构彻底根治：
   - **栈式保险库＝矿口卸料缓冲井：** 底层为游程压缩 LIFO 栈（`ArrayDeque`），只管狂倒狂抽，严格 $O(1)$ 栈顶读写、零槽位遍历。
   - **堆式保险库＝防堵智能总仓：** 底层为哈希表（`Object2LongOpenHashMap`）＋惰性优先堆；切换 `MAX` 自动优先排走库存最多的废料防堵，切换 `MIN` 自动优先补给最紧缺原料。
   - **2 槽位虚拟接口（2-Slot Virtual `IItemHandler`）：** 对外永远只暴露 **2 个虚拟槽位**，彻底消灭外部管道与机械臂遍历数千槽位的灾难。
   - **64 批量溜槽＝整组休眠管：** 每次原子搬运 64 或 512 件物资；对接本 Mod 容器通过 `stateVersion` 版本号休眠（闲置近 0 ns），对接外部箱子采用 `1→2→4→8→20 ticks` 指数退避。
   - **散装料包托盘＝工业集装箱：** 单格封装 64 或 512 个同类散料，将 Create 传送带、机械臂与列车货车的实体与槽位交互缩减 **64–512 倍**。
3. **零切屏游戏内引导：** 内置独立原版进度分页（物流与重工业两条并行主线）、工业调校扳手 3D 粒子缺料高亮与唯一停机瓶颈自诊断、全物品 Shift 详情提示，以及 JEI 五大配方分类与说明页。

---

## 「我想无限生产 X → 建什么？」按目标反查表

| 你的目标 | 推荐搭建的产线 | 关键说明 |
| --- | --- | --- |
| **无限铜 / 锌 / 锡 / 铅 / 锇 / 铁 / 金** | **水热风化釜** *(配钻井泥浆)* → **深层热液钻井塔**（`3×3×7`）→ **工业泡沫浮选槽**（`3×3×3`） | 装有 Create / Mekanism 时自动产出对应粗锌、粗锡、粗铅、粗锇，直通 Mekanism 5 倍产线。 |
| **无限粗铀** *(附带微量铅/锇粉)* | **工业泡沫浮选槽** *(硅酸盐尾矿砂)* → **逆流酸浸塔**（`3×3×6`） | 独立接收 Mekanism 硫酸化学品输入或内置稀酸滤液；自动回收 65% 滤液循环。 |
| **无限钻石** | 煤炭 / 木炭 / 碳渣 → **高纯压缩石墨块** → **HPHT 高温高压压机**（`3×3×4`） | 4 块压缩石墨块＋`2,000 FE/t` 运行 20 秒 → 1 钻石＋15% 可回炉未结晶碳渣。 |
| **无限黏土 / 红石 / 荧石 / 青金石 / 绿宝石** | **水热风化釜**（`3×3×3`） | 将脱酸石膏废砂 / 安山岩 / 凝灰岩转回黏土（令钻井泥浆彻底闭环零废料），并合成四大非金属矿物。 |
| **大厂降 MSPT / 拯救帧率** | **栈式保险库** ＋ **堆式保险库（`MAX`/`MIN`）** ＋ **64 批量溜槽** ＋ **托盘打包机与散装托盘** ＋ **通用总线接口** | 零槽位遍历、版本号休眠、20-tick 批量结算、64–512 倍集装箱压缩。 |

---

## 全部新增内容总览

> **注册表精确统计（与代码 1:1 一致）：** **13 种可放置方块** · **3 种流体** · **22 项注册物品**（13 个方块物品＋6 个独立物品/工具＋3 种流体桶）。

### 一、 CPU 友好型仓储与物流组件（6 项）

| 图标 | 名称与注册 ID | 定位与大白话类比 | 核心规格与操作 |
| :---: | --- | --- | --- |
| <img src="docs/assets/icons/stack_vault.png" width="32" alt="栈式保险库"/> | **栈式保险库**<br>`stack_vault` | **矿口卸料缓冲井** —— $O(1)$ LIFO 狂倒狂抽 | `1×1×1` 起可用，自动合并至 `3×3×16`（每格 `8,192` 容量、上限 `2,048` 游程段）；拆块优先无损迁移或自动封箱，内置防封包踢服护栏 |
| <img src="docs/assets/icons/heap_vault.png" width="32" alt="堆式保险库"/> | **堆式保险库**<br>`heap_vault` | **防堵智能总仓** —— $O(1)$ 哈希＋优先排料 | `1×1×1` 至 `3×3×16`（每格 `8,192` 容量、`1,024` 种物资）；扳手切换 `OFF`（直取）/ `MAX`（排最多防堵）/ `MIN`（补最缺） |
| <img src="docs/assets/icons/bulk_chute.png" width="32" alt="64 批量溜槽"/> | **64 批量溜槽**<br>`bulk_chute` | **整组休眠管** —— 原子批量搬运、闲置近 0 ns | 六向放置；扳手切换 `64`/`512` 档位；手持物品右键设鬼影过滤（潜行空手清除） |
| <img src="docs/assets/icons/bulk_pallet.png" width="32" alt="散装料包托盘"/> | **散装料包托盘**<br>`bulk_pallet` | **工业集装箱** —— 单格装载 64 或 512 件散料 | 缩减 Create 传送带/火车交互 64–512 倍；严禁套娃（拒收托盘、潜影盒、带库存保险库） |
| <img src="docs/assets/icons/pallet_packer.png" width="32" alt="托盘打包机"/> | **托盘打包/解包机**<br>`pallet_packer` | **无损集装箱压机** —— 打包与解包散装托盘 | `20 FE/t`（无电时支持红石脉冲或右键手动触发）；扳手切换打包/解包，潜行＋扳手切换 `64`/`512` |
| <img src="docs/assets/icons/universal_bus_hatch.png" width="32" alt="通用总线接口"/> | **通用总线接口**<br>`universal_bus_hatch` | **多方块一体化 I/O 口** —— 消灭蜘蛛网管道 | 替换任意非控制器钢壳外壁；集成大宗物品、标准物品、流体、FE 能量与 Mekanism 硫酸；每 20 ticks 批量结算并内置零吞流体回滚 |

### 二、 可持续重工业多方块与结构件（5 座机器＋3 种结构方块）

| 图标 | 名称与注册 ID | 推荐尺寸 | 工业职责与能耗基准 |
| :---: | --- | :---: | --- |
| <img src="docs/assets/icons/deep_crust_drill.png" width="32" alt="深层热液钻井塔"/> | **深层热液钻井塔**<br>`deep_crust_drill` | `3×3×7` | 消耗 `2,000 mB` 钻井泥浆（`400 FE/t`，`5.0s`）泵出 `1,000 mB` 多金属热液矿浆＋`4` 圆石；`Y ≤ 16` 或下界满产（下界额外 `0.8%` 远古残骸） |
| <img src="docs/assets/icons/froth_flotation_cell.png" width="32" alt="工业泡沫浮选槽"/> | **工业泡沫浮选槽**<br>`froth_flotation_cell` | `3×3×3` | 消耗矿浆＋水＋木炭（`250 FE/t`，`4.0s`）分离铜、锌、锡、铅、锇、铁、金粗矿＋`2` 硅酸盐尾矿砂 |
| <img src="docs/assets/icons/acid_leaching_column.png" width="32" alt="逆流酸浸塔"/> | **逆流酸浸塔**<br>`acid_leaching_column` | `3×3×6` | 消耗 `16` 尾矿砂/凝灰岩＋`500 mB` 酸剂（`600 FE/t`，`6.0s`）浸出粗铀＋微量铅锇＋`12` 脱酸石膏废砂＋`325 mB` 稀酸滤液 |
| <img src="docs/assets/icons/hpht_press.png" width="32" alt="HPHT 压机"/> | **HPHT 高温高压压机**<br>`hpht_press` | `3×3×4` | 消耗 `4` 高纯压缩石墨块（`2,000 FE/t`，`20.0s`）结晶出 `1` 钻石＋`15%` 未结晶碳渣 |
| <img src="docs/assets/icons/hydrothermal_autoclave.png" width="32" alt="水热风化釜"/> | **水热风化釜**<br>`hydrothermal_autoclave` | `3×3×3` | 合成黏土、红石粉、荧石粉、青金石、绿宝石、钻井泥浆与稀酸滤液（`150–1,200 FE/t`） |
| <img src="docs/assets/icons/riveted_steel_casing.png" width="32" alt="铆接钢外壳"/> | **铆接钢外壳**<br>`riveted_steel_casing` | `1×1×1` | 五大重工业多方块的基础承压外壁（可替换为通用总线接口） |
| <img src="docs/assets/icons/industrial_steel_frame.png" width="32" alt="工业钢构脚手架"/> | **工业钢构脚手架**<br>`industrial_steel_frame` | `1×1×1` | 透空承力钢架，用于钻井塔上部井架与 HPHT 压机炉房 |
| <img src="docs/assets/icons/industrial_sight_glass.png" width="32" alt="工业物位视窗"/> | **工业物位视窗**<br>`industrial_sight_glass` | `1×1×1` | 钢框物位视窗，按 `0–4` 五档显示内部运行进度，零同步垃圾 |

### 三、 极简中间物、流体与工具（8 项）

| 图标 | 名称与注册 ID | 类型 | 闭环用途 |
| :---: | --- | :---: | --- |
| <img src="docs/assets/icons/drilling_mud_bucket.png" width="32" alt="高压钻井泥浆"/> | **高压钻井泥浆**<br>`drilling_mud` / `drilling_mud_bucket` | 流体＋桶 | 水＋黏土＋沙配制，泵入深层热液钻井塔 |
| <img src="docs/assets/icons/polymetallic_slurry_bucket.png" width="32" alt="多金属热液矿浆"/> | **多金属热液矿浆**<br>`polymetallic_slurry` / `polymetallic_slurry_bucket` | 流体＋桶 | 钻井塔主产物，输入工业泡沫浮选槽 |
| <img src="docs/assets/icons/weak_acid_filtrate_bucket.png" width="32" alt="稀酸滤液"/> | **稀酸滤液**<br>`weak_acid_filtrate` / `weak_acid_filtrate_bucket` | 流体＋桶 | 逆流酸浸塔 65% 循环回收副产，可回注酸浸或在水热风化釜补酸 |
| <img src="docs/assets/icons/silicate_tailings.png" width="32" alt="硅酸盐尾矿砂"/> | **硅酸盐尾矿砂**<br>`silicate_tailings` | 物品 | 浮选副产（亦可用凝灰岩合成），输入逆流酸浸塔提铀 |
| <img src="docs/assets/icons/spent_gypsum_sand.png" width="32" alt="脱酸石膏废砂"/> | **脱酸石膏废砂**<br>`spent_gypsum_sand` | 物品 | 酸浸尾料，经水热风化釜转回黏土（闭合泥浆循环）或合成白色混凝土粉末 |
| <img src="docs/assets/icons/compressed_graphite_block.png" width="32" alt="高纯压缩石墨块"/> | **高纯压缩石墨块**<br>`compressed_graphite_block` | 物品 | 由煤炭块、木炭或碳渣压制，HPHT 合成钻石原料 |
| <img src="docs/assets/icons/carbon_slag.png" width="32" alt="未结晶碳渣"/> | **未结晶碳渣**<br>`carbon_slag` | 物品 | HPHT 压机 15% 副产，4 个复压回石墨块或当 `1,600` ticks 燃料 |
| <img src="docs/assets/icons/industrial_wrench.png" width="32" alt="工业调校扳手"/> | **工业调校扳手**<br>`industrial_wrench` | 工具 | 右键未成型控制器生成 3D 粒子缺料高亮、右键已成型控制器诊断唯一瓶颈，并切换保险库/溜槽/打包机模式 |

---

## 宏观可持续产线闭环总图

```mermaid
flowchart LR
    Water["水 + 黏土 + 沙"] --> Autoclave["水热风化釜\n(3x3x3)"]
    Autoclave -->|"高压钻井泥浆"| Drill["深层热液钻井塔\n(3x3x7 @ Y<=16 / 下界)"]
    Drill -->|"多金属热液矿浆"| Flotation["工业泡沫浮选槽\n(3x3x3)"]
    Drill -->|"圆石 + 下界远古残骸"| StackV["栈式保险库\nO(1) 缓冲井"]
    Flotation -->|"铜/锌/锡/铅/锇/铁/金"| HeapV["堆式保险库\n(OFF / MAX / MIN)"]
    Flotation -->|"硅酸盐尾矿砂"| Acid["逆流酸浸塔\n(3x3x6)"]
    MekAcid["Mekanism 硫酸\n(独立输入缓冲)"] -.-> Acid
    Acid -->|"65% 稀酸滤液循环"| Acid
    Acid -->|"粗铀 + 微量铅锇粉"| HeapV
    Acid -->|"脱酸石膏废砂"| Autoclave
    Autoclave -->|"黏土 / 红石 / 荧石 / 青金石 / 绿宝石"| HeapV
    Carbon["煤炭 / 木炭 / 碳渣"] --> Graphite["高纯压缩石墨块"]
    Graphite --> HPHT["HPHT 高温高压压机\n(3x3x4)"]
    HPHT -->|"钻石"| HeapV
    HPHT -.->|"15% 未结晶碳渣"| Carbon
```

---

## 配置文件选项（`config/sustained_industry-common.toml`）

完整对应 `SustainedConfig.java` 全部 7 项可调参数：

| 配置项 | 分区 | 默认值 | 范围 | 说明 |
| --- | --- | :---: | :---: | --- |
| `yieldMultiplier` | `[production]` | `1.0` | `0.1 – 16.0` | 全局重工业机器物品产率倍率 |
| `energyMultiplier` | `[production]` | `1.0` | `0.1 – 16.0` | 全局重工业机器 FE/t 能耗倍率 |
| `strictModeDisabledByDefault` | `[production]` | `true` | `true / false` | `true`（默认）时主世界 `Y > 16` 的钻井塔仍以 75% 产率运行；改为 `false` 则严格要求 `Y ≤ 16` 或下界 |
| `chuteBaseBatchSize` | `[logistics]` | `64` | `1 – 512` | 64 批量溜槽标准档位的原子搬运量 |
| `chuteMaxBatchSize` | `[logistics]` | `512` | `64 – 4096` | 64 批量溜槽大批量档位的原子搬运量（扳手切换） |
| `universalBusIntervalTicks` | `[logistics]` | `20` | `1 – 200` | 通用总线接口批量结算间隔（ticks，`20`＝1 秒） |
| `vaultCapacityPerBlock` | `[logistics]` | `8192` | `64 – 1048576` | 每格栈式/堆式保险库容量（`3×3×16`＝`144 × 8,192 = 1,179,648` 件） |

---

## 依赖要求与安装步骤

- **Minecraft：** `1.21.1`
- **加载器：** NeoForge `21.1.84+`
- **Java：** `Java 21+` *（开发与构建全面兼容 Java 25，字节码兼容 Java 21）*
- **可选推荐（软依赖）：** **Create**、**Mekanism**、**JEI**
  - *坦诚兼容性说明（`v0.1.0`）：* `v0.1.0` 全部耗能机器均采用诚实的纯 **Forge Energy（FE）** 供电（已移除不消耗应力的偷读转速逻辑）。真正消耗应力单位（SU）的 Create 动力接入将留待后续版本引入正式 Create API 实现；目前 Create 粗锌标签解析及散装托盘传送带/列车物流已完整可用。

1. 前往 [GitHub Releases](https://github.com/DwwLSM/sustained-industry/releases) 下载 `sustained_industry-1.21.1-0.1.0.jar`。
2. 将 `.jar` 放入 `.minecraft/mods/` 目录，使用 Minecraft `1.21.1` NeoForge 启动即可。

---

## 开源协议

采用 **DwwLSM Personal Non-Commercial & No-Claude License**，详见 [`LICENSE`](LICENSE)。
