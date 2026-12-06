package net.ofatech.supernaturalbloodlines.parts.supernaturaltensura;

import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import io.github.manasmods.tensura.util.EnergyHelper;
import net.minecraft.world.entity.player.Player;
import net.ofatech.supernaturalbloodlines.shared.supernatural.EpReward;

/**
 * Adds the rung's EP to the player's Tensura existence: a flat sum, no +25% boost and no evolution requirement touched. Half goes to the maximum aura and half to the
 * maximum magicule, and the pools fill by the same halves. {@code IExistence.setEP} would set both pools to half of the new total, whatever the maximums are: a
 * player with a small aura and a large magicule got an aura far over its maximum, and Tensura answers that with the Insanity effect (R491).
 */
public final class TensuraEpReward {
    private TensuraEpReward() {
    }

    public static void register() {
        EpReward.set(TensuraEpReward::add);
    }

    static void add(Player p, long ep) {
        IExistence existence = TensuraStorages.getExistenceFrom(p);
        double half = ep / 2.0;
        EnergyHelper.increaseMaxEP(p, half);
        existence.setAura(Math.min(existence.getAura() + half, EnergyHelper.getMaxAura(p)));
        existence.setMagicule(Math.min(existence.getMagicule() + half, EnergyHelper.getMaxMagicule(p)));
        existence.markDirty();
    }
}
