package com.dwwlsm.sustainedindustry.blockentity;

import com.dwwlsm.sustainedindustry.SustainedConfig;
import com.dwwlsm.sustainedindustry.api.IBulkItemHandler;
import com.dwwlsm.sustainedindustry.api.ItemKey;
import com.dwwlsm.sustainedindustry.registry.ModBlockEntities;
import com.dwwlsm.sustainedindustry.registry.ModCapabilities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Purpose:
 *   Unified multiblock casing I/O hatch exposing Item ({@link IBulkItemHandler} + {@link IItemHandler}),
 *   Fluid ({@link IFluidHandler}), Energy ({@link IEnergyStorage}), and soft Mekanism Chemical
 *   capabilities on a single block face. Performs automatic batch settlement every 20 ticks
 *   (configurable) to eliminate 6-sided pipe spaghetti and per-tick polling lag.
 *
 * Invariants:
 *   - Forwards all capabilities directly to its linked {@link HeavyMachineBlockEntity} controller.
 *   - Never force-loads adjacent chunks during batch push settlement.
 *   - Unlinked hatches gracefully return null capabilities without throwing NPEs.
 *
 * Boundaries:
 *   - Stores only {@code linkedControllerPos} and a tick counter; holds no duplicate item/fluid state.
 *
 * Side Effects:
 *   - Every {@code universalBusIntervalTicks}, pushes available output items and output fluids
 *     from its linked machine into adjacent loaded non-machine receivers.
 */
public final class UniversalBusHatchBlockEntity extends BlockEntity {

    @Nullable
    private BlockPos linkedControllerPos;
    private int tickCounter = 0;

    public UniversalBusHatchBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.UNIVERSAL_BUS_HATCH.get(), pos, state);
    }

    public void bindToController(@Nullable BlockPos controllerPos) {
        this.linkedControllerPos = controllerPos;
        setChanged();
    }

    @Nullable
    public HeavyMachineBlockEntity getLinkedMachine() {
        if (level == null || linkedControllerPos == null || !level.isLoaded(linkedControllerPos)) {
            return null;
        }
        BlockEntity be = level.getBlockEntity(linkedControllerPos);
        return be instanceof HeavyMachineBlockEntity machine ? machine : null;
    }

    @Nullable
    public IBulkItemHandler getBulkItemHandler() {
        HeavyMachineBlockEntity machine = getLinkedMachine();
        return machine != null ? machine.getBulkItemHandler() : null;
    }

    @Nullable
    public IItemHandler getItemHandler() {
        HeavyMachineBlockEntity machine = getLinkedMachine();
        return machine != null ? machine.getItemHandler() : null;
    }

    @Nullable
    public IFluidHandler getFluidHandler() {
        HeavyMachineBlockEntity machine = getLinkedMachine();
        return machine != null ? machine.getFluidHandler() : null;
    }

    @Nullable
    public IEnergyStorage getEnergyStorage() {
        HeavyMachineBlockEntity machine = getLinkedMachine();
        return machine != null ? machine.getEnergyStorage() : null;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, UniversalBusHatchBlockEntity bus) {
        if (level.isClientSide) {
            return;
        }
        int interval = Math.max(1, SustainedConfig.universalBusIntervalTicks());
        bus.tickCounter++;
        if (bus.tickCounter < interval) {
            return;
        }
        bus.tickCounter = 0;

        HeavyMachineBlockEntity machine = bus.getLinkedMachine();
        if (machine == null || !machine.isFormed()) {
            return;
        }
        bus.settleOutputs(level, pos, machine);
    }

    private void settleOutputs(Level level, BlockPos pos, HeavyMachineBlockEntity machine) {
        IBulkItemHandler outBulk = machine.getOutputBulkBuffer();
        IFluidHandler outFluid = machine.getOutputFluidTank();

        for (Direction dir : Direction.values()) {
            BlockPos neighborPos = pos.relative(dir);
            if (!level.isLoaded(neighborPos)) {
                continue;
            }
            BlockEntity neighborBe = level.getBlockEntity(neighborPos);
            if (neighborBe instanceof HeavyMachineBlockEntity || neighborBe instanceof UniversalBusHatchBlockEntity) {
                continue;
            }

            // 1. Batch push items to adjacent IBulkItemHandler (zero-copy fast path)
            if (outBulk.totalCount() > 0L) {
                IBulkItemHandler targetBulk = level.getCapability(ModCapabilities.BULK_ITEM, neighborPos, dir.getOpposite());
                if (targetBulk != null) {
                    ItemKey key = outBulk.peekDefault();
                    if (key != null) {
                        long avail = outBulk.extractBulk(key, 512L, true);
                        long accepted = targetBulk.insertBulk(key, avail, true);
                        if (accepted > 0L) {
                            long taken = outBulk.extractBulk(key, accepted, false);
                            long put = targetBulk.insertBulk(key, taken, false);
                            if (put < taken) {
                                outBulk.insertBulk(key, taken - put, false);
                            }
                        }
                    }
                }
            }

            // 2. Batch push output fluids to adjacent IFluidHandler (simulate -> drain -> fill with rollback)
            IFluidHandler targetFluid = level.getCapability(Capabilities.FluidHandler.BLOCK, neighborPos, dir.getOpposite());
            if (targetFluid != null) {
                transferFluidSafely(outFluid, targetFluid, 4000);
            }
        }
    }

    /**
     * Lossless fluid push helper: simulates target acceptance first, drains exact accepted amount,
     * executes fill, and immediately refunds any unaccepted remainder back into {@code source}.
     */
    public static int transferFluidSafely(IFluidHandler source, IFluidHandler target, int maxAmount) {
        if (source == null || target == null || maxAmount <= 0) {
            return 0;
        }
        FluidStack available = source.drain(maxAmount, IFluidHandler.FluidAction.SIMULATE);
        if (available.isEmpty()) {
            return 0;
        }
        int accepted = target.fill(available, IFluidHandler.FluidAction.SIMULATE);
        if (accepted <= 0) {
            return 0;
        }
        FluidStack drained = source.drain(accepted, IFluidHandler.FluidAction.EXECUTE);
        if (drained.isEmpty()) {
            return 0;
        }
        int filled = target.fill(drained, IFluidHandler.FluidAction.EXECUTE);
        int remainder = drained.getAmount() - filled;
        if (remainder > 0) {
            source.fill(drained.copyWithAmount(remainder), IFluidHandler.FluidAction.EXECUTE);
        }
        return filled;
    }

    public Component buildStatusMessage() {
        HeavyMachineBlockEntity machine = getLinkedMachine();
        if (machine == null || !machine.isFormed()) {
            return Component.translatable("message.sustained_industry.bus.unlinked");
        }
        return Component.translatable(
                "message.sustained_industry.bus.status",
                machine.getBlockState().getBlock().getName(),
                machine.getEnergyStorage().getEnergyStored(),
                machine.getTotalFluidStored(),
                machine.getTotalBulkItemsStored()
        );
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (linkedControllerPos != null) {
            tag.putLong("LinkedController", linkedControllerPos.asLong());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("LinkedController", Tag.TAG_LONG)) {
            linkedControllerPos = BlockPos.of(tag.getLong("LinkedController"));
        } else {
            linkedControllerPos = null;
        }
    }
}
