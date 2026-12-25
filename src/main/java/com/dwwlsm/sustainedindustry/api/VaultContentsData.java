package com.dwwlsm.sustainedindustry.api;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.jetbrains.annotations.Nullable;

import java.io.DataOutput;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

/**
 * Purpose:
 *   Immutable Minecraft 1.21.1 DataComponent payload attached to a broken non-empty Stack Vault
 *   or Heap Vault BlockItem so stored items are preserved 100% losslessly when boxed and restored
 *   automatically upon re-placement. Includes an exact serialized-byte-size calculator to prevent
 *   packet-size kick exploits ("Book Ban").
 *
 * Invariants:
 *   - Every {@link VaultEntry} has a non-null, non-container-bomb {@link ItemKey} and {@code count >= 1}.
 *   - Serialized size is strictly checked against {@link #MAX_SERIALIZED_BYTES} before boxing
 *     a vault on break.
 *   - For Stack Vaults, {@code entries} preserves exact bottom-to-top LIFO run order.
 *
 * Boundaries:
 *   - Pure immutable value record; never mutates live BlockEntity storage directly.
 *
 * Side Effects:
 *   - None.
 */
public record VaultContentsData(
        boolean stackVault,
        HeapOutputMode heapMode,
        List<VaultEntry> entries
) {

    /**
     * Conservative packet safety ceiling (32 KiB) — far below Minecraft's network/NBT packet limit
     * so boxed vaults can never trigger client disconnect ("Book Ban").
     */
    public static final int MAX_SERIALIZED_BYTES = 32_768;

    public record VaultEntry(ItemKey key, long count) {
        public static final Codec<VaultEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ItemKey.CODEC.fieldOf("key").forGetter(VaultEntry::key),
                Codec.LONG.validate(v -> v > 0L
                        ? com.mojang.serialization.DataResult.success(v)
                        : com.mojang.serialization.DataResult.error(() -> "VaultEntry count must be > 0, got " + v))
                        .fieldOf("count").forGetter(VaultEntry::count)
        ).apply(instance, VaultEntry::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, VaultEntry> STREAM_CODEC = StreamCodec.composite(
                ItemKey.STREAM_CODEC, VaultEntry::key,
                ByteBufCodecs.VAR_LONG, VaultEntry::count,
                VaultEntry::new
        );

        public VaultEntry {
            Objects.requireNonNull(key, "key");
            if (count <= 0L) {
                throw new IllegalArgumentException("VaultEntry count must be > 0, got " + count);
            }
            if (key.isContainerBomb()) {
                throw new IllegalArgumentException("Container or boxed Vault items cannot be stored in VaultContentsData");
            }
        }
    }

    private static final Codec<HeapOutputMode> MODE_CODEC = Codec.STRING.xmap(
            HeapOutputMode::byName,
            HeapOutputMode::getSerializedName
    );

    private static final StreamCodec<RegistryFriendlyByteBuf, HeapOutputMode> MODE_STREAM_CODEC =
            ByteBufCodecs.STRING_UTF8.map(HeapOutputMode::byName, HeapOutputMode::getSerializedName).cast();

    public static final Codec<VaultContentsData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.fieldOf("stack_vault").forGetter(VaultContentsData::stackVault),
            MODE_CODEC.optionalFieldOf("heap_mode", HeapOutputMode.OFF).forGetter(VaultContentsData::heapMode),
            VaultEntry.CODEC.listOf().fieldOf("entries").forGetter(VaultContentsData::entries)
    ).apply(instance, VaultContentsData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, VaultContentsData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, VaultContentsData::stackVault,
            MODE_STREAM_CODEC, VaultContentsData::heapMode,
            VaultEntry.STREAM_CODEC.apply(ByteBufCodecs.list()), VaultContentsData::entries,
            VaultContentsData::new
    );

    public VaultContentsData {
        heapMode = heapMode == null ? HeapOutputMode.OFF : heapMode;
        entries = entries == null ? List.of() : List.copyOf(entries);
    }

    public boolean isEmpty() {
        return entries.isEmpty() || totalCount() <= 0L;
    }

    public long totalCount() {
        long sum = 0L;
        for (VaultEntry e : entries) {
            sum += e.count();
        }
        return sum;
    }

    public int entryCount() {
        return entries.size();
    }

    /**
     * Measures exact serialized NBT byte length of this component payload using the active
     * registry lookup provider (or vanilla {@link NbtOps#INSTANCE} if registries are null in tests).
     */
    public int measureSerializedBytes(@Nullable HolderLookup.Provider registries) {
        if (entries.isEmpty()) {
            return 0;
        }
        var ops = registries != null
                ? registries.createSerializationContext(NbtOps.INSTANCE)
                : NbtOps.INSTANCE;
        var encoded = CODEC.encodeStart(ops, this).result();
        if (encoded.isEmpty()) {
            // If serialization fails, conservatively report oversized to block unsafe boxing
            return MAX_SERIALIZED_BYTES + 1;
        }
        return measureNbtTagBytes(encoded.get());
    }

    public boolean exceedsPacketLimit(@Nullable HolderLookup.Provider registries) {
        return measureSerializedBytes(registries) > MAX_SERIALIZED_BYTES;
    }

    private static int measureNbtTagBytes(Tag tag) {
        CountingDataOutput counter = new CountingDataOutput();
        try {
            NbtIo.writeUnnamedTag(tag, counter);
            return counter.bytesWritten;
        } catch (IOException e) {
            return MAX_SERIALIZED_BYTES + 1;
        }
    }

    private static final class CountingDataOutput implements DataOutput {
        int bytesWritten = 0;

        @Override
        public void write(int b) {
            bytesWritten += 1;
        }

        @Override
        public void write(byte[] b) {
            bytesWritten += b.length;
        }

        @Override
        public void write(byte[] b, int off, int len) {
            bytesWritten += len;
        }

        @Override
        public void writeBoolean(boolean v) {
            bytesWritten += 1;
        }

        @Override
        public void writeByte(int v) {
            bytesWritten += 1;
        }

        @Override
        public void writeShort(int v) {
            bytesWritten += 2;
        }

        @Override
        public void writeChar(int v) {
            bytesWritten += 2;
        }

        @Override
        public void writeInt(int v) {
            bytesWritten += 4;
        }

        @Override
        public void writeLong(long v) {
            bytesWritten += 8;
        }

        @Override
        public void writeFloat(float v) {
            bytesWritten += 4;
        }

        @Override
        public void writeDouble(double v) {
            bytesWritten += 8;
        }

        @Override
        public void writeBytes(String s) {
            bytesWritten += s.length();
        }

        @Override
        public void writeChars(String s) {
            bytesWritten += s.length() * 2;
        }

        @Override
        public void writeUTF(String s) {
            bytesWritten += 2 + s.getBytes(StandardCharsets.UTF_8).length;
        }
    }
}
