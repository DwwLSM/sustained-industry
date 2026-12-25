package com.dwwlsm.sustainedindustry.item;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Purpose:
 *   Precision calibration tool for Sustained Industry. Interacts with multiblock controllers
 *   (structure diagnostics & missing block coordinates), Heap Vaults (OFF/MAX/MIN cycle),
 *   64-Chutes (64/512 batch toggle), Pallet Packers (Pack/Unpack & batch size), and rotatable
 *   machine faces.
 *
 * Invariants:
 *   - Non-consumable tool with max stack size 1.
 *   - Block-specific wrench hooks execute inside each block's {@code useItemOn} handler;
 *     this class provides clean horizontal rotation fallback when sneaking on rotatable blocks.
 *
 * Boundaries:
 *   - Server-authoritative state changes; client returns {@link InteractionResult#SUCCESS} for animation.
 *
 * Side Effects:
 *   - May rotate a block's {@code HORIZONTAL_FACING} state when sneaking and no specialized handler consumed it.
 */
public final class IndustrialWrenchItem extends TooltipItem {

    public IndustrialWrenchItem(Properties properties) {
        super(properties.stacksTo(1), "industrial_wrench");
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (context.getPlayer() != null && context.getPlayer().isShiftKeyDown()) {
            BlockState state = level.getBlockState(context.getClickedPos());
            if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
                if (!level.isClientSide) {
                    var next = state.getValue(BlockStateProperties.HORIZONTAL_FACING).getClockWise();
                    level.setBlock(context.getClickedPos(), state.setValue(BlockStateProperties.HORIZONTAL_FACING, next), 3);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return InteractionResult.PASS;
    }
}
