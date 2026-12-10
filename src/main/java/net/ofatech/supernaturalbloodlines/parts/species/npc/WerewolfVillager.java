package net.ofatech.supernaturalbloodlines.parts.species.npc;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.Level;

/**
 * A villager an Alpha's bite turned (owner 2026-12-10): still a villager, with its trades, profession and level, drawn with glowing yellow werewolf eyes. Its
 * blood is a werewolf's (in {@code werewolf_blooded}, so laced with vervain). Links no other mod.
 */
public final class WerewolfVillager extends Villager {
    public WerewolfVillager(EntityType<? extends Villager> type, Level level) {
        super(type, level);
    }
}
