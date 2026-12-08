package net.ofatech.supernaturalbloodlines.core.bloodline;

import net.ofatech.supernaturalbloodlines.core.bloodline.Outcome.Action;

/**
 * The transition matrix (SPECIES-RULES.md). Pure: no Minecraft classes. A refusal leaves the state
 * unchanged and carries a {@code supernaturalbloodlines.refusal.<reason>} key; an event that does not
 * apply is a silent no-op.
 */
public final class BloodlineRules {
    private BloodlineRules() {
    }

    public static Outcome apply(BloodlineState s, BloodlineEvent e, BloodlineContext c) {
        Outcome out = transition(s, e, c);
        return needsWerewolves(s, out, c) ? Outcome.refuse(s, "needs_werewolves") : out;
    }

    /** Becoming a hybrid type (or starting the transition that leads to one) is impossible without Werewolves. */
    private static boolean needsWerewolves(BloodlineState s, Outcome out, BloodlineContext c) {
        if (c.werewolvesLoaded() || out.refused()) {
            return false;
        }
        BloodlineState next = out.state();
        return isHybridType(next.species()) && !isHybridType(s.species()) || next.inTransition() && !s.inTransition();
    }

    private static Outcome transition(BloodlineState s, BloodlineEvent e, BloodlineContext c) {
        return switch (e) {
            case RITE_OF_IMMORTALITY -> immortality(s, c);
            case DIED_WITH_ORIGINAL_BLOOD -> diedWithOriginalBlood(s, c);
            case DRANK_DOPPELGANGER_BLOOD -> doppelgangerBlood(s, c);
            case DRANK_OTHER_BLOOD -> s.inTransition() && !s.unstable()
                    ? Outcome.of(s.toBuilder().unstable(true).build()) : unchanged(s);
            case TRANSITION_TIMEOUT -> s.inTransition()
                    ? Outcome.of(clearTransition(s.toBuilder()).build(), Action.KILL_PLAYER) : unchanged(s);
            case UNSTABLE_DEATH -> s.inTransition() ? Outcome.of(clearTransition(s.toBuilder()).build()) : unchanged(s);
            case JOINED_VAMPIRE -> joinedVampire(s, c);
            case RITE_OF_THE_MOON -> riteOfTheMoon(s, c);
            case RITE_OF_LINEAGE_AWAKEN -> awakenAsHybrid(s, c, false);
            case GENE_AWAKENED_AS_VAMPIRE -> awakenAsHybrid(s, c, true);
            case RITE_OF_CLEANSING_BLOOD -> cure(s, c, false);
            case RITE_OF_THE_SILVER_MOON -> cure(s, c, true);
            case DRANK_THE_CURE, DRANK_THE_TRUE_CURE -> drankTheCure(s, c); // the True Cure is the same change; what differs is who may hold it (R171)
            case LEFT_BASE_FACTION -> leftBaseFaction(s, c);
            case ANCESTRAL_CALLING_WITCH -> ancestralCalling(s, c, Species.WITCH);
            case ANCESTRAL_CALLING_SIPHONER -> ancestralCalling(s, c, Species.SIPHONER);
            case DIED -> Outcome.of(s.toBuilder().siphonedPower(0).build());
            case RITE_OF_THE_FIVE -> riteOfTheFive(s, c);
            case CHOSEN_AS_POTENTIAL -> chosenAsPotential(s, c);
            case KILLED_PREY -> killedPrey(s, c);
            case KILLED_BY_PREY -> s.species() == Species.HUNTER_OF_THE_FIVE
                    ? Outcome.of(becomeNone(s, c).build()) : unchanged(s);
            case KILLED_MARKED_HUNTER -> isPrey(s, c) ? Outcome.of(s.toBuilder().hunterCurse(true).build()) : unchanged(s);
            case HUNTER_CURSE_LIFTED -> Outcome.of(s.toBuilder().hunterCurse(false).build());
            case RITE_OF_SEVERANCE -> severance(s, c);
            case SANGUINARE_FINISHED -> sanguinareFinished(s, c);
            case DRANK_VAMPIRE_BLOOD -> canTurn(s, c) && !s.inTurning()
                    ? Outcome.of(s.toBuilder().vampireBloodUntil(c.gameTime() + c.vampireBloodTicks()).build()) : unchanged(s);
            case DIED_WITH_VAMPIRE_BLOOD -> diedWithVampireBlood(s, c);
            case TURNING_FED -> turningFed(s, c);
            case TURNING_FAILED -> turningFailed(s, c);
            case TURNING_GAVE_UP -> turningGaveUp(s);
            case RITE_OF_AUGUSTINE, AUGUSTINE_SYRINGE -> madeAugustine(s, c);
            case CODE_BROKEN -> s.species() == Species.HUNTER_OF_THE_FIVE
                    ? Outcome.of(s.toBuilder().markKills(net.ofatech.supernaturalbloodlines.core.group.brotherhood.Marks.after(s.markKills(), c.codePenaltyPercent())).build()) : unchanged(s);
            case GHOUL_EVOLVED -> ghoulEvolved(s);
            case DIED_WITH_VAMPIRE_LINEAGE -> diedWithVampireLineage(s, c);
        };
    }

