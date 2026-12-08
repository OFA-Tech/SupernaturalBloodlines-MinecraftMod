package net.ofatech.supernaturalbloodlines.parts.hud.client.wheel.infinity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.wheel.PowerRef;
import net.ofatech.supernaturalbloodlines.core.wheel.PowerSource;
import net.ofatech.supernaturalbloodlines.core.wheel.WheelChoice;
import net.ofatech.supernaturalbloodlines.core.wheel.StoneMenus;
import net.ofatech.supernaturalbloodlines.core.wheel.StoneRules;
import net.ofatech.supernaturalbloodlines.core.wheel.StoneRules.State;
import net.ofatech.supernaturalbloodlines.parts.hud.client.HudClientConfig;
import net.ofatech.supernaturalbloodlines.parts.hud.net.WheelEntry;
import org.jetbrains.annotations.Nullable;

/**
 * Infinity Stones on the wheel (client only, by reflection, his mod unchanged). Each carried stone is one entry whose unlocked powers are its modes; the soul control entry
 * shows while a possession runs. Everything is off, quietly, when his mod is missing, the setting {@code infinity_compat_enabled} is off, or his classes are not the shape we
 * verified (one warning, then off for the session). His server validates every call; we only choose which call to make.
 */
public final class InfinityCompat {
    static final String MOD = "infinity";
    /** A failure after the probe: an action is logged once, a failed read of his powers turns the compat off (the probe, so his key is given back on the next tick). */
    private static final StoneFailures FAILURES = new StoneFailures(m -> SupernaturalBloodlines.LOGGER.warn(m), why -> InfinityCompat.PROBE.broke(why));
    private static final InfinityProbe PROBE = new InfinityProbe(() -> ModList.get().isLoaded(MOD), HudClientConfig::infinityCompat,
            () -> ReflectiveStoneApi.create(Class::forName, FAILURES), m -> SupernaturalBloodlines.LOGGER.warn(m));
    /** The power each stone was last on (stone ordinal to node id); his server takes the node explicitly, so the choice lives only here. */
    private static final Map<Integer, String> CURRENT = new HashMap<>();
    private static final List<WheelEntry> OPEN = List.of(StoneEntries.openWheelEntry());
    private static final WheelEntry FEAR = StoneEntries.fearPanelEntry();
    private static final WheelEntry PRAY = StoneEntries.prayEntry();
    @Nullable
    private static StoneCarry CARRY;
    private static long joinedAt;

    private InfinityCompat() {
    }

    /** Resources or the language were reloaded: the cached names and descriptions of his powers are read again. */
    public static void reload() {
        StoneApi api = PROBE.api();
        if (api != null) {
            api.reload();
        }
    }

    public static State state() {
        return PROBE.state();
    }

    /** A world was joined: a state received before this moment is another world's. */
    public static void joined() {
        joinedAt = System.currentTimeMillis();
        CURRENT.clear();
    }

    /** The plain Tensura entries of namespace {@code infinity} are not shown while the compat works (the stones come from {@link #entries()}). */
    public static boolean hidesTensura(String namespace) {
        return StoneRules.hidesTensuraEntry(state(), namespace);
    }

    /**
     * What our wheel lists under Infinity Stones: one entry that opens his wheel, and only for a player who carries a stone, a Mini Gem or the gauntlet (his own helpers say
     * so; his server listing powers is the sign of the versions that have no such helper). The stones themselves are on his wheel, not on ours.
     */
    public static List<WheelEntry> entries() {
        StoneApi api = PROBE.api();
        Player player = Minecraft.getInstance().player;
        if (api == null || player == null) {
            return List.of();
        }
        List<WheelEntry> out = new ArrayList<>(3);
        if (InfinityWheel.readable()) {
            if (CARRY == null) {
                CARRY = StoneCarry.create(Class::forName);
            }
            boolean listed = !StoneRules.stale(api.receivedAt(), joinedAt) && !api.nodes().isEmpty();
            if (WheelChoice.stoneCategoryShown(HudClientConfig.wheelChoice(), CARRY.any(player, listed))) {
                out.addAll(OPEN);
            }
        }
        if (fearShown()) {
            out.add(FEAR);
        }
        // his wheel key is covered while this works, so what it did with no stone (the prayer) is an entry, under exactly his own condition
        if (api.prayShown()) {
            out.add(PRAY);
        }
        return out;
    }

    /** Whether the Fear Dimension panel has an entry on our wheel now; the same answer decides whether its key is covered. */
    public static boolean fearShown() {
        return PROBE.api() != null && WheelChoice.fearPanelShown(HudClientConfig.wheelChoice(), FearPanel.usable());
    }

