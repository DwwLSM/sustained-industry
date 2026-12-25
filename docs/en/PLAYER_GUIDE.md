[English](PLAYER_GUIDE.md) | [繁體中文（香港）](../zh-hk/PLAYER_GUIDE.md) | [简体中文](../zh-cn/PLAYER_GUIDE.md) · [← Back to README](../../README.md) · [Recipe Reference →](RECIPES.md)

# Sustained Industry — Complete Player Guide (v0.1.0)

> This guide covers every single block, machine, item, tool, and fluid in **Sustained Industry (`sustained_industry`)**, plus 3 copy-paste factory blueprints, layered multiblock diagrams, and troubleshooting tips. You can also follow the in-game **Sustained Industry** Advancement Tab without alt-tabbing!

---

## 1. Quickstart Progression Roadmap

1. **Early Logistics (Zero-Lag Foundation):**
   - Craft **Riveted Steel Casing**, an **Industrial Calibration Wrench**, and a **64-Chute**.
   - Build a `1×1×1` **Stack Vault** (auto-expands to `3×3×16` as your mine grows) and a **Heap Vault** (wrench right-click to switch `OFF / MAX / MIN`).
2. **Mid-Game Infinite Metals:**
   - Mix **Drilling Mud** (Water + Clay + Sand) and build a **Deep Crust Hydrothermal Drill** (`3×3×7`, ideally at `Y ≤ 16` or in the Nether) with **Universal Bus Hatches**.
   - Pipe **Polymetallic Hydrothermal Slurry** + Water + Charcoal into an **Industrial Froth Flotation Cell** (`3×3×3`) to separate Copper, Zinc, Tin, Lead, Osmium, Iron, Gold, and **Silicate Tailings**.
3. **Late-Game Closed-Loop Heavy Industry:**
   - Feed **Silicate Tailings** + Sulfuric Acid (or **Weak Acid Filtrate**) into a **Counter-Current Acid Leaching Column** (`3×3×6`) for Raw Uranium, trace Lead/Osmium, 65% acid recovery, and **Spent Gypsum Sand**.
   - Feed **Spent Gypsum Sand** into a **Hydrothermal Weathering Autoclave** (`3×3×3`) to produce Clay (closing the Drilling Mud loop!), plus Redstone, Glowstone, Lapis, and Emerald.
   - Compact Coal / Charcoal / Carbon Slag into **Compressed Graphite Blocks** and run the **HPHT Diamond Press** (`3×3×4`) for renewable Diamonds.

---

## 2. Three Copy-Paste Minimal Factory Combos

### Combo A — Lag-Free Mining Line

<img src="../assets/icons/deep_crust_drill.png" width="36" alt="Drill"/> ➜ <img src="../assets/icons/stack_vault.png" width="36" alt="Stack Vault"/> ➜ <img src="../assets/icons/bulk_chute.png" width="36" alt="64-Chute"/> ➜ <img src="../assets/icons/froth_flotation_cell.png" width="36" alt="Flotation"/>

```mermaid
flowchart LR
    D["Deep Crust Drill\n(3x3x7 + Universal Bus)"] -->|"Cobblestone + Ore Surges"| S["Stack Vault\n(Minehead Buffer Well)"]
    D -->|"Polymetallic Slurry (Fluid Pipe)"| F["Froth Flotation Cell\n(3x3x3 + Universal Bus)"]
    S -->|"64-Chute (stateVersion O(1) sleep)"| C["Crusher / Storage / Flotation Feed"]
```

- **Why it works:** The Drill dumps Cobblestone bursts into the **Stack Vault** via its Universal Bus Hatch; the **64-Chute** pulls 64 or 512 items at once and sleeps at near-0 ns whenever idle. Zero entity buildup, zero slot scanning.

### Combo B — Clog-Proof Byproduct Line

<img src="../assets/icons/froth_flotation_cell.png" width="36" alt="Flotation"/> ➜ <img src="../assets/icons/heap_vault.png" width="36" alt="Heap Vault"/> ➜ <img src="../assets/icons/acid_leaching_column.png" width="36" alt="Acid Column"/>

