[English](RECIPES.md) | [繁體中文（香港）](../zh-hk/RECIPES.md) | [简体中文](../zh-cn/RECIPES.md) · [← Back to README](../../README.md) · [Player Guide →](PLAYER_GUIDE.md)

# Sustained Industry — Full Recipe & Yield Reference (v0.1.0)

> All 33 recipes live strictly under `data/sustained_industry/recipe/` (Minecraft 1.21.1 singular path). Zero vanilla, Create, or Mekanism recipes are ever modified or overridden.

---

## 1. Heavy Industry Machine Recipes (11 Recipes across 5 Machines)

### Deep Crust Hydrothermal Drill (`3×3×7`)

| Recipe | Visual Card | Inputs | Outputs | Time & Power |
| --- | --- | --- | --- | --- |
| **Hydrothermal Extraction** | ![Hydrothermal Extraction](../assets/recipes/machine_deep_crust_drill_hydrothermal_extraction.png) | `2,000 mB` Drilling Mud | `1,000 mB` Polymetallic Slurry + `4` Cobblestone (+ `0.8%` Ancient Debris in Nether) | `100 ticks` (`5.0s`) · `400 FE/t` |

### Industrial Froth Flotation Cell (`3×3×3`)

| Recipe | Visual Card | Inputs | Outputs | Time & Power |
| --- | --- | --- | --- | --- |
| **Polymetallic Separation** | ![Polymetallic Separation](../assets/recipes/machine_froth_flotation_cell_polymetallic_separation.png) | `1,000 mB` Polymetallic Slurry + `500 mB` Water + `1` `#flotation_reagents` (Charcoal / Charcoal Dust) | Raw Copper `85%`, Raw Zinc `70%`, Raw Tin `60%`, Raw Lead `55%`, Raw Osmium `45%`, Raw Iron `40%`, Raw Gold `15%` *(tag-resolved)* + `2` Silicate Tailings | `80 ticks` (`4.0s`) · `250 FE/t` |

### Counter-Current Acid Leaching Column (`3×3×6`)

| Recipe | Visual Card | Inputs | Outputs | Time & Power |
| --- | --- | --- | --- | --- |
| **Tailings Uranium Leach** | ![Tailings Uranium Leach](../assets/recipes/machine_acid_leaching_column_tailings_uranium_leach.png) | `16` `#leachable_tailings` (Silicate Tailings / Tuff) + `500 mB` Sulfuric Acid *(Mekanism Chemical buffer or liquid)* / Weak Acid Filtrate | Raw Uranium `12%`, Lead Dust `10%`, Osmium Dust `10%` *(tag-resolved)* + `12` Spent Gypsum Sand + `325 mB` Weak Acid Filtrate *(65% recovery)* | `120 ticks` (`6.0s`) · `600 FE/t` |

### HPHT Diamond Press (`3×3×4`)

| Recipe | Visual Card | Inputs | Outputs | Time & Power |
| --- | --- | --- | --- | --- |
| **Diamond Crystallization** | ![Diamond Crystallization](../assets/recipes/machine_hpht_press_diamond_crystallization.png) | `4` Compressed Graphite Blocks | `1` Diamond + `15%` Uncrystallized Carbon Slag | `400 ticks` (`20.0s`) · `2,000 FE/t` |

### Hydrothermal Weathering Autoclave (`3×3×3`)

| Recipe | Visual Card | Inputs | Outputs | Time & Power |
| --- | --- | --- | --- | --- |
| **Clay Weathering** | ![Clay Weathering](../assets/recipes/machine_hydrothermal_autoclave_clay_weathering.png) | `4` `#weatherable_minerals` (Spent Gypsum Sand / Andesite / Tuff) + `1,000 mB` Water | `4` Clay Blocks | `60 ticks` (`3.0s`) · `300 FE/t` |
| **Redstone Synthesis** | ![Redstone Synthesis](../assets/recipes/machine_hydrothermal_autoclave_redstone_synthesis.png) | `2` Nether Quartz + `1` Copper Ingot + `1` Iron Nugget + `500 mB` Water | `4` Redstone Dust | `80 ticks` (`4.0s`) · `450 FE/t` |
| **Glowstone Synthesis** | ![Glowstone Synthesis](../assets/recipes/machine_hydrothermal_autoclave_glowstone_synthesis.png) | `2` Nether Quartz + `1` `#sulfur_reagents` + `2` Gold Nuggets + `500 mB` Water | `4` Glowstone Dust | `80 ticks` (`4.0s`) · `450 FE/t` |
| **Lapis Synthesis** | ![Lapis Synthesis](../assets/recipes/machine_hydrothermal_autoclave_lapis_synthesis.png) | `2` Clay Balls + `1` `#sulfur_reagents` + `1` Nether Quartz + `500 mB` Water | `4` Lapis Lazuli | `100 ticks` (`5.0s`) · `450 FE/t` |
| **Emerald Synthesis** | ![Emerald Synthesis](../assets/recipes/machine_hydrothermal_autoclave_emerald_synthesis.png) | `4` Nether Quartz + `2` Copper Ingots + `2` Clay Balls + `1,000 mB` Water | `1` Emerald | `200 ticks` (`10.0s`) · `1,200 FE/t` |
| **Drilling Mud Mixing** | ![Drilling Mud Mixing](../assets/recipes/machine_hydrothermal_autoclave_drilling_mud_mixing.png) | `2` Clay Balls + `1` Sand + `1,000 mB` Water | `1,000 mB` Drilling Mud | `40 ticks` (`2.0s`) · `150 FE/t` |
| **Acid Reconcentration** | ![Acid Reconcentration](../assets/recipes/machine_hydrothermal_autoclave_acid_reconcentration.png) | `1` `#sulfur_reagents` (Gunpowder / Sulfur Dust) + `1,000 mB` Water | `1,000 mB` Weak Acid Filtrate | `80 ticks` (`4.0s`) · `300 FE/t` |

