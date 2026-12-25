package com.dwwlsm.sustainedindustry.compat.create;

import com.dwwlsm.sustainedindustry.SustainedIndustry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.energy.EnergyStorage;

import java.lang.reflect.Method;

/**
 * Purpose:
 *   Zero-hard-dependency compatibility bridge for Create. When Create is installed at runtime,
 *   detects adjacent Create kinetic shafts/gearboxes ({@code KineticBlockEntity}) and converts
 *   rotational speed (RPM/SU) into equivalent FE for Deep Crust Drills and Pallet Packers.
 *
 * Invariants:
 *   - Completely inert (O(1) boolean short-circuit) when {@code create} is not loaded.
 *   - Reflection handles are resolved lazily once and never throw uncaught exceptions on server ticks.
 *
 * Boundaries:
 *   - Isolated under {@code compat/create}; never imports Create classes at compile time.
 *
 * Side Effects:
 *   - Injects converted FE into the target {@link EnergyStorage} when an adjacent spinning Create
 *     kinetic block is detected.
 */
public final class CreateCompat {

    private static final double FE_PER_RPM = 8.0D;

    private static volatile boolean initialized = false;
    private static volatile boolean available = false;
    private static Class<?> kineticBeClass;
    private static Method getSpeedMethod;

    private CreateCompat() {
    }

    public static boolean isCreateLoaded() {
        return ModList.get().isLoaded("create");
    }

    private static void ensureInit() {
        if (initialized) {
            return;
        }
        initialized = true;
        if (!isCreateLoaded()) {
            available = false;
            return;
        }
        try {
            kineticBeClass = Class.forName("com.simibubi.create.content.kinetics.base.KineticBlockEntity");
            getSpeedMethod = kineticBeClass.getMethod("getSpeed");
            available = true;
            SustainedIndustry.LOGGER.info("Create detected: enabled soft Kinetic SU -> FE stress bridge.");
        } catch (Throwable t) {
            available = false;
            SustainedIndustry.LOGGER.debug("Create kinetic bridge unavailable: {}", t.getMessage());
        }
    }

    /**
     * Harvests rotational kinetic power from adjacent loaded Create KineticBlockEntities
     * and converts it into FE stored inside {@code energy}.
     */
    public static void tryHarvestStressEnergy(Level level, BlockPos controllerPos, EnergyStorage energy) {
        if (!isCreateLoaded() || energy.getEnergyStored() >= energy.getMaxEnergyStored()) {
            return;
        }
        ensureInit();
        if (!available) {
            return;
        }
        for (Direction dir : Direction.values()) {
            BlockPos adj = controllerPos.relative(dir);
            if (!level.isLoaded(adj)) {
                continue;
            }
            BlockEntity be = level.getBlockEntity(adj);
            if (be != null && kineticBeClass.isInstance(be)) {
                try {
                    float speed = Math.abs((Float) getSpeedMethod.invoke(be));
                    if (speed >= 1.0F) {
                        int feGain = (int) Math.min(2048, Math.round(speed * FE_PER_RPM));
                        if (feGain > 0) {
                            energy.receiveEnergy(feGain, false);
                        }
                    }
                } catch (Throwable ignored) {
                    // Fail safely without disrupting tick loop
                }
            }
        }
    }
}
