package net.ofatech.supernaturalbloodlines.parts.speciesrites.circle;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcBond;
import net.ofatech.supernaturalbloodlines.core.group.circle.CircleNpcs;
import net.ofatech.supernaturalbloodlines.parts.species.group.GroupsConfig;
import net.ofatech.supernaturalbloodlines.parts.species.npc.CovenNpcs;
import net.ofatech.supernaturalbloodlines.parts.species.npc.NpcMembers;

/** Finds the coven subordinates standing in the circle at a chalk: one entity query over the circle's box, read-only. */
public final class CircleNpcSites {
    private CircleNpcSites() {
    }

    /** How many count for a circle whose paying members are {@code owners}; 0 when the switches are off. */
    public static int count(ServerLevel level, BlockPos chalk, Set<UUID> owners) {
        return pick(level, chalk, owners).size();
    }

    public static List<UUID> pick(ServerLevel level, BlockPos chalk, Set<UUID> owners) {
        if (!GroupsConfig.circleNpcsOn() || owners.size() < 2) {
            return List.of();
        }
        double r = CircleSites.RADIUS;
        AABB box = new AABB(chalk.getX() + 0.5 - r, chalk.getY() - CircleSites.HEIGHT, chalk.getZ() + 0.5 - r, chalk.getX() + 0.5 + r, chalk.getY() + 1 + CircleSites.HEIGHT, chalk.getZ() + 0.5 + r);
        List<CircleNpcs.Owned> found = new ArrayList<>();
        for (Mob m : level.getEntitiesOfClass(Mob.class, box, e -> e.isAlive() && CircleSites.inside(chalk, e))) {
            NpcBond bond = NpcMembers.bondOf(m).filter(b -> b.source() == NpcBond.Source.TENSURA && owners.contains(b.owner())).orElse(null);
            if (bond != null && CovenNpcs.isWitchLike(m)) {
                double dx = m.getX() - (chalk.getX() + 0.5);
                double dz = m.getZ() - (chalk.getZ() + 0.5);
                found.add(new CircleNpcs.Owned(bond.owner(), m.getUUID(), dx * dx + dz * dz));
            }
        }
        return CircleNpcs.pick(owners.size(), GroupsConfig.circleNpcsPerMember(), found);
    }
}