    /**
     * R512: a witch-werewolf with the Vampire lineage gene (born with vampire blood, like Hope) is woken at death: the end of the R64 transition, with no blood to drink.
     * Nothing happens without the gene, without both sides, or for a hybrid type or a running transition (the normal route is still R64).
     */
    private static Outcome diedWithVampireLineage(BloodlineState s, BloodlineContext c) {
        boolean witch = s.witchLayer() || s.species() == Species.WITCH;
        if (!s.magic().lineage() || !witch || c.faction() != BaseFaction.WEREWOLF || s.inTransition() || isHybridType(s.species())) {
            return unchanged(s);
        }
        return Outcome.of(Genes.reveal(clearTransition(to(s, Species.TRIBRID, c)).build(), Genes.VAMPIRE_LINEAGE));
    }

    /** The end of a Ghoul by Tensura's evolution into the vampire line: the same end as a finished turning, with no join (the evolution is already in the faction). */
    private static Outcome ghoulEvolved(BloodlineState s) {
        if (!s.ghoul()) {
            return unchanged(s);
        }
        BloodlineState.Builder done = s.toBuilder().turningTicksLeft(0).ghoul(false).pendingSire(null);
        if (s.pendingSire() != null && (s.sire() == null || s.bondBroken())) {
            done.sire(s.pendingSire());
        }
        return Outcome.of(done.build());
    }

    // ---- Ghouls and the turning (plan 11) ----

    /**
     * Vampirism's own route (bite, fang, MedChair, Totem) leaves a Ghoul. Only for someone who is not in a faction yet: the caller
     * applies it before Vampirism joins the faction, and an existing vampire is never made a Ghoul.
     */
    private static Outcome sanguinareFinished(BloodlineState s, BloodlineContext c) {
        if (s.ghoul() || c.faction() != BaseFaction.NONE || isVampireSpecies(s.species())) {
            return unchanged(s);
        }
        return Outcome.of(s.toBuilder().ghoul(true).build());
    }

    /** The species of the vampire side: Originals, the hybrid types, heretics and Augustines. */
    public static boolean isVampireSpecies(Species sp) {
        return isOriginal(sp) || sp == Species.HYBRID || sp == Species.TRIBRID || sp == Species.HERETIC || sp == Species.AUGUSTINE;
    }

    /** R20f is lifted for this species (R203): its bite on a vampire feeds it and drains the victim without Predator's Thirst. The one place that says so. */
    public static boolean liftsVampireBiteRefusal(Species sp) {
        return sp == Species.AUGUSTINE;
    }

    /** "A plain vampire" for the Tensura side (R200, owner Q3): no species, or an Augustine, who is a vampire on a diet and gets the same treatment. */
    public static boolean isPlainVampireLike(Species sp) {
        return sp == Species.NONE || sp == Species.AUGUSTINE;
    }

