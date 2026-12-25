[English](README.md) | [繁體中文（香港）](README.zh-HK.md) | [简体中文](README.zh-CN.md)

# 可持續發展（Sustained Industry · `sustained_industry`）— v0.1.0（預覽版）

> **嚴格只加不改（Strict Additive）的可持續重工業產線與 $O(1)$ 零卡頓大宗物流擴充模組 —— 支援 Minecraft `1.21.1`（NeoForge），可獨立遊玩，亦無縫軟依賴連動 Create、Mekanism 與 JEI。**

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-62B47A?style=flat-square)](#系統需求與安裝方式)
[![Loader](https://img.shields.io/badge/NeoForge-21.1.84+-E07A38?style=flat-square)](#系統需求與安裝方式)
[![Java](https://img.shields.io/badge/Java-21%2B%20(兼容%20Java%2025)-5382A1?style=flat-square)](#系統需求與安裝方式)
[![Contract](https://img.shields.io/badge/嚴格只加不改-零覆蓋原版與模組-3FA99C?style=flat-square)](#核心設計理念)

---

## 快速導覽

- 📖 **[完整玩家遊玩手冊（`docs/zh-hk/PLAYER_GUIDE.md`）](docs/zh-hk/PLAYER_GUIDE.md)** —— 快速上手路線、3 套最小可抄作業組合、多方塊分層藍圖、逐項圖鑑與排錯 FAQ
- 📋 **[全配方與產率速查表（`docs/zh-hk/RECIPES.md`）](docs/zh-hk/RECIPES.md)** —— 工作台網格配圖、五大重工業機器配方卡、機率產率與閉環換算
- 📜 **[更新日誌（`CHANGELOG.md`）](CHANGELOG.md)** | ⚖️ **[授權條款（`LICENSE`）](LICENSE)**

---

## 核心設計理念

1. **嚴格只加不改（Strict Additive Contract）：** 絕不覆蓋、修改或刪除原版、Create 或 Mekanism 的任何既有配方、戰利品表與村民交易。所有新增內容嚴格獨立於 `sustained_industry:` 命名空間，並透過 NeoForge 通用標籤（`c:raw_materials/*`、`c:dusts/*`、`c:ingots/*`、`c:sulfuric_acid`）及標準 Capability 與各大模組無縫銜接。
2. **$O(1)$ 效能友善的大宗物流（拯救伺服器 MSPT 與用戶端 FPS）：** 大型工廠變卡的元兇是上千槽位線性掃描、每 Tick 輪詢管道與輸送帶上鋪天蓋地的掉落物實體。本模組由底層資料結構直接根治：
   - **棧式保險庫＝礦口卸料緩衝井：** 底層為游程壓縮 LIFO 棧（`ArrayDeque`），只管狂倒狂抽，嚴格 $O(1)$ 棧頂讀寫、零槽位遍歷。
   - **堆式保險庫＝防塞車智能總倉：** 底層為雜湊表（`Object2LongOpenHashMap`）＋惰性優先堆；切換 `MAX` 自動優先排走庫存最多的廢料防堵，切換 `MIN` 自動優先補給最緊缺原料。
   - **雙槽位虛擬介面（2-Slot Virtual `IItemHandler`）：** 對外永遠只暴露 **2 個虛擬槽位**，徹底消滅外部管道與動力臂掃描數千槽位的災難。
   - **64 批量溜槽＝整組休眠管：** 每次原子搬運 64 或 512 件物資；對接本模組容器以 `stateVersion` 版本號休眠（閒置近 0 ns），對接外部箱子採用 `1→2→4→8→20 ticks` 指數退避。
   - **散裝料包托盤＝工業貨櫃：** 單格封裝 64 或 512 件同類散料，將 Create 輸送帶與列車的掉落物實體及槽位互動削減 **64–512 倍**。
3. **免切畫面遊戲內引導：** 內建獨立原版進度分頁（物流與重工業雙主線）、工業調校扳手 3D 粒子缺料高亮與唯一停機瓶頸自診斷、全物品 Shift 規格提示，以及 JEI 五大配方分類與說明頁。

---

## 「我想無限量產 X → 該起邊座機器？」目標反查表

| 你想解決的目標 | 建議搭建的產線 | 重點提示 |
| --- | --- | --- |
| **無限銅／鋅／錫／鉛／鋨／鐵／金** | **水熱風化釜** *(配鑽井泥漿)* → **深層熱液鑽井塔**（`3×3×7`）→ **工業泡沫浮選槽**（`3×3×3`） | 裝有 Create／Mekanism 時自動產出對應粗鋅、粗錫、粗鉛、粗鋨，直通 Mekanism 5 倍產線。 |
| **無限粗鈾** *(附帶微量鉛／鋨粉)* | **工業泡沫浮選槽** *(矽酸鹽尾礦砂)* → **逆流酸浸塔**（`3×3×6`） | 獨立接收 Mekanism 硫酸化學品輸入或內建稀酸濾液；自動回收 65% 濾液循環。 |
| **無限鑽石** | 煤炭／木炭／碳渣 → **高純壓縮石墨塊** → **HPHT 高溫高壓壓機**（`3×3×4`） | 4 塊壓縮石墨塊＋`2,000 FE/t` 運作 20 秒 → 1 鑽石＋15% 可回爐未結晶碳渣。 |
| **無限黏土／紅石／螢光石／青金石／綠寶石** | **水熱風化釜**（`3×3×3`） | 將脫酸石膏廢砂／安山岩／凝灰岩轉回黏土（令鑽井泥漿完全閉環零廢料），並合成四大非金屬礦物。 |
| **大幅降低大型工廠 MSPT／FPS 卡頓** | **棧式保險庫** ＋ **堆式保險庫（`MAX`/`MIN`）** ＋ **64 批量溜槽** ＋ **托盤打包機與散裝托盤** ＋ **通用匯流排介面** | 零槽位遍歷、版本號休眠、20-tick 批次結算、64–512 倍貨櫃壓縮。 |

---

## 全部新增內容總覽

> **註冊表精確統計（與程式碼 1:1 一致）：** **13 種可放置方塊** · **3 種流體** · **22 項註冊物品**（13 個方塊物品＋6 個獨立物品／工具＋3 種流體鐵桶）。

### 一、 效能友善倉儲與大宗物流組件（6 項）

| 圖示 | 名稱與註冊 ID | 定位與大白話類比 | 核心規格與操作 |
| :---: | --- | --- | --- |
| <img src="docs/assets/icons/stack_vault.png" width="32" alt="棧式保險庫"/> | **棧式保險庫**<br>`stack_vault` | **礦口卸料緩衝井** —— $O(1)$ LIFO 狂倒狂抽 | `1×1×1` 起可用，自動合併至 `3×3×16`（每格 `8,192` 容量、上限 `2,048` 游程段）；拆塊優先無損遷移或自動封箱，內建防封包踢服護欄 |
| <img src="docs/assets/icons/heap_vault.png" width="32" alt="堆式保險庫"/> | **堆式保險庫**<br>`heap_vault` | **防塞車智能總倉** —— $O(1)$ 雜湊＋優先排料 | `1×1×1` 至 `3×3×16`（每格 `8,192` 容量、`1,024` 種物資）；扳手切換 `OFF`（直取）／`MAX`（排最多防堵）／`MIN`（補最缺） |
| <img src="docs/assets/icons/bulk_chute.png" width="32" alt="64 批量溜槽"/> | **64 批量溜槽**<br>`bulk_chute` | **整組休眠管** —— 原子批量搬運、閒置近 0 ns | 六向放置；扳手切換 `64`/`512` 檔位；手持物品右鍵設鬼影過濾（潛行空手清除） |
| <img src="docs/assets/icons/bulk_pallet.png" width="32" alt="散裝料包托盤"/> | **散裝料包托盤**<br>`bulk_pallet` | **工業貨櫃** —— 單格裝載 64 或 512 件散料 | 削減 Create 輸送帶／列車互動 64–512 倍；嚴禁套娃（拒收托盤、界伏盒、帶庫存保險庫） |
| <img src="docs/assets/icons/pallet_packer.png" width="32" alt="托盤打包機"/> | **托盤打包／解包機**<br>`pallet_packer` | **無損貨櫃壓機** —— 封箱與拆箱散裝托盤 | `20 FE/t`（無電時支援紅石脈衝或右鍵手動觸發）；扳手切換打包／解包，潛行＋扳手切換 `64`/`512` |
| <img src="docs/assets/icons/universal_bus_hatch.png" width="32" alt="通用匯流排介面"/> | **通用匯流排介面**<br>`universal_bus_hatch` | **多方塊一體化 I/O 埠** —— 消滅蜘蛛網管道 | 替換任意非控制器鋼殼外壁；整合大宗物品、標準物品、流體、FE 電力與 Mekanism 硫酸；每 20 ticks 批次結算並附零吞流體回滾 |

### 二、 可持續重工業多方塊與結構件（5 座機器＋3 種結構方塊）

| 圖示 | 名稱與註冊 ID | 推薦尺寸 | 工業職責與耗能基準 |
| :---: | --- | :---: | --- |
| <img src="docs/assets/icons/deep_crust_drill.png" width="32" alt="深層熱液鑽井塔"/> | **深層熱液鑽井塔**<br>`deep_crust_drill` | `3×3×7` | 消耗 `2,000 mB` 鑽井泥漿（`400 FE/t`，`5.0s`）泵出 `1,000 mB` 多金屬熱液礦漿＋`4` 鵝卵石；`Y ≤ 16` 或地獄滿產（地獄額外 `0.8%` 遠古殘骸） |
| <img src="docs/assets/icons/froth_flotation_cell.png" width="32" alt="工業泡沫浮選槽"/> | **工業泡沫浮選槽**<br>`froth_flotation_cell` | `3×3×3` | 消耗礦漿＋水＋木炭（`250 FE/t`，`4.0s`）分離銅、鋅、錫、鉛、鋨、鐵、金粗礦＋`2` 矽酸鹽尾礦砂 |
| <img src="docs/assets/icons/acid_leaching_column.png" width="32" alt="逆流酸浸塔"/> | **逆流酸浸塔**<br>`acid_leaching_column` | `3×3×6` | 消耗 `16` 尾礦砂／凝灰岩＋`500 mB` 酸劑（`600 FE/t`，`6.0s`）浸出粗鈾＋微量鉛鋨＋`12` 脫酸石膏廢砂＋`325 mB` 稀酸濾液 |
| <img src="docs/assets/icons/hpht_press.png" width="32" alt="HPHT 壓機"/> | **HPHT 高溫高壓壓機**<br>`hpht_press` | `3×3×4` | 消耗 `4` 高純壓縮石墨塊（`2,000 FE/t`，`20.0s`）結晶出 `1` 鑽石＋`15%` 未結晶碳渣 |
| <img src="docs/assets/icons/hydrothermal_autoclave.png" width="32" alt="水熱風化釜"/> | **水熱風化釜**<br>`hydrothermal_autoclave` | `3×3×3` | 合成黏土、紅石粉、螢光石粉、青金石、綠寶石、鑽井泥漿與稀酸濾液（`150–1,200 FE/t`） |
| <img src="docs/assets/icons/riveted_steel_casing.png" width="32" alt="鉚接鋼外殼"/> | **鉚接鋼外殼**<br>`riveted_steel_casing` | `1×1×1` | 五大重工業多方塊的基礎承壓外壁（可替換為通用匯流排介面） |
| <img src="docs/assets/icons/industrial_steel_frame.png" width="32" alt="工業鋼構腳手架"/> | **工業鋼構腳手架**<br>`industrial_steel_frame` | `1×1×1` | 透空承力鋼架，用於鑽井塔上部井架與 HPHT 壓機爐房 |
| <img src="docs/assets/icons/industrial_sight_glass.png" width="32" alt="工業物位視窗"/> | **工業物位視窗**<br>`industrial_sight_glass` | `1×1×1` | 鋼框物位視窗，以 `0–4` 五檔顯示內部運作進度，零多餘同步封包 |

### 三、 極簡中間物、流體與工具（8 項）

| 圖示 | 名稱與註冊 ID | 類型 | 閉環用途 |
| :---: | --- | :---: | --- |
| <img src="docs/assets/icons/drilling_mud_bucket.png" width="32" alt="高壓鑽井泥漿"/> | **高壓鑽井泥漿**<br>`drilling_mud` / `drilling_mud_bucket` | 流體＋鐵桶 | 水＋黏土＋沙配製，注入深層熱液鑽井塔 |
| <img src="docs/assets/icons/polymetallic_slurry_bucket.png" width="32" alt="多金屬熱液礦漿"/> | **多金屬熱液礦漿**<br>`polymetallic_slurry` / `polymetallic_slurry_bucket` | 流體＋鐵桶 | 鑽井塔主產物，輸送至工業泡沫浮選槽 |
| <img src="docs/assets/icons/weak_acid_filtrate_bucket.png" width="32" alt="稀酸濾液"/> | **稀酸濾液**<br>`weak_acid_filtrate` / `weak_acid_filtrate_bucket` | 流體＋鐵桶 | 逆流酸浸塔 65% 循環回收副產，可回注酸浸或於水熱風化釜補酸 |
| <img src="docs/assets/icons/silicate_tailings.png" width="32" alt="矽酸鹽尾礦砂"/> | **矽酸鹽尾礦砂**<br>`silicate_tailings` | 物品 | 浮選副產（亦可用凝灰岩合成），投入逆流酸浸塔提鈾 |
| <img src="docs/assets/icons/spent_gypsum_sand.png" width="32" alt="脫酸石膏廢砂"/> | **脫酸石膏廢砂**<br>`spent_gypsum_sand` | 物品 | 酸浸尾料，經水熱風化釜轉回黏土（閉合泥漿循環）或合成白色混凝土粉末 |
| <img src="docs/assets/icons/compressed_graphite_block.png" width="32" alt="高純壓縮石墨塊"/> | **高純壓縮石墨塊**<br>`compressed_graphite_block` | 物品 | 由煤炭塊、木炭或碳渣壓製，HPHT 合成鑽石原料 |
| <img src="docs/assets/icons/carbon_slag.png" width="32" alt="未結晶碳渣"/> | **未結晶碳渣**<br>`carbon_slag` | 物品 | HPHT 壓機 15% 副產，4 件複壓回石墨塊或當 `1,600` ticks 燃料 |
| <img src="docs/assets/icons/industrial_wrench.png" width="32" alt="工業調校扳手"/> | **工業調校扳手**<br>`industrial_wrench` | 工具 | 右鍵未成型控制器顯示 3D 粒子缺料指引、右鍵已成型控制器診斷瓶頸，並切換保險庫／溜槽／打包機模式 |

---

## 宏觀可持續產線閉環總圖

```mermaid
flowchart LR
    Water["水 + 黏土 + 沙"] --> Autoclave["水熱風化釜\n(3x3x3)"]
    Autoclave -->|"高壓鑽井泥漿"| Drill["深層熱液鑽井塔\n(3x3x7 @ Y<=16 / 地獄)"]
    Drill -->|"多金屬熱液礦漿"| Flotation["工業泡沫浮選槽\n(3x3x3)"]
    Drill -->|"鵝卵石 + 地獄遠古殘骸"| StackV["棧式保險庫\nO(1) 緩衝井"]
    Flotation -->|"銅/鋅/錫/鉛/鋨/鐵/金"| HeapV["堆式保險庫\n(OFF / MAX / MIN)"]
    Flotation -->|"矽酸鹽尾礦砂"| Acid["逆流酸浸塔\n(3x3x6)"]
    MekAcid["Mekanism 硫酸\n(獨立輸入緩衝)"] -.-> Acid
    Acid -->|"65% 稀酸濾液循環"| Acid
    Acid -->|"粗鈾 + 微量鉛鋨粉"| HeapV
    Acid -->|"脫酸石膏廢砂"| Autoclave
    Autoclave -->|"黏土 / 紅石 / 螢光石 / 青金石 / 綠寶石"| HeapV
    Carbon["煤炭 / 木炭 / 碳渣"] --> Graphite["高純壓縮石墨塊"]
    Graphite --> HPHT["HPHT 高溫高壓壓機\n(3x3x4)"]
    HPHT -->|"鑽石"| HeapV
    HPHT -.->|"15% 未結晶碳渣"| Carbon
```

---

## 設定檔選項（`config/sustained_industry-common.toml`）

完整對應 `SustainedConfig.java` 全部 7 項可調參數：

| 設定鍵名 | 分類 | 預設值 | 範圍 | 功能說明 |
| --- | --- | :---: | :---: | --- |
| `yieldMultiplier` | `[production]` | `1.0` | `0.1 – 16.0` | 全局重工業機器物品產率倍率 |
| `energyMultiplier` | `[production]` | `1.0` | `0.1 – 16.0` | 全局重工業機器 FE/t 耗能倍率 |
| `strictModeDisabledByDefault` | `[production]` | `true` | `true / false` | `true`（預設）時主世界 `Y > 16` 的鑽井塔仍以 75% 產率運作；改為 `false` 則嚴格要求 `Y ≤ 16` 或地獄 |
| `chuteBaseBatchSize` | `[logistics]` | `64` | `1 – 512` | 64 批量溜槽標準檔位的原子搬運量 |
| `chuteMaxBatchSize` | `[logistics]` | `512` | `64 – 4096` | 64 批量溜槽大批量檔位的原子搬運量（扳手切換） |
| `universalBusIntervalTicks` | `[logistics]` | `20` | `1 – 200` | 通用匯流排介面批次結算間隔（ticks，`20`＝1 秒） |
| `vaultCapacityPerBlock` | `[logistics]` | `8192` | `64 – 1048576` | 每格棧式／堆式保險庫容量（`3×3×16`＝`144 × 8,192 = 1,179,648` 件） |

---

## 系統需求與安裝方式

- **Minecraft：** `1.21.1`
- **模組載入器：** NeoForge `21.1.84+`
- **Java：** `Java 21+` *（開發與建置全面兼容 Java 25，位元組碼相容 Java 21）*
- **建議搭配（軟依賴）：** **Create**、**Mekanism**、**JEI**
  - *坦誠相容性說明（`v0.1.0`）：* `v0.1.0` 全部耗能機器均採用誠實的純 **Forge Energy（FE）** 供電（我們已移除不耗應力的偷讀轉速邏輯）。真正消耗應力單位（SU）的 Create 動力接入將留待後續版本引入正式 Create API 實現；目前 Create 粗鋅標籤解析及散裝托盤輸送帶／列車物流已完整運作。

1. 前往 [GitHub Releases](https://github.com/DwwLSM/sustained-industry/releases) 下載 `sustained_industry-1.21.1-0.1.0.jar`。
2. 將 `.jar` 放入 `.minecraft/mods/` 資料夾，以 Minecraft `1.21.1` NeoForge 啟動即可。

---

## 授權條款

採用 **DwwLSM Personal Non-Commercial & No-Claude License**，詳情請參閱 [`LICENSE`](LICENSE)。
