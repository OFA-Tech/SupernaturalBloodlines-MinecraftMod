package net.ofatech.supernaturalbloodlines.core.wheel;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class LoadoutPowersTest {
    private static PowerRef r(PowerSource s, String id) {
        return new PowerRef(s, ResourceLocation.parse(id));
    }

    @Test
    void loadoutPageListsTheSameLoadoutPowersAsTheWheel() {
        List<PowerRef> all = List.of(r(PowerSource.BLOODLINE, "supernaturalbloodlines:bite"), r(PowerSource.TENSURA, "tensura:coercion"), r(PowerSource.VAMPIRISM, "vampirism:rage"),
                r(PowerSource.WEREWOLVES, "werewolves:howl"), r(PowerSource.INFINITY, "infinity:soul"), r(PowerSource.GREAT_SAGE, "greatsage:scan"));
        assertEquals(List.of(all.get(0), all.get(2), all.get(3), all.get(5)), WheelRules.loadoutPowers(all), "ours, Vampirism's, Werewolves' and Great Sage's actions go in our Loadout; Tensura has its own presets and stones have no slot");
        assertEquals(List.of(), WheelRules.loadoutPowers(List.of()));
        // plan 23 (owner answer 3): Vampirism's Vision is the one Vampirism entry that no slot takes, so the page does not list it
        assertEquals(List.of(), WheelRules.loadoutPowers(List.of(r(PowerSource.VAMPIRISM, "vampirism:vision"))));
        assertEquals(WheelRules.SlotTarget.NONE, WheelRules.slotTarget(r(PowerSource.VAMPIRISM, "vampirism:vision"), false), "a right click on Vision tries a slot");
    }
}
