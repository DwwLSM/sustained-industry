[English](../en/PLAYER_GUIDE.md) | [繁體中文（香港）](../zh-hk/PLAYER_GUIDE.md) | [简体中文](PLAYER_GUIDE.md) · [← 返回首页 README](../../README.zh-CN.md) · [全配方速查表 →](RECIPES.md)

# 可持续发展（Sustained Industry）—— 完整中文玩家游玩手册（v0.1.0）

> 本手册覆盖**可持续发展（`sustained_industry`）**全部 22 项物品、13 种可放置方块、3 种流体与 5 座重工业多方块，并附上 **3 套最小可抄作业组合**、分层建造蓝图与排错 FAQ。游玩时也可直接打开游戏内 **“可持续发展”原版进度分页**，零切屏边玩边学！

---

## 一、 快速上手推进路线

1. **前期（搭建零卡顿物流底座）：**
   - 先合成 **铆接钢外壳**、**工业调校扳手** 与 **64 批量溜槽**。
   - 制作单格即用的 **栈式保险库**（后续随时贴边合并成最大 `3×3×16`）与 **堆式保险库**（用扳手右键切换 `OFF / MAX / MIN`）。
2. **中期（实现全金属无限量产）：**
   - 用水＋黏土＋沙配制 **高压钻井泥浆**，在 `Y ≤ 16`（或下界）建造 **深层热液钻井塔**（`3×3×7`），并在外壁嵌入 **通用总线接口**。
   - 将泵出的 **多金属热液矿浆**＋水＋木炭送入 **工业泡沫浮选槽**（`3×3×3`），一次分离铜、锌、锡、铅、锇、铁、金粗矿与 **硅酸盐尾矿砂**。
3. **后期（提铀、人造钻石与全闭环零废料）：**
   - 将 **硅酸盐尾矿砂**＋硫酸（或 **稀酸滤液**）投入 **逆流酸浸塔**（`3×3×6`），提取粗铀、微量铅锇粉、65% 循环稀酸滤液与 **脱酸石膏废砂**。
   - 将 **脱酸石膏废砂** 送入 **水热风化釜**（`3×3×3`）转回黏土（令钻井泥浆彻底闭环！），同时合成红石、荧石、青金石与绿宝石。
   - 将煤炭 / 木炭 / 碳渣压制成 **高纯压缩石墨块**，送入 **HPHT 高温高压压机**（`3×3×4`）量产钻石。

---

## 二、 三套「最小可抄作业组合」

### 组合 A —— 零卡顿采矿线

<img src="../assets/icons/deep_crust_drill.png" width="36" alt="深层热液钻井塔"/> ➜ <img src="../assets/icons/stack_vault.png" width="36" alt="栈式保险库"/> ➜ <img src="../assets/icons/bulk_chute.png" width="36" alt="64 批量溜槽"/> ➜ <img src="../assets/icons/froth_flotation_cell.png" width="36" alt="工业泡沫浮选槽"/>

```mermaid
flowchart LR
    D["深层热液钻井塔\n(3x3x7 + 通用总线接口)"] -->|"圆石与爆量粗矿"| S["栈式保险库\n(矿口卸料缓冲井)"]
    D -->|"多金属热液矿浆 (流体管)"| F["工业泡沫浮选槽\n(3x3x3 + 通用总线接口)"]
    S -->|"64 批量溜槽 (版本号 O(1) 休眠)"| C["粉碎线 / 主仓 / 浮选供料"]
```

- **为什么好用：** 钻井塔把爆量圆石通过通用总线接口直接灌入 **栈式保险库**；下游 **64 批量溜槽** 一次原子搬运 64 或 512 件，闲置时自动进入近 0 ns 休眠，彻底零实体堆积、零槽位扫描。

### 组合 B —— 永不堵死副产线

<img src="../assets/icons/froth_flotation_cell.png" width="36" alt="工业泡沫浮选槽"/> ➜ <img src="../assets/icons/heap_vault.png" width="36" alt="堆式保险库"/> ➜ <img src="../assets/icons/acid_leaching_column.png" width="36" alt="逆流酸浸塔"/>

