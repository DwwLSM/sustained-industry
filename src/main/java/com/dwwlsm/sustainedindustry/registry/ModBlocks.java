package com.dwwlsm.sustainedindustry.registry;

import com.dwwlsm.sustainedindustry.SustainedIndustry;
import com.dwwlsm.sustainedindustry.block.BulkChuteBlock;
import com.dwwlsm.sustainedindustry.block.HeapVaultBlock;
import com.dwwlsm.sustainedindustry.block.HeavyMachineBlock;
import com.dwwlsm.sustainedindustry.block.PalletPackerBlock;
import com.dwwlsm.sustainedindustry.block.SightGlassBlock;
import com.dwwlsm.sustainedindustry.block.StackVaultBlock;
import com.dwwlsm.sustainedindustry.block.StructuralBlock;
import com.dwwlsm.sustainedindustry.block.UniversalBusHatchBlock;
import com.dwwlsm.sustainedindustry.multiblock.MachineType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Purpose:
 *   Canonical block registry for all 13 placeable Sustained Industry blocks plus 3 fluid blocks.
 *
 * Invariants:
 *   - Every registry ID matches PROPOSAL.md Chapter 2 verbatim.
 *   - Every placeable block requires a tool (pickaxe) with industrial metal/glass sounds.
 *
 * Boundaries:
 *   - BlockItems are registered in {@link ModItems} using {@code TooltipBlockItem}.
 *
 * Side Effects:
 *   - Populates NeoForge's {@code BLOCK} registry under {@code sustained_industry}.
 */
public final class ModBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SustainedIndustry.MOD_ID);

    private static BlockBehaviour.Properties heavyMetalProps() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(4.5F, 8.0F)
                .sound(SoundType.NETHERITE_BLOCK)
                .requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties vaultMetalProps() {
        // Like vanilla Shulker Boxes, vaults omit requiresCorrectToolForDrops() so accidental hand-breaking
        // still triggers the unified copy_components loot table instead of voiding boxed inventory.
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(4.5F, 8.0F)
                .sound(SoundType.NETHERITE_BLOCK);
    }

    // 2.1 Storage & Logistics Blocks
    public static final DeferredBlock<StackVaultBlock> STACK_VAULT =
            BLOCKS.register("stack_vault", () -> new StackVaultBlock(vaultMetalProps()));

    public static final DeferredBlock<HeapVaultBlock> HEAP_VAULT =
            BLOCKS.register("heap_vault", () -> new HeapVaultBlock(vaultMetalProps()));

    public static final DeferredBlock<BulkChuteBlock> BULK_CHUTE =
            BLOCKS.register("bulk_chute", () -> new BulkChuteBlock(heavyMetalProps().noOcclusion()));

    public static final DeferredBlock<PalletPackerBlock> PALLET_PACKER =
            BLOCKS.register("pallet_packer", () -> new PalletPackerBlock(heavyMetalProps()));

    public static final DeferredBlock<UniversalBusHatchBlock> UNIVERSAL_BUS_HATCH =
            BLOCKS.register("universal_bus_hatch", () -> new UniversalBusHatchBlock(heavyMetalProps()));

    // 2.2 Heavy Industry Multiblock Controllers
    public static final DeferredBlock<HeavyMachineBlock> DEEP_CRUST_DRILL =
            BLOCKS.register("deep_crust_drill", () -> new HeavyMachineBlock(MachineType.DEEP_CRUST_DRILL, heavyMetalProps()));

    public static final DeferredBlock<HeavyMachineBlock> FROTH_FLOTATION_CELL =
            BLOCKS.register("froth_flotation_cell", () -> new HeavyMachineBlock(MachineType.FROTH_FLOTATION_CELL, heavyMetalProps()));

    public static final DeferredBlock<HeavyMachineBlock> ACID_LEACHING_COLUMN =
            BLOCKS.register("acid_leaching_column", () -> new HeavyMachineBlock(MachineType.ACID_LEACHING_COLUMN, heavyMetalProps()));

    public static final DeferredBlock<HeavyMachineBlock> HPHT_PRESS =
            BLOCKS.register("hpht_press", () -> new HeavyMachineBlock(MachineType.HPHT_PRESS, heavyMetalProps()));

    public static final DeferredBlock<HeavyMachineBlock> HYDROTHERMAL_AUTOCLAVE =
            BLOCKS.register("hydrothermal_autoclave", () -> new HeavyMachineBlock(MachineType.HYDROTHERMAL_AUTOCLAVE, heavyMetalProps()));

    // 2.2 Structural Blocks
    public static final DeferredBlock<StructuralBlock> RIVETED_STEEL_CASING =
            BLOCKS.register("riveted_steel_casing", () -> new StructuralBlock(heavyMetalProps()));

    public static final DeferredBlock<StructuralBlock> INDUSTRIAL_STEEL_FRAME =
            BLOCKS.register("industrial_steel_frame", () -> new StructuralBlock(heavyMetalProps().noOcclusion()));

    public static final DeferredBlock<SightGlassBlock> INDUSTRIAL_SIGHT_GLASS =
            BLOCKS.register("industrial_sight_glass", () -> new SightGlassBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_CYAN)
                            .strength(3.0F, 6.0F)
                            .sound(SoundType.GLASS)
                            .noOcclusion()
                            .requiresCorrectToolForDrops()
            ));

    // 2.3 Fluid LiquidBlocks
    public static final DeferredBlock<LiquidBlock> DRILLING_MUD_BLOCK =
            BLOCKS.register("drilling_mud", () -> new LiquidBlock(
                    ModFluids.DRILLING_MUD_SOURCE.get(),
                    BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).noLootTable()
            ));

    public static final DeferredBlock<LiquidBlock> POLYMETALLIC_SLURRY_BLOCK =
            BLOCKS.register("polymetallic_slurry", () -> new LiquidBlock(
                    ModFluids.POLYMETALLIC_SLURRY_SOURCE.get(),
                    BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).noLootTable()
            ));

    public static final DeferredBlock<LiquidBlock> WEAK_ACID_FILTRATE_BLOCK =
            BLOCKS.register("weak_acid_filtrate", () -> new LiquidBlock(
                    ModFluids.WEAK_ACID_FILTRATE_SOURCE.get(),
                    BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).noLootTable()
            ));

    private ModBlocks() {
    }
}