    /** R200: a plain vampire (in the Vampirism vampire faction, no species, not a Ghoul, not in a transition) becomes an Augustine; the sire is kept. */
    private static Outcome madeAugustine(BloodlineState s, BloodlineContext c) {
        if (c.faction() != BaseFaction.VAMPIRE) {
            return Outcome.refuse(s, "not_vampire");
        }
        if (s.species() != Species.NONE || s.witchLayer()) {
            return Outcome.refuse(s, "has_species");
        }
        if (s.ghoul()) {
            return Outcome.refuse(s, "ghoul");
        }
        if (s.inTransition()) {
            return Outcome.refuse(s, "in_transition");
        }
        return Outcome.of(to(s, Species.AUGUSTINE, c).build());
    }

    /** Someone the turning can still make a vampire: in no faction, or a Ghoul (who is already in the vampire faction). */
    private static boolean canTurn(BloodlineState s, BloodlineContext c) {
        return c.faction() == BaseFaction.NONE || s.ghoul() && c.faction() == BaseFaction.VAMPIRE;
    }

    /** Needs unexpired vampire blood. The hybrid transition (R40) wins over it, and a turning already running is not restarted. */
    private static Outcome diedWithVampireBlood(BloodlineState s, BloodlineContext c) {
        if (!canTurn(s, c) || s.inTransition() || s.inTurning() || c.gameTime() >= s.vampireBloodUntil()) {
            return unchanged(s);
        }
        // an Original's blood still in them (the context's source) is the sire they get if the turning completes
        return Outcome.of(s.toBuilder().vampireBloodUntil(0).turningTicksLeft((int) Math.min(Integer.MAX_VALUE, c.transitionTicks()))
                .pendingSire(c.bloodSource()).build());
    }

    /**
     * A turning that is running for someone who can no longer turn (they joined the hunters or the werewolves, or the vampires some
     * other way, while it ran) just ends: no join and no kill.
     */
    private static Outcome endedQuietly(BloodlineState s) {
        return Outcome.of(s.toBuilder().turningTicksLeft(0).pendingSire(null).build());
    }

    private static Outcome turningFailed(BloodlineState s, BloodlineContext c) {
        if (!s.inTurning()) {
            return unchanged(s);
        }
        return canTurn(s, c) ? Outcome.of(s.toBuilder().turningTicksLeft(0).pendingSire(null).build(), Action.KILL_PLAYER) : endedQuietly(s);
    }

    /** Give up in the dying state of the turning: the turning is over, with no kill action (the death is the player's own, done by the caller). A Ghoul stays one. */
    private static Outcome turningGaveUp(BloodlineState s) {
        if (!s.inTurning()) {
            return unchanged(s);
        }
        return Outcome.of(s.toBuilder().turningTicksLeft(0).vampireBloodUntil(0).pendingSire(null).build());
    }

    /** Human-like blood drunk in the turning: a Ghoul only loses the flag, anyone else joins the vampires. */
    private static Outcome turningFed(BloodlineState s, BloodlineContext c) {
        if (!s.inTurning()) {
            return unchanged(s);
        }
        if (!canTurn(s, c)) {
            return endedQuietly(s);
        }
        BloodlineState.Builder finished = s.toBuilder().turningTicksLeft(0).ghoul(false).pendingSire(null);
        if (s.pendingSire() != null && (s.sire() == null || s.bondBroken())) {
            finished.sire(s.pendingSire()); // the first sire wins; a severed one is replaced, as SireRecorder does
        }
        BloodlineState done = finished.build();
        return c.faction() == BaseFaction.VAMPIRE ? Outcome.of(done) : Outcome.of(done, Action.JOIN_VAMPIRE);
    }

