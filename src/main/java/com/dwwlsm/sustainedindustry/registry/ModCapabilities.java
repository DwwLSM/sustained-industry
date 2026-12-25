package com.dwwlsm.sustainedindustry.registry;

import com.dwwlsm.sustainedindustry.SustainedIndustry;
import com.dwwlsm.sustainedindustry.api.IBulkItemHandler;
import com.dwwlsm.sustainedindustry.compat.mekanism.MekanismCompat;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Purpose:
 *   Declares the custom {@link #BULK_ITEM} NeoForge {@link BlockCapability} and binds all
 *   Item, BulkItem, Fluid, Energy, and optional Mekanism Chemical capabilities onto
 *   Sustained Industry BlockEntities.
 *
 * Invariants:
 *   - Every vault shell block and Universal Bus Hatch exposes identical controller-forwarded
 *     capabilities on all 6 faces, ensuring 64-Chute fast-path compatibility from any side.
 *
 * Boundaries:
 *   - Invoked exclusively by NeoForge during {@link RegisterCapabilitiesEvent}.
 *
 * Side Effects:
 *   - Registers capability providers into NeoForge's global capability dispatch table.
 */
public final class ModCapabilities {

    public static final BlockCapability<IBulkItemHandler, @Nullable Direction> BULK_ITEM =
            BlockCapability.createSided(SustainedIndustry.id("bulk_item_handler"), IBulkItemHandler.class);

    private ModCapabilities() {
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        // Stack Vault
        event.registerBlockEntity(BULK_ITEM, ModBlockEntities.STACK_VAULT.get(), (be, side) -> be.getBulkHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.STACK_VAULT.get(), (be, side) -> be.getItemHandler());

        // Heap Vault
        event.registerBlockEntity(BULK_ITEM, ModBlockEntities.HEAP_VAULT.get(), (be, side) -> be.getBulkHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.HEAP_VAULT.get(), (be, side) -> be.getItemHandler());

        // Pallet Packer
        event.registerBlockEntity(BULK_ITEM, ModBlockEntities.PALLET_PACKER.get(), (be, side) -> be.getBulkHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.PALLET_PACKER.get(), (be, side) -> be.getItemHandler());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.PALLET_PACKER.get(), (be, side) -> be.getEnergyStorage());

        // Universal Bus Hatch (forwards directly to linked heavy multiblock controller)
        event.registerBlockEntity(BULK_ITEM, ModBlockEntities.UNIVERSAL_BUS_HATCH.get(), (be, side) -> be.getBulkItemHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.UNIVERSAL_BUS_HATCH.get(), (be, side) -> be.getItemHandler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.UNIVERSAL_BUS_HATCH.get(), (be, side) -> be.getFluidHandler());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.UNIVERSAL_BUS_HATCH.get(), (be, side) -> be.getEnergyStorage());

        // Heavy Machine Controllers (also directly accessible if player pipes into controller face)
        event.registerBlockEntity(BULK_ITEM, ModBlockEntities.HEAVY_MACHINE.get(), (be, side) -> be.getBulkItemHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.HEAVY_MACHINE.get(), (be, side) -> be.getItemHandler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.HEAVY_MACHINE.get(), (be, side) -> be.getFluidHandler());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.HEAVY_MACHINE.get(), (be, side) -> be.getEnergyStorage());

        // Optional soft-dependency Mekanism Chemical bridge (safe no-op when Mekanism is absent)
        MekanismCompat.registerChemicalCapabilities(event);
    }
}
