package com.dwwlsm.sustainedindustry.registry;

import com.dwwlsm.sustainedindustry.SustainedIndustry;
import com.dwwlsm.sustainedindustry.api.PalletData;
import com.dwwlsm.sustainedindustry.api.VaultContentsData;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Purpose:
 *   Registers Minecraft 1.21.1 {@link DataComponentType}s used by Sustained Industry,
 *   including the immutable {@link PalletData} component carried by {@code bulk_pallet}.
 *
 * Invariants:
 *   - All component types specify both persistent {@code Codec} and network {@code StreamCodec}.
 *
 * Boundaries:
 *   - Attached to the mod event bus during mod construction.
 *
 * Side Effects:
 *   - Populates NeoForge's {@code DATA_COMPONENT_TYPE} registry under {@code sustained_industry}.
 */
public final class ModDataComponents {

    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, SustainedIndustry.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<PalletData>> PALLET_DATA =
            DATA_COMPONENTS.registerComponentType("pallet_data", builder -> builder
                    .persistent(PalletData.CODEC)
                    .networkSynchronized(PalletData.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<VaultContentsData>> VAULT_CONTENTS =
            DATA_COMPONENTS.registerComponentType("vault_contents", builder -> builder
                    .persistent(VaultContentsData.CODEC)
                    .networkSynchronized(VaultContentsData.STREAM_CODEC));

    private ModDataComponents() {
    }
}
