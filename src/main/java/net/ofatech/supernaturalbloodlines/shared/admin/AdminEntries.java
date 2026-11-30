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
    public static final String VAMPIRISM_ENCHANTED_FILE = MOD + "-vampirism_enchanted.toml";
    public static final String SPECIES_FILE = MOD + "-species.toml";
    public static final String SPECIES_TENSURA_FILE = MOD + "-species_tensura.toml";
    public static final String CELESTIALS_FILE = MOD + "-celestials.toml";
    public static final String BOSSES_FILE = MOD + "-bosses.toml";
    public static final String EVOLUTION_RITES_FILE = MOD + "-evolution_rites.toml";
    public static final String GROUPS_FILE = MOD + "-groups.toml";

    /** The section ids, in the order the page lists them. */
    public static final List<String> SECTIONS = List.of("core", "vampirismTensura", "supernatural", "hud", "artifacts", "vampirismEnchanted", "species", "speciesTensura", "celestials", "bosses",
            "evolutionRites", "groups");

    public static final String RESERVED = "reserved: the key does nothing";

    private static final String WEREWOLVES = "werewolves";
    private static final String VAMPIRISM = "vampirism";
    private static final String TENSURA = "tensura";
    private static final String ENCHANTED = "enchanted";
    private static final String OPAC = "openpartiesandclaims";

    /**
     * Species keys that only Werewolves-gated code reads (the pack, NPC pack, spark, Alpha Trial and gene-awakening classes SpeciesPart registers behind
     * {@code isLoaded("werewolves")}, or rank and pack-bonus code that acts only on a werewolf). Keys that other code also reads stay out: absent_leader_days
     * (clan charters), the doppelganger and locator keys, full_moon_sleep (everyone mode), venom_sick_after_ticks (the command can give the venom) and the hybrid ones.
     */
    private static final java.util.Set<String> WEREWOLF_ONLY = java.util.Set.of("npc_packs_enabled", "npc_pack_chance", "npc_lone_wolf_chance", "npc_pack_alpha_chance",
            "npc_pack_min_size", "npc_pack_max_size", "npc_max_packs_per_night", "npc_pack_dawn_despawn", "feral_attack_factor", "feral_speed_factor", "npc_alpha_spark_enabled",
            "weak_spark_grow_days", "weak_spark_max_held", "weak_spark_cooldown_days", "moonblood_surge_enabled", "wolf_spirits_enabled", "hybrid_pack_moon_control",
            "alpha_trial_enabled", "alpha_trial_min_level", "alpha_trial_hp_factor", "npc_recruit_enabled", "max_npc_members_per_player", "max_npc_members_per_pack",
            "npc_hunt_trips", "npc_hunt_period_minutes", "npc_chest_sort", "npc_weight_brother", "npc_weight_tensura", "npc_bonus_share", "only_alphas_turn",
            "max_stacked_sparks", "duel_reconnect_seconds", "left_pack_grace_minutes", "alpha_bite_death_chance", "lunar_eclipse_chance", "delayed_awakening_nights",
            "latent_gene_chance");

    public static final List<SettingEntry> ALL;
    public static final List<SettingEntry> RULES = List.of();

    static {
        List<SettingEntry> all = new ArrayList<>();
        for (Part p : Part.values()) {
            all.add(SettingEntry.of(CORE_FILE, "core", "parts." + p.configKey(), BOOL).needsRestart());
        }
        all.add(SettingEntry.of(CORE_FILE, "core", "werewolves.full_form_level", INT).needs(WEREWOLVES));
        all.add(SettingEntry.of(CORE_FILE, "core", "werewolves.moon_bound_werewolves", BOOL).needs(WEREWOLVES));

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
        all.add(SettingEntry.of(SUPERNATURAL_FILE, "supernatural", "tweak_skeletons_attack_werewolves", BOOL).needs(WEREWOLVES));

        all.add(SettingEntry.of(HUD_FILE, "hud", "rate_limit_per_second", INT));
        all.add(SettingEntry.of(HUD_FILE, "hud", "bite_reach", DOUBLE).needs(VAMPIRISM));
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
        for (String ward : new String[] {"ward_radius", "ward_max_per_owner", "ward_max_invites", "ward_expel_seconds"}) {
            all.add(SettingEntry.of(ARTIFACTS_FILE, "artifacts", "artifacts." + ward, INT));
        }
        for (String curse : new String[] {"insanity_enabled", "susceptibility_enabled"}) {
            all.add(SettingEntry.of(VAMPIRISM_ENCHANTED_FILE, "vampirismEnchanted", "vampirism_enchanted." + curse, BOOL));
        }
        for (String curse : new String[] {"insanity_interval_seconds", "susceptibility_extra_percent", "susceptibility_max_percent"}) {
            all.add(SettingEntry.of(VAMPIRISM_ENCHANTED_FILE, "vampirismEnchanted", "vampirism_enchanted." + curse, INT));
        }

        species(all, "max_originals_per_world", INT);
        species(all, "transition_ticks", INT);
        species(all, "vampire_blood_ticks", INT);
        species(all, "bite_vampire_cost", INT);
        species(all, "max_five", INT);
        species(all, "only_alphas_turn", BOOL);
        species(all, "max_stacked_sparks", INT);
        species(all, "duel_reconnect_seconds", INT);
        species(all, "left_pack_grace_minutes", INT);
        species(all, "absent_leader_days", INT);
        species(all, "opac_link_enabled", BOOL);
        species(all, "witch_bonus_enabled", BOOL);
        species(all, "siphoner_chance", DOUBLE);
        species(all, "original_line_death", BOOL);
        species(all, "original_visibility", CHOICE);
        species(all, "line_rites_enabled", BOOL);
        species(all, "npc_line_weights", LIST);
        species(all, "imprisonment_ring_max_radius", INT);
        species(all, "imprisonment_rite_seconds", INT);
        species(all, "latent_gene_chance", DOUBLE);
        species(all, "alpha_bite_death_chance", DOUBLE);
        species(all, "lunar_eclipse_chance", DOUBLE);
        species(all, "doppelganger_gene_chance", DOUBLE);
        species(all, "doppelganger_villager_chance", DOUBLE);
        species(all, "gene_visibility", CHOICE);
        species(all, "doppelganger_rite_taglock", CHOICE);
        species(all, "hybrid_transition_blood", CHOICE);
        species(all, "full_moon_sleep", CHOICE);
        species(all, "delayed_awakening_nights", INT);
        for (String key : List.of("npc_packs_enabled", "npc_pack_dawn_despawn", "npc_alpha_spark_enabled", "moonblood_surge_enabled", "wolf_spirits_enabled")) {
            species(all, key, BOOL);
        }
        for (String key : List.of("npc_recruit_enabled", "npc_hunt_trips", "npc_chest_sort")) {
            species(all, key, BOOL);
        }
        for (String key : List.of("max_npc_members_per_player", "max_npc_members_per_pack", "npc_hunt_period_minutes")) {
            species(all, key, INT);
        }
        for (String key : List.of("npc_weight_brother", "npc_weight_tensura", "npc_bonus_share")) {
            species(all, key, DOUBLE);
        }
        species(all, "bottle_blood_cooldown_seconds", INT);
        species(all, "bottle_blood_health_cost", DOUBLE);
        species(all, "bottle_blood_daily_limit", INT);
        species(all, "give_blood_cooldown_seconds", INT);
        species(all, "force_feed_health_limit", DOUBLE);
        species(all, "vampire_blood_buff_enabled", BOOL);
        species(all, "vampire_blood_regen_cooldown_seconds", INT);
        species(all, "rip_heart_health", DOUBLE);
        species(all, "rip_heart_cooldown_seconds", INT);
        species(all, "neck_snap_cooldown_seconds", INT);
        species(all, "neck_snap_grace_seconds", INT);
        species(all, "hybrid_leap_range", DOUBLE);
        species(all, "hybrid_leap_damage", DOUBLE);
        species(all, "hybrid_leap_weakness_ticks", INT);
        species(all, "hybrid_leap_cooldown_seconds", INT);
        species(all, "neck_snap_kill_health", DOUBLE);
        species(all, "neck_snap_stagger_ticks", INT);
        species(all, "neck_snap_vampire_seconds", INT);
        species(all, "neck_snap_augustine_seconds", INT);
        species(all, "neck_snap_hybrid_seconds", INT);
        species(all, "neck_snap_original_seconds", INT);
        species(all, "venom_sick_after_ticks", INT);
        species(all, "augustine_attack_bonus", DOUBLE);
        species(all, "augustine_extra_health", DOUBLE);
        species(all, "augustine_blood_from_vampire_factor", DOUBLE);
        species(all, "augustine_blood_from_other_factor", DOUBLE);
        species(all, "hybrid_pack_moon_control", BOOL);
        species(all, "locator_enabled", BOOL);
        species(all, "locator_tell_target", BOOL);
        species(all, "locator_minutes", INT);
        species(all, "locator_range", INT);
        species(all, "locator_blur", INT);
        species(all, "alpha_trial_enabled", BOOL);
        species(all, "alpha_trial_min_level", INT);
        species(all, "alpha_trial_hp_factor", DOUBLE);
        for (String key : List.of("npc_pack_chance", "npc_lone_wolf_chance", "npc_pack_alpha_chance", "feral_attack_factor", "feral_speed_factor")) {
            species(all, key, DOUBLE);
        }
        for (String key : List.of("npc_pack_min_size", "npc_pack_max_size", "npc_max_packs_per_night", "weak_spark_grow_days", "weak_spark_max_held", "weak_spark_cooldown_days")) {
            species(all, key, INT);
        }

        String st = "speciesTensura";
        all.add(SettingEntry.of(SPECIES_TENSURA_FILE, st, "layers", LIST).withClientCopy());
        all.add(SettingEntry.of(SPECIES_TENSURA_FILE, st, "rank_skills", LIST));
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
        all.add(SettingEntry.of(GROUPS_FILE, gr, "multi_type_groups", BOOL));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "circle_npcs_per_member", INT));
        all.add(SettingEntry.of(GROUPS_FILE, gr, "type_lost_grace_seconds", INT));
        // plan 23 Task 10: race mapper config
        String rm = "supernaturalbloodlines-race_mapper.toml";
        for (String key : List.of("bloodfiend_to_vampire", "direwolf_to_werewolf", "spirit_wolf_to_werewolf")) {
            all.add(SettingEntry.of(rm, "speciesTensura", key, BOOL));
        }
        all.add(SettingEntry.of(rm, "speciesTensura", "bloodfiend_level_floors", LIST));
        ALL = List.copyOf(all);
    }

    private AdminEntries() {}

    private static void species(List<SettingEntry> all, String key, SettingKind kind) {
        SettingEntry row = SettingEntry.of(SPECIES_FILE, "species", "species." + key, kind);
        all.add(key.equals("opac_link_enabled") ? row.needs(OPAC) : WEREWOLF_ONLY.contains(key) ? row.needs(WEREWOLVES) : row);
    }

    /** Whether a mod is installed; before the mod list exists (a plain unit test) every mod counts as installed. */
    public static boolean modLoaded(String id) {
        net.neoforged.fml.ModList mods = net.neoforged.fml.ModList.get();
        return mods == null || mods.isLoaded(id);
    }

    /** A config key or a game rule by id; hidden rows are found too (the caller refuses them). */
    public static Optional<SettingEntry> find(String id) {
        return find(ALL, RULES, id);
    }

    public static Optional<SettingEntry> find(List<SettingEntry> keys, List<SettingEntry> rules, String id) {
        return java.util.stream.Stream.concat(keys.stream(), rules.stream()).filter(e -> e.id().equals(id)).findFirst();
    }
}