```mermaid
flowchart LR
    F["Froth Flotation Cell\n(7 Raw Ores + Silicate Tailings)"] -->|"Universal Bus"| H["Heap Vault [MAX Mode]\n(Drains Most Abundant First)"]
    H -->|"64-Chute (Filter: Silicate Tailings)"| A["Acid Leaching Column\n(3x3x6 -> Uranium + Gypsum)"]
    H -->|"64-Chute (Unfiltered -> MAX Overflow)"| Smelt["Mekanism 5x / Create Smeltery"]
```

- **Why it works:** Multi-output flotation always generates uneven ore ratios. Switching the **Heap Vault** to `MAX` mode guarantees the highest-stockpile item is drained first — your flotation line can **never deadlock** on overflowing copper or tailings!

### Combo C — Lag-Free Create Train & Belt Logistics

<img src="../assets/icons/pallet_packer.png" width="36" alt="Packer"/> ➜ <img src="../assets/icons/bulk_pallet.png" width="36" alt="Bulk Pallet"/> ➜ <img src="../assets/icons/pallet_packer.png" width="36" alt="Unpacker"/>

```mermaid
flowchart LR
    Src["Minehead Stack/Heap Vault"] -->|"64-Chute (64 or 512)"| P1["Pallet Packer [PACK]\n(20 FE/t)"]
    P1 -->|"1 Bulk Pallet = 64 or 512 items"| Train["Create Belt / Mechanical Arm / Train"]
    Train --> P2["Pallet Packer [UNPACK]\n(20 FE/t)"]
    P2 -->|"64-Chute"| Dst["Main Base Heap Vault"]
```

- **Why it works:** Instead of 512 loose items crawling down belts or filling 8 train cargo slots, a single **Bulk Pallet** carries all 512 items in 1 slot — slashing server entity ticks and client FPS drops by **64×–512×**.

---

## 3. Complete Item-by-Item Encyclopedia (All 22 Items · 13 Blocks · 3 Fluids)

### 3.1 Storage & Bulk Logistics (6 Components)

#### <img src="../assets/icons/stack_vault.png" width="28" alt="Stack Vault"/> Stack Vault (`stack_vault`)
- **What it is / Pain point solved:** Your **Minehead Dump Buffer Well**. Backed by a run-length compressed LIFO stack (`ArrayDeque`), it handles massive raw-ore surges in strict $O(1)$ time with zero slot iteration and exposes only 2 virtual slots to external mods.
- **Crafting:** ![Stack Vault Recipe](../assets/recipes/crafting_stack_vault.png)
- **Setup & Controls:** Works immediately as `1×1×1` (`8,192` items/block) and auto-merges into any valid cuboid up to `3×3×16` (`1,179,648` items). Right-click to view fill %, run count, volume, and top item.
- **Zero-Loss Safety:** Merge preflight checks capacity and run limits (`maxRuns = 2,048`) before merging; breaking a block migrates items to surviving members first, and the last block boxes remaining items into its `DataComponent` (restored automatically on placement; oversized payloads > `32 KiB` block breaking cleanly to prevent packet kicks).

#### <img src="../assets/icons/heap_vault.png" width="28" alt="Heap Vault"/> Heap Vault (`heap_vault`)
- **What it is / Pain point solved:** Your **Clog-Proof Smart Factory Hub**. Backed by `Object2LongOpenHashMap` (up to `1,024` item types) + lazy priority heap.
- **Crafting:** ![Heap Vault Recipe](../assets/recipes/crafting_heap_vault.png)
- **Setup & Controls:** Auto-merges up to `3×3×16` (`8,192` items/block). Right-click with an **Industrial Calibration Wrench** (or Sneak + empty hand) to cycle:
  - `OFF` *(Grey bar)*: Standard $O(1)$ direct storage.
  - `MAX` *(Amber-Orange bar)*: Always outputs the **most abundant** item first — prevents byproduct clogs!
  - `MIN` *(Teal bar)*: Always outputs the **scarcest** item first — prioritizes starving reagents!
- **Zero-Loss Safety:** Identical preflight merge protection, break-first migration, unified single-drop boxing, and Anti-Book-Ban packet guard as the Stack Vault (preserves your selected `OFF/MAX/MIN` mode!).