    /**
     * Whether our Infinity button (and the Pray entry) can stand in for his wheel key now: the default choice, his stone API working and his wheel screen readable. When it is
     * false his key stays, so it is never left with nothing.
     */
    public static boolean buttonWorks() {
        return PROBE.state() == State.ACTIVE && InfinityWheel.readable();
    }

    /** Whether an entry is the Fear Dimension panel. */
    public static boolean opensFearPanel(WheelEntry e) {
        return e.ref().source() == PowerSource.INFINITY && e.ref().id().equals(StoneEntries.FEAR_PANEL);
    }

    /** Whether an entry is the one that opens his wheel. */
    public static boolean opensHisWheel(WheelEntry e) {
        return e.ref().source() == PowerSource.INFINITY && e.ref().id().equals(StoneEntries.OPEN_WHEEL);
    }

    /** Whether an entry is one of ours while the compat works, so the wheel routes it here and never to our own server (which refuses it). */
    public static boolean owns(WheelEntry e) {
        return e.ref().source() == PowerSource.INFINITY && PROBE.state() == State.ACTIVE;
    }

    /** The description of the power an entry is on now, for the side panel. */
    public static String description(WheelEntry e) {
        StoneApi api = PROBE.api();
        NodeInfo n = api == null ? null : StoneEntries.nodeOf(api, e);
        if (n != null) {
            return n.description();
        }
        // the entries that are no stone (Pray, soul control), and a stone with nothing unlocked, say what they are in our own lang file
        String note = api == null ? null : StoneEntries.stoneNote(api, e);
        String key = note != null ? note : "supernaturalbloodlines.wheel.infinity." + e.ref().id().getPath() + ".desc";
        return I18n.exists(key) ? I18n.get(key) : "";
    }

    public static boolean hasLevels(WheelEntry e) {
        StoneApi api = PROBE.api();
        NodeInfo n = api == null ? null : StoneEntries.nodeOf(api, e);
        return n != null && n.levels() != null;
    }

    public static boolean use(WheelEntry e, boolean second) {
        if (opensHisWheel(e)) {
            return InfinityWheel.openFromCategory(Minecraft.getInstance());
        }
        if (opensFearPanel(e)) {
            return FearPanel.open();
        }
        StoneApi api = PROBE.api();
        return api != null && StoneActions.use(api, CURRENT, e, second);
    }

    /** What an input does on the power an entry is on: his menu, his second option sent at once, or {@code PLAIN} (the caller uses the power as usual). */
    public static StoneMenus.Act route(WheelEntry e, StoneMenus.Input input) {
        StoneApi api = PROBE.api();
        return api == null || !owns(e) ? (input == StoneMenus.Input.MENU ? StoneMenus.Act.NOTHING : StoneMenus.Act.PLAIN) : StoneActions.route(api, e, input);
    }

    public static boolean act(WheelEntry e, StoneMenus.Act act) {
        StoneApi api = PROBE.api();
        return api != null && StoneActions.act(api, CURRENT, e, act);
    }

    /** What the side panel and the narrator say about the power an entry is on: its click row and its extra rows, read from the entry's power once. */
    public static StoneView view(WheelEntry e) {
        StoneApi api = PROBE.api();
        return api == null || !owns(e) ? StoneView.NONE : StoneActions.view(api, e);
    }
    /** The node the entry is on now, remembered when an aim starts: that is the power the confirmed aim fires. */
    @Nullable
    public static String nodeId(WheelEntry e) {
        StoneApi api = PROBE.api();
        NodeInfo n = api == null ? null : StoneEntries.nodeOf(api, e);
        return n == null ? null : n.node();
    }

    /** Fires the power that was aimed, not the one its stone is on by now. */
    public static boolean useAimed(PowerRef ref, @Nullable String nodeId, boolean second) {
        StoneApi api = PROBE.api();
        String id = ref.id().getPath();
        return api != null && id.endsWith("_stone") && StoneActions.useNode(api, CURRENT, id.substring(0, id.length() - "_stone".length()), nodeId, second);
    }

    public static void cycle(WheelEntry e, int delta) {
        StoneApi api = PROBE.api();
        if (api != null) {
            StoneActions.cycle(api, CURRENT, e, delta);
        }
    }

    public static void level(WheelEntry e, int delta) {
        StoneApi api = PROBE.api();
        if (api != null) {
            StoneActions.level(api, e, delta);
        }
    }
}
