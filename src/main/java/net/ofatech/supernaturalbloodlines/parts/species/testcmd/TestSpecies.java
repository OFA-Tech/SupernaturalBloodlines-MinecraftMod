package net.ofatech.supernaturalbloodlines.parts.species.testcmd;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.factions.IFactionPlayerHandler;
import de.teamlapen.vampirism.api.entity.factions.IPlayableFaction;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineEvent;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Outcome;
import net.ofatech.supernaturalbloodlines.core.bloodline.PackContext;
import net.ofatech.supernaturalbloodlines.core.bloodline.PackEvent;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.parts.species.OutcomeExecutor;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesContext;
import net.ofatech.supernaturalbloodlines.parts.species.hybrid.TransitionHandler;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackAccess;
import net.ofatech.supernaturalbloodlines.parts.species.turning.TurningHandler;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.werewolves.WerewolfFaction;
import org.jetbrains.annotations.Nullable;

/**
 * {@code /sb test species <kind>}, {@code turning start|complete|fail|time} and {@code transition start|complete|fail|time}. A species is reached the way the mod
 * reaches it: the rules' own events through {@link BloodlineAccess#applyEvent} and {@link OutcomeExecutor}, and the Vampirism and Werewolves factions through their
 * own handlers, so the attachments, the faction levels and (with Tensura) the race mapping follow the listeners as they do in play. The checks that a rite makes
 * about the world (human-like, the cap of Originals, the Five) are waived, because an operator is testing.
 */
final class TestSpecies {
    private static final String NOT_REACHED = TestCommand.K + "step.not_reached";
    private static final String JOIN_FAILED = TestCommand.K + "step.join_failed";

    private TestSpecies() {
    }

    // ---- species ----

    static LiteralArgumentBuilder<CommandSourceStack> species(boolean wolves) {
        LiteralArgumentBuilder<CommandSourceStack> n = Commands.literal("species");
        for (TestArgs.Kind k : TestArgs.Kind.values()) {
            if (!k.needsWerewolves() || wolves) {
                n.then(TestCommand.targeted(Commands.literal(k.id()), (c, p) -> become(c, p, k)));
            }
        }
        return n.then(TestCommand.targeted(Commands.literal("show"), TestSpecies::show));
    }

    private static int become(CommandContext<CommandSourceStack> c, ServerPlayer p, TestArgs.Kind k) {
        String why = become(p, k);
        if (why != null) {
            return TestCommand.refused(c, p, k.id(), why);
        }
        return TestCommand.ok(c, "species.done", p.getDisplayName(), k.id(), describe(p));
    }

    /** Makes {@code p} this kind from a clean human; null when it worked, else the lang key of why not. */
    static String become(ServerPlayer p, TestArgs.Kind k) {
        toHuman(p);
        String why = switch (k) {
            case HUMAN -> null;
            case VAMPIRE -> joinVampire(p);
            case GHOUL -> first(event(p, BloodlineEvent.SANGUINARE_FINISHED, null), () -> joinVampire(p));
            case ORIGINAL -> event(p, BloodlineEvent.RITE_OF_IMMORTALITY, null);
            case ORIGINAL_HYBRID -> first(event(p, BloodlineEvent.RITE_OF_IMMORTALITY, null), () -> event(p, BloodlineEvent.RITE_OF_LINEAGE_AWAKEN, null),
                    () -> event(p, BloodlineEvent.RITE_OF_THE_MOON, null));
            case WITCH -> event(p, BloodlineEvent.ANCESTRAL_CALLING_WITCH, null);
            case SIPHONER -> event(p, BloodlineEvent.ANCESTRAL_CALLING_SIPHONER, null);
            case HERETIC -> first(event(p, BloodlineEvent.ANCESTRAL_CALLING_SIPHONER, null), () -> joinVampire(p), () -> BloodlineAccess.get(p).species() == Species.SIPHONER
                    ? event(p, BloodlineEvent.JOINED_VAMPIRE, null) : null);
            case AUGUSTINE -> first(joinVampire(p), () -> event(p, BloodlineEvent.RITE_OF_AUGUSTINE, null));
            case HUNTER -> joinHunter(p);
            case POTENTIAL -> first(joinHunter(p), () -> event(p, BloodlineEvent.CHOSEN_AS_POTENTIAL, null));
            case HUNTER_OF_THE_FIVE -> first(joinHunter(p), () -> event(p, BloodlineEvent.CHOSEN_AS_POTENTIAL, null), () -> event(p, BloodlineEvent.RITE_OF_THE_FIVE, null));
            case WEREWOLF -> joinWerewolf(p);
            case HYBRID -> first(joinWerewolf(p), () -> startTransition(p, null), () -> completeTransition(p));
            case TRIBRID -> first(event(p, BloodlineEvent.ANCESTRAL_CALLING_WITCH, null), () -> joinWerewolf(p), () -> startTransition(p, null), () -> completeTransition(p));
        };
        return why != null ? why : reached(p, k) ? null : NOT_REACHED;
    }

