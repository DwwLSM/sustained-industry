[English](../en/RECIPES.md) | [繁體中文（香港）](RECIPES.md) | [简体中文](../zh-cn/RECIPES.md) · [← 返回首頁 README](../../README.zh-HK.md) · [完整玩家手冊 →](PLAYER_GUIDE.md)

# 可持續發展（Sustained Industry）—— 全配方與產率速查表（v0.1.0）

> 全部 33 條配方嚴格存放於 `data/sustained_industry/recipe/`（Minecraft 1.21.1 單數資料夾規範），零覆蓋原版、Create 或 Mekanism 的任何既有配方。

---

## 一、 五大重工業機器配方（共 11 條）

### 深層熱液鑽井塔（`3×3×7`）

| 配方 | 視覺配方卡 | 輸入 | 產出 | 耗時與電力 |
| --- | --- | --- | --- | --- |
| **深層熱液萃取** | ![深層熱液萃取](../assets/recipes/machine_deep_crust_drill_hydrothermal_extraction.png) | `2,000 mB` 高壓鑽井泥漿 | `1,000 mB` 多金屬熱液礦漿＋`4` 鵝卵石（地獄額外 `0.8%` 遠古殘骸） | `100 ticks`（`5.0s`）· `400 FE/t` |

### 工業泡沫浮選槽（`3×3×3`）

| 配方 | 視覺配方卡 | 輸入 | 產出 | 耗時與電力 |
| --- | --- | --- | --- | --- |
| **多金屬泡沫分離** | ![多金屬泡沫分離](../assets/recipes/machine_froth_flotation_cell_polymetallic_separation.png) | `1,000 mB` 多金屬熱液礦漿＋`500 mB` 水＋`1` `#flotation_reagents`（木炭／木炭粉） | 粗銅 `85%`、粗鋅 `70%`、粗錫 `60%`、粗鉛 `55%`、粗鋨 `45%`、粗鐵 `40%`、粗金 `15%` *（自動解析通用標籤）*＋`2` 矽酸鹽尾礦砂 | `80 ticks`（`4.0s`）· `250 FE/t` |

### 逆流酸浸塔（`3×3×6`）

| 配方 | 視覺配方卡 | 輸入 | 產出 | 耗時與電力 |
| --- | --- | --- | --- | --- |
| **尾礦逆流提鈾** | ![尾礦逆流提鈾](../assets/recipes/machine_acid_leaching_column_tailings_uranium_leach.png) | `16` `#leachable_tailings`（矽酸鹽尾礦砂／凝灰岩）＋`500 mB` 硫酸 *（Mekanism 獨立化學品輸入槽或液體）*／稀酸濾液 | 粗鈾 `12%`、鉛粉 `10%`、鋨粉 `10%` *（標籤解析）*＋`12` 脫酸石膏廢砂＋`325 mB` 稀酸濾液 *（65% 循環回收）* | `120 ticks`（`6.0s`）· `600 FE/t` |

### HPHT 高溫高壓壓機（`3×3×4`）

| 配方 | 視覺配方卡 | 輸入 | 產出 | 耗時與電力 |
| --- | --- | --- | --- | --- |
| **高壓鑽石結晶** | ![高壓鑽石結晶](../assets/recipes/machine_hpht_press_diamond_crystallization.png) | `4` 高純壓縮石墨塊 | `1` 鑽石＋`15%` 未結晶碳渣 | `400 ticks`（`20.0s`）· `2,000 FE/t` |

### 水熱風化釜（`3×3×3`）

| 配方 | 視覺配方卡 | 輸入 | 產出 | 耗時與電力 |
| --- | --- | --- | --- | --- |
| **石膏／岩粉風化黏土** | ![風化黏土](../assets/recipes/machine_hydrothermal_autoclave_clay_weathering.png) | `4` `#weatherable_minerals`（脫酸石膏廢砂／安山岩／凝灰岩）＋`1,000 mB` 水 | `4` 黏土塊 | `60 ticks`（`3.0s`）· `300 FE/t` |
| **水熱合成紅石** | ![合成紅石](../assets/recipes/machine_hydrothermal_autoclave_redstone_synthesis.png) | `2` 地獄石英＋`1` 銅錠＋`1` 鐵粒＋`500 mB` 水 | `4` 紅石粉 | `80 ticks`（`4.0s`）· `450 FE/t` |
| **水熱合成螢光石** | ![合成螢光石](../assets/recipes/machine_hydrothermal_autoclave_glowstone_synthesis.png) | `2` 地獄石英＋`1` `#sulfur_reagents`＋`2` 金粒＋`500 mB` 水 | `4` 螢光石粉 | `80 ticks`（`4.0s`）· `450 FE/t` |
| **水熱合成青金石** | ![合成青金石](../assets/recipes/machine_hydrothermal_autoclave_lapis_synthesis.png) | `2` 黏土球＋`1` `#sulfur_reagents`＋`1` 地獄石英＋`500 mB` 水 | `4` 青金石 | `100 ticks`（`5.0s`）· `450 FE/t` |
| **水熱合成綠寶石** | ![合成綠寶石](../assets/recipes/machine_hydrothermal_autoclave_emerald_synthesis.png) | `4` 地獄石英＋`2` 銅錠＋`2` 黏土球＋`1,000 mB` 水 | `1` 綠寶石 | `200 ticks`（`10.0s`）· `1,200 FE/t` |
| **自動配製鑽井泥漿** | ![配製鑽井泥漿](../assets/recipes/machine_hydrothermal_autoclave_drilling_mud_mixing.png) | `2` 黏土球＋`1` 沙＋`1,000 mB` 水 | `1,000 mB` 高壓鑽井泥漿 | `40 ticks`（`2.0s`）· `150 FE/t` |
| **補硫配製稀酸濾液** | ![配製稀酸濾液](../assets/recipes/machine_hydrothermal_autoclave_acid_reconcentration.png) | `1` `#sulfur_reagents`（火藥／硫粉）＋`1,000 mB` 水 | `1,000 mB` 稀酸濾液 | `80 ticks`（`4.0s`）· `300 FE/t` |

