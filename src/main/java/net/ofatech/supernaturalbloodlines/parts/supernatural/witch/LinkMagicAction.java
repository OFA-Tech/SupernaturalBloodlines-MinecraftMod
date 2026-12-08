package net.ofatech.supernaturalbloodlines.parts.supernatural.witch;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.witch.WitchLink;
import net.ofatech.supernaturalbloodlines.shared.hud.ExtraActions;
import org.jetbrains.annotations.Nullable;

/** R878: Link magic as a wheel and slot action. It only asks: {@link WitchLinks} keeps every check (the same action cancels a link the player is in). */
public final class LinkMagicAction implements ExtraActions.Action {
    @Override
    public ResourceLocation id() {
        return WitchLinks.ACTION_ID;
    }

    @Override
    public Component name() {
        return Component.translatable("supernaturalbloodlines.witch.spell.link_magic");
    }

    @Override
    public Component note() {
        return Component.translatable("supernaturalbloodlines.witch.spell.link_magic.note");
    }

    @Override
    public ResourceLocation icon() {
        return ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "textures/gui/hud/spell_link_magic.png");
    }

    @Override
    public boolean available(Player p) {
        return WitchMagicService.enabled() && WitchMagicService.witchType(p);
    }

    @Nullable
    @Override
    public Component trigger(ServerPlayer p) {
        return WitchLinks.start(p, null);
    }

    @Nullable
    @Override
    public Component trigger(ServerPlayer p, @Nullable LivingEntity target) {
        return WitchLinks.start(p, target);
    }

    @Override
    public boolean aimed() {
        return true;
    }

    @Override
    public double targetReach() {
        return WitchLink.START_RANGE;
    }

    @Override
    public int cooldownTicks(ServerPlayer p) {
        return WitchLink.COOLDOWN_TICKS;
    }

    @Override
    public int cooldownLeft(ServerPlayer p) {
        return WitchCooldowns.left(p, WitchLinks.KEY);
    }
}
