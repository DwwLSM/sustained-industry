[English](../en/PLAYER_GUIDE.md) | [繁體中文（香港）](PLAYER_GUIDE.md) | [简体中文](../zh-cn/PLAYER_GUIDE.md) · [← 返回首頁 README](../../README.zh-HK.md) · [全配方速查表 →](RECIPES.md)

# 可持續發展（Sustained Industry）—— 完整玩家遊玩手冊（v0.1.0）

> 本手冊涵蓋**可持續發展（`sustained_industry`）**全部 22 項物品、13 種可放置方塊、3 種流體與 5 座重工業多方塊，並附上 **3 套最小可抄作業組合**、分層建造藍圖及排錯 FAQ。遊玩時亦可直接打開遊戲內 **「可持續發展」原版進度分頁**，免切畫面邊玩邊學！

---

## 一、 快速上手推進路線

1. **前期（搭建零卡頓物流底座）：**
   - 先合成 **鉚接鋼外殼**、**工業調校扳手** 與 **64 批量溜槽**。
   - 製作單格即用的 **棧式保險庫**（之後隨時貼邊擴建成 `3×3×16`）以及 **堆式保險庫**（以扳手右鍵切換 `OFF / MAX / MIN`）。
2. **中期（實現全金屬無限量產）：**
   - 用水＋黏土＋沙配製 **高壓鑽井泥漿**，在 `Y ≤ 16`（或地獄）建造 **深層熱液鑽井塔**（`3×3×7`），並於外壁裝上 **通用匯流排介面**。
   - 將泵出的 **多金屬熱液礦漿**＋水＋木炭送入 **工業泡沫浮選槽**（`3×3×3`），一次分離銅、鋅、錫、鉛、鋨、鐵、金粗礦及 **矽酸鹽尾礦砂**。
3. **後期（提鈾、人造鑽石與全閉環零廢料）：**
   - 將 **矽酸鹽尾礦砂**＋硫酸（或 **稀酸濾液**）投入 **逆流酸浸塔**（`3×3×6`），提取粗鈾、微量鉛鋨粉、65% 循環稀酸濾液與 **脫酸石膏廢砂**。
   - 將 **脫酸石膏廢砂** 送入 **水熱風化釜**（`3×3×3`）轉回黏土（令鑽井泥漿完全閉環！），同時量產紅石、螢光石、青金石與綠寶石。
   - 將煤炭／木炭／碳渣壓製成 **高純壓縮石墨塊**，送入 **HPHT 高溫高壓壓機**（`3×3×4`）量產鑽石。

---

## 二、 三套「最小可抄作業組合」

### 組合 A —— 零卡頓採礦線

<img src="../assets/icons/deep_crust_drill.png" width="36" alt="深層熱液鑽井塔"/> ➜ <img src="../assets/icons/stack_vault.png" width="36" alt="棧式保險庫"/> ➜ <img src="../assets/icons/bulk_chute.png" width="36" alt="64 批量溜槽"/> ➜ <img src="../assets/icons/froth_flotation_cell.png" width="36" alt="工業泡沫浮選槽"/>

```mermaid
flowchart LR
    D["深層熱液鑽井塔\n(3x3x7 + 通用匯流排介面)"] -->|"鵝卵石與爆量粗礦"| S["棧式保險庫\n(礦口卸料緩衝井)"]
    D -->|"多金屬熱液礦漿 (流體管)"| F["工業泡沫浮選槽\n(3x3x3 + 通用匯流排介面)"]
    S -->|"64 批量溜槽 (版本號 O(1) 休眠)"| C["粉碎產線 / 主倉 / 浮選供料"]
```

- **點解好用：** 鑽井塔將爆量鵝卵石經通用匯流排介面直接灌入 **棧式保險庫**；下游 **64 批量溜槽** 一次原子搬運 64 或 512 件，閒置時自動進入近 0 ns 休眠，完全零實體堆積、零槽位掃描。

### 組合 B —— 永不塞車副產線

<img src="../assets/icons/froth_flotation_cell.png" width="36" alt="工業泡沫浮選槽"/> ➜ <img src="../assets/icons/heap_vault.png" width="36" alt="堆式保險庫"/> ➜ <img src="../assets/icons/acid_leaching_column.png" width="36" alt="逆流酸浸塔"/>

