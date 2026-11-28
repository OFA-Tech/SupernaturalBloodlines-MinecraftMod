package net.ofatech.supernaturalbloodlines.core;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Safe config access: returns the spec-defined default when the config has not loaded yet. */
public final class ConfigAccess {

    private ConfigAccess() {}

    public static <T> T get(ModConfigSpec.ConfigValue<T> value) {
        try {
            return value.get();
        } catch (IllegalStateException notLoaded) {
            return value.getDefault();
        }
    }
}