    /**
     * R101b: the bond with the sire is broken (the sire stays recorded). Needs a sire whose bond is still whole, and the Sire's Blood of that
     * sire (the context's blood source).
     */
    private static Outcome severance(BloodlineState s, BloodlineContext c) {
        if (s.sire() == null) {
            return Outcome.refuse(s, "not_sired");
        }
        if (s.bondBroken()) {
            return Outcome.refuse(s, "bond_already_broken");
        }
        if (!s.sire().equals(c.bloodSource())) {
            return Outcome.refuse(s, "wrong_sire_blood");
        }
        return Outcome.of(s.toBuilder().severedSire(s.sire()).build());
    }

    // ---- helpers ----

    private static Outcome unchanged(BloodlineState s) {
        return Outcome.of(s);
    }

    /** Switches species and stamps {@code turnedAt}; a no-op stamp when the species is the same. */
    private static BloodlineState.Builder to(BloodlineState s, Species species, BloodlineContext c) {
        BloodlineState.Builder b = s.toBuilder().species(species);
        if (species != s.species()) {
            b.turnedAt(species == Species.NONE ? 0 : c.gameTime());
        }
        if (!isHybridType(species)) {
            b.hybridCurseBound(false);
        }
        return b;
    }

    /** Back to no species: layer-specific data goes with it, and so does any transition in progress. */
    private static BloodlineState.Builder becomeNone(BloodlineState s, BloodlineContext c) {
        return clearTransition(to(s, Species.NONE, c).sire(null).witchLayer(false).markKills(0).lastVampireKill(0));
    }

    /** Leaving the vampires for good (a cure, the faction left): no longer a Ghoul, and nothing of the turning is left to finish. */
    private static BloodlineState.Builder humanAgain(BloodlineState.Builder b) {
        return b.ghoul(false).turningTicksLeft(0).vampireBloodUntil(0).pendingSire(null);
    }

    private static BloodlineState.Builder clearTransition(BloodlineState.Builder b) {
        return b.inTransition(false).unstable(false).transitionTicksLeft(0).pendingSire(null);
    }

    /**
     * The Teen Wolf layer reset; the hidden gene is a human trait and stays (it must not be re-rolled). A True Alpha keeps the
     * spark (plan 10): the rank, the lineage that makes it count and the tracked rank skills stay, dormant until they rejoin.
     */
    private static WolfState clearedWolf(WolfState w) {
        // what the player was and chose outlives a cure: a spark once held keeps the True Alpha path shut, and the pre-apex race is where they go back to
        WolfState.Builder b = WolfState.NONE.toBuilder().geneRolled(w.geneRolled()).latentGene(w.latentGene())
                .heldSpark(w.heldSpark()).protectPath(w.protectPath()).preApex(w.preApex())
                .weak(WeakSparkRules.lost(w.weak())); // the weak sparks are lost with the cure (R145), the day of the last one stays (no cooldown dodge)
        if (w.rank() == WolfState.Rank.TRUE_ALPHA) {
            b.rank(WolfState.Rank.TRUE_ALPHA).lineage(w.lineage()).grantedSkills(w.grantedSkills());
        }
        return b.build();
    }

    /** Leaving the werewolf side: no wolf rank and no half-done hybrid transition. */
    private static BloodlineState.Builder leaveWerewolf(BloodlineState s, BloodlineState.Builder b) {
        return clearTransition(b).wolf(clearedWolf(s.wolf()));
    }

    private static boolean isHybridType(Species sp) {
        return sp.hybridType();
    }

    /** R81: vampires and werewolf types. Species wins over faction, so witches and siphoners are never prey. */
    private static boolean isPrey(BloodlineState s, BloodlineContext c) {
        return switch (s.species()) {
            case ORIGINAL, ORIGINAL_HYBRID, HYBRID, HERETIC, TRIBRID, AUGUSTINE -> true;
            case NONE -> c.faction() == BaseFaction.VAMPIRE || c.faction() == BaseFaction.WEREWOLF;
            default -> false;
        };
    }

    // ---- Originals and the hybrid transition ----

