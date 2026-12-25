# 可持续发展（Sustained Industry）

> **Minecraft 1.21.1 · NeoForge · Java 21**
> 一款面向中后期超大型重工业工厂的**严格只加不改（Strict Additive）**可持续矿产产线与 **$O(1)$ CPU 友好型大宗物流**扩展模组；独立可运行，软依赖无缝联动 **Create（机械动力）**、**Mekanism（通用机械）** 与 **JEI**。

---

## 核心特性亮点

1. **严格只加不改（Strict Additive Contract）**
   - 绝不覆盖、修改或删除原版、Create、Mekanism 的任何既有配方、战利品表与村民交易。
   - 所有新增工艺注册在 `sustained_industry:` 命名空间下，通过 NeoForge 通用标签（`c:raw_materials/*`、`c:dusts/*`、`c:sulfuric_acid` 等）自动产出对应模组的原矿/粗矿，直通 Mekanism 5 倍产线与 Create 粉碎轮。
2. **贴近现实地质与化工逻辑的全资源可持续闭环**
   - 从 **深层热液钻井塔（3×3×7）** 抽取多金属热液矿浆 → **工业泡沫浮选槽（3×3×3）** 分离铜、锌、锡、铅、锇、铁、金粗矿与尾矿砂 → **逆流酸浸塔（3×3×6）** 提铀并 65% 回收稀酸 → **水热风化釜（3×3×3）** 将石膏废砂还原为黏土并合成红石/荧石/青金石/绿宝石 → **HPHT 高温高压压机（3×3×4）** 将高纯压缩石墨结晶为钻石。
   - 零“单方块印钞机”、零副产垃圾死循环：每一个中间产物和废料都有清晰闭环去向。
3. **$O(1)$ 零卡顿超大型工业仓储与物流**
   - **栈式保险库（Stack Vault）**：游程压缩 LIFO 栈（`ArrayDeque<StackEntry>`），`1×1×1` 起自动合并至 `3×3×16`，专治钻井塔与粉碎轮爆量粗矿吞吐。
   - **堆式保险库（Heap Vault）**：`Object2LongOpenHashMap` + 惰性优先堆，支持 `OFF`（直取）/ `MAX`（优先泄洪防堵）/ `MIN`（优先补货最紧缺项）三档模式。
   - **2 槽位虚拟接口**：对外向原版/Create/Mekanism 仅暴露 2 个槽位，彻底终结上千槽位线性遍历导致的 MSPT 暴涨。
   - **64 原子溜槽（64-Chute）**：每次 64 / 512 原子批量传输，同模组走 `stateVersion` 版本号对比休眠（闲置近 0 ns），接外部容器采用 `1→2→4→8→20 ticks` 指数退避。
   - **散装料包托盘（Bulk Pallet）**：将 64 / 512 个同类散料压成 1 个钢带托盘，使 Create 传送带、机械臂与列车货车实体和交互开销骤降 64~512 倍。
4. **极高可读性与零猜谜体验**
   - 全部 22 个方块/物品/流体均配齐中英双语、游戏内按住 `Shift` 详细规格提示、多方块控制器右键**精确缺失方块坐标与火焰粒子定位**，以及完整的 **JEI** 五大机器配方分类。

---

## 工厂全流程架构总图

```mermaid
flowchart LR
    W["水 + 黏土/沙子"] -->|水热风化釜 / 合成| MUD["高压钻井泥浆"]
    MUD -->|2000 mB + 400 FE/t 或 Create 应力| DRILL["深层热液钻井塔 (3x3x7)"]
    DRILL -->|1000 mB| SLURRY["多金属热液矿浆"]
    DRILL --> COBBLE["圆石 / 下界远古残骸"]
    SLURRY -->|"+ 水 + 木炭"| FLOT["工业泡沫浮选槽 (3x3x3)"]
    FLOT -->|直通 Mekanism 5倍线| ORES["铜 / 锌 / 锡 / 铅 / 锇 / 铁 / 金粗矿"]
    FLOT --> TAIL["硅酸盐尾矿砂"]
    TAIL -->|"+ 硫酸 / 稀酸滤液"| ACID["逆流酸浸塔 (3x3x6)"]
    ACID --> URAN["粗铀 + 微量铅/锇粉"]
    ACID -->|65% 循环回收| FILTRATE["稀酸滤液"]
    FILTRATE --> ACID
    ACID --> GYPSUM["脱酸石膏废砂"]
    GYPSUM -->|零废料回流| AUTO["水热风化釜 (3x3x3)"]
    AUTO --> CLAY["黏土块 → 回流配制钻井泥浆"]
    AUTO --> NONMETALS["红石 / 荧石 / 青金石 / 绿宝石"]
    COAL["煤炭 / 木炭 / 碳渣"] --> GRAPH["高纯压缩石墨块"]
    GRAPH -->|"4块 + 2000 FE/t"| HPHT["HPHT 高温高压压机 (3x3x4)"]
    HPHT --> DIA["钻石 + 15% 可回炉碳渣"]
```

