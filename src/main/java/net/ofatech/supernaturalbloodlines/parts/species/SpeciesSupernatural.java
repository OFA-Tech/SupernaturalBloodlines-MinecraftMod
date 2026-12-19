package net.ofatech.supernaturalbloodlines.parts.species;

import net.minecraft.world.entity.player.Player;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.Supernatural;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;

/** What species tells {@link Supernatural}: every species except the human-side ones is supernatural; witches and siphoners are never prey (R81). */
public final class SpeciesSupernatural {
    private SpeciesSupernatural() {
    }

    public static void register() {
        Supernatural.register(e -> e instanceof Player p && isSupernatural(BloodlineAccess.get(p).species()),
                e -> e instanceof Player p && isVampiric(BloodlineAccess.get(p).species()),
                e -> e instanceof Player p && isVampiric(BloodlineAccess.get(p).species()));
        // the Hybrid mob is no Vampirism or Werewolves creature, so the factions never name it: mountain ash holds it as it holds a hybrid player (R549)
        Supernatural.registerAshBound(e -> e instanceof net.ofatech.supernaturalbloodlines.parts.species.npc.HybridMob);
        // a hybrid mob and a bitten villager are werewolf types, so wolfsbane reaches them (owner 2026-12-19)
        Supernatural.registerWerewolfLike(e -> e instanceof net.ofatech.supernaturalbloodlines.parts.species.npc.HybridMob
                || e instanceof net.ofatech.supernaturalbloodlines.parts.species.npc.WerewolfVillager);
    }

    static boolean isSupernatural(Species s) {
        return s != Species.NONE && s != Species.POTENTIAL && s != Species.HUNTER_OF_THE_FIVE;
    }

    /** Vampire traits: also the species that are prey (vampire and werewolf types). */
    static boolean isVampiric(Species s) {
        return switch (s) {
            case ORIGINAL, ORIGINAL_HYBRID, HYBRID, TRIBRID, HERETIC, AUGUSTINE -> true;
            default -> false;
        };
    }
}
