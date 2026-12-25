package com.dwwlsm.sustainedindustry.block;

import net.minecraft.world.level.block.Block;

/**
 * Purpose:
 *   Structural building block for Sustained Industry heavy multiblocks ({@code riveted_steel_casing}
 *   and {@code industrial_steel_frame}).
 *
 * Invariants:
 *   - Pure decorative/structural block with zero ticking overhead.
 *
 * Boundaries:
 *   - Non-occluding behavior for {@code industrial_steel_frame} is configured via {@link Properties#noOcclusion()}.
 *
 * Side Effects:
 *   - None.
 */
public final class StructuralBlock extends Block {

    public StructuralBlock(Properties properties) {
        super(properties);
    }
}
