# Changelog — Sustained Industry (`sustained_industry`)

All notable changes to this project are documented in this file.

## [0.1.0] - 2026-12-25 (Prerelease · Minecraft 1.21.1 / NeoForge 21.1.84)

### Toolchain & Compatibility
- **Java 21+ (compatible with Java 25):** Migrated build toolchain to Gradle `9.1.0` + `net.neoforged.moddev` `2.0.151` with `options.release = 21` (removed hardcoded `JavaLanguageVersion.of(21)` lock).
- **Strict Additive Contract:** Zero modifications, overrides, or deletions to vanilla, Create, or Mekanism recipes, loot tables, or villager trades. Strictly adheres to Minecraft `1.21.1` singular data directories (`recipe/`, `loot_table/`, `advancement/`, `tags/item/`).

### Added — CPU-Friendly Storage & Bulk Logistics (6 Components)
- **Stack Vault (`stack_vault`):** Auto-merging cuboid multiblock (`1×1×1` up to `3×3×16`) backed by an $O(1)$ run-length compressed LIFO `ArrayDeque<StackEntry>` (`maxRuns = 2,048`), Create-inspired dark riveted steel + brass visual with 5-tier amber fill gauge.
- **Heap Vault (`heap_vault`):** Auto-merging cuboid multiblock (`1×1×1` up to `3×3×16`) backed by `Object2LongOpenHashMap<ItemKey>` (`maxUniqueTypes = 1,024`) + lazy priority queue supporting `OFF`, `MAX` (drain overflow), and `MIN` (supply scarcest) modes with automatic `4×` stale-node compaction.
- **Zero-Loss Vault Safeguards:** Read-only preflight merge validation (capacity, `maxRuns`, `maxUniqueTypes`), break-first lossless migration & maximal cuboid partitioning, unified single-drop `minecraft:copy_components` DataComponent boxing (`sustained_industry:vault_contents`) with placement restoration, anti-nesting guard, and a `32 KiB` Anti-Book-Ban packet-size break guard.
- **2-Slot Virtual `IItemHandler` Adapter:** Exposes only 2 virtual slots (Slot 0 extract preview, Slot 1 constant empty insert slot) to eliminate $O(N)$ linear slot scans by external mods.
- **64-Chute (`bulk_chute`):** 6-way directional atomic `64`/`512` batch conduit with `IBulkItemHandler` `stateVersion` O(1) sleep fast-path, `1→2→4→8→20 ticks` exponential backoff for external inventories, loaded-chunk guard, and 1-item ghost filter.
- **Bulk Pallet (`bulk_pallet`) & Pallet Packer (`pallet_packer`):** Unstackable 1.21.1 `DataComponentType` bulk pallet carrying `64` or `512` identical items (strict anti-nesting guard rejecting pallets, shulkers, bundles, and boxed vaults) with dual Pack/Unpack machine (`20 FE/t` + no-FE redstone/manual fallback and lossless FE persistence).
- **Universal Bus Hatch (`universal_bus_hatch`):** Unified single-block multiblock I/O port exposing Bulk Item, Standard Item, Fluid (with simulate-first + execute-remainder rollback), FE Energy, and soft Mekanism Chemical Sulfuric Acid capabilities with 20-tick batch settlement.

### Added — Sustainable Heavy Industry Machines & Structure (5 Machines + 3 Structural Blocks)
- **Deep Crust Hydrothermal Drill (`deep_crust_drill`, `3×3×7`):** Pumps Polymetallic Hydrothermal Slurry + Cobblestone from Drilling Mud at `400 FE/t` (plus rare Nether Ancient Debris bonus; pure FE power in `v0.1.0`).
- **Industrial Froth Flotation Cell (`froth_flotation_cell`, `3×3×3`):** Separates Copper, Zinc, Tin, Lead, Osmium, Iron, and Gold raw ores via soft tag resolution + Silicate Tailings.
- **Counter-Current Acid Leaching Column (`acid_leaching_column`, `3×3×6`):** Extracts Raw Uranium and trace Lead/Osmium dust from Silicate Tailings/Tuff with 65% Weak Acid Filtrate recovery; buffers Mekanism Chemical Sulfuric Acid cleanly in a dedicated reagent buffer strictly separated from byproduct filtrate.
- **HPHT Diamond Press (`hpht_press`, `3×3×4`):** Crystallizes Compressed Graphite Blocks into Diamonds at `2,000 FE/t` with 15% recyclable Carbon Slag.
- **Hydrothermal Weathering Autoclave (`hydrothermal_autoclave`, `3×3×3`):** Synthesizes Clay (closing Gypsum waste back to Drilling Mud), Redstone, Glowstone, Lapis Lazuli, Emerald, Drilling Mud, and Weak Acid Filtrate.
- **Structural Blocks:** `riveted_steel_casing`, `industrial_steel_frame`, and 5-level `industrial_sight_glass`.
- **Persistence & Capacity Hardening:** Lossless `RestorableEnergyStorage` save/load restoration (no `maxReceive` truncation), 128-unique-output-type room guard, and immediate chunk-reload structure/bus rebinding.

### Added — Zero-Alt-Tab In-Game UX, Trilingual Docs & Verification
- **Vanilla Advancement Guide Tab (`data/sustained_industry/advancement/`):** 11 guided advancements split into parallel Logistics and Heavy Industry tracks.
- **3D Particle Missing-Block Highlights & Self-Diagnosis:** Wrench/hand right-click highlights missing blocks with server-safe 3D particles (`FLAME`, `END_ROD`, `ELECTRIC_SPARK`) and reports exact single stalling bottlenecks once formed.
- **Trilingual Localization (`en_us`, `zh_hk`, `zh_cn`):** 100% key-aligned English, idiomatic Hong Kong Traditional Chinese, and Simplified Chinese across all items, tooltips, advancements, JEI categories/Info pages, and diagnostics.
- **Symmetric Trilingual Docs + Data-Driven Pixel-Sharp Visuals (`docs/assets/`):** Automated Pillow (`NEAREST`) rendering of 2.5D icons, 3×3 crafting grids, machine recipe cards, and layered multiblock blueprints shared by `README.md` / `README.zh-HK.md` / `README.zh-CN.md` and `docs/{en,zh-hk,zh-cn}/`.
- **Automated Verification:** 16 JUnit tests (100,000-op fuzz conservation, real JSON tag closed-loop validation, P0/P1 vault/bus/energy/anti-book-ban regression suite) + full asset, trilingual parity, doc image, and Markdown link verification.
