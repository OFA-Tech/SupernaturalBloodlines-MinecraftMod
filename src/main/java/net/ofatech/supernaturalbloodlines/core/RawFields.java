package net.ofatech.supernaturalbloodlines.core;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import java.util.stream.Stream;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;

/** Keeps every saved field as it was (all but {@code skip}), for saved data whose real codec is not registered now. Pure. */
public final class RawFields {
    private RawFields() {
    }

    public static MapCodec<CompoundTag> allBut(String skip) {
        return new MapCodec<>() {
            @Override
            public <T> Stream<T> keys(DynamicOps<T> ops) {
                return Stream.empty();
            }

            @Override
            public <T> DataResult<CompoundTag> decode(DynamicOps<T> ops, MapLike<T> input) {
                CompoundTag out = new CompoundTag();
                input.entries().forEach(e -> ops.getStringValue(e.getFirst()).result()
                        .filter(k -> !k.equals(skip))
                        .ifPresent(k -> out.put(k, ops.convertTo(NbtOps.INSTANCE, e.getSecond()).copy())));
                return DataResult.success(out);
            }

            @Override
            public <T> RecordBuilder<T> encode(CompoundTag input, DynamicOps<T> ops, RecordBuilder<T> prefix) {
                for (String k : input.getAllKeys()) {
                    prefix.add(k, NbtOps.INSTANCE.convertTo(ops, input.get(k)));
                }
                return prefix;
            }
        };
    }
}
