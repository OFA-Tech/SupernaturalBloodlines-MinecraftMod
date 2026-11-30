package net.ofatech.supernaturalbloodlines.core;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The stand-in codec under a type dispatch, the way Enchanted saves a curse: what the real codec wrote comes back unchanged. */
class RawFieldsTest {
    record Seal(long seed, Optional<String> sealed) {
        static final MapCodec<Seal> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.LONG.fieldOf("seed").forGetter(Seal::seed),
                Codec.STRING.optionalFieldOf("sealed").forGetter(Seal::sealed)).apply(i, Seal::new));
    }

    private static final Codec<Seal> REAL = Codec.STRING.dispatch("type", s -> "x:skill_seal", t -> Seal.CODEC);
    private static final Codec<CompoundTag> DORMANT = Codec.STRING.dispatch("type", s -> "x:skill_seal", t -> RawFields.allBut("type"));

    @Test
    void keepsTheSavedFieldsAndGivesThemBack() {
        Seal seal = new Seal(-42L, Optional.of("tensura:sage"));
        Tag saved = REAL.encodeStart(NbtOps.INSTANCE, seal).getOrThrow();

        CompoundTag held = DORMANT.parse(NbtOps.INSTANCE, saved).getOrThrow();
        assertFalse(held.contains("type"), "the type key is the dispatch's, not a field");
        assertEquals(-42L, held.getLong("seed"));
        assertEquals("tensura:sage", held.getString("sealed"));

        Tag again = DORMANT.encodeStart(NbtOps.INSTANCE, held).getOrThrow();
        assertEquals(saved, again, "saving the dormant form changed it");
        assertEquals(seal, REAL.parse(NbtOps.INSTANCE, again).getOrThrow(), "the real codec does not read it back");
    }

    @Test
    void aCurseWithNoFieldsStaysEmpty() {
        Codec<CompoundTag> unit = Codec.STRING.dispatch("type", s -> "x:drain", t -> RawFields.allBut("type"));
        Tag saved = Codec.STRING.dispatch("type", s -> "x:drain", t -> MapCodec.unit("drain")).encodeStart(NbtOps.INSTANCE, "drain").getOrThrow();
        CompoundTag held = unit.parse(NbtOps.INSTANCE, saved).getOrThrow();
        assertTrue(held.isEmpty());
        assertEquals(saved, unit.encodeStart(NbtOps.INSTANCE, held).getOrThrow());
    }

    @Test
    void readsOtherOps() {
        JsonObject json = new JsonObject();
        json.addProperty("type", "x:skill_seal");
        json.addProperty("seed", 7L);
        json.addProperty("sealed", "a:b");
        CompoundTag held = DORMANT.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(new Seal(7L, Optional.of("a:b")), REAL.parse(NbtOps.INSTANCE, DORMANT.encodeStart(NbtOps.INSTANCE, held).getOrThrow()).getOrThrow());
    }
}