#### <img src="../assets/icons/bulk_chute.png" width="28" alt="64-Chute"/> 64-Chute (`bulk_chute`)
- **What it is / Pain point solved:** Your **Batch Sleep Pipe**. Eliminates per-tick hopper/pipe lag by moving 64 or 512 items atomically and sleeping via `stateVersion` between Sustained Industry containers (or `1→2→4→8→20t` exponential backoff on external chests). Never force-loads unloaded chunks.
- **Crafting:** ![64-Chute Recipe](../assets/recipes/crafting_bulk_chute.png)
- **Controls:** Place in any of 6 directions (pulls from rear, pushes toward arrow face). Wrench right-click toggles `64` / `512` batch size; right-click with any item locks a 1-item **ghost filter** (non-consumable); Sneak + empty hand clears filter.

#### <img src="../assets/icons/bulk_pallet.png" width="28" alt="Bulk Pallet"/> Bulk Pallet (`bulk_pallet`)
- **What it is / Pain point solved:** Your **Industrial Shipping Container**. Stores `64` or `512` identical items inside a single unstackable item via Minecraft 1.21.1 `DataComponentType`.
- **Crafting:** ![Bulk Pallet Recipe](../assets/recipes/crafting_bulk_pallet.png)
- **Anti-Nesting:** Strictly forbids packing other Bulk Pallets, Shulker Boxes, Bundles, or non-empty boxed Vaults.

#### <img src="../assets/icons/pallet_packer.png" width="28" alt="Pallet Packer"/> Pallet Packer / Unpacker (`pallet_packer`)
- **What it is / Pain point solved:** Losslessly packs 64 or 512 identical bulk items into a **Bulk Pallet**, or unpacks filled pallets back into bulk buffers.
- **Crafting:** ![Pallet Packer Recipe](../assets/recipes/crafting_pallet_packer.png)
- **Controls & Power:** Runs at `20 FE/t` (1 cycle/second), AND also operates without power via a **redstone rising-edge pulse** or **empty-hand right-click**. Wrench right-click toggles `PACK / UNPACK`; Sneak + Wrench toggles `64 / 512` batch size.

#### <img src="../assets/icons/universal_bus_hatch.png" width="28" alt="Universal Bus Hatch"/> Universal Bus Hatch (`universal_bus_hatch`)
- **What it is / Pain point solved:** One-port multiblock hub replacing 6-sided pipe spaghetti. Exposes Bulk Items (`IBulkItemHandler`), Standard Items, Fluids, FE Energy, and soft Mekanism Chemical Sulfuric Acid on a single casing face.
- **Crafting:** ![Universal Bus Hatch Recipe](../assets/recipes/crafting_universal_bus_hatch.png)
- **Usage:** Place in any non-controller **Riveted Steel Casing** slot on a heavy multiblock. Automatically pushes output items and output fluids every `20 ticks` (with lossless fluid rollback if a neighbor partially rejects). Right-click to inspect linked machine status.

---

### 3.2 Heavy Multiblock Machines & Structural Blocks (5 Machines + 3 Structural)

> **Building Tip:** After placing the controller and structure blocks, right-click the controller with an **Industrial Calibration Wrench** (or empty hand). If anything is missing, chat prints the exact `(x, y, z)` and expected block name AND spawns **3D particles** right at the missing spot! Once formed, right-clicking diagnoses the exact stalling bottleneck (missing fluid/item/FE/full output).

#### <img src="../assets/icons/deep_crust_drill.png" width="28" alt="Deep Crust Drill"/> Deep Crust Hydrothermal Drill (`deep_crust_drill`) — `3×3×7`
- **Role:** Extracts **Polymetallic Hydrothermal Slurry** (`1,000 mB`) + **Cobblestone** (`×4`) from **Drilling Mud** (`2,000 mB`) at `400 FE/t` (`5.0s`). Best deployed at `Y ≤ 16` or in the **Nether** (100% yield + `0.8%` Ancient Debris bonus in Nether; above `Y=16` in Overworld runs at 75% yield by default).
- **Crafting:** ![Deep Crust Drill Recipe](../assets/recipes/crafting_deep_crust_drill.png)
- **Layered Blueprint:** ![Deep Crust Drill Blueprint](../assets/multiblocks/deep_crust_drill.png)

#### <img src="../assets/icons/froth_flotation_cell.png" width="28" alt="Froth Flotation Cell"/> Industrial Froth Flotation Cell (`froth_flotation_cell`) — `3×3×3`
- **Role:** Separates `1,000 mB` Polymetallic Slurry + `500 mB` Water + `1` Charcoal into Copper, Zinc, Tin, Lead, Osmium, Iron & Gold raw ores + `2` **Silicate Tailings** at `250 FE/t` (`4.0s`).
- **Crafting:** ![Froth Flotation Cell Recipe](../assets/recipes/crafting_froth_flotation_cell.png)
- **Layered Blueprint:** ![Froth Flotation Cell Blueprint](../assets/multiblocks/froth_flotation_cell.png)

