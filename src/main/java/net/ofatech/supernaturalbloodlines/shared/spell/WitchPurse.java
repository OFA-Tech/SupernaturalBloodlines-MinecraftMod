package net.ofatech.supernaturalbloodlines.shared.spell;

import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.core.witch.SpellCatalogue;
import org.jetbrains.annotations.Nullable;

/**
 * R782, R784: Tensura's side of a cast, so the spells (which never import Tensura) can pay in magicule and read the element boost. The Tensura part of
 * {@code supernaturalTensura} installs it; without Tensura (or the part) there is none and the witch mana pays.
 */
public final class WitchPurse {
    public interface Magicule {
        /** The player has Tensura's energy storage (a player without it pays in mana). */
        boolean haveStorage(ServerPlayer p);

        double have(ServerPlayer p);

        void take(ServerPlayer p, double amount);

        /** Tensura's magic cost multiplier of the player (1.0 is no change; the witch boost lowers it). */
        double costMultiplier(ServerPlayer p);

        /** Tensura's boost of the element (1.0 is no change). */
        double boost(ServerPlayer p, SpellCatalogue.Element element);
    }

    private static volatile Magicule purse;

    private WitchPurse() {
    }

    public static void set(@Nullable Magicule value) {
        purse = value;
    }

    @Nullable
    public static Magicule get() {
        return purse;
    }
}
