package net.ofatech.supernaturalbloodlines.parts.hud.tensura;

import io.github.manasmods.manascore.skill.api.ManasSkill;
import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.manascore.skill.impl.network.c2s.RequestSkillScrollPacket;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.ofatech.supernaturalbloodlines.core.hud.OutputScroll;
import org.jetbrains.annotations.Nullable;

/**
 * A skill's output, through ManasCore's own scroll packet: the server runs Tensura's preset check, {@code canScroll}, {@code canActivateSkill} and the skill's
 * {@code onScroll}, which keeps its value in its own NBT and syncs it (docs/compat/skill-output-audit.md). Nothing here changes a value. Linked to Tensura and ManasCore:
 * reached only after {@code ModList.isLoaded("tensura")}.
 */
public final class SkillScroll {
    private static final Map<Class<?>, Boolean> DECLARES = new ConcurrentHashMap<>();

    private SkillScroll() {
    }

    /** What Tensura's own slot key plus the wheel sends for one skill: the skill and the mode its slot fires, and the wheel delta. */
    public static RequestSkillScrollPacket packet(ResourceLocation skill, int mode, double delta) {
        return new RequestSkillScrollPacket(delta, Map.of(skill, mode));
    }

    /** The skill has an output at all: its class overrides ManasSkill's {@code canScroll} (false by default), as every scaling skill in Tensura and its addons does. */
    public static boolean declares(ManasSkill skill) {
        return DECLARES.computeIfAbsent(skill.getClass(), c -> {
            try {
                return c.getMethod("canScroll", ManasSkillInstance.class, LivingEntity.class, int.class).getDeclaringClass() != ManasSkill.class;
            } catch (NoSuchMethodException e) {
                return false;
            }
        });
    }

    /** What the slot shows for a skill with an output: the first of Tensura's output keys its tag holds, {@link OutputScroll#UNKNOWN} when none; null for a skill without one. */
    @Nullable
    public static String label(ManasSkillInstance inst) {
        if (!declares(inst.getSkill())) {
            return null;
        }
        CompoundTag tag = inst.getTag();
        if (tag != null) {
            for (String key : OutputScroll.TAGS) {
                if (tag.contains(key, Tag.TAG_ANY_NUMERIC)) {
                    return OutputScroll.label(key, tag.getDouble(key));
                }
            }
        }
        return OutputScroll.UNKNOWN;
    }
}
