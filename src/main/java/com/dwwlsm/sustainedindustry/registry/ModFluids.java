package com.dwwlsm.sustainedindustry.registry;

import com.dwwlsm.sustainedindustry.SustainedIndustry;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Purpose:
 *   Registers the three industrial process fluids defined in PROPOSAL.md Chapter 2.3:
 *   {@code drilling_mud}, {@code polymetallic_slurry}, and {@code weak_acid_filtrate},
 *   along with their {@link FluidType} physical properties (density, viscosity, temperature).
 *
 * Invariants:
 *   - Each fluid registers a matched pair of source + flowing fluids, a LiquidBlock, and a BucketItem.
 *
 * Boundaries:
 *   - Client rendering textures are registered separately in {@code SustainedClientInit}
 *     via {@code RegisterClientExtensionsEvent}.
 *
 * Side Effects:
 *   - Registers FluidTypes and Fluids onto NeoForge registries.
 */
public final class ModFluids {

    public static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, SustainedIndustry.MOD_ID);

    public static final DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(Registries.FLUID, SustainedIndustry.MOD_ID);

    public static final DeferredHolder<FluidType, FluidType> DRILLING_MUD_TYPE =
            FLUID_TYPES.register("drilling_mud", () -> new FluidType(FluidType.Properties.create()
                    .density(1800)
                    .viscosity(2400)
                    .temperature(310)
                    .descriptionId("fluid_type.sustained_industry.drilling_mud")));

    public static final DeferredHolder<FluidType, FluidType> POLYMETALLIC_SLURRY_TYPE =
            FLUID_TYPES.register("polymetallic_slurry", () -> new FluidType(FluidType.Properties.create()
                    .density(2200)
                    .viscosity(2800)
                    .temperature(360)
                    .descriptionId("fluid_type.sustained_industry.polymetallic_slurry")));

    public static final DeferredHolder<FluidType, FluidType> WEAK_ACID_FILTRATE_TYPE =
            FLUID_TYPES.register("weak_acid_filtrate", () -> new FluidType(FluidType.Properties.create()
                    .density(1250)
                    .viscosity(1200)
                    .temperature(320)
                    .descriptionId("fluid_type.sustained_industry.weak_acid_filtrate")));

    public static final DeferredHolder<Fluid, FlowingFluid> DRILLING_MUD_SOURCE =
            FLUIDS.register("drilling_mud", () -> new BaseFlowingFluid.Source(drillingMudProperties()));
    public static final DeferredHolder<Fluid, FlowingFluid> DRILLING_MUD_FLOWING =
            FLUIDS.register("flowing_drilling_mud", () -> new BaseFlowingFluid.Flowing(drillingMudProperties()));

    public static final DeferredHolder<Fluid, FlowingFluid> POLYMETALLIC_SLURRY_SOURCE =
            FLUIDS.register("polymetallic_slurry", () -> new BaseFlowingFluid.Source(polymetallicSlurryProperties()));
    public static final DeferredHolder<Fluid, FlowingFluid> POLYMETALLIC_SLURRY_FLOWING =
            FLUIDS.register("flowing_polymetallic_slurry", () -> new BaseFlowingFluid.Flowing(polymetallicSlurryProperties()));

    public static final DeferredHolder<Fluid, FlowingFluid> WEAK_ACID_FILTRATE_SOURCE =
            FLUIDS.register("weak_acid_filtrate", () -> new BaseFlowingFluid.Source(weakAcidFiltrateProperties()));
    public static final DeferredHolder<Fluid, FlowingFluid> WEAK_ACID_FILTRATE_FLOWING =
            FLUIDS.register("flowing_weak_acid_filtrate", () -> new BaseFlowingFluid.Flowing(weakAcidFiltrateProperties()));

    private static BaseFlowingFluid.Properties drillingMudProperties() {
        return new BaseFlowingFluid.Properties(DRILLING_MUD_TYPE, DRILLING_MUD_SOURCE, DRILLING_MUD_FLOWING)
                .slopeFindDistance(3)
                .levelDecreasePerBlock(2)
                .block(ModBlocks.DRILLING_MUD_BLOCK)
                .bucket(ModItems.DRILLING_MUD_BUCKET);
    }

    private static BaseFlowingFluid.Properties polymetallicSlurryProperties() {
        return new BaseFlowingFluid.Properties(POLYMETALLIC_SLURRY_TYPE, POLYMETALLIC_SLURRY_SOURCE, POLYMETALLIC_SLURRY_FLOWING)
                .slopeFindDistance(3)
                .levelDecreasePerBlock(2)
                .block(ModBlocks.POLYMETALLIC_SLURRY_BLOCK)
                .bucket(ModItems.POLYMETALLIC_SLURRY_BUCKET);
    }

    private static BaseFlowingFluid.Properties weakAcidFiltrateProperties() {
        return new BaseFlowingFluid.Properties(WEAK_ACID_FILTRATE_TYPE, WEAK_ACID_FILTRATE_SOURCE, WEAK_ACID_FILTRATE_FLOWING)
                .slopeFindDistance(4)
                .levelDecreasePerBlock(1)
                .block(ModBlocks.WEAK_ACID_FILTRATE_BLOCK)
                .bucket(ModItems.WEAK_ACID_FILTRATE_BUCKET);
    }

    private ModFluids() {
    }
}