    private static Outcome immortality(BloodlineState s, BloodlineContext c) {
        if (!c.humanLike()) {
            return Outcome.refuse(s, "not_human_like");
        }
        if (c.faction() != BaseFaction.NONE) {
            return Outcome.refuse(s, "has_faction");
        }
        if (s.species() != Species.NONE) {
            return Outcome.refuse(s, "has_species");
        }
        if (s.magic().lineage()) {
            return Outcome.refuse(s, "has_vampire_lineage"); // an Original is the root of a line, one born of a line is not (R515)
        }
        if (c.maxOriginals() > 0 && c.originalsInWorld() >= c.maxOriginals()) {
            return Outcome.refuse(s, "original_cap");
        }
        return Outcome.of(to(s, Species.ORIGINAL, c).build(), Action.JOIN_VAMPIRE);
    }

    private static Outcome diedWithOriginalBlood(BloodlineState s, BloodlineContext c) {
        if (c.faction() != BaseFaction.WEREWOLF || s.inTransition() || isHybridType(s.species())) {
            return unchanged(s); // R45: a second dose does nothing
        }
        if (s.species() == Species.SIPHONER) {
            return Outcome.refuse(s, "siphoner_hybrid");
        }
        return Outcome.of(s.toBuilder().inTransition(true).unstable(false).transitionTicksLeft(c.transitionTicks())
                .pendingSire(c.bloodSource()).build());
    }

    private static Outcome doppelgangerBlood(BloodlineState s, BloodlineContext c) {
        if (!s.inTransition() || s.unstable()) {
            return unchanged(s);
        }
        boolean witch = s.witchLayer() || s.species() == Species.WITCH;
        BloodlineState.Builder b = to(s, witch ? Species.TRIBRID : Species.HYBRID, c).sire(s.pendingSire());
        return Outcome.of(clearTransition(b).build());
    }

    private static Outcome joinedVampire(BloodlineState s, BloodlineContext c) {
        return switch (s.species()) {
            case WITCH -> Outcome.of(to(s, Species.NONE, c).witchLayer(false).build());
            case SIPHONER -> Outcome.of(to(s, Species.HERETIC, c).build());
            default -> unchanged(s);
        };
    }

    // ---- Werewolf gene and the Rite of the Moon ----

    private static Outcome riteOfTheMoon(BloodlineState s, BloodlineContext c) {
        boolean gene = s.wolf().latentGene();
        if (s.species() == Species.ORIGINAL) { // R35: an Original hybrid needs the gene
            return gene
                    ? Outcome.of(to(s, Species.ORIGINAL_HYBRID, c).hybridCurseBound(false).wolf(born(s.wolf())).build(),
                            Action.LEAVE_FACTION, Action.JOIN_WEREWOLF)
                    : Outcome.refuse(s, "no_gene");
        }
        if (isHybridType(s.species())) {
            return s.hybridCurseBound() ? Outcome.of(s.toBuilder().hybridCurseBound(false).build()) : Outcome.refuse(s, "wolf_already_free");
        }
        return Outcome.refuse(s, gene ? "not_original" : "no_gene");
    }

    /** R24 (gene awakened by a kill, needs the gene) and R12/R35 (the lineage rite gives it): a bound hybrid. */
    private static Outcome awakenAsHybrid(BloodlineState s, BloodlineContext c, boolean needsGene) {
        Species target;
        if (s.species() == Species.ORIGINAL) {
            target = Species.ORIGINAL_HYBRID;
        } else if (s.species() == Species.HERETIC) {
            return Outcome.refuse(s, "siphoner_hybrid");
        } else if (s.species() == Species.AUGUSTINE) {
            return Outcome.refuse(s, "augustine_hybrid"); // Question 2: no Augustine hybrids
        } else if (s.species() == Species.NONE && c.faction() == BaseFaction.VAMPIRE) {
            target = Species.HYBRID;
        } else {
            return unchanged(s); // humans are PackRules' business
        }
        if (needsGene && !s.wolf().latentGene()) {
            return Outcome.refuse(s, "no_gene");
        }
        // The lineage rite is what gives the gene.
        WolfState wolf = born(s.wolf().toBuilder().geneRolled(true).latentGene(true).build());
        return Outcome.of(to(s, target, c).hybridCurseBound(true).wolf(wolf).build(),
                Action.LEAVE_FACTION, Action.JOIN_WEREWOLF);
    }

