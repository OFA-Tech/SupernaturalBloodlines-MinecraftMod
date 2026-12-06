package net.ofatech.supernaturalbloodlines.parts.species.group;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.core.group.JoinRules;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.group.GroupType;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypeSet;
import net.ofatech.supernaturalbloodlines.core.group.GroupTypes;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackCommand;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackIndex;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.VampirismSupernatural;

/** Who may lead a group: the one gate every invite, kick and alliance goes through (spec 3.2). */
public final class GroupGate {
    private GroupGate() {
    }

    public static GroupTypes.Fit fit(ServerPlayer p) {
        return new GroupTypes.Fit(alphaFit(p), VampirismSupernatural.isVampire(p),
                Groups.isMagicUser(BloodlineAccess.get(p).species()), Groups.isHunter(p));
    }

    /** A pack's leader is an active Alpha where Werewolves has Alphas; without it nobody can be one, and a hybrid-type leader (the kind that derives PACK) is fit (spec Q3). */
    private static boolean alphaFit(ServerPlayer p) {
        return !net.neoforged.fml.ModList.get().isLoaded("werewolves") || PackCommand.isActiveAlpha(p);
    }

    /**
     * Empty when allowed, else the refusal base ({@code not_fit}, {@code group_off}). A leader of a group that already has members
     * keeps leading it whatever they are now, except a pack, whose leader must still be an active Alpha as before.
     */
    public static Optional<String> canLead(ServerPlayer p) {
        UUID id = p.getUUID();
        PackIndex packs = PackIndex.get(p.serverLevel());
        boolean hasMembers = !packs.betasOf(id).isEmpty();
        GroupTypeSet set = hasMembers ? Groups.typeSetOfGroup(p.serverLevel(), id) : effective(Groups.deriveSet(p));
        if (hasMembers && set.ordered().stream().anyMatch(t -> t != GroupType.PACK)) {
            return Optional.empty();
        }
        if (!hasMembers && set.ordered().stream().noneMatch(Groups::enabled)) {
            return Optional.of("group_off");
        }
        if (!hasMembers && set.has(GroupType.COVEN) && shunned(p.server, id)) {
            if (!set.multi()) {
                return Optional.of("not_fit");
            }
            set = set.without(GroupType.COVEN);
        }        return GroupTypes.canFoundAny(set, fit(p), GroupsConfig.openFounding(), Groups::enabled) ? Optional.empty() : Optional.of("not_fit");
    }

    private static GroupTypeSet effective(GroupTypeSet derived) {
        return GroupsConfig.multiOn() ? derived : GroupTypeSet.single(derived.main());
    }

    /** The types of the group {@code leader} leads, or would found: the existing group's, else the set their own kinds give. */
    public static GroupTypeSet setOf(ServerPlayer leader) {
        ServerLevel level = leader.serverLevel();
        return GroupIndex.get(level).existingGroupOf(leader.getUUID()).isPresent() ? Groups.typeSetOfGroup(level, leader.getUUID()) : effective(Groups.deriveSet(leader));
    }

    /**
     * Whether the group {@code leader} leads takes the joiner and every member of theirs who is online: a pack takes every kind, a clan
     * vampire-like kinds, a coven witch-like kinds, a brotherhood humans and hunters, a mixed group anyone any of its types takes. A brought member
     * who is offline is judged by the release at their login.
     */
    public static boolean accepts(net.minecraft.server.MinecraftServer server, ServerPlayer leader, ServerPlayer joiner) {
        if (!GroupsConfig.joinRulesOn()) {
            return true;
        }
        ServerLevel level = leader.serverLevel();
        GroupTypeSet set = setOf(leader);
        java.util.List<GroupTypes.Leader> facts = new java.util.ArrayList<>();
        facts.add(Groups.facts(joiner));
        for (UUID id : PackIndex.get(level).betasOf(joiner.getUUID())) {
            ServerPlayer online = net.ofatech.supernaturalbloodlines.parts.species.sireline.SireCall.player(server, id);
            if (online != null) {
                facts.add(Groups.facts(online));
            }
        }
        return JoinRules.allFit(set, facts);
    }

    /** Whether a shunning still bars the player from every coven. */
    public static boolean shunned(net.minecraft.server.MinecraftServer server, UUID player) {
        return GroupIndex.get(server.overworld()).banUntil(net.ofatech.supernaturalbloodlines.parts.species.group.coven.CovenGovernance.SHUN_SCOPE, player) > PackIndex.now();
    }

    /** Whether the leader, or anybody they would bring into a coven, is still shunned. */
    public static boolean bringsShunned(net.minecraft.server.MinecraftServer server, UUID leader) {
        return shunned(server, leader) || PackIndex.get(server.overworld()).betasOf(leader).stream().anyMatch(id -> shunned(server, id));
    }

    /** Whether an exile from the group still bars the player (bans are kept by the group's id, so they follow the lead). */
    public static boolean exiled(net.minecraft.server.MinecraftServer server, UUID group, UUID player) {
        return net.ofatech.supernaturalbloodlines.core.group.clan.ExileRules.bars(GroupIndex.get(server.overworld()).banUntil(group.toString(), player), PackIndex.now());
    }

    /** Whether the joiner, or anybody they would bring along as their members, is still exiled from the group. */
    public static boolean bringsExiled(net.minecraft.server.MinecraftServer server, UUID joiner, UUID group) {
        return exiledAmong(server, joiner, group).isPresent();
    }

    /** The first person among the joiner and the members they would bring who is still exiled from the group, so the leader can be told who blocks it. */
    public static Optional<UUID> exiledAmong(net.minecraft.server.MinecraftServer server, UUID joiner, UUID group) {
        if (exiled(server, group, joiner)) {
            return Optional.of(joiner);
        }
        return PackIndex.get(server.overworld()).betasOf(joiner).stream().filter(id -> exiled(server, group, id)).findFirst();
    }

    /** Whether the group {@code leader} leads takes no new member now: every type of it is switched off (a pack is never off). */
    public static boolean closed(ServerPlayer leader) {
        return GroupIndex.get(leader.serverLevel()).existingGroupOf(leader.getUUID()).isPresent() && JoinRules.allOff(setOf(leader), Groups::enabled);
    }

    /** {@link #canLead}, the group still open, and room for one more member. */
    public static Optional<String> canInvite(ServerPlayer p) {
        Optional<String> lead = canLead(p);
        if (lead.isPresent()) {
            return lead;
        }
        if (closed(p)) {
            return Optional.of("group_off");
        }
        int max = GroupsConfig.maxMembers();
        return max > 0 && PackIndex.get(p.serverLevel()).betasOf(p.getUUID()).size() >= max ? Optional.of("full") : Optional.empty();
    }
}