#### <img src="../assets/icons/acid_leaching_column.png" width="28" alt="Acid Leaching Column"/> Counter-Current Acid Leaching Column (`acid_leaching_column`) — `3×3×6`
- **Role:** Leaches `16` **Silicate Tailings** (or Tuff) + `500 mB` Acid Reagent into Raw Uranium (`12%`), trace Lead/Osmium dust (`10%` each), `12` **Spent Gypsum Sand**, and `325 mB` **Weak Acid Filtrate** (65% recovery!) at `600 FE/t` (`6.0s`). Accepts Mekanism Sulfuric Acid in a dedicated chemical reagent buffer (never conflated with byproduct filtrate) OR liquid Sulfuric Acid / Weak Acid Filtrate.
- **Crafting:** ![Acid Leaching Column Recipe](../assets/recipes/crafting_acid_leaching_column.png)
- **Layered Blueprint:** ![Acid Leaching Column Blueprint](../assets/multiblocks/acid_leaching_column.png)

#### <img src="../assets/icons/hpht_press.png" width="28" alt="HPHT Press"/> HPHT Diamond Press (`hpht_press`) — `3×3×4`
- **Role:** Crystallizes `4` **Compressed Graphite Blocks** into `1` **Diamond** + `15%` **Uncrystallized Carbon Slag** at `2,000 FE/t` (`20.0s`).
- **Crafting:** ![HPHT Press Recipe](../assets/recipes/crafting_hpht_press.png)
- **Layered Blueprint:** ![HPHT Press Blueprint](../assets/multiblocks/hpht_press.png)

#### <img src="../assets/icons/hydrothermal_autoclave.png" width="28" alt="Hydrothermal Autoclave"/> Hydrothermal Weathering Autoclave (`hydrothermal_autoclave`) — `3×3×3`
- **Role:** Closes non-metal mineral & reagent loops: converts **Spent Gypsum Sand**/Andesite/Tuff into **Clay**, synthesizes **Redstone**, **Glowstone**, **Lapis Lazuli**, and **Emerald**, and mass-produces **Drilling Mud** and **Weak Acid Filtrate** (`150–1,200 FE/t`).
- **Crafting:** ![Hydrothermal Autoclave Recipe](../assets/recipes/crafting_hydrothermal_autoclave.png)
- **Layered Blueprint:** ![Hydrothermal Autoclave Blueprint](../assets/multiblocks/hydrothermal_autoclave.png)

#### Structural Blocks
- <img src="../assets/icons/riveted_steel_casing.png" width="24" alt="Casing"/> **Riveted Steel Casing (`riveted_steel_casing`)**: Primary pressure wall for all 5 heavy multiblocks; any non-controller wall casing can be swapped for a Universal Bus Hatch.
  ![Riveted Steel Casing Recipe](../assets/recipes/crafting_riveted_steel_casing.png)
- <img src="../assets/icons/industrial_steel_frame.png" width="24" alt="Frame"/> **Industrial Steel Frame (`industrial_steel_frame`)**: Open structural truss for the Drill derrick and HPHT Press upper gantry.
  ![Industrial Steel Frame Recipe](../assets/recipes/crafting_industrial_steel_frame.png)
- <img src="../assets/icons/industrial_sight_glass.png" width="24" alt="Sight Glass"/> **Industrial Sight Glass (`industrial_sight_glass`)**: Mid-wall progress gauge displaying coarse `0–4` levels with zero network spam.
  ![Industrial Sight Glass Recipe](../assets/recipes/crafting_industrial_sight_glass.png)

---

### 3.3 Minimal Intermediates, Fluids & Tool (8 Entries)

