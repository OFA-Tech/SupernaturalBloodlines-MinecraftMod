package net.ofatech.supernaturalbloodlines.parts.species.group;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.ofatech.supernaturalbloodlines.core.ConfigAccess;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.group.MultiTypeSwitches;
import net.ofatech.supernaturalbloodlines.core.group.brotherhood.BrotherhoodSwitches;
import net.ofatech.supernaturalbloodlines.core.group.clan.CharterCost;
import net.ofatech.supernaturalbloodlines.core.group.clan.ClanSwitches;

/** The groups config (plans 20a and 20b). Every key has an Admin row ({@code AdminEntries}). Before the config loads the defaults answer. */
public final class GroupsConfig {
    public static final String FILE = SupernaturalBloodlines.MODID + "-groups.toml";
    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();
    private static final ModConfigSpec.BooleanValue GROUPS_ENABLED;
    private static final ModConfigSpec.BooleanValue CLANS_ENABLED;
    private static final ModConfigSpec.BooleanValue COVENS_ENABLED;
    private static final ModConfigSpec.BooleanValue OPEN_FOUNDING;
    private static final ModConfigSpec.IntValue MAX_MEMBERS;

    static {
        GROUPS_ENABLED = B.comment("Groups on. Off: nobody can found a new clan, coven or brotherhood (packs and existing groups are kept).")
                .define("groups_enabled", true);
        CLANS_ENABLED = B.comment("Vampire leaders can found clans. Off: no new clan; existing clans keep their members.")
                .define("clans_enabled", true);
        COVENS_ENABLED = B.comment("Magic users can found covens. Off: no new coven; existing covens keep their members.")
                .define("covens_enabled", true);
        OPEN_FOUNDING = B.comment("Anyone can found the group their own kind leads, with no need to be an Alpha, a vampire, a magic user or a hunter.")
                .define("open_founding", false);
        MAX_MEMBERS = B.comment("The most members a group can have, the leader not counted. 0 = no limit.")
                .defineInRange("max_members", 0, 0, 100000);
    }

    private record Flag(String key, ModConfigSpec.BooleanValue value) {
        boolean get() {
            return pick(key, value);
        }
    }

    private record Whole(String key, int lo, int hi, ModConfigSpec.IntValue value) {
        int get() {
            return Math.max(lo, Math.min(hi, pick(key, value)));
        }
    }

    private record Real(String key, double lo, double hi, ModConfigSpec.DoubleValue value) {
        double get() {
            return Math.max(lo, Math.min(hi, pick(key, value)));
        }
    }

    private static Flag flag(String key, boolean def, String comment) {
        return new Flag(key, B.comment(comment).define(key, def));
    }

    private static Whole whole(String key, int def, int lo, int hi, String comment) {
        return new Whole(key, lo, hi, B.comment(comment).defineInRange(key, def, lo, hi));
    }

    private static Real real(String key, double def, double lo, double hi, String comment) {
        return new Real(key, lo, hi, B.comment(comment).defineInRange(key, def, lo, hi));
    }

