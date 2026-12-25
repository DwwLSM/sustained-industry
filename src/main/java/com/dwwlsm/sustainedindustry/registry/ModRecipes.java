package com.dwwlsm.sustainedindustry.registry;

import com.dwwlsm.sustainedindustry.SustainedIndustry;
import com.dwwlsm.sustainedindustry.multiblock.MachineType;
import com.dwwlsm.sustainedindustry.recipe.IndustrialMachineRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;

/**
 * Purpose:
 *   Registers dedicated {@link RecipeType} and {@link RecipeSerializer} pairs for each of the
 *   five Sustained Industry heavy machines under the {@code sustained_industry} namespace.
 *
 * Invariants:
 *   - Every {@link MachineType} has an exact 1:1 mapping in {@link #TYPES} and {@link #SERIALIZERS}.
 *   - Strictly additive: never overrides vanilla, Create, or Mekanism recipe types.
 *
 * Boundaries:
 *   - Lookup helpers {@link #typeFor(MachineType)} and {@link #serializerFor(MachineType)} are
 *     valid after registry loading.
 *
 * Side Effects:
 *   - Populates NeoForge's {@code RECIPE_TYPE} and {@code RECIPE_SERIALIZER} registries.
 */
public final class ModRecipes {

    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, SustainedIndustry.MOD_ID);

    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, SustainedIndustry.MOD_ID);

    private static final Map<MachineType, DeferredHolder<RecipeType<?>, RecipeType<IndustrialMachineRecipe>>> TYPES =
            new EnumMap<>(MachineType.class);

    private static final Map<MachineType, DeferredHolder<RecipeSerializer<?>, IndustrialMachineRecipe.Serializer>> SERIALIZERS =
            new EnumMap<>(MachineType.class);

    static {
        for (MachineType mt : MachineType.values()) {
            TYPES.put(mt, RECIPE_TYPES.register(mt.id(), () -> RecipeType.simple(mt.resourceLocation())));
            SERIALIZERS.put(mt, RECIPE_SERIALIZERS.register(mt.id(), () -> new IndustrialMachineRecipe.Serializer(mt)));
        }
    }

    public static RecipeType<IndustrialMachineRecipe> typeFor(MachineType type) {
        return TYPES.get(type).get();
    }

    public static RecipeSerializer<IndustrialMachineRecipe> serializerFor(MachineType type) {
        return SERIALIZERS.get(type).get();
    }

    private ModRecipes() {
    }
}