- <img src="../assets/icons/drilling_mud_bucket.png" width="24" alt="Drilling Mud"/> **High-Pressure Drilling Mud (`drilling_mud` / `drilling_mud_bucket`)**: Water + 2 Clay Balls + Sand (crafting or Autoclave). Feeds the Deep Crust Drill.
- <img src="../assets/icons/polymetallic_slurry_bucket.png" width="24" alt="Polymetallic Slurry"/> **Polymetallic Hydrothermal Slurry (`polymetallic_slurry` / `polymetallic_slurry_bucket`)**: Main output of the Deep Crust Drill; piped into the Froth Flotation Cell.
- <img src="../assets/icons/weak_acid_filtrate_bucket.png" width="24" alt="Weak Acid Filtrate"/> **Weak Acid Filtrate (`weak_acid_filtrate` / `weak_acid_filtrate_bucket`)**: 65% recycled acid byproduct from the Acid Leaching Column; loop straight back into leaching input or craft/replenish from Water + Sulfur/Gunpowder in the Autoclave.
- <img src="../assets/icons/silicate_tailings.png" width="24" alt="Silicate Tailings"/> **Silicate Tailings (`silicate_tailings`)**: Flotation byproduct (also craftable 4 Tuff → 4 Tailings); fed into the Acid Leaching Column.
- <img src="../assets/icons/spent_gypsum_sand.png" width="24" alt="Spent Gypsum Sand"/> **Spent Gypsum Sand (`spent_gypsum_sand`)**: Acid leaching byproduct; feed into the Autoclave for Clay Blocks or craft into White Concrete Powder.
- <img src="../assets/icons/compressed_graphite_block.png" width="24" alt="Compressed Graphite Block"/> **Compressed Graphite Block (`compressed_graphite_block`)**: Crafted from 4 Coal Blocks, 8 Charcoal + Clay Ball, or 4 Carbon Slag; feedstock for the HPHT Diamond Press.
- <img src="../assets/icons/carbon_slag.png" width="24" alt="Carbon Slag"/> **Uncrystallized Carbon Slag (`carbon_slag`)**: 15% HPHT byproduct; re-compress 4→1 back into Compressed Graphite Block or burn as 1,600-tick fuel.
- <img src="../assets/icons/industrial_wrench.png" width="24" alt="Industrial Wrench"/> **Industrial Calibration Wrench (`industrial_wrench`)**: Right-click unformed controllers for 3D missing-block particle guides, formed controllers for bottleneck diagnosis, Heap Vaults for `OFF/MAX/MIN`, 64-Chutes for `64/512`, Pallet Packers for `PACK/UNPACK` (Sneak+Wrench for `64/512`), and Sneak+Right-click to rotate horizontal blocks.
  ![Industrial Wrench Recipe](../assets/recipes/crafting_industrial_wrench.png)

---

## 4. Troubleshooting & FAQ

- **Q: Why isn't my multiblock forming?**
  - Right-click the controller with an **Industrial Calibration Wrench** (or empty hand). You will get the exact missing `(x, y, z)` coordinate, expected block name, and bright 3D particles marking that exact block! Make sure the interior air chamber (`+` in the blueprint) is actually empty air.
- **Q: My multiblock is formed, why isn't it running?**
  - Right-click the formed controller! It automatically prints the exact single bottleneck (missing fluid + current/needed mB, missing item + count, insufficient FE/t, full output tank/buffer, or `Y > 16` strict depth gate).
- **Q: Does v0.1.0 accept Create rotational Stress Units (SU)?**
  - Not yet — in `v0.1.0`, all powered machines consume standard **Forge Energy (FE)** cleanly (we intentionally removed free-energy shaft reading). Genuine SU-consuming Create kinetic support is planned for a future release using Create's official API. Create Raw Zinc output resolution and Bulk Pallet belt/train logistics work seamlessly today.
- **Q: How do I connect Mekanism 5× ore processing & Sulfuric Acid?**
  - Pipe Mekanism Sulfuric Acid chemical gas directly into any **Universal Bus Hatch** (or controller) on the **Acid Leaching Column** using Pressurized Tubes — it fills a dedicated chemical acid reagent buffer without polluting the `weak_acid_filtrate` byproduct tank. All Flotation/Leaching raw ores automatically resolve to Mekanism tags (`c:raw_materials/tin`, `lead`, `osmium`, `uranium`) when Mekanism is installed.
- **Q: Why did the game block me from breaking my Vault?**
  - If a Vault holds hundreds of distinct complex NBT-tagged items whose boxed `DataComponent` exceeds `32 KiB`, Sustained Industry blocks the break to protect you from Minecraft network packet kicks ("Book Ban"). Simply attach a **64-Chute** or **Bulk Pallet** line to drain some items first! Normal bulk stacks of millions of ores are tiny (< 200 bytes) and box safely.