    private static final Flag LINK_ENABLED = flag("link_enabled", true,
            "The circle link: linked witches split a rite's cost. Off: no new circle, every rite is a solo cast and Mastery's Ultimate needs no circle. Nothing already paid is refunded.");
    private static final Real LINK_MEMBER_SHARE = real("link_member_share", 0.70, 0.0, 0.9,
            "The part of a linked rite's altar bill the circle's members pay from their channel meters; the altar pays the rest. Never 1: the altar always pays something.");
    private static final Whole CHANNEL_CAP = whole("channel_cap", 3000, 1, 100000, "A witch's channel meter: the power a member can give a rite before it hurts. Other kinds have channel_other_factor of it.");
    private static final Real CHANNEL_OTHER_FACTOR = real("channel_other_factor", 0.5, 0.0, 1.0, "The share of channel_cap a member who is not a witch type has.");
    private static final Whole CHANNEL_REGEN_MINUTES = whole("channel_regen_minutes", 10, 1, 1440, "Minutes a channel meter takes to refill completely.");
    private static final Whole EP_KEEP_PERCENT = whole("ep_keep_percent", 10, 0, 90, "A member whose share of a rite's EP would leave them under this percent of their base Max EP is left out of the circle.");
    private static final Real POTENCY_MAX_BONUS = real("potency_max_bonus", 1.0, 0.0, 10.0, "The most a large circle adds to a rite's potency (1.0 = up to double).");
    private static final Real POTENCY_FALLOFF = real("potency_falloff", 0.8, 0.0, 0.99, "How fast each extra member adds less potency (closer to 1 = a slower climb).");
    private static final Whole TIER1_MEMBERS = whole("tier1_members", 3, 2, 13, "Linked members for the first circle tier (the Fete des Benedictions and the Moon and Sun rings).");
    private static final Whole TIER2_MEMBERS = whole("tier2_members", 7, 2, 13, "Linked members for the second circle tier (Night Watch).");
    private static final Whole TIER3_MEMBERS = whole("tier3_members", 13, 2, 13, "Linked members for the third circle tier (Great Harvest). 13 is the circle's size limit.");
    private static final Whole LINK_WINDOW_SECONDS = whole("link_window_seconds", 30, 5, 3600, "Seconds after a linked rite starts (or while it runs) in which the anchor's death hurts the linked witches.");
    private static final Whole LINK_DEATH_DAMAGE_PERCENT = whole("link_death_damage_percent", 60, 0, 100, "Percent of their max health the linked members lose when the anchor dies in the window (never below 1 HP).");
    private static final Flag LINK_DEATH_LETHAL = flag("link_death_lethal", false, "The anchor's death kills the linked members instead of hurting them. Off by default: a server owner decides.");
    private static final Whole LINK_SHAKEN_MINUTES = whole("link_shaken_minutes", 30, 0, 1440, "Minutes a member hurt by the anchor's death cannot join any circle.");
    private static final Whole ELDER_MIN_DAYS = whole("elder_min_days", 3, 0, 365, "Days in the coven before a member can be made an Elder.");
    private static final Whole MEMBERS_PER_ELDER = whole("members_per_elder", 4, 1, 100, "One Elder seat per this many coven members (at least one once there are three).");
    private static final Whole VOTE_HOURS = whole("vote_hours", 24, 1, 168, "Hours a coven vote stays open.");
    private static final Whole ELECTION_COOLDOWN_DAYS = whole("election_cooldown_days", 7, 0, 365, "Days between two calls for a new Regent.");
    private static final Whole SHUN_DAYS = whole("shun_days", 7, 1, 365, "Days a shunned witch cannot join any coven.");
    private static final Flag MOONLIGHT_RING_ENABLED = flag("moonlight_ring_enabled", true, "A circle of three can forge a Moon Ring for a werewolf in a pack, for half the silver.");
    private static final Flag SUN_RING_FORGE_ENABLED = flag("sun_ring_forge_enabled", true, "A circle of three can forge a Sun Ring that binds at half power.");
    private static final Flag SUN_RING_DAY_WALKER_ONLY = flag("sun_ring_day_walker_only", true,
            "The coven Sun Ring only for a Day Walker of a clan (its leader counts). Off: any vampire. The default is on since the clans build; a config file that already says false keeps false.");
    private static final Whole MASTERY_ULTIMATE_CIRCLE = whole("mastery_ultimate_circle", 7, 0, 13, "Linked members standing in the circle for the Rite of Mastery's Ultimate tier. 0 = no requirement.");
    private static final Flag GRAND_RITES_ENABLED = flag("grand_rites_enabled", true, "The three grand rites (Fete des Benedictions, Night Watch, Great Harvest) can be cast.");
    private static final Whole GRAND_RITE_COOLDOWN_HOURS = whole("grand_rite_cooldown_hours", 12, 0, 720, "Hours before a coven can cast the same grand rite again.");
    private static final Whole GRAND_RITE_RADIUS = whole("grand_rite_radius", 24, 4, 64, "Blocks around the chalk a grand rite reaches, before potency.");
    private static final Whole FETE_MINUTES = whole("fete_minutes", 10, 1, 120, "Minutes the Fete des Benedictions lasts, before potency.");
    private static final Whole HARVEST_XP_LEVELS = whole("harvest_xp_levels", 30, 0, 1000, "Experience levels the circle's members split to cast the Great Harvest.");
    private static final Whole HARVEST_MAX_BLOCKS = whole("harvest_max_blocks", 2048, 64, 65536, "The most blocks the Great Harvest touches in one cast.");
    private static final Whole DAYWALKER_DAYS = whole("daywalker_days", 14, 0, 365, "Real days in a clan before a Night Walker becomes a Day Walker by themselves. 0 = only the leader promotes.");
    private static final Whole EXILE_DAYS = whole("exile_days", 7, 1, 365, "Days an exiled member cannot rejoin that clan.");
    private static final Flag CHARTER_ENABLED = flag("charter_enabled", true, "Clans can forge a Charter and hold the Game of Kings for it. Off: every Charter is inert and no contest runs; nothing is deleted.");
    private static final Whole CHARTER_MIN_MEMBERS = whole("charter_min_members", 3, 2, 50, "Members (the leader counted) a clan needs to forge a Charter and to challenge for it.");
    private static final Whole CHARTER_LOST_DAYS = whole("charter_lost_days", 7, 1, 365, "Days a Charter can go unseen before it counts as lost and the leader may reforge it.");
    private static final ModConfigSpec.ConfigValue<List<? extends String>> CHARTER_FORGE_COST = B
            .comment("What forging or reforging a Charter takes from the leader: one item id per line, optionally =count (minecraft:gold_ingot=5). A bad or unknown line is skipped; nothing valid left, or an empty list, means the default.")
            .define("charter_forge_cost", (java.util.function.Supplier<List<? extends String>>) () -> CharterCost.DEFAULT,
                    o -> o instanceof List<?> l && CharterCost.acceptable(l.stream().map(String::valueOf).toList()) && l.stream().allMatch(e -> e instanceof String));
    private static final Whole CHALLENGER_MIN_DAYS = whole("challenger_min_days", 7, 0, 365, "Real days in a clan before a Day Walker can challenge for the Charter.");
    private static final Whole CONTEST_COOLDOWN_DAYS = whole("contest_cooldown_days", 7, 0, 365, "Days between two contests of one clan, counted from the start of the last.");
    private static final Whole CONTEST_ACCEPT_MINUTES = whole("contest_accept_minutes", 10, 1, 120, "Minutes the leader has to accept a challenge; if they stay online the contest starts anyway.");
    private static final Whole CONTEST_MIN_MINUTES = whole("contest_min_minutes", 2, 0, 20, "Real minutes a contest runs at least, so an accept just before midnight does not decide it.");
    private static final Whole CONTEST_MAX_HOURS = whole("contest_max_hours", 1, 1, 24, "Real hours after which a contest ends even if the in-game midnight never comes (daylight cycle off).");
    private static final Flag FEED_SHARE_ENABLED = flag("feed_share_enabled", true, "A clan member's feed gives clanmates nearby a little blood.");
    private static final Whole FEED_SHARE_PERCENT = whole("feed_share_percent", 10, 1, 100, "The percent of the blood a feed gives that each clanmate nearby gets (at least 1).");
    private static final Whole FEED_SHARE_MAX = whole("feed_share_max", 2, 1, 20, "The most blood one share gives.");
    private static final Whole FEED_SHARE_RADIUS = whole("feed_share_radius", 16, 2, 64, "Blocks around the feeder a clanmate must be within.");
    private static final Whole FEED_SHARE_CAP_PER_MINUTE = whole("feed_share_cap_per_minute", 4, 1, 100, "The most blood one clanmate can receive from shares in a minute.");
    private static final Whole SIRELINE_BONUS_PERCENT = whole("sireline_bonus_percent", 3, 0, 50, "Percent attack damage for each clanmate of your sireline nearby. 0 = off.");
    private static final Whole SIRELINE_BONUS_MAX_PERCENT = whole("sireline_bonus_max_percent", 15, 0, 100, "The most the sire-line bonus adds, in percent.");

