package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import net.neoforged.neoforge.common.ModConfigSpec;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.ReduceMotion;

/** The hub's client settings (each player picks their own look). The theme is never sent to or read by the server. */
public final class HubClientConfig {
    public enum ThemeId {
        GRIMOIRE, BLOOD_MOON, TENSURA;

        /** The id a part registers the theme under ({@code HubHooks.addTheme}). */
        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** Which page the hub opens on: Home the first time in a session (and whenever a request waits), or always the page the player left. */
    public enum OpenOn { HOME, LAST_PAGE }

    public static final String FILE = SupernaturalBloodlines.MODID + "-hub-client.toml";
    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.EnumValue<ThemeId> HUB_THEME;
    private static final ModConfigSpec.EnumValue<OpenOn> OPEN_ON;
    private static final ModConfigSpec.BooleanValue REDUCE_MOTION;
    private static final ModConfigSpec.ConfigValue<String> GUIDE_LAST_ENTRY;
    private static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> GUIDE_BOOKMARKS;
    private static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> GUIDE_OPEN_GROUPS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        HUB_THEME = b.comment("The hub's look: GRIMOIRE (default, an open book), BLOOD_MOON (a red moon that fills with your ladder) or TENSURA",
                        "(Tensura's menu style, wider; needs Tensura, else the Grimoire). It can be changed while the hub is open.")
                .defineEnum("hub_theme", ThemeId.GRIMOIRE);
        OPEN_ON = b.comment("Which page the hub opens on: HOME (the first time in a session, and whenever a request waits) or LAST_PAGE (the page you left;",
                        "only a waiting request opens Home).").defineEnum("open_on", OpenOn.HOME);
        REDUCE_MOTION = b.comment("Turn off the interface's own motion: the hub's tab slide and the HUD's breathing halo (more as the interface gets it: flourishes, boss bars).",
                "A change still lands at once. Cooldown sweeps stay (they are information); world animations (boss shifts, particles) are not touched.")
                .define("reduce_motion", false);
        // the Guide keeps its place here, not on the server: catalogue ids are the same on every world (design doc §6.2); the names reuse the Guide's own lines
        GUIDE_LAST_ENTRY = b.comment("The Guide entry \"Continue reading\" opens (an entry id; empty for none). Written by the Guide.")
                .translation("supernaturalbloodlines.hub.guide.continue").define("guide_last_entry", "");
        GUIDE_BOOKMARKS = b.comment("The Guide's bookmarks (entry ids, in the order added, at most " + GuideMarks.MAX + "). Written by the Guide.")
                .translation("supernaturalbloodlines.hub.guide.bookmarks").defineListAllowEmpty("guide_bookmarks", java.util.List.of(), () -> "", o -> o instanceof String);
        GUIDE_OPEN_GROUPS = b.comment("The Guide's open groups (section/group keys; every other group is closed). Written by the Guide.")
                .translation("supernaturalbloodlines.hub.guide.groups").defineListAllowEmpty("guide_open_groups", java.util.List.of(), () -> "", o -> o instanceof String);
        SPEC = b.build();
        // the HUD and the boss bars read it too, and may be built without the hub part
        ReduceMotion.install(HubClientConfig::reduceMotion);
    }

    /** True when the player turned the interface's motion off. */
    public static boolean reduceMotion() {
        try {
            return REDUCE_MOTION.get();
        } catch (IllegalStateException notLoaded) {
            return false;
        }
    }

    private HubClientConfig() {
    }

