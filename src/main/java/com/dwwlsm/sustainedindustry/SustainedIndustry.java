package com.dwwlsm.sustainedindustry;

import com.dwwlsm.sustainedindustry.registry.ModBlockEntities;
import com.dwwlsm.sustainedindustry.registry.ModBlocks;
import com.dwwlsm.sustainedindustry.registry.ModCapabilities;
import com.dwwlsm.sustainedindustry.registry.ModCreativeTabs;
import com.dwwlsm.sustainedindustry.registry.ModDataComponents;
import com.dwwlsm.sustainedindustry.registry.ModFluids;
import com.dwwlsm.sustainedindustry.registry.ModItems;
import com.dwwlsm.sustainedindustry.registry.ModRecipes;
import com.dwwlsm.sustainedindustry.storage.VaultBreakGuard;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/**
 * Purpose:
 *   Primary NeoForge mod entrypoint for Sustained Industry (`sustained_industry`).
 *   Coordinates deferred registration of all blocks, items, fluids, data components,
 *   block entities, recipe types, creative tabs, capabilities, and configuration.
 *
 * Invariants:
 *   - MOD_ID is permanently fixed to {@code "sustained_industry"}.
 *   - Strictly additive: never unregisters, overrides, or mutates vanilla, Create, or Mekanism
 *     recipes, loot tables, or villager trades.
 *
 * Boundaries:
 *   - Instantiated solely by NeoForge FML during mod construction.
 *   - Client-only visuals live in {@link SustainedClientInit}; optional mod bridges live under
 *     {@code compat/} and load only when their target mod is present.
 *
 * Side Effects:
 *   - Attaches all DeferredRegister instances, ModConfig, and capability listeners onto the mod bus.
 */
@Mod(SustainedIndustry.MOD_ID)
public final class SustainedIndustry {

    public static final String MOD_ID = "sustained_industry";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SustainedIndustry(IEventBus modEventBus, ModContainer modContainer) {
        ModDataComponents.DATA_COMPONENTS.register(modEventBus);
        ModFluids.FLUID_TYPES.register(modEventBus);
        ModFluids.FLUIDS.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModRecipes.RECIPE_TYPES.register(modEventBus);
        ModRecipes.RECIPE_SERIALIZERS.register(modEventBus);
        ModCreativeTabs.CREATIVE_TABS.register(modEventBus);

        modEventBus.addListener(ModCapabilities::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(VaultBreakGuard::onBlockBreak);
        modContainer.registerConfig(ModConfig.Type.COMMON, SustainedConfig.SPEC);

        LOGGER.info("Sustained Industry initialized (strict additive heavy industry & O(1) bulk logistics).");
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
