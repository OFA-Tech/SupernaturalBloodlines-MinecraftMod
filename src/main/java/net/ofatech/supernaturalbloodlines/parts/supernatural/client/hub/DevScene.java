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
 * <li>flags: {@code crouch} (hold sneak), {@code side} and {@code back} (the body turned 90 and 180 degrees from the view), {@code armour} (iron armour),
 * {@code sword} (an iron sword in hand).</li>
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
    private static boolean listening;
    private static boolean showing;

    static void show(String name, List<String> flags, boolean gallery) {
        var mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null) {
            return;
        }
        String race = switch (name.replace("_human", "")) {
            case "storm" -> "tensurahorizons:storm_dragon";
            case "ogre" -> "tensura:ogre";
            case "kijin" -> "tensura:kijin";
            case "wicked" -> "tensura:wicked_oni";
            case "milim" -> "mysticism:true_dragonoid";
            case "luminous" -> "tensura:vampire";
            case "daemon" -> "tensura:arch_daemon";
            case "ranga" -> "mysticism:tempest_star_wolf";
            case "gabiru" -> "tensura:dragonewt";
            case "goblin" -> "tensura:goblin";
            case "hobgoblin" -> "tensura:hobgoblin";
            case "orc" -> "tensura:orc";
            case "orclord" -> "tensura:orc_lord";
            case "harpy" -> "tensura:harpy";
            case "motes" -> "mysticism:lesser_elemental";
            case "salamander" -> "mysticism:medium_elemental";
            case "elemental", "ifrit", "sylphide", "undine", "war_gnome" -> "mysticism:greater_elemental";
            case "seraph" -> "mysticism:seraph";
            case "saint", "hinata" -> "tensura:human_saint";
            default -> {
                String addon = ADDON_RACES.get(name.replace("_human", ""));
                if (addon == null) {
                    throw new IllegalArgumentException(name);
                }
                yield addon;
            }
        };
        String family = name.startsWith("storm") ? "dragon" : name.equals("ogre") ? "ogre" : name.startsWith("milim") ? "dragonkin" : name.equals("daemon") ? "daemon" : name.equals("ranga") ? "wolf" : name.startsWith("goblin") || name.startsWith("hobgoblin") ? "goblin" : name.startsWith("orc") ? "orc" : (List.of("motes", "salamander", "elemental", "ifrit", "sylphide", "undine", "war_gnome").contains(name) || ADDON_SPIRITS.contains(name)) ? "spirit" : name.equals("seraph") ? "angel" : "";
        Form form = family.isEmpty() || name.endsWith("_human") || name.equals("daemon") ? Form.HUMAN : Form.TRUE;
        var looks = ShowLooks.reset(LookChoices.EMPTY, race, form);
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
                looks = looks.with(form, slot.get(), ShowLooks.choice(flag));
            }
            if (flag.startsWith("no_")) {
                // "no_head": that slot set to None, to see a set of pieces without the race default's piece there
                looks = looks.with(form, Slot.valueOf(flag.substring(3).toUpperCase(Locale.ROOT)), new SlotChoice(Optional.of(List.of()), -1, 0, 0, 100, false));
            }
        }
        if (flags.contains("custom")) {
            for (Slot s : List.of(Slot.SCALES, Slot.UNDERSIDE, Slot.MEMBRANE)) {
                int rgb = s == Slot.SCALES ? 0x682043 : s == Slot.UNDERSIDE ? 0xfad77e : 0x36b6bc;
                looks = looks.with(form, s, new SlotChoice(Optional.empty(), rgb, 0, 0, 100, false));
            }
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

    private DevScene() {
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
        mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        mc.options.hideGui = true;
        mc.options.keyShift.setDown(name.startsWith("crouch") || flags.contains("crouch"));
        showing = name.startsWith("storm") || name.startsWith("milim") || List.of("ogre", "kijin", "wicked", "luminous", "daemon", "ranga", "gabiru", "goblin", "hobgoblin", "orc", "orclord", "harpy", "motes", "salamander", "elemental", "ifrit", "sylphide", "undine", "war_gnome", "hinata", "seraph", "saint").contains(name.replace("_human", "")) || ADDON_SPIRITS.contains(name);
        bodyOffset = flags.contains("side") ? 90 : flags.contains("back") ? 145 : flags.contains("quarter") ? 38 : 0;
        howlNow = flags.contains("howl");
        realScene = name.startsWith("real_");
        restNow = name.equals("ranga") && !howlNow;
        strikeNow = flags.contains("strike");
        if (!listening) {
            listening = true;
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
                var p = Minecraft.getInstance().player;
                if (p != null && Minecraft.getInstance().options.hideGui) {
                    p.setXRot(showing || realScene ? -5f : p.isCrouching() ? 14f : 16f);
                    p.xRotO = p.getXRot();
                }
                if (p != null && howlNow) {
                    p.tickCount = 640 * 100 + 45; // the middle of a howl
                } else if (p != null && restNow) {
                    p.tickCount = 640 * 100 + 300; // between howls
                }
                if (p != null && strikeNow) {
                    p.attackAnim = 0.5f; // the middle of a swing: the strike
                    p.oAttackAnim = 0.5f;
                }
                if (p != null && (bodyOffset != 0 || showing)) {
                    p.yBodyRot = p.getYRot() + bodyOffset;
                    p.yBodyRotO = p.yBodyRot;
                    p.yHeadRotO = p.yHeadRot = p.yBodyRot;
                }
            });
        }
        mc.player.setItemSlot(EquipmentSlot.MAINHAND, flags.contains("sword") ? new ItemStack(Items.IRON_SWORD) : ItemStack.EMPTY);
        mc.player.setItemSlot(EquipmentSlot.HEAD, flags.contains("armour") ? new ItemStack(Items.IRON_HELMET) : ItemStack.EMPTY);
        mc.player.setItemSlot(EquipmentSlot.CHEST, flags.contains("armour") ? new ItemStack(Items.IRON_CHESTPLATE) : ItemStack.EMPTY);
        mc.player.setItemSlot(EquipmentSlot.LEGS, flags.contains("armour") ? new ItemStack(Items.IRON_LEGGINGS) : ItemStack.EMPTY);
        mc.player.setItemSlot(EquipmentSlot.FEET, flags.contains("armour") ? new ItemStack(Items.IRON_BOOTS) : ItemStack.EMPTY);
        mc.player.setItemSlot(EquipmentSlot.OFFHAND, flags.contains("armour") ? new ItemStack(Items.SHIELD) : ItemStack.EMPTY);
        if (showing) {
            mc.options.fov().set(flags.contains("close") ? 30 : name.equals("war_gnome") ? 88 : name.equals("ranga") || name.equals("salamander") ? 70 : 57);
            show(name, flags, false);
            return;
        }
        if (name.startsWith("real_")) {
            mc.options.fov().set(name.equals("real_ranga") ? 90 : 70);
            // the dev player really becomes this race, then Resets both forms as the gallery's Reset does; the shot after it is the gallery of that real player
            String race = switch (name) {
                case "real_storm" -> "tensurahorizons:storm_dragon";
                case "real_ogre" -> "tensura:ogre";
                case "real_kijin" -> "tensura:kijin";
                case "real_luminous" -> "tensura:vampire";
                case "real_daemon" -> "tensura:arch_daemon";
                case "real_ranga" -> "mysticism:tempest_star_wolf";
                case "real_gabiru" -> "tensura:dragonewt";
                case "real_goblin" -> "tensura:hobgoblin";
                case "real_orc" -> "tensura:orc_lord";
                case "real_harpy" -> "tensura:harpy_queen";
                case "real_motes" -> "mysticism:lesser_elemental";
                case "real_salamander" -> "mysticism:medium_elemental";
                case "real_elemental" -> "mysticism:greater_elemental";
                case "real_seraph" -> "mysticism:seraph";
                case "real_saint" -> "tensura:human_saint";
                default -> ADDON_RACES.getOrDefault(name.substring(5), "mysticism:true_dragonoid");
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
                    net.ofatech.supernaturalbloodlines.parts.raceforms.FormService.refresh(sp);
                });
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
