package com.dwwlsm.sustainedindustry.blockentity;

import com.dwwlsm.sustainedindustry.SustainedConfig;
import com.dwwlsm.sustainedindustry.api.HeapOutputMode;
import com.dwwlsm.sustainedindustry.api.IBulkItemHandler;
import com.dwwlsm.sustainedindustry.api.ItemKey;
import com.dwwlsm.sustainedindustry.api.VaultContentsData;
import com.dwwlsm.sustainedindustry.block.HeapVaultBlock;
import com.dwwlsm.sustainedindustry.registry.ModBlockEntities;
import com.dwwlsm.sustainedindustry.storage.HeapVaultStorage;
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
 *   BlockEntity backing the Heap Vault multiblock, wrapping {@link HeapVaultStorage} with
 *   O(1) keyed storage, lazy OFF/MAX/MIN priority draining, synchronized BlockState visuals,
 *   and lossless DataComponent boxing/restoration via {@link VaultContentsData}.
 *
 * Invariants:
 *   - All members in a formed cuboid mirror the controller's {@code fill_level} and {@code mode}.
 *
 * Boundaries:
 *   - Does not tick; updates reactively on bulk/item operations and wrench mode cycling.
 *
 * Side Effects:
 *   - Persists hash-map inventory & mode to NBT and propagates visual state changes to member blocks.
 */
public final class HeapVaultBlockEntity extends AbstractVaultBlockEntity {

    private final HeapVaultStorage storage;
    private HeapOutputMode lastVisualMode = null;

    public HeapVaultBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HEAP_VAULT.get(), pos, state);
        this.storage = new HeapVaultStorage(
                SustainedConfig.vaultCapacityPerBlock(),
                HeapVaultStorage.DEFAULT_MAX_UNIQUE_TYPES,
                this::onHeapChanged
        );
    }

    public HeapVaultStorage getLocalStorage() {
        return storage;
    }

    public HeapVaultBlockEntity getControllerVault() {
        return (HeapVaultBlockEntity) resolveController();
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
        List<VaultContentsData.VaultEntry> entries = new ArrayList<>(storage.uniqueTypeCount());
        for (HeapVaultStorage.StoredEntry e : storage.snapshotEntries()) {
            if (e.count() > 0L) {
                entries.add(new VaultContentsData.VaultEntry(e.key(), e.count()));
            }
        }
        return entries.isEmpty() ? null : new VaultContentsData(false, storage.mode(), entries);
    }

    @Override
    public void restoreContentsData(VaultContentsData data) {
        if (data == null || data.isEmpty()) {
            return;
        }
        storage.setMode(data.heapMode());
        long requiredCap = Math.max(storage.capacity(), data.totalCount());
        storage.setCapacity(requiredCap);
        for (VaultContentsData.VaultEntry entry : data.entries()) {
            storage.insertBulk(entry.key(), entry.count(), false);
        }
    }

    private void onHeapChanged() {
        setChanged();
        if (level != null && !level.isClientSide && isController()) {
            int currentFill = computeFillLevel();
            HeapOutputMode currentMode = storage.mode();
            if (currentFill != lastVisualFillLevel || currentMode != lastVisualMode) {
                lastVisualFillLevel = currentFill;
                lastVisualMode = currentMode;
                syncVisualStateToMembers();
            }
        }
    }

    public HeapOutputMode cycleMode() {
        HeapVaultBlockEntity ctrl = getControllerVault();
        HeapOutputMode next = ctrl.storage.cycleMode();
        ctrl.syncVisualStateToMembers();
        return next;
    }

    @Override
    protected void applyVisualStateToBlock(BlockPos pos, int fillLevel) {
        if (level == null) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof HeapVaultBlock) {
            HeapOutputMode mode = storage.mode();
            if (state.getValue(HeapVaultBlock.FILL_LEVEL) != fillLevel || state.getValue(HeapVaultBlock.MODE) != mode) {
                level.setBlock(pos,
                        state.setValue(HeapVaultBlock.FILL_LEVEL, fillLevel).setValue(HeapVaultBlock.MODE, mode),
                        Block.UPDATE_CLIENTS);
            }
        }
    }

    public Component buildStatusMessage() {
        HeapVaultBlockEntity ctrl = getControllerVault();
        HeapVaultStorage s = ctrl.storage;
        int pct = s.capacity() > 0 ? (int) Math.min(100L, (s.totalCount() * 100L) / s.capacity()) : 0;
        ItemKey next = s.peekDefault();
        Component nextText = next == null
                ? Component.translatable("message.sustained_industry.vault.empty")
                : Component.literal(next.toStack(1).getHoverName().getString() + " ×" + s.getCount(next));
        return Component.translatable(
                "message.sustained_industry.vault.heap_status",
                s.totalCount(), s.capacity(), pct, s.uniqueTypeCount(),
                Component.translatable(s.mode().translationKey()), nextText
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
