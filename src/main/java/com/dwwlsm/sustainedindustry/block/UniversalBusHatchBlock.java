package com.dwwlsm.sustainedindustry.block;

import com.dwwlsm.sustainedindustry.blockentity.UniversalBusHatchBlockEntity;
import com.dwwlsm.sustainedindustry.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Purpose:
 *   Universal Bus Hatch casing block for all Sustained Industry heavy multiblock machines.
 *   Exposes bulk items, standard items, fluids, energy, and soft Mekanism chemicals on one port.
 *
 * Invariants:
 *   - Can substitute for any non-controller {@code riveted_steel_casing} wall block in heavy multiblocks.
 *
 * Boundaries:
 *   - Right-click displays linked machine telemetry without requiring a heavy GUI.
 *
 * Side Effects:
 *   - Runs a 20-tick server batch output settlement ticker via {@link UniversalBusHatchBlockEntity}.
 */
public final class UniversalBusHatchBlock extends Block implements EntityBlock {

    public UniversalBusHatchBlock(Properties properties) {
        super(properties);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new UniversalBusHatchBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof UniversalBusHatchBlockEntity bus) {
            player.displayClientMessage(bus.buildStatusMessage(), false);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return type == ModBlockEntities.UNIVERSAL_BUS_HATCH.get()
                ? (lvl, p, st, be) -> UniversalBusHatchBlockEntity.serverTick(lvl, p, st, (UniversalBusHatchBlockEntity) be)
                : null;
    }
}
