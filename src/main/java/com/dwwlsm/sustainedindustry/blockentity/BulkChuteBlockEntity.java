package com.dwwlsm.sustainedindustry.blockentity;

import com.dwwlsm.sustainedindustry.SustainedConfig;
import com.dwwlsm.sustainedindustry.api.IBulkItemHandler;
import com.dwwlsm.sustainedindustry.api.ItemKey;
import com.dwwlsm.sustainedindustry.block.BulkChuteBlock;
import com.dwwlsm.sustainedindustry.registry.ModBlockEntities;
import com.dwwlsm.sustainedindustry.registry.ModCapabilities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Purpose:
 *   Event-driven, CPU-friendly atomic batch transfer chute (64 or 512 items per transfer).
 *   Uses {@link IBulkItemHandler#stateVersion()} version-comparison sleep for near-0 ns idle
 *   overhead between Sustained Industry containers, and 1->2->4->8->20 tick exponential backoff
 *   with instant neighbor-change wakeups when interfacing with external {@link IItemHandler}s.
 *
 * Invariants:
 *   - Strictly verifies {@code level.isLoaded(srcPos) && level.isLoaded(dstPos)} before querying
 *     capabilities, preventing accidental chunk force-loading across chunk boundaries.
 *   - Never duplicates or voids items: every transfer simulates destination acceptance before
 *     committing extraction from the source.
 *   - Backoff index is always bounded within {@code [0, BACKOFF_STEPS.length - 1]}.
 *
 * Boundaries:
 *   - Pulls strictly from {@code facing.getOpposite()} and pushes strictly to {@code facing}.
 *   - Holds zero internal inventory; operates purely as a zero-buffer atomic conduit.
 *
 * Side Effects:
 *   - Moves items between adjacent containers on server tick and persists ghost filter / batch mode.
 */
public final class BulkChuteBlockEntity extends BlockEntity {

    private static final int[] BACKOFF_STEPS = {1, 2, 4, 8, 20};

    @Nullable
    private ItemKey ghostFilter;
    private long lastSrcVersion = Long.MIN_VALUE;
    private long lastDstVersion = Long.MIN_VALUE;
    private int backoffIndex = 0;
    private int sleepCountdown = 0;

    public BulkChuteBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BULK_CHUTE.get(), pos, state);
    }

    @Nullable
    public ItemKey getGhostFilter() {
        return ghostFilter;
    }

    public void setGhostFilter(@Nullable ItemKey filter) {
        this.ghostFilter = filter;
        wakeUp();
        setChanged();
    }

    public int getBatchSize() {
        boolean bulk = getBlockState().getValue(BulkChuteBlock.BULK_MODE);
        return bulk ? SustainedConfig.chuteMaxBatchSize() : SustainedConfig.chuteBaseBatchSize();
    }

    public boolean toggleBulkMode() {
        if (level == null || level.isClientSide) {
            return false;
        }
        boolean next = !getBlockState().getValue(BulkChuteBlock.BULK_MODE);
        level.setBlock(worldPosition, getBlockState().setValue(BulkChuteBlock.BULK_MODE, next), Block.UPDATE_ALL);
        wakeUp();
        setChanged();
        return next;
    }

    public void wakeUp() {
        this.lastSrcVersion = Long.MIN_VALUE;
        this.lastDstVersion = Long.MIN_VALUE;
        this.backoffIndex = 0;
        this.sleepCountdown = 0;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BulkChuteBlockEntity chute) {
        if (level.isClientSide) {
            return;
        }
        Direction facing = state.getValue(BulkChuteBlock.FACING);
        BlockPos srcPos = pos.relative(facing.getOpposite());
        BlockPos dstPos = pos.relative(facing);

        // Hard invariant: never touch or force-load unloaded neighbor chunks
        if (!level.isLoaded(srcPos) || !level.isLoaded(dstPos)) {
            return;
        }

        IBulkItemHandler srcBulk = level.getCapability(ModCapabilities.BULK_ITEM, srcPos, facing);
        IBulkItemHandler dstBulk = level.getCapability(ModCapabilities.BULK_ITEM, dstPos, facing.getOpposite());

        // Fast path: Sustained Industry <-> Sustained Industry with O(1) version sleep
        if (srcBulk != null && dstBulk != null) {
            long sv = srcBulk.stateVersion();
            long dv = dstBulk.stateVersion();
            if (sv == chute.lastSrcVersion && dv == chute.lastDstVersion) {
                return;
            }
            chute.transferBulkToBulk(srcBulk, dstBulk, chute.getBatchSize());
            chute.lastSrcVersion = srcBulk.stateVersion();
            chute.lastDstVersion = dstBulk.stateVersion();
            return;
        }

        // External / mixed path with 1->2->4->8->20 tick exponential backoff
        if (chute.sleepCountdown > 0) {
            chute.sleepCountdown--;
            return;
        }

        boolean moved = false;
        int batch = chute.getBatchSize();

        if (srcBulk != null) {
            IItemHandler dstExt = level.getCapability(Capabilities.ItemHandler.BLOCK, dstPos, facing.getOpposite());
            if (dstExt != null) {
                moved = chute.transferBulkToExternal(srcBulk, dstExt, batch);
            }
        } else if (dstBulk != null) {
            IItemHandler srcExt = level.getCapability(Capabilities.ItemHandler.BLOCK, srcPos, facing);
            if (srcExt != null) {
                moved = chute.transferExternalToBulk(srcExt, dstBulk, batch);
            }
        } else {
            IItemHandler srcExt = level.getCapability(Capabilities.ItemHandler.BLOCK, srcPos, facing);
            IItemHandler dstExt = level.getCapability(Capabilities.ItemHandler.BLOCK, dstPos, facing.getOpposite());
            if (srcExt != null && dstExt != null) {
                moved = chute.transferExternalToExternal(srcExt, dstExt, batch);
            }
        }

        if (moved) {
            chute.backoffIndex = 0;
            chute.sleepCountdown = 0;
        } else {
            chute.sleepCountdown = BACKOFF_STEPS[chute.backoffIndex] - 1;
            if (chute.backoffIndex < BACKOFF_STEPS.length - 1) {
                chute.backoffIndex++;
            }
        }
    }

    private boolean transferBulkToBulk(IBulkItemHandler src, IBulkItemHandler dst, int batchSize) {
        ItemKey target = ghostFilter != null ? ghostFilter : src.peekDefault();
        if (target == null) {
            return false;
        }
        long available = src.extractBulk(target, batchSize, true);
        if (available <= 0L) {
            return false;
        }
        long accepted = dst.insertBulk(target, available, true);
        if (accepted <= 0L) {
            return false;
        }
        long extracted = src.extractBulk(target, accepted, false);
        if (extracted <= 0L) {
            return false;
        }
        long inserted = dst.insertBulk(target, extracted, false);
        if (inserted < extracted) {
            // Defensive rollback if destination changed mid-call
            src.insertBulk(target, extracted - inserted, false);
        }
        return inserted > 0L;
    }

    private boolean transferBulkToExternal(IBulkItemHandler src, IItemHandler dst, int batchSize) {
        ItemKey target = ghostFilter != null ? ghostFilter : src.peekDefault();
        if (target == null) {
            return false;
        }
        long remaining = Math.min(batchSize, src.extractBulk(target, batchSize, true));
        if (remaining <= 0L) {
            return false;
        }
        int maxStack = target.getMaxStackSize();
        long movedTotal = 0L;
        for (int slot = 0; slot < dst.getSlots() && remaining > 0L; slot++) {
            int attempt = (int) Math.min(remaining, maxStack);
            ItemStack probe = target.toStack(attempt);
            ItemStack simRem = dst.insertItem(slot, probe, true);
            int canAccept = attempt - simRem.getCount();
            if (canAccept <= 0) {
                continue;
            }
            long extracted = src.extractBulk(target, canAccept, false);
            if (extracted <= 0L) {
                break;
            }
            ItemStack leftover = dst.insertItem(slot, target.toStack((int) extracted), false);
            if (!leftover.isEmpty()) {
                src.insertBulk(target, leftover.getCount(), false);
            }
            long actualMoved = extracted - leftover.getCount();
            movedTotal += actualMoved;
            remaining -= actualMoved;
        }
        return movedTotal > 0L;
    }

    private boolean transferExternalToBulk(IItemHandler src, IBulkItemHandler dst, int batchSize) {
        long remaining = batchSize;
        long movedTotal = 0L;
        for (int slot = 0; slot < src.getSlots() && remaining > 0L; slot++) {
            ItemStack inSlot = src.getStackInSlot(slot);
            if (inSlot.isEmpty() || ItemKey.isContainerBomb(inSlot)) {
                continue;
            }
            ItemKey key = ItemKey.of(inSlot);
            if (ghostFilter != null && !ghostFilter.equals(key)) {
                continue;
            }
            int want = (int) Math.min(remaining, inSlot.getCount());
            ItemStack simExtracted = src.extractItem(slot, want, true);
            if (simExtracted.isEmpty()) {
                continue;
            }
            long canInsert = dst.insertBulk(key, simExtracted.getCount(), true);
            if (canInsert <= 0L) {
                continue;
            }
            ItemStack extracted = src.extractItem(slot, (int) canInsert, false);
            if (extracted.isEmpty()) {
                continue;
            }
            long inserted = dst.insertBulk(key, extracted.getCount(), false);
            if (inserted < extracted.getCount()) {
                src.insertItem(slot, extracted.copyWithCount((int) (extracted.getCount() - inserted)), false);
            }
            movedTotal += inserted;
            remaining -= inserted;
        }
        return movedTotal > 0L;
    }

    private boolean transferExternalToExternal(IItemHandler src, IItemHandler dst, int batchSize) {
        int remaining = batchSize;
        int movedTotal = 0;
        for (int s = 0; s < src.getSlots() && remaining > 0; s++) {
            ItemStack inSlot = src.getStackInSlot(s);
            if (inSlot.isEmpty()) {
                continue;
            }
            if (ghostFilter != null && !ghostFilter.matches(inSlot)) {
                continue;
            }
            int want = Math.min(remaining, inSlot.getCount());
            ItemStack simOut = src.extractItem(s, want, true);
            if (simOut.isEmpty()) {
                continue;
            }
            int canMove = simOut.getCount();
            for (int d = 0; d < dst.getSlots() && canMove > 0 && remaining > 0; d++) {
                ItemStack simLeft = dst.insertItem(d, simOut.copyWithCount(canMove), true);
                int accepted = canMove - simLeft.getCount();
                if (accepted <= 0) {
                    continue;
                }
                ItemStack actual = src.extractItem(s, accepted, false);
                if (actual.isEmpty()) {
                    break;
                }
                ItemStack leftover = dst.insertItem(d, actual, false);
                if (!leftover.isEmpty()) {
                    src.insertItem(s, leftover, false);
                }
                int moved = actual.getCount() - leftover.getCount();
                movedTotal += moved;
                remaining -= moved;
                canMove -= moved;
            }
        }
        return movedTotal > 0;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (ghostFilter != null) {
            CompoundTag ft = ghostFilter.save(registries);
            if (ft != null) {
                tag.put("GhostFilter", ft);
            }
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("GhostFilter")) {
            ghostFilter = ItemKey.load(tag.getCompound("GhostFilter"), registries);
        } else {
            ghostFilter = null;
        }
    }
}
