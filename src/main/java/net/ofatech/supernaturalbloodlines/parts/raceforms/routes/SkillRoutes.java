package net.ofatech.supernaturalbloodlines.parts.raceforms.routes;

import dev.architectury.event.EventResult;
import io.github.manasmods.manascore.skill.api.SkillAPI;
import io.github.manasmods.manascore.skill.api.SkillEvents;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FamilyTables;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FormService;

/**
 * Routes that open the human form while a skill is owned. Skills are read by id through ManasCore only, so an addon's skill (Kumodesu's
 * Humanification) is never loaded as a class and a skill of an absent mod is simply never held.
 */
public final class SkillRoutes {
    private SkillRoutes() {
    }

    /** The route skills the player holds, among those the loaded family files name. */
    public static Set<String> owned(ServerPlayer p) {
        Set<String> held = new HashSet<>();
        var skills = SkillAPI.getSkillsFrom(p);
        for (String id : FamilyTables.current().skillIds()) {
            ResourceLocation rl = ResourceLocation.tryParse(id);
            if (rl != null && skills.getSkill(rl).isPresent()) {
                held.add(id);
            }
        }
        return held;
    }

    /** Learning and forgetting fire before the change, so the player is looked at again on the next tick. */
    public static void register() {
        SkillEvents.UNLOCK_SKILL.register((instance, entity, message) -> later(entity));
        SkillEvents.REMOVE_SKILL.register((instance, entity, message) -> later(entity));
    }

    private static EventResult later(LivingEntity entity) {
        if (entity instanceof ServerPlayer p && p.server != null) {
            p.server.tell(new TickTask(p.server.getTickCount() + 1, () -> FormService.refresh(p)));
        }
        return EventResult.pass();
    }
}
