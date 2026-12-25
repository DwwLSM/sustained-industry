package com.dwwlsm.sustainedindustry.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Purpose:
 *   Immutable outcome of validating a heavy multiblock structure around a controller.
 *   When valid, carries all discovered Universal Bus Hatches and Industrial Sight Glass positions;
 *   when invalid, pinpoints the exact world coordinate and human-readable expected block name.
 *
 * Invariants:
 *   - When {@code formed == true}, {@code missingPos} and {@code expectedBlockName} are null.
 *   - When {@code formed == false}, {@code missingPos} and {@code expectedBlockName} are non-null.
 *
 * Boundaries:
 *   - Pure value record; performs no world mutations.
 *
 * Side Effects:
 *   - None.
 */
public record MultiblockValidationResult(
        boolean formed,
        List<BlockPos> busHatches,
        List<BlockPos> sightGlasses,
        @Nullable BlockPos missingPos,
        @Nullable Component expectedBlockName
) {
    public static MultiblockValidationResult valid(List<BlockPos> busHatches, List<BlockPos> sightGlasses) {
        return new MultiblockValidationResult(true, List.copyOf(busHatches), List.copyOf(sightGlasses), null, null);
    }

    public static MultiblockValidationResult invalid(BlockPos missingPos, Component expectedBlockName) {
        return new MultiblockValidationResult(false, List.of(), List.of(), missingPos, expectedBlockName);
    }
}
