package net.ofatech.supernaturalbloodlines.core.skillmap;

/** The real tree shapes of {@link Fixtures}, for tests in other packages (the offline preview). */
public final class FixturesAccess {
    private FixturesAccess() {
    }

    public static ShapeNode shape(String name) {
        return Fixtures.shape(name);
    }
}
