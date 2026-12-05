package net.ofatech.supernaturalbloodlines.parts.mimicry;

import dev.architectury.event.EventResult;
import io.github.manasmods.manascore.network.api.util.Changeable;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.api.SkillEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.ofatech.supernaturalbloodlines.parts.mimicry.net.MimicNet;

/**
 * The key. Tensura's Predator has Mimicry as mode 3 and Gluttony as mode 2, and both only send "Coming Soon". A press of either is answered here before the
 * skill runs: the listener says no to the activation, so the stub's line is not sent. With the part off the listener is not registered and the line shows
 * as before. Only the skill id and the mode are read (no Tensura skill class), so the hook does not depend on how Tensura builds its skills.
 */
public final class PredatorKey {
    public static final int PREDATOR_MODE = 3;
    public static final int GLUTTONY_MODE = 2;
    private static boolean registered;

    private PredatorKey() {
    }

    public static boolean registered() {
        return registered;
    }

    public static void register() {
        registered = true;
        SkillEvents.ACTIVATE_SKILL.register(PredatorKey::onActivate);
    }

    /** The listener: ManasCore does not start a skill whose activation event answers false, so a press that is ours never reaches the stub. */
    public static EventResult onActivate(Changeable<ManasSkillInstance> instance, LivingEntity entity, int keyNumber, int mode) {
        if (entity instanceof ServerPlayer p && instance.get() != null && handle(p, String.valueOf(instance.get().getSkill().getRegistryName()), mode)) {
            return EventResult.interruptFalse();
        }
        return EventResult.pass();
    }

    /** True when the press was Mimicry's and was answered (the skill must not run); false for every other skill and mode, and while the setting is off. */
    public static boolean handle(ServerPlayer p, String skillId, int mode) {
        boolean ours = (Acquisition.PREDATOR.equals(skillId) && mode == PREDATOR_MODE) || (Acquisition.GLUTTONY.equals(skillId) && mode == GLUTTONY_MODE);
        if (!ours || !MimicryConfig.enabled()) {
            return false;
        }
        if (MimicService.press(p) == MimicService.Press.OPEN) {
            MimicNet.send(p, true, true);
        } else {
            MimicNet.send(p, false, true);
        }
        return true;
    }
}
