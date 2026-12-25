package com.dwwlsm.sustainedindustry.blockentity;

import com.dwwlsm.sustainedindustry.api.IBulkItemHandler;
import com.dwwlsm.sustainedindustry.api.ItemKey;
import com.dwwlsm.sustainedindustry.api.PalletData;
import com.dwwlsm.sustainedindustry.block.PalletPackerBlock;
import com.dwwlsm.sustainedindustry.item.BulkPalletItem;
import com.dwwlsm.sustainedindustry.registry.ModBlockEntities;
import com.dwwlsm.sustainedindustry.storage.HeapVaultStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Purpose:
 *   Dual-mode industrial Pallet Packer / Unpacker converting 64 or 512 identical bulk items
 *   losslessly into a single {@code bulk_pallet} item (or unpacking a filled pallet back into
 *   bulk storage). Runs at 20 FE/t, with a no-power redstone pulse / manual trigger fallback.
 *
 * Invariants:
 *   - Strict item conservation: packing removes exactly {@code targetBatch} items from internal
 *     bulk storage and yields 1 filled pallet of {@code targetBatch}; unpacking consumes 1 filled
 *     pallet only when internal bulk storage has space for all {@code data.count()} items.
 *   - Anti-nesting: {@link BulkPalletItem} and container bombs are rejected from the loose buffer.
 *
 * Boundaries:
 *   - Exposes {@link IBulkItemHandler} (internal loose buffer), 2-slot {@link IItemHandler}
 *     (Slot 0 = loose buffer view, Slot 1 = pallet slot), and {@link IEnergyStorage}.
 *
 * Side Effects:
 *   - Updates {@link PalletPackerBlock#ACTIVE} only when transitioning between idle and busy.
 */
public final class PalletPackerBlockEntity extends BlockEntity {

    public static final int ENERGY_CAPACITY = 20_000;
    public static final int ENERGY_PER_TICK = 20;
    public static final int CYCLE_TICKS = 20;
    private static final long BUFFER_CAPACITY = 4096L;

    private final HeapVaultStorage looseBuffer;
    private final EnergyStorage energy = new EnergyStorage(ENERGY_CAPACITY, 400, 0);
    private ItemStack palletSlot = ItemStack.EMPTY;
    private int targetBatch = PalletData.STANDARD_COUNT;
    private int progress = 0;
    private boolean lastRedstonePowered = false;

    private final IBulkItemHandler bulkInterface = new IBulkItemHandler() {
        @Override
        public long stateVersion() {
            return looseBuffer.stateVersion();
        }

        @Override
        public long capacity() {
            return looseBuffer.capacity();
        }

        @Override
        public long totalCount() {
            return looseBuffer.totalCount();
        }

        @Override
        public long insertBulk(ItemKey key, long amount, boolean simulate) {
            if (!BulkPalletItem.canPackItem(key)) {
                return 0L;
            }
            return looseBuffer.insertBulk(key, amount, simulate);
        }

        @Override
        public long extractBulk(ItemKey key, long amount, boolean simulate) {
            return looseBuffer.extractBulk(key, amount, simulate);
        }

        @Override
        public ItemKey peekDefault() {
            return looseBuffer.peekDefault();
        }

        @Override
        public long getCount(ItemKey key) {
            return looseBuffer.getCount(key);
        }
    };

    private final IItemHandler itemHandler = new IItemHandler() {
        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            if (slot == 1) {
                return palletSlot;
            }
            if (slot == 0) {
                ItemKey key = looseBuffer.peekDefault();
                if (key == null) {
                    return ItemStack.EMPTY;
                }
                long count = looseBuffer.getCount(key);
                return key.toStack((int) Math.min(count, key.getMaxStackSize()));
            }
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty()) {
                return ItemStack.EMPTY;
            }
            if (stack.getItem() instanceof BulkPalletItem) {
                if (slot != 1 && !isUnpackMode()) {
                    return stack;
                }
                if (!isUnpackMode() || !palletSlot.isEmpty() || BulkPalletItem.getPalletData(stack) == null) {
                    return stack;
                }
                if (!simulate) {
                    palletSlot = stack.copyWithCount(1);
                    setChanged();
                }
                return stack.getCount() > 1 ? stack.copyWithCount(stack.getCount() - 1) : ItemStack.EMPTY;
            }
            // Loose item insertion (allowed in Pack mode on Slot 0)
            if (isUnpackMode() || slot != 0 || ItemKey.isContainerBomb(stack)) {
                return stack;
            }
            ItemKey key = ItemKey.of(stack);
            long inserted = bulkInterface.insertBulk(key, stack.getCount(), simulate);
            if (inserted <= 0L) {
                return stack;
            }
            return inserted >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount((int) (stack.getCount() - inserted));
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (amount <= 0) {
                return ItemStack.EMPTY;
            }
            if (slot == 1) {
                if (isUnpackMode() || palletSlot.isEmpty()) {
                    return ItemStack.EMPTY;
                }
                ItemStack out = palletSlot.copy();
                if (!simulate) {
                    palletSlot = ItemStack.EMPTY;
                    setChanged();
                }
                return out;
            }
            if (slot == 0) {
                ItemKey key = looseBuffer.peekDefault();
                if (key == null) {
                    return ItemStack.EMPTY;
                }
                int capped = Math.min(amount, key.getMaxStackSize());
                long extracted = looseBuffer.extractBulk(key, capped, simulate);
                return extracted > 0L ? key.toStack((int) extracted) : ItemStack.EMPTY;
            }
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == 1 ? 1 : 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == 1) {
                return stack.getItem() instanceof BulkPalletItem;
            }
            return slot == 0 && !ItemKey.isContainerBomb(stack) && !(stack.getItem() instanceof BulkPalletItem);
        }
    };

    public PalletPackerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PALLET_PACKER.get(), pos, state);
        this.looseBuffer = new HeapVaultStorage(BUFFER_CAPACITY, 32, this::setChanged);
    }

    public boolean isUnpackMode() {
        return getBlockState().getValue(PalletPackerBlock.UNPACK);
    }

    public int getTargetBatch() {
        return targetBatch;
    }

    public IBulkItemHandler getBulkHandler() {
        return bulkInterface;
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    public IEnergyStorage getEnergyStorage() {
        return energy;
    }

    public boolean toggleMode() {
        if (level == null || level.isClientSide) {
            return false;
        }
        boolean nextUnpack = !isUnpackMode();
        level.setBlock(worldPosition, getBlockState().setValue(PalletPackerBlock.UNPACK, nextUnpack), Block.UPDATE_ALL);
        progress = 0;
        setChanged();
        return nextUnpack;
    }

    public int toggleBatchSize() {
        this.targetBatch = (this.targetBatch == PalletData.STANDARD_COUNT)
                ? PalletData.LARGE_COUNT
                : PalletData.STANDARD_COUNT;
        setChanged();
        return this.targetBatch;
    }

    /**
     * Allows low-speed manual or redstone-pulse operation even without FE power.
     */
    public boolean triggerManualOperation() {
        if (level == null || level.isClientSide) {
            return false;
        }
        return executeOneCycle();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PalletPackerBlockEntity packer) {
        if (level.isClientSide) {
            return;
        }
        boolean powered = level.hasNeighborSignal(pos);
        if (powered && !packer.lastRedstonePowered) {
            packer.executeOneCycle();
        }
        packer.lastRedstonePowered = powered;

        boolean canWork = packer.canPerformCycle();
        boolean active = false;
        if (canWork && packer.energy.getEnergyStored() >= ENERGY_PER_TICK) {
            packer.energy.extractEnergy(ENERGY_PER_TICK, false);
            packer.progress++;
            active = true;
            if (packer.progress >= CYCLE_TICKS) {
                packer.progress = 0;
                packer.executeOneCycle();
            }
            packer.setChanged();
        } else if (!canWork && packer.progress > 0) {
            packer.progress = 0;
        }

        if (state.getValue(PalletPackerBlock.ACTIVE) != active) {
            level.setBlock(pos, state.setValue(PalletPackerBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }

    private boolean canPerformCycle() {
        if (isUnpackMode()) {
            PalletData data = BulkPalletItem.getPalletData(palletSlot);
            return data != null && (looseBuffer.capacity() - looseBuffer.totalCount()) >= data.count();
        }
        if (!palletSlot.isEmpty()) {
            return false;
        }
        return findPackableKey() != null;
    }

    private ItemKey findPackableKey() {
        for (HeapVaultStorage.StoredEntry entry : looseBuffer.snapshotEntries()) {
            if (entry.count() >= targetBatch && BulkPalletItem.canPackItem(entry.key())) {
                return entry.key();
            }
        }
        return null;
    }

    private boolean executeOneCycle() {
        if (isUnpackMode()) {
            PalletData data = BulkPalletItem.getPalletData(palletSlot);
            if (data == null) {
                return false;
            }
            long sim = looseBuffer.insertBulk(data.key(), data.count(), true);
            if (sim < data.count()) {
                return false;
            }
            looseBuffer.insertBulk(data.key(), data.count(), false);
            palletSlot = ItemStack.EMPTY;
            setChanged();
            return true;
        } else {
            if (!palletSlot.isEmpty()) {
                return false;
            }
            ItemKey key = findPackableKey();
            if (key == null) {
                return false;
            }
            long extracted = looseBuffer.extractBulk(key, targetBatch, false);
            if (extracted < targetBatch) {
                looseBuffer.insertBulk(key, extracted, false);
                return false;
            }
            palletSlot = BulkPalletItem.createFilled(key, targetBatch);
            setChanged();
            return true;
        }
    }

    public Component buildStatusMessage() {
        Component modeText = Component.translatable(
                isUnpackMode() ? "message.sustained_industry.packer.mode_unpack" : "message.sustained_industry.packer.mode_pack"
        );
        return Component.translatable(
                "message.sustained_industry.packer.status",
                modeText, targetBatch, looseBuffer.totalCount(), energy.getEnergyStored(), energy.getMaxEnergyStored()
        );
    }

    public void dropContentsOnBreak() {
        if (level == null || level.isClientSide) {
            return;
        }
        if (!palletSlot.isEmpty()) {
            Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, palletSlot);
            palletSlot = ItemStack.EMPTY;
        }
        for (HeapVaultStorage.StoredEntry entry : looseBuffer.drainAll()) {
            long remaining = entry.count();
            int maxStack = entry.key().getMaxStackSize();
            while (remaining > 0L) {
                int chunk = (int) Math.min(remaining, maxStack);
                Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
                        entry.key().toStack(chunk));
                remaining -= chunk;
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("LooseBuffer", looseBuffer.save(registries));
        tag.putInt("Energy", energy.getEnergyStored());
        tag.putInt("TargetBatch", targetBatch);
        tag.putInt("Progress", progress);
        if (!palletSlot.isEmpty()) {
            tag.put("PalletSlot", palletSlot.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("LooseBuffer")) {
            looseBuffer.load(tag.getCompound("LooseBuffer"), registries);
        }
        int storedEnergy = tag.getInt("Energy");
        energy.receiveEnergy(storedEnergy, false);
        targetBatch = tag.getInt("TargetBatch") == PalletData.LARGE_COUNT ? PalletData.LARGE_COUNT : PalletData.STANDARD_COUNT;
        progress = tag.getInt("Progress");
        if (tag.contains("PalletSlot")) {
            palletSlot = ItemStack.parseOptional(registries, tag.getCompound("PalletSlot"));
        } else {
            palletSlot = ItemStack.EMPTY;
        }
    }
}
