package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.core.mimicry.BodyChoice;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicKey;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicVariants;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicView;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicSaved;
import net.ofatech.supernaturalbloodlines.core.raceform.PossessedBody;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormView;
import net.ofatech.supernaturalbloodlines.core.raceform.ShouldDraw;
import net.ofatech.supernaturalbloodlines.parts.raceforms.aside.DisguiseAside;
import net.ofatech.supernaturalbloodlines.parts.raceforms.aside.WerewolfAside;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets;
import net.ofatech.supernaturalbloodlines.shared.appearance.PreviewOverride;
import net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved;

/**
 * Decides, ten ticks at a time, which tracked player is shown as which creature: from the synced view (the family and the form) and the look of that
 * family. Players who are gone from the level lose their copy. A player in human form, or with no creature in their look, has no body here: they are drawn
 * as themselves (the pieces layer adds what a family wears).
 */
public final class FormLookSync {
    static final int PERIOD = 10;

    private FormLookSync() {
    }

    public static void register() {
        PreviewOverride.installRefresh(() -> {
            ClientLevel level = Minecraft.getInstance().level;
            if (level != null) {
                sync(level);
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            ClientLevel level = Minecraft.getInstance().level;
            if (level == null) {
                return;
            }
            if (level.getGameTime() % PERIOD == 0) {
                sync(level);
            }
        });
    }

    static void sync(ClientLevel level) {
        Set<UUID> present = new HashSet<>();
        for (Player p : level.players()) {
            present.add(p.getUUID());
            refresh(p);
        }
        for (Player dummy : PreviewOverride.dummies()) {
            present.add(dummy.getUUID());
            refresh(dummy);
        }
        BodyRender.retainOnly(present);
        FormLooks.retainOnly(present);
    }

    static void refresh(Player p) {
        apply(p);
        FormLooks.update(p);
    }

    private static void apply(Player p) {
        MimicView held = p.getData(MimicSaved.VIEW);
        PossessedBody possessed = p.getData(RaceFormSaved.POSSESSED);
        switch (BodyChoice.decide(held, possessed.active(), hidden(p), WerewolfAside.transformed(p) || DisguiseAside.active(p))) {
            case MIMIC -> {
                MimicKey form = held.form().orElseThrow();
                BodyRender.setBody(p.getUUID(), form.type(), MimicVariants.tag(form.variant()));
                return;
            }
            case POSSESSED -> {
                // the mob's own saved data merged over a fresh copy's (LookVariant), so its variant, size, colour and equipment show
                BodyRender.setBody(p.getUUID(), possessed.type().orElseThrow(), possessed.data());
                return;
            }
            case NONE -> {
                BodyRender.clear(p.getUUID());
                return;
            }
            case RACE -> { }
        }
        FormView view = PreviewOverride.view(p.getUUID(), p.getData(RaceFormSaved.VIEW));
        LookAssets.RaceLook look = null;
        // a family another mod draws has no entry in the looks (LooksJsonTest), so "renders itself" is never true for a family that gets this far
        if (!view.equals(FormView.NONE) && view.form() == Form.TRUE && !hidden(p)
                && ShouldDraw.decide(false, WerewolfAside.transformed(p), DisguiseAside.active(p), view.form() == Form.TRUE, view.form() == Form.HUMAN)) {
            look = LookAssets.of(view.family()).map(spec -> spec.of(raceOf(p))).orElse(null);
        }
        Optional<ResourceLocation> creature = look == null ? Optional.empty() : look.pick(BuiltInRegistries.ENTITY_TYPE::containsKey);
        if (creature.isPresent()) {
            BodyRender.setBody(p.getUUID(), creature.get(), look.variant());
        } else {
            BodyRender.clear(p.getUUID());
        }
    }

    /** An invisible player (a potion) is not drawn, a body or not; Tensura's spiritual form is invisible too, and is exactly what the creature stands in for. */
    private static boolean hidden(Player p) {
        return p.isInvisible() && !io.github.manasmods.tensura.storage.TensuraStorages.getExistenceFrom(p).isSpiritualForm();
    }

    /** The race id of a tracked player, when the client knows it (it is only used to pick a creature for one race of a family). */
    public static String raceOf(Player p) {
        Optional<String> shown = PreviewOverride.race(p.getUUID());
        if (shown.isPresent()) {
            return shown.get();
        }
        try {
            return io.github.manasmods.manascore.race.api.RaceAPI.getRaceFrom(p).getRace().map(r -> r.getRaceId().toString()).orElse("");
        } catch (RuntimeException | LinkageError e) {
            return "";
        }
    }
}
