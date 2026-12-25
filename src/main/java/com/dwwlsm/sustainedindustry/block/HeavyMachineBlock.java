package com.dwwlsm.sustainedindustry.block;

import com.dwwlsm.sustainedindustry.blockentity.HeavyMachineBlockEntity;
import com.dwwlsm.sustainedindustry.item.IndustrialWrenchItem;
import com.dwwlsm.sustainedindustry.multiblock.MachineType;
import com.dwwlsm.sustainedindustry.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 *   Controller block for all five Sustained Industry heavy multiblock machines.
 *   Right-clicking (empty hand or Industrial Wrench) performs live structure validation,
 *   pinpointing any missing block coordinate with chat feedback and particle highlighting,
 *   or reporting live telemetry once formed.
 *
 * Invariants:
 *   - BlockState carries {@link #FACING} (horizontal) and {@link #ACTIVE}.
 *   - Each controller instance is permanently bound to one {@link MachineType}.
 *
 * Boundaries:
 *   - Delegates all multiblock validation, capability bridging, and recipe execution to
 *     {@link HeavyMachineBlockEntity}.
 *
 * Side Effects:
 *   - Unbinds attached Universal Bus Hatches and drops internal item buffers on removal.
 */
public final class HeavyMachineBlock extends Block implements EntityBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    private final MachineType machineType;

    public HeavyMachineBlock(MachineType machineType, Properties properties) {
        super(properties);
        this.machineType = machineType;
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(ACTIVE, false));
    }

    public MachineType getMachineType() {
        return machineType;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ACTIVE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && newState.getBlock() != this && level.getBlockEntity(pos) instanceof HeavyMachineBlockEntity machine) {
            machine.onControllerRemoved();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof IndustrialWrenchItem) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof HeavyMachineBlockEntity machine) {
                machine.validateAndReport(player);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof HeavyMachineBlockEntity machine) {
            machine.validateAndReport(player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HeavyMachineBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return type == ModBlockEntities.HEAVY_MACHINE.get()
                ? (lvl, p, st, be) -> HeavyMachineBlockEntity.serverTick(lvl, p, st, (HeavyMachineBlockEntity) be)
                : null;
    }
}