```mermaid
flowchart LR
    F["工業泡沫浮選槽\n(7 種粗礦 + 矽酸鹽尾礦砂)"] -->|"通用匯流排介面"| H["堆式保險庫 [MAX 模式]\n(永遠優先排走庫存最多項)"]
    H -->|"64 批量溜槽 (鬼影過濾：矽酸鹽尾礦砂)"| A["逆流酸浸塔\n(3x3x6 -> 粗鈾 + 石膏廢砂)"]
    H -->|"64 批量溜槽 (無過濾 -> MAX 自動泄洪)"| Smelt["Mekanism 5 倍線 / Create 冶煉廠"]
```

- **點解好用：** 浮選槽同時產出 8 種物資，比例必定不均。將 **堆式保險庫** 切換至 `MAX`（橙色燈條）後，總倉會永遠優先排走數量最多的副產或粗礦，產線**永遠唔會被副產塞死**！

### 組合 C —— 唔掉幀火車與輸送帶物流

<img src="../assets/icons/pallet_packer.png" width="36" alt="托盤打包機"/> ➜ <img src="../assets/icons/bulk_pallet.png" width="36" alt="散裝料包托盤"/> ➜ <img src="../assets/icons/pallet_packer.png" width="36" alt="托盤解包機"/>

```mermaid
flowchart LR
    Src["礦區棧式／堆式保險庫"] -->|"64 批量溜槽 (64 或 512)"| P1["托盤打包機 [打包模式]\n(20 FE/t)"]
    P1 -->|"1 個散裝料包托盤 = 64 或 512 件"| Train["Create 輸送帶 / 動力臂 / 列車"]
    Train --> P2["托盤打包機 [解包模式]\n(20 FE/t)"]
    P2 -->|"64 批量溜槽"| Dst["主基地堆式保險庫"]
```

- **點解好用：** 原本需要 512 個掉落物或 8 格火車箱位，現在打包成 **1 個散裝料包托盤** 即可跨區運輸，將伺服器實體運算與用戶端掉幀幅度大減 **64–512 倍**。

---

## 三、 逐項完整圖鑑（全部 22 項物品 · 13 方塊 · 3 流體）

### 3.1 效能友善倉儲與物流組件（6 項）

#### <img src="../assets/icons/stack_vault.png" width="28" alt="棧式保險庫"/> 棧式保險庫（`stack_vault`）
- **定位與大白話：** **礦口卸料緩衝井**。底層為游程壓縮 LIFO 棧（`ArrayDeque`），嚴格 $O(1)$ 棧頂壓入／彈出、零槽位遍歷，對外僅暴露 2 個虛擬槽位。
- **合成配方：** ![棧式保險庫配方](../assets/recipes/crafting_stack_vault.png)
- **搭建與操作：** `1×1×1` 起即用（每格 `8,192` 容量），貼邊自動合併至最大 `3×3×16`（`1,179,648` 件）；空手右鍵查詢存量、游程段與棧頂物資。
- **零吞物與安全護欄：** 合併前先做只讀容量與游程段上限（`2,048`）預檢；拆塊時先無損遷移至存活成員，最後一塊自動將庫存封箱進方塊物品 `DataComponent`（放回地面自動還原，且若封箱體積超過 `32 KiB` 會主動攔截破壞，防止封包超限踢服）。

#### <img src="../assets/icons/heap_vault.png" width="28" alt="堆式保險庫"/> 堆式保險庫（`heap_vault`）
- **定位與大白話：** **防塞車智能總倉**。底層為 `Object2LongOpenHashMap`（上限 `1,024` 種物資）＋惰性優先堆。
- **合成配方：** ![堆式保險庫配方](../assets/recipes/crafting_heap_vault.png)
- **搭建與操作：** 自動合併至 `3×3×16`（每格 `8,192` 容量）。以 **工業調校扳手** 右鍵（或潛行空手右鍵）切換三檔模式：
  - `OFF` *（灰條）*：常規 $O(1)$ 直取。
  - `MAX` *（琥珀橙條）*：優先排出庫存**最多**的物資 —— 防止副產塞爆產線。
  - `MIN` *（青綠條）*：優先補給庫存**最緊缺**的物資 —— 確保稀缺試劑不斷供。
- **零吞物與安全護欄：** 同享預檢拒收、拆塊無損遷移、單方塊封箱還原（保留模式）及防封包踢服護欄。

