package com.dwwlsm.sustainedindustry.blockentity;

import com.dwwlsm.sustainedindustry.SustainedConfig;
import com.dwwlsm.sustainedindustry.api.IBulkItemHandler;
import com.dwwlsm.sustainedindustry.api.VaultContentsData;
import com.dwwlsm.sustainedindustry.registry.ModDataComponents;
import com.dwwlsm.sustainedindustry.storage.VaultItemHandlerAdapter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Purpose:
 *   Shared multiblock controller/proxy base for {@link StackVaultBlockEntity} and
 *   {@link HeapVaultBlockEntity}. Forwards all {@link IBulkItemHandler} and 2-slot
 *   {@link IItemHandler} capabilities from any shell block directly to the cuboid controller,
 *   enforces zero-spam visual synchronization (only updating BlockState on coarse fill-level
 *   or mode transitions), and integrates with Minecraft 1.21.1 implicit DataComponents for
 *   unified, dupe-free, zero-loss loot-table boxing and placement restoration.
 *
 * Invariants:
 *   - If {@code controllerPos.equals(worldPosition)}, this entity is the active controller.
 *   - Proxy blocks never hold independent items once linked to a valid controller.
 *   - {@code onStorageChanged()} calls {@code setChanged()} without triggering full
 *     {@code sendBlockUpdated} packets.
 *   - Item drops are handled exclusively via the block loot table's {@code copy_components}
 *     path; {@code onRemove} never spawns duplicate BlockItems or truncates item stacks.
 *
 * Boundaries:
 *   - Capability lookups validate {@code level.isLoaded(controllerPos)} to avoid chunk-loading leaks.
 *
 * Side Effects:
 *   - Marks chunks dirty on storage changes and updates member BlockStates strictly when visual
 *     threshold {@code fill_level (0..4)} or mode changes.
 */
public abstract class AbstractVaultBlockEntity extends BlockEntity {

    protected BlockPos controllerPos;
    protected final List<BlockPos> memberPositions = new ArrayList<>();
    protected int lastVisualFillLevel = -1;

    @Nullable
    protected VaultContentsData pendingDropContents;
    protected boolean breakHandled = false;

    protected AbstractVaultBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        this.controllerPos = pos;
        this.memberPositions.add(pos);
    }

    public boolean isController() {
        return controllerPos.equals(worldPosition);
    }

    public BlockPos getControllerPos() {
        return controllerPos;
    }

    public List<BlockPos> getMemberPositions() {
        return List.copyOf(memberPositions);
    }

    public int getVolume() {
        return Math.max(1, memberPositions.size());
    }

    public AbstractVaultBlockEntity resolveController() {
        if (isController() || level == null || !level.isLoaded(controllerPos)) {
            return this;
        }
        BlockEntity be = level.getBlockEntity(controllerPos);
        if (be != null && be.getClass() == this.getClass()) {
            return (AbstractVaultBlockEntity) be;
        }
        return this;
    }

    public abstract IBulkItemHandler getLocalBulkHandler();

    public abstract int computeFillLevel();

    protected abstract void setLocalCapacity(long capacity);

    protected abstract void applyVisualStateToBlock(BlockPos pos, int fillLevel);

    @Nullable
    public abstract VaultContentsData snapshotContentsData();

    public abstract void restoreContentsData(VaultContentsData data);

    public void setPendingDropContents(@Nullable VaultContentsData data) {
        this.pendingDropContents = (data != null && !data.isEmpty()) ? data : null;
    }

    @Nullable
    public VaultContentsData getPendingDropContents() {
        return pendingDropContents;
    }

    public void markBreakHandled() {
        this.breakHandled = true;
    }

    public IBulkItemHandler getBulkHandler() {
        return resolveController().getLocalBulkHandler();
    }

    public IItemHandler getItemHandler() {
        return new VaultItemHandlerAdapter(getBulkHandler());
    }

    public void configureAsController(List<BlockPos> members, long newCapacity) {
        this.controllerPos = this.worldPosition;
        this.memberPositions.clear();
        this.memberPositions.addAll(members);
        setLocalCapacity(newCapacity);
        setChanged();
    }

    public void configureAsProxy(BlockPos newControllerPos) {
        this.controllerPos = newControllerPos;
        this.memberPositions.clear();
        this.memberPositions.add(this.worldPosition);
        setLocalCapacity(SustainedConfig.vaultCapacityPerBlock());
        setChanged();
    }

    public void configureAsStandalone(long standaloneCapacity) {
        this.controllerPos = this.worldPosition;
        this.memberPositions.clear();
        this.memberPositions.add(this.worldPosition);
        long effectiveCap = Math.max(standaloneCapacity, getLocalBulkHandler().totalCount());
        setLocalCapacity(effectiveCap);
        setChanged();
        syncVisualStateToMembers();
    }

    /**
     * Zero-spam change hook: marks chunk dirty and only updates BlockState if fill_level changed.
     */
    protected void onStorageChanged() {
        setChanged();
        if (level != null && !level.isClientSide && isController()) {
            int currentFill = computeFillLevel();
            if (currentFill != lastVisualFillLevel) {
                lastVisualFillLevel = currentFill;
                syncVisualStateToMembers();
            }
        }
    }

    public void syncVisualStateToMembers() {
        if (level == null || level.isClientSide) {
            return;
        }
        int fill = computeFillLevel();
        lastVisualFillLevel = fill;
        if (memberPositions.isEmpty()) {
            applyVisualStateToBlock(worldPosition, fill);
        } else {
            for (BlockPos p : memberPositions) {
                if (level.isLoaded(p)) {
                    applyVisualStateToBlock(p, fill);
                }
            }
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (!ModDataComponents.VAULT_CONTENTS.isBound()) {
            return;
        }
        VaultContentsData toAttach = breakHandled
                ? pendingDropContents
                : (isController() ? snapshotContentsData() : null);
        if (toAttach != null && !toAttach.isEmpty()) {
            components.set(ModDataComponents.VAULT_CONTENTS.get(), toAttach);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput componentInput) {
        super.applyImplicitComponents(componentInput);
        if (!ModDataComponents.VAULT_CONTENTS.isBound()) {
            return;
        }
        VaultContentsData data = componentInput.get(ModDataComponents.VAULT_CONTENTS.get());
        if (data != null && !data.isEmpty()) {
            restoreContentsData(data);
            setChanged();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("ControllerPos", controllerPos.asLong());
        ListTag members = new ListTag();
        for (BlockPos p : memberPositions) {
            members.add(LongTag.valueOf(p.asLong()));
        }
        tag.put("Members", members);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("ControllerPos", Tag.TAG_LONG)) {
            controllerPos = BlockPos.of(tag.getLong("ControllerPos"));
        } else {
            controllerPos = worldPosition;
        }
        memberPositions.clear();
        ListTag members = tag.getList("Members", Tag.TAG_LONG);
        for (int i = 0; i < members.size(); i++) {
            memberPositions.add(BlockPos.of(((LongTag) members.get(i)).getAsLong()));
        }
        if (memberPositions.isEmpty()) {
            memberPositions.add(worldPosition);
        }
    }
}
