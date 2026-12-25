package com.dwwlsm.sustainedindustry;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Purpose:
 *   Centralized NeoForge server/common configuration for Sustained Industry, exposing
 *   tunable production multipliers, energy scaling, bulk logistics batch limits, and
 *   optional operational safety switches.
 *
 * Invariants:
 *   - All numeric bounds are strictly positive and validated by ModConfigSpec ranges.
 *   - Default values reflect the balanced baseline defined in PROPOSAL.md Chapter 3.
 *   - strictModeDisabledByDefault defaults to true so players enjoy frictionless onboarding.
 *
 * Boundaries:
 *   - Pure configuration schema; does not mutate world state or register game objects.
 *   - Safe to read on server ticks once the ModConfig has been loaded; helper getters fall
 *     back to default values when accessed outside a booted NeoForge config lifecycle (e.g., unit tests).
 *
 * Side Effects:
 *   - Generates and syncs `sustained_industry-common.toml` in the Minecraft config directory.
 */
public final class SustainedConfig {

    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.DoubleValue YIELD_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue ENERGY_MULTIPLIER;
    public static final ModConfigSpec.IntValue CHUTE_BASE_BATCH_SIZE;
    public static final ModConfigSpec.IntValue CHUTE_MAX_BATCH_SIZE;
    public static final ModConfigSpec.BooleanValue STRICT_MODE_DISABLED_BY_DEFAULT;
    public static final ModConfigSpec.IntValue UNIVERSAL_BUS_INTERVAL_TICKS;
    public static final ModConfigSpec.LongValue VAULT_CAPACITY_PER_BLOCK;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("Sustained Industry — Heavy Industry & Bulk Logistics Configuration")
                .push("production");

        YIELD_MULTIPLIER = builder
                .comment("Global multiplier applied to probabilistic and bulk industrial machine outputs (1.0 = default).")
                .defineInRange("yieldMultiplier", 1.0D, 0.1D, 16.0D);

        ENERGY_MULTIPLIER = builder
                .comment("Global multiplier applied to FE/t energy consumption of all heavy machines (1.0 = default).")
                .defineInRange("energyMultiplier", 1.0D, 0.1D, 16.0D);

        STRICT_MODE_DISABLED_BY_DEFAULT = builder
                .comment("When true (default), strict industrial depth/pressure failure penalties are relaxed for approachable gameplay.")
                .define("strictModeDisabledByDefault", true);

        builder.pop().push("logistics");

        CHUTE_BASE_BATCH_SIZE = builder
                .comment("Default atomic transfer batch size for the 64-Chute (standard mode).")
                .defineInRange("chuteBaseBatchSize", 64, 1, 512);

        CHUTE_MAX_BATCH_SIZE = builder
                .comment("Upgraded/toggled atomic transfer batch size for the 64-Chute (bulk mode).")
                .defineInRange("chuteMaxBatchSize", 512, 64, 4096);

        UNIVERSAL_BUS_INTERVAL_TICKS = builder
                .comment("Batch settlement interval in ticks for Universal Bus Hatch transfers (20 ticks = 1 second).")
                .defineInRange("universalBusIntervalTicks", 20, 1, 200);

        VAULT_CAPACITY_PER_BLOCK = builder
                .comment("Item capacity added per single Stack/Heap Vault block in a multiblock (default 8192 per block -> 1,179,648 for 3x3x16).")
                .defineInRange("vaultCapacityPerBlock", 8192L, 64L, 1_048_576L);

        builder.pop();
        SPEC = builder.build();
    }

    private SustainedConfig() {
    }

    public static double yieldMultiplier() {
        return SPEC.isLoaded() ? YIELD_MULTIPLIER.get() : 1.0D;
    }

    public static double energyMultiplier() {
        return SPEC.isLoaded() ? ENERGY_MULTIPLIER.get() : 1.0D;
    }

    public static int chuteBaseBatchSize() {
        return SPEC.isLoaded() ? CHUTE_BASE_BATCH_SIZE.get() : 64;
    }

    public static int chuteMaxBatchSize() {
        return SPEC.isLoaded() ? CHUTE_MAX_BATCH_SIZE.get() : 512;
    }

    public static boolean isStrictModeDisabledByDefault() {
        return SPEC.isLoaded() ? STRICT_MODE_DISABLED_BY_DEFAULT.get() : true;
    }

    public static int universalBusIntervalTicks() {
        return SPEC.isLoaded() ? UNIVERSAL_BUS_INTERVAL_TICKS.get() : 20;
    }

    public static long vaultCapacityPerBlock() {
        return SPEC.isLoaded() ? VAULT_CAPACITY_PER_BLOCK.get() : 8192L;
    }
}
