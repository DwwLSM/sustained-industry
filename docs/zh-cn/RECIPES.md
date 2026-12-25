[English](../en/RECIPES.md) | [繁體中文（香港）](../zh-hk/RECIPES.md) | [简体中文](RECIPES.md) · [← 返回首页 README](../../README.zh-CN.md) · [完整玩家手册 →](PLAYER_GUIDE.md)

# 可持续发展（Sustained Industry）—— 全配方与产率速查表（v0.1.0）

> 全部 33 条配方严格存放于 `data/sustained_industry/recipe/`（Minecraft 1.21.1 单数目录规范），零覆盖原版、Create 或 Mekanism 的任何既有配方。

---

## 一、 五大重工业机器配方（共 11 条）

### 深层热液钻井塔（`3×3×7`）

| 配方 | 视觉配方卡 | 输入 | 产出 | 耗时与能耗 |
| --- | --- | --- | --- | --- |
| **深层热液萃取** | ![深层热液萃取](../assets/recipes/machine_deep_crust_drill_hydrothermal_extraction.png) | `2,000 mB` 高压钻井泥浆 | `1,000 mB` 多金属热液矿浆＋`4` 圆石（下界额外 `0.8%` 远古残骸） | `100 ticks`（`5.0s`）· `400 FE/t` |

### 工业泡沫浮选槽（`3×3×3`）

| 配方 | 视觉配方卡 | 输入 | 产出 | 耗时与能耗 |
| --- | --- | --- | --- | --- |
| **多金属泡沫分离** | ![多金属泡沫分离](../assets/recipes/machine_froth_flotation_cell_polymetallic_separation.png) | `1,000 mB` 多金属热液矿浆＋`500 mB` 水＋`1` `#flotation_reagents`（木炭/木炭粉） | 粗铜 `85%`、粗锌 `70%`、粗锡 `60%`、粗铅 `55%`、粗锇 `45%`、粗铁 `40%`、粗金 `15%` *（自动解析通用标签）*＋`2` 硅酸盐尾矿砂 | `80 ticks`（`4.0s`）· `250 FE/t` |

### 逆流酸浸塔（`3×3×6`）

| 配方 | 视觉配方卡 | 输入 | 产出 | 耗时与能耗 |
| --- | --- | --- | --- | --- |
| **尾矿逆流提铀** | ![尾矿逆流提铀](../assets/recipes/machine_acid_leaching_column_tailings_uranium_leach.png) | `16` `#leachable_tailings`（硅酸盐尾矿砂/凝灰岩）＋`500 mB` 硫酸 *（Mekanism 独立化学品输入槽或液体）*/稀酸滤液 | 粗铀 `12%`、铅粉 `10%`、锇粉 `10%` *（标签解析）*＋`12` 脱酸石膏废砂＋`325 mB` 稀酸滤液 *（65% 循环回收）* | `120 ticks`（`6.0s`）· `600 FE/t` |

### HPHT 高温高压压机（`3×3×4`）

| 配方 | 视觉配方卡 | 输入 | 产出 | 耗时与能耗 |
| --- | --- | --- | --- | --- |
| **高压钻石结晶** | ![高压钻石结晶](../assets/recipes/machine_hpht_press_diamond_crystallization.png) | `4` 高纯压缩石墨块 | `1` 钻石＋`15%` 未结晶碳渣 | `400 ticks`（`20.0s`）· `2,000 FE/t` |

### 水热风化釜（`3×3×3`）

| 配方 | 视觉配方卡 | 输入 | 产出 | 耗时与能耗 |
| --- | --- | --- | --- | --- |
| **石膏/岩粉风化黏土** | ![风化黏土](../assets/recipes/machine_hydrothermal_autoclave_clay_weathering.png) | `4` `#weatherable_minerals`（脱酸石膏废砂/安山岩/凝灰岩）＋`1,000 mB` 水 | `4` 黏土块 | `60 ticks`（`3.0s`）· `300 FE/t` |
| **水热合成红石** | ![合成红石](../assets/recipes/machine_hydrothermal_autoclave_redstone_synthesis.png) | `2` 下界石英＋`1` 铜锭＋`1` 铁粒＋`500 mB` 水 | `4` 红石粉 | `80 ticks`（`4.0s`）· `450 FE/t` |
| **水热合成荧石** | ![合成荧石](../assets/recipes/machine_hydrothermal_autoclave_glowstone_synthesis.png) | `2` 下界石英＋`1` `#sulfur_reagents`＋`2` 金粒＋`500 mB` 水 | `4` 荧石粉 | `80 ticks`（`4.0s`）· `450 FE/t` |
| **水热合成青金石** | ![合成青金石](../assets/recipes/machine_hydrothermal_autoclave_lapis_synthesis.png) | `2` 黏土球＋`1` `#sulfur_reagents`＋`1` 下界石英＋`500 mB` 水 | `4` 青金石 | `100 ticks`（`5.0s`）· `450 FE/t` |
| **水热合成绿宝石** | ![合成绿宝石](../assets/recipes/machine_hydrothermal_autoclave_emerald_synthesis.png) | `4` 下界石英＋`2` 铜锭＋`2` 黏土球＋`1,000 mB` 水 | `1` 绿宝石 | `200 ticks`（`10.0s`）· `1,200 FE/t` |
| **自动配制钻井泥浆** | ![配制钻井泥浆](../assets/recipes/machine_hydrothermal_autoclave_drilling_mud_mixing.png) | `2` 黏土球＋`1` 沙＋`1,000 mB` 水 | `1,000 mB` 高压钻井泥浆 | `40 ticks`（`2.0s`）· `150 FE/t` |
| **补硫配制稀酸滤液** | ![配制稀酸滤液](../assets/recipes/machine_hydrothermal_autoclave_acid_reconcentration.png) | `1` `#sulfur_reagents`（火药/硫粉）＋`1,000 mB` 水 | `1,000 mB` 稀酸滤液 | `80 ticks`（`4.0s`）· `300 FE/t` |

