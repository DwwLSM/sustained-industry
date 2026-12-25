package com.dwwlsm.sustainedindustry.block;

import com.dwwlsm.sustainedindustry.api.HeapOutputMode;
import com.dwwlsm.sustainedindustry.blockentity.HeapVaultBlockEntity;
import com.dwwlsm.sustainedindustry.item.IndustrialWrenchItem;
import com.dwwlsm.sustainedindustry.item.VaultBlockItem;
import com.dwwlsm.sustainedindustry.storage.VaultMultiblockHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Purpose:
 *   Heap Vault multiblock component block. Supports auto-merging up to 3×3×16 with live
 *   BlockState display of both coarse fill level (0..4) and output priority mode (OFF/MAX/MIN),
 *   preflight merge guards, lossless break-first migration, and unified loot-table component boxing.
 *
 * Invariants:
 *   - Wrench right-click (or sneak + empty hand) cycles {@link HeapOutputMode} across all members.
 *   - Placement merges ONLY after {@code applyImplicitComponents} restores any boxed inventory.
 *   - Removal migrates inventory to survivors FIRST and never spawns duplicate drop items.
 *
 * Boundaries:
 *   - Mutates mode and triggers multiblock reformation exclusively on the server side.
 *
 * Side Effects:
 *   - Updates member BlockStates and sends concise feedback to the interacting player.
 */
public final class HeapVaultBlock extends Block implements EntityBlock {

    public static final IntegerProperty FILL_LEVEL = IntegerProperty.create("fill_level", 0, 4);
    public static final EnumProperty<HeapOutputMode> MODE = EnumProperty.create("mode", HeapOutputMode.class);

    public HeapVaultBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FILL_LEVEL, 0)
                .setValue(MODE, HeapOutputMode.OFF));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FILL_LEVEL, MODE);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HeapVaultBlockEntity(pos, state);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && oldState.getBlock() != this && !VaultBlockItem.isPlacingFromItem()) {
            VaultMultiblockHelper.tryMergeOnPlace(level, pos, HeapVaultBlockEntity.class, null);
        }
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide) {
            VaultMultiblockHelper.tryMergeOnPlace(level, pos, HeapVaultBlockEntity.class, placer);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && newState.getBlock() != this) {
            VaultMultiblockHelper.handleVaultBreak(level, pos, HeapVaultBlockEntity.class);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof IndustrialWrenchItem) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof HeapVaultBlockEntity hv) {
                HeapOutputMode next = hv.cycleMode();
                player.displayClientMessage(
                        Component.translatable("message.sustained_industry.vault.heap_mode_changed",
                                Component.translatable(next.translationKey())),
                        false
                );
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof HeapVaultBlockEntity hv) {
            if (player.isShiftKeyDown()) {
                HeapOutputMode next = hv.cycleMode();
                player.displayClientMessage(
                        Component.translatable("message.sustained_industry.vault.heap_mode_changed",
                                Component.translatable(next.translationKey())),
                        false
                );
            } else {
                player.displayClientMessage(hv.buildStatusMessage(), false);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