    /** True for "Home first"; false means the page the player left (a waiting request still opens Home). */
    public static boolean openOnHome() {
        try {
            return OPEN_ON.get() == OpenOn.HOME;
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }

    public static OpenOn openOn() {
        try {
            return OPEN_ON.get();
        } catch (IllegalStateException notLoaded) {
            return OpenOn.HOME;
        }
    }

    public static void setOpenOn(OpenOn value) {
        try {
            OPEN_ON.set(value);
            OPEN_ON.save();
        } catch (IllegalStateException notLoaded) {
            // not loaded: no change
        }
    }

    public static ThemeId theme() {
        try {
            return HUB_THEME.get();
        } catch (IllegalStateException notLoaded) {
            return ThemeId.GRIMOIRE;
        }
    }

    /** The theme a press of the hub's theme button shows after {@code current}: the next one that can be drawn now (the Grimoire always can). */
    public static ThemeId next(ThemeId current, java.util.function.Predicate<String> available) {
        ThemeId[] all = ThemeId.values();
        for (int i = 1; i <= all.length; i++) {
            ThemeId c = all[(current.ordinal() + i) % all.length];
            if (c == ThemeId.GRIMOIRE || available.test(c.id())) {
                return c;
            }
        }
        return current;
    }

    /** Saves the look (the hub button and the config file are the same setting). */
    public static void setTheme(ThemeId theme) {
        try {
            HUB_THEME.set(theme);
            HUB_THEME.save();
        } catch (IllegalStateException notLoaded) {
            // the config is not loaded (a test, or too early): the screen keeps the look for this session only
        }
    }

    /** The entry id "Continue reading" opens; empty for none. */
    public static String guideLastEntry() {
        try {
            return GUIDE_LAST_ENTRY.get();
        } catch (IllegalStateException notLoaded) {
            return "";
        }
    }

    /** Saves only a change (B18): it is called on every entry open. */
    public static void setGuideLastEntry(String id) {
        try {
            if (!GUIDE_LAST_ENTRY.get().equals(id)) {
                GUIDE_LAST_ENTRY.set(id);
                GUIDE_LAST_ENTRY.save();
            }
        } catch (IllegalStateException notLoaded) {
            // not loaded: no change
        }
    }

    /** The bookmarks, oldest first; a hand-edited file is cut to {@link GuideMarks#MAX}. */
    public static java.util.List<String> guideBookmarks() {
        try {
            return GUIDE_BOOKMARKS.get().stream().map(String::valueOf).distinct().limit(GuideMarks.MAX).toList(); // a hand-edited twin would jam the star
        } catch (IllegalStateException notLoaded) {
            return java.util.List.of();
        }
    }

    public static void setGuideBookmarks(java.util.List<String> ids) {
        java.util.List<String> next = java.util.List.copyOf(ids.subList(0, Math.min(GuideMarks.MAX, ids.size())));
        try {
            if (!GUIDE_BOOKMARKS.get().equals(next)) { // get() first: set() on an unloaded config throws a NullPointerException, not IllegalStateException
                GUIDE_BOOKMARKS.set(next);
                GUIDE_BOOKMARKS.save();
            }
        } catch (IllegalStateException notLoaded) {
            // not loaded: no change
        }
    }

    /** The Guide's open groups ({@link GuideFolds} keys); empty when not loaded. */
    public static java.util.List<String> guideOpenGroups() {
        try {
            return GUIDE_OPEN_GROUPS.get().stream().map(String::valueOf).distinct().limit(GuideFolds.MAX).toList();
        } catch (IllegalStateException notLoaded) {
            return java.util.List.of();
        }
    }

    public static void setGuideOpenGroups(java.util.List<String> keys) {
        try {
            if (!GUIDE_OPEN_GROUPS.get().equals(keys)) { // get() first: set() on an unloaded config throws a NullPointerException
                GUIDE_OPEN_GROUPS.set(java.util.List.copyOf(keys));
                GUIDE_OPEN_GROUPS.save();
            }
        } catch (IllegalStateException notLoaded) {
            // not loaded: no change
        }
    }

    /** The theme that is drawn for the one chosen: itself when a part registered it and it can be drawn now (Tensura's needs Tensura), else the Grimoire. */
    public static ThemeId resolve(ThemeId chosen, java.util.function.Predicate<String> registered) {
        return registered.test(chosen.id()) ? chosen : ThemeId.GRIMOIRE;
    }
}