```mermaid
flowchart LR
    F["工业泡沫浮选槽\n(7 种粗矿 + 硅酸盐尾矿砂)"] -->|"通用总线接口"| H["堆式保险库 [MAX 模式]\n(永远优先排走库存最多项)"]
    H -->|"64 批量溜槽 (鬼影过滤：硅酸盐尾矿砂)"| A["逆流酸浸塔\n(3x3x6 -> 粗铀 + 石膏废砂)"]
    H -->|"64 批量溜槽 (无过滤 -> MAX 自动泄洪)"| Smelt["Mekanism 5 倍线 / Create 冶炼厂"]
```

- **为什么好用：** 浮选槽同时产出 8 种物资，比例必然不均。把 **堆式保险库** 切到 `MAX`（橙色灯条）后，总仓会永远优先排走数量最多的副产或粗矿，产线**永不会被副产堵死**！

### 组合 C —— 不掉帧火车与传送带物流

<img src="../assets/icons/pallet_packer.png" width="36" alt="托盘打包机"/> ➜ <img src="../assets/icons/bulk_pallet.png" width="36" alt="散装料包托盘"/> ➜ <img src="../assets/icons/pallet_packer.png" width="36" alt="托盘解包机"/>

```mermaid
flowchart LR
    Src["矿区栈式/堆式保险库"] -->|"64 批量溜槽 (64 或 512)"| P1["托盘打包机 [打包模式]\n(20 FE/t)"]
    P1 -->|"1 个散装料包托盘 = 64 或 512 件"| Train["Create 传送带 / 机械臂 / 列车"]
    Train --> P2["托盘打包机 [解包模式]\n(20 FE/t)"]
    P2 -->|"64 批量溜槽"| Dst["主基地堆式保险库"]
```

- **为什么好用：** 原本需要 512 个掉落物实体或 8 格火车箱位，现在打包成 **1 个散装料包托盘** 即可跨区运输，把服务端实体运算与客户端掉帧幅度缩减 **64–512 倍**。

---

## 三、 逐项完整图鉴（全部 22 项物品 · 13 方块 · 3 流体）

### 3.1 CPU 友好型仓储与物流组件（6 项）

#### <img src="../assets/icons/stack_vault.png" width="28" alt="栈式保险库"/> 栈式保险库（`stack_vault`）
- **定位与大白话：** **矿口卸料缓冲井**。底层为游程压缩 LIFO 栈（`ArrayDeque`），严格 $O(1)$ 栈顶压入/弹出、零槽位遍历，对外仅暴露 2 个虚拟槽位。
- **合成配方：** ![栈式保险库配方](../assets/recipes/crafting_stack_vault.png)
- **搭建与操作：** `1×1×1` 起即用（每格 `8,192` 容量），贴边自动合并至最大 `3×3×16`（`1,179,648` 件）；空手右键查看存量、游程段与栈顶物资。
- **零吞物与安全护栏：** 合并前先做只读容量与游程段上限（`2,048`）预检；拆块时先无损迁移至存活成员，最后一块自动将库存封箱进方块物品 `DataComponent`（放回地面自动还原，且若封箱体积超过 `32 KiB` 会主动拦截破坏，防止封包超限踢服）。

#### <img src="../assets/icons/heap_vault.png" width="28" alt="堆式保险库"/> 堆式保险库（`heap_vault`）
- **定位与大白话：** **防堵智能总仓**。底层为 `Object2LongOpenHashMap`（上限 `1,024` 种物资）＋惰性优先堆。
- **合成配方：** ![堆式保险库配方](../assets/recipes/crafting_heap_vault.png)
- **搭建与操作：** 自动合并至 `3×3×16`（每格 `8,192` 容量）。用 **工业调校扳手** 右键（或潜行空手右键）切换三档模式：
  - `OFF` *（灰条）*：常规 $O(1)$ 直取。
  - `MAX` *（琥珀橙条）*：优先排出库存**最多**的物资 —— 防止副产堵死产线。
  - `MIN` *（青绿条）*：优先补给库存**最紧缺**的物资 —— 确保稀缺试剂不断供。
- **零吞物与安全护栏：** 同样具备预检拒收、拆块无损迁移、单方块封箱还原（保留模式）与防封包踢服护栏。

