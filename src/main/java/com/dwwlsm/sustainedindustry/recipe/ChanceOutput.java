package com.dwwlsm.sustainedindustry.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

/**
 * Purpose:
 *   Data-driven industrial output descriptor supporting deterministic or probabilistic yields,
 *   soft-dependency common tag resolution, fallback item safety, and optional Nether-only bonuses.
 *
 * Invariants:
 *   - {@code count >= 1} and {@code 0.0 < chance <= 1.0}.
 *   - {@code fallbackItem} is always a valid item ResourceLocation so missing optional mods never error.
 *
 * Boundaries:
 *   - Value record serialized via {@link #CODEC} and {@link #STREAM_CODEC}.
 *
 * Side Effects:
 *   - None.
 */
public record ChanceOutput(
        Optional<ResourceLocation> tag,
        ResourceLocation fallbackItem,
        int count,
        double chance,
        boolean netherOnly
) {
    public static final Codec<ChanceOutput> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.optionalFieldOf("tag").forGetter(ChanceOutput::tag),
            ResourceLocation.CODEC.fieldOf("fallback").forGetter(ChanceOutput::fallbackItem),
            Codec.intRange(1, 512).optionalFieldOf("count", 1).forGetter(ChanceOutput::count),
            Codec.doubleRange(0.0001D, 1.0D).optionalFieldOf("chance", 1.0D).forGetter(ChanceOutput::chance),
            Codec.BOOL.optionalFieldOf("nether_only", false).forGetter(ChanceOutput::netherOnly)
    ).apply(instance, ChanceOutput::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChanceOutput> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), ChanceOutput::tag,
            ResourceLocation.STREAM_CODEC, ChanceOutput::fallbackItem,
            ByteBufCodecs.VAR_INT, ChanceOutput::count,
            ByteBufCodecs.DOUBLE, ChanceOutput::chance,
            ByteBufCodecs.BOOL, ChanceOutput::netherOnly,
            ChanceOutput::new
    );

    public Item resolveItem() {
        return TagOutputResolver.resolve(tag.orElse(null), fallbackItem);
    }

    public ItemStack resolveDisplayStack() {
        return new ItemStack(resolveItem(), count);
    }
}
