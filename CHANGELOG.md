# Changelog — Sustained Industry (`sustained_industry`)

All notable changes to this project are documented in this file.

## [1.0.0] - 2026-12-25 (Minecraft 1.21.1 / NeoForge 21.1.84)

### Added — CPU-Friendly Storage & Bulk Logistics (6 Components)
- **Stack Vault (`stack_vault`):** Auto-merging cuboid multiblock (`1×1×1` up to `3×3×16`) backed by an $O(1)$ run-length compressed LIFO `ArrayDeque<StackEntry>` (`maxRuns = 2048`), Create-inspired dark riveted steel + brass visual with 5-tier amber fill gauge.
- **Heap Vault (`heap_vault`):** Auto-merging cuboid multiblock (`1×1×1` up to `3×3×16`) backed by `Object2LongOpenHashMap<ItemKey>` (`maxUniqueTypes = 1024`) + lazy priority queue supporting `OFF`, `MAX` (drain overflow), and `MIN` (supply scarcest) modes with automatic `4×` stale-node compaction.
- **2-Slot Virtual `IItemHandler` Adapter:** Exposes only 2 virtual slots (Slot 0 extract preview, Slot 1 constant empty insert slot) to eliminate $O(N)$ linear slot scans by vanilla, Create, and Mekanism automation.
- **64-Chute (`bulk_chute`):** 6-way directional atomic 64 / 512 batch conduit with `IBulkItemHandler` `stateVersion` O(1) sleep fast-path, `1→2→4→8→20 ticks` exponential backoff for external inventories, loaded-chunk guard, and 1-item ghost filter.
- **Bulk Pallet (`bulk_pallet`) & Pallet Packer (`pallet_packer`):** Unstackable 1.21.1 `DataComponentType` bulk pallet carrying 64 or 512 identical items (strict anti-nesting guard) with dual Pack/Unpack machine (20 FE/t + no-FE redstone/manual fallback).
- **Universal Bus Hatch (`universal_bus_hatch`):** Unified single-block multiblock I/O port exposing Bulk Item, Standard Item, Fluid, Energy, and soft Mekanism Chemical capabilities with 20-tick batch settlement.

### Added — Sustainable Heavy Industry Machines & Structure (5 Machines + 3 Structural Blocks)
- **Deep Crust Hydrothermal Drill (`deep_crust_drill`, `3×3×7`):** Pumps Polymetallic Hydrothermal Slurry + Cobblestone from Drilling Mud (plus rare Nether Ancient Debris bonus); supports Create rotational kinetic power conversion.
- **Industrial Froth Flotation Cell (`froth_flotation_cell`, `3×3×3`):** Separates Copper, Zinc, Tin, Lead, Osmium, Iron, and Gold raw ores via soft tag resolution + Silicate Tailings.
- **Counter-Current Acid Leaching Column (`acid_leaching_column`, `3×3×6`):** Extracts Raw Uranium and trace Lead/Osmium dust from Silicate Tailings/Tuff with 65% Weak Acid Filtrate recovery; accepts both Mekanism Sulfuric Acid (Chemical or Fluid) and built-in Weak Acid Filtrate.
- **HPHT Diamond Press (`hpht_press`, `3×3×4`):** Crystallizes Compressed Graphite Blocks into Diamonds at 2000 FE/t with 15% recyclable Carbon Slag.
- **Hydrothermal Weathering Autoclave (`hydrothermal_autoclave`, `3×3×3`):** Synthesizes Clay (closing Gypsum waste back to Drilling Mud), Redstone, Glowstone, Lapis Lazuli, Emerald, Drilling Mud, and Weak Acid Filtrate.
- **Structural Blocks:** `riveted_steel_casing`, `industrial_steel_frame`, and 5-level `industrial_sight_glass`.
- **Smart Multiblock Diagnostics:** Right-clicking any controller pinpoints missing blocks with exact `(x, y, z)` coordinates, block names, and flame/end-rod particles.

### Added — Minimal Intermediates, Fluids & Tool (8 Entries)
- Fluids + Buckets: `drilling_mud`, `polymetallic_slurry`, `weak_acid_filtrate`.
- Items & Tool: `silicate_tailings`, `spent_gypsum_sand`, `compressed_graphite_block`, `carbon_slag` (1600-tick fuel), `industrial_wrench`.

### Added — Integrations, Polish & Verification
- **Strict Additive Contract:** Zero overrides to vanilla, Create, or Mekanism recipes, loot tables, or villager trades.
- **Soft Integrations:** Create Kinetic SU → FE bridge, Mekanism Chemical Sulfuric Acid handler proxy, and full JEI 5-category recipe plugin.
- **Bilingual Localization (`zh_cn` & `en_us`):** 101 synchronized translation keys with 1-line summaries and Shift-expanded industrial specifications on every item and block.
- **Automated Verification:** 100,000-op JUnit fuzz conservation tests for `StackVaultStorage`, `HeapVaultStorage`, `VaultItemHandlerAdapter`, recipe closed-loop tests, and 100% asset/model/texture/lang/loot audit.
