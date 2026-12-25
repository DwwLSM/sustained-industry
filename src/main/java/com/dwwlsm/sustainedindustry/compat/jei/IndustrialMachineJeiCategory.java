package com.dwwlsm.sustainedindustry.compat.jei;

import com.dwwlsm.sustainedindustry.multiblock.MachineType;
import com.dwwlsm.sustainedindustry.recipe.ChanceOutput;
import com.dwwlsm.sustainedindustry.recipe.IndustrialMachineRecipe;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.Arrays;
import java.util.List;

/**
 * Purpose:
 *   Clean, readable JEI recipe category displaying inputs (items & fluids), energy cost (FE/t),
 *   processing duration, and probabilistic/fluid outputs for each of the five heavy machines.
 *
 * Invariants:
 *   - Displays tag-resolved outputs dynamically so players see Create/Mekanism raw ores when
 *     those mods are installed, or vanilla fallbacks otherwise.
 *
 * Boundaries:
 *   - Loaded solely when JEI is present on the client.
 *
 * Side Effects:
 *   - Renders recipe widgets inside JEI's lookup screen.
 */
public final class IndustrialMachineJeiCategory implements IRecipeCategory<IndustrialMachineRecipe> {

    public static final int WIDTH = 166;
    public static final int HEIGHT = 88;

    private final RecipeType<IndustrialMachineRecipe> jeiRecipeType;
    private final Component title;
    private final IDrawable icon;

    public IndustrialMachineJeiCategory(IGuiHelper guiHelper, MachineType machineType, ItemStack catalystStack) {
        this.jeiRecipeType = RecipeType.create(machineType.resourceLocation().getNamespace(), machineType.id(), IndustrialMachineRecipe.class);
        this.title = Component.translatable(machineType.jeiTitleKey());
        this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, catalystStack);
    }

    @Override
    public RecipeType<IndustrialMachineRecipe> getRecipeType() {
        return jeiRecipeType;
    }

    @Override
    public Component getTitle() {
        return title;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, IndustrialMachineRecipe recipe, IFocusGroup focuses) {
        int inputX = 6;
        int inputY = 8;
        int idx = 0;

        for (IndustrialMachineRecipe.CountedIngredient ci : recipe.itemInputs()) {
            List<ItemStack> stacks = Arrays.stream(ci.ingredient().getItems())
                    .map(s -> s.copyWithCount(Math.min(64, ci.count())))
                    .toList();
            builder.addSlot(RecipeIngredientRole.INPUT, inputX + (idx % 2) * 20, inputY + (idx / 2) * 20)
                    .addItemStacks(stacks);
            idx++;
        }

        for (IndustrialMachineRecipe.FluidInput fi : recipe.fluidInputs()) {
            FluidStack fluid = fi.resolveDisplayFluid();
            if (!fluid.isEmpty()) {
                builder.addSlot(RecipeIngredientRole.INPUT, inputX + (idx % 2) * 20, inputY + (idx / 2) * 20)
                        .addFluidStack(fluid.getFluid(), fluid.getAmount());
                idx++;
            }
        }

        int outX = 82;
        int outY = 8;
        int outIdx = 0;

        for (ChanceOutput co : recipe.itemOutputs()) {
            ItemStack outStack = co.resolveDisplayStack();
            var slot = builder.addSlot(RecipeIngredientRole.OUTPUT, outX + (outIdx % 4) * 20, outY + (outIdx / 4) * 20)
                    .addItemStack(outStack);
            if (co.chance() < 1.0D || co.netherOnly()) {
                slot.addRichTooltipCallback((view, tooltip) -> {
                    int pct = Math.max(1, (int) Math.round(co.chance() * 100.0D));
                    if (co.netherOnly()) {
                        tooltip.add(Component.translatable("jei.sustained_industry.nether_bonus",
                                String.format("%.1f", co.chance() * 100.0D)));
                    } else {
                        tooltip.add(Component.literal(pct + "%"));
                    }
                });
            }
            outIdx++;
        }

        for (IndustrialMachineRecipe.FluidOutput fo : recipe.fluidOutputs()) {
            FluidStack fluid = fo.toFluidStack();
            if (!fluid.isEmpty()) {
                builder.addSlot(RecipeIngredientRole.OUTPUT, outX + (outIdx % 4) * 20, outY + (outIdx / 4) * 20)
                        .addFluidStack(fluid.getFluid(), fluid.getAmount());
                outIdx++;
            }
        }
    }

    @Override
    public void draw(IndustrialMachineRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        // Subtle industrial divider bar and arrow
        guiGraphics.fill(2, 2, WIDTH - 2, HEIGHT - 2, 0x222C3036);
        guiGraphics.fill(52, 26, 74, 29, 0xFFB8934A);
        guiGraphics.fill(70, 23, 73, 32, 0xFFD9B66B);

        Font font = Minecraft.getInstance().font;
        String seconds = String.format("%.1f", recipe.durationTicks() / 20.0D);
        Component feText = Component.translatable("jei.sustained_industry.energy_per_tick", recipe.energyPerTick());
        Component durText = Component.translatable("jei.sustained_industry.duration_ticks", recipe.durationTicks(), seconds);
        guiGraphics.drawString(font, feText, 6, HEIGHT - 22, 0xFFD9B66B, false);
        guiGraphics.drawString(font, durText, 6, HEIGHT - 11, 0xFF9AC8C0, false);
    }
}
