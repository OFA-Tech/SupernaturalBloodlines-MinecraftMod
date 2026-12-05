package net.ofatech.supernaturalbloodlines.parts.raceforms.routes;

import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.tensura.storage.TensuraStorages;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/**
 * Tensura's Possession: a spirit leaves its body and takes a Bone Golem. The golem is the human form, so these families have no button.
 * Tensura marks it with the race flag {@code BoneGolem} (set when the player possesses a golem, cleared by its death handler and the reset
 * scroll, which fire no event), so the flag is read, not listened for. The golem's material caps power as Tensura does; this adds no cap.
 */
public final class PossessionRoute {
    static final String FLAG = "BoneGolem";

    private PossessionRoute() {
    }

    /** The player is inside a Bone Golem body. */
    public static boolean inGolemBody(ServerPlayer p) {
        return RaceAPI.getRaceFrom(p).getRace().map(instance -> {
            CompoundTag tag = instance.getTag();
            return tag != null && tag.getBoolean(FLAG);
        }).orElse(false);
    }

    /** The player has left their body (Tensura draws nothing for them). */
    public static boolean spirit(ServerPlayer p) {
        return TensuraStorages.getExistenceFrom(p).isSpiritualForm();
    }
}
