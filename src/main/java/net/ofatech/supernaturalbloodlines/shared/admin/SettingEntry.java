package net.ofatech.supernaturalbloodlines.shared.admin;

import java.util.List;
import java.util.function.Predicate;
import net.neoforged.fml.ModList;
import org.jetbrains.annotations.Nullable;

/**
 * One setting the admin path may change. {@code id} is {@code file:path} (a game rule is {@code gamerule:name}); the range and default are
 * read from the config spec, never copied here.
 *
 * @param clientCopy   clients also read this COMMON key, so the server pushes it to them
 * @param hiddenReason non-null: the key is in the table (so the coverage test knows it) but never shown or written
 * @param needs        mod ids the setting acts on beyond what its part guarantees: with one of them missing the row is neither offered nor writable
 */
public record SettingEntry(String id, String file, List<String> path, String section, SettingKind kind, Restart restart, boolean clientCopy,
                           @Nullable String hiddenReason, List<String> needs) {
    public enum Restart { NONE, SERVER_RESTART }

    public static final String RULE_FILE = "gamerule";

    public SettingEntry {
        path = List.copyOf(path);
        needs = List.copyOf(needs);
    }

    public static SettingEntry of(String file, String section, String dottedPath, SettingKind kind) {
        return new SettingEntry(file + ":" + dottedPath, file, List.of(dottedPath.split("\\.")), section, kind, Restart.NONE, false, null, List.of());
    }

    public static SettingEntry rule(String name, SettingKind kind) {
        return new SettingEntry(RULE_FILE + ":" + name, RULE_FILE, List.of(name), "gamerules", kind, Restart.NONE, false, null, List.of());
    }

    public SettingEntry needsRestart() {
        return new SettingEntry(id, file, path, section, kind, Restart.SERVER_RESTART, clientCopy, hiddenReason, needs);
    }

    public SettingEntry withClientCopy() {
        return new SettingEntry(id, file, path, section, kind, restart, true, hiddenReason, needs);
    }

    public SettingEntry hide(String reason) {
        return new SettingEntry(id, file, path, section, kind, restart, clientCopy, reason, needs);
    }

    public SettingEntry needs(String... mods) {
        return new SettingEntry(id, file, path, section, kind, restart, clientCopy, hiddenReason, List.of(mods));
    }

    public boolean isHidden() {
        return hiddenReason != null;
    }

    /** Whether every mod this setting needs is installed. */
    public boolean isAvailable(Predicate<String> modLoaded) {
        return needs.stream().allMatch(modLoaded);
    }

    /** Whether a mod is installed: the predicate the game passes to {@link #isAvailable} (a unit test passes its own). */
    public static boolean modLoaded(String id) {
        return ModList.get().isLoaded(id);
    }

    public String dottedPath() {
        return String.join(".", path);
    }
}
