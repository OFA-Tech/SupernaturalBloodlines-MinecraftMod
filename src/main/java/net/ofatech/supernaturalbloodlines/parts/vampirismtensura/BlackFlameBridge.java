package net.ofatech.supernaturalbloodlines.parts.vampirismtensura;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.vampire.IVampire;
import java.lang.reflect.Method;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Owner 2026-12-19: Tensura's black flame (the black fire block's hit and every Black Burn tick) hurts a Vampirism vampire with Vampirism's own fire weakness,
 * through its {@code calculateFireDamage} (the level scaling of {@code fireVulnerabilityMod} and its Fire Protection effect). Vampirism already does this for the
 * vanilla burn the block adds (on_fire), so only black_flame is touched here and nothing is counted twice. A fire-immune vampire is left alone.
 */
public final class BlackFlameBridge {
    static final ResourceKey<DamageType> BLACK_FLAME = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.parse("tensura:black_flame"));

    private BlackFlameBridge() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener(BlackFlameBridge::onIncomingDamage);
    }

    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        event.setAmount(amount(event.getEntity(), event.getSource(), event.getAmount()));
    }

    /** What {@code amount} of {@code source} does to {@code target} after Vampirism's fire weakness. */
    public static float amount(LivingEntity target, DamageSource source, float amount) {
        if (target.level().isClientSide || !source.is(BLACK_FLAME) || target.fireImmune()) {
            return amount;
        }
        if (target instanceof Player p) {
            var vampire = VampirismAPI.vampirePlayer(p);
            // Vampirism's own rule for the vanilla burn: only a vampire with a level takes it
            return vampire.getLevel() > 0 ? vampire.calculateFireDamage(amount) : amount;
        }
        Method m = target instanceof IVampire ? MOB_FIRE.get(target.getClass()) : null;
        if (m == null) {
            return amount; // our bosses and NPCs have no Vampirism fire weakness, and none is added here
        }
        try {
            return (float) m.invoke(target, amount);
        } catch (ReflectiveOperationException e) {
            return amount;
        }
    }

    /** Vampirism's mobs each keep their fire rule in a protected calculateFireDamage(float) (VampireBaseEntity and its subclasses, converted creatures). */
    private static final ClassValue<Method> MOB_FIRE = new ClassValue<>() {
        @Override
        protected Method computeValue(Class<?> type) {
            for (Class<?> c = type; c != null; c = c.getSuperclass()) {
                try {
                    Method m = c.getDeclaredMethod("calculateFireDamage", float.class);
                    m.setAccessible(true);
                    return m;
                } catch (NoSuchMethodException ignored) {
                    // look further up
                }
            }
            try {
                return type.getMethod("calculateFireDamage", float.class); // an interface default (CurableConvertedCreature)
            } catch (NoSuchMethodException e) {
                return null;
            }
        }
    };
}