---

## 2. Crafting Table Recipes (22 Recipes)

### Storage, Logistics & Tool

| Output | Grid | Output | Grid |
| --- | --- | --- | --- |
| **Stack Vault** (`×2`) | ![Stack Vault](../assets/recipes/crafting_stack_vault.png) | **Heap Vault** (`×2`) | ![Heap Vault](../assets/recipes/crafting_heap_vault.png) |
| **64-Chute** (`×2`) | ![64-Chute](../assets/recipes/crafting_bulk_chute.png) | **Bulk Pallet** (`×4`) | ![Bulk Pallet](../assets/recipes/crafting_bulk_pallet.png) |
| **Pallet Packer** (`×1`) | ![Pallet Packer](../assets/recipes/crafting_pallet_packer.png) | **Universal Bus Hatch** (`×2`) | ![Universal Bus Hatch](../assets/recipes/crafting_universal_bus_hatch.png) |
| **Industrial Wrench** (`×1`) | ![Industrial Wrench](../assets/recipes/crafting_industrial_wrench.png) | | |

### Structural Blocks & Heavy Machine Controllers

| Output | Grid | Output | Grid |
| --- | --- | --- | --- |
| **Riveted Steel Casing** (`×4`) | ![Riveted Steel Casing](../assets/recipes/crafting_riveted_steel_casing.png) | **Industrial Steel Frame** (`×4`) | ![Industrial Steel Frame](../assets/recipes/crafting_industrial_steel_frame.png) |
| **Industrial Sight Glass** (`×4`) | ![Industrial Sight Glass](../assets/recipes/crafting_industrial_sight_glass.png) | **Deep Crust Drill** (`×1`) | ![Deep Crust Drill](../assets/recipes/crafting_deep_crust_drill.png) |
| **Froth Flotation Cell** (`×1`) | ![Froth Flotation Cell](../assets/recipes/crafting_froth_flotation_cell.png) | **Acid Leaching Column** (`×1`) | ![Acid Leaching Column](../assets/recipes/crafting_acid_leaching_column.png) |
| **HPHT Diamond Press** (`×1`) | ![HPHT Press](../assets/recipes/crafting_hpht_press.png) | **Hydrothermal Autoclave** (`×1`) | ![Hydrothermal Autoclave](../assets/recipes/crafting_hydrothermal_autoclave.png) |

### Intermediates & Closed-Loop Conversions

| Output | Grid | Output | Grid |
| --- | --- | --- | --- |
| **Drilling Mud Bucket** (`×1`) | ![Drilling Mud Bucket](../assets/recipes/crafting_drilling_mud_bucket.png) | **Weak Acid Filtrate Bucket** (`×1`) | ![Weak Acid Starter](../assets/recipes/crafting_weak_acid_filtrate_starter.png) |
| **Compressed Graphite** *(Coal Blocks, `×2`)* | ![Graphite from Coal](../assets/recipes/crafting_compressed_graphite_from_coal_blocks.png) | **Compressed Graphite** *(Charcoal, `×1`)* | ![Graphite from Charcoal](../assets/recipes/crafting_compressed_graphite_from_charcoal.png) |
| **Compressed Graphite** *(Carbon Slag, `×1`)* | ![Graphite from Slag](../assets/recipes/crafting_compressed_graphite_from_slag.png) | **Silicate Tailings** *(Tuff, `×4`)* | ![Tailings from Tuff](../assets/recipes/crafting_silicate_tailings_from_tuff.png) |
| **White Concrete Powder** *(Gypsum, `×8`)* | ![Concrete from Gypsum](../assets/recipes/crafting_white_concrete_powder_from_gypsum.png) | | |