    private static final Flag BROTHERHOOD_ENABLED = flag("brotherhood_enabled", true,
            "Every brotherhood perk. Off: no new brotherhood, no hunting-together bonus, no shared sight, no Code, no lead by mark, no Kol warning and no curse extension. Nothing is deleted, and a curse already running still ends on time.");
    private static final Flag LEAD_BY_MARK = flag("lead_by_mark", true,
            "The brother whose mark becomes strictly higher than the leader's takes the lead at once; a tie keeps the leader. Off: the lead only moves the way it does in any group.");
    private static final Whole ARMS_PERCENT = whole("arms_percent", 3, 0, 50, "Percent attack damage for each other brother who fits, standing nearby. 0 = off.");
    private static final Whole ARMS_MAX_PERCENT = whole("arms_max_percent", 12, 0, 100, "The most the hunting-together bonus adds, in percent.");
    private static final Whole ARMS_RADIUS = whole("arms_radius", 24, 2, 64, "Blocks around a brother another brother must be within to count.");
    private static final Flag SIGHT_SHARE_ENABLED = flag("sight_share_enabled", true, "A brother with the prey sense shares what they sense with the brothers who lack it.");
    private static final Whole SIGHT_RADIUS = whole("sight_radius", 48, 8, 128, "Blocks around the brother who senses a brother must be within to see what they sense.");
    private static final Flag CODE_ENABLED = flag("code_enabled", true, "The Code: a brother who kills an innocent loses mark and is a Code-breaker for a day. Off: nobody is judged; breakers already marked run out.");
    private static final Whole CODE_MARK_PENALTY_PERCENT = whole("code_mark_penalty_percent", 25, 0, 100,
            "The percent of the mark a Hunter of the Five loses for breaking the Code (at least 1 kill when they have any). 0 = no loss.");
    private static final Whole CODE_BREAKER_HOURS = whole("code_breaker_hours", 24, 1, 720, "Real hours a brother is a Code-breaker: no hunting-together bonus given or received, no shared sight, no lead.");
    private static final Whole CODE_STRIKES = whole("code_strikes", 3, 2, 20, "Breaks of the Code within code_strikes_days that expel the brother.");
    private static final Whole CODE_STRIKES_DAYS = whole("code_strikes_days", 7, 1, 365, "Days a break counts towards an expulsion.");
    private static final Whole CODE_EXILE_DAYS = whole("code_exile_days", 7, 1, 365, "Days an expelled brother cannot rejoin that brotherhood.");
    private static final Flag CURSE_EXTENDS_ENABLED = flag("curse_extends_enabled", true,
            "The Hunter's Curse also falls on a vampire who kills any brother, not only a marked hunter. Off: the old rule only.");
    private static final Whole BROTHERHOOD_CURSE_HOURS = whole("brotherhood_curse_hours", 48, 1, 720,
            "Real hours the curse for an unmarked brother's death lasts, unless a Potential awakens first. A curse already running keeps its end even when this is changed.");
    private static final Flag KOL_WARNING_ENABLED = flag("kol_warning_enabled", true, "The other brothers are warned when a brother is being hunted.");

