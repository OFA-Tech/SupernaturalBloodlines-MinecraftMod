package net.ofatech.supernaturalbloodlines.parts.supernatural.witch;

import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.ofatech.supernaturalbloodlines.core.witch.SpellCatalogue;
import net.ofatech.supernaturalbloodlines.shared.hud.ExtraActions;

/** Installs the thirteen spells as actions and their listeners, once, from the supernatural part. No other mod is touched. */
public final class WitchSpells {
    private static boolean installed;

    private WitchSpells() {
    }

    public static void install() {
        if (installed) {
            return;
        }
        installed = true;
        for (SpellCatalogue.Spell s : SpellCatalogue.ALL) {
            ExtraActions.install(new WitchSpellAction(s));
        }
        ExtraActions.install(new LinkMagicAction());
        WitchLinks.register();
        WitchMagicService.register();
        SpellZones.register();
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof net.minecraft.server.level.ServerPlayer p) {
                WitchCooldowns.clear(p);
            }
        });
    }
}
