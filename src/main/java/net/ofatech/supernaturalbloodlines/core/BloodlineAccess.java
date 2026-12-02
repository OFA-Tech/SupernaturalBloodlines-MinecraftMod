package net.ofatech.supernaturalbloodlines.core;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineContext;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineEvent;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineRules;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.Outcome;
import net.ofatech.supernaturalbloodlines.core.network.BloodlineSyncPayload;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;

/** The one door to a player's bloodline state: read it, change it (synced), and listen for species, lineage and rank changes. */
public final class BloodlineAccess {
    public record BloodlineChange(BloodlineState before, BloodlineState after) {
    }

    static final int MAX_DRAINED = 16;

    private static final String GUARD_KEY = "core:bloodline_listeners";

    private static final List<BiConsumer<ServerPlayer, BloodlineChange>> LISTENERS = new CopyOnWriteArrayList<>();
    private static final List<BiConsumer<ServerPlayer, BloodlineChange>> DISCOVERY_LISTENERS = new CopyOnWriteArrayList<>();
    // changes made by listeners while a player's fan-out is running; only exists during the outer call
    private static final ThreadLocal<Map<UUID, Deque<BloodlineChange>>> PENDING = ThreadLocal.withInitial(HashMap::new);

    private static volatile BiConsumer<ServerPlayer, BloodlineSyncPayload> sendSpy;
    private static volatile BiConsumer<ServerPlayer, BloodlineSyncPayload> othersSpy;

    private BloodlineAccess() {
    }

    /** For tests: sees the sync {@link #set} decides to send to the subject's trackers (with the subject), whether or not anyone tracks them; null clears it. */
    @org.jetbrains.annotations.VisibleForTesting
    public static void overrideOthersSpy(BiConsumer<ServerPlayer, BloodlineSyncPayload> value) {
        othersSpy = value;
    }

    /** For tests: sees every sync {@link #set} sends to the subject, whether or not they can receive it (a fake player cannot); null clears it. */
    @org.jetbrains.annotations.VisibleForTesting
    public static void overrideSendSpy(BiConsumer<ServerPlayer, BloodlineSyncPayload> value) {
        sendSpy = value;
    }

    public static BloodlineState get(Player p) {
        return p.getData(ModAttachments.BLOODLINE);
    }

    public static void set(ServerPlayer p, BloodlineState s) {
        BloodlineState before = get(p);
        // A packet must not tell a modified client that something it is never shown has changed (the hidden Ripper state): when the state changed but
        // what a client is shown did not, nothing is sent. A state set again unchanged still sends, as it always did (a caller may rely on the resend).
        boolean same = before.equals(s);
        BloodlineState ownBefore = same ? null : ownView(p, before); // the sparks count is read from the live state, so before it changes
        p.setData(ModAttachments.BLOODLINE, s);
        bumpVersion();
        BloodlineState ownAfter = ownView(p, s);
        // the spark count is read live, outside the state: when it moved since this player was last told, this send carries it, hidden change or not
        if (same || !ownAfter.equals(ownBefore) || !Integer.valueOf(liveSparks(p)).equals(sentSparks.get(p.getUUID()))) {
            sentSparks.put(p.getUUID(), liveSparks(p));
            BloodlineSyncPayload own = new BloodlineSyncPayload(p.getId(), ownAfter);
            BiConsumer<ServerPlayer, BloodlineSyncPayload> spy = sendSpy;
            if (spy != null) {
                spy.accept(p, own);
            }
            // fake/mock players have no connection channel; sending to them would throw
            if (canReceive(p)) {
                PacketDistributor.sendToPlayer(p, own);
            }
        }
        BloodlineState othersAfter = clientView(s, false);
        if (same || !othersAfter.equals(clientView(before, false))) {
            // one send per tracker, so a fake tracker cannot stop the real ones
            BloodlineSyncPayload others = new BloodlineSyncPayload(p.getId(), othersAfter);
            BiConsumer<ServerPlayer, BloodlineSyncPayload> othersSeen = othersSpy;
            if (othersSeen != null) {
                othersSeen.accept(p, others);
            }
            for (ServerPlayer tracker : ((ServerLevel) p.level()).getChunkSource().chunkMap.getPlayersWatching(p)) {
                if (tracker != p && canReceive(tracker)) {
                    PacketDistributor.sendToPlayer(tracker, others);
                }
            }
        }
        notifyListeners(LISTENERS, p, p.getUUID(), before, s);
        notifyDiscovery(p, before, s);
    }

