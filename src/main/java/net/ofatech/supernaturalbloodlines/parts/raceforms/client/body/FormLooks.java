package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.ofatech.supernaturalbloodlines.core.appearance.FormChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.LookChoices;
import net.ofatech.supernaturalbloodlines.core.appearance.PieceHide;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotCatalog;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotLooks;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotOffer;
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
     * @param choices what the player chose for the slots that are drawn (fit, colour, hidden armour); empty when none applies
     */
    public record Entry(RaceLook look, List<PieceRef> pieces, Optional<String> model, float grey, FormChoices choices) {
        /** Whether a slot that is drawn asks for this armour piece to stay off the player (read for every armour piece every frame: a handful of entries at most). */
        public boolean hidesArmour(EquipmentSlot armour) {
            for (Map.Entry<Slot, SlotChoice> e : choices.slots().entrySet()) {
                if (e.getValue().hideArmour() && e.getKey().armour().filter(armour::equals).isPresent()) {
                    return true;
                }
            }
            return false;
        }
    }

    private record Cached(boolean wolfHuman, Optional<Entry> entry) {
    }

    private static final Map<UUID, Cached> ENTRIES = new ConcurrentHashMap<>();

    private FormLooks() {
    }

    public static Optional<Entry> of(UUID player) {
        Drawing d = drawing;
        if (d != null && d.player().equals(player)) {
            return d.entry();
        }
        Cached cached = ENTRIES.get(player);
        return cached == null ? Optional.empty() : cached.entry();
    }

    /** Match the live form used by Werewolves' layer, even between periodic updates. */
    public static Optional<Entry> forRender(Player player) {
        UUID id = player.getUUID();
        Drawing d = drawing;
        if (d != null && d.player().equals(id)) {
            return d.entry();
        }
        Cached cached = ENTRIES.get(id);
        if (WolfHumanDraw.active(player) != (cached != null && cached.wolfHuman())) {
            FormLookSync.refresh(player);
        }
        return of(id);
    }

    /** Read the same synced view as collision and eyes, even between look-cache updates. */
    public static float bodyScale(Player player) {
        FormView view = PreviewOverride.view(player.getUUID(), player.getData(RaceFormSaved.VIEW));
        return view.form() == Form.TRUE ? view.bodyScale() : 1f;
    }

    static Optional<SlotChoice> eyeThumbnail(UUID player) {
        Drawing d = drawing;
        return d != null && d.player().equals(player) && d.slot() == Slot.EYES ? Optional.of(d.choice()) : Optional.empty();
    }

    public static void clear(UUID player) {
        ENTRIES.remove(player);
    }

    public static void clearAll() {
        ENTRIES.clear();
        THUMBS.clear();
    }

    static void retainOnly(java.util.Set<UUID> present) {
        ENTRIES.keySet().removeIf(id -> !present.contains(id));
    }

    /** Called after {@link FormLookSync} has settled the creature copy of this player. */
    static void update(Player p) {
        UUID id = p.getUUID();
        boolean wolfHuman = WolfHumanDraw.active(p);
        var entry = compute(p, (form, saved) -> PreviewOverride.choices(id, form, saved), wolfHuman);
        if (wolfHuman || entry.isPresent()) {
            ENTRIES.put(id, new Cached(wolfHuman, entry));
        } else {
            ENTRIES.remove(id);
        }
    }

    /** What is drawn of this player now, with {@code choicesOf} giving the choices of each form; nothing is stored. */
    private static Optional<Entry> compute(Player p, BiFunction<Form, LookChoices, FormChoices> wolfChoicesOf, boolean wolfHuman) {
        boolean hidden = p.isInvisible() && !io.github.manasmods.tensura.storage.TensuraStorages.getExistenceFrom(p).isSpiritualForm();
        Optional<Entry> race = raceLook(p, wolfChoicesOf, hidden);
        if (!wolfHuman || hidden) {
            return race;
        }
        FormChoices choices = wolfChoicesOf.apply(Form.HUMAN, p.getData(AppearanceSaved.LOOKS));
        return withWolfPieces(race, WolfHumanDraw.pieces(p, choices), choices);
    }

    static Optional<Entry> withWolfPieces(Optional<Entry> race, List<PieceRef> wolf, FormChoices choices) {
        if (wolf.isEmpty() || race.filter(e -> e.model().isPresent()).isPresent()) {
            return race;
        }
        FormChoices wolfChoices = drawn(choices, wolf, Set.copyOf(net.ofatech.supernaturalbloodlines.core.raceform.WolfHumanPieces.TABS));
        if (race.isEmpty()) {
            return Optional.of(new Entry(null, wolf, Optional.empty(), 0f, wolfChoices));
        }
        Entry base = race.orElseThrow();
        List<PieceRef> combined = new java.util.ArrayList<>(base.pieces());
        combined.addAll(wolf);
        Map<Slot, SlotChoice> combinedChoices = new EnumMap<>(Slot.class);
        combinedChoices.putAll(base.choices().slots());
        combinedChoices.putAll(wolfChoices.slots());
        return Optional.of(new Entry(base.look(), List.copyOf(combined), base.model(), base.grey(), new FormChoices(combinedChoices)));
    }

    private static Optional<Entry> raceLook(Player p, BiFunction<Form, LookChoices, FormChoices> choicesOf, boolean hidden) {
        UUID id = p.getUUID();
        boolean aside = WerewolfAside.transformed(p) || DisguiseAside.active(p);
        if (BodyChoice.decide(p.getData(MimicSaved.VIEW), p.getData(RaceFormSaved.POSSESSED).active(), hidden, aside) != BodyChoice.Choice.RACE) {
            return Optional.empty();
        }
        String race = FormLookSync.raceOf(p);
        FormView view = PreviewOverride.view(id, p.getData(RaceFormSaved.VIEW));
        Set<String> hide = p.getData(AppearanceSaved.HIDDEN).names();
        LookChoices saved = p.getData(AppearanceSaved.LOOKS);
        Optional<LookAssets.LookSpec> spec = view.equals(FormView.NONE) ? Optional.empty() : LookAssets.of(view.family());
        if (view.equals(FormView.NONE) || spec.isEmpty() && view.form() == Form.HUMAN) {
            List<PieceRef> all = LookAssets.worn(race);
            FormChoices choices = choicesOf.apply(Form.HUMAN, saved);
            if (!choices.of(Slot.BODY).equals(saved.of(Form.HUMAN).of(Slot.BODY)) && ShowLooks.hasOneFormBody(race)) {
                saved = ShowLooks.pickBody(saved, race, choices.of(Slot.BODY));
                choices = saved.of(Form.HUMAN);
            }
            // a race with no forms whose one form has a body of ours chosen (the Dragonewt's draconic body): drawn from the race and the synced look only
            // the same decision as the server's (SkinShown), the model's presence aside (every one-form body ships one: SkinShownTest)
            Optional<String> oneForm = net.ofatech.supernaturalbloodlines.core.appearance.SkinShown.oneFormBody(race, choices).filter(ModelBodies::has);
            if (oneForm.isPresent()) {
                RaceLook body = new RaceLook(List.of(), oneForm, new net.minecraft.nbt.CompoundTag(), 0xffffff, 1f, 0f, List.of(), false, Set.of(),
                        Optional.of(new LookAssets.HeldSpot(net.ofatech.supernaturalbloodlines.core.raceform.HeldSpots.Anchor.BODY, 0f, 0f, 0f, 0f, 0f, 1f, 0f, true)));
                return Optional.of(new Entry(body, List.of(), oneForm, 0f, choicesOf.apply(Form.TRUE, saved)));
            }
            Set<Slot> offered = SlotOffer.drawn();
            List<PieceRef> worn = resolve(PieceHide.visible(all, PieceRef::name, hide, Form.HUMAN), coloured(all, race), choices, offered);
            return worn.isEmpty() ? Optional.empty() : Optional.of(new Entry(null, worn, Optional.empty(), 0f, drawn(choices, worn, offered)));
        }
        if (spec.isEmpty()) {
            return Optional.empty();
        }
        RaceLook look = spec.get().of(race);
        if (view.form() == Form.HUMAN) {
            List<PieceRef> catches = PieceHide.humanFormPieces(look.pieces(), PieceRef::name, p.getData(AppearanceSaved.SHOWN).names(), hide, look.humanBodied());
            FormChoices choices = choicesOf.apply(Form.HUMAN, saved);
            Set<Slot> offered = SlotOffer.drawn();
            catches = resolve(catches, look.choiceTints(), choices, offered);
            return catches.isEmpty() ? Optional.empty() : Optional.of(new Entry(look, catches, Optional.empty(), 0f, drawn(choices, catches, offered)));
        }
        FormChoices choices = choicesOf.apply(Form.TRUE, saved);
        if (ModelBodies.has("storm_drake") && ShowLooks.drawsDrake(view.family(), choices)) {
            RaceLook drake = new RaceLook(List.of(), Optional.of("storm_drake"), look.variant(), 0xffffff, 1f, 0f, List.of(), List.of(), false, Set.of(), look.held());
            return Optional.of(new Entry(drake, List.of(), drake.model(), 0f, choices));
        }
        // a body of ours the player picked in the Body slot stands in for the race's own creature or body
        Optional<String> chosenBody = chosenBody(view.family(), choices);
        Optional<String> model = chosenBody.or(() -> look.model().filter(ModelBodies::has));
        // the copy check only catches a creature copy that is not made yet or failed to draw: the pieces stand in for it then
        boolean bodied = drawnAsBody(look, view.family(), choices) && (model.isPresent() || BodyRender.has(id));
        if (bodied) {
            // a body of ours picked in the gallery keeps its own default tint (the 4E spirit bodies' white, a wolf line's hue), not the race's
            RaceLook drawn = chosenBody.isPresent() ? look.onChosenBody() : look;
            return Optional.of(new Entry(drawn, List.of(), model, 0f, FormChoices.EMPTY));
        }
        Set<Slot> offered = SlotOffer.drawn();
        List<PieceRef> pieces = resolve(look.pieces(), look.choiceTints(), choices, offered);
        return Optional.of(new Entry(look, pieces, model, look.grey(), drawn(choices, pieces, offered)));
    }

    private static Optional<String> chosenBody(String family, FormChoices trueForm) {
        return ShowLooks.drawnBody(family, SlotOffer.chosenIn(trueForm, Slot.BODY).stream().filter(ModelBodies::has).toList());
    }

    /**
     * Whether this true form is drawn as a body rather than as pieces on the player: a body of ours picked in its Body slot (the 4E spirit bodies), the look's own body,
     * or a creature copy (the creature's mod is installed). The draw and the gallery's slot lock both use this, so a slot is locked exactly when its pieces cannot show.
     */
    public static boolean drawnAsBody(RaceLook look, String family, FormChoices trueForm) {
        return chosenBody(family, trueForm).isPresent() || look.model().filter(ModelBodies::has).isPresent()
                || look.pick(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE::containsKey).isPresent();
    }

    private record Thumb(UUID player, Form form, Slot slot, SlotChoice choice) {
    }

    private record Drawing(UUID player, Slot slot, SlotChoice choice, Optional<Entry> entry) {
    }

    private static final Map<Thumb, Optional<Entry>> THUMBS = new ConcurrentHashMap<>();
    private static long thumbsAt = -1;
    private static volatile Drawing drawing;

    /**
     * Runs {@code draw} (one GUI render of this player) with the player drawn as if {@code choice} were set for {@code slot} of {@code form}, whatever they saved; nothing is
     * stored or sent, and the real look is back before this returns. What a choice turns the player into is worked out once and kept for ten ticks (a gallery asks for a
     * dozen of them every frame).
     */
    public static void drawWith(Player p, Form form, Slot slot, SlotChoice choice, Runnable draw) {
        long bucket = p.level().getGameTime() / FormLookSync.PERIOD;
        if (bucket != thumbsAt) {
            THUMBS.clear();
            thumbsAt = bucket;
        }
        Optional<Entry> entry = THUMBS.computeIfAbsent(new Thumb(p.getUUID(), form, slot, choice),
                k -> compute(p, (f, saved) -> f == form ? saved.of(f).with(slot, choice.cleaned(slot)) : saved.of(f),
                        // a Werewolves tab tile shows the wolf's human form it is worn in, whatever form the player is in now; a race tile the race's look
                        slot.wolf()));
        Drawing previous = drawing;
        drawing = new Drawing(p.getUUID(), slot, choice, entry);
        try {
            if (slot == Slot.HAIR) {
                HairPaint.preview(p.getUUID(), HairPaint.colourOf(choice), draw);
            } else {
                draw.run();
            }
        } finally {
            drawing = previous;
        }
    }

    /** The race's worn pieces, then one for each colour the show data gives a shared grey piece ({@link ShowLooks#tints}): where a chosen piece takes its colour from. */
    private static List<PieceRef> coloured(List<PieceRef> worn, String race) {
        List<PieceRef> out = new java.util.ArrayList<>(worn);
        ShowLooks.tints(race).forEach((name, rgb) -> {
            if (worn.stream().noneMatch(p -> p.name().equals(name))) {
                out.add(new PieceRef(name, rgb));
            }
        });
        return out;
    }

    private static List<PieceRef> resolve(List<PieceRef> today, List<PieceRef> raceAll, FormChoices choices, Set<Slot> offered) {
        return choices.slots().isEmpty() ? today : SlotLooks.resolve(today, raceAll, PieceRef::name, PieceRef::tint, PieceRef::new, choices, offered);
    }

    /** The choices that matter to the draw: those of offered slots that have a piece drawn, cleaned. */
    private static FormChoices drawn(FormChoices choices, List<PieceRef> pieces, Set<Slot> offered) {
        if (choices.slots().isEmpty()) {
            return FormChoices.EMPTY;
        }
        Set<Slot> shown = EnumSet.noneOf(Slot.class);
        pieces.forEach(r -> SlotCatalog.slotOf(r.name()).ifPresent(shown::add));
        Map<Slot, SlotChoice> kept = new EnumMap<>(Slot.class);
        choices.slots().forEach((slot, choice) -> {
            if (shown.contains(slot) && offered.contains(slot)) {
                kept.put(slot, choice.cleaned(slot));
            }
        });
        return new FormChoices(kept);
    }
}