    private static final Flag MULTI_TYPE_GROUPS = flag("multi_type_groups", true,
            "Off: a group has only its main type (the saved set is kept and read again when this is switched on).");
    private static final Flag JOIN_RULES_ENABLED = flag("join_rules_enabled", true,
            "Off: anyone may join any group, as before, and nobody is released. Perks are still by member.");
    private static final Flag RELEASE_UNFIT_MEMBERS = flag("release_unfit_members", true,
            "A member of a clan, coven or brotherhood who fits none of its types is removed. Turn this off before upgrading a world with mixed groups.");
    private static final Whole RELEASE_GRACE_SECONDS = whole("release_grace_seconds", 30, 0, 3600,
            "Seconds a member must fit none of the group's types before they are released. 0 = at the next check.");
    private static final Flag COVEN_NPCS_ENABLED = flag("coven_npcs_enabled", true,
            "Off: no Tensura subordinate joins a coven, and those that did are released. A pack's own switch is untouched.");
    private static final Whole CIRCLE_NPCS_PER_MEMBER = whole("circle_npcs_per_member", 1, 0, 4,
            "How many of each linked witch's coven subordinates standing in the circle count toward its potency and tier (never toward the cost split). 0 = none.");

    static {
        SPEC = B.build();
    }

    private GroupsConfig() {
    }

