package com.dwwlsm.sustainedindustry.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * Purpose:
 *   BlockItem subclass ensuring every Sustained Industry block displays a 1-line summary and
 *   Shift-expanded industrial details (multiblock size, FE/t, wrench controls) in inventory and JEI.
 *
 * Invariants:
 *   - Uses the exact same translation key convention as {@link TooltipItem}.
 *
 * Boundaries:
 *   - Delegates placement behavior entirely to {@link BlockItem}.
 *
 * Side Effects:
 *   - Appends formatted tooltip lines on hover.
 */
public class TooltipBlockItem extends BlockItem {

    private final String tooltipKeyPrefix;

    public TooltipBlockItem(Block block, Properties properties, String registryPath) {
        super(block, properties);
        this.tooltipKeyPrefix = "tooltip.sustained_industry." + registryPath;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltipComponents, flag);
        TooltipItem.appendStandardTooltip(tooltipComponents, tooltipKeyPrefix);
    }
}
