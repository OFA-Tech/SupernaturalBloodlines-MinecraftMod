package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.ofatech.supernaturalbloodlines.shared.factionguide.FactionGuide;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** FactionGuideView.present(): a renamed mod key or id reads "???". */
class FactionGuideViewTest {
    @BeforeAll
    static void boot() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static FactionGuide.Text text(String key, FactionGuide.Arg... args) {
        return new FactionGuide.Text(key, List.of(args), List.of());
    }

    @Test
    void aKeyTheLanguageHasWithKnownIdsIsPresent() {
        assertTrue(FactionGuideView.present(text("block.minecraft.stone", new FactionGuide.ItemName("minecraft:flint_and_steel"), new FactionGuide.EntityName("minecraft:zombie"))));
    }

    @Test
    void aMissingKeyIsNotPresent() {
        assertFalse(FactionGuideView.present(text("guide.vampirism.no_such_key_after_an_update")));
    }

    @Test
    void aMissingItemOrCreatureIsNotPresent() {
        assertFalse(FactionGuideView.present(text("block.minecraft.stone", new FactionGuide.ItemName("vampirism:renamed_item"))));
        assertFalse(FactionGuideView.present(text("block.minecraft.stone", new FactionGuide.EntityName("vampirism:renamed_creature"))));
    }
}
