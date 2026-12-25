package com.dwwlsm.sustainedindustry.api;

import org.jetbrains.annotations.Nullable;

/**
 * Purpose:
 *   Custom NeoForge BlockCapability interface for O(1), zero-slot-scan bulk item transfer
 *   between Sustained Industry vaults, 64-Chutes, Pallet Packers, and Universal Bus Hatches.
 *
 * Invariants:
 *   - {@code 0 <= totalCount() <= capacity()} at all quiescent states.
 *   - {@code stateVersion()} strictly increases whenever an observable state mutation occurs
 *     (insert, extract, mode change, or capacity resize).
 *   - Calling {@code insertBulk} or {@code extractBulk} with {@code simulate == true} NEVER
 *     alters {@code totalCount()}, stored entries, or {@code stateVersion()}.
 *   - Returned insert/extract amounts are always within {@code [0, amount]}.
 *
 * Boundaries:
 *   - Operates exclusively on {@link ItemKey} and {@code long} quantities; callers must convert
 *     to {@link net.minecraft.world.item.ItemStack} only at external boundaries.
 *   - Multiblock shell blocks MUST delegate this capability directly to their controller.
 *
 * Side Effects:
 *   - Non-simulated mutations update internal storage, increment {@code stateVersion()},
 *     and notify owning block entities to mark chunk data dirty without spamming network syncs.
 */
public interface IBulkItemHandler {

    /**
     * Monotonically increasing version counter used by 64-Chutes for O(1) sleep detection.
     */
    long stateVersion();

    /**
     * Maximum total item count this handler can hold.
     */
    long capacity();

    /**
     * Current total item count stored across all entries.
     */
    long totalCount();

    /**
     * Inserts up to {@code amount} of {@code key}.
     *
     * @return the actual amount inserted (or that would be inserted when {@code simulate} is true).
     */
    long insertBulk(ItemKey key, long amount, boolean simulate);

    /**
     * Extracts up to {@code amount} of {@code key}.
     *
     * @return the actual amount extracted (or that would be extracted when {@code simulate} is true).
     */
    long extractBulk(ItemKey key, long amount, boolean simulate);

    /**
     * Extracts up to {@code maxAmount} of the handler's default item (e.g., LIFO top for Stack Vault
     * or priority target for Heap Vault).
     */
    default ExtractResult extractDefaultBulk(long maxAmount, boolean simulate) {
        if (maxAmount <= 0L) {
            return ExtractResult.EMPTY;
        }
        ItemKey key = peekDefault();
        if (key == null) {
            return ExtractResult.EMPTY;
        }
        long extracted = extractBulk(key, maxAmount, simulate);
        return extracted > 0L ? new ExtractResult(key, extracted) : ExtractResult.EMPTY;
    }

    /**
     * Peeks at the handler's current default extractable item without modifying state.
     */
    @Nullable
    ItemKey peekDefault();

    /**
     * Returns the immediately extractable count of {@code key} (exact count for Heap Vault,
     * top-run count for strict LIFO Stack Vault).
     */
    long getCount(ItemKey key);

    /**
     * Immutable result of a default bulk extraction.
     */
    record ExtractResult(@Nullable ItemKey key, long amount) {
        public static final ExtractResult EMPTY = new ExtractResult(null, 0L);

        public boolean isEmpty() {
            return key == null || amount <= 0L;
        }
    }
}
