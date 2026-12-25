package com.dwwlsm.sustainedindustry.compat.mekanism;

import com.dwwlsm.sustainedindustry.SustainedIndustry;
import com.dwwlsm.sustainedindustry.blockentity.HeavyMachineBlockEntity;
import com.dwwlsm.sustainedindustry.registry.ModBlockEntities;
import com.dwwlsm.sustainedindustry.registry.ModFluids;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * Purpose:
 *   Zero-hard-dependency compatibility bridge for Mekanism. When Mekanism is installed at runtime,
 *   attaches a dynamic {@code IChemicalHandler} capability to Universal Bus Hatches and Heavy
 *   Machine Controllers so Mekanism Pressurized Tubes can directly pipe Sulfuric Acid chemical
 *   gas into the Counter-Current Acid Leaching Column.
 *
 * Invariants:
 *   - Completely inert when {@code mekanism} is not loaded.
 *   - Never imports Mekanism API classes at compile time, guaranteeing 100% reliable builds
 *     even when external Maven repositories are offline.
 *
 * Boundaries:
 *   - Isolated under {@code compat/mekanism}; strictly accepts Mekanism Sulfuric Acid chemical
 *     and bridges 1:1 into the machine's acid leaching tank.
 *
 * Side Effects:
 *   - Dynamically registers Mekanism's Chemical BlockCapability when Mekanism is present.
 */
public final class MekanismCompat {

    private static final ResourceLocation SULFURIC_ACID_ID = ResourceLocation.fromNamespaceAndPath("mekanism", "sulfuric_acid");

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

            SustainedIndustry.LOGGER.info("Mekanism detected: registered soft Chemical Sulfuric Acid bridge on Universal Bus & Heavy Machines.");
        } catch (Throwable t) {
            SustainedIndustry.LOGGER.debug("Mekanism Chemical bridge skipped (API layout mismatch): {}", t.getMessage());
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
                    return switch (name) {
                        case "getChemicalTanks" -> 1;
                        case "getChemicalInTank" -> emptyStack;
                        case "getChemicalTankCapacity" -> 16_000L;
                        case "isValid" -> args != null && args.length >= 2 && isSulfuricAcid(args[1]);
                        case "insertChemical" -> handleInsert(args, chemStackClass, emptyStack, machineSupplier.get());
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
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static Object handleInsert(Object[] args, Class<?> chemStackClass, Object emptyStack, HeavyMachineBlockEntity machine) {
        if (machine == null || args == null || args.length < 2) {
            return args != null && args.length > 0 ? args[args.length - 2] : emptyStack;
        }
        // Signature variants: (int tank, ChemicalStack stack, Action action) or (ChemicalStack stack, Action action)
        Object stack = args.length == 3 ? args[1] : args[0];
        Object action = args.length == 3 ? args[2] : args[1];
        if (!isSulfuricAcid(stack)) {
            return stack;
        }
        try {
            long amount = (Long) chemStackClass.getMethod("getAmount").invoke(stack);
            if (amount <= 0L) {
                return emptyStack;
            }
            boolean simulate = action != null && action.toString().equalsIgnoreCase("SIMULATE");
            IFluidHandler.FluidAction fluidAction = simulate
                    ? IFluidHandler.FluidAction.SIMULATE
                    : IFluidHandler.FluidAction.EXECUTE;
            int accepted = machine.injectCompatFluid(
                    new FluidStack(ModFluids.WEAK_ACID_FILTRATE_SOURCE.get(), (int) Math.min(Integer.MAX_VALUE, amount)),
                    fluidAction
            );
            long remaining = amount - accepted;
            if (remaining <= 0L) {
                return emptyStack;
            }
            return chemStackClass.getMethod("copyWithAmount", long.class).invoke(stack, remaining);
        } catch (Throwable ignored) {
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
