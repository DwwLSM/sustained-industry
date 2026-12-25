package com.dwwlsm.sustainedindustry;

import com.dwwlsm.sustainedindustry.api.HeapOutputMode;
import com.dwwlsm.sustainedindustry.api.ItemKey;
import com.dwwlsm.sustainedindustry.api.PalletData;
import com.dwwlsm.sustainedindustry.api.VaultContentsData;
import com.dwwlsm.sustainedindustry.blockentity.HeapVaultBlockEntity;
import com.dwwlsm.sustainedindustry.blockentity.HeavyMachineBlockEntity;
import com.dwwlsm.sustainedindustry.blockentity.PalletPackerBlockEntity;
import com.dwwlsm.sustainedindustry.blockentity.StackVaultBlockEntity;
import com.dwwlsm.sustainedindustry.blockentity.UniversalBusHatchBlockEntity;
import com.dwwlsm.sustainedindustry.multiblock.MachineType;
import com.dwwlsm.sustainedindustry.recipe.ChanceOutput;
import com.dwwlsm.sustainedindustry.recipe.IndustrialMachineRecipe;
import com.dwwlsm.sustainedindustry.registry.ModBlocks;
import com.dwwlsm.sustainedindustry.registry.ModDataComponents;
import com.dwwlsm.sustainedindustry.registry.ModFluids;
import com.dwwlsm.sustainedindustry.registry.ModItems;
import com.dwwlsm.sustainedindustry.storage.HeapVaultStorage;
import com.dwwlsm.sustainedindustry.storage.RestorableEnergyStorage;
import com.dwwlsm.sustainedindustry.storage.StackVaultStorage;
import com.dwwlsm.sustainedindustry.storage.VaultMultiblockHelper;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Purpose:
 *   Comprehensive P0 & P1 regression test suite covering:
 *   - Read-only vault merge preflight rejection (capacity, maxRuns, maxUniqueTypes) with 100% conservation;
 *   - Break-first lossless migration & maximal cuboid partitioning;
 *   - Single-block DataComponent boxing without double-drop dupes & placement restoration;
 *   - Anti-Book-Ban serialized byte-size ceiling guard;
 *   - Universal Bus fluid push rollback on deceptive/partial EXECUTE acceptance;
 *   - HeavyMachine & PalletPacker save/load energy persistence above maxReceive;
 *   - PalletData anti-nesting (self & boxed vaults), Mekanism acid buffer separation,
 *     and HeavyMachine 128-unique-output-type room guard.
 *
 * Invariants:
 *   - Zero item loss, zero fluid loss, zero energy truncation, zero dupes across every test case.
 *
 * Boundaries:
 *   - Runs inside NeoForge ModDevGradle JUnit environment with real registries.
 *
 * Side Effects:
 *   - None outside in-memory test instances.
 */
class P0P1RegressionTest {

    private static HolderLookup.Provider REGISTRIES;