    /** The first step's refusal, or null once every step has run. */
    @SafeVarargs
    private static String first(String firstStep, java.util.function.Supplier<String>... then) {
        if (firstStep != null) {
            return firstStep;
        }
        for (java.util.function.Supplier<String> step : then) {
            String why = step.get();
            if (why != null) {
                return why;
            }
        }
        return null;
    }

    /** A cure: out of any faction, and the species layer, the ghoul flag, the turning and the wolf rank go with it (the genes stay). */
    private static void toHuman(ServerPlayer p) {
        IFactionPlayerHandler h = VampirismAPI.factionPlayerHandler(p);
        if (h.getCurrentFaction() != null) {
            h.leaveFaction(false);
        }
        event(p, BloodlineEvent.DRANK_THE_CURE, null);
    }

    private static boolean reached(ServerPlayer p, TestArgs.Kind k) {
        BloodlineState s = BloodlineAccess.get(p);
        IPlayableFaction<?> f = VampirismAPI.factionPlayerHandler(p).getCurrentFaction();
        return switch (k) {
            case HUMAN -> f == null && s.species() == Species.NONE && !s.ghoul();
            case VAMPIRE -> f == VReference.VAMPIRE_FACTION && s.species() == Species.NONE && !s.ghoul();
            case GHOUL -> s.ghoul();
            case ORIGINAL -> s.species() == Species.ORIGINAL;
            case ORIGINAL_HYBRID -> s.species() == Species.ORIGINAL_HYBRID;
            case HYBRID -> s.species() == Species.HYBRID;
            case TRIBRID -> s.species() == Species.TRIBRID;
            case WEREWOLF -> f != null && f == WerewolfFaction.faction();
            case WITCH -> s.species() == Species.WITCH;
            case SIPHONER -> s.species() == Species.SIPHONER;
            case HERETIC -> s.species() == Species.HERETIC;
            case HUNTER -> f == VReference.HUNTER_FACTION;
            case HUNTER_OF_THE_FIVE -> s.species() == Species.HUNTER_OF_THE_FIVE;
            case POTENTIAL -> s.species() == Species.POTENTIAL;
            case AUGUSTINE -> s.species() == Species.AUGUSTINE;
        };
    }

