package com.dwwlsm.sustainedindustry;

import com.dwwlsm.sustainedindustry.api.HeapOutputMode;
import com.dwwlsm.sustainedindustry.api.IBulkItemHandler;
import com.dwwlsm.sustainedindustry.api.ItemKey;
import com.dwwlsm.sustainedindustry.storage.HeapVaultStorage;
import com.dwwlsm.sustainedindustry.storage.StackVaultStorage;
import com.dwwlsm.sustainedindustry.storage.VaultItemHandlerAdapter;
import com.dwwlsm.sustainedindustry.storage.VaultMultiblockHelper;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Purpose:
 *   High-intensity verification suite for Sustained Industry's O(1) storage kernel:
 *   {@link ItemKey}, {@link StackVaultStorage}, {@link HeapVaultStorage},
 *   {@link VaultItemHandlerAdapter}, and {@link VaultMultiblockHelper}.
 *   Executes 100,000-operation randomized fuzz conservation tests with simulated rollbacks.
 *
 * Invariants:
 *   - 100% item conservation across every push, pop, mode switch, and simulation.
 *   - Zero negative counts, zero duping, zero voiding.
 *
 * Boundaries:
 *   - Runs against real bootstrapped Minecraft 1.21.1 Item & DataComponent registries.
 *
 * Side Effects:
 *   - One-time static Minecraft {@link Bootstrap#bootStrap()} initialization for the test JVM.
 */
class StorageKernelFuzzTest {

    private static ItemKey[] SAMPLE_KEYS;

    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        Item[] items = new Item[]{
                Items.COBBLESTONE, Items.RAW_COPPER, Items.RAW_IRON, Items.RAW_GOLD,
                Items.COAL, Items.CHARCOAL, Items.DIAMOND, Items.REDSTONE,
                Items.GLOWSTONE_DUST, Items.LAPIS_LAZULI, Items.QUARTZ, Items.CLAY_BALL,
                Items.SAND, Items.GRAVEL, Items.TUFF, Items.ANDESITE,
                Items.IRON_INGOT, Items.COPPER_INGOT, Items.GOLD_INGOT, Items.EMERALD
        };
        SAMPLE_KEYS = new ItemKey[items.length];
        for (int i = 0; i < items.length; i++) {
            SAMPLE_KEYS[i] = ItemKey.of(items[i]);
        }
    }

    @Test
    void testItemKeyEqualityAndContainerGuard() {
        ItemKey k1 = ItemKey.of(Items.RAW_COPPER);
        ItemKey k2 = ItemKey.of(new ItemStack(Items.RAW_COPPER, 17));
        assertEquals(k1, k2);
        assertEquals(k1.hashCode(), k2.hashCode());
        assertFalse(k1.isContainerBomb());

        // Custom name patch produces distinct key and is allowed
        ItemStack named = new ItemStack(Items.RAW_COPPER, 1);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("High-Grade Ore"));
        ItemKey namedKey = ItemKey.of(named);
        assertNotEquals(k1, namedKey);
        assertFalse(namedKey.isContainerBomb());

        // Container bomb: Shulker box with CONTAINER component
        ItemStack shulker = new ItemStack(Items.SHULKER_BOX, 1);
        shulker.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.STONE, 64))));
        assertTrue(ItemKey.isContainerBomb(shulker));
        ItemKey shulkerKey = ItemKey.of(shulker);
        assertTrue(shulkerKey.isContainerBomb());

        // Container bomb: Bundle with BUNDLE_CONTENTS component
        ItemStack bundle = new ItemStack(Items.BUNDLE, 1);
        bundle.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(List.of(new ItemStack(Items.COAL, 8))));
        assertTrue(ItemKey.isContainerBomb(bundle));

        // Vaults must reject container bombs
        StackVaultStorage sv = new StackVaultStorage(10_000);
        HeapVaultStorage hv = new HeapVaultStorage(10_000);
        assertEquals(0L, sv.insertBulk(shulkerKey, 1, false));
        assertEquals(0L, hv.insertBulk(shulkerKey, 1, false));
        assertEquals(0L, sv.totalCount());
        assertEquals(0L, hv.totalCount());

        // Adapter must reject container bombs
        VaultItemHandlerAdapter adapter = new VaultItemHandlerAdapter(hv);
        assertFalse(adapter.isItemValid(0, shulker));
        assertEquals(1, adapter.insertItem(0, shulker, false).getCount());
    }

    @Test
    void testStackVault100kFuzzConservation() {
        final long capacity = 250_000L;
        final int maxRuns = 128;
        StackVaultStorage vault = new StackVaultStorage(capacity, maxRuns, () -> {});
        Random rng = new Random(20261225L);

        long expectedTotal = 0L;
        long totalInserted = 0L;
        long totalExtracted = 0L;

        for (int op = 0; op < 100_000; op++) {
            int action = rng.nextInt(10);
            ItemKey key = SAMPLE_KEYS[rng.nextInt(SAMPLE_KEYS.length)];
            long amount = 1 + rng.nextInt(512);

            if (action < 4) {
                // Simulate then execute insert
                long verBefore = vault.stateVersion();
                long totalBefore = vault.totalCount();
                long sim = vault.insertBulk(key, amount, true);
                assertEquals(verBefore, vault.stateVersion(), "Simulate insert must not change stateVersion");
                assertEquals(totalBefore, vault.totalCount(), "Simulate insert must not change totalCount");

                long actual = vault.insertBulk(key, amount, false);
                assertEquals(sim, actual, "Actual insert must exactly match simulated insert");
                expectedTotal += actual;
                totalInserted += actual;
            } else if (action < 7) {
                // Simulate then execute default LIFO pop
                long verBefore = vault.stateVersion();
                long totalBefore = vault.totalCount();
                IBulkItemHandler.ExtractResult sim = vault.extractDefaultBulk(amount, true);
                assertEquals(verBefore, vault.stateVersion(), "Simulate extract must not change stateVersion");
                assertEquals(totalBefore, vault.totalCount(), "Simulate extract must not change totalCount");

                IBulkItemHandler.ExtractResult actual = vault.extractDefaultBulk(amount, false);
                assertEquals(sim, actual, "Actual default extract must match simulated");
                expectedTotal -= actual.amount();
                totalExtracted += actual.amount();
            } else if (action < 9) {
                // Keyed LIFO extract (must only succeed when key equals top)
                ItemKey top = vault.peekDefault();
                long sim = vault.extractBulk(key, amount, true);
                if (!key.equals(top)) {
                    assertEquals(0L, sim, "Strict LIFO must reject non-top extraction");
                }
                long actual = vault.extractBulk(key, amount, false);
                assertEquals(sim, actual);
                expectedTotal -= actual;
                totalExtracted += actual;
            } else {
                // Pure simulate rollback check
                long verBefore = vault.stateVersion();
                vault.insertBulk(key, amount, true);
                vault.extractDefaultBulk(amount, true);
                assertEquals(verBefore, vault.stateVersion());
            }

            assertEquals(expectedTotal, vault.totalCount(), "Total count mismatch at op " + op);
            assertTrue(vault.totalCount() >= 0L && vault.totalCount() <= capacity);
            assertTrue(vault.runCount() <= maxRuns, "Exceeded maxRuns circuit breaker");
        }

        // Verify adjacent runs never share the same key and exact sum matches
        var runs = vault.snapshotRuns();
        long sumRuns = 0L;
        ItemKey prev = null;
        for (StackVaultStorage.StackEntry run : runs) {
            assertTrue(run.count > 0L, "Run count must be strictly positive");
            assertNotEquals(prev, run.key, "Adjacent runs must be merged");
            sumRuns += run.count;
            prev = run.key;
        }
        assertEquals(expectedTotal, sumRuns);
        assertEquals(totalInserted - totalExtracted, vault.totalCount());
    }

    @Test
    void testHeapVault100kFuzzConservationAndModes() {
        final long capacity = 500_000L;
        HeapVaultStorage vault = new HeapVaultStorage(capacity, 1024, () -> {});
        Map<ItemKey, Long> truth = new HashMap<>();
        Random rng = new Random(13372026L);
        long truthTotal = 0L;

        for (int op = 0; op < 100_000; op++) {
            int action = rng.nextInt(12);
            ItemKey key = SAMPLE_KEYS[rng.nextInt(SAMPLE_KEYS.length)];
            long amount = 1 + rng.nextInt(512);

            if (action < 5) {
                long verBefore = vault.stateVersion();
                long sim = vault.insertBulk(key, amount, true);
                assertEquals(verBefore, vault.stateVersion());
                long actual = vault.insertBulk(key, amount, false);
                assertEquals(sim, actual);
                if (actual > 0L) {
                    truth.merge(key, actual, Long::sum);
                    truthTotal += actual;
                }
            } else if (action < 8) {
                long verBefore = vault.stateVersion();
                long sim = vault.extractBulk(key, amount, true);
                assertEquals(verBefore, vault.stateVersion());
                long actual = vault.extractBulk(key, amount, false);
                assertEquals(sim, actual);
                if (actual > 0L) {
                    long rem = truth.getOrDefault(key, 0L) - actual;
                    assertTrue(rem >= 0L, "Negative truth count detected");
                    if (rem == 0L) {
                        truth.remove(key);
                    } else {
                        truth.put(key, rem);
                    }
                    truthTotal -= actual;
                }
            } else if (action < 10) {
                // Default priority extraction
                ItemKey peeked = vault.peekDefault();
                if (!truth.isEmpty()) {
                    assertNotNull(peeked);
                    long peekCount = truth.getOrDefault(peeked, 0L);
                    assertTrue(peekCount > 0L);
                    if (vault.mode() == HeapOutputMode.MAX_OVERFLOW) {
                        long maxTruth = truth.values().stream().mapToLong(Long::longValue).max().orElse(0L);
                        assertEquals(maxTruth, peekCount, "MAX_OVERFLOW must return global maximum at op " + op);
                    } else if (vault.mode() == HeapOutputMode.MIN_SHORTAGE) {
                        long minTruth = truth.values().stream().mapToLong(Long::longValue).min().orElse(0L);
                        assertEquals(minTruth, peekCount, "MIN_SHORTAGE must return global minimum at op " + op);
                    }
                } else {
                    assertNull(peeked);
                }
                IBulkItemHandler.ExtractResult res = vault.extractDefaultBulk(amount, false);
                if (!res.isEmpty()) {
                    long rem = truth.getOrDefault(res.key(), 0L) - res.amount();
                    assertTrue(rem >= 0L);
                    if (rem == 0L) {
                        truth.remove(res.key());
                    } else {
                        truth.put(res.key(), rem);
                    }
                    truthTotal -= res.amount();
                }
            } else if (action == 10) {
                vault.cycleMode();
            } else {
                // Pure simulate rollback
                long verBefore = vault.stateVersion();
                vault.insertBulk(key, amount, true);
                vault.extractBulk(key, amount, true);
                vault.extractDefaultBulk(amount, true);
                assertEquals(verBefore, vault.stateVersion());
            }

            assertEquals(truthTotal, vault.totalCount(), "Heap totalCount mismatch at op " + op);
            assertEquals(truth.size(), vault.uniqueTypeCount(), "Heap uniqueTypeCount mismatch at op " + op);
            if (vault.mode() != HeapOutputMode.OFF) {
                int maxAllowedQueue = Math.max(64, Math.max(1, vault.uniqueTypeCount()) * 4);
                assertTrue(vault.queueSizeForTesting() <= maxAllowedQueue,
                        "Lazy heap compaction invariant violated: size=" + vault.queueSizeForTesting());
            }
        }

        // Exact per-key verification after 100,000 ops
        for (ItemKey key : SAMPLE_KEYS) {
            assertEquals(truth.getOrDefault(key, 0L), vault.getCount(key), "Per-key count mismatch for " + key);
        }
    }

    @Test
    void testVaultItemHandlerAdapter2SlotConservation() {
        HeapVaultStorage vault = new HeapVaultStorage(100_000L);
        VaultItemHandlerAdapter adapter = new VaultItemHandlerAdapter(vault);
        assertEquals(2, adapter.getSlots());
        assertTrue(adapter.getStackInSlot(1).isEmpty());

        Random rng = new Random(999L);
        long expectedTotal = 0L;

        for (int i = 0; i < 20_000; i++) {
            ItemKey key = SAMPLE_KEYS[rng.nextInt(SAMPLE_KEYS.length)];
            int count = 1 + rng.nextInt(64);
            if (rng.nextBoolean()) {
                int slot = rng.nextInt(2);
                ItemStack in = key.toStack(count);
                ItemStack simRem = adapter.insertItem(slot, in, true);
                ItemStack rem = adapter.insertItem(slot, in, false);
                assertEquals(simRem.getCount(), rem.getCount());
                expectedTotal += (count - rem.getCount());
            } else {
                ItemStack simOut = adapter.extractItem(0, count, true);
                ItemStack out = adapter.extractItem(0, count, false);
                assertEquals(simOut.getCount(), out.getCount());
                expectedTotal -= out.getCount();
                // Slot 1 must never yield items
                assertTrue(adapter.extractItem(1, count, false).isEmpty());
                assertTrue(adapter.getStackInSlot(1).isEmpty());
            }
            assertEquals(expectedTotal, vault.totalCount());
        }
    }

    @Test
    void testVaultCuboidDimensionValidation() {
        assertTrue(VaultMultiblockHelper.isValidCuboidDimensions(1, 1, 1));
        assertTrue(VaultMultiblockHelper.isValidCuboidDimensions(3, 3, 16));
        assertTrue(VaultMultiblockHelper.isValidCuboidDimensions(16, 3, 3));
        assertTrue(VaultMultiblockHelper.isValidCuboidDimensions(3, 16, 3));
        assertFalse(VaultMultiblockHelper.isValidCuboidDimensions(4, 4, 1));
        assertFalse(VaultMultiblockHelper.isValidCuboidDimensions(3, 3, 17));
        assertFalse(VaultMultiblockHelper.isValidCuboidDimensions(0, 3, 3));
    }
}
