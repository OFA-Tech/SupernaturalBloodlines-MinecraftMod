package net.ofatech.supernaturalbloodlines.core.skillmap;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.BooleanSupplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * R560: what {@code show_accurate_skills} locks, read from one data file ({@code data/supernaturalbloodlines/show_accurate/locks.json}: skill ids and action ids), so the
 * server, the map and the tests share one list that can be tuned without code. Pure. A broken or missing file is one warning and an empty list (nothing is locked).
 */
public final class ShowLocks {
    private static final Logger LOG = LoggerFactory.getLogger(ShowLocks.class);
    private static final String RESOURCE = "/data/supernaturalbloodlines/show_accurate/locks.json";
    private static volatile ShowLocks current;

    private final Set<String> skills;
    private final Set<String> actions;

    ShowLocks(Set<String> skills, Set<String> actions) {
        this.skills = Set.copyOf(skills);
        this.actions = Set.copyOf(actions);
    }

    public Set<String> skills() {
        return skills;
    }

    public Set<String> actions() {
        return actions;
    }

    public boolean skill(String id) {
        return id != null && skills.contains(id);
    }

    public boolean action(String id) {
        return id != null && actions.contains(id);
    }

    /** @throws RuntimeException when the text is not an object with optional {@code skills} and {@code actions} arrays of strings */
    public static ShowLocks parse(String json) {
        JsonObject o = JsonParser.parseString(json).getAsJsonObject();
        return new ShowLocks(ids(o, "skills"), ids(o, "actions"));
    }

    private static Set<String> ids(JsonObject o, String key) {
        Set<String> out = new LinkedHashSet<>();
        if (o.has(key)) {
            JsonArray a = o.getAsJsonArray(key);
            for (JsonElement e : a) {
                if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isString()) {
                    throw new IllegalArgumentException(key + " holds something that is not an id: " + e);
                }
                out.add(e.getAsString());
            }
        }
        return out;
    }

    /** The shipped list, read once. */
    public static ShowLocks current() {
        ShowLocks c = current;
        if (c == null) {
            synchronized (ShowLocks.class) {
                c = current;
                if (c == null) {
                    c = load();
                    current = c;
                }
            }
        }
        return c;
    }

    private static ShowLocks load() {
        try (InputStream in = ShowLocks.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IOException("missing " + RESOURCE);
            }
            return parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException | RuntimeException e) {
            LOG.warn("show_accurate_skills: the lock list could not be read, so nothing is locked", e);
            return new ShowLocks(Set.of(), Set.of());
        }
    }

    private static volatile BooleanSupplier switchOn = () -> false;

    /** The supernatural part installs the setting here ({@code show_accurate_skills}); without that part nothing is ever locked. */
    public static void setSwitch(BooleanSupplier supplier) {
        switchOn = supplier;
    }

    private static volatile Boolean forced;

    /** For tests: pins the setting whatever the config says; null puts it back. */
    public static void overrideForTest(Boolean on) {
        forced = on;
    }

    /** Whether the setting applies on this side now (the server's value on a client). */
    public static boolean on() {
        Boolean f = forced;
        return f != null ? f : switchOn.getAsBoolean();
    }

    public static boolean skillLocked(String skillId) {
        return skillLocked(on(), skillId);
    }

    public static boolean actionLocked(String actionId) {
        return actionLocked(on(), actionId);
    }

    /** Whether this skill is locked now: the switch is on and the id is on the list. */
    public static boolean skillLocked(boolean on, String skillId) {
        return on && current().skill(skillId);
    }

    /** Whether this action is locked now: the switch is on and the id is on the list. */
    public static boolean actionLocked(boolean on, String actionId) {
        return on && current().action(actionId);
    }
}
