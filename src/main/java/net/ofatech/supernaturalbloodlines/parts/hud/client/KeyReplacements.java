package net.ofatech.supernaturalbloodlines.parts.hud.client;

import java.util.HashSet;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.hud.CoveredKeyIds;
import net.ofatech.supernaturalbloodlines.parts.hud.client.wheel.infinity.InfinityCompat;
import net.ofatech.supernaturalbloodlines.core.wheel.WheelBuild;
import net.ofatech.supernaturalbloodlines.parts.hud.client.wheel.ContextProvider;
import net.ofatech.supernaturalbloodlines.parts.hud.client.wheel.infinity.InfinityWheel;
import net.ofatech.supernaturalbloodlines.shared.hub.OtherMods;

/**
 * The hidden keys whose replacement works right now (R354): a key is covered only while something else can do what it did, so one is never left with nothing.
 * A menu key needs the hub (the supernatural part) and its working entry on the Other mods page; a wheel key needs the wheel screen and its Context entry; a
 * debug key needs the hub, which holds the Admin toggle.
 */
public final class KeyReplacements {
    private KeyReplacements() {
    }

    public static Set<String> replaced() {
        Set<String> out = new HashSet<>();
        if (WheelBuild.screenPresent() && !InfinityWheel.chosen()) {
            out.addAll(ContextProvider.replacedKeys());
            if (InfinityCompat.fearShown()) {
                out.add(CoveredKeyIds.FEAR_PANEL_KEY); // its entry is on the wheel's Infinity Stones section now
            }
        }
        if (EnabledParts.isEnabled("supernatural")) {
            out.addAll(OtherMods.replacedKeys());
        }
        return out;
    }
}
