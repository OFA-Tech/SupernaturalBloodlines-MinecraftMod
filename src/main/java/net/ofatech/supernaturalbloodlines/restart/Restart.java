package net.ofatech.supernaturalbloodlines.restart;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.restart.Scope;
import net.ofatech.supernaturalbloodlines.core.restart.Sealed;
import net.ofatech.supernaturalbloodlines.core.restart.SealedAccess;
import net.ofatech.supernaturalbloodlines.core.restart.SealedState;
import net.ofatech.supernaturalbloodlines.core.restart.UnsealRules;

/** The restart itself: seal, reset, and the later checks that bring sealed powers back. Server thread only. */
public final class Restart {
    private static final List<RestartSystem> SYSTEMS = new ArrayList<>();
    private static final Set<UUID> RESTARTING = new HashSet<>();
    private static final Set<UUID> MARKED = new LinkedHashSet<>();

    private Restart() {
    }

    static void install(RestartSystem s) {
        SYSTEMS.add(s);
    }

    /** For tests: forgets every installed system. */
    static void clearSystems() {
        SYSTEMS.clear();
    }

    /** Seals what the scope names, stores the record, then resets. */
    public static Report run(ServerPlayer p, Scope scope) {
        Report report = new Report();
        UUID id = p.getUUID();
        RESTARTING.add(id);
        try {
            List<Sealed> recorded = new ArrayList<>();
            for (RestartSystem s : SYSTEMS) {
                recorded.addAll(s.seal(p, scope));
            }
            SealedState st = SealedAccess.get(p);
            for (Sealed s : recorded) {
                st = st.with(s);
            }
            SealedAccess.set(p, st);
            report.sealed(recorded);
            for (RestartSystem s : SYSTEMS) {
                s.reset(p, scope, report);
            }
        } finally {
            RESTARTING.remove(id);
        }
        mark(p);
        return report;
    }

    /** At login: runs the restart queued for this player while they were away. Returns whether there was one. */
    public static boolean applyQueued(ServerPlayer p) {
        var queued = RestartQueue.get(p.server).take(p.getUUID());
        queued.ifPresent(scope -> {
            log("applying a queued " + scope.id() + " restart to " + p.getGameProfile().getName());
            p.sendSystemMessage(run(p, scope).line(p, scope));
        });
        return queued.isPresent();
    }

    /** Something that may unseal a power changed (race, level, state): look at the player on the next tick. */
    public static void mark(ServerPlayer p) {
        if (!SealedAccess.get(p).isEmpty()) {
            MARKED.add(p.getUUID());
        }
    }

    static void flush(MinecraftServer server) {
        if (MARKED.isEmpty()) {
            return;
        }
        List<UUID> ids = List.copyOf(MARKED);
        MARKED.clear();
        for (UUID id : ids) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) {
                check(p);
            }
        }
    }

    static UnsealRules.Facts facts(ServerPlayer p) {
        RestartSystem.Facts f = new RestartSystem.Facts();
        for (RestartSystem s : SYSTEMS) {
            s.facts(p, f);
        }
        return f.build();
    }

    /** Brings back every sealed power whose requirement is met now. Cheap when nothing is sealed. */
    public static int check(ServerPlayer p) {
        if (RESTARTING.contains(p.getUUID()) || SealedAccess.get(p).isEmpty()) {
            return 0;
        }
        int back = 0;
        for (Sealed s : UnsealRules.due(SealedAccess.get(p), facts(p))) {
            if (restore(p, s)) {
                back++;
            }
        }
        return back;
    }

    /** Brings one power back whatever it waits for (the admin's override and the check both end here). */
    static boolean restore(ServerPlayer p, Sealed s) {
        for (RestartSystem sys : SYSTEMS) {
            if (sys.handles(s.system())) {
                if (sys.restore(p, s)) {
                    SealedAccess.set(p, SealedAccess.get(p).without(s.system(), s.id()));
                    p.sendSystemMessage(Component.translatable("supernaturalbloodlines.restart.earned", s.id()));
                    return true;
                }
                return false;
            }
        }
        return false;
    }

    /** The admin's override: {@code idOrAll} is a sealed id or {@code all}. Returns how many came back. */
    static int unseal(ServerPlayer p, String idOrAll) {
        int back = 0;
        for (Sealed s : List.copyOf(SealedAccess.get(p).powers())) {
            if (("all".equals(idOrAll) || s.id().equals(idOrAll)) && restore(p, s)) {
                back++;
            }
        }
        return back;
    }

    static boolean isRestarting(ServerPlayer p) {
        return RESTARTING.contains(p.getUUID());
    }

    static void log(String what) {
        SupernaturalBloodlines.LOGGER.info("Restart: {}", what);
    }
}
