package net.ofatech.supernaturalbloodlines.parts.species.group.coven;

import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.core.group.GroupType;
import net.ofatech.supernaturalbloodlines.parts.species.group.Groups;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackIndex;
import net.ofatech.supernaturalbloodlines.parts.species.sireline.SireCall;
import org.jetbrains.annotations.Nullable;

/** The one place that decides whether coven rules reach a group and a member: the group holds the coven type, and the member is witch-like. */
public final class CovenScope {
    private CovenScope() {
    }

    /** Whether the group led by {@code leader} holds the coven type. */
    public static boolean isCoven(ServerLevel level, UUID leader) {
        return Groups.typeSetOfGroup(level, leader).has(GroupType.COVEN);
    }

    /** Whether this player personally fits a coven: a witch, a siphoner, a heretic or a tribrid. */
    public static boolean fits(ServerPlayer p) {
        return Groups.fitsSet(p).has(GroupType.COVEN);
    }

    /** Whether a member may hold an Elder seat: they fit when they can be read (an offline member is read again when they are next on). */
    public static boolean mayBeElder(ServerLevel level, UUID id) {
        ServerPlayer online = SireCall.player(level.getServer(), id);
        return online == null || fits(online);
    }

    /** The leader of the coven {@code player} leads or belongs to; null when they are in no group or in one with no coven type. */
    @Nullable
    public static UUID of(ServerLevel level, UUID player) {
        PackIndex packs = PackIndex.get(level);
        if (!packs.inPack(player)) {
            return null;
        }
        UUID leader = packs.leaderOf(player);
        return isCoven(level, leader) ? leader : null;
    }

    /** Coven perks are on, the group holds a coven and this member fits it. */
    public static boolean appliesTo(ServerLevel level, UUID leader, ServerPlayer member) {
        return net.ofatech.supernaturalbloodlines.parts.species.group.GroupsConfig.covensEnabled() && net.ofatech.supernaturalbloodlines.parts.species.group.GroupsConfig.groupsEnabled()
                && isCoven(level, leader) && fits(member);
    }
}