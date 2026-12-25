package com.dwwlsm.sustainedindustry.item;

import com.dwwlsm.sustainedindustry.api.VaultContentsData;
import com.dwwlsm.sustainedindustry.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Purpose:
 *   Specialized {@link TooltipBlockItem} for Stack Vault and Heap Vault blocks. Displays a human-readable
 *   inventory overview when the BlockItem carries boxed {@link VaultContentsData}, and coordinates
 *   placement timing so {@code applyImplicitComponents} restores boxed items BEFORE multiblock merge
 *   preflight executes in {@code Block#setPlacedBy}.
 *
 * Invariants:
 *   - {@link #isPlacingFromItem()} is strictly balanced in a {@code try/finally} block on the calling thread.
 *
 * Boundaries:
 *   - Does not modify stack contents during hover rendering.
 *
 * Side Effects:
 *   - Appends stored inventory summary lines to item hover tooltips.
 */
public final class VaultBlockItem extends TooltipBlockItem {

    private static final ThreadLocal<Boolean> PLACING_FROM_ITEM = ThreadLocal.withInitial(() -> Boolean.FALSE);

    public VaultBlockItem(Block block, Properties properties, String registryPath) {
        super(block, properties, registryPath);
    }

    public static boolean isPlacingFromItem() {
        return Boolean.TRUE.equals(PLACING_FROM_ITEM.get());
    }

    @Override
    protected boolean placeBlock(BlockPlaceContext context, BlockState state) {
        PLACING_FROM_ITEM.set(Boolean.TRUE);
        try {
            return super.placeBlock(context, state);
        } finally {
            PLACING_FROM_ITEM.set(Boolean.FALSE);
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        if (ModDataComponents.VAULT_CONTENTS.isBound()) {
            VaultContentsData data = stack.get(ModDataComponents.VAULT_CONTENTS.get());
            return data != null && !data.isEmpty();
        }
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (ModDataComponents.VAULT_CONTENTS.isBound()) {
            VaultContentsData data = stack.get(ModDataComponents.VAULT_CONTENTS.get());
            if (data != null && !data.isEmpty()) {
                tooltip.add(Component.translatable(
                        "tooltip.sustained_industry.vault.stored_summary",
                        data.totalCount(),
                        data.entryCount()
                ).withStyle(ChatFormatting.GOLD));

                if (!data.stackVault()) {
                    tooltip.add(Component.translatable(
                            "tooltip.sustained_industry.vault.stored_mode",
                            Component.translatable(data.heapMode().translationKey())
                    ).withStyle(ChatFormatting.AQUA));
                }

                int previewLimit = Math.min(3, data.entries().size());
                for (int i = 0; i < previewLimit; i++) {
                    VaultContentsData.VaultEntry e = data.entries().get(i);
                    tooltip.add(Component.literal("  • ")
                            .append(e.key().toStack(1).getHoverName())
                            .append(" ×" + e.count())
                            .withStyle(ChatFormatting.YELLOW));
                }
                if (data.entries().size() > previewLimit) {
                    tooltip.add(Component.translatable(
                            "tooltip.sustained_industry.vault.stored_more",
                            data.entries().size() - previewLimit
                    ).withStyle(ChatFormatting.GRAY));
                }
            }
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