    /** R90: a hybrid made by an awakening counts as born. An existing lineage is kept. */
    private static WolfState born(WolfState w) {
        return w.lineage() == WolfState.Lineage.NONE
                ? w.toBuilder().lineage(WolfState.Lineage.BORN).rank(WolfState.Rank.OMEGA).build() : w;
    }

    // ---- Cures ----

    static boolean isOriginal(Species sp) {
        return sp == Species.ORIGINAL || sp == Species.ORIGINAL_HYBRID;
    }

    /** Cleansing Blood removes the vampire side (R22, R44, R71); the Silver Moon removes the werewolf side. */
    private static Outcome cure(BloodlineState s, BloodlineContext c, boolean silverMoon) {
        if (isOriginal(s.species())) {
            return Outcome.refuse(s, "original_cure"); // R34
        }
        return silverMoon ? silverMoon(s, c) : cleansingBlood(s, c);
    }

    /** Hybrid -> plain werewolf (NONE), tribrid -> witch, heretic -> siphoner; the sire bond goes with the layer. */
    private static Outcome cleansingBlood(BloodlineState s, BloodlineContext c) {
        return switch (s.species()) {
            case HYBRID -> Outcome.of(to(s, Species.NONE, c).sire(null).build());
            case TRIBRID -> Outcome.of(to(s, Species.WITCH, c).witchLayer(true).sire(null).build());
            case HERETIC -> Outcome.of(to(s, Species.SIPHONER, c).build(), Action.LEAVE_FACTION);
            case AUGUSTINE -> Outcome.of(humanAgain(becomeNone(s, c)).build(), Action.LEAVE_FACTION); // cured like a vampire (R200)
            case NONE, WITCH, SIPHONER -> c.faction() == BaseFaction.VAMPIRE
                    ? Outcome.of(humanAgain(s.toBuilder()).build(), Action.LEAVE_FACTION) : unchanged(s);
            default -> unchanged(s);
        };
    }

    /** Every success clears the wolf layer (the gene stays) and any transition. Hybrid-types become plain vampires. */
    private static Outcome silverMoon(BloodlineState s, BloodlineContext c) {
        return switch (s.species()) {
            case HYBRID -> Outcome.of(leaveWerewolf(s, to(s, Species.NONE, c)).build(), Action.LEAVE_FACTION, Action.JOIN_VAMPIRE);
            case TRIBRID -> Outcome.of(leaveWerewolf(s, to(s, Species.NONE, c).witchLayer(false)).build(), // R61
                    Action.LEAVE_FACTION, Action.JOIN_VAMPIRE);
            case NONE, WITCH, SIPHONER -> c.faction() == BaseFaction.WEREWOLF
                    ? Outcome.of(leaveWerewolf(s, s.toBuilder()).build(), Action.LEAVE_FACTION) : unchanged(s);
            default -> unchanged(s);
        };
    }

    private static Outcome drankTheCure(BloodlineState s, BloodlineContext c) {
        BloodlineState cured = humanAgain(becomeNone(s, c)).hunterCurse(false).siphonedPower(0).thirst(20)
                .wolf(clearedWolf(s.wolf())).build();
        boolean leaves = c.faction() == BaseFaction.VAMPIRE || c.faction() == BaseFaction.WEREWOLF
                || switch (s.species()) {
                    case ORIGINAL, ORIGINAL_HYBRID, HYBRID, TRIBRID, HERETIC, AUGUSTINE -> true;
                    default -> false;
                };
        return leaves ? Outcome.of(cured, Action.LEAVE_FACTION) : Outcome.of(cured);
    }

