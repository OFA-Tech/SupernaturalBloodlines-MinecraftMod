package net.ofatech.supernaturalbloodlines.shared.admin;

import static net.ofatech.supernaturalbloodlines.shared.admin.SettingKind.BOOL;
import static net.ofatech.supernaturalbloodlines.shared.admin.SettingKind.CHOICE;
import static net.ofatech.supernaturalbloodlines.shared.admin.SettingKind.DOUBLE;
import static net.ofatech.supernaturalbloodlines.shared.admin.SettingKind.INT;
import static net.ofatech.supernaturalbloodlines.shared.admin.SettingKind.LIST;
import static net.ofatech.supernaturalbloodlines.shared.admin.SettingKind.TEXT;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.Part;

/**
 * Every COMMON config key of ours, once: the allow-list of the admin path. The range, default and choices are read from the spec, so no
 * number is copied here. {@code AdminCoverageTest} fails the build for a key that is in a spec and not here, and for a row that no spec has.
 * Game rules we register would be in {@link #RULES}; there are none today.
 */
public final class AdminEntries {
    private static final String MOD = SupernaturalBloodlines.MODID;
    public static final String CORE_FILE = MOD + "-common.toml";
    public static final String VAMPIRISM_TENSURA_FILE = MOD + "-vampirism_tensura.toml";
    public static final String SUPERNATURAL_FILE = MOD + "-supernatural.toml";
    public static final String HUD_FILE = MOD + "-hud.toml";
    public static final String ARTIFACTS_FILE = MOD + "-artifacts.toml";
    public static final String ENCHANTED_CURSES_FILE = MOD + "-enchanted_curses.toml";
    public static final String ENCHANTED_TENSURA_FILE = MOD + "-enchanted_tensura.toml";
    public static final String SPECIES_FILE = MOD + "-species.toml";
    public static final String SPECIES_TENSURA_FILE = MOD + "-species_tensura.toml";
    public static final String CELESTIALS_FILE = MOD + "-celestials.toml";
    public static final String BOSSES_FILE = MOD + "-bosses.toml";
    public static final String EVOLUTION_RITES_FILE = MOD + "-evolution_rites.toml";
    public static final String GROUPS_FILE = MOD + "-groups.toml";
    public static final String RACE_FORMS_FILE = MOD + "-race_forms.toml";
    public static final String MIMICRY_FILE = MOD + "-mimicry.toml";
    public static final String COPIED_FILE = MOD + "-copied_abilities.toml";
    public static final String RACE_MERGE_FILE = MOD + "-race_merge.toml";

    /** The section ids, in the order the page lists them. */
    public static final List<String> SECTIONS = List.of("core", "vampirismTensura", "supernatural", "hud", "artifacts", "enchantedCurses", "species", "enchantedTensura", "speciesTensura", "celestials", "bosses",
            "evolutionRites", "groups", "raceForms", "mimicry", "copiedAbilities", "raceMerge");

    public static final String RESERVED = "reserved: the key does nothing";

    private static final String WEREWOLVES = "werewolves";
    private static final String VAMPIRISM = "vampirism";
    private static final String TENSURA = "tensura";
    private static final String ENCHANTED = "enchanted";
    private static final String OPAC = "openpartiesandclaims";

    // what a species key needs: every species(...) line names one, so a new key cannot be left unclassified
    private static final String[] NO_MOD = {};
    /** The pack, NPC pack, spark, Alpha Trial and gene-awakening keys: only Werewolves-gated code reads them. */
    private static final String[] WOLF_ONLY = {WEREWOLVES};
    private static final String[] OPAC_ONLY = {OPAC};



    public static final List<SettingEntry> ALL;
    public static final List<SettingEntry> RULES = List.of();