    private static final java.util.Map<String, Object> OVERRIDES = new java.util.concurrent.ConcurrentHashMap<>();

    /** For tests, which cannot write the config: pins a key ({@code "open_founding"}); null clears it. */
    public static void override(String key, Object value) {
        if (value == null) {
            OVERRIDES.remove(key);
        } else {
            OVERRIDES.put(key, value);
        }
    }

    private static <T> T pick(String key, ModConfigSpec.ConfigValue<T> v) {
        Object pinned = OVERRIDES.get(key);
        if (pinned != null) {
            @SuppressWarnings("unchecked")
            T t = (T) pinned;
            return t;
        }
        return ConfigAccess.get(v);
    }

    public static boolean groupsEnabled() {
        return pick("groups_enabled", GROUPS_ENABLED);
    }

    public static boolean clansEnabled() {
        return pick("clans_enabled", CLANS_ENABLED);
    }

    public static boolean covensEnabled() {
        return pick("covens_enabled", COVENS_ENABLED);
    }

    public static boolean openFounding() {
        return pick("open_founding", OPEN_FOUNDING);
    }

    public static int maxMembers() {
        return Math.max(0, pick("max_members", MAX_MEMBERS));
    }

    public static boolean linkEnabled() {
        return LINK_ENABLED.get();
    }

    public static double linkMemberShare() {
        return LINK_MEMBER_SHARE.get();
    }

    public static int channelCap() {
        return CHANNEL_CAP.get();
    }

    public static double channelOtherFactor() {
        return CHANNEL_OTHER_FACTOR.get();
    }

    public static int channelRegenMinutes() {
        return CHANNEL_REGEN_MINUTES.get();
    }

    public static int epKeepPercent() {
        return EP_KEEP_PERCENT.get();
    }

    public static double potencyMaxBonus() {
        return POTENCY_MAX_BONUS.get();
    }

    public static double potencyFalloff() {
        return POTENCY_FALLOFF.get();
    }

    public static int tier1Members() {
        return TIER1_MEMBERS.get();
    }

    /** The three tier sizes are read as a non-decreasing triple: a smaller second or third number is raised to the one before it. */
    public static int tier2Members() {
        return Math.max(tier1Members(), TIER2_MEMBERS.get());
    }

    public static int tier3Members() {
        return Math.max(tier2Members(), TIER3_MEMBERS.get());
    }

    public static int linkWindowSeconds() {
        return LINK_WINDOW_SECONDS.get();
    }

    public static int linkDeathDamagePercent() {
        return LINK_DEATH_DAMAGE_PERCENT.get();
    }

    public static boolean linkDeathLethal() {
        return LINK_DEATH_LETHAL.get();
    }

    public static int linkShakenMinutes() {
        return LINK_SHAKEN_MINUTES.get();
    }

    public static int elderMinDays() {
        return ELDER_MIN_DAYS.get();
    }

    public static int membersPerElder() {
        return MEMBERS_PER_ELDER.get();
    }