#### <img src="../assets/icons/bulk_chute.png" width="28" alt="64 批量溜槽"/> 64 批量溜槽（`bulk_chute`）
- **定位与大白话：** **整组休眠管**。每次原子搬运 64 或 512 件物资；对接本 Mod 容器走 `stateVersion` 近 0 ns 休眠，对接外部容器采 `1→2→4→8→20t` 指数退避；严格检查区块加载状态，绝不跨区强加载。
- **合成配方：** ![64 批量溜槽配方](../assets/recipes/crafting_bulk_chute.png)
- **操作：** 支持六向放置（背面拉取、箭头方向推出）。扳手右键切换 `64`/`512` 档位；手持物品右键锁定 1 件鬼影过滤（不消耗物品）；潜行空手清除过滤。

#### <img src="../assets/icons/bulk_pallet.png" width="28" alt="散装料包托盘"/> 散装料包托盘（`bulk_pallet`）
- **定位与大白话：** **工业集装箱**。通过 Minecraft 1.21.1 `DataComponentType` 单格封装 64 或 512 件同类散料，让 Create 传送带、机械臂与列车彻底丝滑。
- **合成配方：** ![散装料包托盘配方](../assets/recipes/crafting_bulk_pallet.png)
- **防套娃保护：** 严禁封装其他散装托盘、潜影盒、收纳袋或带库存的保险库。

#### <img src="../assets/icons/pallet_packer.png" width="28" alt="托盘打包机"/> 托盘打包/解包机（`pallet_packer`）
- **定位与大白话：** 无损打包或还原 **散装料包托盘** 的单格机器。
- **合成配方：** ![托盘打包机配方](../assets/recipes/crafting_pallet_packer.png)
- **操作与能耗：** `20 FE/t`（每秒 1 次循环）；无电环境也可通过 **红石脉冲** 或 **空手右键** 手动触发。扳手右键切换“打包/解包”，潜行＋扳手切换 `64`/`512` 规格。

#### <img src="../assets/icons/universal_bus_hatch.png" width="28" alt="通用总线接口"/> 通用总线接口（`universal_bus_hatch`）
- **定位与大白话：** 多方块一体化 I/O 口，单格集成大宗物品、标准物品、流体、FE 能量与 Mekanism 硫酸化学品输入。
- **合成配方：** ![通用总线接口配方](../assets/recipes/crafting_universal_bus_hatch.png)
- **用法：** 替换重工业多方块任意非控制器 **铆接钢外壳** 即可。默认每 `20 ticks`（1 秒）批量推送输出物品与流体，并具备零吞流体回滚保护。

---

### 3.2 五大重工业多方块与三种结构件

> **建造提示：** 放好控制器与外壳后，用 **工业调校扳手**（或空手）右键控制器：若未成型，聊天栏会直接播报缺失方块的精确 `(x, y, z)` 坐标与名称，并在该坐标生成 **3D 粒子高亮**！成型后再右键会即时诊断唯一停机瓶颈（缺流体/缺料/缺电/输出满）。

#### <img src="../assets/icons/deep_crust_drill.png" width="28" alt="深层热液钻井塔"/> 深层热液钻井塔（`deep_crust_drill`）—— `3×3×7`
- **职责：** 消耗 `2,000 mB` 高压钻井泥浆与 `400 FE/t`（`5.0s`），泵出 `1,000 mB` **多金属热液矿浆**＋`4` 圆石。推荐部署在 `Y ≤ 16` 或 **下界**（享 100% 满产率，下界额外附带 `0.8%` 远古残骸碎屑概率；主世界 `Y > 16` 默认以 75% 产率运行）。
- **合成配方：** ![深层热液钻井塔配方](../assets/recipes/crafting_deep_crust_drill.png)
- **分层蓝图：** ![深层热液钻井塔蓝图](../assets/multiblocks/deep_crust_drill.png)

#### <img src="../assets/icons/froth_flotation_cell.png" width="28" alt="工业泡沫浮选槽"/> 工业泡沫浮选槽（`froth_flotation_cell`）—— `3×3×3`
- **职责：** 消耗 `1,000 mB` 热液矿浆＋`500 mB` 水＋`1` 木炭（`250 FE/t`，`4.0s`），分离铜、锌、锡、铅、锇、铁、金粗矿与 `2` **硅酸盐尾矿砂**。
- **合成配方：** ![工业泡沫浮选槽配方](../assets/recipes/crafting_froth_flotation_cell.png)
- **分层蓝图：** ![工业泡沫浮选槽蓝图](../assets/multiblocks/froth_flotation_cell.png)

