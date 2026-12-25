package com.dwwlsm.sustainedindustry.registry;

import com.dwwlsm.sustainedindustry.SustainedIndustry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Purpose:
 *   Dedicated Creative Mode tab presenting every Sustained Industry item in intuitive factory
 *   progression order: Storage & Logistics -> Industrial Tool & Pallet -> Structural Blocks ->
 *   Heavy Industry Multiblock Controllers -> Intermediate Materials & Process Fluid Buckets.
 *
 * Invariants:
 *   - Lists all 22 registered items with zero omissions.
 *
 * Boundaries:
 *   - Pure creative-tab display registration.
 *
 * Side Effects:
 *   - Adds a tab under {@code itemGroup.sustained_industry}.
 */
public final class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SustainedIndustry.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB =
            CREATIVE_TABS.register("main", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.sustained_industry"))
                    .icon(() -> new ItemStack(ModItems.STACK_VAULT.get()))
                    .displayItems((params, output) -> {
                        // 1. Storage & Logistics
                        output.accept(ModItems.STACK_VAULT.get());
                        output.accept(ModItems.HEAP_VAULT.get());
                        output.accept(ModItems.BULK_CHUTE.get());
                        output.accept(ModItems.PALLET_PACKER.get());
                        output.accept(ModItems.UNIVERSAL_BUS_HATCH.get());

                        // 2. Industrial Tool & Pallet
                        output.accept(ModItems.INDUSTRIAL_WRENCH.get());
                        output.accept(ModItems.BULK_PALLET.get());

                        // 3. Structural Multiblock Components
                        output.accept(ModItems.RIVETED_STEEL_CASING.get());
                        output.accept(ModItems.INDUSTRIAL_STEEL_FRAME.get());
                        output.accept(ModItems.INDUSTRIAL_SIGHT_GLASS.get());

                        // 4. Core Heavy Industry Machines
                        output.accept(ModItems.DEEP_CRUST_DRILL.get());
                        output.accept(ModItems.FROTH_FLOTATION_CELL.get());
                        output.accept(ModItems.ACID_LEACHING_COLUMN.get());
                        output.accept(ModItems.HPHT_PRESS.get());
                        output.accept(ModItems.HYDROTHERMAL_AUTOCLAVE.get());

                        // 5. Minimal Intermediates & Fluid Buckets
                        output.accept(ModItems.SILICATE_TAILINGS.get());
                        output.accept(ModItems.SPENT_GYPSUM_SAND.get());
                        output.accept(ModItems.COMPRESSED_GRAPHITE_BLOCK.get());
                        output.accept(ModItems.CARBON_SLAG.get());
                        output.accept(ModItems.DRILLING_MUD_BUCKET.get());
                        output.accept(ModItems.POLYMETALLIC_SLURRY_BUCKET.get());
                        output.accept(ModItems.WEAK_ACID_FILTRATE_BUCKET.get());
                    })
                    .build());

    private ModCreativeTabs() {
    }
}
