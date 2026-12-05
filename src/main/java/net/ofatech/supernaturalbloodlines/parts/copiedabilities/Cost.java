package net.ofatech.supernaturalbloodlines.parts.copiedabilities;

import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import net.minecraft.server.level.ServerPlayer;

/** The magicules an ability costs: taken from the player's current magicule, as the rites do. A player with no Tensura storage has none. */
final class Cost {
    private Cost() {
    }

    private static IExistence existence(ServerPlayer p) {
        try {
            return TensuraStorages.getExistenceFrom(p);
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    /** The player's current magicule; -1 when they have no storage (not even a free ability can be used then). */
    static double have(ServerPlayer p) {
        IExistence e = existence(p);
        return e == null ? -1.0 : e.getMagicule();
    }

    static void take(ServerPlayer p, double amount) {
        IExistence e = existence(p);
        if (e != null && amount > 0) {
            e.setMagicule(Math.max(0.0, e.getMagicule() - amount));
            e.markDirty();
        }
    }
}
