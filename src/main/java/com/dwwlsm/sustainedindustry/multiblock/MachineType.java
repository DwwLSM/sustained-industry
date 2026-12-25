package com.dwwlsm.sustainedindustry.multiblock;

import com.dwwlsm.sustainedindustry.SustainedIndustry;
import net.minecraft.resources.ResourceLocation;

/**
 * Purpose:
 *   Canonical enum identifying the five sustainable heavy industry multiblock machines,
 *   linking each machine's registry ID, recipe type ID, JEI category key, and default energy buffer.
 *
 * Invariants:
 *   - Every enum constant matches its exact block/recipe registry path from PROPOSAL.md Chapter 2.2.
 *
 * Boundaries:
 *   - Pure metadata enum; carries no mutable world state.
 *
 * Side Effects:
 *   - None.
 */
public enum MachineType {
    DEEP_CRUST_DRILL("deep_crust_drill", 500_000, 16_000, 400),
    FROTH_FLOTATION_CELL("froth_flotation_cell", 250_000, 16_000, 250),
    ACID_LEACHING_COLUMN("acid_leaching_column", 500_000, 16_000, 600),
    HPHT_PRESS("hpht_press", 2_000_000, 4_000, 2000),
    HYDROTHERMAL_AUTOCLAVE("hydrothermal_autoclave", 400_000, 16_000, 450);

    private final String id;
    private final int energyCapacity;
    private final int fluidCapacityMb;
    private final int nominalFePerTick;

    MachineType(String id, int energyCapacity, int fluidCapacityMb, int nominalFePerTick) {
        this.id = id;
        this.energyCapacity = energyCapacity;
        this.fluidCapacityMb = fluidCapacityMb;
        this.nominalFePerTick = nominalFePerTick;
    }

    public String id() {
        return id;
    }

    public ResourceLocation resourceLocation() {
        return SustainedIndustry.id(id);
    }

    public int energyCapacity() {
        return energyCapacity;
    }

    public int fluidCapacityMb() {
        return fluidCapacityMb;
    }

    public int nominalFePerTick() {
        return nominalFePerTick;
    }

    public String jeiTitleKey() {
        return "jei.sustained_industry." + id;
    }
}
