package com.dwwlsm.sustainedindustry;

import com.dwwlsm.sustainedindustry.registry.ModFluids;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/**
 * Purpose:
 *   Client-only initialization registering visual fluid textures and tint colors for the three
 *   Sustained Industry fluids via NeoForge 1.21.1 {@link RegisterClientExtensionsEvent}.
 *
 * Invariants:
 *   - Loaded strictly on {@link Dist#CLIENT}; never referenced on dedicated servers.
 *   - All texture ResourceLocations correspond to validated animated PNG strips under
 *     {@code assets/sustained_industry/textures/fluid/}.
 *
 * Boundaries:
 *   - Visual presentation only; zero gameplay logic.
 *
 * Side Effects:
 *   - Registers {@link IClientFluidTypeExtensions} for {@code drilling_mud},
 *     {@code polymetallic_slurry}, and {@code weak_acid_filtrate}.
 */
@EventBusSubscriber(modid = SustainedIndustry.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SustainedClientInit {

    private SustainedClientInit() {
    }

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        registerFluidVisual(event, ModFluids.DRILLING_MUD_TYPE.get(), "drilling_mud");
        registerFluidVisual(event, ModFluids.POLYMETALLIC_SLURRY_TYPE.get(), "polymetallic_slurry");
        registerFluidVisual(event, ModFluids.WEAK_ACID_FILTRATE_TYPE.get(), "weak_acid_filtrate");
    }

    private static void registerFluidVisual(RegisterClientExtensionsEvent event,
                                            net.neoforged.neoforge.fluids.FluidType fluidType,
                                            String name) {
        ResourceLocation still = SustainedIndustry.id("fluid/" + name + "_still");
        ResourceLocation flow = SustainedIndustry.id("fluid/" + name + "_flow");
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return still;
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return flow;
            }
        }, fluidType);
    }
}
