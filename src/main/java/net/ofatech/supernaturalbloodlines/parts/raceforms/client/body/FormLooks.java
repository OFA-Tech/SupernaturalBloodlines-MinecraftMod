package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.player.Player;
import net.ofatech.supernaturalbloodlines.core.appearance.PieceHide;
import net.ofatech.supernaturalbloodlines.core.mimicry.BodyChoice;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.core.raceform.FormView;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;
import net.ofatech.supernaturalbloodlines.parts.raceforms.aside.DisguiseAside;
import net.ofatech.supernaturalbloodlines.parts.raceforms.aside.WerewolfAside;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.PieceRef;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets.RaceLook;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.pieces.ModelBodies;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.appearance.PreviewOverride;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicSaved;
import net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved;

/**
 * What is drawn of each tracked player besides a creature copy, worked out with the creature copies every ten ticks: the pieces to wear, and the body of ours
 * to draw in the player's place. The look of the race is the family's with the race's own entry on top; a race of a family that already looks human wears its
 * marks always; in human form only the catch pieces stay. A body or creature that is not there leaves the pieces to stand in.
 */
public final class FormLooks {
    /**
     * @param look the race's look (its tint, scale and held spot are used by the draw); null for a race that only wears marks
     * @param grey how far the player's own skin is drawn toward grey, in true form only (the look's tint then darkens it); 0 for everything else
     */
    public record Entry(RaceLook look, List<PieceRef> pieces, Optional<String> model, float grey) {
    }

    private static final Map<UUID, Entry> ENTRIES = new ConcurrentHashMap<>();

    private FormLooks() {
    }

    public static Optional<Entry> of(UUID player) {
        return Optional.ofNullable(ENTRIES.get(player));
    }

    public static void clear(UUID player) {
        ENTRIES.remove(player);
    }

    public static void clearAll() {
        ENTRIES.clear();
    }

    static void retainOnly(java.util.Set<UUID> present) {
        ENTRIES.keySet().removeIf(id -> !present.contains(id));
    }

    /** Called after {@link FormLookSync} has settled the creature copy of this player. */
    static void update(Player p) {
        UUID id = p.getUUID();
        boolean hidden = p.isInvisible() && !io.github.manasmods.tensura.storage.TensuraStorages.getExistenceFrom(p).isSpiritualForm();
        boolean aside = WerewolfAside.transformed(p) || DisguiseAside.active(p);
        if (BodyChoice.decide(p.getData(MimicSaved.VIEW), hidden, aside) != BodyChoice.Choice.RACE) {
            ENTRIES.remove(id);
            return;
        }
        String race = FormLookSync.raceOf(p);
        FormView view = PreviewOverride.view(id, p.getData(RaceFormSaved.VIEW));
        Set<String> hide = p.getData(AppearanceSaved.HIDDEN).names();
        if (view.equals(FormView.NONE)) {
            List<PieceRef> worn = PieceHide.visible(LookAssets.worn(race), PieceRef::name, hide, Form.HUMAN);
            if (worn.isEmpty()) {
                ENTRIES.remove(id);
            } else {
                ENTRIES.put(id, new Entry(null, worn, Optional.empty(), 0f));
            }
            return;
        }
        Optional<LookAssets.LookSpec> spec = LookAssets.of(view.family());
        if (spec.isEmpty()) {
            ENTRIES.remove(id);
            return;
        }
        RaceLook look = spec.get().of(race);
        if (view.form() == Form.HUMAN) {
            List<PieceRef> catches = PieceHide.visible(look.pieces().stream().filter(r -> PieceNames.CATCH.contains(r.name())).toList(), PieceRef::name, hide, Form.HUMAN);
            if (catches.isEmpty()) {
                ENTRIES.remove(id);
            } else {
                ENTRIES.put(id, new Entry(look, catches, Optional.empty(), 0f));
            }
            return;
        }
        Optional<String> model = look.model().filter(ModelBodies::has);
        boolean bodied = model.isPresent() || BodyRender.has(id);
        ENTRIES.put(id, new Entry(look, bodied ? List.of() : look.pieces(), model, bodied ? 0f : look.grey()));
    }
}
