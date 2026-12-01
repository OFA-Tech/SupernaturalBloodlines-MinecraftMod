package net.ofatech.supernaturalbloodlines.parts.artifacts.accessories;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

/** An Accessories build that lacks a handle degrades (fallback or nothing found) instead of failing the class's static init. */
class AccessoriesSlotsApiTest {
    static final ItemStack RING = new ItemStack(Items.GOLD_INGOT);

    /** An older capability: no getEquipped, getFirstEquipped returns an Optional. */
    public static final class OldCapability {
        public static OldCapability get(LivingEntity e) {
            return new OldCapability();
        }

        public Optional<OldEntry> getFirstEquipped(Predicate<ItemStack> p) {
            return p.test(RING) ? Optional.of(new OldEntry()) : Optional.empty();
        }
    }

    /** An entry with only its own stack. */
    public static final class OldEntry {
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
    void aBuildWithoutGetEquippedFallsBackToGetFirstEquipped() {
        AccessoriesSlots.Api api = AccessoriesSlots.resolve(OldCapability.class.getName(), OldEntry.class.getName(), "com.example.NoReference");
        assertNull(api.getEquipped());
        assertTrue(api.usable(), "missing: " + api.missing());
        assertSame(RING, AccessoriesSlots.first(api, null, s -> s.is(Items.GOLD_INGOT)).orElseThrow());
        assertTrue(AccessoriesSlots.first(api, null, s -> s.is(Items.STICK)).isEmpty());
    }

    @Test
    void theClassLoadsWhateverAccessoriesIsOnTheClasspath() {
        // static init must not throw, with or without the real Accessories on this classpath
        assertFalse(AccessoriesSlots.isEquipped(null, Items.GOLD_INGOT));
    }
}
