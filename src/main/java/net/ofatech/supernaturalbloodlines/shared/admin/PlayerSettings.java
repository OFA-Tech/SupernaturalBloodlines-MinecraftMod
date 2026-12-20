package net.ofatech.supernaturalbloodlines.shared.admin;

import java.util.List;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * The CLIENT config keys: each player's own, never sent to the server. They belong on the Settings page, not the Admin page.
 * {@code AdminCoverageTest} fails the build for a CLIENT key that is not listed here.
 */
public final class PlayerSettings {
    public static final String HUB_FILE = SupernaturalBloodlines.MODID + "-hub-client.toml";
    public static final String HUD_FILE = SupernaturalBloodlines.MODID + "-hud-client.toml";

    /** The CLIENT keys the Settings page edits, in page order; the player's own, never sent to the server. A key with needs shows only with those mods. */
    public static final List<SettingEntry> ENTRIES = List.of(
            SettingEntry.of(HUB_FILE, "look", "hub_theme", SettingKind.CHOICE),
            SettingEntry.of(HUB_FILE, "look", "open_on", SettingKind.CHOICE),
            SettingEntry.of(HUB_FILE, "look", "reduce_motion", SettingKind.BOOL),
            SettingEntry.of(HUD_FILE, "hud", "hud_enabled", SettingKind.BOOL),
            SettingEntry.of(HUD_FILE, "hud", "hud_visibility", SettingKind.CHOICE),
            SettingEntry.of(HUD_FILE, "hud", "sprint_leap", SettingKind.BOOL).needs("werewolves"),
            SettingEntry.of(HUD_FILE, "hud", "hide_covered_keys", SettingKind.BOOL),
            SettingEntry.of(HUD_FILE, "hud", "contextual_wheel_actions", SettingKind.BOOL),
            SettingEntry.of(HUD_FILE, "hud", "hide_vampirism_inventory_button", SettingKind.BOOL).needs("vampirism"),
            SettingEntry.of(HUD_FILE, "hud", "hide_tensura_skill_hud", SettingKind.BOOL).needs("tensura"),
            SettingEntry.of(HUD_FILE, "hud", "blood_in_food_spot", SettingKind.BOOL).needs("tensura", "vampirism"),
            SettingEntry.of(HUD_FILE, "hud", "mode", SettingKind.CHOICE),
            SettingEntry.of(HUD_FILE, "hud", "tracker_anchor", SettingKind.CHOICE),
            SettingEntry.of(HUD_FILE, "hud", "toast_anchor", SettingKind.CHOICE),
            SettingEntry.of(HUD_FILE, "hud", "wheel_tap_ms", SettingKind.INT),
            SettingEntry.of(HUD_FILE, "hud", "wheel_remember_last", SettingKind.BOOL),
            SettingEntry.of(HUD_FILE, "hud", "wheel", SettingKind.CHOICE).needs("infinity"));

    /** Client keys that are in a spec only so an old value can be read once and moved to a new key; not on the Settings page. */
    public static final List<String> LEGACY = List.of(SettingEntry.of(HUD_FILE, "hud", "infinity_compat_enabled", SettingKind.BOOL).id());

    /** Client keys the hub writes itself to remember the player's place (the Guide's last entry and bookmarks); not settings, so not on the Settings page. */
    public static final List<String> STATE = List.of(HUB_FILE + ":guide_last_entry", HUB_FILE + ":guide_bookmarks", HUB_FILE + ":guide_open_groups");

    public static final List<String> ALL = ENTRIES.stream().map(SettingEntry::id).toList();

    private PlayerSettings() {}
}
