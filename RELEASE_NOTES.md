# Sustained Industry v1.0.0 — 《可持续发展》（Minecraft 1.21.1 NeoForge）

**严格只加不改（Strict Additive）** 的可持续重工业产线与 **$O(1)$ CPU 友好型大宗物流**扩展模组首个正式版本！

---

## 核心亮点 / Highlights

* **全资源可持续工业闭环 / Realistic Sustainable Resource Loops**
  * **深层热液钻井塔 (`3×3×7`)** → **工业泡沫浮选槽 (`3×3×3`)** → **逆流酸浸塔 (`3×3×6`)** → **水热风化釜 (`3×3×3`)** → **HPHT 高温高压压机 (`3×3×4`)**。
  * 优雅闭环产出铜、锌、锡、铅、锇、铀、铁、金、钻石、红石、荧石、青金石、绿宝石与黏土；65% 酸液回收 + 石膏废砂回流黏土，零废料堵塞。
* **$O(1)$ 零卡顿超大型仓储与物流 / Lag-Free Bulk Logistics**
  * **栈式保险库 (`Stack Vault`)** 与 **堆式保险库 (`Heap Vault`, OFF/MAX/MIN)**：沿用 Create 保险箱经典铆接锻铁+黄铜美学，`1×1×1` 自动合并至 `3×3×16`，对外仅暴露 2 槽位虚拟接口。
  * **64 原子溜槽 (`64-Chute`)**：64 / 512 原子批量传输 + `stateVersion` 零开销休眠 + 指数退避。
  * **散装料包托盘 (`Bulk Pallet`)** & **打包机**：将 Create 传送带与机械臂交互缩减 64~512 倍。
  * **通用总线接口 (`Universal Bus Hatch`)**：单格集成大宗物品、流体、FE 能量与 Mekanism 化学品。
* **无痛软依赖联动 / Seamless Soft Compatibility**
  * 独立可运行，安装 **Create** 自动支持应力供能与粗锌直出；安装 **Mekanism** 自动支持硫酸化学品管道直连与锡/铅/锇/铀直通 5 倍线；安装 **JEI** 自动展示 5 大机器配方。
* **开箱即用的人类可读性 / Human-First UX**
  * 全部 22 项内容自带中英双语、按住 `Shift` 详细规格提示、多方块缺料精准坐标与粒子定位。

## 安装要求 / Requirements
- **Minecraft:** `1.21.1`
- **NeoForge:** `21.1.84+`
- **Java:** `21`
- **Optional (Recommended):** Create, Mekanism, JEI

## 完整玩家手册 / Documentation
- 📖 [完整中文玩家游玩手册 (`docs/PLAYER_GUIDE.md`)](https://github.com/DwwLSM/sustained-industry/blob/main/docs/PLAYER_GUIDE.md)
- 📋 [全配方与产率速查表 (`docs/RECIPES.md`)](https://github.com/DwwLSM/sustained-industry/blob/main/docs/RECIPES.md)
- 📜 [完整更新日志 (`CHANGELOG.md`)](https://github.com/DwwLSM/sustained-industry/blob/main/CHANGELOG.md)

## 验证门禁 / Verification Summary
- ✅ `gradlew test` — 100,000 次随机 Push/Pop/Mode 切换/模拟回滚模糊测试 100% 守恒通过
- ✅ `scripts/verify_assets.py` — 13 方块 / 3 流体 / 22 物品 / 69 模型 / 67 PNG / 33 配方 / 101 双语词条 100% 绿灯
- ✅ `gradlew build` — 成功构建 `sustained_industry-1.21.1-1.0.0.jar`
