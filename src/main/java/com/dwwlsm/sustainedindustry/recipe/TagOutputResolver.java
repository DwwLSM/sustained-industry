package com.dwwlsm.sustainedindustry.recipe;

import com.dwwlsm.sustainedindustry.SustainedIndustry;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * Purpose:
 *   Soft-dependency-safe output item resolver for common Forge/NeoForge tags
 *   ({@code c:raw_materials/*}, {@code c:dusts/*}, {@code c:ingots/*}, etc.).
 *   Guarantees deterministic namespace priority: {@code minecraft -> create -> mekanism ->
 *   sustained_industry -> any other mod -> explicit fallback item}, ensuring recipes never fail
 *   when optional mods are absent while seamlessly producing Create/Mekanism ores when present.
 *
 * Invariants:
 *   - Never returns {@link Items#AIR} if a valid fallback item is provided.
 *   - Purely deterministic for a given loaded registry/tag state.
 *
 * Boundaries:
 *   - Read-only queries against {@link BuiltInRegistries#ITEM}.
 *
 * Side Effects:
 *   - None.
 */
public final class TagOutputResolver {

    private static final List<String> NAMESPACE_PRIORITY = List.of(
            "minecraft",
            "create",
            "mekanism",
            SustainedIndustry.MOD_ID
    );

    private TagOutputResolver() {
    }

    public static Item resolve(@Nullable ResourceLocation tagId, ResourceLocation fallbackItemId) {
        if (tagId != null) {
            TagKey<Item> tagKey = TagKey.create(Registries.ITEM, tagId);
            Optional<net.minecraft.core.HolderSet.Named<Item>> tagEntries = BuiltInRegistries.ITEM.getTag(tagKey);
            if (tagEntries.isPresent()) {
                Item best = null;
                int bestPriority = Integer.MAX_VALUE;
                for (Holder<Item> holder : tagEntries.get()) {
                    Item candidate = holder.value();
                    if (candidate == Items.AIR) {
                        continue;
                    }
                    ResourceLocation key = BuiltInRegistries.ITEM.getKey(candidate);
                    int prio = priorityOf(key.getNamespace());
                    if (prio < bestPriority) {
                        bestPriority = prio;
                        best = candidate;
                        if (prio == 0) {
                            break;
                        }
                    }
                }
                if (best != null) {
                    return best;
                }
            }
        }
        Item fallback = BuiltInRegistries.ITEM.get(fallbackItemId);
        return fallback != Items.AIR ? fallback : Items.COBBLESTONE;
    }

    public static int priorityOf(String namespace) {
        int idx = NAMESPACE_PRIORITY.indexOf(namespace);
        return idx >= 0 ? idx : NAMESPACE_PRIORITY.size();
    }
}
