package com.dwwlsm.sustainedindustry.registry;

import com.dwwlsm.sustainedindustry.SustainedIndustry;
import com.dwwlsm.sustainedindustry.blockentity.BulkChuteBlockEntity;
import com.dwwlsm.sustainedindustry.blockentity.HeapVaultBlockEntity;
import com.dwwlsm.sustainedindustry.blockentity.HeavyMachineBlockEntity;
import com.dwwlsm.sustainedindustry.blockentity.PalletPackerBlockEntity;
import com.dwwlsm.sustainedindustry.blockentity.StackVaultBlockEntity;
import com.dwwlsm.sustainedindustry.blockentity.UniversalBusHatchBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Purpose:
 *   Registers all BlockEntityTypes for Sustained Industry storage vaults, logistics conduits,
 *   pallet packers, universal bus hatches, and heavy multiblock controllers.
 *
 * Invariants:
 *   - Every BlockEntityType enumerates the exact set of valid blocks it binds to.
 *
 * Boundaries:
 *   - Structural blocks (`riveted_steel_casing`, `industrial_steel_frame`, `industrial_sight_glass`)
 *     intentionally have NO BlockEntity for zero CPU/memory overhead.
 *
 * Side Effects:
 *   - Populates NeoForge's {@code BLOCK_ENTITY_TYPE} registry.
 */
public final class ModBlockEntities {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, SustainedIndustry.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StackVaultBlockEntity>> STACK_VAULT =
            BLOCK_ENTITIES.register("stack_vault", () -> BlockEntityType.Builder
                    .of(StackVaultBlockEntity::new, ModBlocks.STACK_VAULT.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HeapVaultBlockEntity>> HEAP_VAULT =
            BLOCK_ENTITIES.register("heap_vault", () -> BlockEntityType.Builder
                    .of(HeapVaultBlockEntity::new, ModBlocks.HEAP_VAULT.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BulkChuteBlockEntity>> BULK_CHUTE =
            BLOCK_ENTITIES.register("bulk_chute", () -> BlockEntityType.Builder
                    .of(BulkChuteBlockEntity::new, ModBlocks.BULK_CHUTE.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PalletPackerBlockEntity>> PALLET_PACKER =
            BLOCK_ENTITIES.register("pallet_packer", () -> BlockEntityType.Builder
                    .of(PalletPackerBlockEntity::new, ModBlocks.PALLET_PACKER.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<UniversalBusHatchBlockEntity>> UNIVERSAL_BUS_HATCH =
            BLOCK_ENTITIES.register("universal_bus_hatch", () -> BlockEntityType.Builder
                    .of(UniversalBusHatchBlockEntity::new, ModBlocks.UNIVERSAL_BUS_HATCH.get())
                    .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HeavyMachineBlockEntity>> HEAVY_MACHINE =
            BLOCK_ENTITIES.register("heavy_machine", () -> BlockEntityType.Builder
                    .of(HeavyMachineBlockEntity::new,
                            ModBlocks.DEEP_CRUST_DRILL.get(),
                            ModBlocks.FROTH_FLOTATION_CELL.get(),
                            ModBlocks.ACID_LEACHING_COLUMN.get(),
                            ModBlocks.HPHT_PRESS.get(),
                            ModBlocks.HYDROTHERMAL_AUTOCLAVE.get())
                    .build(null));

    private ModBlockEntities() {
    }
}