    public static int voteHours() {
        return VOTE_HOURS.get();
    }

    public static int electionCooldownDays() {
        return ELECTION_COOLDOWN_DAYS.get();
    }

    public static int shunDays() {
        return SHUN_DAYS.get();
    }

    public static boolean moonlightRingEnabled() {
        return MOONLIGHT_RING_ENABLED.get();
    }

    public static boolean sunRingForgeEnabled() {
        return SUN_RING_FORGE_ENABLED.get();
    }

    public static boolean sunRingDayWalkerOnly() {
        return SUN_RING_DAY_WALKER_ONLY.get();
    }

    public static int masteryUltimateCircle() {
        return MASTERY_ULTIMATE_CIRCLE.get();
    }

    public static boolean grandRitesEnabled() {
        return GRAND_RITES_ENABLED.get();
    }

    public static int grandRiteCooldownHours() {
        return GRAND_RITE_COOLDOWN_HOURS.get();
    }

    public static int grandRiteRadius() {
        return GRAND_RITE_RADIUS.get();
    }

    public static int feteMinutes() {
        return FETE_MINUTES.get();
    }

    public static int harvestXpLevels() {
        return HARVEST_XP_LEVELS.get();
    }

    public static int harvestMaxBlocks() {
        return HARVEST_MAX_BLOCKS.get();
    }

    /** Groups on and clans on: the master switch of every clan perk (R280). */
    public static boolean clanPerksOn() {
        return ClanSwitches.perksOn(groupsEnabled(), clansEnabled());
    }

    public static int daywalkerDays() {
        return DAYWALKER_DAYS.get();
    }

    public static int exileDays() {
        return EXILE_DAYS.get();
    }

    public static boolean charterEnabled() {
        return CHARTER_ENABLED.get();
    }

    /** Clan perks are on and the Charter is: the one question the scan, the contest, the forge and the hub all ask. */
    public static boolean charterActive() {
        return clanPerksOn() && charterEnabled();
    }

    /** Clan perks are on and shared feeding is. */
    public static boolean feedShareActive() {
        return clanPerksOn() && feedShareEnabled();
    }

    public static int charterMinMembers() {
        return CHARTER_MIN_MEMBERS.get();
    }

    public static int charterLostDays() {
        return CHARTER_LOST_DAYS.get();
    }

    /** The lines as written, before anything is looked up. */
    @SuppressWarnings("unchecked")
    public static List<String> charterForgeCostRaw() {
        Object pinned = OVERRIDES.get("charter_forge_cost");
        if (pinned != null) {
            return (List<String>) pinned;
        }
        try {
            return List.copyOf(CHARTER_FORGE_COST.get());
        } catch (IllegalStateException notLoaded) {
            return CharterCost.DEFAULT;
        }
    }

    private static final java.util.Set<String> COST_WARNED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** The cost with every item looked up by {@code known}; each bad line is warned about once. */
    public static List<CharterCost.Entry> charterForgeCost(java.util.function.Predicate<String> known) {
        return CharterCost.parse(charterForgeCostRaw(), known, line -> {
            if (COST_WARNED.add(line)) {
                SupernaturalBloodlines.LOGGER.warn(line);
            }
        });
    }

