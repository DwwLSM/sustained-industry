package com.dwwlsm.sustainedindustry.compat.create;

import com.dwwlsm.sustainedindustry.SustainedIndustry;
import net.neoforged.fml.ModList;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Purpose:
 *   Honest, zero-hard-dependency compatibility helper for Create. In {@code v0.1.0}, Sustained
 *   Industry machines consume Forge Energy (FE) strictly — never harvesting free energy from
 *   adjacent Create shafts without consuming Stress Units (SU). Create integration in {@code v0.1.0}
 *   operates via standard NeoForge common tags ({@code c:raw_materials/zinc}, etc.) and lossless
 *   {@code bulk_pallet} transport on Create belts, mechanical arms, and trains. Genuine SU-consuming
 *   kinetic power integration is planned for a future release using Create's official API.
 *
 * Invariants:
 *   - Never synthesizes free FE or bypasses Create Stress Unit accounting.
 *   - Completely inert when {@code create} is not loaded.
 *
 * Boundaries:
 *   - Isolated under {@code compat/create}; zero compile-time Create dependency.
 *
 * Side Effects:
 *   - Logs a single informational message on first detection when Create is installed.
 */
public final class CreateCompat {

    private static final AtomicBoolean LOGGED = new AtomicBoolean(false);

    private CreateCompat() {
    }

    public static boolean isCreateLoaded() {
        boolean loaded = ModList.get().isLoaded("create");
        if (loaded && LOGGED.compareAndSet(false, true)) {
            SustainedIndustry.LOGGER.info(
                    "Create detected: Zinc tag resolution and Bulk Pallet belt/train logistics active (v0.1.0 uses FE power; genuine SU-consuming kinetic support is planned for a future release)."
            );
        }
        return loaded;
    }
}
