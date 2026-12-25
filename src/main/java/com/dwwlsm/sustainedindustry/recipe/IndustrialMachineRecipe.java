package com.dwwlsm.sustainedindustry.recipe;

import com.dwwlsm.sustainedindustry.multiblock.MachineType;
import com.dwwlsm.sustainedindustry.registry.ModRecipes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;
import java.util.Optional;

/**
 * Purpose:
 *   Unified data-driven recipe definition for all five Sustained Industry heavy machines
 *   (Deep Crust Drill, Froth Flotation Cell, Acid Leaching Column, HPHT Press, and
 *   Hydrothermal Autoclave). Supports counted item ingredients, tagged/fallback fluid inputs,
 *   probabilistic tag-resolved item outputs, fluid outputs, cycle duration, and FE/t power cost.
 *
 * Invariants:
 *   - Each {@link MachineType} has its own dedicated {@link RecipeType} and {@link RecipeSerializer},
 *     ensuring strict additive isolation and clean JEI category separation.
 *   - {@code durationTicks >= 1} and {@code energyPerTick >= 0}.
 *
 * Boundaries:
 *   - Immutable recipe value object; matching/consumption against machine buffers is performed
 *     by {@code HeavyMachineBlockEntity}.
 *
 * Side Effects:
 *   - None.
 */
public final class IndustrialMachineRecipe implements Recipe<RecipeInput> {