    public static List<CharterCost.Entry> charterForgeCost() {
        return charterForgeCost(id -> net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.ResourceLocation.parse(id)));
    }

    public static int challengerMinDays() {
        return CHALLENGER_MIN_DAYS.get();
    }

    public static int contestCooldownDays() {
        return CONTEST_COOLDOWN_DAYS.get();
    }

    public static int contestAcceptMinutes() {
        return CONTEST_ACCEPT_MINUTES.get();
    }

    public static int contestMinMinutes() {
        return CONTEST_MIN_MINUTES.get();
    }

    public static int contestMaxHours() {
        return CONTEST_MAX_HOURS.get();
    }

    public static boolean feedShareEnabled() {
        return FEED_SHARE_ENABLED.get();
    }

    public static int feedSharePercent() {
        return FEED_SHARE_PERCENT.get();
    }

    public static int feedShareMax() {
        return FEED_SHARE_MAX.get();
    }

    public static int feedShareRadius() {
        return FEED_SHARE_RADIUS.get();
    }

    public static int feedShareCapPerMinute() {
        return FEED_SHARE_CAP_PER_MINUTE.get();
    }

    public static int sirelineBonusPercent() {
        return SIRELINE_BONUS_PERCENT.get();
    }

    public static int sirelineBonusMaxPercent() {
        return SIRELINE_BONUS_MAX_PERCENT.get();
    }

    public static boolean brotherhoodEnabled() {
        return BROTHERHOOD_ENABLED.get();
    }

    /** Groups on and brotherhoods on: the master switch of every brotherhood perk (R298). */
    public static boolean brotherhoodPerksOn() {
        return BrotherhoodSwitches.perksOn(groupsEnabled(), brotherhoodEnabled());
    }

    public static boolean leadByMark() {
        return LEAD_BY_MARK.get();
    }

    public static int armsPercent() {
        return ARMS_PERCENT.get();
    }

    public static int armsMaxPercent() {
        return ARMS_MAX_PERCENT.get();
    }

    public static int armsRadius() {
        return ARMS_RADIUS.get();
    }

    public static boolean sightShareEnabled() {
        return SIGHT_SHARE_ENABLED.get();
    }

    public static int sightRadius() {
        return SIGHT_RADIUS.get();
    }

    public static boolean codeEnabled() {
        return CODE_ENABLED.get();
    }

    public static int codeMarkPenaltyPercent() {
        return CODE_MARK_PENALTY_PERCENT.get();
    }

    public static int codeBreakerHours() {
        return CODE_BREAKER_HOURS.get();
    }

    public static int codeStrikes() {
        return CODE_STRIKES.get();
    }

    public static int codeStrikesDays() {
        return CODE_STRIKES_DAYS.get();
    }

    public static int codeExileDays() {
        return CODE_EXILE_DAYS.get();
    }

    public static boolean curseExtendsEnabled() {
        return CURSE_EXTENDS_ENABLED.get();
    }

    public static int brotherhoodCurseHours() {
        return BROTHERHOOD_CURSE_HOURS.get();
    }

    public static boolean kolWarningEnabled() {
        return KOL_WARNING_ENABLED.get();
    }

    public static boolean multiTypeGroups() {
        return MULTI_TYPE_GROUPS.get();
    }

    /** Groups on and the multi-type key on. */
    public static boolean multiOn() {
        return MultiTypeSwitches.multiOn(groupsEnabled(), multiTypeGroups());
    }

    public static boolean joinRulesEnabled() {
        return JOIN_RULES_ENABLED.get();
    }

    public static boolean joinRulesOn() {
        return MultiTypeSwitches.joinRulesOn(groupsEnabled(), joinRulesEnabled());
    }

    public static boolean releaseUnfitMembers() {
        return RELEASE_UNFIT_MEMBERS.get();
    }

    public static boolean releaseOn() {
        return MultiTypeSwitches.releaseOn(groupsEnabled(), joinRulesEnabled(), releaseUnfitMembers());
    }

    public static int releaseGraceSeconds() {
        return RELEASE_GRACE_SECONDS.get();
    }

    public static boolean covenNpcsEnabled() {
        return COVEN_NPCS_ENABLED.get();
    }

    public static boolean covenNpcsOn() {
        return MultiTypeSwitches.covenNpcsOn(groupsEnabled(), covensEnabled(), covenNpcsEnabled());
    }

    public static int circleNpcsPerMember() {
        return CIRCLE_NPCS_PER_MEMBER.get();
    }

    public static boolean circleNpcsOn() {
        return MultiTypeSwitches.circleNpcsOn(groupsEnabled(), covensEnabled(), linkEnabled(), covenNpcsEnabled(), circleNpcsPerMember());
    }
}
