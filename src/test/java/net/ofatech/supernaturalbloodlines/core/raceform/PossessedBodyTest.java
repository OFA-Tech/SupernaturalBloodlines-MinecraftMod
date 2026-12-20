package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.NbtOps;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class PossessedBodyTest {
    private static CompoundTag zombieSave() {
        CompoundTag t = new CompoundTag();
        t.putBoolean("IsBaby", true);
        t.putInt("Size", 3);
        t.putInt("Variant", 2);
        t.put("ArmorItems", new ListTag());
        t.put("HandItems", new ListTag());
        t.putUUID("UUID", java.util.UUID.randomUUID());
        t.put("Pos", new ListTag());
        t.put("Motion", new ListTag());
        t.put("Rotation", new ListTag());
        t.putFloat("Health", 0f);
        t.putShort("DeathTime", (short) 5);
        t.putShort("HurtTime", (short) 10);
        t.put("Passengers", new ListTag());
        t.put("Leash", new CompoundTag());
        t.put("Brain", new CompoundTag());
        t.putShort("Fire", (short) 20);
        return t;
    }

    @Test
    void theSavedDataKeepsWhatTheMobLooksLike() {
        CompoundTag clean = PossessedBody.clean(zombieSave());
        assertTrue(clean.getBoolean("IsBaby"), "a baby stays a baby");
        assertEquals(3, clean.getInt("Size"), "a slime keeps its size");
        assertEquals(2, clean.getInt("Variant"), "the variant stays");
        assertTrue(clean.contains("ArmorItems") && clean.contains("HandItems"), "the equipment stays");
    }

    @Test
    void theSavedDataDropsWhereAndHowTheMobDied() {
        CompoundTag clean = PossessedBody.clean(zombieSave());
        for (String gone : new String[] {"UUID", "Pos", "Motion", "Rotation", "Health", "DeathTime", "HurtTime", "Passengers", "Leash", "Brain", "Fire"}) {
            assertFalse(clean.contains(gone), gone + " was kept: a copy with it lies dead, burns or shares the mob's uuid");
        }
    }

    @Test
    void cleaningLeavesTheMobsOwnTagAlone() {
        CompoundTag save = zombieSave();
        PossessedBody.clean(save);
        assertTrue(save.contains("UUID"), "clean changed the tag it was given");
    }

    @Test
    void anotherModsBigStorageIsDroppedAndTheLookKept() {
        CompoundTag save = zombieSave();
        CompoundTag storage = new CompoundTag();
        storage.putString("ep", "x".repeat(PossessedBody.MAX_ENTRY_BYTES));
        save.put("tensura:storage", storage);
        CompoundTag clean = PossessedBody.clean(save);
        assertFalse(clean.contains("tensura:storage"));
        assertTrue(clean.getBoolean("IsBaby"), "the look went with it");
    }

    @Test
    void tooMuchDataKeepsTheTypeAndDropsTheData() {
        CompoundTag big = new CompoundTag();
        ListTag items = new ListTag();
        items.add(net.minecraft.nbt.StringTag.valueOf("x".repeat(PossessedBody.MAX_DATA_BYTES + 1)));
        big.put("HandItems", items);
        assertTrue(PossessedBody.clean(big).isEmpty(), "a huge tag would be sent to every tracker each change");
    }

    @Test
    void noneIsNotActiveAndABodyIs() {
        assertFalse(PossessedBody.NONE.active());
        PossessedBody zombie = new PossessedBody(Optional.of(ResourceLocation.parse("minecraft:zombie")), new CompoundTag(), Optional.of(new Dims(0.6f, 1.95f, 1.74f)));
        assertTrue(zombie.active());
    }

    @Test
    void theCodecRoundTrips() {
        CompoundTag data = PossessedBody.clean(zombieSave());
        PossessedBody body = new PossessedBody(Optional.of(ResourceLocation.parse("minecraft:zombie")), data, Optional.of(new Dims(0.3f, 0.975f, 0.87f)));
        var nbt = PossessedBody.CODEC.encodeStart(NbtOps.INSTANCE, body).getOrThrow();
        assertEquals(body, PossessedBody.CODEC.parse(NbtOps.INSTANCE, nbt).getOrThrow());
    }
}
