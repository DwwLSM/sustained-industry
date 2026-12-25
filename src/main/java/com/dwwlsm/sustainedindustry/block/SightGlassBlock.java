package com.dwwlsm.sustainedindustry.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Purpose:
 *   Reinforced industrial sight glass embedded into heavy multiblock facades.
 *   Displays coarse process/fluid fill levels (0..4) driven exclusively by threshold changes
 *   from the parent controller to eliminate network sync spam.
 *
 * Invariants:
 *   - {@link #FILL_LEVEL} is bounded in {@code 0..4}.
 *   - Holds no BlockEntity; zero per-tick CPU cost.
 *
 * Boundaries:
 *   - Visual state is updated solely by {@code HeavyMachineBlockEntity} upon coarse tier crossings.
 *
 * Side Effects:
 *   - None on its own.
 */
public final class SightGlassBlock extends Block {

    public static final IntegerProperty FILL_LEVEL = IntegerProperty.create("fill_level", 0, 4);

    public SightGlassBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FILL_LEVEL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FILL_LEVEL);
    }
}
