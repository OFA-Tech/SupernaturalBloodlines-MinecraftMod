package net.ofatech.supernaturalbloodlines.compat.render;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.ofatech.supernaturalbloodlines.SourceTree;
import org.junit.jupiter.api.Test;

/**
 * The gauntlet wiring is in the order the draw needs: taken out of the copy's hands before the draw (or the copy draws it as a held item too), put back after,
 * drawn from the copy's hand layer on its arm part or on a GeckoLib copy's hand bone from the hand layer. A reordering fails here rather
 * than in game.
 */
class BodyRenderEventsWiringTest {
    private static final String EVENTS = "src/main/java/net/ofatech/supernaturalbloodlines/parts/raceforms/client/body/BodyRenderEvents.java";
    private static final String GEO = "src/main/java/net/ofatech/supernaturalbloodlines/parts/raceforms/client/body/CopyHandsGeo.java";

    @Test
    void theGauntletLeavesTheHandsBeforeTheDrawAndComesBackAfter() {
        String src = SourceTree.read(EVENTS);
        int begin = src.indexOf("GauntletOnBody.begin(");
        int draw = src.indexOf("getEntityRenderDispatcher().render(copy");
        int end = src.indexOf("GauntletOnBody.end(");
        assertTrue(begin > 0 && begin < draw, "the gauntlet is taken out of the copy's hands before it is drawn");
        assertTrue(end > draw, "the hands are put back after the draw");
    }

    @Test
    void aHumanoidCopyWearsItOnItsArmPartFromItsHandLayer() {
        String src = SourceTree.read("src/main/java/net/ofatech/supernaturalbloodlines/parts/raceforms/client/body/CopyHands.java");
        int hand = src.indexOf("translateToHand(");
        assertTrue(hand > 0 && src.indexOf("GauntletOnBody.drawAtArmPart(") > hand, "drawn in the arm part's frame, as Infinity's GauntletLayer does");
    }

    @Test
    void aGeckoLibCopyWearsItOnItsHandBone() {
        String src = SourceTree.read(GEO);
        int ring = src.indexOf("CopyHands.ringAtGeoHand(");
        int gauntlet = src.indexOf("GauntletOnBody.drawAtGeoHand(");
        assertTrue(ring > 0 && gauntlet > ring, "the hand layer draws the gauntlet on the hand bone where it draws the ring");
    }
}
