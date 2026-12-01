package net.ofatech.supernaturalbloodlines.parts.artifacts.accessories;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

/** An Accessories build that lacks a handle degrades (fallback or nothing found) instead of failing the class's static init. */
class AccessoriesSlotsApiTest {
    static final ItemStack RING = new ItemStack(Items.GOLD_INGOT);

    /** A capability without getEquipped: getFirstEquipped returns one nullable entry, as Accessories' own does. */
    public static final class FirstOnlyCapability {
        public static FirstOnlyCapability get(LivingEntity e) {
            return new FirstOnlyCapability();
        }

        public Entry getFirstEquipped(Predicate<ItemStack> p) {
            return p.test(RING) ? new Entry() : null;
        }
    }

    /** A capability with neither lookup. */
    public static final class NoLookupCapability {
        public static NoLookupCapability get(LivingEntity e) {
            return new NoLookupCapability();
        }
    }

    /** An entry with only its own stack. */
    public static final class Entry {
        public ItemStack stack() {
            return RING;
        }
    }

    @Test
    void noAccessoriesClassesMeansNothingFoundAndNoThrow() {
        AccessoriesSlots.Api api = AccessoriesSlots.resolve("com.example.NoCapability", "com.example.NoEntry", "com.example.NoReference");
        assertFalse(api.usable());
        assertEquals(3, api.missing().size(), "each missing class is named: " + api.missing());
        assertTrue(AccessoriesSlots.first(api, null, s -> true).isEmpty());
    }

    @Test
    void aMissingLookupHandleMeansNothingFoundAndNoThrow() {
        AccessoriesSlots.Api api = AccessoriesSlots.resolve(NoLookupCapability.class.getName(), Entry.class.getName(), "com.example.NoReference");
        assertFalse(api.usable());
        assertTrue(api.missing().stream().anyMatch(m -> m.endsWith("#getFirstEquipped")), "missing: " + api.missing());
        assertTrue(AccessoriesSlots.first(api, null, s -> true).isEmpty());
    }

    @Test
    void aBuildWithoutGetEquippedFallsBackToGetFirstEquipped() {
        AccessoriesSlots.Api api = AccessoriesSlots.resolve(FirstOnlyCapability.class.getName(), Entry.class.getName(), "com.example.NoReference");
        assertFalse(api.listing());
        assertTrue(api.usable(), "missing: " + api.missing());
        assertSame(RING, AccessoriesSlots.first(api, null, s -> s.is(Items.GOLD_INGOT)).orElseThrow());
        assertTrue(AccessoriesSlots.first(api, null, s -> s.is(Items.STICK)).isEmpty());
        // no live slot handle here: the entry's own stack is read, so the warning says charges may not be kept
        assertFalse(api.live());
        assertTrue(api.warning().contains("charges may not be kept"), api.warning());
    }

    @Test
    void theWarningSaysNothingIsSeenWhenTheLookupIsGone() {
        AccessoriesSlots.Api api = AccessoriesSlots.resolve("com.example.NoCapability", "com.example.NoEntry", "com.example.NoReference");
        assertTrue(api.warning().endsWith("artifacts in Accessories slots are not seen"), api.warning());
    }

    @Test
    void staticInitDoesNotThrowWhateverAccessoriesIsOnTheClasspath() {
        // static init must not throw, with or without the real Accessories on this classpath
        assertFalse(AccessoriesSlots.isEquipped(null, Items.GOLD_INGOT));
    }
}
