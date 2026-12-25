# Development Plan — Sustained Industry (`sustained_industry`)

- **Target:** Minecraft `1.21.1` / NeoForge `21.1.84` / Java `21`
- **Repository:** `https://github.com/DwwLSM/sustained-industry`
- **Core Discipline:** Strict Additive Contract, Four-Part Contract Comments (`Purpose`, `Invariants`, `Boundaries`, `Side Effects`), $\pi$ time-boxing & $\pi(t)$ complexity convergence.

---

## Milestones

### M0: Project Foundation & Anchor (`done`)
- [x] `LICENSE` (DwwLSM Personal Non-Commercial & No-Claude License)
- [x] `plan.md` initialized
- [x] Gradle 8.10.2 wrapper + NeoForge 1.21.1 `net.neoforged.moddev` (`2.0.78`) + JEI API (`19.21.0.247`)
- [x] `META-INF/neoforge.mods.toml`, `SustainedIndustry.java`, `SustainedConfig.java`, all registries
- [x] **Exit Gate:** `./gradlew compileJava` passed cleanly

### M1: CPU-Friendly Storage & Logistics Kernel (`done`)
- [x] `ItemKey` (immutable pre-hashed key, `CONTAINER`/`BUNDLE_CONTENTS` nesting guard)
- [x] `IBulkItemHandler` custom NeoForge `BlockCapability`
- [x] `StackVaultStorage` (`ArrayDeque<StackEntry>`, `maxRuns = 2048`, $O(1)$ LIFO)
- [x] `HeapVaultStorage` (`Object2LongOpenHashMap` + lazy `PriorityQueue` for `OFF`/`MAX`/`MIN`, `maxUniqueTypes = 1024`, `4×` compaction)
- [x] `VaultItemHandlerAdapter` (2-slot virtual view)
- [x] `StackVaultBlock` & `HeapVaultBlock` (auto-merging cuboid multiblock up to `3×3×16`, fill_level `0..4`, zero-spam sync)
- [x] `BulkChuteBlock` & `BulkChuteBlockEntity` (64/512 atomic batch, `stateVersion` fast-path sleep, `1->2->4->8->20` backoff, ghost filter, loaded-chunk guard)
- [x] `BulkPalletItem` (`DataComponentType` `(ItemKey, count)`, anti-nesting) + `PalletPackerBlock` (dual mode, 20 FE/t + manual/redstone fallback)
- [x] `UniversalBusHatchBlock` (Item + BulkItem + Fluid + Energy + soft Mekanism Chemical, 20-tick batch settlement)

### M2: Sustainable Heavy Industry Machines & Data Recipes (`done`)
- [x] Multiblock structure validator (`MultiblockPattern`) with exact missing-block coordinates + flame/end-rod particle highlight
- [x] 3 Structural blocks: `riveted_steel_casing`, `industrial_steel_frame`, `industrial_sight_glass`
- [x] 5 Heavy machines: `deep_crust_drill` (`3×3×7`), `froth_flotation_cell` (`3×3×3`), `acid_leaching_column` (`3×3×6`), `hpht_press` (`3×3×4`), `hydrothermal_autoclave` (`3×3×3`)
- [x] 3 Fluids + buckets: `drilling_mud`, `polymetallic_slurry`, `weak_acid_filtrate`
- [x] 5 Items/Tools: `silicate_tailings`, `spent_gypsum_sand`, `compressed_graphite_block`, `carbon_slag`, `industrial_wrench`
- [x] 33 strict-additive data-driven JSON recipes (`data/sustained_industry/recipe/`) + soft tag resolution (`minecraft -> create -> mekanism -> sustained_industry`)
- [x] Soft compat bridges (`compat/create`, `compat/mekanism`, `compat/jei`)

### M3: Procedural Assets & In-Game Polish (`done`)
- [x] `scripts/generate_assets.py` (67 procedural 16×16 PNGs, 69 models, 16 blockstates, 13 loot tables)
- [x] `zh_cn.json` & `en_us.json` (101 synchronized keys, Shift tooltips, multiblock diagnostics)
- [x] `scripts/verify_assets.py` — 100% PASSED

### M4: Player Docs & Production Build (`done`)
- [x] `README.md`, `docs/PLAYER_GUIDE.md` (22/22 coverage), `docs/RECIPES.md`, `CHANGELOG.md`, `RELEASE_NOTES.md`
- [x] `./gradlew test build` (9/9 passed, 286 KB JAR verified via `jar tf`)

### M5: Release & Publish (`in_progress`)
- [ ] Git init, clean commits, tag `v1.0.0`
- [ ] Push to `https://github.com/DwwLSM/sustained-industry`
- [ ] Create GitHub Release `v1.0.0` with `sustained_industry-1.21.1-1.0.0.jar` & `RELEASE_NOTES.md`
