package net.ofatech.supernaturalbloodlines.parts.species.magicgene;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineEvent;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.MagicGenes;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.parts.species.OutcomeExecutor;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesContext;

/**
 * The hidden Witch, Siphoner and Vampire lineage genes (R510): rolled once at login (a new player and a player from before the genes are the
 * same case), after the migration that gives an existing witch, siphoner, heretic or tribrid the matching gene, known. The lineage death (R512)
 * wakes the vampire side of a witch-werewolf who carries the lineage gene. Needs no Werewolves: without them nobody is in the werewolf faction.
 */
public final class MagicGeneHandler {
    public static final String WOKE = "supernaturalbloodlines.lineage.woke";
    private static final DoubleSupplier RANDOM = () -> ThreadLocalRandom.current().nextDouble();
    private static volatile DoubleSupplier roll = RANDOM;
    private static volatile DoubleSupplier lineRoll = RANDOM;

    private MagicGeneHandler() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                onLogin(p);
                rollLine(p);
            }
        });
        // LOW and not receiving cancelled events: a death that something else prevented is not a death
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, LivingDeathEvent.class, MagicGeneHandler::onDeath);
    }

    /** For tests: makes the rolls deterministic (values in [0, 1)); the first call is the magic roll, the second the lineage roll. */
    public static void useRoll(DoubleSupplier forced) {
        roll = forced;
    }

    public static void resetRoll() {
        roll = RANDOM;
        lineRoll = RANDOM;
    }

    /** For tests: the values the witch family, the four traits and Parker's second Siphoner roll draw, in that order. */
    public static void useLineRoll(DoubleSupplier forced) {
        lineRoll = forced;
    }

    /**
     * R873, R874: the witch line, rolled once for a player whose magic genes are rolled and whose line is not: one family roll (or none), one roll per
     * trait, and Parker's second Siphoner roll. A player from before the line is rolled here at their next login; an admin's command has set it already and is left alone.
     */
    public static void rollLine(ServerPlayer p) {
        BloodlineState s = BloodlineAccess.get(p);
        if (!s.magic().rolled() || s.magic().lineRolled()) {
            return;
        }
        DoubleSupplier r = lineRoll;
        String family = MagicGenes.rollFamily(r.getAsDouble(), SpeciesConfig.lineChances(Genes.FAMILIES));
        var traits = MagicGenes.rollTraits(r, SpeciesConfig.lineChances(Genes.TRAITS));
        MagicGenes made = s.magic().withLine(family, traits).parkerBonus(r.getAsDouble(), SpeciesConfig.siphonerGeneChance());
        BloodlineAccess.set(p, s.toBuilder().magic(made).build());
    }

    /** Migrates an existing witch kind, else rolls, once; never touches a player who was rolled (or set by an admin). */
    public static void onLogin(ServerPlayer p) {
        BloodlineState s = BloodlineAccess.get(p);
        if (s.magic().rolled()) {
            return;
        }
        BloodlineState migrated = MagicGenes.migrate(s);
        if (migrated != s) {
            BloodlineAccess.set(p, migrated);
            return;
        }
        MagicGenes made = MagicGenes.roll(roll.getAsDouble(), roll.getAsDouble(), SpeciesConfig.witchGeneChance(),
                SpeciesConfig.siphonerGeneChance(), SpeciesConfig.vampireLineageGeneChance());
        BloodlineAccess.set(p, s.toBuilder().magic(made).build());
    }

    private static void onDeath(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getSource().is(OutcomeExecutor.FAILED_TRANSITION)) {
            return;
        }
        BloodlineState before = BloodlineAccess.get(p);
        if (!before.magic().lineage() || before.species() == Species.TRIBRID) {
            return;
        }
        var out = BloodlineAccess.applyEvent(p, BloodlineEvent.DIED_WITH_VAMPIRE_LINEAGE, SpeciesContext.of(p, null));
        if (!out.refused() && out.state().species() == Species.TRIBRID) {
            p.sendSystemMessage(Component.translatable(WOKE));
        }
    }
}
