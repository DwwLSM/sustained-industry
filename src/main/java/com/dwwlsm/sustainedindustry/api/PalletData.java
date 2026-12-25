package com.dwwlsm.sustainedindustry.api;

import com.dwwlsm.sustainedindustry.item.BulkPalletItem;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.Objects;

/**
 * Purpose:
 *   Immutable 1.21.1 DataComponent payload stored on a {@code bulk_pallet} item,
 *   binding a single {@link ItemKey} to a packed bulk count (standard 64 or large 512).
 *
 * Invariants:
 *   - {@code key} is non-null and never represents a nested pallet or container bomb.
 *   - {@code count} is strictly positive ({@code >= 1}) and capped at {@link #MAX_PALLET_COUNT}.
 *
 * Boundaries:
 *   - Value record serialized via {@link #CODEC} and {@link #STREAM_CODEC}.
 *   - Nesting prevention is enforced both on construction and inside {@code PalletPacker}.
 *
 * Side Effects:
 *   - None; immutable record.
 */
public record PalletData(ItemKey key, int count) {

    public static final int STANDARD_COUNT = 64;
    public static final int LARGE_COUNT = 512;
    public static final int MAX_PALLET_COUNT = 512;

    public static final Codec<PalletData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemKey.CODEC.fieldOf("key").forGetter(PalletData::key),
            Codec.intRange(1, MAX_PALLET_COUNT).fieldOf("count").forGetter(PalletData::count)
    ).apply(instance, PalletData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, PalletData> STREAM_CODEC = StreamCodec.composite(
            ItemKey.STREAM_CODEC, PalletData::key,
            ByteBufCodecs.VAR_INT, PalletData::count,
            PalletData::new
    );

    public PalletData {
        Objects.requireNonNull(key, "key");
        if (count < 1 || count > MAX_PALLET_COUNT) {
            throw new IllegalArgumentException("Pallet count must be in [1, " + MAX_PALLET_COUNT + "], got " + count);
        }
        if (key.item() instanceof BulkPalletItem) {
            throw new IllegalArgumentException("Bulk Pallets cannot be nested inside another Bulk Pallet");
        }
        if (key.isContainerBomb()) {
            throw new IllegalArgumentException("Container or non-empty Vault items cannot be packed into a Bulk Pallet");
        }
    }
}
