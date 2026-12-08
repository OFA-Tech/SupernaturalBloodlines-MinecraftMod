package net.ofatech.supernaturalbloodlines.core.wheel;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;

/**
 * Great Sage's actions as powers a Loadout slot can hold, and which Tensura skills are the same power as one of them. Great Sage runs its actions on the client
 * ({@code GreatSageProvider}), so a slot holding one never sends a server packet. The mapping is only what Great Sage's own code ties to a Tensura skill:
 * {@code MagicSense.SENSES} (its aura view runs for Magic Sense, Universal Perception and All-seeing Eye) and {@code ThoughtAcceleration.TENSURA_THOUGHT} (its slow-down runs
 * for Tensura's Thought Acceleration). Assess, Scan and the menu need the Great Sage skill itself, so no other skill is the same power. Pure.
 */
public final class SageLink {
    public static final String MOD = "greatsage";

    private static final Map<String, PowerKind> ACTIONS = Map.of(
            "magic_sense", PowerKind.TOGGLE, "assess", PowerKind.TOGGLE, "scan", PowerKind.HELD, "thought_acceleration", PowerKind.INSTANT, "menu", PowerKind.INSTANT);

    private static final Map<ResourceLocation, ResourceLocation> SKILL_TO_ACTION = Map.of(
            tensura("magic_sense"), sage("magic_sense"),
            tensura("universal_perception"), sage("magic_sense"),
            tensura("all_seeing_eye"), sage("magic_sense"),
            tensura("thought_acceleration"), sage("thought_acceleration"));

    private SageLink() {
    }

    private static ResourceLocation tensura(String path) {
        return ResourceLocation.fromNamespaceAndPath("tensura", path);
    }

    private static ResourceLocation sage(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD, path);
    }

    /** Whether {@code id} is one of Great Sage's five slot actions. */
    public static boolean isAction(ResourceLocation id) {
        return id != null && MOD.equals(id.getNamespace()) && ACTIONS.containsKey(id.getPath());
    }

    /** How the action behaves, as Great Sage runs it: Magic Sense and Assess toggle, Scan is held, Thought Acceleration and the menu are one press. */
    public static PowerKind kind(ResourceLocation id) {
        return ACTIONS.getOrDefault(id.getPath(), PowerKind.INSTANT);
    }

    /** The Great Sage action that a Tensura skill is the same power as, if any. */
    public static Optional<ResourceLocation> sageFor(ResourceLocation tensuraSkill) {
        return Optional.ofNullable(SKILL_TO_ACTION.get(tensuraSkill));
    }

    /** The Tensura skills that are the same power as a Great Sage action. */
    public static List<ResourceLocation> skillsFor(ResourceLocation sageAction) {
        return SKILL_TO_ACTION.entrySet().stream().filter(e -> e.getValue().equals(sageAction)).map(Map.Entry::getKey).toList();
    }

    /** Whether the wheel should not list Great Sage's own entry: a Tensura skill of the same power is listed, and using that skill runs the action. */
    public static boolean duplicate(ResourceLocation sageAction, Predicate<ResourceLocation> tensuraSkillListed) {
        return skillsFor(sageAction).stream().anyMatch(tensuraSkillListed);
    }
}
