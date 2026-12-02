package net.ofatech.supernaturalbloodlines.parts.species.ripper;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.event.PlayerFactionEvent;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.RipperRules;
import net.ofatech.supernaturalbloodlines.core.bloodline.RipperState;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;

/**
 * When the Ripper gene is rolled (R390) and when it is put to sleep (R396). {@link #recheck} is the one entry point: it runs after a change of
 * species, Ghoul flag, turning or sire, at login, and after a faction change. Every trigger but the login is deferred to the end of the tick, so the
 * sire a turning or an infection writes in the same event is already there. Nothing runs while {@code ripper_enabled} is off, so a saved gene stays as it was.
 */
public final class RipperLifecycle {
    private static final DoubleSupplier RANDOM = () -> ThreadLocalRandom.current().nextDouble();
    /** What {@link #resetRoll} returns to: the random roll, or (a GameTest server) one that never passes. */
    private static volatile DoubleSupplier base = RANDOM;
    private static volatile DoubleSupplier roll = RANDOM;
    private static volatile Double baseOverride;
    private static volatile Double sireOverride;
    /** Players to check at the end of this tick; server thread only. */
    private static final Set<ServerPlayer> WAITING = new LinkedHashSet<>();

    private RipperLifecycle() {
    }

    public static void register() {
        BloodlineAccess.addListener((p, change) -> later(p));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                recheck(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerFactionEvent.FactionLevelChanged e) -> {
            if (e.getPlayer().getPlayer() instanceof ServerPlayer p) {
                later(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> drain());
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> WAITING.remove(e.getEntity()));
    }

    /** Every trigger but the login waits for the end of the tick: a sire written in the same event (a turning, an infection) must be there when the roll is made. */
    private static void later(ServerPlayer p) {
        WAITING.add(p);
    }

    private static void drain() {
        if (WAITING.isEmpty()) {
            return;
        }
        List<ServerPlayer> now = new ArrayList<>(WAITING);
        WAITING.clear();
        for (ServerPlayer p : now) {
            if (!p.isRemoved()) {
                recheck(p);
            }
        }
    }

    /** For tests: makes the roll deterministic (a value in [0, 1)). */
    public static void useRoll(DoubleSupplier forced) {
        roll = forced;
    }

    /** For tests: the chances a roll uses, instead of the settings; null for the settings. */
    @org.jetbrains.annotations.VisibleForTesting
    public static void useChances(Double baseChance, Double sireChance) {
        baseOverride = baseChance;
        sireOverride = sireChance;
    }

    /** For tests: the roll that would be made now. */
    @org.jetbrains.annotations.VisibleForTesting
    public static double rollNow() {
        return roll.getAsDouble();
    }

    public static void resetRoll() {
        roll = base;
    }

    /** A GameTest server only: no roll passes, so chance never makes a Ripper in a test that did not ask for one. The one place that says so. */
    public static void neverRoll() {
        base = () -> 1.0;
        roll = base;
    }

    public static boolean isCarrier(ServerPlayer p) {
        BloodlineState s = BloodlineAccess.get(p);
        return RipperRules.canCarry(s.species(), VampirismAPI.factionPlayerHandler(p).getCurrentFaction() == VReference.VAMPIRE_FACTION,
                s.ghoul(), s.inTurning());
    }

    /** Rolls once the first time someone is a carrier; puts the gene to sleep when they stop being one; keeps {@link RipperIndex} right. */
    public static void recheck(ServerPlayer p) {
        if (!SpeciesConfig.ripperEnabled()) {
            return;
        }
        BloodlineState s = BloodlineAccess.get(p);
        RipperState r = s.ripper();
        boolean carrier = isCarrier(p);
        if (carrier && !r.rolled()) {
            boolean sireIsRipper = RipperIndex.get(p.server).has(s.sire());
            r = r.withRolled(true).withGene(RipperRules.passesRoll(roll.getAsDouble(), sireIsRipper,
                    baseOverride != null ? baseOverride : SpeciesConfig.ripperBaseChance(),
                    sireOverride != null ? sireOverride : SpeciesConfig.ripperSireChance()));
        } else if (!carrier && (r.awake() || r.animalSince() > 0)) {
            r = RipperRules.leftCarrier(r);
        }
        if (!r.equals(s.ripper())) {
            BloodlineAccess.set(p, s.toBuilder().ripper(r).build());
        }
        RipperIndex.get(p.server).set(p.getUUID(), carrier && r.gene());
    }
}
