package com.dwwlsm.sustainedindustry.blockentity;

import com.dwwlsm.sustainedindustry.SustainedConfig;
import com.dwwlsm.sustainedindustry.api.HeapOutputMode;
import com.dwwlsm.sustainedindustry.api.IBulkItemHandler;
import com.dwwlsm.sustainedindustry.api.ItemKey;
import com.dwwlsm.sustainedindustry.api.VaultContentsData;
import com.dwwlsm.sustainedindustry.block.StackVaultBlock;
import com.dwwlsm.sustainedindustry.registry.ModBlockEntities;
import com.dwwlsm.sustainedindustry.storage.StackVaultStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Purpose:
 *   BlockEntity backing the Stack Vault multiblock, wrapping {@link StackVaultStorage} with
 *   O(1) LIFO run-length storage, coarse 0..4 fill-level BlockState visualization, and lossless
 *   DataComponent boxing/restoration via {@link VaultContentsData}.
 *
 * Invariants:
 *   - Only the canonical controller stores active runs; proxy blocks forward all capability calls.
 *
 * Boundaries:
 *   - Does not tick; purely reactive to capability calls and player inspection.
 *
 * Side Effects:
 *   - Persists run-length stack to NBT and updates {@link StackVaultBlock#FILL_LEVEL} only on tier crossings.
 */
public final class StackVaultBlockEntity extends AbstractVaultBlockEntity {

    private final StackVaultStorage storage;

    public StackVaultBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STACK_VAULT.get(), pos, state);
        this.storage = new StackVaultStorage(
                SustainedConfig.vaultCapacityPerBlock(),
                StackVaultStorage.DEFAULT_MAX_RUNS,
                this::onStorageChanged
        );
    }

    public StackVaultStorage getLocalStorage() {
        return storage;
    }

    public StackVaultBlockEntity getControllerVault() {
        return (StackVaultBlockEntity) resolveController();
    }

    @Override
    public IBulkItemHandler getLocalBulkHandler() {
        return storage;
    }

    @Override
    public int computeFillLevel() {
        return storage.fillLevel();
    }

    @Override
    protected void setLocalCapacity(long capacity) {
        storage.setCapacity(capacity);
    }

    @Override
    @Nullable
    public VaultContentsData snapshotContentsData() {
        if (storage.isEmpty()) {
            return null;
        }
        List<VaultContentsData.VaultEntry> entries = new ArrayList<>(storage.runCount());
        for (StackVaultStorage.StackEntry run : storage.snapshotRuns()) {
            if (run.count > 0L) {
                entries.add(new VaultContentsData.VaultEntry(run.key, run.count));
            }
        }
        return entries.isEmpty() ? null : new VaultContentsData(true, HeapOutputMode.OFF, entries);
    }

    @Override
    public void restoreContentsData(VaultContentsData data) {
        if (data == null || data.isEmpty()) {
            return;
        }
        long requiredCap = Math.max(storage.capacity(), data.totalCount());
        storage.setCapacity(requiredCap);
        for (VaultContentsData.VaultEntry entry : data.entries()) {
            storage.insertBulk(entry.key(), entry.count(), false);
        }
    }

    @Override
    protected void applyVisualStateToBlock(BlockPos pos, int fillLevel) {
        if (level == null) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof StackVaultBlock && state.getValue(StackVaultBlock.FILL_LEVEL) != fillLevel) {
            level.setBlock(pos, state.setValue(StackVaultBlock.FILL_LEVEL, fillLevel), Block.UPDATE_CLIENTS);
        }
    }

    public Component buildStatusMessage() {
        StackVaultBlockEntity ctrl = getControllerVault();
        StackVaultStorage s = ctrl.storage;
        int pct = s.capacity() > 0 ? (int) Math.min(100L, (s.totalCount() * 100L) / s.capacity()) : 0;
        ItemKey top = s.peekDefault();
        Component topText = top == null
                ? Component.translatable("message.sustained_industry.vault.empty")
                : Component.literal(top.toStack(1).getHoverName().getString() + " ×" + s.getCount(top));
        return Component.translatable(
                "message.sustained_industry.vault.stack_status",
                s.totalCount(), s.capacity(), pct, s.runCount(), ctrl.getVolume(), topText
        );
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Storage", storage.save(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Storage")) {
            storage.load(tag.getCompound("Storage"), registries);
        }
    }
}
