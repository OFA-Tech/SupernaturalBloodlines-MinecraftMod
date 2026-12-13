package net.ofatech.supernaturalbloodlines.parts.species.npc;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackAccess;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.VampirismSupernatural;
import net.ofatech.supernaturalbloodlines.shared.hud.ExtraActions;
import org.jetbrains.annotations.Nullable;

/**
 * Moonblood Surge and Wolf Spirits as HUD and wheel actions, like the Alpha Roar. Everything is still decided by {@link PackSkills} (config, werewolf, pack, rank,
 * eclipse, cooldown); {@code available} only keeps them off the wheel of a player who could never use them.
 */
public final class PackSkillAction implements ExtraActions.Action {
    public static final ResourceLocation SURGE_ID = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "moonblood_surge");
    public static final ResourceLocation SPIRITS_ID = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "wolf_spirits");
    public static final PackSkillAction SURGE = new PackSkillAction(SURGE_ID);
    public static final PackSkillAction SPIRITS = new PackSkillAction(SPIRITS_ID);

    private final ResourceLocation id;

    private PackSkillAction(ResourceLocation id) {
        this.id = id;
    }

    private boolean surge() {
        return id.equals(SURGE_ID);
    }

    @Override
    public ResourceLocation id() {
        return id;
    }

    @Override
    public Component name() {
        return Component.translatable("supernaturalbloodlines.hud.action." + id.getPath());
    }

    @Override
    public Component note() {
        return Component.translatable("supernaturalbloodlines.hud.action." + id.getPath() + ".note");
    }

    @Override
    public ResourceLocation icon() {
        return ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "textures/gui/hud/" + id.getPath() + ".png");
    }

    @Override
    public boolean available(Player p) {
        return VampirismSupernatural.isWerewolf(p) && (surge() || PackAccess.isAlpha(PackAccess.wolf(p).rank()));
    }

    /** Listed on the wheel and in the Slots tab only: an existing werewolf's loadout is not changed for them. */
    @Override
    public boolean placedByDefault() {
        return false;
    }

    @Nullable
    @Override
    public Component trigger(ServerPlayer p) {
        return surge() ? PackSkills.surge(p) : PackSkills.spirits(p);
    }

    @Override
    public int cooldownTicks(ServerPlayer p) {
        return (int) (surge() ? net.ofatech.supernaturalbloodlines.core.bloodline.PackSkillRules.SURGE_COOLDOWN_TICKS
                : net.ofatech.supernaturalbloodlines.core.bloodline.PackSkillRules.SPIRITS_COOLDOWN_TICKS);
    }

    @Override
    public int cooldownLeft(ServerPlayer p) {
        return surge() ? PackSkills.surgeLeft(p) : PackSkills.spiritsLeft(p);
    }
}