```text
[水 + 黏土] ──▶ 钻井泥浆 ──▶ [深层热液钻井塔 3×3×7] ──▶ 热液矿浆 ──▶ [泡沫浮选槽 3×3×3]
     ▲                                                                       │
     │                                                          ┌────────────┴────────────┐
     │                                                          ▼                         ▼
  黏土块 ◀── [水热风化釜 3×3×3] ◀── 脱酸石膏废砂 ◀── [逆流酸浸塔 3×3×6] ◀── 硅酸盐尾矿砂   多金属粗矿
               (兼产红石/荧石/青金石/绿宝石)            │ (65% 稀酸滤液循环)              (铜锌锡铅锇铁金)
                                                        ▼
                                                   粗铀 + 铅/锇粉

  [煤炭 / 木炭] ──▶ 高纯压缩石墨块 ──▶ [HPHT 高温高压压机 3×3×4] ──▶ 工业钻石 + 碳渣(回炉循环)
```

---

## 安装与环境要求

| 项目 | 要求 |
| --- | --- |
| **Minecraft** | `1.21.1` |
| **加载器** | NeoForge `21.1.84` 或更高 `21.1.x` 版本 |
| **Java** | Java `21` |
| **可选软依赖（推荐）** | **Create**（动力应力直连 & 托盘传送带联动）、**Mekanism**（硫酸化学品管道直连 & 5 倍矿处理）、**JEI**（游戏内按 R/U 查阅全部 5 台机器配方） |

### 安装步骤

1. 从 [GitHub Releases](https://github.com/DwwLSM/sustained-industry/releases) 下载 `sustained_industry-1.21.1-1.0.0.jar`。
2. 将 JAR 文件放入 Minecraft 客户端与服务端的 `mods/` 文件夹。
3. 启动游戏即可游玩；配置文件位于 `config/sustained_industry-common.toml`，可随时微调全局产率、能耗与溜槽批量上限。

---

## 玩家文档导航

* 📖 **[完整玩家游玩手册（docs/PLAYER_GUIDE.md）](docs/PLAYER_GUIDE.md)** — 保姆级中文全图鉴：从前期物流到后期全自动闭环、全部 22 项新增内容逐条说明、5 座多方块逐层 ASCII 搭建图纸、扳手操作键位与排错 FAQ。
* 📋 **[全配方与产率速查表（docs/RECIPES.md）](docs/RECIPES.md)** — 全部工作台合成配方、机器加工输入/输出/概率/耗时/能耗一览表与产线配比参考。
* 📝 **[更新日志（CHANGELOG.md）](CHANGELOG.md)** — `v1.0.0` 完整变更记录与模组联动说明。
* ⚖️ **[开源协议（LICENSE）](LICENSE)** — DwwLSM Personal Non-Commercial & No-Claude License。

---

## 开发者构建与验证

```bash
# 重新生成全部 16x16 程序化像素贴图、模型、BlockState 与战利品表
python scripts/generate_assets.py

# 重新生成全部严格只加不改 JSON 配方与标签
python scripts/generate_recipes.py

# 运行 6 项资产与配方完整性自动审计
python scripts/verify_assets.py

# 运行 JUnit 单元测试（含 100,000 次随机模糊守恒测试）并打包 Release JAR
./gradlew test build
```