    @BeforeAll
    static void initRegistries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        REGISTRIES = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    }

    @Test
    void testMergePreflightRejectsOverCapacityAndLimitsWithoutMutatingSources() {
        // 1. Stack Vault: over maxRuns rejected cleanly without touching source runs
        StackVaultStorage s1 = new StackVaultStorage(10_000L, 4, () -> {});
        StackVaultStorage s2 = new StackVaultStorage(10_000L, 4, () -> {});
        s1.insertBulk(ItemKey.of(Items.COBBLESTONE), 100, false);
        s1.insertBulk(ItemKey.of(Items.IRON_ORE), 100, false);
        s1.insertBulk(ItemKey.of(Items.GOLD_ORE), 100, false);
        s2.insertBulk(ItemKey.of(Items.COPPER_ORE), 100, false);
        s2.insertBulk(ItemKey.of(Items.COAL), 100, false);

        var runDenial = VaultMultiblockHelper.preflightStackMerge(List.of(s1, s2), 20_000L, 4);
        assertFalse(runDenial.allowed(), "5 merged runs must exceed maxRuns=4");
        assertEquals("message.sustained_industry.vault.merge_denied_runs", runDenial.denialMessageKey());
        assertEquals(300L, s1.totalCount(), "Preflight refusal must not drain s1");
        assertEquals(200L, s2.totalCount(), "Preflight refusal must not drain s2");

        // Adjacent same-key coalescing: s1 ends with GOLD_ORE, s3 starts with GOLD_ORE -> only 4 merged runs -> allowed!
        StackVaultStorage s3 = new StackVaultStorage(10_000L, 4, () -> {});
        s3.insertBulk(ItemKey.of(Items.GOLD_ORE), 50, false);
        s3.insertBulk(ItemKey.of(Items.COAL), 50, false);
        var coalescedOk = VaultMultiblockHelper.preflightStackMerge(List.of(s1, s3), 20_000L, 4);
        assertTrue(coalescedOk.allowed(), "Boundary same-key coalescing should keep merged runs at 4");

        // Capacity denial
        var capDenial = VaultMultiblockHelper.preflightStackMerge(List.of(s1, s2), 400L, 10);
        assertFalse(capDenial.allowed());
        assertEquals("message.sustained_industry.vault.merge_denied_capacity", capDenial.denialMessageKey());

        // 2. Heap Vault: over maxUniqueTypes rejected cleanly
        HeapVaultStorage h1 = new HeapVaultStorage(10_000L, 3, () -> {});
        HeapVaultStorage h2 = new HeapVaultStorage(10_000L, 3, () -> {});
        h1.insertBulk(ItemKey.of(Items.COBBLESTONE), 500, false);
        h1.insertBulk(ItemKey.of(Items.SAND), 500, false);
        h2.insertBulk(ItemKey.of(Items.GRAVEL), 500, false);
        h2.insertBulk(ItemKey.of(Items.CLAY_BALL), 500, false);

        var typeDenial = VaultMultiblockHelper.preflightHeapMerge(List.of(h1, h2), 20_000L, 3);
        assertFalse(typeDenial.allowed(), "4 unique types must exceed maxUniqueTypes=3");
        assertEquals("message.sustained_industry.vault.merge_denied_types", typeDenial.denialMessageKey());
        assertEquals(1000L, h1.totalCount());
        assertEquals(1000L, h2.totalCount());
    }

    @Test
    void testBreakFirstLosslessMigrationAndCuboidPartitioning() {
        // 1. Partitioning an L-shape (breaking 1 corner of 2x2x1) maximizes surviving capacity (2x1x1 + 1x1x1 = 3 blocks)
        Set<BlockPos> lShape = Set.of(
                new BlockPos(0, 0, 0),
                new BlockPos(1, 0, 0),
                new BlockPos(0, 0, 1)
        );
        var groups = VaultMultiblockHelper.partitionIntoMaximalCuboids(lShape);
        assertEquals(2, groups.size());
        int totalBlocks = groups.stream().mapToInt(g -> g.members().size()).sum();
        assertEquals(3, totalBlocks);
        assertEquals(2, groups.get(0).members().size());
        assertEquals(1, groups.get(1).members().size());

        // 2. Stack Vault break: 100% migrates when survivor fits
        StackVaultStorage sourceStack = new StackVaultStorage(16_384L);
        sourceStack.insertBulk(ItemKey.of(Items.RAW_COPPER), 4_000L, false);
        sourceStack.insertBulk(ItemKey.of(Items.RAW_IRON), 3_000L, false);
        StackVaultStorage survivorStack = new StackVaultStorage(8_192L);

        VaultContentsData leftoverNone = VaultMultiblockHelper.migrateStackOnBreak(sourceStack, List.of(survivorStack));
        assertNull(leftoverNone, "All 7,000 items fit in 8,192 survivor -> zero boxed leftover");
        assertEquals(0L, sourceStack.totalCount());
        assertEquals(7_000L, survivorStack.totalCount());
        assertEquals(ItemKey.of(Items.RAW_IRON), survivorStack.peekDefault(), "LIFO top order preserved");

        // 3. Stack Vault break with shrinkage overflow: zero truncation! Excess goes into boxed VaultContentsData
        StackVaultStorage bigSource = new StackVaultStorage(16_384L);
        bigSource.insertBulk(ItemKey.of(Items.COBBLESTONE), 14_000L, false);
        StackVaultStorage smallSurvivor = new StackVaultStorage(8_192L);

        VaultContentsData overflowBox = VaultMultiblockHelper.migrateStackOnBreak(bigSource, List.of(smallSurvivor));
        assertNotNull(overflowBox);
        assertEquals(8_192L, smallSurvivor.totalCount());
        assertEquals(5_808L, overflowBox.totalCount());
        assertEquals(14_000L, smallSurvivor.totalCount() + overflowBox.totalCount(), "100% conservation across survivor + boxed item");

        // 4. Heap Vault break preserves HeapOutputMode on survivors & boxed leftover
        HeapVaultStorage sourceHeap = new HeapVaultStorage(16_384L);
        sourceHeap.setMode(HeapOutputMode.MAX_OVERFLOW);
        sourceHeap.insertBulk(ItemKey.of(Items.COBBLESTONE), 10_000L, false);
        sourceHeap.insertBulk(ItemKey.of(Items.DIAMOND), 500L, false);
        HeapVaultStorage survivorHeap = new HeapVaultStorage(8_192L);

        VaultContentsData heapOverflow = VaultMultiblockHelper.migrateHeapOnBreak(sourceHeap, List.of(survivorHeap));
        assertNotNull(heapOverflow);
        assertEquals(HeapOutputMode.MAX_OVERFLOW, survivorHeap.mode());
        assertEquals(HeapOutputMode.MAX_OVERFLOW, heapOverflow.heapMode());
        assertEquals(10_500L, survivorHeap.totalCount() + heapOverflow.totalCount());
    }

    @Test
    void testSingleBlockBoxingRestoreAndAntiDupeLootTables() throws IOException {
        // 1. Box a single Stack Vault with 25,000 items (far exceeding the old 64*64=4096 silent cap)
        StackVaultBlockEntity origStackBe = new StackVaultBlockEntity(BlockPos.ZERO, ModBlocks.STACK_VAULT.get().defaultBlockState());
        origStackBe.getLocalStorage().setCapacity(32_768L);
        origStackBe.getLocalStorage().insertBulk(ItemKey.of(Items.COBBLESTONE), 20_000L, false);
        origStackBe.getLocalStorage().insertBulk(ItemKey.of(Items.RAW_GOLD), 5_000L, false);

        VaultContentsData boxed = VaultMultiblockHelper.migrateStackOnBreak(origStackBe.getLocalStorage(), List.of());
        assertNotNull(boxed);
        assertEquals(25_000L, boxed.totalCount());
        assertFalse(boxed.exceedsPacketLimit(REGISTRIES), "Compact bulk payload must be well within packet safety limit");

        // 2. Restore onto a fresh placed StackVaultBlockEntity -> 100% lossless
        StackVaultBlockEntity restoredStackBe = new StackVaultBlockEntity(BlockPos.ZERO, ModBlocks.STACK_VAULT.get().defaultBlockState());
        restoredStackBe.restoreContentsData(boxed);
        assertEquals(25_000L, restoredStackBe.getLocalStorage().totalCount());
        assertEquals(ItemKey.of(Items.RAW_GOLD), restoredStackBe.getLocalStorage().peekDefault());

        // 3. Same for HeapVaultBlockEntity + mode restoration
        HeapVaultBlockEntity origHeapBe = new HeapVaultBlockEntity(BlockPos.ZERO, ModBlocks.HEAP_VAULT.get().defaultBlockState());
        origHeapBe.getLocalStorage().setMode(HeapOutputMode.MIN_SHORTAGE);
        origHeapBe.getLocalStorage().insertBulk(ItemKey.of(Items.REDSTONE), 3_000L, false);
        origHeapBe.getLocalStorage().insertBulk(ItemKey.of(Items.LAPIS_LAZULI), 1_200L, false);
        VaultContentsData boxedHeap = VaultMultiblockHelper.migrateHeapOnBreak(origHeapBe.getLocalStorage(), List.of());
        assertNotNull(boxedHeap);

        HeapVaultBlockEntity restoredHeapBe = new HeapVaultBlockEntity(BlockPos.ZERO, ModBlocks.HEAP_VAULT.get().defaultBlockState());
        restoredHeapBe.restoreContentsData(boxedHeap);
        assertEquals(4_200L, restoredHeapBe.getLocalStorage().totalCount());
        assertEquals(HeapOutputMode.MIN_SHORTAGE, restoredHeapBe.getLocalStorage().mode());
        assertEquals(ItemKey.of(Items.LAPIS_LAZULI), restoredHeapBe.getLocalStorage().peekDefault());

        // 4. Verify boxed vault ItemStack is strictly blocked from nesting inside vaults or Bulk Pallets
        ItemStack boxedStackItem = new ItemStack(ModItems.STACK_VAULT.get(), 1);
        boxedStackItem.set(ModDataComponents.VAULT_CONTENTS.get(), boxed);
        assertTrue(ItemKey.isContainerBomb(boxedStackItem), "Non-empty boxed vault must be flagged as container bomb");
        ItemKey boxedKey = ItemKey.of(boxedStackItem);
        assertTrue(boxedKey.isContainerBomb());
        assertEquals(0L, new StackVaultStorage(10_000L).insertBulk(boxedKey, 1, false));
        assertEquals(0L, new HeapVaultStorage(10_000L).insertBulk(boxedKey, 1, false));
        assertThrows(IllegalArgumentException.class, () -> new PalletData(boxedKey, 1));

        // 5. Empty vault ItemStack IS allowed (no VAULT_CONTENTS)
        ItemStack emptyVaultItem = new ItemStack(ModItems.STACK_VAULT.get(), 1);
        assertFalse(ItemKey.isContainerBomb(emptyVaultItem));

        // 6. Verify loot tables for stack_vault & heap_vault enforce unified single-drop copy_components (zero dupe)
        Path ltRoot = resolveDataRoot().resolve("sustained_industry/loot_table/blocks");
        for (String vaultId : List.of("stack_vault", "heap_vault")) {
            JsonObject lt = JsonParser.parseString(Files.readString(ltRoot.resolve(vaultId + ".json"))).getAsJsonObject();
            JsonArray pools = lt.getAsJsonArray("pools");
            assertEquals(1, pools.size(), vaultId + " loot table must have exactly 1 pool to prevent dupes");
            JsonObject pool = pools.get(0).getAsJsonObject();
            assertEquals(1.0, pool.get("rolls").getAsDouble());
            JsonArray entries = pool.getAsJsonArray("entries");
            assertEquals(1, entries.size());
            JsonArray functions = entries.get(0).getAsJsonObject().getAsJsonArray("functions");
            assertNotNull(functions, vaultId + " loot table must attach copy_components function");
            boolean hasCopyVaultContents = false;
            for (var f : functions) {
                JsonObject fo = f.getAsJsonObject();
                if ("minecraft:copy_components".equals(fo.get("function").getAsString())
                        && "block_entity".equals(fo.get("source").getAsString())
                        && fo.getAsJsonArray("include").toString().contains("sustained_industry:vault_contents")) {
                    hasCopyVaultContents = true;
                }
            }
            assertTrue(hasCopyVaultContents, vaultId + " loot table must copy sustained_industry:vault_contents");
        }
    }

    @Test
    void testAntiBookBanRejectsOversizedPayload() {
        // Build a vault payload with hundreds of heavily-named distinct items exceeding 32 KiB
        String longName = "X".repeat(250);
        List<VaultContentsData.VaultEntry> heavyEntries = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            ItemStack st = new ItemStack(Items.PAPER, 1);
            st.set(DataComponents.CUSTOM_NAME, Component.literal(longName + "_" + i));
            heavyEntries.add(new VaultContentsData.VaultEntry(ItemKey.of(st), 1L));
        }
        VaultContentsData huge = new VaultContentsData(false, HeapOutputMode.OFF, heavyEntries);
        int measured = huge.measureSerializedBytes(REGISTRIES);
        assertTrue(measured > VaultContentsData.MAX_SERIALIZED_BYTES,
                "Expected > " + VaultContentsData.MAX_SERIALIZED_BYTES + " bytes, got " + measured);
        assertTrue(huge.exceedsPacketLimit(REGISTRIES), "Oversized vault payload must trigger Anti-Book-Ban guard");
    }

    @Test
    void testUniversalBusFluidPushRollbackZeroVoiding() {
        FluidTank source = new FluidTank(16_000);
        source.fill(new FluidStack(ModFluids.DRILLING_MUD_SOURCE.get(), 4_000), IFluidHandler.FluidAction.EXECUTE);

        // Misbehaving target tank: SIMULATE promises 4000 mB, but EXECUTE only accepts 1250 mB!
        FluidTank backingTarget = new FluidTank(16_000);
        IFluidHandler partialTarget = new IFluidHandler() {
            @Override public int getTanks() { return 1; }
            @Override public FluidStack getFluidInTank(int tank) { return backingTarget.getFluid(); }
            @Override public int getTankCapacity(int tank) { return backingTarget.getCapacity(); }
            @Override public boolean isFluidValid(int tank, FluidStack stack) { return true; }
            @Override public int fill(FluidStack resource, FluidAction action) {
                if (action.simulate()) {
                    return resource.getAmount(); // Over-promises on SIMULATE
                }
                return backingTarget.fill(resource.copyWithAmount(Math.min(1_250, resource.getAmount())), FluidAction.EXECUTE);
            }
            @Override public FluidStack drain(FluidStack resource, FluidAction action) { return FluidStack.EMPTY; }
            @Override public FluidStack drain(int maxDrain, FluidAction action) { return FluidStack.EMPTY; }
        };

        int moved = UniversalBusHatchBlockEntity.transferFluidSafely(source, partialTarget, 4_000);
        assertEquals(1_250, moved);
        assertEquals(1_250, backingTarget.getFluidAmount());
        assertEquals(2_750, source.getFluidAmount(), "Unaccepted 2750 mB must be immediately refunded to source");
        assertEquals(4_000, source.getFluidAmount() + backingTarget.getFluidAmount(), "100% fluid conservation");
    }

    @Test
    void testEnergySaveLoadConservationAboveMaxReceive() {
        // 1. Direct RestorableEnergyStorage check
        RestorableEnergyStorage direct = new RestorableEnergyStorage(2_000_000, 8_000, 0);
        direct.setEnergyStored(1_500_000);
        assertEquals(1_500_000, direct.getEnergyStored());

        // 2. HeavyMachineBlockEntity (HPHT_PRESS: capacity 2,000,000, maxReceive 8,000) save/load round-trip
        HeavyMachineBlockEntity hphtSaved = new HeavyMachineBlockEntity(
                BlockPos.ZERO, ModBlocks.HPHT_PRESS.get().defaultBlockState());
        hphtSaved.getRestorableEnergyStorage().setEnergyStored(1_500_000);
        CompoundTag machineTag = hphtSaved.saveWithoutMetadata(REGISTRIES);

        HeavyMachineBlockEntity hphtLoaded = new HeavyMachineBlockEntity(
                BlockPos.ZERO, ModBlocks.HPHT_PRESS.get().defaultBlockState());
        hphtLoaded.loadWithComponents(machineTag, REGISTRIES);
        assertEquals(1_500_000, hphtLoaded.getEnergyStorage().getEnergyStored(),
                "Loaded HPHT energy must NOT be truncated by maxReceive (8,000 FE)");

        // 3. PalletPackerBlockEntity (capacity 20,000, maxReceive 400) save/load round-trip
        PalletPackerBlockEntity packerSaved = new PalletPackerBlockEntity(
                BlockPos.ZERO, ModBlocks.PALLET_PACKER.get().defaultBlockState());
        for (int i = 0; i < 40; i++) {
            packerSaved.getEnergyStorage().receiveEnergy(400, false);
        }
        assertEquals(16_000, packerSaved.getEnergyStorage().getEnergyStored());
        CompoundTag packerTag = packerSaved.saveWithoutMetadata(REGISTRIES);

        PalletPackerBlockEntity packerLoaded = new PalletPackerBlockEntity(
                BlockPos.ZERO, ModBlocks.PALLET_PACKER.get().defaultBlockState());
        packerLoaded.loadWithComponents(packerTag, REGISTRIES);
        assertEquals(16_000, packerLoaded.getEnergyStorage().getEnergyStored(),
                "Loaded PalletPacker energy must NOT be truncated by maxReceive (400 FE)");
    }

    @Test
    void testPalletDataSelfNestingGuardAndMekanismAcidSeparationAndOutputTypesCap() {
        // 1. PalletData compact constructor explicitly rejects bulk_pallet itself
        assertThrows(IllegalArgumentException.class,
                () -> new PalletData(ItemKey.of(ModItems.BULK_PALLET.get()), 1),
                "PalletData must reject nesting bulk_pallet inside itself");

        // 2. Mekanism Sulfuric Acid chemical buffer is strictly separated from weak_acid_filtrate byproduct tank
        HeavyMachineBlockEntity acidCol = new HeavyMachineBlockEntity(
                BlockPos.ZERO, ModBlocks.ACID_LEACHING_COLUMN.get().defaultBlockState());
        assertEquals(500, acidCol.injectMekanismSulfuricAcid(500, true));
        assertEquals(0, acidCol.getMekanismSulfuricAcidMb());
        assertEquals(500, acidCol.injectMekanismSulfuricAcid(500, false));
        assertEquals(500, acidCol.getMekanismSulfuricAcidMb());
        assertTrue(acidCol.getOutputFluidTank().getFluidInTank(0).isEmpty(),
                "Incoming Mekanism Sulfuric Acid must NEVER pollute weak_acid_filtrate byproduct tank");

        // Non-acid machine must reject Mekanism Sulfuric Acid
        HeavyMachineBlockEntity hpht = new HeavyMachineBlockEntity(
                BlockPos.ZERO, ModBlocks.HPHT_PRESS.get().defaultBlockState());
        assertEquals(0, hpht.injectMekanismSulfuricAcid(500, false));

        // 3. HeavyMachineBlockEntity.hasOutputRoom() enforces 128 unique output types cap
        HeavyMachineBlockEntity machine = new HeavyMachineBlockEntity(
                BlockPos.ZERO, ModBlocks.FROTH_FLOTATION_CELL.get().defaultBlockState());
        for (int i = 0; i < HeavyMachineBlockEntity.MAX_OUTPUT_UNIQUE_TYPES; i++) {
            ItemStack unique = new ItemStack(Items.STONE, 1);
            unique.set(DataComponents.CUSTOM_NAME, Component.literal("UniqueOut_" + i));
            machine.getOutputBulkBuffer().insertBulk(ItemKey.of(unique), 1L, false);
        }
        IndustrialMachineRecipe newTypeRecipe = new IndustrialMachineRecipe(
                MachineType.FROTH_FLOTATION_CELL,
                List.of(),
                List.of(),
                List.of(new ChanceOutput(Optional.empty(), BuiltInRegistries.ITEM.getKey(Items.DIAMOND), 1, 1.0, false)),
                List.of(),
                20,
                100
        );
        assertFalse(machine.hasOutputRoom(newTypeRecipe),
                "hasOutputRoom must return false when output buffer already holds 128 distinct item types");
    }

    private static Path resolveDataRoot() {
        Path cwd = Path.of("").toAbsolutePath();
        for (Path dir = cwd; dir != null; dir = dir.getParent()) {
            Path candidate = dir.resolve("src").resolve("main").resolve("resources").resolve("data");
            if (Files.isDirectory(candidate)) {
                return candidate;
            }
        }
        return Path.of("src", "main", "resources", "data");
    }
}
