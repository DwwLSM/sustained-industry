package com.dwwlsm.sustainedindustry.block;

import com.dwwlsm.sustainedindustry.api.ItemKey;
import com.dwwlsm.sustainedindustry.blockentity.BulkChuteBlockEntity;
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
import net.minecraft.world.level.BlockGetter;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Purpose:
 *   Six-way directional 64-Chute block transferring 64 or 512 items atomically from its rear
 *   neighbor to its facing neighbor, with instant wakeup on neighbor updates and 1-item ghost filtering.
 *
 * Invariants:
 *   - {@link #FACING} points toward the destination container; source is always {@code FACING.getOpposite()}.
 *   - {@code neighborChanged} immediately wakes the chute from exponential backoff sleep.
 *
 * Boundaries:
 *   - Setting a ghost filter never consumes the player's held item.
 *
 * Side Effects:
 *   - Toggles {@link #BULK_MODE} on wrench right-click and updates ghost filter on item right-click.
 */
public final class BulkChuteBlock extends Block implements EntityBlock {

    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty BULK_MODE = BooleanProperty.create("bulk_mode");

    private static final VoxelShape SHAPE_Y = Block.box(2, 0, 2, 14, 16, 14);
    private static final VoxelShape SHAPE_X = Block.box(0, 2, 2, 16, 14, 14);
    private static final VoxelShape SHAPE_Z = Block.box(2, 2, 0, 14, 14, 16);

    public BulkChuteBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.DOWN)
                .setValue(BULK_MODE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BULK_MODE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING).getAxis()) {
            case X -> SHAPE_X;
            case Z -> SHAPE_Z;
            case Y -> SHAPE_Y;
        };
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof BulkChuteBlockEntity chute) {
            chute.wakeUp();
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof BulkChuteBlockEntity chute) {
            if (stack.getItem() instanceof IndustrialWrenchItem) {
                if (!level.isClientSide) {
                    chute.toggleBulkMode();
                    player.displayClientMessage(
                            Component.translatable("message.sustained_industry.chute.batch_changed", chute.getBatchSize()),
                            false
                    );
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            if (!stack.isEmpty()) {
                if (!level.isClientSide) {
                    ItemKey key = ItemKey.of(stack);
                    chute.setGhostFilter(key);
                    player.displayClientMessage(
                            Component.translatable("message.sustained_industry.chute.filter_set", stack.getHoverName()),
                            false
                    );
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof BulkChuteBlockEntity chute) {
            if (player.isShiftKeyDown()) {
                chute.setGhostFilter(null);
                player.displayClientMessage(Component.translatable("message.sustained_industry.chute.filter_cleared"), false);
            } else {
                ItemKey f = chute.getGhostFilter();
                if (f != null) {
                    player.displayClientMessage(
                            Component.translatable("message.sustained_industry.chute.filter_set", f.toStack(1).getHoverName()),
                            false
                    );
                } else {
                    player.displayClientMessage(
                            Component.translatable("message.sustained_industry.chute.batch_changed", chute.getBatchSize()),
                            false
                    );
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BulkChuteBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return type == ModBlockEntities.BULK_CHUTE.get()
                ? (lvl, p, st, be) -> BulkChuteBlockEntity.serverTick(lvl, p, st, (BulkChuteBlockEntity) be)
                : null;
    }
}
