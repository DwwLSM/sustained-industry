package com.dwwlsm.sustainedindustry.storage;

import com.dwwlsm.sustainedindustry.api.IBulkItemHandler;
import com.dwwlsm.sustainedindustry.api.ItemKey;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * Purpose:
 *   Run-length compressed LIFO stack storage backing the Stack Vault multiblock.
 *   Provides strict amortized O(1) push and pop at the stack top with zero slot iteration,
 *   ideal for absorbing massive raw-ore surges beneath Deep Crust Drills and crushing wheels.
 *
 * Invariants:
 *   - {@code 0 <= totalCount <= capacity}.
 *   - {@code stack.size() <= maxRuns} (default 2048 run-length circuit breaker).
 *   - Every {@link StackEntry} in {@code stack} has {@code count > 0}.
 *   - Adjacent entries never share the same {@link ItemKey} (always merged on push).
 *   - {@code totalCount} always equals the exact sum of {@code entry.count} across {@code stack}.
 *   - Only the stack top ({@code stack.peekLast()}) is readable or extractable.
 *
 * Boundaries:
 *   - Rejects container-bomb items ({@link ItemKey#isContainerBomb()}).
 *   - Thread-confined to the Minecraft server thread (or single-threaded unit tests).
 *
 * Side Effects:
 *   - Non-simulated operations mutate internal deque state, advance {@code stateVersion},
 *     and invoke the optional {@code onChange} callback.
 */
public final class StackVaultStorage implements IBulkItemHandler {

    public static final int DEFAULT_MAX_RUNS = 2048;

    public static final class StackEntry {
        public final ItemKey key;
        public long count;

        public StackEntry(ItemKey key, long count) {
            this.key = key;
            this.count = count;
        }
    }

    private final ArrayDeque<StackEntry> stack = new ArrayDeque<>();
    private final int maxRuns;
    private final Runnable onChange;
    private long capacity;
    private long totalCount;
    private long stateVersion;

    public StackVaultStorage(long capacity) {
        this(capacity, DEFAULT_MAX_RUNS, () -> {});
    }

    public StackVaultStorage(long capacity, int maxRuns, Runnable onChange) {
        if (capacity < 0L) {
            throw new IllegalArgumentException("capacity must be >= 0");
        }
        if (maxRuns < 1) {
            throw new IllegalArgumentException("maxRuns must be >= 1");
        }
        this.capacity = capacity;
        this.maxRuns = maxRuns;
        this.onChange = onChange != null ? onChange : () -> {};
    }

    @Override
    public long stateVersion() {
        return stateVersion;
    }

    @Override
    public long capacity() {
        return capacity;
    }

    @Override
    public long totalCount() {
        return totalCount;
    }

    public int runCount() {
        return stack.size();
    }

    public int maxRuns() {
        return maxRuns;
    }

    public boolean isEmpty() {
        return totalCount == 0L;
    }

    public void setCapacity(long newCapacity) {
        if (newCapacity < 0L) {
            throw new IllegalArgumentException("newCapacity must be >= 0");
        }
        if (this.capacity != newCapacity) {
            this.capacity = newCapacity;
            this.stateVersion++;
            this.onChange.run();
        }
    }

    @Override
    public long insertBulk(ItemKey key, long amount, boolean simulate) {
        if (key == null || amount <= 0L || key.isContainerBomb()) {
            return 0L;
        }
        long freeSpace = capacity - totalCount;
        if (freeSpace <= 0L) {
            return 0L;
        }
        long toInsert = Math.min(amount, freeSpace);
        StackEntry top = stack.peekLast();
        if (top != null && top.key.equals(key)) {
            if (!simulate) {
                top.count += toInsert;
                totalCount += toInsert;
                stateVersion++;
                onChange.run();
            }
            return toInsert;
        }
        if (stack.size() >= maxRuns) {
            return 0L;
        }
        if (!simulate) {
            stack.addLast(new StackEntry(key, toInsert));
            totalCount += toInsert;
            stateVersion++;
            onChange.run();
        }
        return toInsert;
    }

    @Override
    public long extractBulk(ItemKey key, long amount, boolean simulate) {
        if (key == null || amount <= 0L) {
            return 0L;
        }
        StackEntry top = stack.peekLast();
        if (top == null || !top.key.equals(key)) {
            return 0L;
        }
        long toExtract = Math.min(amount, top.count);
        if (!simulate) {
            top.count -= toExtract;
            totalCount -= toExtract;
            if (top.count == 0L) {
                stack.removeLast();
            }
            stateVersion++;
            onChange.run();
        }
        return toExtract;
    }

    @Override
    @Nullable
    public ItemKey peekDefault() {
        StackEntry top = stack.peekLast();
        return top == null ? null : top.key;
    }

    /**
     * Strict LIFO semantics: only the top run is directly extractable in O(1).
     */
    @Override
    public long getCount(ItemKey key) {
        if (key == null) {
            return 0L;
        }
        StackEntry top = stack.peekLast();
        return (top != null && top.key.equals(key)) ? top.count : 0L;
    }

    /**
     * Computes visual fill level in {@code 0..4} for zero-spam BlockState gauge updates.
     */
    public int fillLevel() {
        if (totalCount <= 0L || capacity <= 0L) {
            return 0;
        }
        double ratio = (double) totalCount / (double) capacity;
        if (ratio <= 0.25D) {
            return 1;
        }
        if (ratio <= 0.50D) {
            return 2;
        }
        if (ratio <= 0.85D) {
            return 3;
        }
        return 4;
    }

    /**
     * Drains all entries in bottom-to-top order (used during multiblock migration or controlled drop).
     */
    public List<StackEntry> drainAll() {
        List<StackEntry> drained = new ArrayList<>(stack.size());
        while (!stack.isEmpty()) {
            drained.add(stack.removeFirst());
        }
        if (totalCount > 0L) {
            totalCount = 0L;
            stateVersion++;
            onChange.run();
        }
        return drained;
    }

    /**
     * Returns an unmodifiable snapshot of current stack runs from bottom to top (for diagnostics/tests).
     */
    public List<StackEntry> snapshotRuns() {
        List<StackEntry> copy = new ArrayList<>(stack.size());
        for (StackEntry e : stack) {
            copy.add(new StackEntry(e.key, e.count));
        }
        return copy;
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putLong("Capacity", capacity);
        ListTag runs = new ListTag();
        for (StackEntry entry : stack) {
            CompoundTag keyTag = entry.key.save(registries);
            if (keyTag != null && entry.count > 0L) {
                CompoundTag entryTag = new CompoundTag();
                entryTag.put("Key", keyTag);
                entryTag.putLong("Count", entry.count);
                runs.add(entryTag);
            }
        }
        tag.put("Runs", runs);
        return tag;
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        stack.clear();
        totalCount = 0L;
        if (tag.contains("Capacity", Tag.TAG_LONG)) {
            capacity = Math.max(0L, tag.getLong("Capacity"));
        }
        ListTag runs = tag.getList("Runs", Tag.TAG_COMPOUND);
        for (int i = 0; i < runs.size(); i++) {
            CompoundTag entryTag = runs.getCompound(i);
            ItemKey key = ItemKey.load(entryTag.getCompound("Key"), registries);
            long count = entryTag.getLong("Count");
            if (key != null && count > 0L && !key.isContainerBomb()) {
                StackEntry top = stack.peekLast();
                if (top != null && top.key.equals(key)) {
                    top.count += count;
                } else if (stack.size() < maxRuns) {
                    stack.addLast(new StackEntry(key, count));
                } else {
                    continue;
                }
                totalCount += count;
            }
        }
        stateVersion++;
    }
}