    public record CountedIngredient(Ingredient ingredient, int count) {
        public static final Codec<CountedIngredient> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(CountedIngredient::ingredient),
                Codec.intRange(1, 512).optionalFieldOf("count", 1).forGetter(CountedIngredient::count)
        ).apply(instance, CountedIngredient::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, CountedIngredient> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, CountedIngredient::ingredient,
                ByteBufCodecs.VAR_INT, CountedIngredient::count,
                CountedIngredient::new
        );
    }

    public record FluidInput(
            Optional<ResourceLocation> fluidId,
            Optional<ResourceLocation> tagId,
            Optional<ResourceLocation> fallbackFluidId,
            int amount
    ) {
        public static final Codec<FluidInput> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.optionalFieldOf("fluid").forGetter(FluidInput::fluidId),
                ResourceLocation.CODEC.optionalFieldOf("tag").forGetter(FluidInput::tagId),
                ResourceLocation.CODEC.optionalFieldOf("fallback_fluid").forGetter(FluidInput::fallbackFluidId),
                Codec.intRange(1, 64_000).fieldOf("amount").forGetter(FluidInput::amount)
        ).apply(instance, FluidInput::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, FluidInput> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), FluidInput::fluidId,
                ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), FluidInput::tagId,
                ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), FluidInput::fallbackFluidId,
                ByteBufCodecs.VAR_INT, FluidInput::amount,
                FluidInput::new
        );

        public boolean matches(FluidStack stack) {
            if (stack.isEmpty() || stack.getAmount() < amount) {
                return false;
            }
            Fluid fluid = stack.getFluid();
            if (fluidId.isPresent() && BuiltInRegistries.FLUID.getKey(fluid).equals(fluidId.get())) {
                return true;
            }
            if (tagId.isPresent()) {
                TagKey<Fluid> tagKey = TagKey.create(Registries.FLUID, tagId.get());
                if (fluid.builtInRegistryHolder().is(tagKey)) {
                    return true;
                }
            }
            return fallbackFluidId.isPresent() && BuiltInRegistries.FLUID.getKey(fluid).equals(fallbackFluidId.get());
        }

        public FluidStack resolveDisplayFluid() {
            if (fluidId.isPresent()) {
                Fluid f = BuiltInRegistries.FLUID.get(fluidId.get());
                if (f != Fluids.EMPTY) {
                    return new FluidStack(f, amount);
                }
            }
            if (tagId.isPresent()) {
                TagKey<Fluid> tagKey = TagKey.create(Registries.FLUID, tagId.get());
                var named = BuiltInRegistries.FLUID.getTag(tagKey);
                if (named.isPresent() && named.get().size() > 0) {
                    Fluid f = named.get().get(0).value();
                    if (f != Fluids.EMPTY) {
                        return new FluidStack(f, amount);
                    }
                }
            }
            if (fallbackFluidId.isPresent()) {
                Fluid f = BuiltInRegistries.FLUID.get(fallbackFluidId.get());
                if (f != Fluids.EMPTY) {
                    return new FluidStack(f, amount);
                }
            }
            return new FluidStack(Fluids.WATER, amount);
        }
    }

    public record FluidOutput(ResourceLocation fluidId, int amount) {
        public static final Codec<FluidOutput> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("fluid").forGetter(FluidOutput::fluidId),
                Codec.intRange(1, 64_000).fieldOf("amount").forGetter(FluidOutput::amount)
        ).apply(instance, FluidOutput::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, FluidOutput> STREAM_CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, FluidOutput::fluidId,
                ByteBufCodecs.VAR_INT, FluidOutput::amount,
                FluidOutput::new
        );

        public FluidStack toFluidStack() {
            Fluid f = BuiltInRegistries.FLUID.get(fluidId);
            return f == Fluids.EMPTY ? FluidStack.EMPTY : new FluidStack(f, amount);
        }
    }

    private final MachineType machineType;
    private final List<CountedIngredient> itemInputs;
    private final List<FluidInput> fluidInputs;
    private final List<ChanceOutput> itemOutputs;
    private final List<FluidOutput> fluidOutputs;
    private final int durationTicks;
    private final int energyPerTick;

    public IndustrialMachineRecipe(
            MachineType machineType,
            List<CountedIngredient> itemInputs,
            List<FluidInput> fluidInputs,
            List<ChanceOutput> itemOutputs,
            List<FluidOutput> fluidOutputs,
            int durationTicks,
            int energyPerTick
    ) {
        this.machineType = machineType;
        this.itemInputs = List.copyOf(itemInputs);
        this.fluidInputs = List.copyOf(fluidInputs);
        this.itemOutputs = List.copyOf(itemOutputs);
        this.fluidOutputs = List.copyOf(fluidOutputs);
        this.durationTicks = Math.max(1, durationTicks);
        this.energyPerTick = Math.max(0, energyPerTick);
    }

    public MachineType machineType() {
        return machineType;
    }

    public List<CountedIngredient> itemInputs() {
        return itemInputs;
    }

    public List<FluidInput> fluidInputs() {
        return fluidInputs;
    }

    public List<ChanceOutput> itemOutputs() {
        return itemOutputs;
    }

    public List<FluidOutput> fluidOutputs() {
        return fluidOutputs;
    }

    public int durationTicks() {
        return durationTicks;
    }

    public int energyPerTick() {
        return energyPerTick;
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        return false; // Matched directly by HeavyMachineBlockEntity against multi-buffer inputs
    }

    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
        return getResultItem(registries);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return itemOutputs.isEmpty() ? ItemStack.EMPTY : itemOutputs.get(0).resolveDisplayStack();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.serializerFor(machineType);
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.typeFor(machineType);
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    public static final class Serializer implements RecipeSerializer<IndustrialMachineRecipe> {
        private final MapCodec<IndustrialMachineRecipe> codec;
        private final StreamCodec<RegistryFriendlyByteBuf, IndustrialMachineRecipe> streamCodec;

        public Serializer(MachineType machineType) {
            this.codec = RecordCodecBuilder.mapCodec(instance -> instance.group(
                    CountedIngredient.CODEC.listOf().optionalFieldOf("item_inputs", List.of()).forGetter(IndustrialMachineRecipe::itemInputs),
                    FluidInput.CODEC.listOf().optionalFieldOf("fluid_inputs", List.of()).forGetter(IndustrialMachineRecipe::fluidInputs),
                    ChanceOutput.CODEC.listOf().optionalFieldOf("item_outputs", List.of()).forGetter(IndustrialMachineRecipe::itemOutputs),
                    FluidOutput.CODEC.listOf().optionalFieldOf("fluid_outputs", List.of()).forGetter(IndustrialMachineRecipe::fluidOutputs),
                    Codec.intRange(1, 72_000).fieldOf("duration_ticks").forGetter(IndustrialMachineRecipe::durationTicks),
                    Codec.intRange(0, 1_000_000).fieldOf("energy_per_tick").forGetter(IndustrialMachineRecipe::energyPerTick)
            ).apply(instance, (ii, fi, io, fo, dur, fe) -> new IndustrialMachineRecipe(machineType, ii, fi, io, fo, dur, fe)));

            this.streamCodec = StreamCodec.composite(
                    CountedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()), IndustrialMachineRecipe::itemInputs,
                    FluidInput.STREAM_CODEC.apply(ByteBufCodecs.list()), IndustrialMachineRecipe::fluidInputs,
                    ChanceOutput.STREAM_CODEC.apply(ByteBufCodecs.list()), IndustrialMachineRecipe::itemOutputs,
                    FluidOutput.STREAM_CODEC.apply(ByteBufCodecs.list()), IndustrialMachineRecipe::fluidOutputs,
                    ByteBufCodecs.VAR_INT, IndustrialMachineRecipe::durationTicks,
                    ByteBufCodecs.VAR_INT, IndustrialMachineRecipe::energyPerTick,
                    (ii, fi, io, fo, dur, fe) -> new IndustrialMachineRecipe(machineType, ii, fi, io, fo, dur, fe)
            );
        }

        @Override
        public MapCodec<IndustrialMachineRecipe> codec() {
            return codec;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, IndustrialMachineRecipe> streamCodec() {
            return streamCodec;
        }
    }
}
