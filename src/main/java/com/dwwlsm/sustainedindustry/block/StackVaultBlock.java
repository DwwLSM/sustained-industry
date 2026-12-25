package com.dwwlsm.sustainedindustry.block;

import com.dwwlsm.sustainedindustry.blockentity.StackVaultBlockEntity;
import com.dwwlsm.sustainedindustry.item.VaultBlockItem;
import com.dwwlsm.sustainedindustry.storage.VaultMultiblockHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Purpose:
 *   Stack Vault multiblock component block. Works immediately as a 1×1×1 block and auto-merges
 *   with adjacent Stack Vaults into cuboids up to 3×3×16 with coarse 0..4 amber fill-level rendering,
 *   preflight merge guards, lossless break-first migration, and unified loot-table component boxing.
 *
 * Invariants:
 *   - {@link #FILL_LEVEL} is always in {@code 0..4}.
 *   - Placement merges ONLY after {@code applyImplicitComponents} restores any boxed inventory.
 *   - Removal migrates inventory to survivors FIRST and never spawns duplicate drop items.
 *
 * Boundaries:
 *   - No GUI needed; right-click displays live capacity, run count, volume, and top item in chat.
 *
 * Side Effects:
 *   - Reforms neighboring cuboid vaults on placement/removal via {@link VaultMultiblockHelper}.
 */
public final class StackVaultBlock extends Block implements EntityBlock {

    public static final IntegerProperty FILL_LEVEL = IntegerProperty.create("fill_level", 0, 4);

    public StackVaultBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FILL_LEVEL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FILL_LEVEL);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StackVaultBlockEntity(pos, state);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && oldState.getBlock() != this && !VaultBlockItem.isPlacingFromItem()) {
            VaultMultiblockHelper.tryMergeOnPlace(level, pos, StackVaultBlockEntity.class, null);
        }
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide) {
            VaultMultiblockHelper.tryMergeOnPlace(level, pos, StackVaultBlockEntity.class, placer);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && newState.getBlock() != this) {
            VaultMultiblockHelper.handleVaultBreak(level, pos, StackVaultBlockEntity.class);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof StackVaultBlockEntity sv) {
            player.displayClientMessage(sv.buildStatusMessage(), false);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