---

## 二、 工作台合成配方（共 22 条）

### 仓储、物流与工具

| 产物 | 合成网格 | 产物 | 合成网格 |
| --- | --- | --- | --- |
| **栈式保险库**（`×2`） | ![栈式保险库](../assets/recipes/crafting_stack_vault.png) | **堆式保险库**（`×2`） | ![堆式保险库](../assets/recipes/crafting_heap_vault.png) |
| **64 批量溜槽**（`×2`） | ![64 批量溜槽](../assets/recipes/crafting_bulk_chute.png) | **散装料包托盘**（`×4`） | ![散装料包托盘](../assets/recipes/crafting_bulk_pallet.png) |
| **托盘打包/解包机**（`×1`） | ![托盘打包机](../assets/recipes/crafting_pallet_packer.png) | **通用总线接口**（`×2`） | ![通用总线接口](../assets/recipes/crafting_universal_bus_hatch.png) |
| **工业调校扳手**（`×1`） | ![工业调校扳手](../assets/recipes/crafting_industrial_wrench.png) | | |

### 多方块结构件与控制器

| 产物 | 合成网格 | 产物 | 合成网格 |
| --- | --- | --- | --- |
| **铆接钢外壳**（`×4`） | ![铆接钢外壳](../assets/recipes/crafting_riveted_steel_casing.png) | **工业钢构脚手架**（`×4`） | ![工业钢构脚手架](../assets/recipes/crafting_industrial_steel_frame.png) |
| **工业物位视窗**（`×4`） | ![工业物位视窗](../assets/recipes/crafting_industrial_sight_glass.png) | **深层热液钻井塔**（`×1`） | ![深层热液钻井塔](../assets/recipes/crafting_deep_crust_drill.png) |
| **工业泡沫浮选槽**（`×1`） | ![工业泡沫浮选槽](../assets/recipes/crafting_froth_flotation_cell.png) | **逆流酸浸塔**（`×1`） | ![逆流酸浸塔](../assets/recipes/crafting_acid_leaching_column.png) |
| **HPHT 高温高压压机**（`×1`） | ![HPHT 压机](../assets/recipes/crafting_hpht_press.png) | **水热风化釜**（`×1`） | ![水热风化釜](../assets/recipes/crafting_hydrothermal_autoclave.png) |

### 中间原料与闭环转化

| 产物 | 合成网格 | 产物 | 合成网格 |
| --- | --- | --- | --- |
| **高压钻井泥浆桶**（`×1`） | ![高压钻井泥浆桶](../assets/recipes/crafting_drilling_mud_bucket.png) | **稀酸滤液桶（起始配酸）**（`×1`） | ![稀酸滤液桶](../assets/recipes/crafting_weak_acid_filtrate_starter.png) |
| **高纯压缩石墨块** *（煤炭块，`×2`）* | ![煤炭块压石墨](../assets/recipes/crafting_compressed_graphite_from_coal_blocks.png) | **高纯压缩石墨块** *（木炭，`×1`）* | ![木炭压石墨](../assets/recipes/crafting_compressed_graphite_from_charcoal.png) |
| **高纯压缩石墨块** *（未结晶碳渣，`×1`）* | ![碳渣压石墨](../assets/recipes/crafting_compressed_graphite_from_slag.png) | **硅酸盐尾矿砂** *（凝灰岩，`×4`）* | ![凝灰岩制尾矿砂](../assets/recipes/crafting_silicate_tailings_from_tuff.png) |
| **白色混凝土粉末** *（石膏废砂，`×8`）* | ![石膏制混凝土](../assets/recipes/crafting_white_concrete_powder_from_gypsum.png) | | |
