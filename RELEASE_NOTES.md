# Sustained Industry `v0.1.0` (Prerelease) — Minecraft `1.21.1` NeoForge

**Sustained Industry (`sustained_industry`)** is a **strict-additive** sustainable heavy industry and **$O(1)$ CPU-friendly bulk logistics** mod for Minecraft `1.21.1` (NeoForge) — standalone playable with seamless soft integration for **Create**, **Mekanism**, and **JEI**.

> **Prerelease Notice:** This is the initial `v0.1.0` prerelease baseline built with full P0/P1 conservation hardening, zero-alt-tab in-game guidance, and trilingual visual documentation.

---

## Highlights (English)

- **CPU-Friendly Bulk Logistics (6 Components):**
  - **Stack Vault (`stack_vault`)** — Minehead dump buffer well (`1×1×1` → `3×3×16`, $O(1)$ run-length LIFO `ArrayDeque`, 2-slot virtual `IItemHandler`).
  - **Heap Vault (`heap_vault`)** — Clog-proof smart factory hub (`1×1×1` → `3×3×16`, $O(1)$ hash map + lazy `OFF / MAX / MIN` priority modes).
  - **Zero-Loss Safeguards:** Read-only merge preflight checks, break-first lossless migration, single-drop `copy_components` DataComponent boxing with automatic placement restore, anti-nesting protection, and a `32 KiB` Anti-Book-Ban packet-size break guard.
  - **64-Chute (`bulk_chute`)** — 6-way atomic `64`/`512` batch pipe with `stateVersion` near-0 ns sleep and `1→2→4→8→20t` exponential backoff.
  - **Bulk Pallet (`bulk_pallet`) & Pallet Packer (`pallet_packer`)** — Packs `64` or `512` identical items into one slot (`20 FE/t` or redstone/manual fallback), cutting Create belt/train entity traffic by 64×–512×.
  - **Universal Bus Hatch (`universal_bus_hatch`)** — Single-port multiblock I/O for Bulk Items, Items, Fluids (with lossless rollback), FE Energy, and Mekanism Chemical Sulfuric Acid.
- **Sustainable Heavy Industry (5 Multiblocks + 3 Structural Blocks + 8 Intermediates/Fluids/Tool):**
  - **Deep Crust Hydrothermal Drill (`3×3×7`)** → **Industrial Froth Flotation Cell (`3×3×3`)** → **Counter-Current Acid Leaching Column (`3×3×6`, 65% acid loop + dedicated Mekanism chemical acid input buffer)** → **Hydrothermal Weathering Autoclave (`3×3×3`)** → **HPHT Diamond Press (`3×3×4`)**.
  - Closes sustainable loops for Copper, Zinc, Tin, Lead, Osmium, Uranium, Iron, Gold, Diamonds, Redstone, Glowstone, Lapis Lazuli, Emerald, and Clay — with zero overrides to vanilla, Create, or Mekanism.
- **Zero-Alt-Tab In-Game Guidance:**
  - Dedicated Vanilla **Advancement Guide Tab** (Logistics & Heavy Industry tracks), 3D particle missing-block highlights & exact bottleneck self-diagnosis via the **Industrial Calibration Wrench**, plain-language Shift tooltips, JEI categories + Info pages, and 100%-aligned `en_us` / `zh_hk` / `zh_cn` localization.

## Known Limitations (`v0.1.0`)
- **Power System:** All powered machines in `v0.1.0` consume standard **Forge Energy (FE)** directly. Genuine Stress-Unit (SU)-consuming Create kinetic power input is planned for a future release using Create's official API (Create Raw Zinc output resolution and Bulk Pallet belt/train transport work out of the box today).

## Requirements
- **Minecraft:** `1.21.1` · **NeoForge:** `21.1.84+` · **Java:** `21+` *(build toolchain fully compatible with Java 25)*
- **Optional (Recommended):** Create, Mekanism, JEI

## Documentation
- 🇬🇧 **[English README](https://github.com/DwwLSM/sustained-industry/blob/main/README.md)** · **[Player Guide](https://github.com/DwwLSM/sustained-industry/blob/main/docs/en/PLAYER_GUIDE.md)** · **[Recipes](https://github.com/DwwLSM/sustained-industry/blob/main/docs/en/RECIPES.md)**
- 🇭🇰 **[繁體中文（香港）README](https://github.com/DwwLSM/sustained-industry/blob/main/README.zh-HK.md)** · **[玩家手冊](https://github.com/DwwLSM/sustained-industry/blob/main/docs/zh-hk/PLAYER_GUIDE.md)** · **[全配方速查表](https://github.com/DwwLSM/sustained-industry/blob/main/docs/zh-hk/RECIPES.md)**
- 🇨🇳 **[简体中文 README](https://github.com/DwwLSM/sustained-industry/blob/main/README.zh-CN.md)** · **[玩家手册](https://github.com/DwwLSM/sustained-industry/blob/main/docs/zh-cn/PLAYER_GUIDE.md)** · **[全配方速查表](https://github.com/DwwLSM/sustained-industry/blob/main/docs/zh-cn/RECIPES.md)**

---

### 繁體中文（香港）摘要
- **嚴格只加不改（`v0.1.0` 預覽版）：** 零覆蓋原版、Create 與 Mekanism；包含 6 大 $O(1)$ 零卡頓物流組件（棧式／堆式保險庫、64 批量溜槽、散裝托盤、打包機、通用匯流排介面）、5 座重工業多方塊、3 種結構件及 8 項極簡中間物／流體／工具。
- **全面零吞物與體驗升級：** 保險庫合併只讀預檢、拆塊優先無損遷移、單方塊 `copy_components` 封箱零刷方塊＋`32 KiB` 防封包踢服護欄；內建原版進度攻略分頁、扳手 3D 粒子缺料高亮與唯一停機瓶頸自診斷，及地道港繁 `zh_hk.json`。
- **已知限制：** `v0.1.0` 統一採用純 FE 電力供電，真正消耗應力（SU）的 Create 動力支援留待後續版本引入官方 Create API 實現。

### 简体中文摘要
- **严格只加不改（`v0.1.0` 预览版）：** 零覆盖原版、Create 与 Mekanism；包含 6 大 $O(1)$ 零卡顿物流组件（栈式/堆式保险库、64 批量溜槽、散装托盘、打包机、通用总线接口）、5 座重工业多方块、3 种结构件与 8 项极简中间物/流体/工具。
- **全面零吞物与体验升级：** 保险库合并只读预检、拆块优先无损迁移、单方块 `copy_components` 封箱防刷方块＋`32 KiB` 防封包踢服护栏；内置原版进度攻略分页、扳手 3D 粒子缺料高亮与唯一停机瓶颈自诊断，以及完整英/港繁/简中三语与像素风图文手册。
- **已知限制：** `v0.1.0` 统一采用纯 FE 电力供电，真正消耗应力（SU）的 Create 动力接入留待后续版本引入官方 Create API 实现。
