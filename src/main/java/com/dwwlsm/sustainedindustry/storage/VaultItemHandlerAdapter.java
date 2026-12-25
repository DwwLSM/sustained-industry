package com.dwwlsm.sustainedindustry.storage;

import com.dwwlsm.sustainedindustry.api.IBulkItemHandler;
import com.dwwlsm.sustainedindustry.api.ItemKey;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.Objects;

/**
 * Purpose:
 *   Exposes any {@link IBulkItemHandler} to vanilla, Create, and Mekanism automation as a
 *   strict 2-slot virtual {@link IItemHandler} view:
 *   Slot 0 = capped extractable preview of the current default item;
 *   Slot 1 = permanently empty insertion marker slot.
 *   Eliminates O(N) thousand-slot linear scans by external pipes, funnels, and mechanical arms.
 *
 * Invariants:
 *   - {@link #getSlots()} always returns exactly {@code 2}.
 *   - Slot 1 always reports {@link ItemStack#EMPTY} on {@link #getStackInSlot(int)} and
 *     {@link #extractItem(int, int, boolean)}.
 *   - Both Slot 0 and Slot 1 accept valid item insertions via {@link IBulkItemHandler#insertBulk}.
 *   - Strict conservation: inserted + returned remainder always equals original input count;
 *     simulated calls never alter the delegate handler.
 *
 * Boundaries:
 *   - Rejects container-bomb items ({@link ItemKey#isContainerBomb(ItemStack)}).
 *   - Caps single-call extraction to the item's max stack size to respect NeoForge IItemHandler contracts.
 *
 * Side Effects:
 *   - Delegates non-simulated mutations directly to the underlying {@link IBulkItemHandler}.
 */
public final class VaultItemHandlerAdapter implements IItemHandler {

    public static final int EXTRACT_SLOT = 0;
    public static final int INSERT_MARKER_SLOT = 1;
    public static final int VIRTUAL_SLOT_COUNT = 2;

    private final IBulkItemHandler delegate;

    public VaultItemHandlerAdapter(IBulkItemHandler delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    @Override
    public int getSlots() {
        return VIRTUAL_SLOT_COUNT;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        if (slot != EXTRACT_SLOT) {
            return ItemStack.EMPTY;
        }
        ItemKey key = delegate.peekDefault();
        if (key == null) {
            return ItemStack.EMPTY;
        }
        long available = delegate.getCount(key);
        if (available <= 0L) {
            return ItemStack.EMPTY;
        }
        int capped = (int) Math.min(available, key.getMaxStackSize());
        return key.toStack(capped);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (slot < 0 || slot >= VIRTUAL_SLOT_COUNT || stack.isEmpty()) {
            return stack;
        }
        if (ItemKey.isContainerBomb(stack)) {
            return stack;
        }
        ItemKey key = ItemKey.of(stack);
        long inserted = delegate.insertBulk(key, stack.getCount(), simulate);
        if (inserted <= 0L) {
            return stack;
        }
        if (inserted >= stack.getCount()) {
            return ItemStack.EMPTY;
        }
        ItemStack remainder = stack.copy();
        remainder.shrink((int) inserted);
        return remainder;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (slot != EXTRACT_SLOT || amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemKey key = delegate.peekDefault();
        if (key == null) {
            return ItemStack.EMPTY;
        }
        int capped = Math.min(amount, key.getMaxStackSize());
        long extracted = delegate.extractBulk(key, capped, simulate);
        if (extracted <= 0L) {
            return ItemStack.EMPTY;
        }
        return key.toStack((int) extracted);
    }

    @Override
    public int getSlotLimit(int slot) {
        return 64;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return slot >= 0 && slot < VIRTUAL_SLOT_COUNT && !stack.isEmpty() && !ItemKey.isContainerBomb(stack);
    }
}
