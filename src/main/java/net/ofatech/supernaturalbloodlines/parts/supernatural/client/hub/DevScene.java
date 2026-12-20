package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.core.appearance.LookChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotCatalog;
import net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks;
import net.ofatech.supernaturalbloodlines.shared.appearance.PreviewOverride;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormView;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.raceform.FormClientView;
import net.ofatech.supernaturalbloodlines.shared.raceform.FormStatePayload;
import net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved;

/**
 * Development only ({@code -Dsupernaturalbloodlines.devshots=scene:grimoire:<name>,...}): world shots of the dev player in third person from the front, with no GUI,
 * wearing a stand-in form. {@code <name>} is a base, then flags joined with {@code -} (written {@code +} on the command line is turned into it):
 * <ul>
 * <li>bases: {@code stand_lizard}, {@code crouch_lizard} (a creature copy of Tensura's lizardman), {@code stand_dragon}, {@code crouch_dragon} (one of our bodies),
 * {@code hybrid_human}, {@code hybrid_human_glow} (an Original hybrid in Werewolves' human form), {@code slime} (the slime family's true form as it is today),
 * {@code slime_droplet} and the other bodies of {@code PieceNames.BODY_VARIANTS} (that body picked in the Body slot), {@code slime_human} (its human form);</li>
 * <li>flags: {@code crouch} (hold sneak), {@code side}, {@code back} and {@code quarter} (the body turned 90, 145 and 40 degrees from the view), {@code armour} (iron armour),
 * {@code sword} (an iron sword in hand), {@code hitbox} (the F3+B boxes).</li>
 * </ul>
 */
final class DevScene {
    /** The addon spirits, djinn and fey (stage 6 package 2) by scene name; none has show canon. */
    private static final java.util.Map<String, String> ADDON_RACES = java.util.Map.ofEntries(
            java.util.Map.entry("phantom", "mysticism:phantom"),
            java.util.Map.entry("elemental_lord", "mysticism:elemental_lord"),
            java.util.Map.entry("majin_lord", "mysticism:majin_lord"),
            java.util.Map.entry("divine_elemental", "mysticism:divine_elemental"),
            java.util.Map.entry("divine_majin", "mysticism:divine_majin_elemental"),
            java.util.Map.entry("whisper_djinn", "ascension:whisper_djinn"),
            java.util.Map.entry("royal_djinn", "ascension:royal_djinn"),
            java.util.Map.entry("sovereign_djinn", "ascension:sovereign_djinn"),
            java.util.Map.entry("ascended_djinn", "ascension:ascended_djinn"),
            java.util.Map.entry("infinite_djinn", "ascension:infinite_djinn"),
            java.util.Map.entry("omniversal_djinn", "ascension:omniversal_djinn"),
            java.util.Map.entry("phantom_djinn", "ascension:phantom_djinn"),
            java.util.Map.entry("primordial_djinn", "ascension:primordial_djinn"),
            java.util.Map.entry("trickster_djinn", "ascension:trickster_djinn"),
            java.util.Map.entry("wishbound_djinn", "ascension:wishbound_djinn"),
            java.util.Map.entry("pixie", "stextras:pixie"),
            java.util.Map.entry("high_pixie", "stextras:high_pixie"),
            java.util.Map.entry("divine_wisp", "stextras:divine_wisp"),
            java.util.Map.entry("gale_wisp", "stextras:gale_wisp"),
            java.util.Map.entry("wispfolk", "stextras:wispfolk"),
            java.util.Map.entry("zephyr_wisp", "stextras:zephyr_wisp"));
    private static final java.util.Set<String> ADDON_SPIRITS = ADDON_RACES.keySet();
    private static int bodyOffset;
    private static boolean howlNow;
    private static boolean realScene;
    private static boolean restNow;
    private static boolean strikeNow;
    private static boolean bcSwingNow;
    private static boolean rollNow;
    private static int moveTicks;
    private static int twTicks;
    private static boolean strikeOff;
    private static boolean skipToRaces;
    private static String pickRace;
    private static Float pitchNow;
    private static boolean airNow;
    private static boolean rowNow;
    private static Double diveY;
    private static net.minecraft.core.BlockPos pool;
    private static boolean swimNow;
    private static Float strokeNow;
    private static net.ofatech.supernaturalbloodlines.core.mimicry.MimicView mimicNow;
    private static boolean listening;
    private static boolean showing;
    /** A slime body faces the camera square on (its body otherwise keeps whatever yaw it last had, and the front view is a corner). */
    private static boolean bodyFront;

    /** The bodies of the Horizons families, by scene name: the race the stand-in wears and its family. */
    private static final java.util.Map<String, String[]> HORIZONS = java.util.Map.ofEntries(
            java.util.Map.entry("chimera", new String[] {"tensurahorizons:chimeran", "chimera"}), java.util.Map.entry("chimera_blue", new String[] {"tensurahorizons:leviathan_chimera", "chimera"}),
            java.util.Map.entry("chimera_apex", new String[] {"tensurahorizons:apex_chimera", "chimera"}), java.util.Map.entry("phoenix", new String[] {"tensurahorizons:phoenix", "phoenix"}),
            java.util.Map.entry("phoenix_blue", new String[] {"tensurahorizons:eternal_phoenix", "phoenix"}), java.util.Map.entry("phoenix_dawn", new String[] {"tensurahorizons:dawn_phoenix", "phoenix"}),
            java.util.Map.entry("treant", new String[] {"tensurahorizons:treant", "treant"}), java.util.Map.entry("treant_world", new String[] {"tensurahorizons:world_tree_guardian", "treant"}),
            java.util.Map.entry("golem", new String[] {"tensurahorizons:clay_golem", "golem"}), java.util.Map.entry("golem_magic", new String[] {"tensurahorizons:magic_golem", "golem"}),
            java.util.Map.entry("colossus", new String[] {"tensurahorizons:adamant_colossus", "golem"}), java.util.Map.entry("colossus_iron", new String[] {"tensurahorizons:iron_colossus", "golem"}),
            java.util.Map.entry("colossus_eternal", new String[] {"tensurahorizons:eternal_colossus", "golem"}), java.util.Map.entry("automaton", new String[] {"tensurahorizons:grand_automaton", "automaton"}),
            java.util.Map.entry("automaton_divine", new String[] {"tensurahorizons:divine_automaton", "automaton"}), java.util.Map.entry("spider", new String[] {"tensurahorizons:arachnid", "spider"}),
            java.util.Map.entry("spider_queen", new String[] {"tensurahorizons:eclipse_broodmother", "spider"}), java.util.Map.entry("spider_silk", new String[] {"tensurahorizons:silk_sovereign", "spider"}));

    /** The apex races of ours, shot as {@code real_<race>} (the race id without the namespace). */
    private static final List<String> APEX = List.of("alpha_primeval", "ancestral_witch", "elder_vampire", "eternal_hunter", "moonblood_hybrid", "primordial_hybrid",
            "primordial_vampire", "tribrid_ascendant", "void_siphon");

