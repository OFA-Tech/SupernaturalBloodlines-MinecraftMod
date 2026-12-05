package net.ofatech.supernaturalbloodlines.parts.species.pack;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.werewolves.util.FormHelper;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.ofatech.supernaturalbloodlines.core.bloodline.PackRules;
import net.ofatech.supernaturalbloodlines.core.bloodline.TrialConfirmLedger;
import net.ofatech.supernaturalbloodlines.core.bloodline.TrialRules;
import net.ofatech.supernaturalbloodlines.core.moon.MoonRule;
import net.ofatech.supernaturalbloodlines.core.network.TrialWarnPayload;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.npc.NpcPackSpawner;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.VampirismSupernatural;
import net.ofatech.supernaturalbloodlines.shared.hub.profile.TrueAlphaWarning;

/**
 * The Alpha Trial (R147) without the rite: the gate, the warning and its answer, and the boss. The rite factory ({@code AlphaTrialRiteFactory}, the
 * species rites part) starts it; the hub notice and the confirm payload live here, so they work without Enchanted. Needs Werewolves.
 */
public final class AlphaTrials {
    /** The refusal and notice keys, with the rite's: {@code supernaturalbloodlines.trial.<key>}. */
    public static final String KEY = "supernaturalbloodlines.trial.";

    /** The warnings sent and answered; kept in memory. */
    public static final TrialConfirmLedger LEDGER = new TrialConfirmLedger();

    private static volatile Predicate<ServerPlayer> formOverride;
    private static volatile Predicate<ServerLevel> riteNeedsFullMoon = level -> true;

    private AlphaTrials() {}

    /** The species rites part installs how the loaded rite's own {@code requires_full_moon} is read; without it the rite's default (the full moon) holds. */
    public static void readFullMoonWith(Predicate<ServerLevel> reader) {
        riteNeedsFullMoon = reader;
    }

    /** For tests: a stand-in for "is in a beast form" (a test player cannot shift); null clears it. */
    @org.jetbrains.annotations.VisibleForTesting
    public static void overrideTransformed(Predicate<ServerPlayer> value) {
        formOverride = value;
    }

    /** The rite's own {@code requires_full_moon}, read back from the loaded rite (true when the rite is not loaded or its file does not say). */
    public static boolean needsFullMoon(ServerLevel level) {
        return riteNeedsFullMoon.test(level);
    }

    /** What Home says about {@code p}'s trial tonight: running, possible (the gate would let them begin in beast form), or nothing. */
    public static TrialRules.Notice noticeOf(ServerPlayer p) {
        return noticeOf(p, needsFullMoon(p.serverLevel()));
    }

    /** {@link #noticeOf(ServerPlayer)} for a rite that needs the full moon ({@code true}) or only a night. */
    public static TrialRules.Notice noticeOf(ServerPlayer p, boolean needsFullMoon) {
        var level = p.serverLevel();
        var wolf = PackAccess.wolf(p);
        TrialRules.Refusal refusal = TrialRules.gate(SpeciesConfig.trial().enabled(), wolf, VampirismSupernatural.isWerewolf(p),
                VampirismAPI.factionPlayerHandler(p).getCurrentLevel(), SpeciesConfig.trial().minLevel(),
                MoonRule.nightFor(needsFullMoon, level.dimensionType().hasFixedTime(), level.getMoonPhase(), level.getDayTime(), net.ofatech.supernaturalbloodlines.shared.moon.EclipseFeed.active(level.getServer())), true, false, false, false);
        return TrialRules.notice(() -> AlphaTrialBoss.running(level, p.getUUID()), refusal);
    }

    /** Whether a werewolf player is in a transformed form now (a beast, not the human shape). */
    public static boolean transformed(ServerPlayer p) {
        var pinned = formOverride;
        return pinned != null ? pinned.test(p) : FormHelper.getForm(p).isTransformed();
    }

    /**
     * Starts a trial for {@code p} at the circle at {@code centre}, or says why not. Returns the refusal key (null when the boss stands), and sends the
     * warning when that is what is missing. {@code needsFullMoon} is the rite file's {@code requires_full_moon}: false lets a server run the trial on any
     * night, but never in daylight.
     */
    public static String tryStart(ServerLevel level, BlockPos centre, ServerPlayer p, boolean transformed, boolean needsFullMoon) {
        long now = level.getGameTime();
        var wolf = PackAccess.wolf(p);
        TrialRules.Refusal refusal = TrialRules.gate(SpeciesConfig.trial().enabled(), wolf, VampirismSupernatural.isWerewolf(p),
                VampirismAPI.factionPlayerHandler(p).getCurrentLevel(), SpeciesConfig.trial().minLevel(),
                MoonRule.nightFor(needsFullMoon, level.dimensionType().hasFixedTime(), level.getMoonPhase(), level.getDayTime(), net.ofatech.supernaturalbloodlines.shared.moon.EclipseFeed.active(level.getServer())), transformed,
                AlphaTrialBoss.running(level, p.getUUID()), TrueAlphaWarning.applies(wolf.rank(), PackRules.pathOpen(wolf)), LEDGER.valid(p.getUUID(), now));
        switch (refusal) {
            case NONE -> {
            }
            case NEEDS_WARNING -> {
                boolean connected = !(p instanceof FakePlayer) && p.connection != null;
                // a client without the mod has no way to show the warning, so nothing is recorded: it could never be answered
                if (!TrialRules.canShowWarning(connected, connected && p.connection.hasChannel(TrialWarnPayload.TYPE))) {
                    return KEY + "warn_unavailable";
                }
                LEDGER.warn(p.getUUID(), now);
                if (connected) {
                    PacketDistributor.sendToPlayer(p, TrialWarnPayload.INSTANCE);
                }
                return KEY + "warn_sent";
            }
            default -> {
                return KEY + TrialRules.refusalKey(refusal, needsFullMoon);
            }
        }
        BlockPos spot = NpcPackSpawner.groundNear(level, centre.offset(5, 0, 0));
        if (spot == null) {
            spot = NpcPackSpawner.groundNear(level, centre.offset(-5, 0, 0));
        }
        if (spot == null || AlphaTrialBoss.spawn(level, spot, p) == null) {
            return KEY + "no_room";
        }
        LEDGER.consume(p.getUUID());
        p.sendSystemMessage(Component.translatable(KEY + "begins"));
        return null;
    }

    /**
     * The answer of the player's hub to the warning (the {@code TrialConfirmPayload}): believed only for a warning the server sent, and then the rite
     * may start for two minutes. A late or unknown answer is told so, in chat, because the hub is closed by then.
     * @return whether the answer was believed
     */
    public static boolean answer(ServerPlayer p) {
        if (LEDGER.confirm(p.getUUID(), p.level().getGameTime())) {
            p.sendSystemMessage(Component.translatable(KEY + "confirmed"));
            return true;
        }
        p.sendSystemMessage(Component.translatable(KEY + "warn_expired"));
        return false;
    }

    /** Players other than {@code caster} standing on the circle's centre block (or the block above it), who could be mistaken for the performer. */
    public static List<ServerPlayer> othersOnCentre(ServerLevel level, BlockPos centre, ServerPlayer caster) {
        return level.getEntitiesOfClass(ServerPlayer.class, new AABB(centre).expandTowards(0, 1, 0), p -> p != caster && p.isAlive() && !p.isSpectator());
    }
}
