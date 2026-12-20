package net.ofatech.supernaturalbloodlines.shared.factionguide;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * What every faction level needs, read by reflection from the mods' own levelling rules (the ones their guides print: audit section 3), so our Java never
 * names their classes. Read once per table and kept; a failure logs once and gives an empty table (the page says it could not be read).
 */
public final class FactionLevels {
    /** One requirement: an item and how many ({@code label} null), or a number with our label key (blood, structure points, creatures). */
    public record Cell(String item, int count, String label) {
    }

    public record Row(int level, List<Cell> cells) {
    }

    private static final Map<FactionGuide.Table, List<Row>> CACHE = new EnumMap<>(FactionGuide.Table.class);

    private FactionLevels() {
    }

    public static synchronized List<Row> of(FactionGuide.Table table) {
        return CACHE.computeIfAbsent(table, t -> {
            try {
                return switch (t) {
                    case VAMPIRE -> vampire();
                    case HUNTER -> hunter();
                    case WEREWOLF -> werewolf();
                };
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                SupernaturalBloodlines.LOGGER.warn("Faction guide: cannot read the {} levelling table ({}); it shows as unknown", t, e.toString());
                return List.of();
            }
        });
    }

    /** The sum of {@code item}'s counts over the rows (a label cell when {@code item} is null and {@code label} matches). */
    public static int total(List<Row> rows, String item, String label) {
        int sum = 0;
        for (Row r : rows) {
            for (Cell c : r.cells()) {
                if (item != null ? item.equals(c.item()) : label.equals(c.label())) {
                    sum += c.count();
                }
            }
        }
        return sum;
    }

    public static final String BLOOD = FactionGuide.OURS + "blood";
    public static final String STRUCTURE = FactionGuide.OURS + "structure";
    public static final String CREATURES = FactionGuide.OURS + "creatures";

    private static final String HEART = "vampirism:human_heart";
    private static final String BOOK = "vampirism:vampire_book";
    private static final String BLOOD_BOTTLE = "vampirism:vampire_blood_bottle";
    private static final String IRON = "minecraft:iron_ingot";
    private static final String GOLD = "minecraft:gold_ingot";
    private static final String LIVER = "werewolves:liver";
    private static final String BONE = "werewolves:cracked_bone";

    /** The items a totals tip sums, in the order its text names them (each as a count, then the item's name). */
    public static List<String> tipItems(FactionGuide.TipArgs a) {
        return switch (a) {
            case NONE -> List.of();
            case VAMPIRE_TOTALS -> List.of(HEART, BOOK);
            case HUNTER_TOTALS -> List.of(BLOOD_BOTTLE, IRON, GOLD);
            case WEREWOLF_TOTALS -> List.of(LIVER, BONE);
        };
    }

    /** The label totals a totals tip names after its items (each as one count). */
    public static List<String> tipLabels(FactionGuide.TipArgs a) {
        return a == FactionGuide.TipArgs.VAMPIRE_TOTALS ? List.of(BLOOD) : List.of();
    }

    private static final String VL = "de.teamlapen.vampirism.entity.player.vampire.VampireLeveling";
    private static final String HL = "de.teamlapen.vampirism.entity.player.hunter.HunterLeveling";
    private static final String WL = "de.teamlapen.werewolves.entities.player.werewolf.WerewolfLevelConf";

    private static int get(Object o, String name) throws ReflectiveOperationException {
        return (Integer) o.getClass().getMethod(name).invoke(o);
    }

    private static List<Row> vampire() throws ReflectiveOperationException {
        Class<?> c = Class.forName(VL);
        List<Row> out = new ArrayList<>();
        for (Object r : (Object[]) c.getMethod("getInspirationRequirements").invoke(null)) {
            out.add(new Row(get(r, "targetLevel"), List.of(new Cell(null, get(r, "bloodAmount"), BLOOD))));
        }
        for (Object r : (Object[]) c.getMethod("getInfusionRequirements").invoke(null)) {
            List<Cell> cells = new ArrayList<>();
            cells.add(new Cell(null, get(r, "getRequiredStructurePoints"), STRUCTURE));
            if (get(r, "pureBloodQuantity") > 0) {
                cells.add(new Cell("vampirism:pure_blood_" + get(r, "pureBloodLevel"), get(r, "pureBloodQuantity"), null));
            }
            cells.add(new Cell(HEART, get(r, "humanHeartQuantity"), null));
            cells.add(new Cell(BOOK, get(r, "vampireBookQuantity"), null));
            out.add(new Row(get(r, "targetLevel"), List.copyOf(cells)));
        }
        out.sort(java.util.Comparator.comparingInt(Row::level));
        return List.copyOf(out);
    }

    private static List<Row> hunter() throws ReflectiveOperationException {
        Class<?> c = Class.forName(HL);
        List<Row> out = new ArrayList<>();
        for (Object r : (Collection<?>) c.getMethod("getBasicHunterRequirements").invoke(null)) {
            out.add(new Row(get(r, "targetLevel"), List.of(new Cell(BLOOD_BOTTLE, get(r, "vampireBloodAmount"), null))));
        }
        for (Object r : (Collection<?>) c.getMethod("getTrainerRequirements").invoke(null)) {
            Object table = r.getClass().getMethod("tableRequirement").invoke(r);
            Object intel = ((java.util.function.Supplier<?>) table.getClass().getMethod("resultIntelItem").invoke(table)).get();
            List<Cell> cells = new ArrayList<>();
            var key = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey((net.minecraft.world.item.Item) intel);
            cells.add(new Cell(key.toString(), 1, null));
            cells.add(new Cell(IRON, get(r, "ironQuantity"), null));
            cells.add(new Cell(GOLD, get(r, "goldQuantity"), null));
            // what the research table takes to make that intel
            cells.add(new Cell("minecraft:book", get(table, "bookQuantity"), null));
            cells.add(new Cell("vampirism:vampire_fang", get(table, "vampireFangQuantity"), null));
            if (get(table, "pureBloodQuantity") > 0) {
                cells.add(new Cell("vampirism:pure_blood_" + get(table, "pureBloodLevel"), get(table, "pureBloodQuantity"), null));
            }
            cells.add(new Cell(BOOK, get(table, "vampireBookQuantity"), null));
            cells.removeIf(cell -> cell.count() <= 0);
            out.add(new Row(get(r, "targetLevel"), List.copyOf(cells)));
        }
        out.sort(java.util.Comparator.comparingInt(Row::level));
        return List.copyOf(out);
    }

    private static List<Row> werewolf() throws ReflectiveOperationException {
        Class<?> c = Class.forName(WL);
        Object conf = c.getMethod("getInstance").invoke(null);
        Method stone = c.getMethod("getStoneRequirement", int.class);
        Class<?> req = Class.forName(WL + "$StoneAltarRequirement");
        int first = req.getField("START_LVL").getInt(null);
        int last = req.getField("LAST_LVL").getInt(null);
        List<Row> out = new ArrayList<>();
        for (int level = first; level <= last; level++) {
            Object r = stone.invoke(conf, level);
            if (r == null) {
                continue;
            }
            Class<?> rc = r.getClass();
            out.add(new Row(level, List.of(new Cell(LIVER, rc.getField("liverAmount").getInt(r), null),
                    new Cell(BONE, rc.getField("bonesAmount").getInt(r), null),
                    new Cell(null, rc.getField("xpAmount").getInt(r), CREATURES))));
        }
        return List.copyOf(out);
    }
}
