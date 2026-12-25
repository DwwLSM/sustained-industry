package com.dwwlsm.sustainedindustry.item;

import com.dwwlsm.sustainedindustry.api.ItemKey;
import com.dwwlsm.sustainedindustry.api.PalletData;
import com.dwwlsm.sustainedindustry.registry.ModDataComponents;
import com.dwwlsm.sustainedindustry.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Purpose:
 *   Unstackable industrial steel-strapped Bulk Pallet item carrying a single homogeneous
 *   {@link PalletData} payload (64 or 512 items) via Minecraft 1.21.1 {@code DataComponentType}.
 *   Compresses item entities and slot interactions on Create belts, mechanical arms, and trains
 *   by 64x–512x.
 *
 * Invariants:
 *   - Max stack size is strictly 1.
 *   - Nesting is forbidden: a Bulk Pallet may never store another Bulk Pallet or container bomb.
 *
 * Boundaries:
 *   - Packed and unpacked exclusively via {@code PalletPackerBlockEntity} or factory helper methods.
 *
 * Side Effects:
 *   - Displays stored item identity and quantity in item hover tooltips.
 */
public final class BulkPalletItem extends TooltipItem {

    public BulkPalletItem(Properties properties) {
        super(properties.stacksTo(1), "bulk_pallet");
    }

    @Nullable
    public static PalletData getPalletData(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof BulkPalletItem)) {
            return null;
        }
        return stack.get(ModDataComponents.PALLET_DATA.get());
    }

    public static boolean canPackItem(ItemKey key) {
        if (key == null || key.isContainerBomb()) {
            return false;
        }
        return !(key.item() instanceof BulkPalletItem);
    }

    public static ItemStack createFilled(ItemKey key, int count) {
        if (!canPackItem(key)) {
            throw new IllegalArgumentException("Item cannot be packed into a Bulk Pallet: " + key);
        }
        ItemStack stack = new ItemStack(ModItems.BULK_PALLET.get());
        stack.set(ModDataComponents.PALLET_DATA.get(), new PalletData(key, count));
        return stack;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return getPalletData(stack) != null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        PalletData data = getPalletData(stack);
        if (data != null) {
            Component itemName = data.key().toStack(1).getHoverName();
            tooltip.add(Component.translatable("tooltip.sustained_industry.pallet.contents", itemName, data.count())
                    .withStyle(ChatFormatting.GOLD));
        } else {
            tooltip.add(Component.translatable("tooltip.sustained_industry.pallet.empty")
                    .withStyle(ChatFormatting.YELLOW));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
