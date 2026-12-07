package net.ofatech.supernaturalbloodlines.compat.entityculling;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class EntityCullingCompatTest {
    /** Same shape as Entity Culling's {@code EntityCullingModBase.addDynamicEntityWhitelist(Function)}. */
    public static final class FakeBase {
        final List<Function<Object, Boolean>> added = new ArrayList<>();

        public void addDynamicEntityWhitelist(Function<Object, Boolean> test) {
            added.add(test);
        }
    }

    @Test
    void registersTheFunctionByName() {
        FakeBase base = new FakeBase();
        assertTrue(EntityCullingCompat.whitelist(base, e -> e.equals("outlined")));
        assertEquals(1, base.added.size());
        assertTrue(base.added.get(0).apply("outlined"));
        assertFalse(base.added.get(0).apply("other"));
    }

    @Test
    void aBaseWithoutTheMethodIsLeftAlone() {
        assertFalse(EntityCullingCompat.whitelist(new Object(), e -> true));
        assertFalse(EntityCullingCompat.whitelist(null, e -> true));
    }
}
