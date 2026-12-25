package com.dwwlsm.sustainedindustry.api;

import net.minecraft.util.StringRepresentable;

/**
 * Purpose:
 *   Enumerates the three output prioritization modes of the Heap Vault:
 *   {@code OFF} (standard O(1) direct retrieval), {@code MAX_OVERFLOW} (prioritize draining
 *   the most abundant item to prevent byproduct clogging), and {@code MIN_SHORTAGE}
 *   (prioritize supplying the scarcest stored item).
 *
 * Invariants:
 *   - Serialized names are lowercase ASCII identifiers suitable for BlockState properties and NBT.
 *   - {@link #next()} cycles deterministically: OFF -> MAX_OVERFLOW -> MIN_SHORTAGE -> OFF.
 *
 * Boundaries:
 *   - Pure enum; carries no mutable world state.
 *
 * Side Effects:
 *   - None.
 */
public enum HeapOutputMode implements StringRepresentable {
    OFF("off"),
    MAX_OVERFLOW("max"),
    MIN_SHORTAGE("min");

    private final String serializedName;

    HeapOutputMode(String serializedName) {
        this.serializedName = serializedName;
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }

    public HeapOutputMode next() {
        return switch (this) {
            case OFF -> MAX_OVERFLOW;
            case MAX_OVERFLOW -> MIN_SHORTAGE;
            case MIN_SHORTAGE -> OFF;
        };
    }

    public static HeapOutputMode byName(String name) {
        for (HeapOutputMode mode : values()) {
            if (mode.serializedName.equalsIgnoreCase(name) || mode.name().equalsIgnoreCase(name)) {
                return mode;
            }
        }
        return OFF;
    }

    public String translationKey() {
        return "mode.sustained_industry.heap." + serializedName;
    }
}
