package com.dwwlsm.sustainedindustry.compat.mekanism;

import com.dwwlsm.sustainedindustry.SustainedIndustry;
import com.dwwlsm.sustainedindustry.blockentity.HeavyMachineBlockEntity;
import com.dwwlsm.sustainedindustry.multiblock.MachineType;
import com.dwwlsm.sustainedindustry.registry.ModBlockEntities;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Purpose:
 *   Zero-hard-dependency compatibility bridge for Mekanism. When Mekanism is installed at runtime,
 *   attaches a dynamic {@code IChemicalHandler} capability to Universal Bus Hatches and Heavy
 *   Machine Controllers so Mekanism Pressurized Tubes can directly pipe Sulfuric Acid chemical
 *   reagent into the Counter-Current Acid Leaching Column's dedicated chemical acid input buffer
 *   (strictly separated from the recycled {@code weak_acid_filtrate} liquid byproduct tank).
 *
 * Invariants:
 *   - Completely inert when {@code mekanism} is not loaded.
 *   - Accepts ONLY {@code mekanism:sulfuric_acid} and ONLY when linked to an
 *     {@link MachineType#ACID_LEACHING_COLUMN}.
 *   - Never conflates incoming Mekanism Sulfuric Acid with byproduct {@code weak_acid_filtrate}.
 *   - Never silently swallows reflection errors: every failure path logs a one-time {@code LOGGER.warn}.
 *
 * Boundaries:
 *   - Isolated under {@code compat/mekanism}; zero compile-time Mekanism dependency.
 *
 * Side Effects:
 *   - Dynamically registers Mekanism's Chemical BlockCapability when Mekanism is present.
 */
public final class MekanismCompat {

    private static final ResourceLocation SULFURIC_ACID_ID = ResourceLocation.fromNamespaceAndPath("mekanism", "sulfuric_acid");
    private static final AtomicBoolean WARNED_REGISTER = new AtomicBoolean(false);
    private static final AtomicBoolean WARNED_CHECK = new AtomicBoolean(false);
    private static final AtomicBoolean WARNED_INSERT = new AtomicBoolean(false);

    private MekanismCompat() {
    }

    public static boolean isMekanismLoaded() {
        return ModList.get().isLoaded("mekanism");
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void registerChemicalCapabilities(RegisterCapabilitiesEvent event) {
        if (!isMekanismLoaded()) {
            return;
        }
        try {
            Class<?> mekCapsClass = Class.forName("mekanism.common.capabilities.Capabilities");
            Object chemicalField = mekCapsClass.getField("CHEMICAL").get(null);
            Method blockMethod = chemicalField.getClass().getMethod("block");
            BlockCapability<Object, Direction> chemCap = (BlockCapability<Object, Direction>) blockMethod.invoke(chemicalField);
            Class<?> chemHandlerIface = Class.forName("mekanism.api.chemical.IChemicalHandler");
            Class<?> chemStackClass = Class.forName("mekanism.api.chemical.ChemicalStack");
            Object emptyStack = chemStackClass.getField("EMPTY").get(null);

            event.registerBlockEntity(chemCap, ModBlockEntities.UNIVERSAL_BUS_HATCH.get(),
                    (bus, side) -> createChemicalProxy(chemHandlerIface, chemStackClass, emptyStack, bus::getLinkedMachine));

            event.registerBlockEntity(chemCap, ModBlockEntities.HEAVY_MACHINE.get(),
                    (machine, side) -> createChemicalProxy(chemHandlerIface, chemStackClass, emptyStack, () -> machine));

            SustainedIndustry.LOGGER.info(
                    "Mekanism detected: registered soft Chemical Sulfuric Acid input bridge for Counter-Current Acid Leaching Columns."
            );
        } catch (Throwable t) {
            if (WARNED_REGISTER.compareAndSet(false, true)) {
                SustainedIndustry.LOGGER.warn(
                        "Mekanism Chemical bridge could not be registered (API layout mismatch): {}",
                        t.toString()
                );
            }
        }
    }

    private static Object createChemicalProxy(
            Class<?> chemHandlerIface,
            Class<?> chemStackClass,
            Object emptyStack,
            java.util.function.Supplier<HeavyMachineBlockEntity> machineSupplier
    ) {
        return Proxy.newProxyInstance(
                chemHandlerIface.getClassLoader(),
                new Class<?>[]{chemHandlerIface},
                (proxy, method, args) -> {
                    String name = method.getName();
                    HeavyMachineBlockEntity machine = machineSupplier.get();
                    boolean isAcidColumn = machine != null && machine.getMachineType() == MachineType.ACID_LEACHING_COLUMN;
                    return switch (name) {
                        case "getChemicalTanks" -> isAcidColumn ? 1 : 0;
                        case "getChemicalInTank" -> emptyStack;
                        case "getChemicalTankCapacity" -> isAcidColumn ? (long) machine.getMekanismSulfuricAcidCapacity() : 0L;
                        case "isValid" -> isAcidColumn && args != null && args.length >= 2 && isSulfuricAcid(args[1]);
                        case "insertChemical" -> handleInsert(args, chemStackClass, emptyStack, machine);
                        case "extractChemical" -> emptyStack;
                        default -> defaultReturn(method.getReturnType(), emptyStack);
                    };
                }
        );
    }

    private static boolean isSulfuricAcid(Object chemStack) {
        if (chemStack == null) {
            return false;
        }
        try {
            Method getTypeRegistryName = chemStack.getClass().getMethod("getTypeRegistryName");
            Object id = getTypeRegistryName.invoke(chemStack);
            return SULFURIC_ACID_ID.equals(id);
        } catch (Throwable t) {
            if (WARNED_CHECK.compareAndSet(false, true)) {
                SustainedIndustry.LOGGER.warn(
                        "Mekanism Chemical type inspection failed (disabling chemical match for mismatched API): {}",
                        t.toString()
                );
            }
            return false;
        }
    }

    private static Object handleInsert(Object[] args, Class<?> chemStackClass, Object emptyStack, HeavyMachineBlockEntity machine) {
        if (args == null || args.length < 2) {
            return emptyStack;
        }
        // Signature variants: (int tank, ChemicalStack stack, Action action) or (ChemicalStack stack, Action action)
        Object stack = args.length == 3 ? args[1] : args[0];
        Object action = args.length == 3 ? args[2] : args[1];
        if (machine == null || machine.getMachineType() != MachineType.ACID_LEACHING_COLUMN || !isSulfuricAcid(stack)) {
            return stack;
        }
        try {
            long amount = (Long) chemStackClass.getMethod("getAmount").invoke(stack);
            if (amount <= 0L) {
                return emptyStack;
            }
            boolean simulate = action != null && action.toString().equalsIgnoreCase("SIMULATE");
            int accepted = machine.injectMekanismSulfuricAcid((int) Math.min(Integer.MAX_VALUE, amount), simulate);
            long remaining = amount - accepted;
            if (remaining <= 0L) {
                return emptyStack;
            }
            return chemStackClass.getMethod("copyWithAmount", long.class).invoke(stack, remaining);
        } catch (Throwable t) {
            if (WARNED_INSERT.compareAndSet(false, true)) {
                SustainedIndustry.LOGGER.warn(
                        "Mekanism Chemical Sulfuric Acid insertion failed (returning stack unmodified): {}",
                        t.toString()
                );
            }
            return stack;
        }
    }

    private static Object defaultReturn(Class<?> retType, Object emptyStack) {
        if (retType == boolean.class) return false;
        if (retType == int.class) return 0;
        if (retType == long.class) return 0L;
        if (retType == void.class) return null;
        return emptyStack;
    }
}
