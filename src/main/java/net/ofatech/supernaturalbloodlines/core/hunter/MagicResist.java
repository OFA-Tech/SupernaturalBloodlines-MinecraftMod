package net.ofatech.supernaturalbloodlines.core.hunter;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;

/**
 * The one question every offensive magic asks (R824): does this creature shrug it off? Eight Lives holders do (the species part registers that). The
 * witch spells call {@link #resists} before a curse or a spell effect and {@link #reduce} on spell damage. Core, so any part may ask without importing
 * another.
 */
public final class MagicResist {
    /** The share of an offensive magic hit that never lands. */
    public static final double REDUCTION = 0.75;

    private static final List<Predicate<LivingEntity>> SOURCES = new CopyOnWriteArrayList<>();

    private MagicResist() {
    }

    /** A feature that makes someone resistant says so here (once, at start-up). */
    public static void register(Predicate<LivingEntity> source) {
        SOURCES.add(source);
    }

    public static boolean resists(LivingEntity e) {
        if (e == null) {
            return false;
        }
        for (Predicate<LivingEntity> source : SOURCES) {
            if (source.test(e)) {
                return true;
            }
        }
        return false;
    }

    /** What is left of {@code amount} when it lands on a resistant creature; any other keeps all of it. */
    public static float reduce(LivingEntity e, float amount) {
        return resists(e) ? cut(amount) : amount;
    }

    public static float cut(float amount) {
        return amount <= 0 ? amount : (float) (amount * (1.0 - REDUCTION));
    }
}
