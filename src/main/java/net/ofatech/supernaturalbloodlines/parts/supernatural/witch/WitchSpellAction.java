package net.ofatech.supernaturalbloodlines.parts.supernatural.witch;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.witch.SpellCatalogue.Spell;
import net.ofatech.supernaturalbloodlines.core.witch.WitchTier;
import net.ofatech.supernaturalbloodlines.shared.hud.ExtraActions;
import org.jetbrains.annotations.Nullable;

/** One spell as a wheel and slot action (R780). It only asks: {@link WitchCasting} keeps every check. */
public record WitchSpellAction(Spell spell) implements ExtraActions.Action {
    @Override
    public ResourceLocation id() {
        return WitchCasting.id(spell);
    }

    @Override
    public Component name() {
        return Component.translatable("supernaturalbloodlines.witch.spell." + spell.key());
    }

    @Override
    public Component note() {
        return Component.translatable("supernaturalbloodlines.witch.spell." + spell.key() + ".note");
    }

    @Override
    public ResourceLocation icon() {
        return ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "textures/gui/hud/" + spell.actionPath() + ".png");
    }

    @Override
    public boolean available(Player p) {
        return WitchCasting.available(p, spell);
    }

    @Nullable
    @Override
    public Component trigger(ServerPlayer p) {
        return WitchCasting.cast(p, spell, null);
    }

    @Nullable
    @Override
    public Component trigger(ServerPlayer p, @Nullable LivingEntity target) {
        return WitchCasting.cast(p, spell, target);
    }

    @Override
    public boolean aimed() {
        return switch (spell.key()) {
            case "motus", "ah_sha_lana", "phasmatos_somnus", "stone_cannon", "lightning", "pain_infliction", "desiccation" -> true;
            default -> false;
        };
    }

    @Override
    public double targetReach() {
        return SpellEffects.reach(spell.key());
    }

    @Override
    public int cooldownTicks(ServerPlayer p) {
        return WitchTier.cooldownTicks(spell.cooldownSeconds(), WitchCasting.tier(p, spell));
    }

    @Override
    public int cooldownLeft(ServerPlayer p) {
        return WitchCooldowns.left(p, spell.key());
    }
}