    /** A gene newly revealed or a line newly known: a discovery. The main listeners skip such changes, so these have a list of their own. */
    private static void notifyDiscovery(ServerPlayer p, BloodlineState before, BloodlineState after) {
        if (DISCOVERY_LISTENERS.isEmpty() || before.revealedGenes().containsAll(after.revealedGenes())
                && (after.knownLine() == null || after.knownLine().equals(before.knownLine()))) {
            return;
        }
        BloodlineChange change = new BloodlineChange(before, after);
        for (BiConsumer<ServerPlayer, BloodlineChange> l : DISCOVERY_LISTENERS) {
            try {
                l.accept(p, change);
            } catch (RuntimeException e) {
                SupernaturalBloodlines.LOGGER.error("Bloodline discovery listener failed", e);
            }
        }
    }

    /**
     * Puts back an earlier state (a rollback). The Tensura layer's tracking is not part of what is rolled back: the listeners
     * run while the state is being changed and may grant or forget skills, so an old {@code layerSkills} would point at
     * skills the player no longer has. The current one is kept. Use this, not {@code set(p, before)}, for every rollback.
     */
    public static void restore(ServerPlayer p, BloodlineState before) {
        set(p, before.withTrackingOf(get(p)));
    }

    /** Applies the rules and stores the result. Faction actions in the Outcome are left to the parts. */
    public static Outcome applyEvent(ServerPlayer p, BloodlineEvent e, BloodlineContext c) {
        Outcome out = BloodlineRules.apply(get(p), e, c);
        if (!out.state().equals(get(p))) {
            set(p, out.state());
        }
        return out;
    }

    /**
     * What a client may know: an undiscovered gene stays on the server (see {@link Genes}), and only the subject sees their own sire.
     * Build every payload through this, so a new send path cannot leak.
     */
    public static BloodlineState clientView(BloodlineState s, boolean viewerIsSubject) {
        return clientView(s, viewerIsSubject, genesAlwaysVisible.getAsBoolean());
    }

    /** {@link #clientView(BloodlineState, boolean)} with the {@code gene_visibility} setting given: {@code alwaysVisible} = {@code always}, else {@code discovered}. */
    public static BloodlineState clientView(BloodlineState s, boolean viewerIsSubject, boolean alwaysVisible) {
        // the layer's tracking is server business (which skills this mod granted), not something to send out
        BloodlineState stripped = Genes.forClient(s.withTrackingOf(BloodlineState.NONE), viewerIsSubject, alwaysVisible);
        BloodlineState.Builder b = stripped.toBuilder().pendingSire(null).vampireBloodUntil(0).knownLine(null)
                .ripper(net.ofatech.supernaturalbloodlines.core.bloodline.RipperState.NONE); // the Ripper gene is told to its owner in chat, never in data
        if (!viewerIsSubject || hidesSire(s)) {
            b.sire(null);
        }
        return b.build();
    }

    /** A sire who is an NPC Original the subject has not discovered stays on the server: the client would name him from the UUID. */
    private static boolean hidesSire(BloodlineState s) {
        return s.sire() != null && net.ofatech.supernaturalbloodlines.core.bloodline.NpcOriginal.byUuid(s.sire()).isPresent()
                && !net.ofatech.supernaturalbloodlines.core.bloodline.LineRules.showsRoot(s.knownLine(), s.sire(), originalsAlwaysVisible.getAsBoolean());
    }

    private static volatile BooleanSupplier originalsAlwaysVisible = () -> false;

    /** The species part tells the core whether {@code original_visibility} is {@code always}. */
    public static void useOriginalVisibility(BooleanSupplier always) {
        originalsAlwaysVisible = always;
    }

    private static volatile BooleanSupplier genesAlwaysVisible = () -> false;

    /** The species part tells the core whether {@code gene_visibility} is {@code always}; without it (or with the part off) genes stay secret until discovered. */
    public static void useGeneVisibility(BooleanSupplier always) {
        genesAlwaysVisible = always;
    }

    // Cache invalidation: monotonically increasing counter changed on every meaningful bloodline mutation
    private static volatile long version = 0;

    /** Returns the current bloodline version. Callers can skip rebuild if their cached version matches. */
    public static long version(Player p) {
        return version;
    }

    private static void bumpVersion() {
        version++;
    }

    /** Marks these genes as discovered by {@code p} (synced); nothing changes, and nothing is sent, when they already were. */
    public static void reveal(ServerPlayer p, String... genes) {
        BloodlineState s = get(p);
        BloodlineState revealed = Genes.reveal(s, genes);
        if (revealed != s) {
            set(p, revealed);
        }
    }

    private static volatile java.util.function.ToIntFunction<ServerPlayer> ownSparks = null;

    /** The species part tells the core how many sparks the server counts for a player (a True Alpha holds the full count), so their own client shows the same. */
    public static void useOwnSparks(java.util.function.ToIntFunction<ServerPlayer> count) {
        ownSparks = count;
    }

