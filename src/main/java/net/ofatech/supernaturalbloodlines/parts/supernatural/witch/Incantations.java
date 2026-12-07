package net.ofatech.supernaturalbloodlines.parts.supernatural.witch;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.core.witch.SpellCatalogue;
import net.ofatech.supernaturalbloodlines.core.witch.WitchTier;

/** R783: the words of a spell, said aloud as an action bar line for the caster and for players within 24 blocks. A Saint says nothing. */
public final class Incantations {
    public static final double HEARING = 24.0;

    private Incantations() {
    }

    public static void say(ServerPlayer p, SpellCatalogue.Spell spell, int tier) {
        if (WitchTier.silent(tier)) {
            return;
        }
        p.displayClientMessage(Component.literal(spell.incantation()).withStyle(ChatFormatting.ITALIC, ChatFormatting.LIGHT_PURPLE), true);
        Component heard = Component.literal(p.getName().getString() + ": " + spell.incantation()).withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY);
        for (ServerPlayer other : p.serverLevel().players()) {
            if (other != p && other.distanceToSqr(p) <= HEARING * HEARING) {
                other.displayClientMessage(heard, true);
            }
        }
    }
}
