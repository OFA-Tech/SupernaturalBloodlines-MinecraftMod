package net.ofatech.supernaturalbloodlines.core.wheel;

import java.util.Map;

/** The mod each wheel provider class reads ({@code ""}: ours). One table for the GameTest and the source scan that check the wheel offers no missing mod's power. */
public final class ProviderMods {
    public static final Map<String, String> BY_PROVIDER = Map.of("OursProvider", "", "FactionProvider", "vampirism", "TensuraProvider", "tensura");

    private ProviderMods() {
    }
}
