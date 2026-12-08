package net.ofatech.supernaturalbloodlines.parts.hud.client.wheel;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.parts.hud.client.wheel.infinity.InfinityCompat;
import net.ofatech.supernaturalbloodlines.core.wheel.PowerSource;
import net.ofatech.supernaturalbloodlines.core.wheel.ReplacedPowers;
import net.ofatech.supernaturalbloodlines.core.wheel.SageLink;
import net.ofatech.supernaturalbloodlines.parts.hud.client.HudClientConfig;
import net.ofatech.supernaturalbloodlines.parts.hud.net.ClientCatalogue;
import net.ofatech.supernaturalbloodlines.parts.hud.net.WheelEntry;

/**
 * The list the wheel draws: what the server sent, minus the powers one of ours replaces (only ours shows), plus Great Sage's (it runs on the client). Rebuilt when the
 * catalogue changes and on each game tick for Great Sage's on/off state; between ticks the same list is returned. Client only.
 */
public final class WheelList {
    private static List<WheelEntry> rawSeen;
    private static boolean leapSeen;
    private static net.ofatech.supernaturalbloodlines.core.wheel.StoneRules.State stoneStateSeen;
    private static List<WheelEntry> kept = List.of();
    private static long builtAt = Long.MIN_VALUE;
    private static List<WheelEntry> cached = List.of();

    private WheelList() {
    }

    /** The sources whose mod is installed; a power of one that is not is never listed. */
    public static boolean installed(PowerSource s) {
        if (DevWheel.active) {
            return true;
        }
        return switch (s) {
            case BLOODLINE, CONTEXT -> true;
            case GREAT_SAGE -> GreatSageProvider.available();
            default -> ModList.get().isLoaded(s.modId());
        };
    }

    public static List<WheelEntry> current() {
        Minecraft mc = Minecraft.getInstance();
        long now = mc.level == null ? 0 : mc.level.getGameTime();
        List<WheelEntry> raw = ClientCatalogue.entries();
        boolean leap = HudClientConfig.sprintLeap();
        // the compat switch decides whether the plain Tensura stone skills are hidden, so it is part of the key
        var stoneState = InfinityCompat.state();
        if (raw == rawSeen && leap == leapSeen && stoneState == stoneStateSeen && now == builtAt) {
            return cached;
        }
        if (raw != rawSeen || leap != leapSeen || stoneState != stoneStateSeen) {
            rawSeen = raw;
            leapSeen = leap;
            stoneStateSeen = stoneState;
            List<WheelEntry> out = new ArrayList<>();
            for (WheelEntry e : raw) {
                if (!ReplacedPowers.hidden(e.ref(), leap) && !InfinityCompat.hidesTensura(e.ref().id().getNamespace())) {
                    out.add(e);
                }
            }
            kept = out;
        }
        builtAt = now;
        LocalPlayer p = mc.player;
        // a Great Sage action whose Tensura skill is listed shows as that skill: using the skill runs the action too (SageLink)
        java.util.Set<net.minecraft.resources.ResourceLocation> listedSkills = new java.util.HashSet<>();
        for (WheelEntry e : kept) {
            if (e.ref().source() == PowerSource.TENSURA) {
                listedSkills.add(e.ref().id());
            }
        }
        List<WheelEntry> gs = p == null ? List.of() : GreatSageProvider.entries(p).stream()
                .filter(e -> !SageLink.duplicate(e.ref().id(), listedSkills::contains)).toList();
        List<WheelEntry> stones = InfinityCompat.entries();
        List<WheelEntry> context = p == null ? List.of() : ContextProvider.entries(p);
        if (gs.isEmpty() && stones.isEmpty() && context.isEmpty()) {
            cached = kept;
        } else {
            List<WheelEntry> all = new ArrayList<>(kept);
            all.addAll(stones);
            all.addAll(gs);
            all.addAll(context);
            cached = all;
        }
        return cached;
    }

    public static void reset() {
        WheelDescriptions.reload();
        rawSeen = null;
        builtAt = Long.MIN_VALUE;
        cached = List.of();
        kept = List.of();
    }
}