---

## 二、 工作台合成配方（共 22 條）

### 倉儲、物流與工具

| 產物 | 合成網格 | 產物 | 合成網格 |
| --- | --- | --- | --- |
| **棧式保險庫**（`×2`） | ![棧式保險庫](../assets/recipes/crafting_stack_vault.png) | **堆式保險庫**（`×2`） | ![堆式保險庫](../assets/recipes/crafting_heap_vault.png) |
| **64 批量溜槽**（`×2`） | ![64 批量溜槽](../assets/recipes/crafting_bulk_chute.png) | **散裝料包托盤**（`×4`） | ![散裝料包托盤](../assets/recipes/crafting_bulk_pallet.png) |
| **托盤打包／解包機**（`×1`） | ![托盤打包機](../assets/recipes/crafting_pallet_packer.png) | **通用匯流排介面**（`×2`） | ![通用匯流排介面](../assets/recipes/crafting_universal_bus_hatch.png) |
| **工業調校扳手**（`×1`） | ![工業調校扳手](../assets/recipes/crafting_industrial_wrench.png) | | |

### 多方塊結構件與控制器

| 產物 | 合成網格 | 產物 | 合成網格 |
| --- | --- | --- | --- |
| **鉚接鋼外殼**（`×4`） | ![鉚接鋼外殼](../assets/recipes/crafting_riveted_steel_casing.png) | **工業鋼構腳手架**（`×4`） | ![工業鋼構腳手架](../assets/recipes/crafting_industrial_steel_frame.png) |
| **工業物位視窗**（`×4`） | ![工業物位視窗](../assets/recipes/crafting_industrial_sight_glass.png) | **深層熱液鑽井塔**（`×1`） | ![深層熱液鑽井塔](../assets/recipes/crafting_deep_crust_drill.png) |
| **工業泡沫浮選槽**（`×1`） | ![工業泡沫浮選槽](../assets/recipes/crafting_froth_flotation_cell.png) | **逆流酸浸塔**（`×1`） | ![逆流酸浸塔](../assets/recipes/crafting_acid_leaching_column.png) |
| **HPHT 高溫高壓壓機**（`×1`） | ![HPHT 壓機](../assets/recipes/crafting_hpht_press.png) | **水熱風化釜**（`×1`） | ![水熱風化釜](../assets/recipes/crafting_hydrothermal_autoclave.png) |

### 中間原料與閉環轉化

| 產物 | 合成網格 | 產物 | 合成網格 |
| --- | --- | --- | --- |
| **高壓鑽井泥漿桶**（`×1`） | ![高壓鑽井泥漿桶](../assets/recipes/crafting_drilling_mud_bucket.png) | **稀酸濾液桶（起始配酸）**（`×1`） | ![稀酸濾液桶](../assets/recipes/crafting_weak_acid_filtrate_starter.png) |
| **高純壓縮石墨塊** *（煤炭塊，`×2`）* | ![煤炭塊壓石墨](../assets/recipes/crafting_compressed_graphite_from_coal_blocks.png) | **高純壓縮石墨塊** *（木炭，`×1`）* | ![木炭壓石墨](../assets/recipes/crafting_compressed_graphite_from_charcoal.png) |
| **高純壓縮石墨塊** *（未結晶碳渣，`×1`）* | ![碳渣壓石墨](../assets/recipes/crafting_compressed_graphite_from_slag.png) | **矽酸鹽尾礦砂** *（凝灰岩，`×4`）* | ![凝灰岩製尾礦砂](../assets/recipes/crafting_silicate_tailings_from_tuff.png) |
| **白色混凝土粉末** *（石膏廢砂，`×8`）* | ![石膏製混凝土](../assets/recipes/crafting_white_concrete_powder_from_gypsum.png) | | |