#### <img src="../assets/icons/acid_leaching_column.png" width="28" alt="逆流酸浸塔"/> 逆流酸浸塔（`acid_leaching_column`）—— `3×3×6`
- **职责：** 消耗 `16` **硅酸盐尾矿砂**（或凝灰岩）＋`500 mB` 酸剂（`600 FE/t`，`6.0s`），浸出粗铀（`12%`）、微量铅/锇粉（各 `10%`）、`12` **脱酸石膏废砂** 与 `325 mB` **稀酸滤液**（65% 循环回收）。支持 Mekanism 硫酸化学品独立输入缓冲槽（绝不与稀酸滤液副产混为一谈）或液体硫酸/稀酸滤液。
- **合成配方：** ![逆流酸浸塔配方](../assets/recipes/crafting_acid_leaching_column.png)
- **分层蓝图：** ![逆流酸浸塔蓝图](../assets/multiblocks/acid_leaching_column.png)

#### <img src="../assets/icons/hpht_press.png" width="28" alt="HPHT 压机"/> HPHT 高温高压压机（`hpht_press`）—— `3×3×4`
- **职责：** 消耗 `4` **高纯压缩石墨块**（`2,000 FE/t`，`20.0s`），结晶产出 `1` **钻石**＋`15%` **未结晶碳渣**。
- **合成配方：** ![HPHT 压机配方](../assets/recipes/crafting_hpht_press.png)
- **分层蓝图：** ![HPHT 压机蓝图](../assets/multiblocks/hpht_press.png)

#### <img src="../assets/icons/hydrothermal_autoclave.png" width="28" alt="水热风化釜"/> 水热风化釜（`hydrothermal_autoclave`）—— `3×3×3`
- **职责：** 闭合非金属矿物与试剂循环：将 **脱酸石膏废砂**/安山岩/凝灰岩转回 **黏土块**，合成 **红石粉**、**荧石粉**、**青金石**、**绿宝石**，并量产 **高压钻井泥浆** 与 **稀酸滤液**（`150–1,200 FE/t`）。
- **合成配方：** ![水热风化釜配方](../assets/recipes/crafting_hydrothermal_autoclave.png)
- **分层蓝图：** ![水热风化釜蓝图](../assets/multiblocks/hydrothermal_autoclave.png)

#### 三种通用结构件
- <img src="../assets/icons/riveted_steel_casing.png" width="24" alt="铆接钢外壳"/> **铆接钢外壳（`riveted_steel_casing`）**：五大重工业机器的基础承压外壳，外壁任意非控制器方块均可替换为通用总线接口。
  ![铆接钢外壳配方](../assets/recipes/crafting_riveted_steel_casing.png)
- <img src="../assets/icons/industrial_steel_frame.png" width="24" alt="工业钢构脚手架"/> **工业钢构脚手架（`industrial_steel_frame`）**：透空承力钢架，用于钻井塔井架与 HPHT 压机炉房。
  ![工业钢构脚手架配方](../assets/recipes/crafting_industrial_steel_frame.png)
- <img src="../assets/icons/industrial_sight_glass.png" width="24" alt="工业物位视窗"/> **工业物位视窗（`industrial_sight_glass`）**：嵌于中层壁面，以 `0–4` 五档显示运行进度且零多余同步。
  ![工业物位视窗配方](../assets/recipes/crafting_industrial_sight_glass.png)

---

### 3.3 极简中间物、流体与工具（8 项）

