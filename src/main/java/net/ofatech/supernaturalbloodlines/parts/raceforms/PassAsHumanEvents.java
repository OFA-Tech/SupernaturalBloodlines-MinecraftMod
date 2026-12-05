package net.ofatech.supernaturalbloodlines.parts.raceforms;

import io.github.manasmods.manascore.race.api.RaceAPI;
import io.github.manasmods.tensura.data.TensuraRaceTags;
import io.github.manasmods.tensura.entity.human.FalmuthKnightEntity;
import io.github.manasmods.tensura.entity.human.HinataSakaguchiEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.ofatech.supernaturalbloodlines.core.raceform.PassAsHuman;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicSaved;
import net.ofatech.supernaturalbloodlines.shared.raceform.LooksHuman;
import net.ofatech.supernaturalbloodlines.shared.raceform.PackKin;

/**
 * Passing as human. In human form a player looks human to the people who judge by looks: Tensura's human NPCs (the Falmuth knights and Hinata hunt
 * what is not human-like) take no target of a player whose form looks human. Villagers and the Hunter's sense read no race, so there is nothing to
 * route there. A body is still what the race says: the species, turning and groups ask the race, not this.
 */
public final class PassAsHumanEvents {
    private PassAsHumanEvents() {
    }

    public static void register() {
        LooksHuman.install((p, raceHumanLike) -> PassAsHuman.looksHuman(raceHumanLike, FormService.view(p).form(), p.getData(MimicSaved.VIEW)));
        PackKin.install(PassAsHumanEvents::moonBoundHuman);
        NeoForge.EVENT_BUS.addListener((LivingChangeTargetEvent e) -> {
            if (e.getNewAboutToBeSetTarget() instanceof ServerPlayer p && e.getEntity() instanceof Mob mob && isHumanNpc(mob) && mob.getLastHurtByMob() != p
                    && LooksHuman.of(p, raceIsHumanLike(p))) {
                e.setCanceled(true);
            }
        });
    }

    /** A Moon-Bound wolf in human form, on a server that has Werewolves (packs are Werewolves' own idea). */
    static boolean moonBoundHuman(ServerPlayer p) {
        return net.neoforged.fml.ModList.get().isLoaded("werewolves") && FormService.view(p).form() == net.ofatech.supernaturalbloodlines.core.raceform.Form.HUMAN
                && FormService.familyOf(p).map(f -> f.family().route() instanceof net.ofatech.supernaturalbloodlines.core.raceform.FormRoute.Rite r && r.riteId().equals("moon_bound")).orElse(false);
    }

    static boolean isHumanNpc(Mob mob) {
        return mob instanceof FalmuthKnightEntity || mob instanceof HinataSakaguchiEntity;
    }

    /** What Tensura's own tag says of the player's race. */
    public static boolean raceIsHumanLike(ServerPlayer p) {
        return RaceAPI.getRaceFrom(p).getRace().map(r -> r.is(TensuraRaceTags.HUMAN_LIKE)).orElse(false);
    }
}
