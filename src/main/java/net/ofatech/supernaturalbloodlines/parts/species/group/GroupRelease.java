package net.ofatech.supernaturalbloodlines.parts.species.group;

import de.teamlapen.vampirism.api.event.PlayerFactionEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypeSet;
import net.ofatech.supernaturalbloodlines.core.group.ReleaseRules;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackIndex;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackMembers;
import net.ofatech.supernaturalbloodlines.parts.species.pack.party.PartyLink;
import net.ofatech.supernaturalbloodlines.parts.species.sireline.SireCall;
import net.ofatech.supernaturalbloodlines.shared.supernatural.HubRequests;

/**
 * A member who fits none of the group's types for {@code release_grace_seconds} is removed, with one notice to them, no ban, and nothing said to
 * anyone else (R334). The clocks are in memory: a restart starts the grace again. Only online members can be read; an offline member is judged at login.
 */
public final class GroupRelease {
    private static final Map<UUID, Long> UNFIT_SINCE = new ConcurrentHashMap<>();
    private static boolean registered;

    private GroupRelease() {
    }

    public static synchronized void register() {
        if (registered) {
            return;
        }
        registered = true;
        BloodlineAccess.addListener((p, change) -> check(p));
        NeoForge.EVENT_BUS.addListener((PlayerFactionEvent.FactionLevelChanged e) -> {
            if (e.getPlayer().getPlayer() instanceof ServerPlayer p && !p.level().isClientSide) {
                check(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                check(p);
            }
        });
        GroupSwitcher.onSwitched(s -> group(s.server(), s.leader()));
    }

    /** The cheapest tests first: a player in no group, or in a group with a pack, is never read. */
    public static void check(ServerPlayer member) {
        if (!GroupsConfig.releaseOn()) {
            return;
        }
        PackIndex packs = PackIndex.get(member.serverLevel());
        if (!packs.inPack(member.getUUID())) {
            UNFIT_SINCE.remove(member.getUUID());
            return;
        }
        UUID leader = packs.leaderOf(member.getUUID());
        if (!leader.equals(member.getUUID())) {
            group(member.server, leader);
        }
    }

    /** Judges every member of one group, from the clocks and the facts that can be read now. */
    public static void group(MinecraftServer server, UUID leader) {
        ServerLevel level = server.overworld();
        if (!GroupsConfig.releaseOn()) {
            UNFIT_SINCE.clear();
            return;
        }
        PackIndex packs = PackIndex.get(level);
        if (!packs.isLeader(leader)) {
            return;
        }
        GroupTypeSet effective = Groups.typeSetOfGroup(level, leader);
        List<UUID> ids = packs.betasOf(leader);
        if (effective.has(net.ofatech.supernaturalbloodlines.core.group.GroupType.PACK)) {
            ids.forEach(UNFIT_SINCE::remove);
            return;
        }
        List<ReleaseRules.Member> members = new ArrayList<>();
        Map<UUID, Long> clocks = new HashMap<>();
        for (UUID id : ids) {
            ServerPlayer online = SireCall.player(server, id);
            members.add(new ReleaseRules.Member(id, online != null, false, online == null ? null : Groups.facts(online)));
            Long since = UNFIT_SINCE.get(id);
            if (since != null) {
                clocks.put(id, since);
            }
        }
        ReleaseRules.Result r = ReleaseRules.plan(effective, members, PackIndex.now(), clocks, GroupsConfig.releaseGraceSeconds() * 1000L);
        ids.forEach(UNFIT_SINCE::remove);
        UNFIT_SINCE.putAll(r.unfitSince());
        String key = GroupText.key(effective.main(), "released");
        for (UUID id : r.release()) {
            try {
                if (PackMembers.remove(server, id, key, "")) {
                    UNFIT_SINCE.remove(id);
                    PartyLink.sync(server, leader, true);
                    ServerPlayer gone = SireCall.player(server, id);
                    if (gone != null) {
                        HubRequests.changed(gone);
                    }
                }
            } catch (RuntimeException e) {
                net.ofatech.supernaturalbloodlines.SupernaturalBloodlines.LOGGER.warn("Releasing a member who fits no type of the group failed: {}", e.toString());
            }
        }
    }

    /** Every group: online members are judged, and the clocks of people who left their group are dropped. */
    public static void sweep(MinecraftServer server) {
        if (!GroupsConfig.releaseOn()) {
            UNFIT_SINCE.clear();
            return;
        }
        PackIndex packs = PackIndex.get(server.overworld());
        for (UUID leader : List.copyOf(packs.leaders())) {
            group(server, leader);
        }
        UNFIT_SINCE.keySet().removeIf(id -> !packs.inPack(id));
    }

    /** For tests: forget every clock. */
    public static void reset() {
        UNFIT_SINCE.clear();
    }
}