    /** What the player's own client is told: their state with the sparks the server counts in the wolf layer (the client does not know the cap). */
    public static BloodlineState ownView(ServerPlayer p, BloodlineState s) {
        BloodlineState view = clientView(s, true);
        java.util.function.ToIntFunction<ServerPlayer> count = ownSparks;
        if (count == null) {
            return view;
        }
        int n = Math.max(1, count.applyAsInt(p));
        return n == view.wolf().sparks() ? view : view.toBuilder().wolf(view.wolf().toBuilder().sparks(n).build()).build();
    }

    public static void addListener(BiConsumer<ServerPlayer, BloodlineChange> l) {
        LISTENERS.add(l);
    }

    /** Hears every change that reveals a gene or makes a line known to the player, and only those. */
    public static void addDiscoveryListener(BiConsumer<ServerPlayer, BloodlineChange> l) {
        DISCOVERY_LISTENERS.add(l);
    }

    /** The spark count each player's client was last told (a live number outside the state), so a change that carries nothing else still carries a count that moved. */
    private static final java.util.Map<UUID, Integer> sentSparks = new java.util.concurrent.ConcurrentHashMap<>();

    private static int liveSparks(ServerPlayer p) {
        java.util.function.ToIntFunction<ServerPlayer> count = ownSparks;
        return count == null ? -1 : Math.max(1, count.applyAsInt(p));
    }

    /** The player left: forget what they were told. */
    public static void forgetSent(UUID id) {
        sentSparks.remove(id);
    }

    public static void syncToSelf(ServerPlayer p) {
        sendTo(p, p);
    }

    /** Sends {@code subject}'s state to {@code to}. */
    public static void sendTo(ServerPlayer to, Player subject) {
        if (to == subject) {
            sentSparks.put(to.getUUID(), liveSparks(to));
        }
        if (canReceive(to)) {
            PacketDistributor.sendToPlayer(to, new BloodlineSyncPayload(subject.getId(), to == subject ? ownView(to, get(subject)) : clientView(get(subject), false)));
        }
    }

    // Mock/fake players and clients without the mod have no channel for the payload; sending would throw.
    private static boolean canReceive(ServerPlayer p) {
        return !(p instanceof FakePlayer) && p.connection != null && p.connection.hasChannel(BloodlineSyncPayload.TYPE);
    }

    /**
     * Listeners hear about changes of species, the hybrid curse (bound or not: the pack's moon gift follows it), wolf lineage, wolf rank, the innocent-kill flag (the eye colour), the sire (the sireline index follows it) or the
     * hunter's mark kills only (they scale the mark's perks, so a debug event or command must reach them too), not
     * about thirst ticks, granted
     * skills and the like. A change made by a
     * listener is queued, not fanned out in place: the outer call finishes the current change for every
     * listener, then drains the queue in order, so each listener sees every change and the last one is final.
     * At most {@link #MAX_DRAINED} queued changes are drained per outer call (listeners that flip forever);
     * the state is already stored, so only the extra notifications are dropped.
     * A throwing listener is logged and does not stop the others.
     */
    static <P> void notifyListeners(List<BiConsumer<P, BloodlineChange>> listeners, P player, UUID playerId,
                                    BloodlineState before, BloodlineState after) {
        if (before.species() == after.species() && before.hybridCurseBound() == after.hybridCurseBound() && before.wolf().lineage() == after.wolf().lineage()
                && before.wolf().rank() == after.wolf().rank() && before.wolf().killedInnocent() == after.wolf().killedInnocent()
                && before.wolf().sparks() == after.wolf().sparks()
                && before.markKills() == after.markKills()
                && before.ghoul() == after.ghoul() && before.inTurning() == after.inTurning()
                && Objects.equals(before.sire(), after.sire()) && before.bondBroken() == after.bondBroken()
                && Objects.equals(before.wolf().packAlpha(), after.wolf().packAlpha())) {
            return;
        }
        BloodlineChange change = new BloodlineChange(before, after);
        boolean outer = ReentrancyGuard.run(playerId, GUARD_KEY, () -> {
            Deque<BloodlineChange> queue = new ArrayDeque<>();
            PENDING.get().put(playerId, queue);
            try {
                deliver(listeners, player, change);
                int drained = 0;
                while (!queue.isEmpty()) {
                    if (drained++ >= MAX_DRAINED) {
                        SupernaturalBloodlines.LOGGER.error(
                                "Bloodline listeners keep changing the species of {}; dropped {} queued notifications",
                                playerId, queue.size());
                        break;
                    }
                    deliver(listeners, player, queue.poll());
                }
            } finally {
                PENDING.get().remove(playerId);
            }
        });
        if (!outer) {
            PENDING.get().get(playerId).add(change);
        }
    }

    private static <P> void deliver(List<BiConsumer<P, BloodlineChange>> listeners, P player, BloodlineChange change) {
        for (BiConsumer<P, BloodlineChange> l : listeners) {
            try {
                l.accept(player, change);
            } catch (RuntimeException e) {
                SupernaturalBloodlines.LOGGER.error("Bloodline listener failed", e);
            }
        }
    }
}
