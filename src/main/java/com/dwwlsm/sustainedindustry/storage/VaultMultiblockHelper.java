package com.dwwlsm.sustainedindustry.storage;

import com.dwwlsm.sustainedindustry.SustainedConfig;
import com.dwwlsm.sustainedindustry.api.HeapOutputMode;
import com.dwwlsm.sustainedindustry.api.ItemKey;
import com.dwwlsm.sustainedindustry.api.VaultContentsData;
import com.dwwlsm.sustainedindustry.blockentity.AbstractVaultBlockEntity;
import com.dwwlsm.sustainedindustry.blockentity.HeapVaultBlockEntity;
import com.dwwlsm.sustainedindustry.blockentity.StackVaultBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Purpose:
 *   Zero-loss cuboid multiblock manager for Stack Vaults and Heap Vaults.
 *   Enforces read-only preflight validation (capacity, {@code maxRuns}, {@code maxUniqueTypes})
 *   before any merge so existing vaults are never drained or truncated on refusal, and performs
 *   break-first lossless inventory migration into surviving members with DataComponent boxing
 *   for any remaining/last-block items.
 *
 * Invariants:
 *   - Formed cuboid dimensions sorted {@code d0 <= d1 <= d2} always satisfy {@code d0 <= 3},
 *     {@code d1 <= 3}, and {@code d2 <= 16}.
 *   - Every member block in a formed cuboid points its {@code controllerPos} to the cuboid's
 *     minimum corner {@code (minX, minY, minZ)}.
 *   - Total item count is strictly 100% conserved across merges, refused merges, partial breaks,
 *     degradations, and last-block removals.
 *
 * Boundaries:
 *   - Runs exclusively on server-side placement/removal/break-guard hooks and pure unit tests.
 *   - Never crosses unloaded chunks ({@link Level#isLoaded(BlockPos)}).
 *
 * Side Effects:
 *   - Mutates {@code controllerPos}, {@code memberPositions}, storage capacities, pending drop
 *     components, and coarse visual BlockStates on affected vault block entities.
 */
public final class VaultMultiblockHelper {

    public static final int MAX_CROSS_SECTION = 3;
    public static final int MAX_LENGTH = 16;

    public record MergePreflightResult(
            boolean allowed,
            @Nullable String denialMessageKey,
            long metricActual,
            long metricLimit
    ) {
        public static MergePreflightResult ok(long totalItems, long complexityCount) {
            return new MergePreflightResult(true, null, totalItems, complexityCount);
        }

        public static MergePreflightResult deny(String key, long actual, long limit) {
            return new MergePreflightResult(false, key, actual, limit);
        }
    }

    public record CuboidGroup(BlockPos controllerPos, List<BlockPos> members) {
        public long capacity() {
            return members.size() * SustainedConfig.vaultCapacityPerBlock();
        }
    }

    private VaultMultiblockHelper() {
    }

    public static boolean isValidCuboidDimensions(int dx, int dy, int dz) {
        if (dx <= 0 || dy <= 0 || dz <= 0) {
            return false;
        }
        int[] dims = new int[]{dx, dy, dz};
        Arrays.sort(dims);
        return dims[0] <= MAX_CROSS_SECTION && dims[1] <= MAX_CROSS_SECTION && dims[2] <= MAX_LENGTH;
    }

    /**
     * Pure read-only preflight check for merging multiple {@link StackVaultStorage} instances.
     * Verifies total item count against {@code targetCapacity} and merged run count (accounting
     * for adjacent same-key coalescing) against {@code maxRuns} without mutating any storage.
     */
    public static MergePreflightResult preflightStackMerge(
            List<StackVaultStorage> sources,
            long targetCapacity,
            int maxRuns
    ) {
        long totalItems = 0L;
        int mergedRuns = 0;
        ItemKey lastKey = null;

        for (StackVaultStorage s : sources) {
            totalItems += s.totalCount();
            for (StackVaultStorage.StackEntry run : s.snapshotRuns()) {
                if (run.count <= 0L) {
                    continue;
                }
                if (!run.key.equals(lastKey)) {
                    mergedRuns++;
                    lastKey = run.key;
                }
            }
        }
        if (totalItems > targetCapacity) {
            return MergePreflightResult.deny("message.sustained_industry.vault.merge_denied_capacity", totalItems, targetCapacity);
        }
        if (mergedRuns > maxRuns) {
            return MergePreflightResult.deny("message.sustained_industry.vault.merge_denied_runs", mergedRuns, maxRuns);
        }
        return MergePreflightResult.ok(totalItems, mergedRuns);
    }

    /**
     * Pure read-only preflight check for merging multiple {@link HeapVaultStorage} instances.
     * Verifies total item count against {@code targetCapacity} and union of unique item types
     * against {@code maxUniqueTypes} without mutating any storage.
     */
    public static MergePreflightResult preflightHeapMerge(
            List<HeapVaultStorage> sources,
            long targetCapacity,
            int maxUniqueTypes
    ) {
        long totalItems = 0L;
        Set<ItemKey> distinctKeys = new HashSet<>();

        for (HeapVaultStorage s : sources) {
            totalItems += s.totalCount();
            for (HeapVaultStorage.StoredEntry e : s.snapshotEntries()) {
                if (e.count() > 0L) {
                    distinctKeys.add(e.key());
                }
            }
        }
        if (totalItems > targetCapacity) {
            return MergePreflightResult.deny("message.sustained_industry.vault.merge_denied_capacity", totalItems, targetCapacity);
        }
        if (distinctKeys.size() > maxUniqueTypes) {
            return MergePreflightResult.deny("message.sustained_industry.vault.merge_denied_types", distinctKeys.size(), maxUniqueTypes);
        }
        return MergePreflightResult.ok(totalItems, distinctKeys.size());
    }

    /**
     * Losslessly migrates items from {@code source} StackVaultStorage into {@code survivors} in order.
     * Any items that cannot fit into surviving storages are returned as a boxed {@link VaultContentsData}
     * (never truncated or deleted); returns {@code null} if 100% of items migrated into survivors.
     */
    @Nullable
    public static VaultContentsData migrateStackOnBreak(
            StackVaultStorage source,
            List<StackVaultStorage> survivors
    ) {
        List<StackVaultStorage.StackEntry> drained = source.drainAll();
        if (drained.isEmpty()) {
            return null;
        }
        List<VaultContentsData.VaultEntry> leftovers = new ArrayList<>();
        for (StackVaultStorage.StackEntry entry : drained) {
            long remaining = entry.count;
            for (StackVaultStorage target : survivors) {
                if (remaining <= 0L) {
                    break;
                }
                long accepted = target.insertBulk(entry.key, remaining, false);
                remaining -= accepted;
            }
            if (remaining > 0L) {
                appendCoalescedEntry(leftovers, entry.key, remaining);
            }
        }
        return leftovers.isEmpty() ? null : new VaultContentsData(true, HeapOutputMode.OFF, leftovers);
    }

    /**
     * Losslessly migrates items from {@code source} HeapVaultStorage into {@code survivors},
     * propagating the source {@link HeapOutputMode} to all survivors and any boxed leftover.
     */
    @Nullable
    public static VaultContentsData migrateHeapOnBreak(
            HeapVaultStorage source,
            List<HeapVaultStorage> survivors
    ) {
        HeapOutputMode mode = source.mode();
        for (HeapVaultStorage target : survivors) {
            target.setMode(mode);
        }
        List<HeapVaultStorage.StoredEntry> drained = source.drainAll();
        if (drained.isEmpty()) {
            return null;
        }
        List<VaultContentsData.VaultEntry> leftovers = new ArrayList<>();
        for (HeapVaultStorage.StoredEntry entry : drained) {
            long remaining = entry.count();
            for (HeapVaultStorage target : survivors) {
                if (remaining <= 0L) {
                    break;
                }
                long accepted = target.insertBulk(entry.key(), remaining, false);
                remaining -= accepted;
            }
            if (remaining > 0L) {
                leftovers.add(new VaultContentsData.VaultEntry(entry.key(), remaining));
            }
        }
        return leftovers.isEmpty() ? null : new VaultContentsData(false, mode, leftovers);
    }

    /**
     * Pure read-only simulation of what {@link VaultContentsData} would need to be boxed if
     * {@code source} were broken with surviving storages of the given capacities.
     */
    @Nullable
    public static VaultContentsData simulateStackBreakLeftover(
            StackVaultStorage source,
            List<Long> survivorCapacities
    ) {
        List<StackVaultStorage> clones = new ArrayList<>(survivorCapacities.size());
        for (long cap : survivorCapacities) {
            clones.add(new StackVaultStorage(cap, source.maxRuns(), () -> {}));
        }
        List<VaultContentsData.VaultEntry> leftovers = new ArrayList<>();
        for (StackVaultStorage.StackEntry entry : source.snapshotRuns()) {
            long remaining = entry.count;
            for (StackVaultStorage target : clones) {
                if (remaining <= 0L) {
                    break;
                }
                long accepted = target.insertBulk(entry.key, remaining, false);
                remaining -= accepted;
            }
            if (remaining > 0L) {
                appendCoalescedEntry(leftovers, entry.key, remaining);
            }
        }
        return leftovers.isEmpty() ? null : new VaultContentsData(true, HeapOutputMode.OFF, leftovers);
    }

    /**
     * Pure read-only simulation of what {@link VaultContentsData} would need to be boxed if
     * {@code source} HeapVaultStorage were broken with surviving storages of the given capacities.
     */
    @Nullable
    public static VaultContentsData simulateHeapBreakLeftover(
            HeapVaultStorage source,
            List<Long> survivorCapacities
    ) {
        List<HeapVaultStorage> clones = new ArrayList<>(survivorCapacities.size());
        for (long cap : survivorCapacities) {
            clones.add(new HeapVaultStorage(cap, source.maxUniqueTypes(), () -> {}));
        }
        List<VaultContentsData.VaultEntry> leftovers = new ArrayList<>();
        for (HeapVaultStorage.StoredEntry entry : source.snapshotEntries()) {
            long remaining = entry.count();
            for (HeapVaultStorage target : clones) {
                if (remaining <= 0L) {
                    break;
                }
                long accepted = target.insertBulk(entry.key(), remaining, false);
                remaining -= accepted;
            }
            if (remaining > 0L) {
                leftovers.add(new VaultContentsData.VaultEntry(entry.key(), remaining));
            }
        }
        return leftovers.isEmpty() ? null : new VaultContentsData(false, source.mode(), leftovers);
    }

    /**
     * Attempts to merge a newly placed vault block at {@code placedPos} with adjacent formed cuboids
     * of the same type. If the combined geometry is invalid (L-shape or exceeds 3×3×16) OR fails
     * read-only capacity/runs/types preflight, refuses the merge cleanly while leaving ALL existing
     * neighboring cuboids completely untouched and keeping {@code placedPos} as a standalone 1×1×1.
     */
    public static void tryMergeOnPlace(
            Level level,
            BlockPos placedPos,
            Class<? extends AbstractVaultBlockEntity> vaultClass,
            @Nullable LivingEntity placer
    ) {
        if (level.isClientSide || !isMatchingVault(level, placedPos, vaultClass)) {
            return;
        }
        AbstractVaultBlockEntity placedVault = vaultClass.cast(level.getBlockEntity(placedPos));
        placedVault.configureAsStandalone(SustainedConfig.vaultCapacityPerBlock());

        // Find all unique neighboring controllers directly touching placedPos
        Set<BlockPos> touchedControllers = new LinkedHashSet<>();
        for (Direction dir : Direction.values()) {
            BlockPos adj = placedPos.relative(dir);
            if (!isMatchingVault(level, adj, vaultClass)) {
                continue;
            }
            AbstractVaultBlockEntity adjVault = vaultClass.cast(level.getBlockEntity(adj));
            AbstractVaultBlockEntity ctrl = adjVault.resolveController();
            if (!ctrl.getBlockPos().equals(placedPos)) {
                touchedControllers.add(ctrl.getBlockPos());
            }
        }
        if (touchedControllers.isEmpty()) {
            placedVault.syncVisualStateToMembers();
            return;
        }

        // Gather the union of all member blocks from touched cuboids + placedPos
        Set<BlockPos> unionMembers = new HashSet<>();
        unionMembers.add(placedPos);
        List<AbstractVaultBlockEntity> participantControllers = new ArrayList<>();
        for (BlockPos ctrlPos : touchedControllers) {
            if (!isMatchingVault(level, ctrlPos, vaultClass)) {
                continue;
            }
            AbstractVaultBlockEntity ctrl = vaultClass.cast(level.getBlockEntity(ctrlPos));
            participantControllers.add(ctrl);
            for (BlockPos m : ctrl.getMemberPositions()) {
                if (isMatchingVault(level, m, vaultClass)) {
                    unionMembers.add(m);
                }
            }
        }
        participantControllers.add(placedVault);

        // Verify union forms a valid cuboid within 3x3x16
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockPos p : unionMembers) {
            if (p.getX() < minX) minX = p.getX();
            if (p.getY() < minY) minY = p.getY();
            if (p.getZ() < minZ) minZ = p.getZ();
            if (p.getX() > maxX) maxX = p.getX();
            if (p.getY() > maxY) maxY = p.getY();
            if (p.getZ() > maxZ) maxZ = p.getZ();
        }
        int dx = maxX - minX + 1;
        int dy = maxY - minY + 1;
        int dz = maxZ - minZ + 1;
        int expectedVolume = dx * dy * dz;

        if (unionMembers.size() != expectedVolume || !isValidCuboidDimensions(dx, dy, dz)) {
            // Do NOT degrade existing formed cuboids! Keep placedPos standalone and inform player.
            if (placer instanceof Player player) {
                player.displayClientMessage(
                        Component.translatable("message.sustained_industry.vault.merge_denied_shape")
                                .withStyle(ChatFormatting.YELLOW),
                        false
                );
            }
            placedVault.syncVisualStateToMembers();
            return;
        }

        BlockPos targetControllerPos = new BlockPos(minX, minY, minZ);
        if (!isMatchingVault(level, targetControllerPos, vaultClass)) {
            return;
        }
        long newCapacity = (long) expectedVolume * SustainedConfig.vaultCapacityPerBlock();

        // Deterministic ordering: targetController first, then other participants by BlockPos
        participantControllers.sort(Comparator.comparing((AbstractVaultBlockEntity v) -> !v.getBlockPos().equals(targetControllerPos))
                .thenComparing(AbstractVaultBlockEntity::getBlockPos));

        // Read-only preflight check BEFORE draining anything!
        MergePreflightResult preflight;
        if (vaultClass == StackVaultBlockEntity.class) {
            List<StackVaultStorage> storages = new ArrayList<>();
            for (AbstractVaultBlockEntity c : participantControllers) {
                storages.add(((StackVaultBlockEntity) c).getLocalStorage());
            }
            preflight = preflightStackMerge(storages, newCapacity, StackVaultStorage.DEFAULT_MAX_RUNS);
        } else {
            List<HeapVaultStorage> storages = new ArrayList<>();
            for (AbstractVaultBlockEntity c : participantControllers) {
                storages.add(((HeapVaultBlockEntity) c).getLocalStorage());
            }
            preflight = preflightHeapMerge(storages, newCapacity, HeapVaultStorage.DEFAULT_MAX_UNIQUE_TYPES);
        }

        if (!preflight.allowed()) {
            if (placer instanceof Player player && preflight.denialMessageKey() != null) {
                player.displayClientMessage(
                        Component.translatable(preflight.denialMessageKey(), preflight.metricActual(), preflight.metricLimit())
                                .withStyle(ChatFormatting.RED),
                        false
                );
            }
            placedVault.syncVisualStateToMembers();
            return;
        }

        // Preflight passed 100%: execute lossless merge into targetControllerPos
        AbstractVaultBlockEntity targetController = vaultClass.cast(level.getBlockEntity(targetControllerPos));
        List<PendingTransfer> transfers = new ArrayList<>();
        HeapOutputMode preservedHeapMode = HeapOutputMode.OFF;

        for (AbstractVaultBlockEntity src : participantControllers) {
            if (src instanceof HeapVaultBlockEntity hv && preservedHeapMode == HeapOutputMode.OFF && hv.getLocalStorage().mode() != HeapOutputMode.OFF) {
                preservedHeapMode = hv.getLocalStorage().mode();
            }
            if (src.getBlockPos().equals(targetControllerPos)) {
                continue;
            }
            if (src instanceof StackVaultBlockEntity sv) {
                for (StackVaultStorage.StackEntry e : sv.getLocalStorage().drainAll()) {
                    transfers.add(new PendingTransfer(e.key, e.count));
                }
            } else if (src instanceof HeapVaultBlockEntity hv) {
                for (HeapVaultStorage.StoredEntry e : hv.getLocalStorage().drainAll()) {
                    transfers.add(new PendingTransfer(e.key(), e.count()));
                }
            }
        }

        targetController.configureAsController(new ArrayList<>(unionMembers), newCapacity);
        if (targetController instanceof HeapVaultBlockEntity hv && preservedHeapMode != HeapOutputMode.OFF) {
            hv.getLocalStorage().setMode(preservedHeapMode);
        }
        for (PendingTransfer t : transfers) {
            targetController.getLocalBulkHandler().insertBulk(t.key, t.count, false);
        }

        for (BlockPos memberPos : unionMembers) {
            if (memberPos.equals(targetControllerPos)) {
                continue;
            }
            BlockEntity be = level.getBlockEntity(memberPos);
            if (vaultClass.isInstance(be)) {
                vaultClass.cast(be).configureAsProxy(targetControllerPos);
            }
        }
        targetController.syncVisualStateToMembers();
    }

    /**
     * Read-only pre-break simulation used by {@link VaultBreakGuard} to determine whether
     * breaking {@code breakingPos} would require boxing items into a {@link VaultContentsData}
     * component, and what exact payload would be boxed.
     */
    @Nullable
    public static VaultContentsData simulateBreakLeftover(
            Level level,
            BlockPos breakingPos,
            Class<? extends AbstractVaultBlockEntity> vaultClass
    ) {
        if (!isMatchingVault(level, breakingPos, vaultClass)) {
            return null;
        }
        AbstractVaultBlockEntity breakingVault = vaultClass.cast(level.getBlockEntity(breakingPos));
        AbstractVaultBlockEntity controller = breakingVault.resolveController();

        Set<BlockPos> survivors = collectSurvivingMembers(level, controller, breakingPos, vaultClass);
        List<CuboidGroup> groups = partitionIntoMaximalCuboids(survivors);
        List<Long> survivorCaps = new ArrayList<>(groups.size());
        for (CuboidGroup g : groups) {
            survivorCaps.add(g.capacity());
        }

        if (controller instanceof StackVaultBlockEntity sv) {
            return simulateStackBreakLeftover(sv.getLocalStorage(), survivorCaps);
        } else if (controller instanceof HeapVaultBlockEntity hv) {
            return simulateHeapBreakLeftover(hv.getLocalStorage(), survivorCaps);
        }
        return null;
    }

    /**
     * Break-first lossless handler invoked from {@code onRemove} BEFORE the broken BlockEntity is
     * discarded. Reforms surviving cuboid members, migrates controller inventory losslessly into
     * survivors, and stages any remaining/last-block items into {@code breakingVault.setPendingDropContents}
     * so the block's unified {@code copy_components} loot table drops exactly 1 BlockItem with zero loss.
     */
    public static void handleVaultBreak(
            Level level,
            BlockPos breakingPos,
            Class<? extends AbstractVaultBlockEntity> vaultClass
    ) {
        if (level.isClientSide || !isMatchingVault(level, breakingPos, vaultClass)) {
            return;
        }
        AbstractVaultBlockEntity breakingVault = vaultClass.cast(level.getBlockEntity(breakingPos));
        AbstractVaultBlockEntity controller = breakingVault.resolveController();

        Set<BlockPos> survivors = collectSurvivingMembers(level, controller, breakingPos, vaultClass);
        List<CuboidGroup> groups = partitionIntoMaximalCuboids(survivors);

        // Drain controller inventory FIRST so we can cleanly reconfigure surviving controllers
        // (including the case where controller itself is one of the survivors!)
        List<StackVaultStorage.StackEntry> stackSnapshot = null;
        List<HeapVaultStorage.StoredEntry> heapSnapshot = null;
        HeapOutputMode savedHeapMode = HeapOutputMode.OFF;

        if (controller instanceof StackVaultBlockEntity sv) {
            stackSnapshot = sv.getLocalStorage().drainAll();
        } else if (controller instanceof HeapVaultBlockEntity hv) {
            savedHeapMode = hv.getLocalStorage().mode();
            heapSnapshot = hv.getLocalStorage().drainAll();
        }

        // Reconfigure all surviving cuboid groups with their exact new capacities
        List<AbstractVaultBlockEntity> survivingControllers = new ArrayList<>(groups.size());
        for (CuboidGroup group : groups) {
            BlockEntity ctrlBe = level.getBlockEntity(group.controllerPos());
            if (!vaultClass.isInstance(ctrlBe)) {
                continue;
            }
            AbstractVaultBlockEntity newCtrl = vaultClass.cast(ctrlBe);
            newCtrl.configureAsController(group.members(), group.capacity());
            for (BlockPos m : group.members()) {
                if (!m.equals(group.controllerPos()) && isMatchingVault(level, m, vaultClass)) {
                    vaultClass.cast(level.getBlockEntity(m)).configureAsProxy(group.controllerPos());
                }
            }
            survivingControllers.add(newCtrl);
        }

        // Losslessly migrate drained items into surviving controllers; box any overflow into breakingVault
        VaultContentsData leftoverData = null;
        if (vaultClass == StackVaultBlockEntity.class && stackSnapshot != null && !stackSnapshot.isEmpty()) {
            List<StackVaultStorage> targets = new ArrayList<>(survivingControllers.size());
            for (AbstractVaultBlockEntity c : survivingControllers) {
                targets.add(((StackVaultBlockEntity) c).getLocalStorage());
            }
            StackVaultStorage temp = new StackVaultStorage(Long.MAX_VALUE / 4, StackVaultStorage.DEFAULT_MAX_RUNS, () -> {});
            for (StackVaultStorage.StackEntry e : stackSnapshot) {
                temp.insertBulk(e.key, e.count, false);
            }
            leftoverData = migrateStackOnBreak(temp, targets);
        } else if (vaultClass == HeapVaultBlockEntity.class && heapSnapshot != null && !heapSnapshot.isEmpty()) {
            List<HeapVaultStorage> targets = new ArrayList<>(survivingControllers.size());
            for (AbstractVaultBlockEntity c : survivingControllers) {
                targets.add(((HeapVaultBlockEntity) c).getLocalStorage());
            }
            HeapVaultStorage temp = new HeapVaultStorage(Long.MAX_VALUE / 4, HeapVaultStorage.DEFAULT_MAX_UNIQUE_TYPES, () -> {});
            temp.setMode(savedHeapMode);
            for (HeapVaultStorage.StoredEntry e : heapSnapshot) {
                temp.insertBulk(e.key(), e.count(), false);
            }
            leftoverData = migrateHeapOnBreak(temp, targets);
        } else if (vaultClass == HeapVaultBlockEntity.class && savedHeapMode != HeapOutputMode.OFF) {
            for (AbstractVaultBlockEntity c : survivingControllers) {
                ((HeapVaultBlockEntity) c).getLocalStorage().setMode(savedHeapMode);
            }
        }

        for (AbstractVaultBlockEntity c : survivingControllers) {
            c.syncVisualStateToMembers();
        }

        breakingVault.setPendingDropContents(leftoverData);
        breakingVault.markBreakHandled();
    }

    /**
     * Partitions an arbitrary set of surviving vault positions into disjoint maximal axis-aligned
     * valid cuboids (each ≤ 3×3×16), maximizing surviving storage capacity after a partial break.
     */
    public static List<CuboidGroup> partitionIntoMaximalCuboids(Set<BlockPos> remaining) {
        if (remaining.isEmpty()) {
            return List.of();
        }
        Set<BlockPos> unassigned = new HashSet<>(remaining);
        List<CuboidGroup> result = new ArrayList<>();

        while (!unassigned.isEmpty()) {
            BlockPos origin = unassigned.stream()
                    .min(Comparator.comparingInt((BlockPos p) -> p.getY())
                            .thenComparingInt(p -> p.getX())
                            .thenComparingInt(p -> p.getZ()))
                    .orElseThrow();

            // Try 3 axis expansion orders and keep the largest valid cuboid anchored at origin
            List<BlockPos> bestBox = expandBox(unassigned, origin, 0, 1, 2);
            List<BlockPos> alt1 = expandBox(unassigned, origin, 1, 2, 0);
            List<BlockPos> alt2 = expandBox(unassigned, origin, 2, 0, 1);
            if (alt1.size() > bestBox.size()) bestBox = alt1;
            if (alt2.size() > bestBox.size()) bestBox = alt2;

            unassigned.removeAll(bestBox);
            result.add(new CuboidGroup(origin, bestBox));
        }

        result.sort(Comparator.comparingInt((CuboidGroup g) -> g.members().size()).reversed()
                .thenComparing(CuboidGroup::controllerPos));
        return result;
    }

    private static List<BlockPos> expandBox(Set<BlockPos> pool, BlockPos origin, int axis0, int axis1, int axis2) {
        int[] dims = new int[]{1, 1, 1};
        int[] order = new int[]{axis0, axis1, axis2};

        for (int axis : order) {
            while (true) {
                int[] nextDims = dims.clone();
                nextDims[axis]++;
                if (!isValidCuboidDimensions(nextDims[0], nextDims[1], nextDims[2])) {
                    break;
                }
                if (boxFitsInPool(pool, origin, nextDims[0], nextDims[1], nextDims[2])) {
                    dims = nextDims;
                } else {
                    break;
                }
            }
        }

        List<BlockPos> box = new ArrayList<>(dims[0] * dims[1] * dims[2]);
        for (int dx = 0; dx < dims[0]; dx++) {
            for (int dy = 0; dy < dims[1]; dy++) {
                for (int dz = 0; dz < dims[2]; dz++) {
                    box.add(origin.offset(dx, dy, dz));
                }
            }
        }
        return box;
    }

    private static boolean boxFitsInPool(Set<BlockPos> pool, BlockPos origin, int dx, int dy, int dz) {
        for (int x = 0; x < dx; x++) {
            for (int y = 0; y < dy; y++) {
                for (int z = 0; z < dz; z++) {
                    if (!pool.contains(origin.offset(x, y, z))) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private static Set<BlockPos> collectSurvivingMembers(
            Level level,
            AbstractVaultBlockEntity controller,
            BlockPos excludedPos,
            Class<? extends AbstractVaultBlockEntity> vaultClass
    ) {
        Set<BlockPos> survivors = new HashSet<>();
        for (BlockPos m : controller.getMemberPositions()) {
            if (!m.equals(excludedPos) && isMatchingVault(level, m, vaultClass)) {
                survivors.add(m);
            }
        }
        return survivors;
    }

    private static void appendCoalescedEntry(List<VaultContentsData.VaultEntry> list, ItemKey key, long count) {
        if (!list.isEmpty()) {
            VaultContentsData.VaultEntry last = list.get(list.size() - 1);
            if (last.key().equals(key)) {
                list.set(list.size() - 1, new VaultContentsData.VaultEntry(key, last.count() + count));
                return;
            }
        }
        list.add(new VaultContentsData.VaultEntry(key, count));
    }

    private static boolean isMatchingVault(Level level, BlockPos pos, Class<? extends AbstractVaultBlockEntity> vaultClass) {
        return level.isLoaded(pos) && vaultClass.isInstance(level.getBlockEntity(pos));
    }

    private record PendingTransfer(ItemKey key, long count) {
    }
}