    private static String joinVampire(ServerPlayer p) {
        return VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.VAMPIRE_FACTION, 1) ? null : JOIN_FAILED;
    }

    private static String joinHunter(ServerPlayer p) {
        return VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(VReference.HUNTER_FACTION, 1) ? null : JOIN_FAILED;
    }

    /** The Werewolves faction, then a lineage the pack rules give a bitten wolf (a refusal there leaves the plain faction). */
    private static String joinWerewolf(ServerPlayer p) {
        if (!WerewolfFaction.join(p)) {
            return JOIN_FAILED;
        }
        if (BloodlineAccess.get(p).wolf().lineage() == net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Lineage.NONE) {
            PackAccess.applyPack(p, PackEvent.BITTEN_BY_WILD, PackContext.defaults());
        }
        return null;
    }

    /** One rules event with the world's checks waived; the outcome is carried out like any other. Null when it ran, else the refusal key. */
    static String event(ServerPlayer p, BloodlineEvent e, @Nullable UUID source) {
        Outcome out = BloodlineAccess.applyEvent(p, e, SpeciesContext.of(p, source).withHumanLike(true).withMaxOriginals(0).withMaxFive(1000));
        if (out.refused()) {
            return out.refusalKey();
        }
        OutcomeExecutor.run(p, out);
        return null;
    }

    private static Component describe(ServerPlayer p) {
        BloodlineState s = BloodlineAccess.get(p);
        IPlayableFaction<?> f = VampirismAPI.factionPlayerHandler(p).getCurrentFaction();
        int level = VampirismAPI.factionPlayerHandler(p).getCurrentLevel();
        return Component.translatable(TestCommand.K + "species.state", s.species().name(), f == null ? "-" : f.getID().toString() + " " + level, s.ghoul(),
                s.wolf().lineage() + "/" + s.wolf().rank(), s.sire() == null ? "-" : s.sire().toString());
    }

    private static int show(CommandContext<CommandSourceStack> c, ServerPlayer p) {
        c.getSource().sendSuccess(() -> Component.translatable(TestCommand.K + "species.show", p.getDisplayName(), describe(p)), false);
        return 1;
    }

    // ---- turning ----

    static LiteralArgumentBuilder<CommandSourceStack> turning() {
        return Commands.literal("turning")
                .then(TestCommand.targeted(Commands.literal("complete"), TestSpecies::completeTurningCommand))
                .then(TestCommand.targeted(Commands.literal("fail"), TestSpecies::failTurningCommand))
                .then(Commands.literal("time").then(TestCommand.targeted(Commands.argument("ticks", IntegerArgumentType.integer(1)),
                        (c, p) -> turningTime(c, p, IntegerArgumentType.getInteger(c, "ticks")))))
                .then(Commands.literal("start")
                        .executes(c -> TestCommand.each(c, (cc, p) -> startTurningCommand(cc, p, null)))
                        .then(TestCommand.targeted(TestCommand.who("sire"), (c, p) -> startTurningCommand(c, p, com.mojang.brigadier.arguments.StringArgumentType.getString(c, "sire")))));
    }

    private static int startTurningCommand(CommandContext<CommandSourceStack> c, ServerPlayer p, @Nullable String sireWord) {
        UUID sire = null;
        if (sireWord != null && (sire = TestCommand.resolve(c, sireWord)) == null) {
            return TestCommand.fail(c, "unknown_who", sireWord);
        }
        String why = startTurning(p, sire);
        return why != null ? TestCommand.refused(c, p, "turning start", why) : TestCommand.ok(c, "turning.started", p.getDisplayName());
    }

    /** Vampire blood in a human who then dies with it: the turning begins with its clock, and the sire named is the one they get if it completes. */
    static String startTurning(ServerPlayer p, @Nullable UUID sire) {
        if (BloodlineAccess.get(p).inTurning()) {
            return TestCommand.K + "step.already";
        }
        String why = event(p, BloodlineEvent.DRANK_VAMPIRE_BLOOD, null);
        why = why != null ? why : event(p, BloodlineEvent.DIED_WITH_VAMPIRE_BLOOD, sire);
        if (why != null) {
            return why;
        }
        if (!BloodlineAccess.get(p).inTurning()) {
            return TestCommand.K + "step.turning_needs_human";
        }
        p.sendSystemMessage(Component.translatable("supernaturalbloodlines.turning.started"));
        return null;
    }

    private static int completeTurningCommand(CommandContext<CommandSourceStack> c, ServerPlayer p) {
        if (!BloodlineAccess.get(p).inTurning()) {
            return TestCommand.refused(c, p, "turning complete", TestCommand.K + "step.not_turning");
        }
        TurningHandler.drankHumanBlood(p);
        return TestCommand.ok(c, "turning.completed", p.getDisplayName(), describe(p));
    }

    private static int failTurningCommand(CommandContext<CommandSourceStack> c, ServerPlayer p) {
        if (!BloodlineAccess.get(p).inTurning()) {
            return TestCommand.refused(c, p, "turning fail", TestCommand.K + "step.not_turning");
        }
        String why = event(p, BloodlineEvent.TURNING_FAILED, null);
        p.sendSystemMessage(Component.translatable("supernaturalbloodlines.turning.failed"));
        return why != null ? TestCommand.refused(c, p, "turning fail", why) : TestCommand.ok(c, "turning.failed", p.getDisplayName());
    }

    private static int turningTime(CommandContext<CommandSourceStack> c, ServerPlayer p, int ticks) {
        BloodlineState s = BloodlineAccess.get(p);
        if (!s.inTurning()) {
            return TestCommand.refused(c, p, "turning time", TestCommand.K + "step.not_turning");
        }
        BloodlineAccess.set(p, s.toBuilder().turningTicksLeft(ticks).build());
        return TestCommand.ok(c, "time.set", "turning", ticks, p.getDisplayName());
    }

    // ---- transition (a werewolf who dies with Original's Blood) ----

    static LiteralArgumentBuilder<CommandSourceStack> transition() {
        return Commands.literal("transition")
                .then(TestCommand.targeted(Commands.literal("complete"), TestSpecies::completeTransitionCommand))
                .then(TestCommand.targeted(Commands.literal("fail"), TestSpecies::failTransitionCommand))
                .then(Commands.literal("time").then(TestCommand.targeted(Commands.argument("ticks", IntegerArgumentType.integer(1)),
                        (c, p) -> transitionTime(c, p, IntegerArgumentType.getInteger(c, "ticks")))))
                .then(Commands.literal("start")
                        .executes(c -> TestCommand.each(c, (cc, p) -> startTransitionCommand(cc, p, null)))
                        .then(TestCommand.targeted(TestCommand.who("source"), (c, p) -> startTransitionCommand(c, p, com.mojang.brigadier.arguments.StringArgumentType.getString(c, "source")))));
    }

    private static int startTransitionCommand(CommandContext<CommandSourceStack> c, ServerPlayer p, @Nullable String sourceWord) {
        UUID source = null;
        if (sourceWord != null && (source = TestCommand.resolve(c, sourceWord)) == null) {
            return TestCommand.fail(c, "unknown_who", sourceWord);
        }
        String why = startTransition(p, source);
        return why != null ? TestCommand.refused(c, p, "transition start", why) : TestCommand.ok(c, "transition.started", p.getDisplayName());
    }

    /** The death with Original's Blood the rules wait for: needs a werewolf who is not a hybrid yet. */
    static String startTransition(ServerPlayer p, @Nullable UUID source) {
        if (BloodlineAccess.get(p).inTransition()) {
            return TestCommand.K + "step.already";
        }
        String why = event(p, BloodlineEvent.DIED_WITH_ORIGINAL_BLOOD, source);
        if (why != null) {
            return why;
        }
        if (!BloodlineAccess.get(p).inTransition()) {
            return TestCommand.K + "step.transition_needs_werewolf";
        }
        p.sendSystemMessage(Component.translatable(TransitionHandler.STARTED, SpeciesConfig.transitionTicks() / 1200));
        return null;
    }

    /** Doppelgänger Blood, as the drink does it: hybrid (a witch makes a tribrid). */
    static String completeTransition(ServerPlayer p) {
        if (!BloodlineAccess.get(p).inTransition()) {
            return TestCommand.K + "step.not_transition";
        }
        TransitionHandler.drankDoppelganger(p);
        return BloodlineAccess.get(p).inTransition() ? NOT_REACHED : null;
    }

    private static int completeTransitionCommand(CommandContext<CommandSourceStack> c, ServerPlayer p) {
        String why = completeTransition(p);
        return why != null ? TestCommand.refused(c, p, "transition complete", why) : TestCommand.ok(c, "transition.completed", p.getDisplayName(), describe(p));
    }

    private static int failTransitionCommand(CommandContext<CommandSourceStack> c, ServerPlayer p) {
        if (!BloodlineAccess.get(p).inTransition()) {
            return TestCommand.refused(c, p, "transition fail", TestCommand.K + "step.not_transition");
        }
        String why = event(p, BloodlineEvent.TRANSITION_TIMEOUT, null);
        return why != null ? TestCommand.refused(c, p, "transition fail", why) : TestCommand.ok(c, "transition.failed", p.getDisplayName());
    }

    private static int transitionTime(CommandContext<CommandSourceStack> c, ServerPlayer p, int ticks) {
        BloodlineState s = BloodlineAccess.get(p);
        if (!s.inTransition()) {
            return TestCommand.refused(c, p, "transition time", TestCommand.K + "step.not_transition");
        }
        BloodlineAccess.set(p, s.toBuilder().transitionTicksLeft(ticks).build());
        return TestCommand.ok(c, "time.set", "transition", ticks, p.getDisplayName());
    }
}
