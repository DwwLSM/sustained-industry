package com.dwwlsm.sustainedindustry.item;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Purpose:
 *   Base item class providing consistent human-readable tooltips: a single concise summary line
 *   always visible, plus an expanded technical specification when the player holds Shift.
 *
 * Invariants:
 *   - Translation keys follow {@code tooltip.sustained_industry.<id>.summary} and {@code .detail}.
 *
 * Boundaries:
 *   - Client tooltip rendering only; does not alter item stack data or server state.
 *
 * Side Effects:
 *   - Appends formatted {@link Component} lines to the tooltip list during GUI hover.
 */
public class TooltipItem extends Item {

    private final String tooltipKeyPrefix;
    private final int burnTimeTicks;

    public TooltipItem(Properties properties, String registryPath) {
        this(properties, registryPath, 0);
    }

    public TooltipItem(Properties properties, String registryPath, int burnTimeTicks) {
        super(properties);
        this.tooltipKeyPrefix = "tooltip.sustained_industry." + registryPath;
        this.burnTimeTicks = burnTimeTicks;
    }

    @Override
    public int getBurnTime(ItemStack itemStack, @org.jetbrains.annotations.Nullable net.minecraft.world.item.crafting.RecipeType<?> recipeType) {
        return burnTimeTicks > 0 ? burnTimeTicks : super.getBurnTime(itemStack, recipeType);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltipComponents, flag);
        appendStandardTooltip(tooltipComponents, tooltipKeyPrefix);
    }

    public static void appendStandardTooltip(List<Component> tooltip, String keyPrefix) {
        tooltip.add(Component.translatable(keyPrefix + ".summary").withStyle(ChatFormatting.GRAY));
        if (Screen.hasShiftDown()) {
            tooltip.add(Component.translatable(keyPrefix + ".detail").withStyle(ChatFormatting.AQUA));
        } else {
            tooltip.add(Component.translatable("tooltip.sustained_industry.hold_shift").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        }
    }
}
