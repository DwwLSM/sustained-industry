package com.dwwlsm.sustainedindustry.block;

import com.dwwlsm.sustainedindustry.blockentity.PalletPackerBlockEntity;
import com.dwwlsm.sustainedindustry.item.IndustrialWrenchItem;
import com.dwwlsm.sustainedindustry.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Purpose:
 *   Single-block Pallet Packer / Unpacker machine block with wrench mode cycling (Pack/Unpack),
 *   sneak+wrench batch toggle (64/512), and empty-hand manual/no-FE trigger + status inspection.
 *
 * Invariants:
 *   - BlockState exposes {@link #FACING}, {@link #UNPACK}, and {@link #ACTIVE}.
 *
 * Boundaries:
 *   - Delegates all packing/unpacking logic to {@link PalletPackerBlockEntity}.
 *
 * Side Effects:
 *   - Drops stored loose items and pallets when broken.
 */
public final class PalletPackerBlock extends Block implements EntityBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty UNPACK = BooleanProperty.create("unpack");
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    public PalletPackerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(UNPACK, false)
                .setValue(ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, UNPACK, ACTIVE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && newState.getBlock() != this && level.getBlockEntity(pos) instanceof PalletPackerBlockEntity packer) {
            packer.dropContentsOnBreak();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof IndustrialWrenchItem && level.getBlockEntity(pos) instanceof PalletPackerBlockEntity packer) {
            if (!level.isClientSide) {
                if (player.isShiftKeyDown()) {
                    packer.toggleBatchSize();
                } else {
                    packer.toggleMode();
                }
                Component modeText = Component.translatable(
                        packer.isUnpackMode() ? "message.sustained_industry.packer.mode_unpack" : "message.sustained_industry.packer.mode_pack"
                );
                player.displayClientMessage(
                        Component.translatable("message.sustained_industry.packer.mode_changed", modeText, packer.getTargetBatch()),
                        false
                );
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof PalletPackerBlockEntity packer) {
            packer.triggerManualOperation();
            player.displayClientMessage(packer.buildStatusMessage(), false);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PalletPackerBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return type == ModBlockEntities.PALLET_PACKER.get()
                ? (lvl, p, st, be) -> PalletPackerBlockEntity.serverTick(lvl, p, st, (PalletPackerBlockEntity) be)
                : null;
    }
}
