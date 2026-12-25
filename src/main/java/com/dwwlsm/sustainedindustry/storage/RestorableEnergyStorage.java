package com.dwwlsm.sustainedindustry.storage;

import net.neoforged.neoforge.energy.EnergyStorage;

/**
 * Purpose:
 *   NeoForge {@link EnergyStorage} subclass supporting direct lossless NBT restoration via
 *   {@link #setEnergyStored(int)} without being clamped by {@code maxReceive} during chunk reload.
 *
 * Invariants:
 *   - {@code 0 <= energy <= capacity} at all times, including after {@link #setEnergyStored(int)}.
 *
 * Boundaries:
 *   - Identical external {@code IEnergyStorage} behavior to {@link EnergyStorage} during normal ticks.
 *
 * Side Effects:
 *   - {@link #setEnergyStored(int)} mutates the internal {@code energy} field directly.
 */
public final class RestorableEnergyStorage extends EnergyStorage {

    public RestorableEnergyStorage(int capacity, int maxReceive, int maxExtract) {
        super(capacity, maxReceive, maxExtract);
    }

    /**
     * Directly restores stored energy during NBT deserialization, bypassing {@code maxReceive} clamping.
     */
    public void setEnergyStored(int amount) {
        this.energy = Math.max(0, Math.min(this.capacity, amount));
    }
}
