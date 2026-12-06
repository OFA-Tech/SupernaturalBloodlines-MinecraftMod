package net.ofatech.supernaturalbloodlines.core.raceform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The geometry files of the pieces and the bodies: what parses, and what is refused with a reason. */
class GeometryTest {
    private static String doc(String mounts) {
        return "{\"texture\":[64,32],\"tint\":\"#e0c080\",\"mounts\":" + mounts + "}";
    }

    private static final String CUBE = "{\"origin\":[-1,-2,-3],\"size\":[2,4,6],\"uv\":[0,0]}";

    private static String bone(String name, String extra) {
        return "{\"name\":\"" + name + "\",\"pivot\":[0,1,2],\"rotation\":[0.5,0,0],\"cubes\":[" + CUBE + "]" + extra + "}";
    }

    @Test
    void aValidFileParsesWithItsBonesAndTint() {
        Geometry g = Geometry.parse(doc("[{\"attach\":\"head\",\"bones\":[" + bone("horn", ",\"children\":[" + bone("tip", "") + "]") + "]}]"));
        assertEquals(64, g.texWidth());
        assertEquals(32, g.texHeight());
        assertEquals(0xe0c080, g.tint());
        assertEquals("head", g.mounts().get(0).attach());
        Geometry.Bone horn = g.mounts().get(0).bones().get(0);
        assertEquals("horn", horn.name());
        assertEquals(1f, horn.pivot().y());
        assertEquals(0.5f, horn.rotation().x());
        assertEquals(6f, horn.cubes().get(0).size().z());
        assertEquals("tip", horn.children().get(0).name());
        assertEquals(java.util.List.of("horn", "tip"), g.boneNames());
    }

    @Test
    void theTintDefaultsToWhiteAndAMirroredCubeKeepsItsFlag() {
        Geometry g = Geometry.parse("{\"texture\":[16,16],\"mounts\":[{\"attach\":\"root\",\"bones\":[{\"name\":\"a\",\"pivot\":[0,0,0],\"cubes\":["
                + "{\"origin\":[0,0,0],\"size\":[1,1,1],\"uv\":[0,0],\"mirror\":true,\"inflate\":0.25}]}]}]}");
        assertEquals(0xffffff, g.tint());
        assertTrue(g.mounts().get(0).bones().get(0).cubes().get(0).mirror());
        assertEquals(0.25f, g.mounts().get(0).bones().get(0).cubes().get(0).inflate());
    }

    @Test
    void anUnknownAttachIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> Geometry.parse(doc("[{\"attach\":\"elbow\",\"bones\":[" + bone("a", "") + "]}]")));
    }

    @Test
    void twoBonesWithOneNameAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> Geometry.parse(doc("[{\"attach\":\"head\",\"bones\":[" + bone("a", "") + "," + bone("a", "") + "]}]")));
    }

    @Test
    void aCubeWhoseFacesLeaveTheTextureIsRefused() {
        String wide = "{\"name\":\"a\",\"pivot\":[0,0,0],\"cubes\":[{\"origin\":[0,0,0],\"size\":[30,4,4],\"uv\":[0,0]}]}";
        assertThrows(IllegalArgumentException.class, () -> Geometry.parse(doc("[{\"attach\":\"head\",\"bones\":[" + wide + "]}]")));
        String low = "{\"name\":\"a\",\"pivot\":[0,0,0],\"cubes\":[{\"origin\":[0,0,0],\"size\":[2,20,2],\"uv\":[0,20]}]}";
        assertThrows(IllegalArgumentException.class, () -> Geometry.parse(doc("[{\"attach\":\"head\",\"bones\":[" + low + "]}]")));
    }

    @Test
    void nonsenseIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> Geometry.parse("not json"));
        assertThrows(IllegalArgumentException.class, () -> Geometry.parse("{\"texture\":[0,0],\"mounts\":[]}"));
        assertThrows(IllegalArgumentException.class, () -> Geometry.parse("{\"texture\":[16,16]}"));
        assertThrows(IllegalArgumentException.class, () -> Geometry.parse(doc("[{\"attach\":\"head\",\"bones\":[{\"name\":\"a\",\"pivot\":[0,0],\"cubes\":[]}]}]")));
    }
}