#### <img src="../assets/icons/bulk_chute.png" width="28" alt="64 批量溜槽"/> 64 批量溜槽（`bulk_chute`）
- **定位與大白話：** **整組休眠管**。每次原子搬運 64 或 512 件物資；對接本模組容器以 `stateVersion` 近 0 ns 休眠，對接外部容器採 `1→2→4→8→20t` 指數退避；嚴格檢查區塊載入狀態，絕不跨區強載入。
- **合成配方：** ![64 批量溜槽配方](../assets/recipes/crafting_bulk_chute.png)
- **操作：** 支援六向放置（背面拉取、箭頭方向推出）。扳手右鍵切換 `64`/`512` 檔位；手持物品右鍵鎖定 1 件鬼影過濾（不消耗物品）；潛行空手清除過濾。

#### <img src="../assets/icons/bulk_pallet.png" width="28" alt="散裝料包托盤"/> 散裝料包托盤（`bulk_pallet`）
- **定位與大白話：** **工業貨櫃**。以 Minecraft 1.21.1 `DataComponentType` 單格封裝 64 或 512 件同類散料，讓 Create 輸送帶、動力臂與列車徹底順暢。
- **合成配方：** ![散裝料包托盤配方](../assets/recipes/crafting_bulk_pallet.png)
- **防套娃保護：** 嚴禁封裝其他散裝托盤、界伏盒、收納袋或帶庫存的保險庫。

#### <img src="../assets/icons/pallet_packer.png" width="28" alt="托盤打包機"/> 托盤打包／解包機（`pallet_packer`）
- **定位與大白話：** 無損打包或還原 **散裝料包托盤** 的單格機器。
- **合成配方：** ![托盤打包機配方](../assets/recipes/crafting_pallet_packer.png)
- **操作與耗能：** `20 FE/t`（每秒 1 次循環）；無電環境亦可透過 **紅石脈衝** 或 **空手右鍵** 手動觸發。扳手右鍵切換「打包／解包」，潛行＋扳手切換 `64`/`512` 規格。

#### <img src="../assets/icons/universal_bus_hatch.png" width="28" alt="通用匯流排介面"/> 通用匯流排介面（`universal_bus_hatch`）
- **定位與大白話：** 多方塊一體化 I/O 埠，單格整合大宗物品、標準物品、流體、FE 電力及 Mekanism 硫酸化學品輸入。
- **合成配方：** ![通用匯流排介面配方](../assets/recipes/crafting_universal_bus_hatch.png)
- **用法：** 替換重工業多方塊任意非控制器 **鉚接鋼外殼** 即可。預設每 `20 ticks`（1 秒）批次推送輸出物品與流體，並具零吞流體回滾保護。

---

### 3.2 五大重工業多方塊與三種結構件

> **建造貼士：** 放好控制器與外殼後，用 **工業調校扳手**（或空手）右鍵控制器：若未成型，聊天欄會直接講出缺失方塊的精確 `(x, y, z)` 座標與方塊名，同時於該處生成 **3D 粒子高亮**！成型後再右鍵會即時診斷唯一停機瓶頸（缺流體／缺料／缺電／輸出滿）。

#### <img src="../assets/icons/deep_crust_drill.png" width="28" alt="深層熱液鑽井塔"/> 深層熱液鑽井塔（`deep_crust_drill`）—— `3×3×7`
- **職責：** 消耗 `2,000 mB` 高壓鑽井泥漿與 `400 FE/t`（`5.0s`），泵出 `1,000 mB` **多金屬熱液礦漿**＋`4` 鵝卵石。建議部署於 `Y ≤ 16` 或 **地獄**（享 100% 滿產率，地獄額外附帶 `0.8%` 遠古殘骸碎屑機率；主世界 `Y > 16` 預設以 75% 產率運作）。
- **合成配方：** ![深層熱液鑽井塔配方](../assets/recipes/crafting_deep_crust_drill.png)
- **分層藍圖：** ![深層熱液鑽井塔藍圖](../assets/multiblocks/deep_crust_drill.png)

#### <img src="../assets/icons/froth_flotation_cell.png" width="28" alt="工業泡沫浮選槽"/> 工業泡沫浮選槽（`froth_flotation_cell`）—— `3×3×3`
- **職責：** 消耗 `1,000 mB` 熱液礦漿＋`500 mB` 水＋`1` 木炭（`250 FE/t`，`4.0s`），分離銅、鋅、錫、鉛、鋨、鐵、金粗礦及 `2` **矽酸鹽尾礦砂**。
- **合成配方：** ![工業泡沫浮選槽配方](../assets/recipes/crafting_froth_flotation_cell.png)
- **分層藍圖：** ![工業泡沫浮選槽藍圖](../assets/multiblocks/froth_flotation_cell.png)

