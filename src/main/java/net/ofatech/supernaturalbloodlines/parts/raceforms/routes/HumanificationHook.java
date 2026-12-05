package net.ofatech.supernaturalbloodlines.parts.raceforms.routes;

import dev.architectury.event.EventResult;
import io.github.manasmods.manascore.skill.api.SkillEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;

/**
 * Kumodesu's Humanification is an empty skill; owning it opens the human form of the taratect families (the family file says so). Pressing
 * it only tells the player where the switch is. The skill is matched by id string, so no Kumodesu class is ever loaded.
 */
public final class HumanificationHook {
    public static final String SKILL_ID = "tensura_kumodesu:humanification";
    public static final String KEY = "supernaturalbloodlines.raceform.humanification";
    private static boolean registered;

    private HumanificationHook() {
    }

    /** Registers the listener when Kumodesu is loaded. */
    public static void register() {
        if (registered || !ModList.get().isLoaded("tensura_kumodesu")) {
            return;
        }
        registered = true;
        SkillEvents.ACTIVATE_SKILL.register((instance, entity, keyNumber, mode) -> {
            if (entity instanceof ServerPlayer p && instance.get() != null && SKILL_ID.equals(String.valueOf(instance.get().getSkill().getRegistryName()))) {
                press(p);
            }
            return EventResult.pass();
        });
    }

    public static boolean registered() {
        return registered;
    }

    /** What a press of the skill does: one chat line, no change of form. */
    public static void press(ServerPlayer p) {
        p.sendSystemMessage(Component.translatable(KEY));
    }
}
