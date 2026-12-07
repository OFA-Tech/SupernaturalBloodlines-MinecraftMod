package net.ofatech.supernaturalbloodlines.shared.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class RadarPruneTest {
    /** The shape of Xaero's RadarState / RadarList / HudModule chain, by method name only. */
    public static final class Module {
        private final Session session = new Session();

        public Session getCurrentSession() {
            return session;
        }
    }

    public static final class Session {
        private final Radar radar = new Radar();

        public Radar getRadarSession() {
            return radar;
        }
    }

    public static final class Radar {
        private final State state = new State();

        public State getState() {
            return state;
        }
    }

    public static final class State {
        final List<Lst> lists = new ArrayList<>();

        public Iterable<Lst> getRadarLists() {
            return lists;
        }
    }

    public static final class Lst {
        final List<Object> entities;

        Lst(List<Object> entities) {
            this.entities = entities;
        }

        public Iterable<Object> getEntities() {
            return entities;
        }
    }

    @Test
    void removesWhatTheRuleHidesFromEveryListAndKeepsTheOrderOfTheRest() {
        List<Object> a = new ArrayList<>(List.of("sheep", "hidden-1", "cow"));
        List<Object> b = new ArrayList<>(List.of("hidden-2", "pig"));
        int removed = RadarPrune.prune(List.of(a, b), o -> o.toString().startsWith("hidden"));
        assertEquals(2, removed);
        assertEquals(List.of("sheep", "cow"), a);
        assertEquals(List.of("pig"), b);
    }

    @Test
    void anUntouchedRadarReportsZero() {
        List<Object> a = new ArrayList<>(List.of("sheep"));
        assertEquals(0, RadarPrune.prune(List.of(a), o -> false));
        assertEquals(List.of("sheep"), a);
    }

    @Test
    void aListThatCannotBeChangedIsAFailureNotASilentLeak() {
        List<Object> frozen = List.of("hidden");
        assertThrows(UnsupportedOperationException.class, () -> RadarPrune.prune(List.of(frozen), o -> true));
    }

    @Test
    void theListsAreFoundThroughXaerosMethodNames() throws ReflectiveOperationException {
        Module module = new Module();
        List<Object> entities = new ArrayList<>(List.of("a", "b"));
        module.getCurrentSession().getRadarSession().getState().lists.add(new Lst(entities));
        List<Iterable<?>> found = RadarPrune.entityLists(module);
        assertEquals(1, found.size());
        assertEquals(1, RadarPrune.prune(found, "a"::equals));
        assertEquals(List.of("b"), entities);
    }

    @Test
    void noSessionMeansNoListsAndNoError() throws ReflectiveOperationException {
        assertEquals(List.of(), RadarPrune.entityLists(new NoSession()));
    }

    public static final class NoSession {
        public Object getCurrentSession() {
            return null;
        }
    }
}
