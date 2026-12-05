package net.ofatech.supernaturalbloodlines.raceforms;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashSet;
import java.util.List;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.PoseMirror;
import org.junit.jupiter.api.Test;

/** The list of what the hidden creature copy takes from its player, as the design (section 6) writes it: the copy and the draw cannot be tested without a client, this can. */
class PoseMirrorTest {
    @Test
    void copiesExactlyTheDocumentedFields() {
        assertEquals(List.of("position", "yRot", "yBodyRot", "yHeadRot", "xRot", "pose", "sneaking", "sprinting", "swimming", "onGround",
                "walkAnimationPosition", "walkAnimationSpeed", "swingTime", "hurtTime", "deathTime", "tickCount"), PoseMirror.FIELDS);
    }

    @Test
    void noFieldTwice() {
        assertEquals(PoseMirror.FIELDS.size(), new HashSet<>(PoseMirror.FIELDS).size());
    }

    @Test
    void theCopyDoesNotRideAndHasNoPassengers() {
        assertEquals(List.of("vehicle", "passengers"), PoseMirror.NOT_MIRRORED);
    }
}