#### <img src="../assets/icons/acid_leaching_column.png" width="28" alt="逆流酸浸塔"/> 逆流酸浸塔（`acid_leaching_column`）—— `3×3×6`
- **職責：** 消耗 `16` **矽酸鹽尾礦砂**（或凝灰岩）＋`500 mB` 酸劑（`600 FE/t`，`6.0s`），浸出粗鈾（`12%`）、微量鉛／鋨粉（各 `10%`）、`12` **脫酸石膏廢砂** 與 `325 mB` **稀酸濾液**（65% 循環回收）。支援 Mekanism 硫酸化學品獨立輸入緩衝槽（絕不與稀酸濾液副產混淆）或液體硫酸／稀酸濾液。
- **合成配方：** ![逆流酸浸塔配方](../assets/recipes/crafting_acid_leaching_column.png)
- **分層藍圖：** ![逆流酸浸塔藍圖](../assets/multiblocks/acid_leaching_column.png)

#### <img src="../assets/icons/hpht_press.png" width="28" alt="HPHT 壓機"/> HPHT 高溫高壓壓機（`hpht_press`）—— `3×3×4`
- **職責：** 消耗 `4` **高純壓縮石墨塊**（`2,000 FE/t`，`20.0s`），結晶產出 `1` **鑽石**＋`15%` **未結晶碳渣**。
- **合成配方：** ![HPHT 壓機配方](../assets/recipes/crafting_hpht_press.png)
- **分層藍圖：** ![HPHT 壓機藍圖](../assets/multiblocks/hpht_press.png)

#### <img src="../assets/icons/hydrothermal_autoclave.png" width="28" alt="水熱風化釜"/> 水熱風化釜（`hydrothermal_autoclave`）—— `3×3×3`
- **職責：** 閉合非金屬礦物與試劑循環：將 **脫酸石膏廢砂**／安山岩／凝灰岩轉回 **黏土塊**，合成 **紅石粉**、**螢光石粉**、**青金石**、**綠寶石**，並量產 **高壓鑽井泥漿** 與 **稀酸濾液**（`150–1,200 FE/t`）。
- **合成配方：** ![水熱風化釜配方](../assets/recipes/crafting_hydrothermal_autoclave.png)
- **分層藍圖：** ![水熱風化釜藍圖](../assets/multiblocks/hydrothermal_autoclave.png)

#### 三種通用結構件
- <img src="../assets/icons/riveted_steel_casing.png" width="24" alt="鉚接鋼外殼"/> **鉚接鋼外殼（`riveted_steel_casing`）**：五大重工業機器的基礎承壓外殼，外壁任意非控制器方塊均可替換為通用匯流排介面。
  ![鉚接鋼外殼配方](../assets/recipes/crafting_riveted_steel_casing.png)
- <img src="../assets/icons/industrial_steel_frame.png" width="24" alt="工業鋼構腳手架"/> **工業鋼構腳手架（`industrial_steel_frame`）**：透空承力鋼架，用於鑽井塔井架與 HPHT 壓機爐房。
  ![工業鋼構腳手架配方](../assets/recipes/crafting_industrial_steel_frame.png)
- <img src="../assets/icons/industrial_sight_glass.png" width="24" alt="工業物位視窗"/> **工業物位視窗（`industrial_sight_glass`）**：嵌於中層壁面，以 `0–4` 五檔顯示運作進度且零多餘同步。
  ![工業物位視窗配方](../assets/recipes/crafting_industrial_sight_glass.png)

---

### 3.3 極簡中間物、流體與工具（8 項）