- <img src="../assets/icons/drilling_mud_bucket.png" width="24" alt="高压钻井泥浆"/> **高压钻井泥浆（`drilling_mud` / `drilling_mud_bucket`）**：水＋2 黏土球＋沙配制（工作台或水热风化釜），供给深层热液钻井塔。
- <img src="../assets/icons/polymetallic_slurry_bucket.png" width="24" alt="多金属热液矿浆"/> **多金属热液矿浆（`polymetallic_slurry` / `polymetallic_slurry_bucket`）**：钻井塔主产物，泵入工业泡沫浮选槽分离粗矿。
- <img src="../assets/icons/weak_acid_filtrate_bucket.png" width="24" alt="稀酸滤液"/> **稀酸滤液（`weak_acid_filtrate` / `weak_acid_filtrate_bucket`）**：逆流酸浸塔 65% 循环回收副产，可直接回注酸浸输入，或在水热风化釜用水＋硫/火药补充。
- <img src="../assets/icons/silicate_tailings.png" width="24" alt="硅酸盐尾矿砂"/> **硅酸盐尾矿砂（`silicate_tailings`）**：浮选副产（也可用 4 凝灰岩合成 4 份），投入逆流酸浸塔提铀。
- <img src="../assets/icons/spent_gypsum_sand.png" width="24" alt="脱酸石膏废砂"/> **脱酸石膏废砂（`spent_gypsum_sand`）**：酸浸尾料，送入水热风化釜转为黏土块或合成白色混凝土粉末，零废料不堵线。
- <img src="../assets/icons/compressed_graphite_block.png" width="24" alt="高纯压缩石墨块"/> **高纯压缩石墨块（`compressed_graphite_block`）**：由 4 煤炭块、8 木炭＋黏土球或 4 未结晶碳渣合成，投入 HPHT 压机合成钻石。
- <img src="../assets/icons/carbon_slag.png" width="24" alt="未结晶碳渣"/> **未结晶碳渣（`carbon_slag`）**：HPHT 压机 15% 副产，4 个可复压回压缩石墨块，或作 1,600 ticks 熔炉燃料。
- <img src="../assets/icons/industrial_wrench.png" width="24" alt="工业调校扳手"/> **工业调校扳手（`industrial_wrench`）**：右键未成型控制器触发 3D 粒子缺料高亮；右键已成型控制器诊断瓶颈；右键堆式保险库切换 `OFF/MAX/MIN`；右键 64 批量溜槽切换 `64/512`；右键打包机切换模式（潜行＋右键切规格）；潜行＋右键旋转水平方向方块。
  ![工业调校扳手配方](../assets/recipes/crafting_industrial_wrench.png)

---

## 四、 常见问题与排错 FAQ

- **问：为什么我的多方块没有成型？**
  - 用 **工业调校扳手**（或空手）右键控制器，聊天栏会直接显示缺失方块的精确 `(x, y, z)` 坐标与名称，同时在该格生成 **3D 粒子高亮**！请确保蓝图中标有 `+` 的中空内腔保持空气。
- **问：多方块已经成型了，为什么不工作？**
  - 再右键一下控制器！机器会直接汇报唯一停机瓶颈（缺哪种流体与当前/所需 mB、缺哪种物品、电量不足 FE/t、输出已满或严格模式高度限制）。
- **问：v0.1.0 支持 Create 应力（SU）直接供电吗？**
  - 暂不支持 —— `v0.1.0` 所有耗能机器均诚实采用纯 **FE 电力** 供电（已移除不消耗 SU 的偷读转速逻辑）。真正消耗 SU 的 Create 动力接入将留待后续版本引入正式 Create API 实现；而 Create 粗锌产出与散装托盘传送带/火车物流现已完整支持。
- **问：如何对接 Mekanism 5 倍线和硫酸？**
  - 直接用 Mekanism 加压管道将硫酸化学气体接入 **逆流酸浸塔** 的任意 **通用总线接口** 即可 —— 硫酸会进入独立的化学酸缓冲槽，绝不与副产 `weak_acid_filtrate` 混淆。浮选与酸浸产出的粗锡、粗铅、粗锇、粗铀会自动对接 Mekanism 通用标签。
- **问：为什么系统阻止我破坏保险库？**
  - 当保险库塞满大量带有复杂自定义 NBT 的独特物品，导致封箱数据超过 `32 KiB` 时，系统会主动拦截破坏以防止网络封包超限踢服（Book Ban）。先用 **64 批量溜槽** 或 **散装料包托盘** 抽空部分库存即可安全拆除！普通几十万件大宗原矿封箱只有百余字节，随时可以直接拆走搬迁。
