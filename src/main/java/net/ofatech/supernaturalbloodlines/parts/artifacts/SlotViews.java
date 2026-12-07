package net.ofatech.supernaturalbloodlines.parts.artifacts;

import java.util.function.Predicate;
import net.neoforged.fml.ModList;

/**
 * Which of the two trinket inventories we read and which one draws the rings (compat wave 2, I3). With the Accessories Compatibility Layer, Curios' storage is
 * Accessories' (the layer's {@code CuriosCompat} mixins make a Curios stack handler a view of the Accessories container) and Curios' own render layer is cancelled
 * ({@code CuriosClientProxy.addPlayerLayer}); a Curios renderer registered with Curios is mirrored into Accessories' registry. So with the layer a stack is seen by
 * both APIs, listed once (Accessories) and drawn once (the mirrored Curios renderer). Without it the two are separate inventories and both are read and drawn.
 *
 * @param readAccessories list Accessories slots
 * @param readCurios      list Curios slots
 * @param curiosRing      register the Curios ring renderer and first-person source
 * @param accessoriesRing register the Accessories ring renderer and first-person source
 */
public record SlotViews(boolean readAccessories, boolean readCurios, boolean curiosRing, boolean accessoriesRing) {
    static final String LAYER = "accessories_compat_layer";

    public static SlotViews plan(boolean curios, boolean accessories, boolean layer) {
        boolean bridged = layer && curios && accessories;
        return new SlotViews(accessories, curios && !bridged, curios, accessories && !bridged);
    }

    public static SlotViews of(Predicate<String> loaded) {
        return plan(loaded.test("curios"), loaded.test("accessories"), loaded.test(LAYER));
    }

    public static SlotViews current() {
        return of(ModList.get()::isLoaded);
    }
}
