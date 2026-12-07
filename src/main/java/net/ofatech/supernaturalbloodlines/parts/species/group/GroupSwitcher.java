package net.ofatech.supernaturalbloodlines.parts.species.group;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import de.teamlapen.vampirism.api.event.PlayerFactionEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.group.GroupSwitch;
import net.ofatech.supernaturalbloodlines.core.group.GroupType;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypeSet;
import net.ofatech.supernaturalbloodlines.parts.species.group.coven.CovenText;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackIndex;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackMembers;
import net.ofatech.supernaturalbloodlines.parts.species.sireline.SireCall;

/**
 * A leader who changes kind changes the group's type (spec 3.4). Nobody is kicked and no row is deleted: what belongs to another
 * type is kept and hidden, and comes back with the type. Checked when the leader's kind changes, when the lead moves, at login and
 * every 200 ticks; an offline leader is never switched, their facts cannot be read.
 */
public final class GroupSwitcher {
    private static final int PERIOD = 200;
    private static final List<Consumer<Switched>> HOOKS = new CopyOnWriteArrayList<>();
    private static boolean registered;
    private static final java.util.Set<UUID> BLOCKED = new java.util.HashSet<>();

    /** What the type-specific plans cancel when a group changes type (a contest, a vote, a circle). */
    public record Switched(MinecraftServer server, UUID leader, UUID group, GroupType from, GroupType to, List<GroupType> lost, List<GroupType> gained) {
        /** A switch between two single types. */
        public Switched(MinecraftServer server, UUID leader, UUID group, GroupType from, GroupType to) {
            this(server, leader, group, from, to, from == to ? List.of() : List.of(from), from == to ? List.of() : List.of(to));
        }
    }

    private GroupSwitcher() {
    }

    public static void onSwitched(Consumer<Switched> hook) {
        HOOKS.add(hook);
    }

    public static synchronized void register() {
        if (registered) {
            return;
        }
        registered = true;
        BloodlineAccess.addListener((p, change) -> refreshAndPush(p));
        // joining or leaving the vampires or the hunters changes what a leader is without touching the bloodline state
        NeoForge.EVENT_BUS.addListener((PlayerFactionEvent.FactionLevelChanged e) -> {
            if (e.getPlayer().getPlayer() instanceof ServerPlayer p && !p.level().isClientSide) {
                refreshAndPush(p);
            }
        });
        PackIndex.onLeadershipMoved((old, next) -> {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            ServerPlayer leader = server == null ? null : SireCall.player(server, next);
            if (leader != null) {
                refresh(leader);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                refreshAndPush(p);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> {
            if (e.getServer().getTickCount() % PERIOD == 0) {
                sweep(e.getServer());
            }
        });
    }

    /** The wheel's Supernatural icon and the Groups tab read the pushed view, so a change of kind (or a login) sends it now, not at the next hub open. */
    private static void refreshAndPush(ServerPlayer p) {
        refresh(p);
        net.ofatech.supernaturalbloodlines.shared.supernatural.HubRequests.changed(p);
    }

    /** Every online leader, and the ranks of people who are in no group. */
    public static void sweep(MinecraftServer server) {
        PackIndex packs = PackIndex.get(server.overworld());
        for (UUID leader : List.copyOf(packs.leaders())) {
            ServerPlayer p = SireCall.player(server, leader);
            if (p != null) {
                refresh(p);
            }
        }
        GroupRelease.sweep(server);
        GroupIndex groups = GroupIndex.get(server.overworld());
        groups.prune(packs);
        groups.deepPrune(PackIndex.now(), GroupsConfig.channelRegenMinutes() * 60_000L);
        packs.deepPrune(PackIndex.now());
    }

    /** @return the switch made, empty when the group already holds the types its leader's kinds say (or the player leads nobody, or a legacy group only adopted its set) */
    public static Optional<GroupSwitch.SetSwitch> refresh(ServerPlayer leader) {
        PackIndex packs = PackIndex.get(leader.serverLevel());
        UUID id = leader.getUUID();
        if (!packs.isLeader(id) || packs.betasOf(id).isEmpty()) {
            return Optional.empty();
        }
        GroupIndex groups = GroupIndex.get(leader.serverLevel());
        boolean multi = GroupsConfig.multiOn();
        GroupTypeSet derived = multi ? Groups.deriveSet(leader) : GroupTypeSet.single(Groups.derive(leader));
        long now = PackIndex.now();
        Optional<UUID> existing = groups.existingGroupOf(id);
        if (existing.isEmpty()) {
            UUID group = groups.ensure(id, derived.main(), now);
            if (multi && derived.multi()) {
                groups.setTypes(group, derived, now);
            }
            return Optional.empty();
        }
        UUID group = existing.get();
        Optional<GroupTypeSet> stored = groups.rawTypeSet(group);
        GroupTypeSet before = multi ? stored.orElseGet(() -> GroupTypeSet.single(groups.typeOf(group))) : GroupTypeSet.single(groups.typeOf(group));
        if (derived.has(GroupType.COVEN) && !before.has(GroupType.COVEN) && GroupGate.bringsShunned(leader.server, id)) {
            // told once until the block clears; nobody is named; a group that has other types keeps them meanwhile
            if (BLOCKED.add(id)) {
                PackMembers.tell(leader.server, id, CovenText.key("switch_blocked"), "");
            }
            if (!derived.multi()) {
                return Optional.empty();
            }
            derived = derived.without(GroupType.COVEN);
        } else {
            BLOCKED.remove(id);
        }
        Optional<GroupSwitch.SetSwitch> plan = GroupSwitch.plan(before, derived);
        if (plan.isEmpty()) {
            return plan;
        }
        if (!multi) {
            groups.setMain(group, derived.main(), now);
        } else {
            groups.setTypes(group, derived, now);
        }
        boolean adoption = multi && stored.isEmpty() && !plan.get().mainChanged() && plan.get().lost().isEmpty();
        if (adoption) {
            return Optional.empty();
        }
        MinecraftServer server = leader.server;
        // the notice names the new set; one type keeps the per-type key, so a single-type switch reads as it always did
        String key = derived.multi() ? GroupText.typesKey(derived) : GroupText.key(derived.main(), "type_changed");
        PackMembers.tell(server, id, key, "");
        for (UUID member : packs.betasOf(id)) {
            PackMembers.tell(server, member, key, "");
        }
        GroupSwitch.SetSwitch s = plan.get();
        HOOKS.forEach(h -> h.accept(new Switched(server, id, group, s.before().main(), s.after().main(), s.lost(), s.gained())));
        return plan;
    }
}
