package com.dwwlsm.sustainedindustry.registry;

import com.dwwlsm.sustainedindustry.SustainedIndustry;
import com.dwwlsm.sustainedindustry.item.BulkPalletItem;
import com.dwwlsm.sustainedindustry.item.IndustrialWrenchItem;
import com.dwwlsm.sustainedindustry.item.TooltipBlockItem;
import com.dwwlsm.sustainedindustry.item.TooltipItem;
import com.dwwlsm.sustainedindustry.item.VaultBlockItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Supplier;

/**
 * Purpose:
 *   Canonical item registry for all 13 BlockItems, 6 standalone items/tools, and 3 fluid buckets
 *   (22 total items), every one equipped with human-readable Shift tooltips.
 *
 * Invariants:
 *   - Strictly matches the minimal item scope in PROPOSAL.md Chapter 2 (no bloat items).
 *
 * Boundaries:
 *   - Attached to the mod event bus during mod construction.
 *
 * Side Effects:
 *   - Populates NeoForge's {@code ITEM} registry under {@code sustained_industry}.
 */
public final class ModItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SustainedIndustry.MOD_ID);

    private static DeferredItem<TooltipBlockItem> blockItem(String name, Supplier<? extends Block> block) {
        return ITEMS.register(name, () -> new TooltipBlockItem(block.get(), new Item.Properties(), name));
    }

    // 2.1 Storage & Logistics BlockItems + Pallet
    public static final DeferredItem<VaultBlockItem> STACK_VAULT =
            ITEMS.register("stack_vault", () -> new VaultBlockItem(ModBlocks.STACK_VAULT.get(), new Item.Properties(), "stack_vault"));
    public static final DeferredItem<VaultBlockItem> HEAP_VAULT =
            ITEMS.register("heap_vault", () -> new VaultBlockItem(ModBlocks.HEAP_VAULT.get(), new Item.Properties(), "heap_vault"));
    public static final DeferredItem<TooltipBlockItem> BULK_CHUTE = blockItem("bulk_chute", ModBlocks.BULK_CHUTE);
    public static final DeferredItem<BulkPalletItem> BULK_PALLET =
            ITEMS.register("bulk_pallet", () -> new BulkPalletItem(new Item.Properties()));
    public static final DeferredItem<TooltipBlockItem> PALLET_PACKER = blockItem("pallet_packer", ModBlocks.PALLET_PACKER);
    public static final DeferredItem<TooltipBlockItem> UNIVERSAL_BUS_HATCH = blockItem("universal_bus_hatch", ModBlocks.UNIVERSAL_BUS_HATCH);

    // 2.2 Heavy Machines & Structural BlockItems
    public static final DeferredItem<TooltipBlockItem> DEEP_CRUST_DRILL = blockItem("deep_crust_drill", ModBlocks.DEEP_CRUST_DRILL);
    public static final DeferredItem<TooltipBlockItem> FROTH_FLOTATION_CELL = blockItem("froth_flotation_cell", ModBlocks.FROTH_FLOTATION_CELL);
    public static final DeferredItem<TooltipBlockItem> ACID_LEACHING_COLUMN = blockItem("acid_leaching_column", ModBlocks.ACID_LEACHING_COLUMN);
    public static final DeferredItem<TooltipBlockItem> HPHT_PRESS = blockItem("hpht_press", ModBlocks.HPHT_PRESS);
    public static final DeferredItem<TooltipBlockItem> HYDROTHERMAL_AUTOCLAVE = blockItem("hydrothermal_autoclave", ModBlocks.HYDROTHERMAL_AUTOCLAVE);
    public static final DeferredItem<TooltipBlockItem> RIVETED_STEEL_CASING = blockItem("riveted_steel_casing", ModBlocks.RIVETED_STEEL_CASING);
    public static final DeferredItem<TooltipBlockItem> INDUSTRIAL_STEEL_FRAME = blockItem("industrial_steel_frame", ModBlocks.INDUSTRIAL_STEEL_FRAME);
    public static final DeferredItem<TooltipBlockItem> INDUSTRIAL_SIGHT_GLASS = blockItem("industrial_sight_glass", ModBlocks.INDUSTRIAL_SIGHT_GLASS);

    // 2.3 Minimal Intermediate Items & Tool
    public static final DeferredItem<TooltipItem> SILICATE_TAILINGS =
            ITEMS.register("silicate_tailings", () -> new TooltipItem(new Item.Properties(), "silicate_tailings"));

    public static final DeferredItem<TooltipItem> SPENT_GYPSUM_SAND =
            ITEMS.register("spent_gypsum_sand", () -> new TooltipItem(new Item.Properties(), "spent_gypsum_sand"));

    public static final DeferredItem<TooltipItem> COMPRESSED_GRAPHITE_BLOCK =
            ITEMS.register("compressed_graphite_block", () -> new TooltipItem(new Item.Properties(), "compressed_graphite_block"));

    public static final DeferredItem<TooltipItem> CARBON_SLAG =
            ITEMS.register("carbon_slag", () -> new TooltipItem(new Item.Properties(), "carbon_slag", 1600));

    public static final DeferredItem<IndustrialWrenchItem> INDUSTRIAL_WRENCH =
            ITEMS.register("industrial_wrench", () -> new IndustrialWrenchItem(new Item.Properties()));

    // 2.3 Fluid Buckets
    public static final DeferredItem<BucketItem> DRILLING_MUD_BUCKET =
            ITEMS.register("drilling_mud_bucket", () -> new TooltipBucketItem(
                    ModFluids.DRILLING_MUD_SOURCE.get(),
                    new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1),
                    "drilling_mud_bucket"
            ));

    public static final DeferredItem<BucketItem> POLYMETALLIC_SLURRY_BUCKET =
            ITEMS.register("polymetallic_slurry_bucket", () -> new TooltipBucketItem(
                    ModFluids.POLYMETALLIC_SLURRY_SOURCE.get(),
                    new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1),
                    "polymetallic_slurry_bucket"
            ));

    public static final DeferredItem<BucketItem> WEAK_ACID_FILTRATE_BUCKET =
            ITEMS.register("weak_acid_filtrate_bucket", () -> new TooltipBucketItem(
                    ModFluids.WEAK_ACID_FILTRATE_SOURCE.get(),
                    new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1),
                    "weak_acid_filtrate_bucket"
            ));

    private static final class TooltipBucketItem extends BucketItem {
        private final String tooltipKeyPrefix;

        private TooltipBucketItem(net.minecraft.world.level.material.Fluid fluid, Properties props, String path) {
            super(fluid, props);
            this.tooltipKeyPrefix = "tooltip.sustained_industry." + path;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            super.appendHoverText(stack, context, tooltip, flag);
            TooltipItem.appendStandardTooltip(tooltip, tooltipKeyPrefix);
        }
    }

    private ModItems() {
    }
}
