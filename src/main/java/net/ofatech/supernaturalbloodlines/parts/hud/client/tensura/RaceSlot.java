package net.ofatech.supernaturalbloodlines.parts.hud.client.tensura;

import io.github.manasmods.manascore.race.api.ManasRaceInstance;
import io.github.manasmods.manascore.race.api.RaceAPI;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.core.hud.LoadoutRules;
import net.ofatech.supernaturalbloodlines.core.hud.SlotView;
import net.ofatech.supernaturalbloodlines.parts.hud.client.ClientLoadout;
import net.ofatech.supernaturalbloodlines.parts.hud.wheel.TensuraProvider;

/**
 * The race ability in a slot (a Loadout slot holding {@code tensura:race_ability}): our race ability icon (Tensura gives none) and the race's name, its cooldown from ManasCore's race instance (ticks,
 * which the client has), greyed when the race cannot use it now. Linked to Tensura: reached only after {@code ModList.isLoaded("tensura")}.
 */
public final class RaceSlot {
    public static final String GREY_MISSING = "supernaturalbloodlines.hud.slot.skill_missing";
    public static final String GREY_BLOCKED = "supernaturalbloodlines.hud.slot.cannot_use";

    /** The longest cooldown seen for each slot since it was ready: the race gives the ticks left, not the total. */
    private static final int[] PEAK = new int[6];

    private RaceSlot() {
    }

    /** True when the player's Loadout holds the race ability in this HUD slot. */
    public static boolean pinned(int hudSlot) {
        return ClientLoadout.loadout().get(hudSlot).filter(LoadoutRules.RACE_ABILITY::equals).isPresent();
    }

    public static SlotView view(LocalPlayer p, int hudSlot, String key) {
        var race = RaceAPI.getRaceFrom(p).getRace();
        if (race.isEmpty() || !TensuraProvider.hasRaceAbility(p)) {
            PEAK[hudSlot] = 0;
            return new SlotView(LoadoutRules.RACE_ABILITY_ICON, key, 0f, 0, false, GREY_MISSING,
                    Component.translatable("supernaturalbloodlines.hud.slot.race_ability").getString(), null);
        }
        ManasRaceInstance inst = race.get();
        int left = inst.isOnCooldown() ? Math.max(0, inst.getCooldown()) : 0;
        PEAK[hudSlot] = left == 0 ? 0 : Math.max(PEAK[hudSlot], left);
        float fraction = left == 0 ? 0f : Math.min(1f, left / (float) PEAK[hudSlot]);
        String name = TensuraProvider.raceName(p).map(Component::getString).orElse("");
        return new SlotView(LoadoutRules.RACE_ABILITY_ICON, key, fraction, (left + 19) / 20, RaceAPI.getRaceFrom(p).hasHeldAbility(),
                inst.canActivateAbility(p) ? null : GREY_BLOCKED, name, null).withKind(TensuraProvider.raceKind(p));
    }
}
