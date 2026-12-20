package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.bloodline.LineRules;
import net.ofatech.supernaturalbloodlines.core.supernatural.LadderTable;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalRace;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalState;
import net.ofatech.supernaturalbloodlines.shared.hub.HubPage;
import net.ofatech.supernaturalbloodlines.parts.supernatural.net.HubSnapshotPayload;
import net.ofatech.supernaturalbloodlines.shared.supernatural.HubSocial;

/**
 * Development only: demo data for the dev screenshots ({@code -Dsupernaturalbloodlines.devshots.demo=true}), so every populated state of the hub can be
 * photographed in a world that has no pack, no family, no other mods' quests and no learned skills. It rebuilds the client's view of the hub; it
 * changes nothing on the server and is reached only from {@link DevShots}.
 */
final class DevDemo {
    private static boolean installed;
    /** Development only: the demo pack is led by Derek and the viewer is its second Alpha (the challenge shots). */
    static boolean second;

    private DevDemo() {
    }

    /** A made-up person's id: the same name is the same id in every frame. */
    static java.util.UUID id(String name) {
        return java.util.UUID.nameUUIDFromBytes(("devdemo:" + name).getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private static java.util.Map<net.ofatech.supernaturalbloodlines.shared.supernatural.profile.Fact, List<String>> facts(String... kv) {
        java.util.Map<net.ofatech.supernaturalbloodlines.shared.supernatural.profile.Fact, List<String>> out = new java.util.EnumMap<>(net.ofatech.supernaturalbloodlines.shared.supernatural.profile.Fact.class);
        for (int i = 0; i + 1 < kv.length; i += 2) {
            out.put(net.ofatech.supernaturalbloodlines.shared.supernatural.profile.Fact.valueOf(kv[i]), kv[i + 1].isEmpty() ? List.of() : List.of(kv[i + 1].split("\\|")));
        }
        return out;
    }

    /** The profiles, requests and admin data of the demo, set once (a client view only). */
    private static void install(HubView v) {
        if (installed) {
            return;
        }
        installed = true;
        String me = v.player().getName().getString();
        var map = new java.util.HashMap<java.util.UUID, net.ofatech.supernaturalbloodlines.parts.supernatural.net.ProfilePayload>();
        map.put(id("Derek"), new net.ofatech.supernaturalbloodlines.parts.supernatural.net.ProfilePayload(id("Derek"), false, facts("NAME", "Derek", "SPECIES", "werewolf",
                "RANK", "coalpha", "LEVEL", "9", "PACK", me, "PACK_DAYS", "12", "SIRE", "", "LINE", "", "GENES", "werewolf", "ANCHOR", me, "PRESENCE", "online", "BONUS", "20|4")));
        map.put(id("Liam"), new net.ofatech.supernaturalbloodlines.parts.supernatural.net.ProfilePayload(id("Liam"), false, facts("NAME", "Liam", "SPECIES", "werewolf",
                "RANK", "beta", "LEVEL", "4", "PACK", me, "PACK_DAYS", "3", "SIRE", "", "LINE", "", "ANCHOR", "Derek", "PRESENCE", "online", "BONUS", "")));
        map.put(id("Stranger"), new net.ofatech.supernaturalbloodlines.parts.supernatural.net.ProfilePayload(id("Stranger"), false, java.util.Map.of()));
        map.put(id("Klaus"), new net.ofatech.supernaturalbloodlines.parts.supernatural.net.ProfilePayload(id("Klaus"), false, facts("NAME", "Klaus", "SPECIES", "vampire", "LEVEL", "14", "PRESENCE", "online")));
        String groupKind = System.getProperty("supernaturalbloodlines.devshots.demo.group", "");
        if (!groupKind.isBlank() && !groupKind.startsWith("empty")) {
            // a mate of the demo group: the Profile names the group and its type
            map.put(id("Group|mate"), new net.ofatech.supernaturalbloodlines.parts.supernatural.net.ProfilePayload(id("Group|mate"), false, facts("NAME", "Rowan", "SPECIES", "witch",
                    "LEVEL", "6", "PACK", me + "|" + groupKind, "PACK_DAYS", "9", "PRESENCE", "online")));
        }
        map.put(id("Tyler"), new net.ofatech.supernaturalbloodlines.parts.supernatural.net.ProfilePayload(id("Tyler"), false, facts("NAME", "Tyler", "SPECIES", "hybrid", "LEVEL", "7", "SIRE", me)));
        map.put(v.player().getUUID(), new net.ofatech.supernaturalbloodlines.parts.supernatural.net.ProfilePayload(v.player().getUUID(), false, facts("NAME", me, "SPECIES", "original_hybrid",
                "RANK", "alpha", "LEVEL", "12", "PACK", me, "PACK_DAYS", "40", "SIRE", "Klaus", "LINE", "", "GENES", "werewolf", "ANCHOR", "", "PRESENCE", "online", "BONUS", "+25% attack")));
        // the OP view: every field, whatever the OP knows or not
        map.put(id("Derek|op"), new net.ofatech.supernaturalbloodlines.parts.supernatural.net.ProfilePayload(id("Derek|op"), true, facts("NAME", "Derek", "SPECIES", "werewolf", "RANK", "coalpha",
                "LEVEL", "9", "PACK", me, "PACK_DAYS", "12", "SIRE", "", "LINE", "Mikael", "GENES", "werewolf|doppelganger", "ANCHOR", me, "PRESENCE", "online", "BONUS", "+20% attack")));
        // the pack seen as a second Alpha: Derek leads (his own id, so the Profile finds him in the ledger)
        map.put(id("Derek|lead"), new net.ofatech.supernaturalbloodlines.parts.supernatural.net.ProfilePayload(id("Derek|lead"), false, facts("NAME", "Derek", "SPECIES", "werewolf",
                "RANK", "alpha", "LEVEL", "9", "PACK", "Derek", "PACK_DAYS", "21", "SIRE", "", "LINE", "", "GENES", "werewolf", "PRESENCE", "online", "BONUS", "24|4.8")));
        net.ofatech.supernaturalbloodlines.parts.supernatural.client.ProfileClient.demo(map);
        net.ofatech.supernaturalbloodlines.parts.supernatural.client.RequestsClient.demo(List.of(
                new net.ofatech.supernaturalbloodlines.shared.supernatural.HubRequests.Request(net.ofatech.supernaturalbloodlines.shared.supernatural.HubRequests.Kind.SIRE_CALL, id("Klaus"), "Klaus", "ab12cd34", 5000),
                new net.ofatech.supernaturalbloodlines.shared.supernatural.HubRequests.Request(net.ofatech.supernaturalbloodlines.shared.supernatural.HubRequests.Kind.PACK_INVITE, id("Derek"), "Derek", "0f0f0f0f", 4000),
                new net.ofatech.supernaturalbloodlines.shared.supernatural.HubRequests.Request(net.ofatech.supernaturalbloodlines.shared.supernatural.HubRequests.Kind.COMPULSION, net.ofatech.supernaturalbloodlines.shared.supernatural.HubRequests.NOBODY, "", "11223344", 3000)));
        if ("true".equals(System.getProperty("supernaturalbloodlines.devshots.demo.ward"))) { // demo.ward=true: the Path page's Your ward card
            net.ofatech.supernaturalbloodlines.parts.supernatural.client.WardClient.demo(new net.ofatech.supernaturalbloodlines.shared.hub.WardHub.View(List.of(
                    new net.ofatech.supernaturalbloodlines.shared.hub.WardHub.Own("0a1b2c3d", false, false, "minecraft:overworld", -120, 64, 305,
                            List.of(new net.ofatech.supernaturalbloodlines.shared.hub.WardHub.Member(id("Bonnie"), "Bonnie"), new net.ofatech.supernaturalbloodlines.shared.hub.WardHub.Member(id("Elena"), "Elena"))),
                    new net.ofatech.supernaturalbloodlines.shared.hub.WardHub.Own("4e5f6a7b", true, false, "minecraft:overworld", -118, 65, 301, List.of())),
                    List.of("Jeremy")));
        }
        net.ofatech.supernaturalbloodlines.parts.supernatural.client.AdminClient.demo(net.ofatech.supernaturalbloodlines.parts.supernatural.net.AdminNet.snapshot(Optional.empty()),
                new net.ofatech.supernaturalbloodlines.parts.supernatural.net.HubCommandReplyPayload("D1", true, List.of(net.minecraft.network.chat.Component.literal(me + ": BloodlineState[species=HYBRID, sire=Klaus]"))));
    }

    /**
     * {@code .lunar=true}: stand-in lunar events for the almanac shots (a Blood Moon in 2 days, a Super Moon in 4, a Blue Moon in 30), because Enhanced
     * Celestials is not in the dev runtime. Goes through the same {@code LunarMoods} the real source uses.
     */
    /** The Appearance gallery shot: a True Dragon in Human Form with the pieces the Figma frames show, whatever the dev player really is (the preview itself is the real player). */
    /** The pieces worn anywhere in the tree the server reads for a Lizardman (Lizardman, Dragonewt, True Dragonewt, Divine Dragon): what its gallery offers. */
    private static final List<String> LIZARDMAN_TREE = List.of("horns_small", "horns_large", "halo", "wings_leather", "tail_lizard", "scale_overlay");

    /**
     * {@code appearance_real_<slot>_<true|human>}: the gallery of the dev player as they really are (the race the scene before it gave them on the server, after a Reset),
     * with the real race hook, no stand-in tree, no preview override.
     */
    static void real(String shot) {
        // "eyes_human@hybrid": a tag after "@" only names the file, so one run can shoot the same slot for several kinds
        String arg = shot.contains("@") ? shot.substring(0, shot.indexOf('@')) : shot;
        net.ofatech.supernaturalbloodlines.parts.raceforms.client.RaceFormsClient.installRaceHook();
        net.ofatech.supernaturalbloodlines.shared.appearance.PreviewOverride.clearAll();
        net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryState.devVampire = false;
        net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryState.devWolf = false;
        var gallery = net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryState.get();
        if (arg.startsWith("wolf_") && arg.endsWith("_human")) {
            var slot = net.ofatech.supernaturalbloodlines.core.appearance.Slot.valueOf(arg.substring(0, arg.lastIndexOf('_')).toUpperCase(java.util.Locale.ROOT));
            gallery.devSelect(new net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Tab(net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Kind.WEREWOLF, "HUMAN"));
            gallery.devWolfSlot(slot);
            var p = net.minecraft.client.Minecraft.getInstance().player;
            if (p != null) {
                net.ofatech.supernaturalbloodlines.SupernaturalBloodlines.LOGGER.info("DEVSHOTS real wolf gallery: species={}, vampireFace={}, wolfForm={}",
                        net.ofatech.supernaturalbloodlines.core.BloodlineAccess.get(p).species(),
                        net.ofatech.supernaturalbloodlines.shared.appearance.VampireLook.wearsFace(p), net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook.current(p));
            }
            return;
        }
        if (arg.equals("face")) {
            gallery.devSelect(new net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Tab(net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Kind.FACE, ""));
            return;
        }
        boolean human = arg.endsWith("_human");
        String slot = arg.substring(0, arg.lastIndexOf('_'));
        var kind = human ? net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Kind.HUMAN : net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Kind.TRUE;
        gallery.devSelect(new net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Tab(kind, ""));
        var theSlot = net.ofatech.supernaturalbloodlines.core.appearance.Slot.valueOf(slot.toUpperCase(java.util.Locale.ROOT));
        gallery.devSlot(theSlot);
        if (shot.contains("~custom")) {
            // "wings_human@hybrid~custom": the slot wears a Custom colour, so its Custom swatch is on and its colour bars open (owner 2026-12-13)
            var me = net.minecraft.client.Minecraft.getInstance().player;
            var form = human ? net.ofatech.supernaturalbloodlines.core.raceform.Form.HUMAN : net.ofatech.supernaturalbloodlines.core.raceform.Form.TRUE;
            var now = me.getData(net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved.LOOKS).of(form).of(theSlot);
            var choice = now.withTint(net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice.custom(0x3FA8E0));
            if (theSlot == net.ofatech.supernaturalbloodlines.core.appearance.Slot.HAIR && now.pieces().isEmpty()) {
                choice = new net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice(java.util.Optional.of(List.of("hair_gold")), choice.tint(), 0, 0, 100, false);
            }
            if (theSlot == net.ofatech.supernaturalbloodlines.core.appearance.Slot.EYES) {
                choice = choice.withSclera(net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice.custom(0xF0A0C0));
            }
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceNet.Choose(form.key(), theSlot.key(), choice));
        }
    }

    /** "appearance_wolf@alpha": the shot's page, then the wolf rank the dev player holds for it (beta, alpha, innocent = a Beta who killed an innocent, true_alpha). */
    static void appearance(String shot) {
        int at = shot.indexOf('@');
        String variant = at < 0 ? shot : shot.substring(0, at);
        if (at >= 0) {
            var me = net.minecraft.client.Minecraft.getInstance().player;
            // "@alpha~3A6FA8": the rank, then (after a tilde) the fur colour the dev player has in both wolf forms
            String rest = shot.substring(at + 1);
            int tilde = rest.indexOf('~');
            String rankName = tilde < 0 ? rest : rest.substring(0, tilde);
            var furs = net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryState.devFur;
            furs.clear();
            if (tilde >= 0) {
                int rgb = Integer.parseInt(rest.substring(tilde + 1), 16);
                furs.put("BEAST", rgb);
                furs.put("SURVIVALIST", rgb);
                furs.put("HUMAN", rgb);
                if (me != null) {
                    // the real attachment too, so the world draw of the dev player (a werewolf in a form) wears it
                    me.setData(net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved.FUR, new net.ofatech.supernaturalbloodlines.core.appearance.WolfFur(rgb, rgb, rgb));
                }
            }
            var rank = switch (rankName) {
                case "alpha" -> net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Rank.ALPHA;
                case "true_alpha" -> net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Rank.TRUE_ALPHA;
                default -> net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Rank.BETA;
            };
            if (me != null) {
                var state = me.getData(net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments.BLOODLINE);
                me.setData(net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments.BLOODLINE, state.toBuilder()
                        .wolf(state.wolf().toBuilder().rank(rank).killedInnocent(rankName.equals("innocent")).build()).build());
            }
        }
        // the species of the dev player for this page (the dev world keeps what the last shot set): a hybrid kind on the hybrid pages, none otherwise, the rank of "@alpha" kept
        speciesFor(variant.startsWith("appearance_hybrid") ? net.ofatech.supernaturalbloodlines.core.bloodline.Species.ORIGINAL_HYBRID : net.ofatech.supernaturalbloodlines.core.bloodline.Species.NONE);
        // appearance_lizard: a creature true form (Tensura's Lizardman), whose slots are listed greyed with the note; the others are the True Dragon of the Figma frames
        boolean lizard = variant.startsWith("appearance_lizard");
        boolean slimeBody = variant.equals("appearance_slime_body");
        net.ofatech.supernaturalbloodlines.shared.raceform.FormClientView.set(new net.ofatech.supernaturalbloodlines.shared.raceform.FormStatePayload(true, lizard ? "lizardman" : slimeBody ? "slime" : "dragon",
                slimeBody ? net.ofatech.supernaturalbloodlines.core.raceform.Form.TRUE : net.ofatech.supernaturalbloodlines.core.raceform.Form.HUMAN, true, "none", "", 0, ""));
        net.ofatech.supernaturalbloodlines.shared.appearance.StudioHooks.installRace(() -> slimeBody
                ? new net.ofatech.supernaturalbloodlines.shared.appearance.StudioHooks.RacePieces(List.of(), false, net.minecraft.network.chat.Component.literal("Slime"),
                        net.ofatech.supernaturalbloodlines.core.raceform.PieceNames.BODY_VARIANTS.getOrDefault("slime", List.of()))
                : lizard
                ? new net.ofatech.supernaturalbloodlines.shared.appearance.StudioHooks.RacePieces(List.of(), false, net.minecraft.network.chat.Component.literal("Lizardman"), LIZARDMAN_TREE)
                : new net.ofatech.supernaturalbloodlines.shared.appearance.StudioHooks.RacePieces(
                        List.of("horns_large", "horns_curved", "wolf_eyes", "tusks", "ears_pointed", "wings_leather", "tail_lizard", "scale_overlay", "flame_aura"), true,
                        net.minecraft.network.chat.Component.empty(), net.ofatech.supernaturalbloodlines.core.raceform.PieceNames.ALL));
        var player = net.minecraft.client.Minecraft.getInstance().player;
        if (player != null) {
            var book = player.getData(net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved.PRESETS);
            player.setData(net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved.PRESETS, book.with(2, new net.ofatech.supernaturalbloodlines.core.appearance.LookPreset("Storm Lord",
                    java.util.Set.of(), Optional.empty(), java.util.Map.of(), Optional.empty())));
        }
        if (player != null && variant.equals("appearance_face_iris")) {
            // the player says the iris is the outer pixel of each eye: the outlines swap
            player.setData(net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved.FACE_FIT,
                    net.ofatech.supernaturalbloodlines.core.appearance.FaceFit.AUTO.with(net.ofatech.supernaturalbloodlines.core.appearance.FaceFit.IRIS_SIDE, net.ofatech.supernaturalbloodlines.core.appearance.FaceFit.IRIS_OUTER));
        }
        if (player != null && variant.startsWith("appearance_hybrid")) {
            player.setData(net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved.FACE_FIT, net.ofatech.supernaturalbloodlines.core.appearance.FaceFit.AUTO);
        }
        if (player != null && variant.equals("appearance_hybrid_fangs_far")) {
            player.setData(net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved.FACE_FIT,
                    net.ofatech.supernaturalbloodlines.core.appearance.FaceFit.AUTO.with(net.ofatech.supernaturalbloodlines.core.appearance.FaceFit.MOUTH_ROW, 1).with(net.ofatech.supernaturalbloodlines.core.appearance.FaceFit.MOUTH_X, -2));
        }
        if (player != null && variant.startsWith("appearance_hybrid_face_mouth")) {
            // the mouth nudged: one row down (and, for _x, two pixels to the left): the head picture and the fangs in it and on the 3D preview follow
            var fit = net.ofatech.supernaturalbloodlines.core.appearance.FaceFit.AUTO.with(net.ofatech.supernaturalbloodlines.core.appearance.FaceFit.MOUTH_ROW, 1);
            player.setData(net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved.FACE_FIT,
                    variant.endsWith("_x") ? fit.with(net.ofatech.supernaturalbloodlines.core.appearance.FaceFit.MOUTH_X, -2) : fit);
        }
        if (player != null && variant.equals("appearance_hybrid_fangs_low")) {
            player.setData(net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved.FACE_FIT,
                    net.ofatech.supernaturalbloodlines.core.appearance.FaceFit.AUTO.with(net.ofatech.supernaturalbloodlines.core.appearance.FaceFit.MOUTH_ROW, 1));
        }
        if (player != null && variant.equals("appearance_wolf_human_glow_fit")) {
            // the player set their eyes one row tall: the rank-coloured glow must follow, not stay two rows tall
            player.setData(net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved.FACE_FIT,
                    net.ofatech.supernaturalbloodlines.core.appearance.FaceFit.AUTO.with(net.ofatech.supernaturalbloodlines.core.appearance.FaceFit.HEIGHT, 1));
        }
        if (player != null && variant.equals("appearance_face_fit")) {
            // the fit as if the player had nudged the eye row up one and set their height to two rows: the head picture and the 3D preview must both follow
            player.setData(net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved.FACE_FIT,
                    net.ofatech.supernaturalbloodlines.core.appearance.FaceFit.AUTO.with(net.ofatech.supernaturalbloodlines.core.appearance.FaceFit.EYE_ROW, -1)
                            .with(net.ofatech.supernaturalbloodlines.core.appearance.FaceFit.HEIGHT, 2));
        }
        if (player != null && variant.startsWith("appearance_wolf_human")) {
            DevSkin.install();
        }
        if (player != null && (variant.startsWith("appearance_vampire") || variant.equals("appearance_face") || variant.equals("appearance_face_fit") || variant.equals("appearance_face_iris"))) {
            // a vampire whose skin has low eyes (with -Ddevshots.skin=low_eyes): the preview wears Vampirism's red eyes without the player being one
            DevSkin.install();
            // the eye number is style * 2 + dark: 2 is "Iris colour, white sclera" in the own colour, 3 the same dark
            var vampireLook = new net.ofatech.supernaturalbloodlines.core.appearance.LookPreset.Vampire(2, variant.equals("appearance_vampire_dark") ? 3 : 2, true);
            net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryState.devVampireLook = vampireLook;
            net.ofatech.supernaturalbloodlines.shared.appearance.PreviewOverride.hoverVampire(player.getUUID(), vampireLook);
        }
        if (player != null && variant.startsWith("appearance_hybrid")) {
            // a real Original hybrid (no Vampirism vampire): the Vampirism group opens and the eyes come from our own attachment
            DevSkin.install();
            var look = new net.ofatech.supernaturalbloodlines.core.appearance.LookPreset.Vampire(2, variant.startsWith("appearance_hybrid_eyes_dark") ? 4 : 2, true);
            player.setData(net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved.HYBRID_FACE, look);
            var server = net.minecraft.client.Minecraft.getInstance().getSingleplayerServer();
            if (server != null) {
                // the real path: the server's player holds the species and the look, and syncs them back
                server.execute(() -> {
                    var sp = server.getPlayerList().getPlayer(player.getUUID());
                    if (sp != null) {
                        sp.setData(net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved.HYBRID_FACE, look);
                    }
                });
            }
            if (variant.equals("appearance_hybrid") || variant.startsWith("appearance_hybrid_eyes") || variant.startsWith("appearance_hybrid_glow") || variant.startsWith("appearance_hybrid_face_mouth") || variant.startsWith("appearance_hybrid_fangs")) {
                // the dev player is in a werewolf form, which the world draw leaves to Werewolves: show the human-form look in the 3D preview as the owner sees it
                net.ofatech.supernaturalbloodlines.shared.appearance.PreviewOverride.hoverVampire(player.getUUID(), look);
            }
        }
        if (player != null && variant.equals("appearance_vampire_lizard")) {
            // a player whose true form is a Lizardman creature, looking at Vampirism: the preview must still be the human form
            player.setData(net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved.VIEW,
                    new net.ofatech.supernaturalbloodlines.core.raceform.FormView("lizardman", net.ofatech.supernaturalbloodlines.core.raceform.Form.TRUE, Optional.empty()));
        }
        var gallery = net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryState.get();
        net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryState.devVampire = variant.startsWith("appearance_vampire");
        net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryState.devWolf = variant.startsWith("appearance_wolf");
        if (variant.startsWith("appearance_wolf")) {
            // what the dev player wears in each wolf form: none of them the first tile, so the star is seen to move
            var looks = net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryState.devWolfLooks;
            looks.put("BEAST", new net.ofatech.supernaturalbloodlines.core.appearance.LookPreset.Wolf(3, 4, true));
            looks.put("SURVIVALIST", new net.ofatech.supernaturalbloodlines.core.appearance.LookPreset.Wolf(5, 2, true));
            looks.put("HUMAN", new net.ofatech.supernaturalbloodlines.core.appearance.LookPreset.Wolf(1, 0, true));
            gallery.devWolfTab(variant.endsWith("_eyes") ? net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryModel.WolfTab.EYES
                    : variant.endsWith("_glow") || variant.endsWith("_glow_fit") ? net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryModel.WolfTab.GLOW
                    : net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryModel.WolfTab.SKIN);
        }
        if (variant.endsWith("_glow") && (variant.startsWith("appearance_vampire") || variant.startsWith("appearance_hybrid"))) {
            gallery.devVampireTab(net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryModel.VampireTab.GLOW);
        } else if (variant.contains("fangs")) {
            gallery.devVampireTab(net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryModel.VampireTab.FANGS);
        } else {
            gallery.devVampireTab(net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryModel.VampireTab.EYES);
        }
        var tab = switch (variant) {
            case "appearance_vampire_dark" -> new net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Tab(net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Kind.VAMPIRE, "");
            case "appearance_true", "appearance_lizard", "appearance_slime_body" -> new net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Tab(net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Kind.TRUE, "");
            case "appearance_face", "appearance_face_fit", "appearance_face_iris", "appearance_hybrid_face", "appearance_hybrid_face_mouth", "appearance_hybrid_face_mouth_x" -> new net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Tab(net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Kind.FACE, "");
            case "appearance_vampire", "appearance_vampire_eyes", "appearance_vampire_eyes_style", "appearance_vampire_eyes_slit", "appearance_vampire_eyes_empty", "appearance_vampire_horns", "appearance_vampire_glow", "appearance_vampire_lizard", "appearance_hybrid", "appearance_hybrid_eyes", "appearance_hybrid_eyes_dark", "appearance_hybrid_glow", "appearance_hybrid_fangs", "appearance_hybrid_fangs_low", "appearance_hybrid_fangs_far" -> new net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Tab(net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Kind.VAMPIRE, "");
            case "appearance_wolf", "appearance_wolf_eyes", "appearance_wolf_glow", "appearance_wolf_fur" -> new net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Tab(net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Kind.WEREWOLF, "BEAST");
            case "appearance_wolf_survival", "appearance_wolf_survival_eyes", "appearance_wolf_survival_fur" -> new net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Tab(net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Kind.WEREWOLF, "SURVIVALIST");
            case "appearance_wolf_human", "appearance_wolf_human_glow", "appearance_wolf_human_glow_fit", "appearance_wolf_human_wolf_ears", "appearance_wolf_human_wolf_claws", "appearance_wolf_human_wolf_mouth", "appearance_wolf_human_wolf_head", "appearance_wolf_human_wolf_marks" -> new net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Tab(net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Kind.WEREWOLF, "HUMAN");
            case "appearance_mimicry" -> new net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Tab(net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Kind.MIMICRY, "");
            default -> new net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Tab(net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Kind.HUMAN, "");
        };
        gallery.devSelect(new net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Tab(net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Kind.HUMAN, ""));
        gallery.devSelect(tab);
        gallery.devLook(2);
        if (variant.startsWith("appearance_wolf_human_wolf_")) {
            // the Werewolves page's shape tabs of the human form: Ears, Claws, Fangs, Brow, Sideburns
            gallery.devWolfSlot(net.ofatech.supernaturalbloodlines.core.appearance.Slot.valueOf(variant.substring("appearance_wolf_human_".length()).toUpperCase(java.util.Locale.ROOT)));
        }
        if (variant.contains("fangs") && (variant.startsWith("appearance_vampire") || variant.startsWith("appearance_hybrid"))) {
            gallery.devVampireTab(net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryModel.VampireTab.FANGS); // Your race's Mouth
        }
        // the tile filters: the eye styles one chip away, a search, nothing matching, and Horns with its chips
        var F = net.ofatech.supernaturalbloodlines.core.appearance.TileFilter.State.EMPTY;
        var eyes = net.ofatech.supernaturalbloodlines.core.appearance.Slot.EYES;
        switch (variant) {
            case "appearance_vampire_eyes_style" -> gallery.devFilter(eyes, F.toggle(net.ofatech.supernaturalbloodlines.core.appearance.TileFilter.Chip.STYLE));
            case "appearance_vampire_eyes_slit" -> gallery.devFilter(eyes, F.withQuery("slit"));
            case "appearance_vampire_eyes_empty" -> gallery.devFilter(eyes, F.withQuery("zzz").toggle(net.ofatech.supernaturalbloodlines.core.appearance.TileFilter.Chip.GLOWS));
            case "appearance_vampire_horns" -> gallery.devSlot(net.ofatech.supernaturalbloodlines.core.appearance.Slot.HORNS);
            default -> {
            }
        }
        if (variant.equals("appearance_wolf_rank")) {
            gallery.devSlot(net.ofatech.supernaturalbloodlines.core.appearance.Slot.EYES); // Your race's Eyes with the rank glow box
        }
        if (variant.equals("appearance_tail")) {
            gallery.devSlot(net.ofatech.supernaturalbloodlines.core.appearance.Slot.TAIL);
        }
        if (player != null && variant.equals("appearance_bone")) {
            player.setData(net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved.LOOKS, net.ofatech.supernaturalbloodlines.core.appearance.LookChoices.EMPTY.with(
                    net.ofatech.supernaturalbloodlines.core.raceform.Form.HUMAN, net.ofatech.supernaturalbloodlines.core.appearance.Slot.SKIN,
                    new net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice(Optional.of(List.of("bone_overlay")), -1, 0, 0, 100, false)));
        }
        if (variant.equals("appearance_hair")) {
            if (player != null) {
                player.setData(net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved.LOOKS, net.ofatech.supernaturalbloodlines.core.appearance.LookChoices.EMPTY.with(
                        net.ofatech.supernaturalbloodlines.core.raceform.Form.HUMAN, net.ofatech.supernaturalbloodlines.core.appearance.Slot.HAIR,
                        new net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice(Optional.of(List.of("hair_silver")), -1, 0, 0, 100, false)));
            }
            gallery.devSlot(net.ofatech.supernaturalbloodlines.core.appearance.Slot.HAIR);
        }
        if (slimeBody) {
            gallery.devSlot(net.ofatech.supernaturalbloodlines.core.appearance.Slot.BODY);
        }
        if (variant.equals("appearance_skin") || variant.equals("appearance_bone")) {
            gallery.devSlot(net.ofatech.supernaturalbloodlines.core.appearance.Slot.SKIN);
        }
    }

    private static void speciesFor(net.ofatech.supernaturalbloodlines.core.bloodline.Species species) {
        var me = net.minecraft.client.Minecraft.getInstance().player;
        if (me == null) {
            return;
        }
        var attachment = net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments.BLOODLINE;
        var state = me.getData(attachment).toBuilder().species(species).build();
        me.setData(attachment, state);
        var server = net.minecraft.client.Minecraft.getInstance().getSingleplayerServer();
        if (server != null) {
            server.execute(() -> {
                var sp = server.getPlayerList().getPlayer(me.getUUID());
                if (sp != null) {
                    sp.setData(attachment, state);
                }
            });
        }
    }

    static void lunar() {
        String dle = net.ofatech.supernaturalbloodlines.core.moon.LunarMood.EC_DEFAULT_NAMESPACE;
        List<net.ofatech.supernaturalbloodlines.core.moon.LunarSource.Upcoming> events = List.of(
                new net.ofatech.supernaturalbloodlines.core.moon.LunarSource.Upcoming(2, net.ofatech.supernaturalbloodlines.core.moon.LunarMood.ofEvent(dle, "blood_moon"), 0xFF5555, "lunar.event." + dle + ".blood_moon"),
                new net.ofatech.supernaturalbloodlines.core.moon.LunarSource.Upcoming(4, net.ofatech.supernaturalbloodlines.core.moon.LunarMood.ofEvent(dle, "super_moon"), 0x9A7BFF, "lunar.event." + dle + ".super_moon"),
                new net.ofatech.supernaturalbloodlines.core.moon.LunarSource.Upcoming(30, net.ofatech.supernaturalbloodlines.core.moon.LunarMood.ofEvent(dle, "blue_moon"), 0x55AAFF, "lunar.event." + dle + ".blue_moon"));
        net.ofatech.supernaturalbloodlines.core.moon.LunarMoods.use(new net.ofatech.supernaturalbloodlines.core.moon.LunarSource() {
            @Override
            public net.ofatech.supernaturalbloodlines.core.moon.LunarMood now(net.minecraft.world.level.Level level) {
                return net.ofatech.supernaturalbloodlines.core.moon.LunarMood.NONE;
            }

            @Override
            public List<Upcoming> ahead(net.minecraft.world.level.Level level, int days) {
                return events.stream().filter(e -> e.days() < days).toList();
            }
        }, null);
    }

    /**
     * {@code .demo.group=clan|coven|brotherhood|empty_clan|empty_coven|empty_brotherhood|empty}: the viewer leads a group of that type
     * (three members, one away, one ally), or is a fit leader of one with nobody yet, or leads nothing. Without the property the demo pack is the pack.
     */
    private static void group(HubView v) {
        String kind = System.getProperty("supernaturalbloodlines.devshots.demo.group");
        if (kind == null || kind.isBlank()) {
            return;
        }
        String me = v.player().getName().getString();
        if (kind.equals("pack")) {
            // the viewer leads a pack: the Pack page draws the demo pack of the snapshot, the wolf parts and the pack powers
            net.ofatech.supernaturalbloodlines.parts.supernatural.client.GroupClient.demo(new net.ofatech.supernaturalbloodlines.core.group.GroupView(
                    net.ofatech.supernaturalbloodlines.core.group.GroupType.PACK, true, net.ofatech.supernaturalbloodlines.core.group.GroupView.LEADER, me, 9, List.of()));
            return;
        }
        if (kind.equals("empty")) {
            net.ofatech.supernaturalbloodlines.parts.supernatural.client.GroupClient.demo(net.ofatech.supernaturalbloodlines.core.group.GroupView.none(net.ofatech.supernaturalbloodlines.core.group.GroupType.COVEN));
            return;
        }
        boolean empty = kind.startsWith("empty_");
        var type = net.ofatech.supernaturalbloodlines.core.group.GroupType.parse(empty ? kind.substring(6) : kind).orElseThrow();
        if (empty) {
            net.ofatech.supernaturalbloodlines.parts.supernatural.client.GroupClient.demo(new net.ofatech.supernaturalbloodlines.core.group.GroupView(type, false,
                    net.ofatech.supernaturalbloodlines.core.group.GroupView.LEADER, "", 0, List.of()));
            return;
        }
        var none = net.ofatech.supernaturalbloodlines.core.group.GroupRank.NONE;
        String second = type == net.ofatech.supernaturalbloodlines.core.group.GroupType.COVEN ? "elder" : type == net.ofatech.supernaturalbloodlines.core.group.GroupType.CLAN ? "day_walker" : "member";
        var secondRank = type == net.ofatech.supernaturalbloodlines.core.group.GroupType.COVEN ? net.ofatech.supernaturalbloodlines.core.group.GroupRank.ELDER
                : type == net.ofatech.supernaturalbloodlines.core.group.GroupType.CLAN ? net.ofatech.supernaturalbloodlines.core.group.GroupRank.DAY_WALKER : none;
        if (type == net.ofatech.supernaturalbloodlines.core.group.GroupType.COVEN) {
            coven(me);
        }
        if (type == net.ofatech.supernaturalbloodlines.core.group.GroupType.BROTHERHOOD) {
            brotherhood(v, me);
            return;
        }
        byte viewer = net.ofatech.supernaturalbloodlines.core.group.GroupView.LEADER;
        if (type == net.ofatech.supernaturalbloodlines.core.group.GroupType.CLAN) {
            viewer = clan();
        }
        if (viewer != net.ofatech.supernaturalbloodlines.core.group.GroupView.LEADER) {
            // the viewer is a Day Walker or a Night Walker of Rowan's clan: Rowan is the head, the viewer's own row carries their own rank
            boolean day = viewer == net.ofatech.supernaturalbloodlines.core.group.GroupView.DAY_WALKER;
            net.ofatech.supernaturalbloodlines.parts.supernatural.client.GroupClient.demo(new net.ofatech.supernaturalbloodlines.core.group.GroupView(type, true, viewer, "Rowan", 4, List.of(
                    new net.ofatech.supernaturalbloodlines.core.group.GroupView.Row("Rowan", "leader", none, true, Optional.of(id("Group|mate"))),
                    new net.ofatech.supernaturalbloodlines.core.group.GroupView.Row(me, day ? "day_walker" : "member", day ? secondRank : none, true, Optional.of(v.player().getUUID())),
                    new net.ofatech.supernaturalbloodlines.core.group.GroupView.Row("Mira", "member", none, true, Optional.of(id("Mira"))),
                    new net.ofatech.supernaturalbloodlines.core.group.GroupView.Row("Cass", "member", none, false, Optional.of(id("Cass"))),
                    new net.ofatech.supernaturalbloodlines.core.group.GroupView.Row("Scott", "ally", none, true, Optional.of(id("Scott"))))));
            return;
        }
        net.ofatech.supernaturalbloodlines.parts.supernatural.client.GroupClient.demo(new net.ofatech.supernaturalbloodlines.core.group.GroupView(type, true,
                viewer, me, 4, List.of(
                        new net.ofatech.supernaturalbloodlines.core.group.GroupView.Row(me, "leader", none, true, Optional.of(v.player().getUUID())),
                        new net.ofatech.supernaturalbloodlines.core.group.GroupView.Row("Rowan", second, secondRank, true, Optional.of(id("Group|mate"))),
                        new net.ofatech.supernaturalbloodlines.core.group.GroupView.Row("Mira", "member", none, true, Optional.of(id("Mira"))),
                        new net.ofatech.supernaturalbloodlines.core.group.GroupView.Row("Cass", "member", none, false, Optional.of(id("Cass"))),
                        new net.ofatech.supernaturalbloodlines.core.group.GroupView.Row("Scott", "ally", none, true, Optional.of(id("Scott"))))));
    }

    /** {@code .demo.brotherhood=<mark>:<state>}, for the hidden Group page captures. */
    private static void brotherhood(HubView v, String me) {
        String[] spec = System.getProperty("supernaturalbloodlines.devshots.demo.brotherhood", "8:member").split(":");
        int mark = Integer.parseInt(spec[0]);
        String state = spec.length > 1 ? spec[1] : "member";
        boolean head = state.equals("leader");
        boolean fits = !state.equals("not_fit");
        boolean on = !state.equals("off");
        boolean visible = fits && on;
        boolean complete = state.equals("complete") || mark == 20;
        int strikes = switch (state) {
            case "strike1" -> 1;
            case "strike2", "breaker" -> 2;
            default -> 0;
        };
        boolean breaker = state.equals("breaker");
        int nearby = visible && !breaker && !state.equals("alone") ? 2 : 0;
        var type = net.ofatech.supernaturalbloodlines.core.group.GroupType.BROTHERHOOD;
        var none = net.ofatech.supernaturalbloodlines.core.group.GroupRank.NONE;
        String leader = head ? me : "Rowan";
        var leaderId = head ? v.player().getUUID() : id("Rowan");
        net.ofatech.supernaturalbloodlines.parts.supernatural.client.GroupClient.demo(new net.ofatech.supernaturalbloodlines.core.group.GroupView(
                type, true, head ? net.ofatech.supernaturalbloodlines.core.group.GroupView.LEADER : net.ofatech.supernaturalbloodlines.core.group.GroupView.MEMBER,
                leader, 4, List.of(
                        new net.ofatech.supernaturalbloodlines.core.group.GroupView.Row(leader, "leader", none, true, Optional.of(leaderId)),
                        new net.ofatech.supernaturalbloodlines.core.group.GroupView.Row(head ? "Rowan" : me, state.equals("potential") ? "potential" : "member",
                                none, true, Optional.of(head ? id("Rowan") : v.player().getUUID())),
                        new net.ofatech.supernaturalbloodlines.core.group.GroupView.Row("Mira", "member", none, true, Optional.of(id("Mira"))),
                        new net.ofatech.supernaturalbloodlines.core.group.GroupView.Row("Cass", "member", none, false, Optional.of(id("Cass"))))));
        if (state.equals("loading")) {
            net.ofatech.supernaturalbloodlines.parts.supernatural.client.BrotherhoodClient.clear();
            return;
        }
        net.ofatech.supernaturalbloodlines.parts.supernatural.client.BrotherhoodClient.demo(
                new net.ofatech.supernaturalbloodlines.core.group.brotherhood.BrotherhoodView(true, fits, on, visible ? mark : 0,
                        visible ? head ? mark : complete ? 20 : Math.max(12, mark) : 0, visible && complete,
                        nearby, nearby * 3, visible, visible, visible ? strikes : 0, visible ? 3 : 0, breaker ? 43_200 : 0, visible, 25, 7));
    }

    /**
     * {@code .demo.clan=<rank>:<state>}: the clan card for the demo clan. Rank {@code head}, {@code day} or {@code night}; state {@code none} (no Charter, can forge), {@code few}
     * (no Charter, cannot), {@code held}, {@code stored}, {@code dropped}, {@code lost}, {@code lostwait}, {@code pending} (a challenge waits), {@code running}, {@code may}
     * (a Day Walker may challenge), {@code cooldown}, {@code young} (too new), {@code loading} (no view has come yet). Returns the rank for the group view. Development only.
     */
    private static byte clan() {
        String[] spec = System.getProperty("supernaturalbloodlines.devshots.demo.clan", "head:none").split(":");
        String rank = spec[0];
        String state = spec.length > 1 ? spec[1] : "none";
        byte viewer = rank.equals("day") ? net.ofatech.supernaturalbloodlines.core.group.GroupView.DAY_WALKER : rank.equals("night") ? net.ofatech.supernaturalbloodlines.core.group.GroupView.MEMBER
                : net.ofatech.supernaturalbloodlines.core.group.GroupView.LEADER;
        if (state.equals("loading")) {
            net.ofatech.supernaturalbloodlines.parts.supernatural.client.ClanClient.clear(); // the server has not answered yet: the cards wait
            return viewer;
        }
        byte charter = switch (state) {
            case "none", "few" -> net.ofatech.supernaturalbloodlines.core.group.clan.ClanView.CHARTER_NONE;
            case "stored" -> net.ofatech.supernaturalbloodlines.core.group.clan.ClanView.CHARTER_STORED;
            case "dropped" -> net.ofatech.supernaturalbloodlines.core.group.clan.ClanView.CHARTER_DROPPED;
            case "lost", "lostwait" -> net.ofatech.supernaturalbloodlines.core.group.clan.ClanView.CHARTER_LOST;
            default -> net.ofatech.supernaturalbloodlines.core.group.clan.ClanView.CHARTER_HELD;
        };
        var holder = new net.ofatech.supernaturalbloodlines.core.group.clan.ClanView.Charter(charter, charter == net.ofatech.supernaturalbloodlines.core.group.clan.ClanView.CHARTER_HELD ? "Rowan" : "", false,
                state.equals("none"), state.equals("lostwait") ? 7200 : 0);
        byte phase = state.equals("pending") ? net.ofatech.supernaturalbloodlines.core.group.clan.ClanView.CONTEST_PENDING : state.equals("running")
                ? net.ofatech.supernaturalbloodlines.core.group.clan.ClanView.CONTEST_RUNNING : net.ofatech.supernaturalbloodlines.core.group.clan.ClanView.CONTEST_NONE;
        int why = state.equals("cooldown") ? 7 : state.equals("young") ? 2 : 0;
        var contest = new net.ofatech.supernaturalbloodlines.core.group.clan.ClanView.Contest(phase, phase == 0 ? "" : "Rowan", phase == net.ofatech.supernaturalbloodlines.core.group.clan.ClanView.CONTEST_PENDING ? 540 : 0,
                state.equals("cooldown") ? 4 : state.equals("young") ? 5 : 0, viewer == net.ofatech.supernaturalbloodlines.core.group.GroupView.DAY_WALKER && state.equals("may"), why,
                viewer == net.ofatech.supernaturalbloodlines.core.group.GroupView.LEADER && state.equals("pending"));
        net.ofatech.supernaturalbloodlines.parts.supernatural.client.ClanClient.demo(new net.ofatech.supernaturalbloodlines.core.group.clan.ClanView(true, viewer == net.ofatech.supernaturalbloodlines.core.group.GroupView.MEMBER ? 6 : 30,
                viewer == net.ofatech.supernaturalbloodlines.core.group.GroupView.MEMBER ? 8 : -1, holder, contest, true, 10, 6));
        net.ofatech.supernaturalbloodlines.parts.supernatural.client.RequestsClient.demo(state.equals("pending") && viewer == net.ofatech.supernaturalbloodlines.core.group.GroupView.LEADER
                ? List.of(new net.ofatech.supernaturalbloodlines.shared.supernatural.HubRequests.Request(net.ofatech.supernaturalbloodlines.shared.supernatural.HubRequests.Kind.CHARTER_CONTEST, id("Group|mate"), "Rowan", "", 540 * 20))
                : List.of());
        return viewer;
    }

    /**
     * {@code .demo.coven=none|anchor|joined|called|vote}: the circle card in that state for the demo coven (a tier II coven of five, the meter two thirds full);
     * {@code vote} is {@code anchor} with a shunning vote open (one yes, one no, of three) the viewer has not answered. Development only.
     */
    private static void coven(String me) {
        String state = System.getProperty("supernaturalbloodlines.devshots.demo.coven", "none");
        var circle = switch (state) {
            case "anchor", "vote" -> net.ofatech.supernaturalbloodlines.core.group.coven.CovenView.Circle.ANCHOR;
            case "joined" -> net.ofatech.supernaturalbloodlines.core.group.coven.CovenView.Circle.JOINED;
            case "called" -> net.ofatech.supernaturalbloodlines.core.group.coven.CovenView.Circle.CALLED;
            default -> net.ofatech.supernaturalbloodlines.core.group.coven.CovenView.Circle.NONE;
        };
        boolean inside = circle == net.ofatech.supernaturalbloodlines.core.group.coven.CovenView.Circle.ANCHOR || circle == net.ofatech.supernaturalbloodlines.core.group.coven.CovenView.Circle.JOINED;
        var vote = state.equals("vote") ? Optional.of(new net.ofatech.supernaturalbloodlines.core.group.coven.CovenView.Vote(net.ofatech.supernaturalbloodlines.core.group.coven.VoteKind.SHUN,
                 id("Coven vote"), "Cass", 1, 1, 3, net.ofatech.supernaturalbloodlines.core.group.coven.CovenView.Ballot.NONE, 17)) : Optional.<net.ofatech.supernaturalbloodlines.core.group.coven.CovenView.Vote>empty();
        net.ofatech.supernaturalbloodlines.parts.supernatural.client.CovenClient.demo(new net.ofatech.supernaturalbloodlines.core.group.coven.CovenView(2, 5, circle,
                circle == net.ofatech.supernaturalbloodlines.core.group.coven.CovenView.Circle.JOINED || circle == net.ofatech.supernaturalbloodlines.core.group.coven.CovenView.Circle.CALLED ? "Rowan" : me,
                inside ? List.of(me, "Rowan", "Mira") : List.of(), 2000, 3000, 240, net.ofatech.supernaturalbloodlines.core.group.circle.Consent.NOSEBLEED,
                 inside ? 840 : 0, 0, vote, state.equals("called") ? "aabbccdd" : ""));
        net.ofatech.supernaturalbloodlines.parts.supernatural.client.RequestsClient.demo(List.of());
        if (state.equals("called") || state.equals("vote")) {
            var kind = state.equals("called") ? net.ofatech.supernaturalbloodlines.shared.supernatural.HubRequests.Kind.CIRCLE_CALL : net.ofatech.supernaturalbloodlines.shared.supernatural.HubRequests.Kind.GROUP_VOTE;
            net.ofatech.supernaturalbloodlines.parts.supernatural.client.RequestsClient.demo(List.of(new net.ofatech.supernaturalbloodlines.shared.supernatural.HubRequests.Request(kind, state.equals("called") ? id("Rowan") : id("Cass"), state.equals("called") ? "Rowan" : "Cass", vote.map(net.ofatech.supernaturalbloodlines.core.group.coven.CovenView.Vote::token).orElse("aabbccdd"), state.equals("called") ? 1100 : 17 * 3600 * 20)));
        }
    }

    static HubView apply(HubView v) {
        String mode = DevShots.demo();
        install(v);
        group(v);
        if ("ghoul".equals(mode)) {
            return ghoul(v);
        }
        if ("hunter".equals(mode)) {
            return hunter(v);
        }
        HubView base = "empty".equals(mode) ? empty(v) : populated(v);
        if ("two".equals(mode)) {
            List<HubModel.LadderView> both = new ArrayList<>(base.ladders());
            HubModel.LadderView first = both.get(0);
            both.add(new HubModel.LadderView(SupernaturalRace.WITCH, first.rungs(), first.active(), first.tasks()));
            return new HubView(base.player(), base.bloodline(), base.state(), base.races(), both, base.skills(), base.snapshot(), base.context());
        }
        return withOrigin(base);
    }

    /** {@code .origin=original|none|unknown|inline|inline_unknown|free|free_unknown}: the line state of the Bloodline page. */
    private static HubView withOrigin(HubView v) {
        String mode = DevShots.origin();
        if (mode == null) {
            return v;
        }
        HubSnapshotPayload.Family f = v.snapshot().family();
        Optional<String> klaus = Optional.of("npc:klaus");
        Optional<String> none = Optional.empty();
        List<HubSocial.Kin> kids = f.line();
        HubSnapshotPayload.Family fam = switch (mode) {
            case "original" -> new HubSnapshotPayload.Family(none, false, f.sired(), List.of(), kids, new HubSocial.Origin(LineRules.State.ORIGINAL, none, none, HubSocial.FreedKind.NONE, List.of()));
            case "none" -> HubSnapshotPayload.Family.NONE;
            case "unknown" -> new HubSnapshotPayload.Family(none, false, f.sired(), List.of(), kids, new HubSocial.Origin(LineRules.State.SIRE_UNKNOWN, none, none, HubSocial.FreedKind.NONE, List.of()));
            case "inline" -> new HubSnapshotPayload.Family(Optional.of("Tyler"), false, f.sired(), List.of(""), kids, new HubSocial.Origin(LineRules.State.IN_LINE, klaus, none, HubSocial.FreedKind.NONE, List.of(true)));
            case "inline_unknown" -> new HubSnapshotPayload.Family(Optional.of("Tyler"), false, f.sired(), List.of(""), kids, new HubSocial.Origin(LineRules.State.IN_LINE, none, none, HubSocial.FreedKind.NONE, List.of(true)));
            case "free" -> new HubSnapshotPayload.Family(Optional.of("Tyler"), false, f.sired(), List.of(""), kids, new HubSocial.Origin(LineRules.State.FREE, none, klaus, HubSocial.FreedKind.BROKEN_LINE, List.of(true)));
            case "free_unknown" -> new HubSnapshotPayload.Family(Optional.of("Tyler"), false, f.sired(), List.of(""), kids, new HubSocial.Origin(LineRules.State.FREE, none, none, HubSocial.FreedKind.BROKEN_LINE, List.of(true)));
            default -> f;
        };
        HubSnapshotPayload s = v.snapshot();
        return new HubView(v.player(), v.bloodline(), v.state(), v.races(), v.ladders(), v.skills(), new HubSnapshotPayload(fam, s.pack(), s.fiveCount(), s.genes()), v.context());
    }

    /** A Ghoul with 14:20 left to finish turning: Path and Guide open, the rest locked. */
    private static HubView ghoul(HubView v) {
        List<SupernaturalRace> races = List.of(SupernaturalRace.GHOUL);
        HubPage.Context c = v.context();
        HubPage.Context ghoul = new HubPage.Context(SupernaturalRace.GHOUL, Optional.empty(), c.werewolves(), c.enchanted(), c.loadout(), false, false);
        return new HubView(v.player(), v.bloodline().toBuilder().ghoul(true).turningTicksLeft(17_200).build(), v.state(), races,
                HubModel.ladders(LadderTable.clientCopy(), v.state(), races, Map.of()), v.skills(), v.snapshot(), ghoul);
    }

    /** A vampire hunter at hunter level 4: our hunter ladder, and two of Vampirism's hunter tasks (one taken, one offered at a master). */
    private static HubView hunter(HubView v) {
        List<SupernaturalRace> races = List.of(SupernaturalRace.HUNTER);
        String side = net.ofatech.supernaturalbloodlines.shared.hub.RealTask.sideOf("vampirism:hunter");
        List<HubModel.TaskRow> real = HubModel.real(List.of(
                new net.ofatech.supernaturalbloodlines.shared.hub.RealTask(side, "vampirism:hunter_minion_equipment", net.minecraft.network.chat.Component.translatable("task.vampirism.hunter_minion_equipment"),
                        net.ofatech.supernaturalbloodlines.shared.hub.RealTask.ACCEPTED, 1, 3),
                new net.ofatech.supernaturalbloodlines.shared.hub.RealTask(side, "vampirism:hunter_lord1", net.minecraft.network.chat.Component.translatable("task.vampirism.hunter_lord1"),
                        net.ofatech.supernaturalbloodlines.shared.hub.RealTask.AVAILABLE, 0, 1)));
        return new HubView(v.player(), v.bloodline(), v.state(), races, HubModel.ladders(LadderTable.clientCopy(), v.state(), races, Map.of("vampirism:hunter", 4)),
                v.skills(), v.snapshot(), v.context(), real);
    }

    /** Nothing yet: no pack, no sire or children, no open task (the three empty states). */
    private static HubView empty(HubView v) {
        HubSnapshotPayload.Family none = HubSnapshotPayload.Family.NONE;
        HubSnapshotPayload snap = new HubSnapshotPayload(none, List.of(), 0, Map.of(Genes.WEREWOLF, Genes.Knowledge.TRUE, Genes.DOPPELGANGER, Genes.Knowledge.UNKNOWN, Genes.RIPPER, Genes.Knowledge.UNKNOWN));
        List<HubModel.LadderView> done = v.ladders().stream().map(l -> new HubModel.LadderView(l.race(), l.rungs(), Optional.empty(), List.of())).toList();
        return new HubView(v.player(), v.bloodline(), v.state().toBuilder().skills(Set.of()).build(), v.races(), done, v.skills(), snap, v.context());
    }

    /**
     * The server's TEN rows of the dev player; with {@code demo.tenUnread=true} also the two rows the bridge makes when a part of Tensura cannot be read (a target
     * that is missing, a requirement whose progress fails), since the real dev Tensura reads whole.
     */
    private static List<net.ofatech.supernaturalbloodlines.shared.species.TensuraEvolution> tensuraRows(HubView v) {
        var rows = new ArrayList<>(v.snapshot().tensuraProgress());
        if ("true".equals(System.getProperty("supernaturalbloodlines.devshots.demo.tenUnread"))) {
            rows.add(new net.ofatech.supernaturalbloodlines.shared.species.TensuraEvolution(net.ofatech.supernaturalbloodlines.shared.species.TensuraEvolution.key("unread.harvest"),
                    net.ofatech.supernaturalbloodlines.shared.species.TensuraEvolution.UNREAD, List.of()));
            rows.add(new net.ofatech.supernaturalbloodlines.shared.species.TensuraEvolution(net.minecraft.network.chat.Component.literal("Wyvern"), net.ofatech.supernaturalbloodlines.shared.species.TensuraEvolution.UNREAD, List.of(
                    new net.ofatech.supernaturalbloodlines.shared.species.TensuraEvolution.RequirementLine(net.minecraft.network.chat.Component.literal("Reach Existence Points of 120000.0"), 0.4f),
                    new net.ofatech.supernaturalbloodlines.shared.species.TensuraEvolution.RequirementLine(net.minecraft.network.chat.Component.literal("Defeat [Charybdis]"), net.ofatech.supernaturalbloodlines.shared.species.TensuraEvolution.UNREAD))));
        }
        return rows;
    }

    private static HubView populated(HubView v) {
        SupernaturalState s = v.state().toBuilder().skills(Set.of("S-HYB-1", "S-HYB-2", "S-VAM-1", "S-VAM-2", "S-WOL-1", "S-WOL-5", "S-WOL-7"))
                .sp(6).spEarned(11).build();
        // the player leads the demo pack (the first of the list), so the kick and ally actions can be photographed
        String me = v.player().getName().getString();
        List<HubSocial.Member> pack = second ? List.of(new HubSocial.Member("Derek", "alpha", true, Optional.of(id("Derek|lead"))), new HubSocial.Member(me, "coalpha", true, Optional.of(v.player().getUUID())),
                new HubSocial.Member("Liam", "beta", true, Optional.of(id("Liam"))), new HubSocial.Member("Malia", "beta", false, Optional.of(id("Malia"))))
                : List.of(new HubSocial.Member(me, "alpha", true, Optional.of(v.player().getUUID())), new HubSocial.Member("Derek", "coalpha", true, Optional.of(id("Derek"))),
                new HubSocial.Member("Liam", "beta", true, Optional.of(id("Liam"))),
                new HubSocial.Member("Malia", "beta", false, Optional.of(id("Malia"))), new HubSocial.Member("Isaac", "beta", true, Optional.of(id("Isaac"))), new HubSocial.Member("Deaton", "emissary", true, Optional.of(id("Deaton"))),
                new HubSocial.Member("Stiles", "packmate", true, Optional.of(id("Stiles"))), new HubSocial.Member("Lydia", "packmate", false, Optional.of(id("Lydia"))), new HubSocial.Member("Scott", "ally", true, Optional.of(id("Scott"))));
        HubSnapshotPayload.Family family = new HubSnapshotPayload.Family(Optional.of("Klaus"), false, List.of("Tyler", "Ana", "Bo", "Cy", "Di"),
                List.of("Mikael"), List.of(new HubSocial.Kin("Tyler", 0), new HubSocial.Kin("Ana", 0), new HubSocial.Kin("Bo", 0), new HubSocial.Kin("Cy", 0),
                        new HubSocial.Kin("Di", 0)), HubSocial.Origin.NONE);
        List<HubSocial.Person> people = new ArrayList<>(List.of(new HubSocial.Person("Klaus", id("Klaus"))));
        family.sired().forEach(n -> people.add(new HubSocial.Person(n, id(n))));
        HubSnapshotPayload snap = new HubSnapshotPayload(family, pack, 2, Map.of(Genes.WEREWOLF, Genes.Knowledge.TRUE, Genes.DOPPELGANGER, Genes.Knowledge.UNKNOWN, Genes.RIPPER, Genes.Knowledge.UNKNOWN),
                people, new net.ofatech.supernaturalbloodlines.shared.supernatural.WorldNowHook.Flags(true, true, "running".equals(System.getProperty("supernaturalbloodlines.devshots.demo.trial")) ? 2 : 1).withBossNear(new net.ofatech.supernaturalbloodlines.shared.supernatural.WorldNowHook.BossNear("fallen".equals(System.getProperty("supernaturalbloodlines.devshots.demo.boss")) ? 2 : 1, "mikael")), npcs(),
                "true".equals(System.getProperty("supernaturalbloodlines.devshots.demo.moongift")), true, tensuraRows(v)); // demo.moongift=true: the pack's moon gift line; the TEN rows are the server's, of the real dev player
        // one person, everywhere: Dev is the hybrid werewolf who leads the demo pack as an Alpha with a bitten-then-born line
        String demoRank = System.getProperty("supernaturalbloodlines.devshots.demo.rank", "alpha");
        var wolfRank = switch (demoRank) {
            case "beta" -> net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Rank.BETA;
            case "omega" -> net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Rank.OMEGA;
            case "true_alpha" -> net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Rank.TRUE_ALPHA;
            default -> net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Rank.ALPHA;
        };
        boolean innocent = "innocent".equals(demoRank);
        var wolf = v.bloodline().wolf().toBuilder().lineage(net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Lineage.BORN)
                .rank(wolfRank).killedInnocent(innocent).heldSpark(wolfRank.ordinal() >= net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Rank.ALPHA.ordinal()).sparks(wolfRank == net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Rank.TRUE_ALPHA ? 3 : 1).weak("true".equals(System.getProperty("supernaturalbloodlines.devshots.demo.weak")) ? new net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Weak(1, 30000, 6) : net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Weak.NONE).build(); // demo.rank=beta|omega|alpha|true_alpha|innocent
        var dev = v.bloodline().toBuilder().species(net.ofatech.supernaturalbloodlines.core.bloodline.Species.HYBRID).wolf(wolf).build();
        // demo.race=hybrid: the races drawn (a hybrid has the mixed vampire/werewolf "One of" steps); else a rank asked for is a werewolf's (the Beta of the Alpha Trial shots too)
        String demoRace = System.getProperty("supernaturalbloodlines.devshots.demo.race");
        List<SupernaturalRace> races = demoRace != null ? List.of(SupernaturalRace.valueOf(demoRace.toUpperCase(java.util.Locale.ROOT)))
                : System.getProperty("supernaturalbloodlines.devshots.demo.rank") != null ? List.of(SupernaturalRace.WEREWOLF) : v.races();
        return new HubView(v.player(), dev, s, races, HubModel.ladders(LadderTable.clientCopy(), s, races, HubView.levels(v.player())), v.skills(), snap,
                v.context().withOp(true).withPack(true));
    }

    /** The pack's wolves of the demo: two Brothers of the viewer (one hunting, one following), a Tensura subordinate, and a Brother of another member that the viewer may only look at. */
    private static List<HubSocial.Npc> npcs() {
        return List.of(
                new HubSocial.Npc(1, "Ashen", "werewolves:werewolf_beast", "brother", "guard", true, true, true, 12, 80, 4, "Dev", true, true, 50),
                new HubSocial.Npc(2, "Ember", "werewolves:werewolf_beast", "brother", "follow", false, false, true, 3, 45, 1, "Dev", true, true, 50),
                new HubSocial.Npc(3, "Rimuru's Wolf", "tensura:direwolf", "subordinate", "", false, false, true, 7, 100, 2, "Liam", true, false, 25),
                new HubSocial.Npc(4, "Pale", "werewolves:werewolf_beast", "brother", "rest", false, false, true, 20, 70, 3, "Derek", true, false, 50));
    }
}
