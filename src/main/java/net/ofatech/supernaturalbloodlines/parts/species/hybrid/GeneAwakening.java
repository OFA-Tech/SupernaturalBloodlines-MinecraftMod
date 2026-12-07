package net.ofatech.supernaturalbloodlines.parts.species.hybrid;

import de.teamlapen.vampirism.api.event.BloodDrinkEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineEvent;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.Outcome;
import net.ofatech.supernaturalbloodlines.parts.species.OutcomeExecutor;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesContext;

/**
 * R24: a vampire (an Original, or a plain Vampirism vampire) who carries the werewolf gene and kills a villager (not a wandering trader) or a player awakens as a bound hybrid ({@code GENE_AWAKENED_AS_VAMPIRE}). The gene itself is rolled by plan 9; this only
 * reads {@code wolf.latentGene}. Heretics are left alone (the rules refuse them). Touched only behind
 * {@code ModList.isLoaded("werewolves")}.
 * <p>
 * LOW and not receiving cancelled events: a death that was prevented (our downed state, Vampirism's dying state, a
 * totem) is no kill.
 */
public final class GeneAwakening {
    private GeneAwakening() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, LivingDeathEvent.class, GeneAwakening::onDeath);
        NeoForge.EVENT_BUS.addListener(BloodDrinkEvent.PlayerDrinkBloodEvent.class, GeneAwakening::onDrink);
    }

    /** A villager (not a wandering trader) or another player: the kills that awaken the gene (R11, R24). */
    public static boolean isGeneVictim(ServerPlayer killer, Entity victim) {
        // a player of the killer's own pack (or one they left a moment ago) is no victim for a gene: a kill inside the pack changes nothing
        return victim != killer && (victim instanceof Villager || (victim instanceof Player && !net.ofatech.supernaturalbloodlines.parts.species.pack.PackIndex.samePack(killer, victim)));
    }

    /**
     * Vampirism's bite kills with its own blood_loss damage ("was sucked dry"), which names no attacker, so the death event cannot say who
     * killed. The drink event comes right after, from the biter, with the victim in its blood source: a victim that is dying by then was drained.
     */
    private static void onDrink(BloodDrinkEvent.PlayerDrinkBloodEvent e) {
        if (e.getVampire().getRepresentingEntity() instanceof ServerPlayer killer
                && e.getBloodSource().getEntity().filter(v -> v.isDeadOrDying() && isGeneVictim(killer, v)).isPresent()) {
            awaken(killer);
        }
    }

    private static void onDeath(LivingDeathEvent e) {
        if (e.getSource().getEntity() instanceof ServerPlayer killer && isGeneVictim(killer, e.getEntity())) {
            awaken(killer);
        }
    }

    private static void awaken(ServerPlayer killer) {
        if (!BloodlineAccess.get(killer).wolf().latentGene()) {
            return;
        }
        // the rules decide who qualifies; a refusal or a no-op (a human with the gene, a heretic) stays silent and does nothing
        Outcome out = BloodlineAccess.applyEvent(killer, BloodlineEvent.GENE_AWAKENED_AS_VAMPIRE, SpeciesContext.of(killer, null));
        if (!out.refused() && !out.actions().isEmpty()) {
            OutcomeExecutor.run(killer, out);
            BloodlineAccess.reveal(killer, Genes.WEREWOLF); // the awakening shows the gene (R10a)
            killer.sendSystemMessage(Component.translatable("supernaturalbloodlines.gene.awakened_as_hybrid"));
        }
    }
}
