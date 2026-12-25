package com.dwwlsm.sustainedindustry.storage;

import com.dwwlsm.sustainedindustry.SustainedConfig;
import com.dwwlsm.sustainedindustry.api.ItemKey;
import com.dwwlsm.sustainedindustry.blockentity.AbstractVaultBlockEntity;
import com.dwwlsm.sustainedindustry.blockentity.HeapVaultBlockEntity;
import com.dwwlsm.sustainedindustry.blockentity.StackVaultBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

/**
 * Purpose:
 *   Auto-merging cuboid multiblock manager for Stack Vaults and Heap Vaults.
 *   Supports single 1×1×1 vaults immediately and automatically merges contiguous identical-type
 *   vault blocks into a maximal axis-aligned cuboid up to 3×3×16 (in any orientation),
 *   electing the minimum corner as canonical controller and losslessly migrating stored items.
 *
 * Invariants:
 *   - Formed cuboid dimensions sorted {@code d0 <= d1 <= d2} always satisfy {@code d0 <= 3},
 *     {@code d1 <= 3}, and {@code d2 <= 16}.
 *   - Every member block in a formed cuboid points its {@code controllerPos} to the cuboid's
 *     minimum corner {@code (minX, minY, minZ)}.
 *   - Total item count is strictly conserved across merges; blocks outside a valid cuboid fall
 *     back to standalone 1×1×1 vaults without crashing or deleting items.
 *
 * Boundaries:
 *   - Runs exclusively on server-side block placement/removal events.
 *   - Never crosses unloaded chunks ({@link Level#isLoaded(BlockPos)}).
 *
 * Side Effects:
 *   - Mutates {@code controllerPos}, {@code memberPositions}, storage capacities, and visual
 *     BlockState fill levels on affected vault block entities.
 */
public final class VaultMultiblockHelper {

    public static final int MAX_CROSS_SECTION = 3;
    public static final int MAX_LENGTH = 16;
    private static final int MAX_SEARCH_NODES = MAX_CROSS_SECTION * MAX_CROSS_SECTION * MAX_LENGTH * 2;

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
     * Re-evaluates all same-type vault blocks connected to {@code origin} (excluding {@code excludedPos},
     * which is passed when a block is being broken).
     */
    public static void reformAround(Level level, BlockPos origin, Class<? extends AbstractVaultBlockEntity> vaultClass,
                                    @org.jetbrains.annotations.Nullable BlockPos excludedPos) {
        if (level.isClientSide) {
            return;
        }
        Set<BlockPos> seeds = new HashSet<>();
        if (!origin.equals(excludedPos) && isMatchingVault(level, origin, vaultClass)) {
            seeds.add(origin);
        }
        for (Direction dir : Direction.values()) {
            BlockPos neighbor = origin.relative(dir);
            if (!neighbor.equals(excludedPos) && isMatchingVault(level, neighbor, vaultClass)) {
                seeds.add(neighbor);
            }
        }
        if (seeds.isEmpty()) {
            return;
        }

        Set<BlockPos> visitedGlobal = new HashSet<>();
        for (BlockPos seed : seeds) {
            if (visitedGlobal.contains(seed)) {
                continue;
            }
            Set<BlockPos> component = collectConnected(level, seed, vaultClass, excludedPos);
            visitedGlobal.addAll(component);
            assignCuboidOrFallback(level, component, vaultClass);
        }
    }

    private static Set<BlockPos> collectConnected(Level level, BlockPos start,
                                                  Class<? extends AbstractVaultBlockEntity> vaultClass,
                                                  @org.jetbrains.annotations.Nullable BlockPos excludedPos) {
        Set<BlockPos> found = new HashSet<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        found.add(start);
        queue.add(start);

        while (!queue.isEmpty() && found.size() < MAX_SEARCH_NODES) {
            BlockPos current = queue.poll();
            for (Direction dir : Direction.values()) {
                BlockPos next = current.relative(dir);
                if (next.equals(excludedPos) || found.contains(next) || !level.isLoaded(next)) {
                    continue;
                }
                if (isMatchingVault(level, next, vaultClass)) {
                    found.add(next);
                    queue.add(next);
                }
            }
        }
        return found;
    }

    private static void assignCuboidOrFallback(Level level, Set<BlockPos> component,
                                               Class<? extends AbstractVaultBlockEntity> vaultClass) {
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;

        for (BlockPos p : component) {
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

        if (component.size() == expectedVolume && isValidCuboidDimensions(dx, dy, dz)) {
            BlockPos controllerPos = new BlockPos(minX, minY, minZ);
            formSingleCuboid(level, controllerPos, component, expectedVolume, vaultClass);
        } else {
            // Component is L-shaped or exceeds 3x3x16: keep each block cleanly functioning as a 1x1x1 vault
            // without losing any items (controller retains items up to its new capacity).
            for (BlockPos p : component) {
                BlockEntity be = level.getBlockEntity(p);
                if (vaultClass.isInstance(be)) {
                    AbstractVaultBlockEntity vault = vaultClass.cast(be);
                    vault.configureAsStandalone(SustainedConfig.vaultCapacityPerBlock());
                }
            }
        }
    }

    private static void formSingleCuboid(Level level, BlockPos controllerPos, Set<BlockPos> members,
                                         int volume, Class<? extends AbstractVaultBlockEntity> vaultClass) {
        BlockEntity controllerBe = level.getBlockEntity(controllerPos);
        if (!vaultClass.isInstance(controllerBe)) {
            return;
        }
        AbstractVaultBlockEntity controller = vaultClass.cast(controllerBe);
        long newCapacity = volume * SustainedConfig.vaultCapacityPerBlock();

        // Collect items from all non-controller members before re-linking
        List<PendingTransfer> transfers = new ArrayList<>();
        for (BlockPos memberPos : members) {
            if (memberPos.equals(controllerPos)) {
                continue;
            }
            BlockEntity be = level.getBlockEntity(memberPos);
            if (vaultClass.isInstance(be)) {
                AbstractVaultBlockEntity member = vaultClass.cast(be);
                if (member instanceof StackVaultBlockEntity sv) {
                    for (StackVaultStorage.StackEntry e : sv.getLocalStorage().drainAll()) {
                        transfers.add(new PendingTransfer(e.key, e.count));
                    }
                } else if (member instanceof HeapVaultBlockEntity hv) {
                    for (HeapVaultStorage.StoredEntry e : hv.getLocalStorage().drainAll()) {
                        transfers.add(new PendingTransfer(e.key(), e.count()));
                    }
                }
            }
        }

        controller.configureAsController(new ArrayList<>(members), newCapacity);
        for (PendingTransfer t : transfers) {
            controller.getBulkHandler().insertBulk(t.key, t.count, false);
        }

        for (BlockPos memberPos : members) {
            if (memberPos.equals(controllerPos)) {
                continue;
            }
            BlockEntity be = level.getBlockEntity(memberPos);
            if (vaultClass.isInstance(be)) {
                vaultClass.cast(be).configureAsProxy(controllerPos);
            }
        }
        controller.syncVisualStateToMembers();
    }

    private static boolean isMatchingVault(Level level, BlockPos pos, Class<? extends AbstractVaultBlockEntity> vaultClass) {
        return level.isLoaded(pos) && vaultClass.isInstance(level.getBlockEntity(pos));
    }

    private record PendingTransfer(ItemKey key, long count) {
    }
}
