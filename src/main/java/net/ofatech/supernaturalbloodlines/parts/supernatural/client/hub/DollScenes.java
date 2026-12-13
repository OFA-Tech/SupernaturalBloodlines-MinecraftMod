package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.ofatech.supernaturalbloodlines.core.appearance.LookChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormView;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.appearance.PreviewOverride;
import net.ofatech.supernaturalbloodlines.shared.raceform.FormClientView;
import net.ofatech.supernaturalbloodlines.shared.raceform.FormStatePayload;
import net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved;

/**
 * Development only: the Mysticism dolls and the other races that wear their plating (dullahan, death knight, automata), for {@link DevScene}.
 * {@code scene:grimoire:arch_doll-close-armour+sword} draws the dev player as that race's true form (the flags are DevScene's),
 * {@code scene:grimoire:real_arch_doll} makes the dev player that race for the gallery shots that follow ({@code appearance_real_skin_true}).
 */
final class DollScenes {
    private record Race(String id, String family) {
    }

    private static final Map<String, Race> RACES = Map.ofEntries(
            Map.entry("greater_doll", new Race("mysticism:greater_doll", "doll")), Map.entry("arch_doll", new Race("mysticism:arch_doll", "doll")),
            Map.entry("daemon_doll", new Race("mysticism:daemon_doll", "doll")), Map.entry("devil_doll", new Race("mysticism:devil_doll", "doll")),
            Map.entry("chaos_doll", new Race("mysticism:chaos_doll", "doll")), Map.entry("chaos_metalloid", new Race("mysticism:chaos_metalloid", "doll")),
            Map.entry("dullahan", new Race("ascension:dullahan", "undead")), Map.entry("death_knight", new Race("ascension:death_knight", "undead")),
            Map.entry("grand_automaton", new Race("tensurahorizons:grand_automaton", "automaton")), Map.entry("divine_automaton", new Race("tensurahorizons:divine_automaton", "automaton")));

    private DollScenes() {
    }

    static boolean is(String name) {
        return RACES.containsKey(name);
    }

    static boolean isReal(String name) {
        return name.startsWith("real_") && RACES.containsKey(name.substring(5));
    }

    /** The dev world keeps the species of the last shot: a hybrid gets Vampirism's red mouth and fangs on the doll's face, so the dolls are shot as no species. */
    private static void noSpecies(MinecraftServer server) {
        var me = Minecraft.getInstance().player;
        if (me == null) {
            return;
        }
        var attachment = net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments.BLOODLINE;
        var none = me.getData(attachment).toBuilder().species(net.ofatech.supernaturalbloodlines.core.bloodline.Species.NONE).build();
        me.setData(attachment, none);
        if (server != null) {
            server.execute(() -> server.getPlayerList().getPlayers().forEach(sp -> sp.setData(attachment, none)));
        }
    }

    /** The race's true form in the world, drawn from its look pieces. */
    static void show(String name, java.util.List<String> flags) {
        var p = Minecraft.getInstance().player;
        if (p == null) {
            return;
        }
        noSpecies(Minecraft.getInstance().getSingleplayerServer());
        Race race = RACES.get(name);
        var looks = ShowLooks.reset(LookChoices.EMPTY, race.id(), Form.TRUE);
        for (String flag : flags) {
            // a piece name picks that one tile of its slot, as the gallery does
            var slot = net.ofatech.supernaturalbloodlines.core.appearance.SlotCatalog.slotOf(flag);
            if (slot.isPresent()) {
                looks = looks.with(Form.TRUE, slot.get(), ShowLooks.choice(flag));
            }
        }
        p.setData(AppearanceSaved.LOOKS, looks);
        p.setData(RaceFormSaved.VIEW, new FormView(race.family(), Form.TRUE, Optional.empty()));
        FormClientView.set(new FormStatePayload(true, race.family(), Form.TRUE, true, "none", "", 0, ""));
        PreviewOverride.clearVampireHover(p.getUUID());
        PreviewOverride.set(p.getUUID(), new PreviewOverride.Spec(Optional.of(race.family()), Optional.of(race.id()), Optional.of(Form.TRUE)));
    }

    /** The dev player really becomes this race on the server, then Resets both forms, as DevScene does for the show races. */
    static void real(String name, MinecraftServer server) {
        PreviewOverride.clearAll();
        noSpecies(server);
        net.ofatech.supernaturalbloodlines.parts.raceforms.client.RaceFormsClient.installRaceHook();
        if (server == null) {
            return;
        }
        String race = RACES.get(name.substring(5)).id();
        server.execute(() -> {
            var sp = server.getPlayerList().getPlayers().get(0);
            sp.setData(AppearanceSaved.LOOKS, LookChoices.EMPTY);
            io.github.manasmods.manascore.race.api.RaceAPI.getRaceFrom(sp).setRace(ResourceLocation.parse(race), false);
            net.ofatech.supernaturalbloodlines.parts.raceforms.RaceChangeReset.settle(sp);
            net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService.reset(sp, Form.TRUE);
            net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceService.reset(sp, Form.HUMAN);
            net.ofatech.supernaturalbloodlines.parts.raceforms.RaceTreeSync.sync(sp);
            net.ofatech.supernaturalbloodlines.parts.raceforms.FormService.refresh(sp);
        });
    }
}
