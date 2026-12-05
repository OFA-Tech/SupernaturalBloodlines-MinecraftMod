package net.ofatech.supernaturalbloodlines.parts.artifacts.curios;

import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.ofatech.supernaturalbloodlines.shared.hub.WornBook;
import top.theillusivec4.curios.api.event.CurioCanEquipEvent;

/** A Curios slot takes the Art of Witchcraft and no other Modopedia book (R356). Call it only behind {@code ModList.isLoaded("curios")}. */
public final class WornBookRules {
    private WornBookRules() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(WornBookRules::onCanEquip);
    }

    private static void onCanEquip(CurioCanEquipEvent e) {
        if (WornBook.isAnotherBook(e.getStack())) {
            e.setEquipResult(TriState.FALSE);
        }
    }
}
