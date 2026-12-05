package net.ofatech.supernaturalbloodlines.parts.species.group;

import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.ofatech.supernaturalbloodlines.core.group.GroupType;

/** Whether pack rules reach a group: it holds the pack type. Everybody fits a pack, so there is no member check. */
public final class PackScope {
    private PackScope() {
    }

    public static boolean isPack(ServerLevel level, UUID leader) {
        return Groups.typeSetOfGroup(level, leader).has(GroupType.PACK);
    }
}