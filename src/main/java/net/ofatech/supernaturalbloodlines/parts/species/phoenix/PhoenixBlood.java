package net.ofatech.supernaturalbloodlines.parts.species.phoenix;

import de.teamlapen.vampirism.api.event.BloodDrinkEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;

/**
 * The blood of an Eight Lives holder poisons a witch (R825): a witch type (witch, siphoner, heretic, tribrid) who siphons them (the Siphoning hook calls
 * {@link #poisonIfTainted}) or drinks their blood in a bite takes Poison II for 15 seconds.
 */
public final class PhoenixBlood {
    public static final int POISON_TICKS = 300;
    public static final int POISON_AMPLIFIER = 1;

    private PhoenixBlood() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, BloodDrinkEvent.PlayerDrinkBloodEvent.class, e -> {
            if (e.getVampire().getRepresentingEntity() instanceof Player drinker) {
                e.getBloodSource().getEntity().ifPresent(victim -> poisonIfTainted(drinker, victim));
            }
        });
    }

    /** True when {@code witch} was poisoned. */
    public static boolean poisonIfTainted(LivingEntity witch, Entity victim) {
        if (!(witch instanceof Player p) || !(victim instanceof LivingEntity v) || !EightLivesRuntime.holds(v)
                || !BloodlineAccess.get(p).species().witchType()) {
            return false;
        }
        p.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_TICKS, POISON_AMPLIFIER));
        return true;
    }
}
