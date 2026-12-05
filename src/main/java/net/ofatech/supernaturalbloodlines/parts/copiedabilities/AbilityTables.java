package net.ofatech.supernaturalbloodlines.parts.copiedabilities;

import net.ofatech.supernaturalbloodlines.core.copied.AbilityTable;

/** The table the last data reload produced. */
public final class AbilityTables {
    private static volatile AbilityTable current = AbilityTable.EMPTY;

    private AbilityTables() {
    }

    public static AbilityTable get() {
        return current;
    }

    public static void set(AbilityTable table) {
        current = table;
    }
}
