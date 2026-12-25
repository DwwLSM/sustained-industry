# Development Plan — Sustained Industry (`sustained_industry`)

- **Version:** `0.1.0` (Prerelease)
- **Target:** Minecraft `1.21.1` / NeoForge `21.1.84` / Java `21+` (Gradle `9.1.0` + `net.neoforged.moddev 2.0.151`, Java `25` compatible with `options.release = 21`)
- **Repository:** `https://github.com/DwwLSM/sustained-industry`
- **Core Discipline:** Strict Additive Contract, Four-Part Contract Comments (`Purpose`, `Invariants`, `Boundaries`, `Side Effects`), $\pi$ time-boxing & $\pi(t)$ complexity convergence.

---

## Milestones

### M0: Project Foundation & Java 25 Toolchain (`done`)
- [x] `LICENSE` (DwwLSM Personal Non-Commercial & No-Claude License)
- [x] Version normalized to `0.1.0` prerelease (`gradle.properties`, docs, release notes)
- [x] Gradle `9.1.0` wrapper + `net.neoforged.moddev` `2.0.151` + `options.release = 21` (Java 25 verified)
- [x] `META-INF/neoforge.mods.toml`, `SustainedIndustry.java`, `SustainedConfig.java`, all registries

### M1: CPU-Friendly Storage & Logistics Kernel + P0 Hardening (`done`)
- [x] `ItemKey` (immutable pre-hashed key; blocks `CONTAINER`, `BUNDLE_CONTENTS`, and non-empty boxed `VAULT_CONTENTS`)
- [x] `VaultContentsData` (`DataComponentType` boxing with `MAX_SERIALIZED_BYTES = 32_768` Anti-Book-Ban guard)
- [x] `VaultMultiblockHelper` (read-only capacity/`maxRuns`/`maxUniqueTypes` merge preflight, break-first lossless migration, maximal cuboid partitioning)
- [x] Unified single-drop `minecraft:copy_components` loot tables (`stack_vault.json`, `heap_vault.json`) + `VaultBreakGuard`
- [x] `UniversalBusHatchBlockEntity` simulate-first fluid push with lossless remainder rollback
- [x] `RestorableEnergyStorage` lossless NBT energy persistence on `HeavyMachineBlockEntity` & `PalletPackerBlockEntity`
- [x] `P0P1RegressionTest` + `StorageKernelFuzzTest` (100,000-op conservation fuzzing)

### M2: Sustainable Heavy Industry & P1 Compat Fixes (`done`)
- [x] Honest pure-FE `CreateCompat` (removed free-energy RPM harvest; documented SU roadmap)
- [x] `MekanismCompat` dedicated chemical Sulfuric Acid reagent buffer separated from `weak_acid_filtrate` byproduct + one-time `LOGGER.warn`
- [x] `PalletData` explicit anti-nesting for `BulkPalletItem` and boxed vaults
- [x] `HeavyMachineBlockEntity` 128-unique-output-type room guard & immediate chunk-reload bus rebinding
- [x] `RecipeAndClosedLoopTest` real JSON item tag expansion under `data/sustained_industry/tags/item/*.json`

### M3: Zero-Alt-Tab UX, Advancements & Trilingual Assets (`done`)
- [x] Vanilla Advancement Guide Tab (`data/sustained_industry/advancement/`, 11 entries across Logistics & Heavy Industry branches)
- [x] Wrench 3D particle missing-block highlights (`FLAME`, `END_ROD`, `ELECTRIC_SPARK`) & single-bottleneck self-diagnosis
- [x] Plain-language Shift Tooltips & JEI Info pages
- [x] 100%-aligned trilingual lang files: `en_us.json`, `zh_hk.json` (idiomatic HK Traditional), `zh_cn.json` (`64 批量溜槽`)

### M4: Data-Driven Pixel-Sharp Doc Images & Symmetric Trilingual Docs (`done`)
- [x] `scripts/render_doc_images.py` (`NEAREST` pixel-sharp icons, 3×3 crafting grids, machine cards, layered multiblock blueprints under `docs/assets/`)
- [x] Symmetric trilingual docs: `README.md`, `README.zh-HK.md`, `README.zh-CN.md`, `docs/{en,zh-hk,zh-cn}/{PLAYER_GUIDE,RECIPES}.md`
- [x] Strengthened `scripts/verify_assets.py` (trilingual parity, advancements, anti-dupe loot tables, doc PNGs, zero broken Markdown links, zero Mojang textures in resources)

### M5: 4 Local Verification Gates & `v0.1.0` Prerelease Publish (`done`)
- [x] Gate 1: `python scripts/render_doc_images.py`
- [x] Gate 2: `.\gradlew.bat test build --no-daemon` (Java 25 + Gradle 9.1.0, 16/16 tests passed)
- [x] Gate 3: `python scripts/verify_assets.py` (100% green, 150 trilingual keys, 63 doc PNGs, 375 links)
- [x] Gate 4: `jar tf build/libs/sustained_industry-1.21.1-0.1.0.jar` (352 entries, 0 Mojang assets)
- [x] Gate 5: Push `main`, retract `v1.0.0` Tag & Release, tag & publish `v0.1.0` (`prerelease: true`)
