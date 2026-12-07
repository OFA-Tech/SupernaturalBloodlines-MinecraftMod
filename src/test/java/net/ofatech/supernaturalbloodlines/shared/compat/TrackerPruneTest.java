package net.ofatech.supernaturalbloodlines.shared.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TrackerPruneTest {
    /** Xaero's ClientSyncedTrackedPlayerManager: a private final map named trackedPlayers in an abstract base. */
    public abstract static class Base {
        private final Map<UUID, String> trackedPlayers = new LinkedHashMap<>();

        public Iterable<String> getPlayers() {
            return trackedPlayers.values();
        }

        void put(UUID id, String name) {
            trackedPlayers.put(id, name);
        }
    }

    public static final class Manager extends Base {
    }

    public static final class Processor {
        private final Manager manager = new Manager();

        public Manager getSyncedTrackedPlayerManager() {
            return manager;
        }
    }

    public static final class Session {
        private final Processor processor = new Processor();

        public Processor getMinimapProcessor() {
            return processor;
        }
    }

    public static final class Empty {
        public Object getMinimapProcessor() {
            return null;
        }
    }

    private static final UUID A = new UUID(0, 1);
    private static final UUID B = new UUID(0, 2);
    private static final UUID C = new UUID(0, 3);

    @Test
    void removesTheHiddenOnesAndKeepsTheRestInOrder() {
        Map<UUID, String> tracked = new LinkedHashMap<>();
        tracked.put(A, "a");
        tracked.put(B, "b");
        tracked.put(C, "c");
        assertEquals(2, TrackerPrune.prune(tracked, id -> !id.equals(B)));
        assertEquals(Set.of(B), tracked.keySet());
    }

    @Test
    void aMapNobodyIsHiddenFromIsLeftAlone() {
        Map<UUID, String> tracked = new HashMap<>(Map.of(A, "a"));
        assertEquals(0, TrackerPrune.prune(tracked, id -> false));
        assertEquals(Map.of(A, "a"), tracked);
    }

    @Test
    void aMapThatCannotBeChangedIsAFailureNotASilentLeak() {
        assertThrows(UnsupportedOperationException.class, () -> TrackerPrune.prune(Map.of(A, "a"), id -> true));
    }

    @Test
    void theMapIsFoundByFieldNameInTheBaseClassOfTheManager() throws ReflectiveOperationException {
        Manager manager = new Manager();
        manager.put(A, "a");
        manager.put(B, "b");
        Map<?, ?> found = TrackerPrune.trackedPlayers(manager);
        assertEquals(2, TrackerPrune.prune(found, id -> id.equals(A) || id.equals(B)));
        assertEquals(false, manager.getPlayers().iterator().hasNext());
    }

    @Test
    void anObjectWithoutThatFieldIsAFailure() {
        assertThrows(NoSuchFieldException.class, () -> TrackerPrune.trackedPlayers(new Object()));
    }

    @Test
    void theManagerIsReachedThroughXaerosMethodNames() throws ReflectiveOperationException {
        Session session = new Session();
        assertSame(session.getMinimapProcessor().getSyncedTrackedPlayerManager(),
                XaeroReach.follow(session, "getMinimapProcessor", "getSyncedTrackedPlayerManager"));
    }

    @Test
    void aMissingLinkMeansNothingToPruneAndNoError() throws ReflectiveOperationException {
        assertNull(XaeroReach.follow(new Empty(), "getMinimapProcessor", "getSyncedTrackedPlayerManager"));
        assertNull(XaeroReach.follow(null, "getMinimapProcessor"));
    }

    @Test
    void aRenamedMethodIsAFailureNotASilentLeak() {
        assertThrows(NoSuchMethodException.class, () -> XaeroReach.follow(new Session(), "getProcessorRenamed"));
    }
}
