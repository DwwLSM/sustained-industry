package com.dwwlsm.sustainedindustry.storage;

import com.dwwlsm.sustainedindustry.api.HeapOutputMode;
import com.dwwlsm.sustainedindustry.api.IBulkItemHandler;
import com.dwwlsm.sustainedindustry.api.ItemKey;
import it.unimi.dsi.fastutil.objects.Object2LongMap;
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Purpose:
 *   Hash-indexed bulk storage with an on-demand lazy-deletion priority queue backing the
 *   Heap Vault multiblock. Delivers O(1) keyed insert/extract and O(log K) amortized
 *   MAX_OVERFLOW / MIN_SHORTAGE prioritization without scanning slots.
 *
 * Invariants:
 *   - {@code 0 <= totalCount <= capacity}.
 *   - {@code counts.size() <= maxUniqueTypes} (default 1024 unique item types).
 *   - Every entry stored in {@code counts} has strictly positive count ({@code > 0L}).
 *   - {@code totalCount} equals the exact sum of all values in {@code counts}.
 *   - When {@code mode != OFF}, stale nodes in {@code priorityQueue} are lazily discarded on peek
 *     and compacted via full rebuild whenever {@code priorityQueue.size() > max(64, counts.size() * 4)}.
 *
 * Boundaries:
 *   - Rejects container-bomb items ({@link ItemKey#isContainerBomb()}).
 *   - Thread-confined to the server thread or single-threaded tests.
 *
 * Side Effects:
 *   - Non-simulated operations mutate {@code counts}, optionally push/compact {@code priorityQueue},
 *     advance {@code stateVersion}, and invoke the {@code onChange} callback.
 */
public final class HeapVaultStorage implements IBulkItemHandler {

    public static final int DEFAULT_MAX_UNIQUE_TYPES = 1024;
    private static final int COMPACTION_MULTIPLIER = 4;
    private static final int MIN_COMPACTION_SIZE = 64;

    private record HeapNode(ItemKey key, long snapshotCount) {
    }

    private static final Comparator<HeapNode> MAX_COMPARATOR = (a, b) -> {
        int cmp = Long.compare(b.snapshotCount, a.snapshotCount);
        return cmp != 0 ? cmp : Integer.compare(a.key.hashCode(), b.key.hashCode());
    };

    private static final Comparator<HeapNode> MIN_COMPARATOR = (a, b) -> {
        int cmp = Long.compare(a.snapshotCount, b.snapshotCount);
        return cmp != 0 ? cmp : Integer.compare(a.key.hashCode(), b.key.hashCode());
    };

    private final Object2LongOpenHashMap<ItemKey> counts = new Object2LongOpenHashMap<>();
    private final int maxUniqueTypes;
    private final Runnable onChange;

    private long capacity;
    private long totalCount;
    private long stateVersion;
    private HeapOutputMode mode = HeapOutputMode.OFF;

    @Nullable
    private PriorityQueue<HeapNode> priorityQueue;
    @Nullable
    private ItemKey cachedOffDefault;

    public HeapVaultStorage(long capacity) {
        this(capacity, DEFAULT_MAX_UNIQUE_TYPES, () -> {});
    }

    public HeapVaultStorage(long capacity, int maxUniqueTypes, Runnable onChange) {
        if (capacity < 0L) {
            throw new IllegalArgumentException("capacity must be >= 0");
        }
        if (maxUniqueTypes < 1) {
            throw new IllegalArgumentException("maxUniqueTypes must be >= 1");
        }
        this.capacity = capacity;
        this.maxUniqueTypes = maxUniqueTypes;
        this.onChange = onChange != null ? onChange : () -> {};
        this.counts.defaultReturnValue(0L);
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

    public int uniqueTypeCount() {
        return counts.size();
    }

    public int maxUniqueTypes() {
        return maxUniqueTypes;
    }

    public boolean isEmpty() {
        return totalCount == 0L;
    }

    public HeapOutputMode mode() {
        return mode;
    }

    public void setMode(HeapOutputMode newMode) {
        HeapOutputMode target = newMode == null ? HeapOutputMode.OFF : newMode;
        if (this.mode == target) {
            return;
        }
        this.mode = target;
        if (target == HeapOutputMode.OFF) {
            this.priorityQueue = null;
        } else {
            rebuildQueue();
        }
        this.stateVersion++;
        this.onChange.run();
    }

    public HeapOutputMode cycleMode() {
        HeapOutputMode next = this.mode.next();
        setMode(next);
        return next;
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
        long existing = counts.getLong(key);
        if (existing == 0L && counts.size() >= maxUniqueTypes) {
            return 0L;
        }
        long toInsert = Math.min(amount, freeSpace);
        if (!simulate) {
            long updated = existing + toInsert;
            counts.put(key, updated);
            totalCount += toInsert;
            if (cachedOffDefault == null) {
                cachedOffDefault = key;
            }
            pushPriorityNode(key, updated);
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
        long existing = counts.getLong(key);
        if (existing <= 0L) {
            return 0L;
        }
        long toExtract = Math.min(amount, existing);
        if (!simulate) {
            long remaining = existing - toExtract;
            totalCount -= toExtract;
            if (remaining <= 0L) {
                counts.removeLong(key);
                if (key.equals(cachedOffDefault)) {
                    cachedOffDefault = null;
                }
            } else {
                counts.put(key, remaining);
                pushPriorityNode(key, remaining);
            }
            maybeCompactQueue();
            stateVersion++;
            onChange.run();
        }
        return toExtract;
    }

    @Override
    public long getCount(ItemKey key) {
        return key == null ? 0L : counts.getLong(key);
    }

    @Override
    @Nullable
    public ItemKey peekDefault() {
        if (counts.isEmpty()) {
            return null;
        }
        if (mode == HeapOutputMode.OFF) {
            if (cachedOffDefault != null && counts.getLong(cachedOffDefault) > 0L) {
                return cachedOffDefault;
            }
            cachedOffDefault = counts.keySet().iterator().next();
            return cachedOffDefault;
        }
        if (priorityQueue == null) {
            rebuildQueue();
        }
        ItemKey valid = pollValidHead();
        if (valid != null) {
            return valid;
        }
        rebuildQueue();
        return pollValidHead();
    }

    @Nullable
    private ItemKey pollValidHead() {
        if (priorityQueue == null) {
            return null;
        }
        while (!priorityQueue.isEmpty()) {
            HeapNode head = priorityQueue.peek();
            long actual = counts.getLong(head.key);
            if (actual > 0L && actual == head.snapshotCount) {
                return head.key;
            }
            priorityQueue.poll();
        }
        return null;
    }

    private void pushPriorityNode(ItemKey key, long newCount) {
        if (mode == HeapOutputMode.OFF) {
            return;
        }
        if (priorityQueue == null) {
            rebuildQueue();
            return;
        }
        priorityQueue.add(new HeapNode(key, newCount));
        maybeCompactQueue();
    }

    private void maybeCompactQueue() {
        if (priorityQueue == null) {
            return;
        }
        int threshold = Math.max(MIN_COMPACTION_SIZE, counts.size() * COMPACTION_MULTIPLIER);
        if (priorityQueue.size() > threshold) {
            rebuildQueue();
        }
    }

    private void rebuildQueue() {
        if (mode == HeapOutputMode.OFF) {
            priorityQueue = null;
            return;
        }
        Comparator<HeapNode> cmp = mode == HeapOutputMode.MAX_OVERFLOW ? MAX_COMPARATOR : MIN_COMPARATOR;
        PriorityQueue<HeapNode> rebuilt = new PriorityQueue<>(Math.max(16, counts.size()), cmp);
        for (Object2LongMap.Entry<ItemKey> entry : counts.object2LongEntrySet()) {
            if (entry.getLongValue() > 0L) {
                rebuilt.add(new HeapNode(entry.getKey(), entry.getLongValue()));
            }
        }
        this.priorityQueue = rebuilt;
    }

    public int queueSizeForTesting() {
        return priorityQueue == null ? 0 : priorityQueue.size();
    }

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

    public record StoredEntry(ItemKey key, long count) {
    }

    public List<StoredEntry> drainAll() {
        List<StoredEntry> drained = new ArrayList<>(counts.size());
        for (Object2LongMap.Entry<ItemKey> entry : counts.object2LongEntrySet()) {
            if (entry.getLongValue() > 0L) {
                drained.add(new StoredEntry(entry.getKey(), entry.getLongValue()));
            }
        }
        counts.clear();
        cachedOffDefault = null;
        if (priorityQueue != null) {
            priorityQueue.clear();
        }
        if (totalCount > 0L) {
            totalCount = 0L;
            stateVersion++;
            onChange.run();
        }
        return drained;
    }

    public List<StoredEntry> snapshotEntries() {
        List<StoredEntry> list = new ArrayList<>(counts.size());
        for (Object2LongMap.Entry<ItemKey> entry : counts.object2LongEntrySet()) {
            list.add(new StoredEntry(entry.getKey(), entry.getLongValue()));
        }
        return list;
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putLong("Capacity", capacity);
        tag.putString("Mode", mode.getSerializedName());
        ListTag entries = new ListTag();
        for (Object2LongMap.Entry<ItemKey> entry : counts.object2LongEntrySet()) {
            if (entry.getLongValue() > 0L) {
                CompoundTag keyTag = entry.getKey().save(registries);
                if (keyTag != null) {
                    CompoundTag entryTag = new CompoundTag();
                    entryTag.put("Key", keyTag);
                    entryTag.putLong("Count", entry.getLongValue());
                    entries.add(entryTag);
                }
            }
        }
        tag.put("Entries", entries);
        return tag;
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        counts.clear();
        totalCount = 0L;
        cachedOffDefault = null;
        if (tag.contains("Capacity", Tag.TAG_LONG)) {
            capacity = Math.max(0L, tag.getLong("Capacity"));
        }
        mode = HeapOutputMode.byName(tag.getString("Mode"));
        ListTag entries = tag.getList("Entries", Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag entryTag = entries.getCompound(i);
            ItemKey key = ItemKey.load(entryTag.getCompound("Key"), registries);
            long count = entryTag.getLong("Count");
            if (key != null && count > 0L && !key.isContainerBomb()) {
                long existing = counts.getLong(key);
                if (existing == 0L && counts.size() >= maxUniqueTypes) {
                    continue;
                }
                counts.put(key, existing + count);
                totalCount += count;
            }
        }
        if (mode != HeapOutputMode.OFF) {
            rebuildQueue();
        } else {
            priorityQueue = null;
        }
        stateVersion++;
    }
}
