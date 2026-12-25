[English](README.md) | [繁體中文（香港）](README.zh-HK.md) | [简体中文](README.zh-CN.md)

# Sustained Industry (`sustained_industry`) — v0.1.0 (Prerelease)

> **Strict-additive sustainable heavy industry & $O(1)$ CPU-friendly bulk logistics for Minecraft `1.21.1` (NeoForge) — standalone playable, seamlessly soft-integrated with Create, Mekanism, and JEI.**

[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-62B47A?style=flat-square)](#requirements--installation)
[![Loader](https://img.shields.io/badge/NeoForge-21.1.84+-E07A38?style=flat-square)](#requirements--installation)
[![Java](https://img.shields.io/badge/Java-21%2B%20(JDK%2025%20ready)-5382A1?style=flat-square)](#requirements--installation)
[![Contract](https://img.shields.io/badge/Strict%20Additive-Zero%20Overrides-3FA99C?style=flat-square)](#core-philosophy)

---

## Navigation

- 📖 **[Complete Player Guide (`docs/en/PLAYER_GUIDE.md`)](docs/en/PLAYER_GUIDE.md)** — Walkthrough, 3 copy-paste factory combos, layered multiblock blueprints, item-by-item encyclopedia & FAQ
- 📋 **[Full Recipe & Yield Reference (`docs/en/RECIPES.md`)](docs/en/RECIPES.md)** — Visual crafting grids, heavy machine recipe cards, probabilities & closed-loop math
- 📜 **[Changelog (`CHANGELOG.md`)](CHANGELOG.md)** | ⚖️ **[License (`LICENSE`)](LICENSE)**

---

## Core Philosophy

1. **Strict Additive Contract:** Never modifies, overrides, or deletes any vanilla, Create, or Mekanism recipe, loot table, or villager trade. All new content lives strictly under `sustained_industry:` and connects via standard NeoForge common tags (`c:raw_materials/*`, `c:dusts/*`, `c:ingots/*`, `c:sulfuric_acid`) and capabilities.
2. **$O(1)$ CPU-Friendly Bulk Logistics:** Large factories lag because of $O(N)$ thousand-slot array scans, per-tick pipe polling, and hundreds of loose item entities on belts. Sustained Industry solves this at the data-structure level:
   - **Stack Vault = Minehead Dump Buffer Well:** Run-length compressed LIFO stack (`ArrayDeque`) with zero slot scanning — just pour surges of raw ore in and pop from the top in $O(1)$.
   - **Heap Vault = Clog-Proof Smart Factory Hub:** Hash-indexed storage (`Object2LongOpenHashMap`) + lazy priority queue: switch to `MAX` to automatically drain whichever byproduct is piling up (stopping factory jams), or `MIN` to prioritize your scarcest reagent.
   - **2-Slot Virtual `IItemHandler`:** Both vaults expose only **2 virtual slots** to vanilla/Create/Mekanism automation instead of thousands.
   - **64-Chute = Batch Sleep Pipe:** Moves 64 or 512 items atomically, sleeps at near-0 ns via `stateVersion` between mod containers, and backs off `1→2→4→8→20 ticks` on external chests.
   - **Bulk Pallet = Industrial Shipping Container:** Packs 64 or 512 identical items into a single slot, cutting Create belt entities and train cargo interactions by **64×–512×**.
3. **Zero-Alt-Tab In-Game Guidance:** Includes a dedicated Vanilla Advancement Guide Tab (Logistics & Heavy Industry tracks), 3D particle missing-block highlights & exact bottleneck self-diagnosis via the Industrial Calibration Wrench, Shift tooltips, and JEI categories + Info pages.

---

## "I Want Infinite X → What Do I Build?"

| Your Goal | Production Chain to Build | Key Notes |
| --- | --- | --- |
| **Infinite Copper / Zinc / Tin / Lead / Osmium / Iron / Gold** | **Hydrothermal Autoclave** *(Drilling Mud)* → **Deep Crust Drill** (`3×3×7`) → **Froth Flotation Cell** (`3×3×3`) | Auto-resolves to Create Raw Zinc & Mekanism Raw Tin/Lead/Osmium when installed (plugs directly into Mekanism 5× ore processing). |
| **Infinite Raw Uranium** *(+ trace Lead/Osmium)* | **Froth Flotation Cell** *(Silicate Tailings)* → **Counter-Current Acid Leaching Column** (`3×3×6`) | Accepts Mekanism Chemical Sulfuric Acid (dedicated input buffer) OR built-in Weak Acid Filtrate; recovers 65% filtrate automatically. |
| **Infinite Diamonds** | Coal / Charcoal / Carbon Slag → **Compressed Graphite Block** → **HPHT Diamond Press** (`3×3×4`) | 4 Graphite Blocks + `2,000 FE/t` for 20s → 1 Diamond + 15% recyclable Carbon Slag. |
| **Infinite Clay / Redstone / Glowstone / Lapis / Emerald** | **Hydrothermal Weathering Autoclave** (`3×3×3`) | Converts Spent Gypsum Sand / Andesite / Tuff into Clay (closing Drilling Mud with zero waste) and synthesizes Redstone, Glowstone, Lapis & Emerald. |
| **Stop Factory MSPT / FPS Lag** | **Stack Vault** + **Heap Vault (`MAX`/`MIN`)** + **64-Chute** + **Pallet Packer & Bulk Pallet** + **Universal Bus Hatch** | Zero slot scanning, version-based sleep, 20-tick batch settlement, and 64×–512× belt/train entity compression. |

---

## Complete Content Overview

> **Registry Totals (1:1 with code):** **13 placeable blocks** · **3 fluids** · **22 registered items** (13 BlockItems + 6 standalone items/tool + 3 fluid buckets).

### 1. CPU-Friendly Storage & Logistics (6 Components)

| Icon | Name & Registry ID | Role & Plain-Language Analogy | Core Specs & Controls |
| :---: | --- | --- | --- |
| <img src="docs/assets/icons/stack_vault.png" width="32" alt="Stack Vault"/> | **Stack Vault**<br>`stack_vault` | **Minehead dump buffer well** — absorbs raw-ore surges in $O(1)$ LIFO | `1×1×1` → auto-merges up to `3×3×16` (`8,192` items/block, max `2,048` runs); lossless migration/boxing on break with Anti-Book-Ban guard |
| <img src="docs/assets/icons/heap_vault.png" width="32" alt="Heap Vault"/> | **Heap Vault**<br>`heap_vault` | **Clog-proof smart factory hub** — $O(1)$ keyed lookup + priority drain | `1×1×1` → `3×3×16` (`8,192` items/block, `1,024` types); Wrench cycles `OFF` (direct) / `MAX` (drain overflow) / `MIN` (supply scarcest) |
| <img src="docs/assets/icons/bulk_chute.png" width="32" alt="64-Chute"/> | **64-Chute**<br>`bulk_chute` | **Batch sleep pipe** — atomic bulk transfer with near-0 ns idle cost | 6-way placement; Wrench toggles `64`/`512` batch; right-click with item sets ghost filter (sneak empty hand clears) |
| <img src="docs/assets/icons/bulk_pallet.png" width="32" alt="Bulk Pallet"/> | **Bulk Pallet**<br>`bulk_pallet` | **Industrial shipping container** — 64 or 512 identical items in 1 slot | Cuts Create belt/train entity & slot traffic 64×–512×; strict anti-nesting guard (rejects pallets, shulkers, filled vaults) |
| <img src="docs/assets/icons/pallet_packer.png" width="32" alt="Pallet Packer"/> | **Pallet Packer / Unpacker**<br>`pallet_packer` | **Lossless container press** — packs & unpacks Bulk Pallets | `20 FE/t` (also works via redstone pulse or manual right-click without power); Wrench toggles Pack/Unpack, Sneak+Wrench toggles `64`/`512` |
| <img src="docs/assets/icons/universal_bus_hatch.png" width="32" alt="Universal Bus Hatch"/> | **Universal Bus Hatch**<br>`universal_bus_hatch` | **All-in-one multiblock I/O port** — ends 6-sided pipe spaghetti | Replaces any non-controller casing wall; exposes Bulk Item, Item, Fluid, FE Energy & Mekanism Sulfuric Acid; 20-tick batch settlement with fluid rollback |

### 2. Sustainable Heavy Industry Machines & Structure (5 Machines + 3 Structural Blocks)

| Icon | Name & Registry ID | Footprint | Industrial Role & Baseline Power |
| :---: | --- | :---: | --- |
| <img src="docs/assets/icons/deep_crust_drill.png" width="32" alt="Deep Crust Drill"/> | **Deep Crust Hydrothermal Drill**<br>`deep_crust_drill` | `3×3×7` | Pumps `1,000 mB` Polymetallic Slurry + `4` Cobblestone from `2,000 mB` Drilling Mud (`400 FE/t`, `5.0s`); 100% yield at `Y ≤ 16` or Nether (+ `0.8%` Ancient Debris in Nether) |
| <img src="docs/assets/icons/froth_flotation_cell.png" width="32" alt="Froth Flotation Cell"/> | **Industrial Froth Flotation Cell**<br>`froth_flotation_cell` | `3×3×3` | Separates Copper, Zinc, Tin, Lead, Osmium, Iron & Gold raw ores + `2` Silicate Tailings from Slurry + Water + Charcoal (`250 FE/t`, `4.0s`) |
| <img src="docs/assets/icons/acid_leaching_column.png" width="32" alt="Acid Leaching Column"/> | **Counter-Current Acid Leaching Column**<br>`acid_leaching_column` | `3×3×6` | Leaches Raw Uranium + trace Lead/Osmium + `12` Spent Gypsum Sand + `325 mB` Weak Acid Filtrate from `16` Tailings/Tuff + `500 mB` Acid (`600 FE/t`, `6.0s`) |
| <img src="docs/assets/icons/hpht_press.png" width="32" alt="HPHT Press"/> | **HPHT Diamond Press**<br>`hpht_press` | `3×3×4` | Crystallizes `4` Compressed Graphite Blocks into `1` Diamond + `15%` Carbon Slag (`2,000 FE/t`, `20.0s`) |
| <img src="docs/assets/icons/hydrothermal_autoclave.png" width="32" alt="Hydrothermal Autoclave"/> | **Hydrothermal Weathering Autoclave**<br>`hydrothermal_autoclave` | `3×3×3` | Synthesizes Clay (from Gypsum Sand/Andesite/Tuff), Redstone, Glowstone, Lapis, Emerald, Drilling Mud & Weak Acid Filtrate (`150–1,200 FE/t`) |
| <img src="docs/assets/icons/riveted_steel_casing.png" width="32" alt="Riveted Steel Casing"/> | **Riveted Steel Casing**<br>`riveted_steel_casing` | `1×1×1` | Pressure-rated structural wall for all 5 heavy multiblocks (replaceable with Universal Bus Hatches) |
| <img src="docs/assets/icons/industrial_steel_frame.png" width="32" alt="Industrial Steel Frame"/> | **Industrial Steel Frame**<br>`industrial_steel_frame` | `1×1×1` | Open truss derrick & gantry frame for the Deep Crust Drill and HPHT Diamond Press |
| <img src="docs/assets/icons/industrial_sight_glass.png" width="32" alt="Industrial Sight Glass"/> | **Industrial Sight Glass**<br>`industrial_sight_glass` | `1×1×1` | Reinforced process window displaying coarse `0–4` progress tiers with zero network spam |

### 3. Minimal Intermediates, Fluids & Tool (8 Entries)

| Icon | Name & Registry ID | Type | Closed-Loop Purpose |
| :---: | --- | :---: | --- |
| <img src="docs/assets/icons/drilling_mud_bucket.png" width="32" alt="Drilling Mud"/> | **High-Pressure Drilling Mud**<br>`drilling_mud` / `drilling_mud_bucket` | Fluid + Bucket | Water + Clay + Sand; fed into Deep Crust Drill |
| <img src="docs/assets/icons/polymetallic_slurry_bucket.png" width="32" alt="Polymetallic Slurry"/> | **Polymetallic Hydrothermal Slurry**<br>`polymetallic_slurry` / `polymetallic_slurry_bucket` | Fluid + Bucket | Output of Deep Crust Drill; separated in Froth Flotation Cell |
| <img src="docs/assets/icons/weak_acid_filtrate_bucket.png" width="32" alt="Weak Acid Filtrate"/> | **Weak Acid Filtrate**<br>`weak_acid_filtrate` / `weak_acid_filtrate_bucket` | Fluid + Bucket | 65% recycled acid byproduct of Acid Leaching Column; loops back into leaching or topped up in Autoclave |
| <img src="docs/assets/icons/silicate_tailings.png" width="32" alt="Silicate Tailings"/> | **Silicate Tailings**<br>`silicate_tailings` | Item | Flotation byproduct (or crafted from Tuff); leached for Uranium |
| <img src="docs/assets/icons/spent_gypsum_sand.png" width="32" alt="Spent Gypsum Sand"/> | **Spent Gypsum Sand**<br>`spent_gypsum_sand` | Item | Acid leaching byproduct; converted to Clay in Autoclave (closing Drilling Mud) or White Concrete Powder |
| <img src="docs/assets/icons/compressed_graphite_block.png" width="32" alt="Compressed Graphite Block"/> | **Compressed Graphite Block**<br>`compressed_graphite_block` | Item | Compacted from Coal Blocks, Charcoal, or Carbon Slag; HPHT Diamond feedstock |
| <img src="docs/assets/icons/carbon_slag.png" width="32" alt="Carbon Slag"/> | **Uncrystallized Carbon Slag**<br>`carbon_slag` | Item | 15% HPHT Press byproduct; re-compressed into Graphite (4→1) or burned as `1,600`-tick fuel |
| <img src="docs/assets/icons/industrial_wrench.png" width="32" alt="Industrial Wrench"/> | **Industrial Calibration Wrench**<br>`industrial_wrench` | Tool | Right-click unformed controller for 3D missing-block particles, formed controller for bottleneck diagnosis, or toggle Vault/Chute/Packer modes |

---

## Macro Sustainable Production Loop

```mermaid
flowchart LR
    Water["Water + Clay + Sand"] --> Autoclave["Hydrothermal Autoclave\n(3x3x3)"]
    Autoclave -->|"Drilling Mud"| Drill["Deep Crust Drill\n(3x3x7 @ Y<=16 / Nether)"]
    Drill -->|"Polymetallic Slurry"| Flotation["Froth Flotation Cell\n(3x3x3)"]
    Drill -->|"Cobblestone + Nether Debris"| StackV["Stack Vault\nO(1) Buffer"]
    Flotation -->|"Cu/Zn/Sn/Pb/Os/Fe/Au"| HeapV["Heap Vault\n(OFF / MAX / MIN)"]
    Flotation -->|"Silicate Tailings"| Acid["Acid Leaching Column\n(3x3x6)"]
    MekAcid["Mekanism Sulfuric Acid\n(Dedicated Buffer)"] -.-> Acid
    Acid -->|"65% Weak Acid Filtrate"| Acid
    Acid -->|"Raw Uranium + Trace Dust"| HeapV
    Acid -->|"Spent Gypsum Sand"| Autoclave
    Autoclave -->|"Clay / Redstone / Glowstone / Lapis / Emerald"| HeapV
    Carbon["Coal / Charcoal / Slag"] --> Graphite["Compressed Graphite Block"]
    Graphite --> HPHT["HPHT Diamond Press\n(3x3x4)"]
    HPHT -->|"Diamonds"| HeapV
    HPHT -.->|"15% Carbon Slag"| Carbon
```

---

## Configuration (`config/sustained_industry-common.toml`)

All 7 server/common balance and logistics knobs in `SustainedConfig.java`:

| Config Key | Section | Default | Range | Description |
| --- | --- | :---: | :---: | --- |
| `yieldMultiplier` | `[production]` | `1.0` | `0.1 – 16.0` | Global multiplier for machine item output yields |
| `energyMultiplier` | `[production]` | `1.0` | `0.1 – 16.0` | Global multiplier for machine FE/t energy consumption |
| `strictModeDisabledByDefault` | `[production]` | `true` | `true / false` | When `true`, Deep Crust Drill still works above `Y=16` in Overworld at 75% yield; when `false`, strictly requires `Y ≤ 16` or Nether |
| `chuteBaseBatchSize` | `[logistics]` | `64` | `1 – 512` | Standard atomic transfer batch size for the 64-Chute |
| `chuteMaxBatchSize` | `[logistics]` | `512` | `64 – 4096` | Bulk-mode atomic transfer batch size for the 64-Chute (wrench-toggled) |
| `universalBusIntervalTicks` | `[logistics]` | `20` | `1 – 200` | Output batch settlement interval (ticks) for Universal Bus Hatches (`20` = 1s) |
| `vaultCapacityPerBlock` | `[logistics]` | `8192` | `64 – 1048576` | Item capacity per Stack/Heap Vault block (`3×3×16` = `144 × 8,192 = 1,179,648` items) |

---

## Requirements & Installation

- **Minecraft:** `1.21.1`
- **Mod Loader:** NeoForge `21.1.84+`
- **Java:** `Java 21+` *(fully compatible with Java 25 for building & development; compiles Java 21 bytecode via `options.release = 21`)*
- **Optional (Recommended):** **Create**, **Mekanism**, **JEI**
  - *Honest Compatibility Note (`v0.1.0`):* In `v0.1.0`, all powered machines consume standard **Forge Energy (FE)** directly (we intentionally removed free-energy shaft reading). Genuine Stress-Unit (SU)-consuming Create kinetic power input is planned for a future release using Create's official API. Create Raw Zinc output resolution and Bulk Pallet belt/train logistics work seamlessly out of the box.

1. Download `sustained_industry-1.21.1-0.1.0.jar` from [GitHub Releases](https://github.com/DwwLSM/sustained-industry/releases).
2. Drop the `.jar` into your `.minecraft/mods/` folder and launch Minecraft `1.21.1` with NeoForge.

---

## License

Licensed under the **DwwLSM Personal Non-Commercial & No-Claude License**. See [`LICENSE`](LICENSE) for full terms.