- <img src="../assets/icons/drilling_mud_bucket.png" width="24" alt="高壓鑽井泥漿"/> **高壓鑽井泥漿（`drilling_mud` / `drilling_mud_bucket`）**：水＋2 黏土球＋沙配製（工作台或水熱風化釜），供給深層熱液鑽井塔。
- <img src="../assets/icons/polymetallic_slurry_bucket.png" width="24" alt="多金屬熱液礦漿"/> **多金屬熱液礦漿（`polymetallic_slurry` / `polymetallic_slurry_bucket`）**：鑽井塔主產物，泵入工業泡沫浮選槽分離粗礦。
- <img src="../assets/icons/weak_acid_filtrate_bucket.png" width="24" alt="稀酸濾液"/> **稀酸濾液（`weak_acid_filtrate` / `weak_acid_filtrate_bucket`）**：逆流酸浸塔 65% 循環回收副產，可直接回注酸浸輸入，或於水熱風化釜以水＋硫／火藥補充。
- <img src="../assets/icons/silicate_tailings.png" width="24" alt="矽酸鹽尾礦砂"/> **矽酸鹽尾礦砂（`silicate_tailings`）**：浮選副產（亦可用 4 凝灰岩合成 4 份），投入逆流酸浸塔提鈾。
- <img src="../assets/icons/spent_gypsum_sand.png" width="24" alt="脫酸石膏廢砂"/> **脫酸石膏廢砂（`spent_gypsum_sand`）**：酸浸尾料，送入水熱風化釜轉為黏土塊或合成白色混凝土粉末，零廢料不塞線。
- <img src="../assets/icons/compressed_graphite_block.png" width="24" alt="高純壓縮石墨塊"/> **高純壓縮石墨塊（`compressed_graphite_block`）**：由 4 煤炭塊、8 木炭＋黏土球或 4 未結晶碳渣合成，投入 HPHT 壓機合成鑽石。
- <img src="../assets/icons/carbon_slag.png" width="24" alt="未結晶碳渣"/> **未結晶碳渣（`carbon_slag`）**：HPHT 壓機 15% 副產，4 件可複壓回壓縮石墨塊，或作 1,600 ticks 熔爐燃料。
- <img src="../assets/icons/industrial_wrench.png" width="24" alt="工業調校扳手"/> **工業調校扳手（`industrial_wrench`）**：右鍵未成型控制器觸發 3D 粒子缺料指引；右鍵已成型控制器診斷瓶頸；右鍵堆式保險庫切換 `OFF/MAX/MIN`；右鍵 64 批量溜槽切換 `64/512`；右鍵打包機切換模式（潛行＋右鍵切規格）；潛行＋右鍵旋轉水平方向方塊。
  ![工業調校扳手配方](../assets/recipes/crafting_industrial_wrench.png)

---

## 四、 常見問題與排錯 FAQ

- **問：點解我個多方塊唔成型？**
  - 用 **工業調校扳手**（或空手）右鍵控制器，聊天欄會直接顯示缺失方塊的精確 `(x, y, z)` 座標與名稱，同時喺嗰格顯示 **3D 粒子高亮**！記住藍圖中標有 `+` 的中空內腔必須保持空氣。
- **問：多方塊已經成型，點解唔開工？**
  - 再右鍵一下控制器！機器會直接回報唯一停機瓶頸（缺邊種流體與現有／所需 mB、缺邊種物品、電力不足 FE/t、輸出已滿或嚴格模式高度限制）。
- **問：v0.1.0 支援 Create 應力（SU）直接驅動嗎？**
  - 暫未支援 —— `v0.1.0` 所有耗能機器均誠實採用純 **FE 電力** 供電（已移除不耗 SU 的偷讀轉速設計）。真正消耗 SU 的 Create 動力接入將留待後續版本引入正式 Create API 實現；而 Create 粗鋅產出與散裝托盤輸送帶／火車物流現已完全支援。
- **問：點樣對接 Mekanism 5 倍線同硫酸？**
  - 直接用 Mekanism 加壓管將硫酸化學氣體接入 **逆流酸浸塔** 的任意 **通用匯流排介面** 即可 —— 硫酸會進入專屬化學酸緩衝槽，絕不與副產 `weak_acid_filtrate` 混淆。浮選與酸浸產出的粗錫、粗鉛、粗鋨、粗鈾會自動對接 Mekanism 通用標籤。
- **問：點解系統攔截我拆走保險庫？**
  - 當保險庫塞滿大量帶有複雜自訂 NBT 的獨特物品，導致封箱資料量超過 `32 KiB` 時，系統會主動攔截破壞以防止伺服器封包超限踢服（Book Ban）。先用 **64 批量溜槽** 或 **散裝料包托盤** 抽走部分庫存即可安心拆除！一般幾十萬件大宗原礦封箱只有百餘位元組，隨時可直接拆走搬遷。