    static {
        List<SettingEntry> all = new ArrayList<>();
        for (Part p : Part.values()) {
            all.add(SettingEntry.of(CORE_FILE, "core", "parts." + p.configKey(), BOOL).needsRestart());
        }
        all.add(SettingEntry.of(CORE_FILE, "core", "werewolves.full_form_level", INT).needs(WEREWOLVES));
        all.add(SettingEntry.of(CORE_FILE, "core", "werewolves.moon_bound_werewolves", BOOL).needs(WEREWOLVES));
        all.add(SettingEntry.of(CORE_FILE, "core", "celestial_rite_discount", DOUBLE).needs(ENCHANTED));
        all.add(SettingEntry.of(CORE_FILE, "core", "celestial_mana_factor", DOUBLE).needs(ENCHANTED));

        String vt = "vampirismTensura";
        all.add(SettingEntry.of(VAMPIRISM_TENSURA_FILE, vt, "cure_race", TEXT));
        all.add(SettingEntry.of(VAMPIRISM_TENSURA_FILE, vt, "race_level_floor", LIST));
        all.add(SettingEntry.of(VAMPIRISM_TENSURA_FILE, vt, "werewolf_skill_grants", LIST).needs(WEREWOLVES));
        all.add(SettingEntry.of(VAMPIRISM_TENSURA_FILE, vt, "werewolf_beastfolk_enabled", BOOL).needs(WEREWOLVES));
        all.add(SettingEntry.of(VAMPIRISM_TENSURA_FILE, vt, "tensura_holy_vs_vampire", DOUBLE));

        all.add(SettingEntry.of(SUPERNATURAL_FILE, "supernatural", "rite_complete_signal", BOOL).needs(ENCHANTED));
        all.add(SettingEntry.of(SUPERNATURAL_FILE, "supernatural", "vampire_feed_blood", INT).needs(VAMPIRISM));
        all.add(SettingEntry.of(SUPERNATURAL_FILE, "supernatural", "tweak_sunlight_ignites_vampires", BOOL).needs(VAMPIRISM));
        all.add(SettingEntry.of(SUPERNATURAL_FILE, "supernatural", "tweak_cleansing_altar_disabled", BOOL).withClientCopy().needs(VAMPIRISM));
        all.add(SettingEntry.of(SUPERNATURAL_FILE, "supernatural", "tweak_hostile_mobs_attack_vampires", BOOL).needs(VAMPIRISM));
        all.add(SettingEntry.of(SUPERNATURAL_FILE, "supernatural", "skill_map_previews", BOOL).withClientCopy().needs(VAMPIRISM));
        all.add(SettingEntry.of(SUPERNATURAL_FILE, "supernatural", "show_accurate_skills", BOOL).withClientCopy().needs(VAMPIRISM));
        all.add(SettingEntry.of(SUPERNATURAL_FILE, "supernatural", "tweak_skeletons_attack_werewolves", BOOL).needs(WEREWOLVES));
        all.add(SettingEntry.of(SUPERNATURAL_FILE, "supernatural", "witch_spells", BOOL).needs(ENCHANTED));
        all.add(SettingEntry.of(SUPERNATURAL_FILE, "supernatural", "witch_mana_max", INT).needs(ENCHANTED));
        all.add(SettingEntry.of(SUPERNATURAL_FILE, "supernatural", "witch_mana_regen_per_second", DOUBLE).needs(ENCHANTED));
        all.add(SettingEntry.of(SUPERNATURAL_FILE, "supernatural", "witch_siphon_per_mana", DOUBLE).needs(ENCHANTED));
        all.add(SettingEntry.of(SUPERNATURAL_FILE, "supernatural", "witch_magicule_per_mana", DOUBLE).needs(TENSURA, ENCHANTED));
        all.add(SettingEntry.of(SUPERNATURAL_FILE, "supernatural", "witch_tensura_boost", BOOL).needs(TENSURA, ENCHANTED));
        all.add(SettingEntry.of(SUPERNATURAL_FILE, "supernatural", "witch_vados_destroys_blocks", BOOL).needs(ENCHANTED));

        all.add(SettingEntry.of(HUD_FILE, "hud", "rate_limit_per_second", INT));
        all.add(SettingEntry.of(HUD_FILE, "hud", "bite_reach", DOUBLE).needs(VAMPIRISM));
        all.add(SettingEntry.of(HUD_FILE, "hud", "bite_drain_link", BOOL).needs(VAMPIRISM, TENSURA));
        all.add(SettingEntry.of(HUD_FILE, "hud", "wheel_enabled", BOOL));
        all.add(SettingEntry.of(HUD_FILE, "hud", "wheel_catalogue_interval_ticks", INT));
        all.add(SettingEntry.of(HUD_FILE, "hud", "wheel_unslotted_tensura", BOOL).needs(TENSURA));
        all.add(SettingEntry.of(HUD_FILE, "hud", "wheel_dedup_enabled", BOOL));
        all.add(SettingEntry.of(HUD_FILE, "hud", "wheel_stack_guard_enabled", BOOL));
        all.add(SettingEntry.of(HUD_FILE, "hud", "mixins.next_preset_active", BOOL).needs(TENSURA));
        all.add(SettingEntry.of(HUD_FILE, "hud", "mixins.tensura_feed_fills_blood", BOOL).needs(VAMPIRISM, TENSURA));
        all.add(SettingEntry.of(HUD_FILE, "hud", "mixins.hide_in_controls_mixin", BOOL).hide(RESERVED));

        all.add(SettingEntry.of(ARTIFACTS_FILE, "artifacts", "artifacts.compass_doppelganger_range", INT));
        for (String ward : new String[] {"ward_enabled", "ward_falls_on_owner_death", "ward_affects_mobs", "ward_blocks_werewolves", "ward_expel_on_revoke",
                "ward_spoken_invites", "ward_door_enabled", "ward_alert_owner", "ward_use_claims"}) {
            SettingEntry row = SettingEntry.of(ARTIFACTS_FILE, "artifacts", "artifacts." + ward, BOOL);
            all.add(switch (ward) {
                case "ward_blocks_werewolves" -> row.needs(WEREWOLVES);
                case "ward_use_claims" -> row.needs(OPAC);
                default -> row;
            });
        }
        all.add(SettingEntry.of(ARTIFACTS_FILE, "artifacts", "artifacts.touch_weaknesses", BOOL));
        for (String ward : new String[] {"ward_radius", "ward_max_per_owner", "ward_max_invites", "ward_expel_seconds"}) {
            all.add(SettingEntry.of(ARTIFACTS_FILE, "artifacts", "artifacts." + ward, INT));
        }
        for (String curse : new String[] {"insanity_enabled", "susceptibility_enabled"}) {
            all.add(SettingEntry.of(ENCHANTED_CURSES_FILE, "enchantedCurses", "enchanted_curses." + curse, BOOL));
        }
        for (String curse : new String[] {"insanity_interval_seconds", "susceptibility_extra_percent", "susceptibility_max_percent"}) {
            all.add(SettingEntry.of(ENCHANTED_CURSES_FILE, "enchantedCurses", "enchanted_curses." + curse, INT));
        }

        species(all, "max_originals_per_world", INT, NO_MOD);
        species(all, "transition_ticks", INT, NO_MOD);
        species(all, "vampire_blood_ticks", INT, NO_MOD);
        species(all, "bite_vampire_cost", INT, NO_MOD);
        species(all, "max_five", INT, NO_MOD);
        species(all, "only_alphas_turn", BOOL, WOLF_ONLY);
        species(all, "max_stacked_sparks", INT, WOLF_ONLY);
        species(all, "duel_reconnect_seconds", INT, WOLF_ONLY);
        species(all, "left_pack_grace_minutes", INT, WOLF_ONLY);
        species(all, "absent_leader_days", INT, NO_MOD);
        species(all, "opac_link_enabled", BOOL, OPAC_ONLY);
        species(all, "witch_bonus_enabled", BOOL, NO_MOD);
        species(all, "siphoner_chance", DOUBLE, NO_MOD);
        species(all, "original_line_death", BOOL, NO_MOD);
        species(all, "original_visibility", CHOICE, NO_MOD);
        species(all, "line_rites_enabled", BOOL, NO_MOD);
        species(all, "npc_line_weights", LIST, NO_MOD);
        species(all, "imprisonment_ring_max_radius", INT, NO_MOD);
        species(all, "imprisonment_rite_seconds", INT, NO_MOD);
        species(all, "latent_gene_chance", DOUBLE, WOLF_ONLY);
        species(all, "alpha_bite_death_chance", DOUBLE, WOLF_ONLY);
        species(all, "lunar_eclipse_chance", DOUBLE, WOLF_ONLY);
        species(all, "ripper_enabled", BOOL, NO_MOD);
        species(all, "ripper_base_chance", DOUBLE, NO_MOD);
        species(all, "ripper_sire_chance", DOUBLE, NO_MOD);
        species(all, "doppelganger_gene_chance", DOUBLE, NO_MOD);
        species(all, "doppelganger_villager_chance", DOUBLE, NO_MOD);
        species(all, "witch_gene_chance", DOUBLE, NO_MOD);
        species(all, "siphoner_gene_chance", DOUBLE, NO_MOD);
        species(all, "vampire_lineage_gene_chance", DOUBLE, NO_MOD);
        for (String line : net.ofatech.supernaturalbloodlines.core.bloodline.Genes.WITCH_LINE) {
            species(all, net.ofatech.supernaturalbloodlines.core.bloodline.Genes.chanceKey(line), DOUBLE, NO_MOD);
        }
        species(all, "gene_visibility", CHOICE, NO_MOD);
        species(all, "doppelganger_rite_taglock", CHOICE, NO_MOD);
        species(all, "hybrid_transition_blood", CHOICE, NO_MOD);
        species(all, "full_moon_sleep", CHOICE, NO_MOD);
        species(all, "delayed_awakening_nights", INT, WOLF_ONLY);
        for (String key : List.of("npc_packs_enabled", "npc_pack_dawn_despawn", "npc_alpha_spark_enabled", "moonblood_surge_enabled", "wolf_spirits_enabled")) {
            species(all, key, BOOL, WOLF_ONLY);
        }
        for (String key : List.of("npc_recruit_enabled", "npc_hunt_trips", "npc_chest_sort")) {
            species(all, key, BOOL, WOLF_ONLY);
        }
        for (String key : List.of("max_npc_members_per_player", "max_npc_members_per_pack", "npc_hunt_period_minutes")) {
            species(all, key, INT, WOLF_ONLY);
        }
        for (String key : List.of("npc_weight_brother", "npc_weight_tensura", "npc_bonus_share")) {
            species(all, key, DOUBLE, WOLF_ONLY);
        }
        species(all, "bottle_blood_cooldown_seconds", INT, NO_MOD);
        species(all, "bottle_blood_health_cost", DOUBLE, NO_MOD);
        species(all, "bottle_blood_daily_limit", INT, NO_MOD);
        species(all, "original_bottle_blood_cooldown_seconds", INT, NO_MOD);
        species(all, "give_blood_cooldown_seconds", INT, NO_MOD);
        species(all, "force_feed_health_limit", DOUBLE, NO_MOD);
        species(all, "forced_rites", BOOL, NO_MOD);
        species(all, "npc_force_feed", BOOL, NO_MOD);
        species(all, "klaus_makes_hybrids", BOOL, NO_MOD);
        species(all, "phoenix_sword", BOOL, NO_MOD);
        species(all, "eight_lives", BOOL, NO_MOD);
        species(all, "hunters_curse", BOOL, NO_MOD);
        species(all, "forced_rite_cost_multiplier", DOUBLE, NO_MOD);
        species(all, "vampire_blood_buff_enabled", BOOL, NO_MOD);
        species(all, "vampire_blood_regen_cooldown_seconds", INT, NO_MOD);
        species(all, "rip_heart_health", DOUBLE, NO_MOD);
        species(all, "rip_heart_cooldown_seconds", INT, NO_MOD);
        species(all, "neck_snap_cooldown_seconds", INT, NO_MOD);
        species(all, "neck_snap_grace_seconds", INT, NO_MOD);
        species(all, "hybrid_leap_range", DOUBLE, NO_MOD);
        species(all, "hybrid_leap_damage", DOUBLE, NO_MOD);
        species(all, "hybrid_leap_weakness_ticks", INT, NO_MOD);
        species(all, "hybrid_leap_cooldown_seconds", INT, NO_MOD);
        species(all, "neck_snap_kill_health", DOUBLE, NO_MOD);
        species(all, "neck_snap_stagger_ticks", INT, NO_MOD);
        species(all, "neck_snap_vampire_seconds", INT, NO_MOD);
        species(all, "neck_snap_augustine_seconds", INT, NO_MOD);
        species(all, "neck_snap_hybrid_seconds", INT, NO_MOD);
        species(all, "neck_snap_original_seconds", INT, NO_MOD);
        species(all, "venom_sick_after_ticks", INT, NO_MOD);
        species(all, "augustine_attack_bonus", DOUBLE, NO_MOD);
        species(all, "augustine_extra_health", DOUBLE, NO_MOD);
        species(all, "augustine_blood_from_vampire_factor", DOUBLE, NO_MOD);
        species(all, "augustine_blood_from_other_factor", DOUBLE, NO_MOD);
        species(all, "hybrid_pack_moon_control", BOOL, WOLF_ONLY);
        species(all, "locator_enabled", BOOL, NO_MOD);
        species(all, "locator_tell_target", BOOL, NO_MOD);
        species(all, "locator_minutes", INT, NO_MOD);
        species(all, "locator_range", INT, NO_MOD);
        species(all, "locator_blur", INT, NO_MOD);
        species(all, "alpha_trial_enabled", BOOL, WOLF_ONLY);
        species(all, "alpha_trial_min_level", INT, WOLF_ONLY);
        species(all, "alpha_trial_hp_factor", DOUBLE, WOLF_ONLY);
        for (String key : List.of("npc_pack_chance", "npc_lone_wolf_chance", "npc_pack_alpha_chance", "feral_attack_factor", "feral_speed_factor")) {
            species(all, key, DOUBLE, WOLF_ONLY);
        }
        for (String key : List.of("npc_pack_min_size", "npc_pack_max_size", "npc_max_packs_per_night", "weak_spark_grow_days", "weak_spark_max_held", "weak_spark_cooldown_days")) {
            species(all, key, INT, WOLF_ONLY);
        }

        String et = "enchantedTensura";
        all.add(SettingEntry.of(ENCHANTED_TENSURA_FILE, et, "spirit_communion_enabled", BOOL));
        for (String key : List.of("spirit_communion_ep_cost", "spirit_communion_cooldown_days", "spirit_communion_arena_radius", "spirit_communion_time_limit_ticks")) {
            all.add(SettingEntry.of(ENCHANTED_TENSURA_FILE, et, key, INT));
        }
        for (String key : List.of("spirit_communion_ifrit_requires_clear_sky", "spirit_communion_undine_requires_rain", "spirit_communion_sylphide_requires_height",
                "spirit_communion_war_gnome_requires_underground", "spirit_communion_light_requires_noon", "spirit_communion_dark_requires_midnight")) {
            all.add(SettingEntry.of(ENCHANTED_TENSURA_FILE, et, key, BOOL));
        }

        String st = "speciesTensura";
        all.add(SettingEntry.of(SPECIES_TENSURA_FILE, st, "layers", LIST).withClientCopy());
        all.add(SettingEntry.of(SPECIES_TENSURA_FILE, st, "rank_skills", LIST));
        all.add(SettingEntry.of(SPECIES_TENSURA_FILE, st, "human_like_dynamic", BOOL));
        all.add(SettingEntry.of(SPECIES_TENSURA_FILE, st, "humanlike_by_evolution", BOOL));
        all.add(SettingEntry.of(SPECIES_TENSURA_FILE, st, "human_like_extra", LIST));
        all.add(SettingEntry.of(SPECIES_TENSURA_FILE, st, "human_like_removed", LIST));
        all.add(SettingEntry.of(SPECIES_TENSURA_FILE, st, "undead_treatment_enabled", BOOL).withClientCopy());
        all.add(SettingEntry.of(SPECIES_TENSURA_FILE, st, "apex_evolutions_enabled", BOOL).withClientCopy());
        all.add(SettingEntry.of(SPECIES_TENSURA_FILE, st, "evolution_progress_multiplier", DOUBLE));
        all.add(SettingEntry.of(SPECIES_TENSURA_FILE, st, "sire_subordinate_link_enabled", BOOL));
        all.add(SettingEntry.of(SPECIES_TENSURA_FILE, st, "tensura_subordinates_join", BOOL));
        all.add(SettingEntry.of(SPECIES_TENSURA_FILE, st, "max_tensura_members_per_pack", INT));
        all.add(SettingEntry.of(SPECIES_TENSURA_FILE, st, "sire_naming_enabled", BOOL));
        all.add(SettingEntry.of(SPECIES_TENSURA_FILE, st, "severance_clears_name", BOOL));
        all.add(SettingEntry.of(SPECIES_TENSURA_FILE, st, "resire_naming_reward", BOOL));

        String ce = "celestials";
        all.add(SettingEntry.of(CELESTIALS_FILE, ce, "blood_moon_bite_bonus", DOUBLE));
        all.add(SettingEntry.of(CELESTIALS_FILE, ce, "blood_moon_pack_chance_factor", DOUBLE));
        all.add(SettingEntry.of(CELESTIALS_FILE, ce, "blue_moon_rite_cost", DOUBLE));
        all.add(SettingEntry.of(CELESTIALS_FILE, ce, "super_moon_rite_cost", DOUBLE));
        all.add(SettingEntry.of(CELESTIALS_FILE, ce, "super_blue_skips_forced_shift", BOOL));
        String bo = "bosses";
        all.add(SettingEntry.of(BOSSES_FILE, bo, "boss_check_seconds", INT));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "boss_bars_enabled", BOOL));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "original_return_days", INT));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "npc_original_stake_needs_open", BOOL));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "boss_reward_on", CHOICE));
        for (net.ofatech.supernaturalbloodlines.core.boss.BossId boss : net.ofatech.supernaturalbloodlines.core.boss.BossId.values()) {
            all.add(SettingEntry.of(BOSSES_FILE, bo, boss.id() + "_enabled", BOOL));
        }
        all.add(SettingEntry.of(BOSSES_FILE, bo, "boss_health_factor", DOUBLE));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "boss_damage_factor", DOUBLE));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "mikael_min_rung", INT));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "mikael_night_chance", DOUBLE));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "mikael_stakes_originals", BOOL));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "klaus_chance_per_full_moon", DOUBLE));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "klaus_hunts_players", BOOL));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "klaus_warning_seconds", INT));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "elijah_chance_per_day", DOUBLE));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "elijah_oath_days", INT));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "elixir_heal_fraction", DOUBLE));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "rebekah_delay_seconds", INT));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "kol_min_mark", INT));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "kol_cloak_minutes", INT));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "kol_grimoire_sp", INT));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "finn_chance_per_eclipse", DOUBLE));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "finn_ritual_seconds", INT));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "link_seconds", INT));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "link_damage_share", DOUBLE));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "deucalion_min_sparks", INT));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "deucalion_sparks", INT));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "deucalion_pack_alphas", INT));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "deucalion_respawn", BOOL));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "deucalion_respawn_days", INT));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "peter_house_enabled", BOOL));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "peter_house_chance", DOUBLE));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "peter_feral_full_moon", BOOL));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "peter_respawn", BOOL));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "peter_respawn_days", INT));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "beast_host_chance", DOUBLE));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "beast_respects_ash", BOOL));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "beast_returns_once", BOOL));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "beast_spirit_seconds", INT));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "beast_roar_range", INT));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "beast_roar_seconds", INT));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "beast_roar_cooldown_seconds", INT));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "boss_transform_animations", BOOL));
        all.add(SettingEntry.of(BOSSES_FILE, bo, "boss_faction_fights", BOOL));
        String er = "evolutionRites";
        for (String key : List.of("rites_enabled", "ultimate_rites_enabled", "announce_ultimates", "mastery_enabled")) {
            all.add(SettingEntry.of(EVOLUTION_RITES_FILE, er, key, BOOL));
        }
        all.add(SettingEntry.of(EVOLUTION_RITES_FILE, er, "disabled_recipes", LIST));
        for (String key : List.of("mastery_ep_common", "mastery_ep_extra", "mastery_ep_unique", "mastery_ep_ultimate")) {
            all.add(SettingEntry.of(EVOLUTION_RITES_FILE, er, key, DOUBLE));
        }
        all.add(SettingEntry.of(EVOLUTION_RITES_FILE, er, "mastery_cooldown_days", INT));
        all.add(SettingEntry.of(EVOLUTION_RITES_FILE, er, "mastery_refused_skills", LIST));
        for (String tier : List.of("common", "extra", "unique", "ultimate")) {
            all.add(SettingEntry.of(EVOLUTION_RITES_FILE, er, "mastery_sacrifice_" + tier, LIST));
        }
        String gr = "groups";
        for (String key : List.of("groups_enabled", "clans_enabled", "covens_enabled", "open_founding")) {
            all.add(SettingEntry.of(GROUPS_FILE, gr, key, BOOL));
        }
        all.add(SettingEntry.of(GROUPS_FILE, gr, "max_members", INT));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "link_enabled", BOOL));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "link_member_share", DOUBLE));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "channel_cap", INT));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "channel_other_factor", DOUBLE));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "channel_regen_minutes", INT));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "ep_keep_percent", INT));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "potency_max_bonus", DOUBLE));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "potency_falloff", DOUBLE));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "tier1_members", INT));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "tier2_members", INT));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "tier3_members", INT));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "link_window_seconds", INT));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "link_death_damage_percent", INT));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "link_death_lethal", BOOL));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "link_shaken_minutes", INT));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "elder_min_days", INT));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "members_per_elder", INT));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "vote_hours", INT));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "election_cooldown_days", INT));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "shun_days", INT));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "moonlight_ring_enabled", BOOL));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "sun_ring_forge_enabled", BOOL));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "sun_ring_day_walker_only", BOOL));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "mastery_ultimate_circle", INT));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "grand_rites_enabled", BOOL));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "grand_rite_cooldown_hours", INT));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "grand_rite_radius", INT));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "fete_minutes", INT));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "harvest_xp_levels", INT));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "harvest_max_blocks", INT));
        for (String key : List.of("daywalker_days", "exile_days", "charter_min_members", "charter_lost_days", "challenger_min_days", "contest_cooldown_days",
                "contest_accept_minutes", "contest_min_minutes", "contest_max_hours", "feed_share_percent", "feed_share_max", "feed_share_radius",
                "feed_share_cap_per_minute", "sireline_bonus_percent", "sireline_bonus_max_percent")) {
            all.add(SettingEntry.of(GROUPS_FILE, gr, key, INT));
        }
        all.add(SettingEntry.of(GROUPS_FILE, gr, "charter_enabled", BOOL));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "feed_share_enabled", BOOL));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "charter_forge_cost", LIST));
        for (String key : List.of("brotherhood_enabled", "lead_by_mark", "sight_share_enabled", "code_enabled", "curse_extends_enabled", "kol_warning_enabled")) {
            all.add(SettingEntry.of(GROUPS_FILE, gr, key, BOOL));
        }
        for (String key : List.of("arms_percent", "arms_max_percent", "arms_radius", "sight_radius", "code_mark_penalty_percent", "code_breaker_hours", "code_strikes",
                "code_strikes_days", "code_exile_days", "brotherhood_curse_hours")) {
            all.add(SettingEntry.of(GROUPS_FILE, gr, key, INT));
        }
        for (String key : List.of("multi_type_groups", "join_rules_enabled", "release_unfit_members", "coven_npcs_enabled")) {
            all.add(SettingEntry.of(GROUPS_FILE, gr, key, BOOL));
        }
        for (String key : List.of("release_grace_seconds", "circle_npcs_per_member")) {
            all.add(SettingEntry.of(GROUPS_FILE, gr, key, INT));
        }
        // plan 23 Task 10: race mapper config
        String rm = "supernaturalbloodlines-race_mapper.toml";
        for (String key : List.of("race_map_enabled", "race_map_ghoul", "race_map_wolves", "race_map_beastfolk", "race_map_login",
                "bloodfiend_to_vampire", "direwolf_to_werewolf", "spirit_wolf_to_werewolf")) {
            all.add(SettingEntry.of(rm, "speciesTensura", key, BOOL));
        }
        all.add(SettingEntry.of(rm, "speciesTensura", "bloodfiend_level_floors", LIST));
        String rf = "raceForms";
        all.add(SettingEntry.of(RACE_FORMS_FILE, rf, "enabled", BOOL));
        all.add(SettingEntry.of(RACE_FORMS_FILE, rf, "switch_cooldown_ticks", INT));
        all.add(SettingEntry.of(RACE_FORMS_FILE, rf, "human_form_penalty", DOUBLE));
        all.add(SettingEntry.of(RACE_FORMS_FILE, rf, "feast_hunger_factor", DOUBLE));
        for (String rite : List.of("moon_bound", "feast", "cocoon", "carved_body", "flesh", "shrink", "shed_skin", "second_shape")) {
            all.add(SettingEntry.of(RACE_FORMS_FILE, rf, "ep_" + rite, DOUBLE));
        }
        String mm = "mimicry";
        all.add(SettingEntry.of(MIMICRY_FILE, mm, "enabled", BOOL));
        all.add(SettingEntry.of(MIMICRY_FILE, mm, "cooldown_ticks", INT));
        all.add(SettingEntry.of(MIMICRY_FILE, mm, "mist_shield", DOUBLE));
        all.add(SettingEntry.of(MIMICRY_FILE, mm, "max_forms", INT));
        all.add(SettingEntry.of(MIMICRY_FILE, mm, "traits", BOOL));
        all.add(SettingEntry.of(MIMICRY_FILE, mm, "kin_ignore", BOOL));
        String ca = "copiedAbilities";
        for (String key : List.of("enabled", "abilities", "traits", "heuristics", "copy_enabled", "copy_allow_extra", "copy_allow_unique", "copy_allow_ultimate")) {
            all.add(SettingEntry.of(COPIED_FILE, ca, key, BOOL));
        }
        all.add(SettingEntry.of(COPIED_FILE, ca, "cost_factor", DOUBLE));
        all.add(SettingEntry.of(COPIED_FILE, ca, "cooldown_factor", DOUBLE));
        all.add(SettingEntry.of(COPIED_FILE, ca, "copy_chance", DOUBLE));
        all.add(SettingEntry.of(COPIED_FILE, ca, "copy_cost", INT));
        all.add(SettingEntry.of(COPIED_FILE, ca, "copy_max", INT));
        all.add(SettingEntry.of(RACE_MERGE_FILE, "raceMerge", "race_merge", BOOL));
        ALL = List.copyOf(all);
    }

    private AdminEntries() {}

    /** A species key; {@code needs} ({@link #NO_MOD}, {@link #WOLF_ONLY}, {@link #OPAC_ONLY}) names the mods of the only code that reads it. */
    private static void species(List<SettingEntry> all, String key, SettingKind kind, String[] needs) {
        SettingEntry row = SettingEntry.of(SPECIES_FILE, "species", "species." + key, kind);
        all.add(needs.length == 0 ? row : row.needs(needs));
    }

    /** A config key or a game rule by id; hidden rows are found too (the caller refuses them). */
    public static Optional<SettingEntry> find(String id) {
        return find(ALL, RULES, id);
    }

    public static Optional<SettingEntry> find(List<SettingEntry> keys, List<SettingEntry> rules, String id) {
        return java.util.stream.Stream.concat(keys.stream(), rules.stream()).filter(e -> e.id().equals(id)).findFirst();
    }
}
