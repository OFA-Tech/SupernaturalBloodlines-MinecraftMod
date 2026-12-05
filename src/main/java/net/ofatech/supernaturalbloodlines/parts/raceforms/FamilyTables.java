package net.ofatech.supernaturalbloodlines.parts.raceforms;

import net.ofatech.supernaturalbloodlines.core.raceform.FamilyTable;

/** The family table of the last data reload. {@link FamilyTable#EMPTY} before any, so an unloaded table changes nothing. */
public final class FamilyTables {
    private static volatile FamilyTable current = FamilyTable.EMPTY;

    private FamilyTables() {
    }

    public static FamilyTable current() {
        return current;
    }

    /** The reload listener's write; a test may swap the table for its own and must put the old one back. */
    public static void set(FamilyTable table) {
        current = table;
    }
}