    static void show(String name, List<String> flags, boolean gallery) {
        if (WolfScenes.is(name)) {
            Minecraft.getInstance().options.fov().set(flags.contains("close") ? WolfScenes.CLOSE_FOV : WolfScenes.FOV);
            WolfScenes.show(name);
            return;
        }
        var mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null) {
            return;
        }
        if (DollScenes.is(name)) {
            DollScenes.show(name, flags);
            return;
        }
        String[] hz = HORIZONS.get(name);
        if (name.equals("dwarf") && "beards".equals(System.getProperty("supernaturalbloodlines.devshots.skin"))) {
            DevSkin.beard(flags.contains("blond") ? 0xF6D776 : flags.contains("red") ? 0xBF4822 : 0x39261D);
        }
        String race = hz != null ? hz[0] : switch (name.replace("_human", "")) {
            case "dwarf" -> "tensura:divine_dwarf";
            case "storm" -> "tensurahorizons:storm_dragon";
            case "ogre" -> "tensura:ogre";
            case "kijin" -> "tensura:kijin";
            case "wicked" -> "tensura:wicked_oni";
            case "milim" -> "mysticism:true_dragonoid";
            case "luminous" -> "tensura:vampire";
            case "daemon" -> "tensura:arch_daemon";
            case "ranga" -> "mysticism:tempest_star_wolf";
            case "gabiru", "souka" -> "tensura:dragonewt";
            case "goblin" -> "tensura:goblin";
            case "hobgoblin" -> "tensura:hobgoblin";
            case "orc" -> "tensura:orc";
            case "orclord" -> "tensura:orc_lord";
            case "harpy" -> "tensura:harpy";
            case "carrion" -> "tensura:beastfolk";
            case "elf" -> "tensura:elf";
            case "merfolk" -> "tensura:merfolk";
            case "giant" -> "tensura:giant";
            case "skeleton" -> "tensura:wight_king";
            case "adalmann" -> "tensura:wight";
            case "dryad" -> "stextras:dryad";
            case "motes" -> "mysticism:lesser_elemental";
            case "salamander" -> "mysticism:medium_elemental";
            case "elemental", "ifrit", "sylphide", "undine", "war_gnome" -> "mysticism:greater_elemental";
            case "seraph" -> "mysticism:seraph";
            case "saint", "hinata" -> "tensura:human_saint";
            default -> {
                if (name.startsWith("bug_")) {
                    yield "mysticism:" + name.substring(4).replace("_human", "");
                }
                String addon = ADDON_RACES.get(name.replace("_human", ""));
                if (addon == null) {
                    throw new IllegalArgumentException(name);
                }
                yield addon;
            }
        };
        String family = hz != null ? hz[1] : name.startsWith("bug_") ? insectFamily(race) : name.startsWith("storm") ? "dragon" : name.equals("ogre") ? "ogre" : name.startsWith("milim") ? "dragonkin" : name.equals("daemon") ? "daemon" : name.equals("ranga") ? "wolf" : name.startsWith("goblin") || name.startsWith("hobgoblin") ? "goblin" : name.startsWith("orc") ? "orc" : (List.of("motes", "salamander", "elemental", "ifrit", "sylphide", "undine", "war_gnome").contains(name) || ADDON_SPIRITS.contains(name)) ? "spirit" : name.equals("seraph") ? "angel" : "";
        Form form = family.isEmpty() || name.endsWith("_human") || name.equals("daemon") ? Form.HUMAN : Form.TRUE;
        var looks = ShowLooks.reset(LookChoices.EMPTY, race, form);
        if (name.equals("souka")) {
            looks = looks.with(Form.HUMAN, Slot.BODY, ShowLooks.choice("dnewt_humanoid"));
        }
        // these scenes show a character's starred pieces, which no race starts with (owner 2026-12-12): set here, a flag can still swap one. The greater elemental's race row
        // (crest, pale body, curling lower form) is its default, so a summon of its own clears those slots first
        List<String> base = switch (name) {
            case "salamander" -> List.of("salamander");
            case "ifrit" -> List.of("ifrit_horns", "ifrit_ears", "ifrit_marks", "ifrit_embers", "ifrit_tail", "ifrit_claws");
            case "sylphide" -> List.of("sylphide_wings");
            case "undine" -> List.of("undine_trails");
            case "war_gnome" -> List.of("war_gnome");
            case "hinata" -> List.of("hinata_eyes");
            default -> List.of();
        };
        if (List.of("ifrit", "sylphide", "undine", "war_gnome").contains(name)) {
            for (Slot s : List.of(Slot.HEAD, Slot.SKIN, Slot.LOWER, Slot.AURA)) {
                looks = looks.with(form, s, new SlotChoice(Optional.of(List.of()), -1, 0, 0, 100, false));
            }
        }
        for (String piece : base) {
            looks = looks.with(form, SlotCatalog.slotOf(piece).orElseThrow(), ShowLooks.choice(piece));
        }
        for (String flag : flags) {
            var slot = SlotCatalog.slotOf(flag);
            if (slot.isPresent()) {
                boolean rig = slot.get() != Slot.BODY && ShowLooks.oneFormParts("dnewt_draconic", slot.get()).contains(flag);
                looks = looks.with(rig ? Form.TRUE : form, slot.get(), ShowLooks.choice(flag));
            }
            if (flag.startsWith("no_")) {
                // "no_head": that slot set to None, to see a set of pieces without the race default's piece there
                looks = looks.with(form, Slot.valueOf(flag.substring(3).toUpperCase(Locale.ROOT)), new SlotChoice(Optional.of(List.of()), -1, 0, 0, 100, false));
            }
        }
        if (name.equals("gabiru")) {
            var palette = SlotCatalog.palette("dnewt_scales");
            for (String flag : flags) {
                int i = List.of("purple", "green", "olive", "blue", "custom").indexOf(flag);
                if (i >= 0) {
                    looks = looks.with(Form.TRUE, Slot.SCALES, new SlotChoice(Optional.of(List.of("dnewt_scales")), i == 4 ? 0xad3462 : palette.get(i), 0, 0, 100, false));
                }
            }
        }
        if (flags.contains("custom")) {
            for (Slot s : List.of(Slot.SCALES, Slot.UNDERSIDE, Slot.MEMBRANE)) {
                int rgb = s == Slot.SCALES ? 0x682043 : s == Slot.UNDERSIDE ? 0xfad77e : 0x36b6bc;
                looks = looks.with(form, s, new SlotChoice(Optional.empty(), rgb, 0, 0, 100, false));
            }
        }
        if (flags.contains("teal")) {
            looks = looks.with(form, Slot.SCALES, ShowLooks.choice("teal_true"));
        }
        if (name.equals("carrion")) {
            // the Beastfolk stand-in's own ears and wolf tail: Carrion's Royal Beast Form has neither (canon), so the scene shows the slots at None
            looks = looks.with(form, Slot.EARS, new SlotChoice(Optional.of(List.of()), -1, 0, 0, 100, false)).with(form, Slot.TAIL, new SlotChoice(Optional.of(List.of()), -1, 0, 0, 100, false));
        }
        if (flags.contains("white") || flags.contains("black")) {
            looks = looks.with(form, Slot.HORNS, new SlotChoice(looks.of(form).of(Slot.HORNS).pieces(), flags.contains("black") ? 0 : 1, 0, 0, 100, false));
        }
        p.setData(AppearanceSaved.LOOKS, looks);
        p.setData(RaceFormSaved.VIEW, new FormView(family, form, Optional.empty()));
        FormClientView.set(new FormStatePayload(true, family, form, true, "none", "", 0, ""));
        net.ofatech.supernaturalbloodlines.shared.appearance.PreviewOverride.clearVampireHover(p.getUUID());
        var preview = new PreviewOverride.Spec(Optional.of(family), Optional.of(race), Optional.of(form));
        for (String flag : flags) {
            // "vamp5" / "vampglow5": the player draws as a Vampirism vampire with eye number 5 (and glowing), to see a piece next to Vampirism's own eyes
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("vamp(glow)?(\\d+)").matcher(flag);
            if (m.matches()) {
                net.ofatech.supernaturalbloodlines.shared.appearance.PreviewOverride.hoverVampire(p.getUUID(),
                        new net.ofatech.supernaturalbloodlines.core.appearance.LookPreset.Vampire(0, Integer.parseInt(m.group(2)), m.group(1) != null));
            }
        }
        if (gallery) {
            net.ofatech.supernaturalbloodlines.shared.appearance.StudioHooks.installRace(() ->
                    new net.ofatech.supernaturalbloodlines.shared.appearance.StudioHooks.RacePieces(List.of(), !family.equals("dragon") && !family.equals("wolf"),
                            net.minecraft.network.chat.Component.literal(family.equals("wolf") ? "Tempest wolf" : "Dragon"), ShowLooks.pieces(race), race));
            var state = net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryState.get();
            var kind = form == Form.TRUE ? net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Kind.TRUE : net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Kind.HUMAN;
            state.devSelect(new net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Tab(kind, ""));
            state.devSlot(Slot.valueOf(flags.getFirst().toUpperCase(Locale.ROOT)));
            state.devPreview(preview);
        } else {
            PreviewOverride.set(p.getUUID(), preview);
        }
    }

    private static String insectFamily(String race) {
        if (!race.startsWith("mysticism:divine_")) {
            return "insectar";
        }
        return List.of("ant", "centipede", "wasp").stream().filter(race::endsWith).findFirst().orElse("insect_other");
    }

    private DevScene() {
    }

    /**
     * {@code eyes-<kind>-e<N>[-glow]}: the owner's case, a True Dragonewt in its human form seen up close, with eye number N (style * 2 + dark) and the Glowing choice.
     * Kinds: {@code vampire} (a Vampirism vampire), {@code hybrid} (an Original hybrid in Werewolves' human form), {@code werewolf} (a plain werewolf in it).
     * {@code draconic}: the True Dragonewt wears its draconic body.
     */
    private static void eyes(Minecraft mc, net.minecraft.client.server.IntegratedServer server, List<String> flags) {
        if (server == null) {
            return;
        }
        int eye = flags.stream().filter(f -> f.matches("e\\d+")).map(f -> Integer.parseInt(f.substring(1))).findFirst().orElse(4);
        boolean glow = flags.contains("glow") || flags.contains("rank_glow");
        String kind = flags.contains("witch") ? "witch" : flags.contains("hybrid") ? "hybrid" : flags.contains("werewolf") ? "werewolf" : "vampire";
        boolean raceForm = kind.equals("werewolf") && flags.contains("race_form");
        showing = true;
        // the werewolf's human form seen from the side, the back or a quarter turn ("side", "back", "quarter"); face on otherwise
        bodyOffset = flags.contains("side") ? 90 : flags.contains("back") ? 145 : flags.contains("quarter") ? 38 : 0;
        // "claws": the Memory Claws worn, seen whole with the hands in the frame
        // "fov_<n>": a field of view of its own (the whole body of a werewolf in its human form)
        mc.options.fov().set(flags.stream().filter(fl -> fl.startsWith("fov_")).findFirst().map(fl -> Integer.parseInt(fl.substring(4))).orElse(flags.contains("claws") ? 60 : 30));
        DevSkin.install();
        PreviewOverride.clearAll();
        var look = new net.ofatech.supernaturalbloodlines.core.appearance.LookPreset.Vampire(2, eye, glow);
        // the Werewolves form the scene shows: beast ("beast"), the human form (a werewolf, "wolfhuman"), or none, so a beast form a shot before left in the world
        // save is gone (a hybrid's draconic body came out as the wolf's head)
        String wolfFormName = !raceForm && (kind.equals("werewolf") || flags.contains("wolfhuman")) ? flags.contains("beast") ? "BEAST" : "HUMAN" : "NONE";
        if (!kind.equals("vampire") && !kind.equals("witch")) {
            // Werewolves' client reads a synced "form" into the form it already has (deserializeUpdateNBT calls switchForm(form) with its own field), so the
            // client learns a form only from the form action; the scene sets the client's copy itself once the new faction has reached it
            Thread later = new Thread(() -> {
                try {
                    Thread.sleep(2000);
                } catch (InterruptedException e) {
                    return;
                }
                mc.execute(() -> {
                    try {
                        Class<?> forms = Class.forName("de.teamlapen.werewolves.api.entities.werewolf.WerewolfForm");
                        Object wolf = de.teamlapen.vampirism.api.VampirismAPI.factionPlayerHandler(mc.player).getCurrentFactionPlayer().orElseThrow();
                        // "beast": Werewolves' beast form, a transformed werewolf
                        wolf.getClass().getMethod("switchForm", forms).invoke(wolf, forms.getField(wolfFormName).get(null));
                        if (flags.contains("angry")) {
                            // "angry": the roar's anger on the client for the whole shot (what an Alpha's roar or a rage sets)
                            net.ofatech.supernaturalbloodlines.client.RoarClient.show(mc.player.getId(), 1_000_000);
                        }
                    } catch (ReflectiveOperationException | RuntimeException e) {
                        net.ofatech.supernaturalbloodlines.SupernaturalBloodlines.LOGGER.warn("DEVSCENE eyes: no client human form ({})", e.toString());
                    }
                });
            }, "devscene-wolf-form");
            later.setDaemon(true);
            later.start();
        }
        // the owner's own Face fit: eyes two rows tall, the mouth two rows down and two left
        // "autofit": the skin's own eyes and mouth as found (pieces at the mouth sit on this skin's mouth)
        var fit = flags.contains("autofit") ? net.ofatech.supernaturalbloodlines.core.appearance.FaceFit.AUTO
                : new net.ofatech.supernaturalbloodlines.core.appearance.FaceFit(0, 0, 0, 0, 0, 2, -2, 0, 2, 0, 0);
        mc.player.setData(AppearanceSaved.FACE_FIT, fit);
        server.execute(() -> {
            var sp = server.getPlayerList().getPlayers().get(0);
            sp.setData(AppearanceSaved.FACE_FIT, fit);
            var handler = de.teamlapen.vampirism.api.VampirismAPI.factionPlayerHandler(sp);
            sp.setData(AppearanceSaved.LOOKS, LookChoices.EMPTY);
            // Werewolves' human form is refused to a race with forms whose human form is not open (WolfHumanGate): those scenes use a plain Tensura human
            boolean wolfForm = !wolfFormName.equals("NONE");
            io.github.manasmods.manascore.race.api.RaceAPI.getRaceFrom(sp).setRace(net.minecraft.resources.ResourceLocation.parse(wolfForm ? "tensura:human" : "tensura:true_dragonewt"), false);
            net.ofatech.supernaturalbloodlines.parts.raceforms.RaceChangeReset.settle(sp);
            net.ofatech.supernaturalbloodlines.parts.raceforms.FormService.familyOf(sp).map(r -> r.family().route())
                    .filter(r -> r instanceof net.ofatech.supernaturalbloodlines.core.raceform.FormRoute.Rite)
                    .ifPresent(r -> net.ofatech.supernaturalbloodlines.parts.raceforms.FormService.unlock(sp, ((net.ofatech.supernaturalbloodlines.core.raceform.FormRoute.Rite) r).routeId()));
            sp.setData(RaceFormSaved.STATE, sp.getData(RaceFormSaved.STATE).withCurrent(Form.HUMAN, 0L));
            var species = kind.equals("hybrid") ? net.ofatech.supernaturalbloodlines.core.bloodline.Species.ORIGINAL_HYBRID
                    : kind.equals("witch") ? net.ofatech.supernaturalbloodlines.core.bloodline.Species.WITCH : net.ofatech.supernaturalbloodlines.core.bloodline.Species.NONE;
            // fed, so a calm shot is calm (a hybrid at 6 blood or less flares from hunger); "hungry" for the hungry shot
            net.ofatech.supernaturalbloodlines.core.BloodlineAccess.set(sp, net.ofatech.supernaturalbloodlines.core.BloodlineAccess.get(sp).toBuilder().species(species)
                    .thirst(flags.contains("hungry") ? 4 : 20).build());
            if (kind.equals("witch")) {
                // a pure witch (owner 2026-12-14): no vampire or wolf side; "whiteeyes" picks White eyes, else Violet iris
                handler.leaveFaction(false);
                sp.setData(AppearanceSaved.WITCH_FLARE, flags.contains("whiteeyes") ? net.ofatech.supernaturalbloodlines.core.appearance.WitchFlare.WHITE
                        : net.ofatech.supernaturalbloodlines.core.appearance.WitchFlare.VIOLET);
            } else if (kind.equals("vampire")) {
                handler.setFactionAndLevel(de.teamlapen.vampirism.api.VReference.VAMPIRE_FACTION, 1);
                // fed, so a calm shot is calm (a vampire at 6 blood or less flares from hunger); "hungry" leaves a new vampire's low blood
                if (!flags.contains("hungry")) {
                    de.teamlapen.vampirism.api.VampirismAPI.vampirePlayer(sp).drinkBlood(20, 0f, de.teamlapen.vampirism.api.entity.player.vampire.IDrinkBloodContext.none());
                }
            } else {
                for (var f : de.teamlapen.vampirism.api.VampirismAPI.factionRegistry().getPlayableFactions()) {
                    if (f.getID().toString().equals("werewolves:werewolf")) {
                        handler.setFactionAndLevel(f, 1);
                    }
                }
                {
                    // a second later: the client takes the new faction after this tick and would drop a form synced with it
                    server.tell(new net.minecraft.server.TickTask(server.getTickCount() + 20, () -> {
                        try {
                            Class<?> forms = Class.forName("de.teamlapen.werewolves.api.entities.werewolf.WerewolfForm");
                            Object wolf = handler.getCurrentFactionPlayer().orElseThrow();
                            // setForm(action, form) is the form action's own call: it switches and syncs the form to the client (switchForm alone does not)
                            for (var m : wolf.getClass().getMethods()) {
                                if (m.getName().equals("setForm") && m.getParameterCount() == 2) {
                                    m.invoke(wolf, null, forms.getField(wolfFormName).get(null));
                                }
                            }
                            if (kind.equals("werewolf")) {
                                // the rank glow of the human form, the Eyes slot's checkbox
                                net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook.read(sp, "HUMAN").ifPresent(w -> net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService.setWolf(sp, "HUMAN",
                                        new net.ofatech.supernaturalbloodlines.core.appearance.LookPreset.Wolf(w.skin(), w.eye(), glow)));
                            }
                        } catch (ReflectiveOperationException | RuntimeException e) {
                            net.ofatech.supernaturalbloodlines.SupernaturalBloodlines.LOGGER.warn("DEVSCENE eyes: no Werewolves human form ({})", e.toString());
                        }
                    }));
                }
            }
            if (flags.contains("claws")) {
                net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(net.ofatech.supernaturalbloodlines.SupernaturalBloodlines.MODID, "memory_claws"))
                        .ifPresent(i -> sp.getInventory().items.set(8, new ItemStack(i)));
            }
            net.ofatech.supernaturalbloodlines.shared.appearance.VampireLook.write(sp, look);
            if (flags.contains("draconic") && !wolfForm) {
                // the owner's screenshots: the True Dragonewt in its draconic body (its Body slot's first pick fills in the body's own parts)
                sp.setData(AppearanceSaved.LOOKS, net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks.pickBody(LookChoices.EMPTY, "tensura:true_dragonewt",
                        net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks.choice("dnewt_draconic")));
            }
            boolean glowBox = flags.contains("glowbox");
            if (raceForm || glowBox || flags.contains("pick") || flags.contains("natural") || flags.contains("supernatural") || flags.contains("rank_glow")) {
                // the player's own picks (owner 2026-12-13): a teal Custom iris and a pink Custom sclera, shown when calm; set again after the race change has settled.
                // "natural": the Natural eye tile worn (#1925), with those picks when "pick" is there too; "supernatural": the old Supernatural tile, read as Natural with
                // the Glow (flare) box (owner 2026-12-18); "glowbox": the Glow (flare) box ticked on whatever tile the scene wears
                Runnable pick = () -> {
                    var looks = sp.getData(AppearanceSaved.LOOKS);
                    var eyesNow = raceForm ? new SlotChoice(java.util.Optional.of(List.of()), -1, 0, 0, 100, false)
                            : net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.calm(looks.of(Form.HUMAN).of(net.ofatech.supernaturalbloodlines.core.appearance.Slot.EYES));
                    if (flags.contains("natural") || flags.contains("supernatural")) {
                        eyesNow = new SlotChoice(java.util.Optional.of(java.util.List.of(flags.contains("natural") ? net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.NATURAL
                                : net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.SUPERNATURAL)), -1, 0, 0, 100, false, -1);
                    } else if (glowBox && !raceForm) {
                        eyesNow = new SlotChoice(java.util.Optional.of(java.util.List.of()), -1, 0, 0, 100, false, -1);
                    }
                    if (flags.contains("pick")) {
                        eyesNow = eyesNow.withTint(SlotChoice.custom(0x2FA8A0)).withSclera(SlotChoice.custom(0xF0A0C0));
                    }
                    if (flags.contains("rank") || flags.contains("rank_glow")) {
                        // "rank": Natural's Rank swatch (owner 2026-12-14); "rank_glow": the Eyes slot's Rank glow box on while calm (owner 2026-12-16)
                        eyesNow = eyesNow.withTint(SlotChoice.RANK);
                    }
                    eyesNow = net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.withFlare(eyesNow, glowBox, List.of());
                    net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService.choose(sp, Form.HUMAN, Slot.EYES, eyesNow);
                };
                pick.run();
                for (int later : new int[] {40, 80, 120}) {
                    server.tell(new net.minecraft.server.TickTask(server.getTickCount() + later, () -> {
                        pick.run();
                        net.ofatech.supernaturalbloodlines.SupernaturalBloodlines.LOGGER.warn("DEVSCENE pick eyes={}", sp.getData(AppearanceSaved.LOOKS).of(net.ofatech.supernaturalbloodlines.core.raceform.Form.HUMAN).of(net.ofatech.supernaturalbloodlines.core.appearance.Slot.EYES));
                    }));
                }
            }
            // "flare": the eyes flare (vamping out, a power used) for the whole shot; without it, calm
            net.ofatech.supernaturalbloodlines.shared.appearance.FlareService.devFlare(sp, flags.contains("flare"));
            realShifts = flags.contains("realshift");
            if (flags.contains("shifted") || flags.contains("shiftback")) {
                // Werewolves' beast form as its form action enters it (the activated event, then the form on both sides); "shiftback" leaves it again 40 ticks later,
                // so the shot (well past the 100-tick hold) shows what the eyes go back to
                shiftLater(server, sp, mc, 140, "BEAST", true);
                if (flags.contains("shiftback")) {
                    shiftLater(server, sp, mc, 180, "NONE", false);
                }
            }
            net.ofatech.supernaturalbloodlines.parts.raceforms.FormService.refresh(sp);
            net.ofatech.supernaturalbloodlines.SupernaturalBloodlines.LOGGER.warn("DEVSCENE eyes kind={} eye={} glow={} read={} wolfForm={}", kind, eye, glow,
                    net.ofatech.supernaturalbloodlines.shared.appearance.VampireLook.read(sp), net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook.current(sp));
        });
    }

    /** "realshift": the scene's shifts go through Werewolves' own action toggle instead of setting the form. */
    private static volatile boolean realShifts;

    private static void shiftLater(net.minecraft.server.MinecraftServer server, net.minecraft.server.level.ServerPlayer sp, Minecraft mc, int ticks, String form, boolean activated) {
        // a TickTask runs as soon as the server has time, not at its tick: wait on a thread instead
        Thread wait = new Thread(() -> {
            try {
                Thread.sleep(ticks * 50L);
            } catch (InterruptedException e) {
                return;
            }
            server.execute(() -> shiftNow(sp, mc, form, activated));
        }, "devscene-shift");
        wait.setDaemon(true);
        wait.start();
    }

    /** Werewolves' own key: the beast form skill on, then Vampirism's toggle of the beast form action (on, and off again), the path a player's key press takes. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void realShift(net.minecraft.server.level.ServerPlayer sp) {
        try {
            Object action = ((java.util.function.Supplier<?>) Class.forName("de.teamlapen.werewolves.core.ModActions").getField("BEAST_FORM").get(null)).get();
            Object skill = ((java.util.function.Supplier<?>) Class.forName("de.teamlapen.werewolves.core.ModSkills").getField("BEAST_FORM").get(null)).get();
            var fp = de.teamlapen.vampirism.api.VampirismAPI.factionPlayerHandler(sp).getCurrentFactionPlayer().orElseThrow();
            var skills = (de.teamlapen.vampirism.api.entity.player.skills.ISkillHandler) fp.getSkillHandler();
            // Free Will: Werewolves' full-moon control, without which shifting at will is refused (R96)
            for (Object s : new Object[] {skill, de.teamlapen.vampirism.api.VampirismRegistries.SKILL.get().get(net.minecraft.resources.ResourceLocation.parse("werewolves:free_will"))}) {
                if (s != null && !skills.isSkillEnabled((de.teamlapen.vampirism.api.entity.player.skills.ISkill) s)) {
                    skills.enableSkill((de.teamlapen.vampirism.api.entity.player.skills.ISkill) s);
                }
            }
            var handler = (de.teamlapen.vampirism.api.entity.player.actions.IActionHandler) fp.getActionHandler();
            if (!handler.isActionUnlocked((de.teamlapen.vampirism.api.entity.player.actions.IAction) action)) {
                handler.unlockActions(List.of(action));
            }
            var perm = handler.toggleAction((de.teamlapen.vampirism.api.entity.player.actions.IAction) action, new de.teamlapen.vampirism.api.entity.player.actions.IAction.ActivationContext() {
                @Override
                public java.util.Optional<net.minecraft.core.BlockPos> targetBlock() {
                    return java.util.Optional.empty();
                }

                @Override
                public java.util.Optional<net.minecraft.world.entity.Entity> targetEntity() {
                    return java.util.Optional.empty();
                }
            });
            net.ofatech.supernaturalbloodlines.SupernaturalBloodlines.LOGGER.warn("DEVSCENE real shift: {} form={}", perm, net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook.current(sp));
        } catch (ReflectiveOperationException | RuntimeException e) {
            net.ofatech.supernaturalbloodlines.SupernaturalBloodlines.LOGGER.warn("DEVSCENE real shift failed ({})", e.toString());
        }
    }

    private static void shiftNow(net.minecraft.server.level.ServerPlayer sp, Minecraft mc, String form, boolean activated) {
        if (realShifts) {
            realShift(sp);
            return;
        }
        {
            try {
                Class<?> forms = Class.forName("de.teamlapen.werewolves.api.entities.werewolf.WerewolfForm");
                Object action = Class.forName("de.teamlapen.werewolves.core.ModActions").getField("BEAST_FORM").get(null);
                action = ((java.util.function.Supplier<?>) action).get();
                Object wolf = de.teamlapen.vampirism.api.VampirismAPI.factionPlayerHandler(sp).getCurrentFactionPlayer().orElseThrow();
                if (activated) {
                    net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new de.teamlapen.vampirism.api.event.ActionEvent.ActionActivatedEvent(
                            (de.teamlapen.vampirism.api.entity.player.IFactionPlayer<?>) wolf, (de.teamlapen.vampirism.api.entity.player.actions.IAction<?>) action, 0, 0));
                }
                // a player with moon control is not refused (the dev player has none, so the event above is cancelled): the key press lights the eyes as ours does
                net.ofatech.supernaturalbloodlines.shared.appearance.FlareService.used(sp);
                Object target = forms.getField(form).get(null);
                for (var m : wolf.getClass().getMethods()) {
                    if (m.getName().equals("setForm") && m.getParameterCount() == 2) {
                        m.invoke(wolf, action, target);
                    }
                }
                Object act = action;
                mc.execute(() -> {
                    try {
                        Object own = de.teamlapen.vampirism.api.VampirismAPI.factionPlayerHandler(mc.player).getCurrentFactionPlayer().orElseThrow();
                        for (var m : own.getClass().getMethods()) {
                            if (m.getName().equals("setForm") && m.getParameterCount() == 2) {
                                m.invoke(own, act, target);
                            }
                        }
                    } catch (ReflectiveOperationException | RuntimeException e) {
                        net.ofatech.supernaturalbloodlines.SupernaturalBloodlines.LOGGER.warn("DEVSCENE shift: client form not set ({})", e.toString());
                    }
                    net.ofatech.supernaturalbloodlines.SupernaturalBloodlines.LOGGER.warn("DEVSCENE shift {} client form={}", form, net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook.current(mc.player));
                });
            } catch (ReflectiveOperationException | RuntimeException e) {
                net.ofatech.supernaturalbloodlines.SupernaturalBloodlines.LOGGER.warn("DEVSCENE shift: no Werewolves form ({})", e.toString());
            }
        }
    }

    static void apply(String spec) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        if (!ModList.get().isLoaded("tensura")) {
            return;
        }
        if (!ModList.get().isLoaded("vampirism")) {
            return;
        }
        String[] parts = spec.split("-");
        String name = parts[0];
        List<String> flags = List.of(parts).subList(1, parts.length);
        mc.options.pauseOnLostFocus = false; // an unfocused window opens the pause menu over the shot and stops the world
        var server = mc.getSingleplayerServer();
        if (server != null) {
            server.execute(() -> {
                var p = server.getPlayerList().getPlayers().get(0);
                for (String c : new String[] {"time set noon", "weather clear 100000", "gamerule doMobSpawning false", "kill @e[type=!minecraft:player]"}) {
                    server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), c);
                }
                if (!name.startsWith("hybrid_human") && net.neoforged.fml.ModList.get().isLoaded("vampirism")) {
                    // out of Werewolves' forms, which leave the player's body to Werewolves; the hybrid scenes need them
                    de.teamlapen.vampirism.api.VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(null, 0);
                }
            });
        }
        // "fp": the first person, with the GUI on (a hidden GUI hides the hand too); "rear": the third person from behind
        // "emptyhand": the first empty hotbar slot is selected, so first person shows the bare arm
        if (flags.contains("emptyhand") && mc.player != null && mc.getConnection() != null) {
            var inv = mc.player.getInventory();
            for (int slot = 0; slot < 9; slot++) {
                if (inv.getItem(slot).isEmpty()) {
                    inv.selected = slot;
                    mc.getConnection().send(new net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket(slot));
                    break;
                }
            }
        }
        mc.options.setCameraType(flags.contains("fp") ? CameraType.FIRST_PERSON : flags.contains("rear") ? CameraType.THIRD_PERSON_BACK : CameraType.THIRD_PERSON_FRONT);
        // "hitbox": the boxes F3+B draws (the hitbox and the eye line), to check what you see is what you hit
        mc.getEntityRenderDispatcher().setRenderHitBoxes(flags.contains("hitbox"));
        mc.options.hideGui = !flags.contains("fp") && !flags.contains("skin_cmd") && !flags.contains("restart_cmd") && !flags.contains("reset_cmd");
        mc.options.keyShift.setDown(name.startsWith("crouch") || flags.contains("crouch"));
        showing = HORIZONS.containsKey(name) || name.startsWith("bug_") || name.startsWith("storm") || name.startsWith("milim") || List.of("ogre", "kijin", "wicked", "luminous", "daemon", "ranga", "gabiru", "souka", "goblin", "hobgoblin", "orc", "orclord", "harpy", "carrion", "elf", "merfolk", "giant", "skeleton", "adalmann", "dryad",
                "dwarf", "motes", "salamander", "elemental", "ifrit", "sylphide", "undine", "war_gnome", "hinata", "seraph", "saint").contains(name.replace("_human", "")) || ADDON_SPIRITS.contains(name)
                || WolfScenes.is(name);
        bodyOffset = flags.contains("side") ? 90 : flags.contains("back") ? 145 : flags.contains("quarter") ? 38 : 0;
        bodyFront = name.startsWith("slime");
        howlNow = flags.contains("howl");
        realScene = name.startsWith("real_");
        restNow = (name.equals("ranga") || WolfScenes.is(name)) && !howlNow;
        strikeNow = flags.contains("strike") || flags.contains("strike_off");
        strikeOff = flags.contains("strike_off");
        skipToRaces = flags.contains("restart_cmd");
        pickRace = flags.stream().filter(fl -> fl.startsWith("pick_")).findFirst().map(fl -> fl.substring(5)).orElse(null);
        // "pitch_<n>" / "pitch_m<n>": the player's pitch, so the third-person camera frames a tall body (its eyes high) from above or below
        pitchNow = flags.stream().filter(fl -> fl.startsWith("pitch_")).findFirst().map(fl -> Float.parseFloat(fl.substring(6).replace('m', '-'))).orElse(null);
        showing |= DollScenes.is(name);
        airNow = flags.contains("air");
        // "bcswing": Better Combat's sword swing played over and over; "roll": Bosses'Rise's forward dodge roll played over and over (each replayed every ten ticks, so a shot
        // lands within a move)
        bcSwingNow = flags.contains("bcswing");
        rollNow = flags.contains("roll");
        twTicks = flags.contains("tw") ? 200 : 0;
        if (!listening) {
            listening = true;
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
                var p = Minecraft.getInstance().player;
                if (p != null && Minecraft.getInstance().options.hideGui) {
                    p.setXRot(pitchNow != null ? pitchNow : showing || realScene ? -5f : p.isCrouching() ? 14f : 16f);
                    p.xRotO = p.getXRot();
                }
                if (p != null && howlNow) {
                    p.tickCount = 640 * 100 + 45; // the middle of a howl
                } else if (p != null && restNow) {
                    p.tickCount = 640 * 100 + 300; // between howls
                }
                if (skipToRaces && Minecraft.getInstance().screen != null && Minecraft.getInstance().screen.getClass().getName().equals("dev.dedek.greatsage.client.ReincarnationScene")) {
                    // Great Sage's picker asks for a drawn sigil before its race carousel; a restart shot skips to the carousel (its private races())
                    skipToRaces = false;
                    try {
                        var races = Minecraft.getInstance().screen.getClass().getDeclaredMethod("races");
                        races.setAccessible(true);
                        races.invoke(Minecraft.getInstance().screen);
                        // "pick_<race path>": the carousel turned to that race (its open card), as the player's arrows would
                        String pick = pickRace;
                        if (pick != null && Minecraft.getInstance().player.containerMenu instanceof io.github.manasmods.tensura.menu.ReincarnationMenu menu) {
                            var pool = menu.getRacePool();
                            for (int i = 0; i < pool.size(); i++) {
                                if (String.valueOf(pool.get(i).getRegistryName()).endsWith(":" + pick)) {
                                    var carouselField = Minecraft.getInstance().screen.getClass().getDeclaredField("carousel");
                                    carouselField.setAccessible(true);
                                    Object carousel = carouselField.get(Minecraft.getInstance().screen);
                                    var target = carousel.getClass().getDeclaredField("target");
                                    var position = carousel.getClass().getDeclaredField("position");
                                    target.setAccessible(true);
                                    position.setAccessible(true);
                                    target.setInt(carousel, i);
                                    position.setFloat(carousel, i);
                                }
                            }
                        }
                    } catch (ReflectiveOperationException | RuntimeException ex) {
                        net.ofatech.supernaturalbloodlines.SupernaturalBloodlines.LOGGER.warn("DEVSCENE Great Sage's carousel could not be opened: {}", ex.toString());
                    }
                }
                if (p != null && mimicNow != null) {
                    p.setData(net.ofatech.supernaturalbloodlines.shared.mimicry.MimicSaved.VIEW, mimicNow);
                }
                if (p != null && rowNow && p.getVehicle() instanceof net.minecraft.world.entity.vehicle.Boat boat) {
                    boat.setPaddleState(true, true);
                    if (strokeNow != null) {
                        // "stroke_<degrees>": both oars held at that point of the stroke (Boat.paddlePositions, read by getRowingTime), so a shot shows one phase
                        try {
                            var f = net.minecraft.world.entity.vehicle.Boat.class.getDeclaredField("paddlePositions");
                            f.setAccessible(true);
                            float[] at = (float[]) f.get(boat);
                            at[0] = at[1] = strokeNow;
                        } catch (ReflectiveOperationException ex) {
                            net.ofatech.supernaturalbloodlines.SupernaturalBloodlines.LOGGER.warn("DEVSCENE could not hold the oars: {}", ex.toString());
                        }
                    }
                }
                if (p != null && diveY != null) {
                    // "dive": held under the water (a boat floats up, a player sinks); the client moves a boat its player steers
                    var under = p.getVehicle() != null ? p.getVehicle() : p;
                    under.setPos(pool.getX() + 0.5, diveY, pool.getZ() + 0.5);
                    under.setDeltaMovement(0, 0, 0);
                    if (swimNow && p.getVehicle() == null) {
                        // "swim": sprint-swimming under the water, moving forward (held in place, but a quarter block behind a tick ago: the copy reads that as
                        // its motion, which Tensura's shouldSwim needs)
                        p.setSprinting(true);
                        p.setSwimming(true);
                        p.setPose(net.minecraft.world.entity.Pose.SWIMMING);
                        var ahead = p.getLookAngle().multiply(1, 0, 1).normalize().scale(0.25);
                        p.xo = p.xOld = p.getX() - ahead.x;
                        p.zo = p.zOld = p.getZ() - ahead.z;
                        p.setDeltaMovement(ahead);
                    }
                }
                if (p != null && twTicks > 0 && twTicks-- % 20 == 0) {
                    // "tw": the Teen Wolf shift worn in Werewolves' human form, sent as the gallery sends it, again each second while the race change settles
                    for (String[] pick : new String[][] {{"wolf_ears", "werewolf_ears_pointed"}, {"wolf_claws", "werewolf_claws_long"}, {"wolf_mouth", "werewolf_fangs"}, {"wolf_head", "werewolf_brow"},
                            {"wolf_marks", "werewolf_sideburns"}}) {
                        net.neoforged.neoforge.network.PacketDistributor.sendToServer(new net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceNet.Choose(Form.HUMAN.key(), pick[0],
                                new SlotChoice(java.util.Optional.of(List.of(pick[1])), -1, 0, 0, 100, false, -1)));
                    }
                }
                if (p != null && (bcSwingNow || rollNow) && moveTicks++ % 10 == 0) {
                    DevMoves.replay(p, bcSwingNow, rollNow);
                }
                if (p != null && airNow) {
                    p.setOnGround(false); // off the ground: the winged bodies fly
                }
                if (p != null && strikeNow) {
                    p.attackAnim = 0.5f; // the middle of a swing: the strike
                    p.oAttackAnim = 0.5f;
                    p.swingingArm = strikeOff ? net.minecraft.world.InteractionHand.OFF_HAND : net.minecraft.world.InteractionHand.MAIN_HAND; // "strike_off": the off hand's swing
                }
                if (p != null && bodyOffset != 0 && p.getVehicle() != null) {
                    // a rider faces its boat (mounting turns it so, and its body follows the boat): the view is turned from the boat instead
                    p.setYRot(p.getVehicle().getYRot() - bodyOffset);
                    p.yRotO = p.getYRot();
                    p.yHeadRotO = p.yHeadRot = p.getVehicle().getYRot();
                } else if (p != null && (bodyOffset != 0 || showing || bodyFront)) {
                    p.yBodyRot = p.getYRot() + bodyOffset;
                    p.yBodyRotO = p.yBodyRot;
                    p.yHeadRotO = p.yHeadRot = p.yBodyRot;
                }
            });
        }
        // "item_<namespace>.<path>": that item in the main hand, on both sides (a right-click is the server's); "block": the use key held down, as a player holding a block
        ItemStack held = flags.stream().filter(fl -> fl.startsWith("item_")).findFirst()
                .flatMap(fl -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.ResourceLocation.parse(fl.substring(5).replaceFirst("\\.", ":"))))
                .map(ItemStack::new).orElseGet(() -> flags.contains("sword") || flags.contains("block") ? new ItemStack(Items.IRON_SWORD) : ItemStack.EMPTY);
        mc.player.setItemSlot(EquipmentSlot.MAINHAND, held.copy());
        if (server != null) {
            server.execute(() -> server.getPlayerList().getPlayers().get(0).setItemSlot(EquipmentSlot.MAINHAND, held.copy()));
        }
        mc.options.keyUse.setDown(flags.contains("block"));
        mc.player.setItemSlot(EquipmentSlot.HEAD, flags.contains("armour") ? new ItemStack(Items.IRON_HELMET) : ItemStack.EMPTY);
        mc.player.setItemSlot(EquipmentSlot.CHEST, flags.contains("armour") ? new ItemStack(Items.IRON_CHESTPLATE) : ItemStack.EMPTY);
        mc.player.setItemSlot(EquipmentSlot.LEGS, flags.contains("armour") ? new ItemStack(Items.IRON_LEGGINGS) : ItemStack.EMPTY);
        mc.player.setItemSlot(EquipmentSlot.FEET, flags.contains("armour") ? new ItemStack(Items.IRON_BOOTS) : ItemStack.EMPTY);
        // "off_<namespace>.<path>": that item in the off hand (the first person shows the race's own arm in the empty main hand beside it)
        ItemStack off = flags.stream().filter(fl -> fl.startsWith("off_")).findFirst()
                .flatMap(fl -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.ResourceLocation.parse(fl.substring(4).replaceFirst("\\.", ":"))))
                .map(ItemStack::new).orElseGet(() -> flags.contains("armour") ? new ItemStack(Items.SHIELD) : ItemStack.EMPTY);
        mc.player.setItemSlot(EquipmentSlot.OFFHAND, off.copy());
        if (server != null) {
            server.execute(() -> server.getPlayerList().getPlayers().get(0).setItemSlot(EquipmentSlot.OFFHAND, off.copy()));
        }
        // "curio_<namespace>.<path>": that item worn in Curios' hands slot (Infinity's worn gauntlet); without it, the hands slot is emptied
        ItemStack curio = flags.stream().filter(fl -> fl.startsWith("curio_")).findFirst()
                .flatMap(fl -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.ResourceLocation.parse(fl.substring(6).replaceFirst("\\.", ":"))))
                .map(ItemStack::new).orElse(ItemStack.EMPTY);
        if (server != null && ModList.get().isLoaded("curios")) {
            server.execute(() -> top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(server.getPlayerList().getPlayers().get(0))
                    .flatMap(inv -> inv.getStacksHandler("hands")).ifPresent(h -> h.getStacks().setStackInSlot(0, curio.copy())));
        }
        // "mimic_<namespace>.<path>": the player drawn as that mob's copy through Mimicry's view (a vanilla humanoid copy: mimic_minecraft.zombie), set each tick
        mimicNow = flags.stream().filter(fl -> fl.startsWith("mimic_")).findFirst()
                .map(fl -> new net.ofatech.supernaturalbloodlines.core.mimicry.MimicView(java.util.Optional.of(new net.ofatech.supernaturalbloodlines.core.mimicry.MimicKey(
                        net.minecraft.resources.ResourceLocation.parse(fl.substring(6).replaceFirst("\\.", ":")), "")), java.util.Optional.empty(), false)).orElse(null);
        if (mimicNow == null) {
            mc.player.setData(net.ofatech.supernaturalbloodlines.shared.mimicry.MimicSaved.VIEW, net.ofatech.supernaturalbloodlines.core.mimicry.MimicView.NONE);
        }
        // "possess_<namespace>.<path>": that mob spawned beside the player (a zombie gets a helmet) and taken by Tensura's real Possession; "release": the player leaves
        // the body as Tensura's Possession key does; neither: any body from an earlier scene is dropped
        String possess = flags.stream().filter(fl -> fl.startsWith("possess_")).findFirst().map(fl -> fl.substring(8).replaceFirst("\\.", ":")).orElse(null);
        boolean release = flags.contains("release");
        if (server != null && net.neoforged.fml.ModList.get().isLoaded("tensura")) {
            server.execute(() -> DevPossession.apply(server.getPlayerList().getPlayers().get(0), possess, release));
        }
        // "boat": the player sits in an oak boat (both paddles pulled each tick, so it rows); without it, the player gets off any vehicle
        rowNow = flags.contains("boat");
        swimNow = flags.contains("swim");
        strokeNow = flags.stream().filter(fl -> fl.startsWith("stroke_")).findFirst().map(fl -> (float) Math.toRadians(Float.parseFloat(fl.substring(7)))).orElse(null);
        diveY = null;
        if (server != null) {
            server.execute(() -> {
                var sp = server.getPlayerList().getPlayers().get(0);
                sp.stopRiding();
                double y = sp.getY();
                boolean dive = flags.contains("dive");
                if (flags.contains("water") || dive) {
                    // "water"/"dive": one pool, dug once where the first water scene stood (its surface the old ground, five deep, 25 across), the player put
                    // back in its middle each scene: on the surface for a boat, held two under it for "dive"
                    if (pool == null) {
                        int top = sp.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sp.getBlockX(), sp.getBlockZ()) - 1;
                        pool = new net.minecraft.core.BlockPos(sp.getBlockX(), top, sp.getBlockZ());
                        for (int dx = -12; dx <= 12; dx++) {
                            for (int dz = -12; dz <= 12; dz++) {
                                for (int dy = -4; dy <= 4; dy++) {
                                    sp.level().setBlock(pool.offset(dx, dy, dz), (dy <= 0 ? net.minecraft.world.level.block.Blocks.WATER : net.minecraft.world.level.block.Blocks.AIR).defaultBlockState(), 3);
                                }
                            }
                        }
                    }
                    y = dive ? pool.getY() - 2.0 : pool.getY() + 0.6;
                    sp.teleportTo(pool.getX() + 0.5, y, pool.getZ() + 0.5);
                    if (dive) {
                        double at = y;
                        mc.execute(() -> diveY = at);
                    }
                }
                if (rowNow) {
                    var boat = new net.minecraft.world.entity.vehicle.Boat(sp.level(), sp.getX(), y, sp.getZ());
                    boat.setYRot(sp.getYRot());
                    sp.level().addFreshEntity(boat);
                    sp.startRiding(boat, true);
                }
            });
        }
        // a show scene's stand-in race outlives the scene otherwise, and the next scene (a slime body) is drawn as that race's human body
        PreviewOverride.clear(mc.player.getUUID());
        if (name.equals("eyes")) {
            eyes(mc, server, flags);
            return;
        }
        if (FireScenes.is(name)) {
            FireScenes.run(name, mc, server);
            return;
        }
        if (showing) {
            mc.options.fov().set(flags.contains("close") ? 40 : name.equals("war_gnome") ? 88 : HORIZONS.containsKey(name) ? 80 : name.equals("ranga") || name.equals("salamander") ? 70 : 57);
            show(name, flags, false);
            return;
        }
        if (DollScenes.isReal(name)) {
            mc.options.fov().set(70);
            DollScenes.real(name, server);
            return;
        }
        if (name.startsWith("real_")) {
            // "real_<race>_human": the player also takes the human form (its rite unlocked), the form the human-form defaults are drawn in
            boolean humanNow = name.endsWith("_human");
            String base = humanNow ? name.substring(0, name.length() - "_human".length()) : name;
            mc.options.fov().set(flags.stream().filter(fl -> fl.startsWith("fov_")).findFirst().map(fl -> Integer.parseInt(fl.substring(4)))
                    .orElse(flags.contains("close") ? 30 : base.equals("real_ranga") ? 90 : WolfScenes.is(base.substring(5)) ? WolfScenes.FOV : 70)); // "fov_<n>": a field of view of its own
            // the dev player really becomes this race, then Resets both forms as the gallery's Reset does; the shot after it is the gallery of that real player
            String race = APEX.contains(base.substring(5)) ? "supernaturalbloodlines:" + base.substring(5) : switch (base) {
                case "real_storm" -> "tensurahorizons:storm_dragon";
                case "real_divine" -> "tensura:divine_dragon";
                case "real_ogre" -> "tensura:ogre";
                case "real_kijin" -> "tensura:kijin";
                case "real_luminous" -> "tensura:vampire";
                case "real_daemon" -> "tensura:arch_daemon";
                case "real_ranga" -> "mysticism:tempest_star_wolf";
                case "real_gabiru" -> "tensura:dragonewt";
                case "real_true_dragonewt" -> "tensura:true_dragonewt";
                case "real_lizardman" -> "tensura:lizardman";
                case "real_person" -> "tensura:human"; // not "real_human": the "_human" suffix asks for the human form
                case "real_goblin" -> "tensura:hobgoblin";
                case "real_orc" -> "tensura:orc_lord";
                case "real_harpy" -> "tensura:harpy_queen";
                case "real_elf" -> "tensura:elf";
                case "real_merfolk" -> "tensura:merfolk";
                case "real_giant" -> "tensura:giant";
                case "real_skeleton" -> "tensura:wight_king";
                case "real_dryad" -> "tensurahorizons:dryad";
                case "real_chimera" -> "tensurahorizons:chimeran";
                case "real_phoenix" -> "tensurahorizons:blazing_phoenix";
                case "real_golem" -> "tensurahorizons:clay_golem";
                case "real_colossus" -> "tensurahorizons:eternal_colossus";
                case "real_automaton" -> "tensurahorizons:grand_automaton";
                case "real_treant" -> "tensurahorizons:world_tree_guardian";
                case "real_spider" -> "tensurahorizons:fate_weaver";
                case "real_insect" -> "mysticism:wind_soul_insect";
                case "real_carrion" -> "tensura:beastfolk";
                case "real_motes" -> "mysticism:lesser_elemental";
                case "real_salamander" -> "mysticism:medium_elemental";
                case "real_elemental" -> "mysticism:greater_elemental";
                case "real_seraph" -> "mysticism:seraph";
                case "real_saint" -> "tensura:human_saint";
                case "real_human_race" -> "tensura:human";
                case "real_bloodfiend" -> "ascension:kindred_bloodfiend";
                case "real_divine_dwarf" -> "tensura:divine_dwarf";
                case "real_slime" -> "tensura:slime";
                case "real_god_slime" -> "tensura:god_slime";
                case "real_greater_slime" -> "tensurahorizons:greater_slime";
                case "real_wolf" -> "mysticism:direwolf";
                case "real_ant" -> "mysticism:ant";
                case "real_beetle" -> "mysticism:beetle";
                case "real_mantis" -> "mysticism:mantis";
                case "real_runeforged_dwarf" -> "tensurahorizons:runeforged_dwarf";
                default -> WolfScenes.raceOf(base.substring(5)).orElse(ADDON_RACES.getOrDefault(base.substring(5), "mysticism:true_dragonoid"));
            };
            PreviewOverride.clearAll();
            net.ofatech.supernaturalbloodlines.parts.raceforms.client.RaceFormsClient.installRaceHook();
            if (server != null) {
                server.execute(() -> {
                    var sp = server.getPlayerList().getPlayers().get(0);
                    sp.setData(AppearanceSaved.LOOKS, LookChoices.EMPTY);
                    io.github.manasmods.manascore.race.api.RaceAPI.getRaceFrom(sp).setRace(net.minecraft.resources.ResourceLocation.parse(race), false);
                    net.ofatech.supernaturalbloodlines.SupernaturalBloodlines.LOGGER.warn("DEVSCENE real {} -> {}", race, io.github.manasmods.manascore.race.api.RaceAPI.getRaceFrom(sp).getRace().map(r -> r.getRaceId().toString()).orElse("none"));
                    net.ofatech.supernaturalbloodlines.parts.raceforms.RaceChangeReset.settle(sp);
                    net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService.reset(sp, Form.TRUE);
                    net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService.reset(sp, Form.HUMAN);
                    net.ofatech.supernaturalbloodlines.parts.raceforms.RaceTreeSync.sync(sp);
                    // "wear_<piece>": the player also picks that piece in its human-form slot, as the gallery's Apply does (an option that is not a default)
                    flags.stream().filter(fl -> fl.startsWith("wear_")).map(fl -> fl.substring(5)).forEach(piece -> SlotCatalog.slotOf(piece).ifPresent(s ->
                            net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService.choose(sp, Form.HUMAN, s, ShowLooks.choice(piece))));
                    // "truewear_<piece>": the same in the true form (the drake: truewear_storm_drake on a dragon)
                    flags.stream().filter(fl -> fl.startsWith("truewear_")).map(fl -> fl.substring(9)).forEach(piece -> SlotCatalog.slotOf(piece).ifPresent(s ->
                            net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService.choose(sp, Form.TRUE, s, ShowLooks.choice(piece))));
                    if (humanNow) {
                        net.ofatech.supernaturalbloodlines.parts.raceforms.FormService.familyOf(sp).map(r -> r.family().route())
                                .filter(r -> r instanceof net.ofatech.supernaturalbloodlines.core.raceform.FormRoute.Rite)
                                .ifPresent(r -> net.ofatech.supernaturalbloodlines.parts.raceforms.FormService.unlock(sp, ((net.ofatech.supernaturalbloodlines.core.raceform.FormRoute.Rite) r).routeId()));
                        sp.setData(RaceFormSaved.STATE, sp.getData(RaceFormSaved.STATE).withCurrent(Form.HUMAN, 0L));
                    } else if (flags.contains("skin_cmd")) {
                        // the true form, even when the scene before left the player in the human one
                        sp.setData(RaceFormSaved.STATE, sp.getData(RaceFormSaved.STATE).withCurrent(Form.TRUE, 0L));
                    }
                    net.ofatech.supernaturalbloodlines.parts.raceforms.FormService.refresh(sp);
                    // a show scene before this one set the view and looks on the client only; the server re-sends them only when its own value changes, so copy them back
                    var view = sp.getData(RaceFormSaved.VIEW);
                    var looks = sp.getData(AppearanceSaved.LOOKS);
                    mc.execute(() -> {
                        if (mc.player != null) {
                            mc.player.setData(RaceFormSaved.VIEW, view);
                            mc.player.setData(AppearanceSaved.LOOKS, looks);
                        }
                    });
                });
            }
            if (server != null && (flags.contains("restart_cmd") || flags.contains("reset_cmd"))) {
                // "restart_cmd": an operator runs our restart on the player (Tensura's race picker opens), "everyone" too with "everyone"; "reset_cmd": Tensura's own
                // reset instead, the same picker without our restart around it. Queued after the scene's set-up above, and the screen it opens is the shot
                String cmd = flags.contains("reset_cmd") ? "tensura edit @s reset all" : "supernaturalbloodlines edit @s restart all" + (flags.contains("everyone") ? " everyone" : "");
                server.execute(() -> {
                    var sp = server.getPlayerList().getPlayers().get(0);
                    if (flags.contains("far")) {
                        // "far": the player first walks 800 blocks from the world's origin, where a pack's entity culling (Astran Optimisation) hides GUI models left at 0,0,0
                        sp.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                        sp.getAbilities().flying = true;
                        sp.onUpdateAbilities();
                        // "spin": and has turned round a few times (a client's yaw is never wrapped; Astran's "in front" sum then fails for every entity)
                        sp.teleportTo(sp.serverLevel(), sp.getX() + 800, sp.getY() + 30, sp.getZ() + 300, flags.contains("spin") ? 1000f : sp.getYRot(), sp.getXRot());
                    }
                    server.getCommands().performPrefixedCommand(sp.createCommandSourceStack().withPermission(4), cmd);
                });
            }
            if (flags.contains("skin_cmd")) {
                // "skin_cmd": the player types SkinRestorer's /skin clear, as from the chat (handled after the scene's set-up above), and the chat, shown for this
                // scene, has the answer
                mc.player.connection.sendCommand("skin clear");
            }
            return;
        }
        if (name.startsWith("hybrid_human") && server != null) {
            // an Original hybrid whose dev-player werewolf side is in Werewolves' human form; "_glow" has the Glowing choice on
            boolean glow = name.endsWith("_glow");
            var look = new net.ofatech.supernaturalbloodlines.core.appearance.LookPreset.Vampire(2, 2, glow);
            mc.player.setData(AppearanceSaved.HYBRID_FACE, look);
            server.execute(() -> {
                var sp = server.getPlayerList().getPlayers().get(0);
                sp.setData(AppearanceSaved.HYBRID_FACE, look);
                net.ofatech.supernaturalbloodlines.core.BloodlineAccess.set(sp, net.ofatech.supernaturalbloodlines.core.BloodlineAccess.get(sp).toBuilder()
                        .species(net.ofatech.supernaturalbloodlines.core.bloodline.Species.ORIGINAL_HYBRID).build());
            });
        }
        String family = name.endsWith("lizard") ? "lizardman" : name.endsWith("dragon") ? "dragon" : name.startsWith("slime") ? "slime" : null;
        Form form = name.endsWith("_human") ? Form.HUMAN : Form.TRUE;
        if (family != null && server != null) {
            // the server recomputes the view from the player's race, so the dev player is given a race of the family (and the human form's rite when that form is shot)
            String race = switch (family) {
                case "lizardman" -> "tensura:lizardman";
                case "dragon" -> "tensura:divine_dragon";
                default -> "tensura:slime";
            };
            server.execute(() -> {
                var sp = server.getPlayerList().getPlayers().get(0);
                io.github.manasmods.manascore.race.api.RaceAPI.getRaceFrom(sp).setRace(net.minecraft.resources.ResourceLocation.parse(race), false);
                net.ofatech.supernaturalbloodlines.parts.raceforms.RaceChangeReset.settle(sp);
                net.ofatech.supernaturalbloodlines.parts.raceforms.FormService.familyOf(sp).map(r -> r.family().route())
                        .filter(r -> r instanceof net.ofatech.supernaturalbloodlines.core.raceform.FormRoute.Rite)
                        .ifPresent(r -> net.ofatech.supernaturalbloodlines.parts.raceforms.FormService.unlock(sp, ((net.ofatech.supernaturalbloodlines.core.raceform.FormRoute.Rite) r).routeId()));
                sp.setData(RaceFormSaved.STATE, sp.getData(RaceFormSaved.STATE).withCurrent(form, 0L));
                // Tensura gives a slime a scale of 0.25, which also pulls the third-person camera to a block away: put it back to where a normal player's is
                var scale = sp.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE);
                if (scale != null && !flags.contains("rawscale")) {
                    scale.setBaseValue(name.startsWith("slime") ? 2.0 : 1.0);
                }
                net.ofatech.supernaturalbloodlines.parts.raceforms.FormService.refresh(sp);
                net.ofatech.supernaturalbloodlines.SupernaturalBloodlines.LOGGER.warn("DEVSCENE {} race={} family={} view={} state={}", name, io.github.manasmods.manascore.race.api.RaceAPI.getRaceFrom(sp).getRace().map(r -> r.getRaceId().toString()).orElse("none"),
                        net.ofatech.supernaturalbloodlines.parts.raceforms.FormService.familyOf(sp).map(r -> r.family().id()).orElse("none"), sp.getData(RaceFormSaved.VIEW), sp.getData(RaceFormSaved.STATE));
            });
        }
        if (family != null) {
            FormClientView.set(new FormStatePayload(true, family, form, true, "none", "", 0, ""));
            mc.player.setData(RaceFormSaved.VIEW, new FormView(family, form, Optional.empty()));
        }
        // a body of ours picked in the Body slot of the true form, written the way the gallery's Apply does (on the server, which syncs it back)
        if (server != null) {
            boolean pick = name.startsWith("slime_") && !name.endsWith("_human");
            server.execute(() -> {
                var sp = server.getPlayerList().getPlayers().get(0);
                sp.setData(AppearanceSaved.LOOKS, LookChoices.EMPTY);
                if (pick) {
                    net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService.choose(sp, Form.TRUE, Slot.BODY,
                            new SlotChoice(Optional.of(List.of(name.toLowerCase(Locale.ROOT))), -1, 0, 0, 100, false));
                }
                flags.stream().filter(fl -> fl.startsWith("hair_")).findFirst().ifPresent(hair -> net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService.choose(sp, Form.HUMAN,
                        Slot.HAIR, new SlotChoice(Optional.of(List.of(hair)), -1, 0, 0, 100, false)));
            });
        }
    }
}
