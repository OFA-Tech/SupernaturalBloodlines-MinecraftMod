package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import net.ofatech.supernaturalbloodlines.core.appearance.LookChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotLooks;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotOffer;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.PieceRef;
import org.junit.jupiter.api.Test;

class InsectLooksTest {
    @Test
    void aLegacyFireAntKeepsItsOldShellUntilReset() throws Exception {
        String race = "mysticism:fire_ant_insectar";
        var look = LookAssets.parse(LooksJsonTest.looks()).families().get("insectar").of(race);
        assertEquals(List.of("antennae", "mandibles", "chitin_overlay"), look.pieces().stream().map(PieceRef::name).toList());
        assertEquals(0xff6a40, look.pieces().getLast().tint());
        var reset = ShowLooks.reset(LookChoices.EMPTY, race, Form.TRUE);
        var drawn = SlotLooks.resolve(look.pieces(), look.choiceTints(), PieceRef::name, PieceRef::tint, PieceRef::new, reset.of(Form.TRUE), SlotOffer.drawn());
        assertTrue(drawn.contains(new PieceRef("chitin_ant", 0xffab39)));
        assertTrue(drawn.stream().noneMatch(p -> p.name().equals("chitin_overlay")));
    }

    @Test
    void allThirteenBranchesKeepTheirLineThroughAwakeningAndDivineHumanForm() throws Exception {
        var families = LookAssets.parse(LooksJsonTest.looks()).families();
        var colours = new HashSet<Integer>();
        for (String pair : List.of("fire_ant flame", "hardshell_ant earth", "drone_beetle lightning", "stag_beetle fantasy",
                "blue_centipede water", "purple_centipede spatial", "yellow_centipede paralysis", "lixivant_mantis corrosion",
                "preying_mantis steel", "loxodrome_scorpion poison", "singularity_scorpion gravity", "army_wasp wind", "queen_wasp star")) {
            String branch = pair.split(" ")[0];
            String line = branch.substring(branch.lastIndexOf('_') + 1);
            for (String id : List.of(branch + "_insectar", branch + "_savant", pair.split(" ")[1] + "_soul_insect", "divine_" + branch)) {
                boolean divine = id.startsWith("divine_");
                String family = !divine ? "insectar" : families.containsKey(line) ? line : "insect_other";
                String race = "mysticism:" + id;
                var look = families.get(family).of(race);
                var parts = ShowLooks.defaults(race, divine ? Form.HUMAN : Form.TRUE);
                assertTrue(parts.containsAll(List.of("chitin_" + line, "antennae_" + line, "wings_" + line)), race);
                assertTrue(ShowLooks.pieces(race).containsAll(parts), race);
                int tint = look.choiceTints().stream().filter(p -> p.name().equals("chitin_" + line)).findFirst().orElseThrow().tint();
                assertTrue(tint >= 0 && colours.add(tint), race);
                if (divine) {
                    assertTrue(parts.contains("insect_regalia") && !look.humanBodied(), race);
                }
            }
        }
    }
}
