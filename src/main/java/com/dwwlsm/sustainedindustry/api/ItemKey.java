package com.dwwlsm.sustainedindustry.api;

import com.dwwlsm.sustainedindustry.registry.ModDataComponents;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.Optional;

/**
 * Purpose:
 *   Immutable, pre-hashed item identity key combining a registry {@link Holder}&lt;{@link Item}&gt;
 *   with a {@link DataComponentPatch}. Eliminates repeated {@link ItemStack} copying and
 *   component hashing across bulk storage structures and O(1) logistics fast paths.
 *
 * Invariants:
 *   - {@code item} and {@code patch} are strictly non-null.
 *   - {@code cachedHashCode} is computed once at construction and matches {@link #equals(Object)}.
 *   - Equality compares underlying {@link Item} identity (ignoring Holder wrapper identity)
 *     and {@link DataComponentPatch#equals(Object)}.
 *   - Container-nesting bombs ({@link DataComponents#CONTAINER} and
 *     {@link DataComponents#BUNDLE_CONTENTS}) are detectable in O(1) via {@link #isContainerBomb()}.
 *
 * Boundaries:
 *   - Represents an item type without a count; never stores stack sizes.
 *   - Does not mutate any {@link ItemStack} passed to factory methods.
 *
 * Side Effects:
 *   - None; purely immutable value object.
 */
public final class ItemKey {

    public static final Codec<ItemKey> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.ITEM.holderByNameCodec().fieldOf("item").forGetter(ItemKey::itemHolder),
            DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(ItemKey::patch)
    ).apply(instance, ItemKey::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ItemKey> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.holderRegistry(Registries.ITEM), ItemKey::itemHolder,
            DataComponentPatch.STREAM_CODEC, ItemKey::patch,
            ItemKey::new
    );

    private final Holder<Item> item;
    private final DataComponentPatch patch;
    private final int cachedHashCode;

    public ItemKey(Holder<Item> item, DataComponentPatch patch) {
        this.item = Objects.requireNonNull(item, "item");
        this.patch = Objects.requireNonNull(patch, "patch");
        this.cachedHashCode = 31 * this.item.value().hashCode() + this.patch.hashCode();
    }

    public static ItemKey of(Item item) {
        return new ItemKey(BuiltInRegistries.ITEM.wrapAsHolder(Objects.requireNonNull(item, "item")), DataComponentPatch.EMPTY);
    }

    public static ItemKey of(Holder<Item> item, DataComponentPatch patch) {
        return new ItemKey(item, patch);
    }

    public static ItemKey of(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        if (stack.isEmpty()) {
            throw new IllegalArgumentException("Cannot create ItemKey from an empty ItemStack");
        }
        return new ItemKey(stack.getItemHolder(), stack.getComponentsPatch());
    }

    /**
     * Checks whether the given ItemStack carries nested inventory data ({@code CONTAINER} or
     * {@code BUNDLE_CONTENTS}) that could cause NBT/component nesting bombs inside bulk vaults.
     */
    public static boolean isContainerBomb(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return true;
        }
        if (hasForbiddenContainerPatch(stack.getComponentsPatch())) {
            return true;
        }
        ItemContainerContents container = stack.get(DataComponents.CONTAINER);
        if (container != null && container.nonEmptyItems().iterator().hasNext()) {
            return true;
        }
        BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
        if (bundle != null && !bundle.isEmpty()) {
            return true;
        }
        if (ModDataComponents.VAULT_CONTENTS.isBound()) {
            VaultContentsData vaultData = stack.get(ModDataComponents.VAULT_CONTENTS.get());
            if (vaultData != null && !vaultData.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks whether this ItemKey's patch carries {@code CONTAINER}, {@code BUNDLE_CONTENTS},
     * or non-empty boxed {@code VAULT_CONTENTS}.
     */
    public boolean isContainerBomb() {
        return hasForbiddenContainerPatch(this.patch);
    }

    private static boolean hasForbiddenContainerPatch(DataComponentPatch patch) {
        Optional<? extends ItemContainerContents> container = patch.get(DataComponents.CONTAINER);
        if (container != null && container.isPresent()) {
            return true;
        }
        Optional<? extends BundleContents> bundle = patch.get(DataComponents.BUNDLE_CONTENTS);
        if (bundle != null && bundle.isPresent()) {
            return true;
        }
        if (ModDataComponents.VAULT_CONTENTS.isBound()) {
            Optional<? extends VaultContentsData> vaultData = patch.get(ModDataComponents.VAULT_CONTENTS.get());
            if (vaultData != null && vaultData.isPresent() && !vaultData.get().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public Holder<Item> itemHolder() {
        return item;
    }

    public Item item() {
        return item.value();
    }

    public DataComponentPatch patch() {
        return patch;
    }

    public int getMaxStackSize() {
        ItemStack probe = new ItemStack(item, 1, patch);
        return Math.max(1, probe.getMaxStackSize());
    }

    public ItemStack toStack(int count) {
        if (count <= 0) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(item, count, patch);
    }

    public boolean matches(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        return stack.getItem() == this.item.value() && stack.getComponentsPatch().equals(this.patch);
    }

    @Nullable
    public CompoundTag save(net.minecraft.core.HolderLookup.Provider registries) {
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        var encoded = CODEC.encodeStart(ops, this).result();
        if (encoded.isPresent() && encoded.get() instanceof CompoundTag tag) {
            return tag;
        }
        return null;
    }

    @Nullable
    public static ItemKey load(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        return CODEC.parse(ops, tag).result().orElse(null);
    }

    @Override
    public int hashCode() {
        return cachedHashCode;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof ItemKey other)) {
            return false;
        }
        return this.cachedHashCode == other.cachedHashCode
                && this.item.value() == other.item.value()
                && this.patch.equals(other.patch);
    }

    @Override
    public String toString() {
        return "ItemKey{" + BuiltInRegistries.ITEM.getKey(item.value()) + (patch.isEmpty() ? "" : ", patched") + "}";
    }
}