    /**
     * Any other way out of the base faction (command, Vampirism UI): the layer goes to match. {@code c.faction()}
     * is the faction being left; it is what tells a plain werewolf (or witch-werewolf) from a plain vampire.
     * A werewolf-based state also loses its wolf layer and any transition.
     */
    private static Outcome leftBaseFaction(BloodlineState s, BloodlineContext c) {
        return switch (s.species()) {
            case HERETIC -> Outcome.of(to(s, Species.SIPHONER, c).build());
            case TRIBRID -> Outcome.of(leaveWerewolf(s, to(s, Species.WITCH, c).witchLayer(true).sire(null)).build());
            case ORIGINAL, POTENTIAL, HUNTER_OF_THE_FIVE -> Outcome.of(becomeNone(s, c).build());
            case AUGUSTINE -> Outcome.of(humanAgain(becomeNone(s, c)).build());
            case ORIGINAL_HYBRID, HYBRID -> Outcome.of(leaveWerewolf(s, becomeNone(s, c)).build());
            case NONE, WITCH, SIPHONER -> switch (c.faction()) {
                case WEREWOLF -> Outcome.of(leaveWerewolf(s, s.toBuilder()).build());
                case VAMPIRE -> Outcome.of(humanAgain(s.toBuilder()).build());
                default -> unchanged(s);
            };
        };
    }

    // ---- Witches and siphoners ----

    private static Outcome ancestralCalling(BloodlineState s, BloodlineContext c, Species target) {
        if (!c.humanLike()) {
            return Outcome.refuse(s, "not_human_like");
        }
        if (c.faction() == BaseFaction.VAMPIRE) {
            return Outcome.refuse(s, "vampire_no_magic");
        }
        if (c.faction() == BaseFaction.HUNTER) {
            return Outcome.refuse(s, "has_faction");
        }
        if (s.species() != Species.NONE) {
            return Outcome.refuse(s, "has_species");
        }
        // R511: whoever the rite makes a witch or a siphoner now has the matching gene, known (a carrier already had it)
        MagicGenes magic = s.magic().with(target == Species.WITCH ? Genes.WITCH : Genes.SIPHONER, true).withRolled(true);
        BloodlineState made = to(s, target, c).witchLayer(target == Species.WITCH).magic(magic).build();
        return Outcome.of(Genes.reveal(made, target == Species.WITCH ? Genes.WITCH : Genes.SIPHONER));
    }

    // ---- Hunters of the Five ----

    private static Outcome riteOfTheFive(BloodlineState s, BloodlineContext c) {
        if (!c.humanLike()) {
            return Outcome.refuse(s, "not_human_like");
        }
        if (c.faction() != BaseFaction.HUNTER) {
            return Outcome.refuse(s, "not_hunter");
        }
        if (s.species() != Species.NONE && s.species() != Species.POTENTIAL) {
            return Outcome.refuse(s, "has_species");
        }
        if (c.fiveCount() >= c.maxFive()) {
            return Outcome.refuse(s, "five_full");
        }
        // The instinct timer (R84) starts now, otherwise a fresh mark would start out weakened.
        return Outcome.of(to(s, Species.HUNTER_OF_THE_FIVE, c).markKills(0).lastVampireKill(c.gameTime()).build());
    }

    private static Outcome chosenAsPotential(BloodlineState s, BloodlineContext c) {
        if (!c.humanLike()) {
            return Outcome.refuse(s, "not_human_like");
        }
        if (c.faction() != BaseFaction.HUNTER) {
            return Outcome.refuse(s, "not_hunter");
        }
        return s.species() == Species.NONE ? Outcome.of(to(s, Species.POTENTIAL, c).build()) : unchanged(s);
    }

    private static Outcome killedPrey(BloodlineState s, BloodlineContext c) {
        return switch (s.species()) {
            case HUNTER_OF_THE_FIVE -> Outcome.of(s.toBuilder().markKills(s.markKills() + 1).lastVampireKill(c.gameTime()).build());
            case POTENTIAL -> Outcome.of(to(s, Species.HUNTER_OF_THE_FIVE, c).markKills(1).lastVampireKill(c.gameTime()).build());
            default -> unchanged(s);
        };
    }
}
