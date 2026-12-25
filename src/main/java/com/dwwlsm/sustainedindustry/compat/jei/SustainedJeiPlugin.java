package com.dwwlsm.sustainedindustry.compat.jei;

import com.dwwlsm.sustainedindustry.SustainedIndustry;
import com.dwwlsm.sustainedindustry.multiblock.MachineType;
import com.dwwlsm.sustainedindustry.recipe.IndustrialMachineRecipe;
import com.dwwlsm.sustainedindustry.registry.ModBlocks;
import com.dwwlsm.sustainedindustry.registry.ModItems;
import com.dwwlsm.sustainedindustry.registry.ModRecipes;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Purpose:
 *   Soft-dependency JEI plugin registering all five Sustained Industry heavy machine categories,
 *   catalysts, data-driven recipes, and plain-language JEI Info pages for core logistics &
 *   industrial components so players can learn every mechanic without leaving the game.
 *
 * Invariants:
 *   - Discovered and instantiated solely by JEI when JEI is installed; zero runtime impact otherwise.
 *
 * Boundaries:
 *   - Isolated under {@code compat/jei}.
 *
 * Side Effects:
 *   - Registers five recipe categories, catalysts, recipes, and JEI ingredient info pages.
 */
@JeiPlugin
public final class SustainedJeiPlugin implements IModPlugin {

    private static final ResourceLocation PLUGIN_UID = SustainedIndustry.id("jei_plugin");
    private final Map<MachineType, IndustrialMachineJeiCategory> categories = new EnumMap<>(MachineType.class);

    @Override
    public ResourceLocation getPluginUid() {
        return PLUGIN_UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var guiHelper = registration.getJeiHelpers().getGuiHelper();
        categories.clear();
        for (MachineType mt : MachineType.values()) {
            IndustrialMachineJeiCategory cat = new IndustrialMachineJeiCategory(guiHelper, mt, new ItemStack(controllerBlock(mt)));
            categories.put(mt, cat);
            registration.addRecipeCategories(cat);
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            var recipeManager = mc.level.getRecipeManager();
            for (MachineType mt : MachineType.values()) {
                IndustrialMachineJeiCategory cat = categories.get(mt);
                if (cat == null) {
                    continue;
                }
                List<IndustrialMachineRecipe> recipes = recipeManager
                        .getAllRecipesFor(ModRecipes.typeFor(mt))
                        .stream()
                        .map(RecipeHolder::value)
                        .toList();
                registration.addRecipes(cat.getRecipeType(), recipes);
            }
        }

        // Plain-language JEI Info pages so players understand core components at a glance
        addInfo(registration, new ItemStack(ModItems.STACK_VAULT.get()), "jei.sustained_industry.info.stack_vault");
        addInfo(registration, new ItemStack(ModItems.HEAP_VAULT.get()), "jei.sustained_industry.info.heap_vault");
        addInfo(registration, new ItemStack(ModItems.BULK_CHUTE.get()), "jei.sustained_industry.info.bulk_chute");
        addInfo(registration, new ItemStack(ModItems.BULK_PALLET.get()), "jei.sustained_industry.info.bulk_pallet");
        addInfo(registration, new ItemStack(ModItems.PALLET_PACKER.get()), "jei.sustained_industry.info.pallet_packer");
        addInfo(registration, new ItemStack(ModItems.UNIVERSAL_BUS_HATCH.get()), "jei.sustained_industry.info.universal_bus_hatch");
        addInfo(registration, new ItemStack(ModItems.INDUSTRIAL_WRENCH.get()), "jei.sustained_industry.info.industrial_wrench");
        addInfo(registration, new ItemStack(ModItems.DEEP_CRUST_DRILL.get()), "jei.sustained_industry.info.deep_crust_drill");
        addInfo(registration, new ItemStack(ModItems.ACID_LEACHING_COLUMN.get()), "jei.sustained_industry.info.acid_leaching_column");
    }

    private static void addInfo(IRecipeRegistration registration, ItemStack stack, String translationKey) {
        registration.addIngredientInfo(stack, VanillaTypes.ITEM_STACK, Component.translatable(translationKey));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (MachineType mt : MachineType.values()) {
            IndustrialMachineJeiCategory cat = categories.get(mt);
            if (cat != null) {
                registration.addRecipeCatalyst(new ItemStack(controllerBlock(mt)), cat.getRecipeType());
            }
        }
    }

    private static Block controllerBlock(MachineType type) {
        return switch (type) {
            case DEEP_CRUST_DRILL -> ModBlocks.DEEP_CRUST_DRILL.get();
            case FROTH_FLOTATION_CELL -> ModBlocks.FROTH_FLOTATION_CELL.get();
            case ACID_LEACHING_COLUMN -> ModBlocks.ACID_LEACHING_COLUMN.get();
            case HPHT_PRESS -> ModBlocks.HPHT_PRESS.get();
            case HYDROTHERMAL_AUTOCLAVE -> ModBlocks.HYDROTHERMAL_AUTOCLAVE.get();
        };
    }
}
