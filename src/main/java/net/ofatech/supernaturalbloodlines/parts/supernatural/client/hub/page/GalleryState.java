package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;
import net.ofatech.supernaturalbloodlines.core.appearance.FaceFit;
import net.ofatech.supernaturalbloodlines.core.appearance.LookPreset;
import net.ofatech.supernaturalbloodlines.core.appearance.PresetBook;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotCatalog;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotLooks;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotOffer;
import net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks;
import net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceNet;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.appearance.PreviewOverride;
import net.ofatech.supernaturalbloodlines.shared.appearance.StudioHooks;
import net.ofatech.supernaturalbloodlines.shared.appearance.VampireLook;
import net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicClientView;
import net.ofatech.supernaturalbloodlines.shared.raceform.FormClientView;
import net.ofatech.supernaturalbloodlines.shared.raceform.FormStatePayload;
import org.jetbrains.annotations.Nullable;

/**
 * What the Appearance gallery remembers and asks of the server, the same in every theme: the form, group, slot and saved look that are chosen, the turn of
 * the preview, the tile under the pointer, the Mimicry search. The three views ({@link BookGalleryPage}, {@link StageGalleryPage},
 * {@code TensuraGalleryPage}) only lay it out; {@link GalleryParts} draws the pieces they share. Every change is a request to the server ({@link AppearanceNet});
 * the answers come back as the synced attachments, and hovering a variant only previews it on the client ({@link PreviewOverride}).
 */
public final class GalleryState {
    static final String KEY = "supernaturalbloodlines.studio.gallery.";
    static final String STUDIO = "supernaturalbloodlines.studio.";
    static final String HUB = PageKit.HUB + "appearance.";
    private static final GalleryState SHARED = new GalleryState();

    /** What the preview is told, shared by the one state the themes use: the form it is drawn in and the tile under the pointer. */
    private static Form specForm;
    private static String hoverKey = "";
    @Nullable
    private static StudioTabs.Tab pending;

    /** What the right side shows: the slots of a group, the Face fit, or the Mimicry shapes. */
    public enum Section { GALLERY, FACE, MIMICRY }

    /** Everything the views need from the player this frame. */
    /** {@code vampire}: a vampire kind (Vampirism's eye styles, glow and fangs in Eyes and Mouth); {@code werewolf}: a werewolf with a human form (its rank glow in Eyes). */
    public record Ctx(LocalPlayer p, FormStatePayload state, List<StudioTabs.Tab> tabs, List<GalleryModel.FormRow> forms, List<GalleryModel.GroupTab> groups,
            StudioHooks.RacePieces race, List<Slot> slots, List<Slot> open, boolean greyed, boolean vampire, boolean werewolf, boolean rankEyes) {
        /** The Vampirism tiles of a slot for this player: none for anyone not a vampire kind, no eye styles for a rank-eyed one. */
        java.util.Optional<GalleryModel.VampireTab> vampireTab(Slot s) {
            return vampire ? GalleryModel.vampireTiles(s, rankEyes) : java.util.Optional.empty();
        }
    }

    Form form = Form.HUMAN;
    private boolean draconic;
    Section section = Section.GALLERY;
    GalleryModel.Group group = GalleryModel.Group.RACE;
    @Nullable
    Slot slot;
    String wolf = "";
    int look;
    boolean armour = true;
    float yaw = 20f;
    @Nullable
    Rect previewBox;
    String hoverNow = "";
    SlotChoice hoverChoice = SlotChoice.DEFAULT;
    @Nullable
    SlotLooks.Tile hoverTile;
    int wolfCount;
    /** The Vampirism tile under the pointer this frame, and the one the preview was last told about. */
    @Nullable
    LookPreset.Vampire hoverVamp;
    @Nullable
    private static LookPreset.Vampire shownVamp;
    GalleryModel.WolfTab wtab = GalleryModel.WolfTab.SKIN;
    /** The Werewolves tile under the pointer this frame, and the one the big picture shows (it follows a frame later). */
    @Nullable
    LookPreset.Wolf hoverWolf;
    @Nullable
    static LookPreset.Wolf shownWolf;
    /** The hue the fur picker last made: a colour with no saturation or no brightness has none of its own. */
    float furHue;
    String search = "";
    /** A search box has the keyboard: the Mimicry one in that section, else the tile filter's of the open slot. */
    boolean searching;
    /** Each slot's tile filter (text and chips): kept while the hub is open, gone when it closes. */
    final Map<Slot, net.ofatech.supernaturalbloodlines.core.appearance.TileFilter.State> filters = new java.util.EnumMap<>(Slot.class);

    net.ofatech.supernaturalbloodlines.core.appearance.TileFilter.State filter() {
        return slot == null ? net.ofatech.supernaturalbloodlines.core.appearance.TileFilter.State.EMPTY
                : filters.getOrDefault(slot, net.ofatech.supernaturalbloodlines.core.appearance.TileFilter.State.EMPTY);
    }

    void setFilter(net.ofatech.supernaturalbloodlines.core.appearance.TileFilter.State s) {
        if (slot != null) {
            filters.put(slot, s);
        }
    }

    /** The text of the search box that has the keyboard. */
    String typed() {
        return section == Section.MIMICRY ? search : filter().query();
    }

    void type(String text) {
        if (section == Section.MIMICRY) {
            search = text;
        } else {
            setFilter(filter().withQuery(text));
        }
    }

    /** The hub closed: the preview goes back and every slot's filter is forgotten. */
    public static void hubClosed() {
        release();
        SHARED.filters.clear();
    }
    final Map<String, Integer> variantIndex = new LinkedHashMap<>();
    final Map<String, LivingEntity> tileEntities = new LinkedHashMap<>();

    private GalleryState() {
    }

    public static GalleryState get() {
        return SHARED;
    }

    /** The redirect from Vampirism's or Werewolves' own screen asks for a tab; the next frame opens on it. */
    public static void request(StudioTabs.Tab tab) {
        pending = tab;
    }

    /** Development only (the dev screenshots): the tab the gallery opens on. */
    public void devSelect(StudioTabs.Tab tab) {
        apply(tab);
    }

    /** Takes the preview back to the player's real look: the route was left or the hub closed. */
    public static void release() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null && (specForm != null || !hoverKey.isEmpty() || shownVamp != null)) {
            PreviewOverride.clear(p.getUUID());
        }
        specForm = null;
        hoverKey = "";
        shownVamp = null;
        shownWolf = null;
        SHARED.tileEntities.clear();
        SHARED.searching = false;
    }

    static void send(CustomPacketPayload payload) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection != null && connection.hasChannel(payload.type())) {
            PacketDistributor.sendToServer(payload);
        }
    }

    /** Development only (the dev screenshots): lets the shots show the Vampirism and Werewolves groups for a player who is neither. */
    public static boolean devVampire;
    public static boolean devWolf;
    /** Development only: the fur colour the dev player has in each wolf form (there is no server to keep it). */
    public static final Map<String, Integer> devFur = new LinkedHashMap<>();
    /** The fur colour the player has in this wolf form (-1: none, Werewolves' own skin is drawn). */
    static int furNow(net.minecraft.world.entity.player.Player p, String form) {
        return devWolf && devFur.containsKey(form) ? devFur.get(form) : p.getData(AppearanceSaved.FUR).of(form);
    }

    /** Development only: what the dev player wears as a vampire (the shots need an eye choice that is not the first tile). */
    public static LookPreset.Vampire devVampireLook;
    /** Development only: what the dev player wears in each wolf form (the shots need a form that is not the first tile). */
    public static final Map<String, LookPreset.Wolf> devWolfLooks = new LinkedHashMap<>();

    /** What the player wears in a wolf form: Werewolves' own record, nothing set yet reads as the first of each. */
    static LookPreset.Wolf wolfNow(LocalPlayer p, String form) {
        return devWolf && devWolfLooks.containsKey(form) ? devWolfLooks.get(form) : WolfLook.read(p, form).orElse(new LookPreset.Wolf(0, 0, false));
    }

    /** How many skins this form has: Werewolves' own number, or what it has in the version this was written for. */
    static int wolfSkins(String form) {
        int n = WolfLook.skinTypes(form);
        return n > 0 ? n : GalleryModel.defaultWolfSkins(form);
    }

    /** Development only: the Werewolves tab (skin, eyes or glow) the gallery opens on. */
    public void devWolfTab(GalleryModel.WolfTab tab) {
        wtab = tab;
    }

    /** Development only: the race slot holding the Vampirism tiles the gallery opens on (Mouth for the fangs, Eyes for the eye styles and the glow). */
    public void devVampireTab(GalleryModel.VampireTab tab) {
        slot = tab == GalleryModel.VampireTab.FANGS ? Slot.MOUTH : Slot.EYES;
    }

    /** Development only: a slot's tile filter (the shots of the search and the chips). */
    public void devFilter(Slot s, net.ofatech.supernaturalbloodlines.core.appearance.TileFilter.State filter) {
        filters.put(s, filter);
    }

    /** Development only: the slot the gallery opens on. */
    public void devSlot(Slot s) {
        slot = s;
    }

    public void devPreview(PreviewOverride.Spec spec) {
        specForm = spec.form().orElseThrow();
        PreviewOverride.set(Minecraft.getInstance().player.getUUID(), spec);
    }

    /** Development only: the saved look the gallery starts on. */
    public void devLook(int index) {
        look = index;
    }

    private static boolean vampirismThere() {
        return devVampire || ModList.get().isLoaded("vampirism");
    }

    private static boolean werewolvesThere() {
        return devWolf || ModList.get().isLoaded("werewolves");
    }

    /** The tabs this player has, in the order of {@link StudioTabs}. */
    static List<StudioTabs.Tab> tabsFor(LocalPlayer p) {
        StudioTabs.Gates gates = new StudioTabs.Gates(true, true, vampirismThere(), werewolvesThere());
        Set<String> wolves = devWolf ? Set.of("HUMAN", "BEAST", "SURVIVALIST") : WolfLook.owned(p);
        var form = FormClientView.get();
        if (!devWolf && StudioTabs.wolfHumanLocked(form.hasForms(), form.humanAvailable(), form.route(), form.slow())) {
            // a race that is not human-like needs our Human Form for Werewolves' human form (the server refuses it too)
            wolves = new java.util.LinkedHashSet<>(wolves);
            wolves.remove("HUMAN");
        }
        StudioTabs.Owned owned = new StudioTabs.Owned(FormClientView.get().hasForms(), wolves, MimicClientView.get().available(), devVampire || VampireLook.wearsFace(p));
        // a vampire or werewolf kind always has something in Your race (Vampirism's eyes and fangs, the rank glow), so a formless race still gets its Human tab
        boolean kindPieces = owned.vampire() || wolves.contains("HUMAN");
        return StudioTabs.withHumanIfFormless(StudioTabs.of(owned, gates), owned.raceForms(), kindPieces || !StudioHooks.racePieces().tree().isEmpty());
    }

    private void apply(StudioTabs.Tab tab) {
        searching = false;
        switch (tab.kind()) {
            case HUMAN, TRUE -> {
                form = tab.kind() == StudioTabs.Kind.HUMAN ? Form.HUMAN : Form.TRUE;
                section = Section.GALLERY;
                group = GalleryModel.Group.RACE;
                slot = null;
            }
            case WEREWOLF -> {
                LocalPlayer p = Minecraft.getInstance().player;
                wolf = tab.arg().isEmpty() && p != null ? WolfLook.current(p).orElse("") : tab.arg();
                section = Section.GALLERY;
                group = GalleryModel.Group.WEREWOLVES;
            }
            case VAMPIRE -> {
                // Vampirism's own screen sends its players here: the eye styles are in the human form's Eyes slot
                form = Form.HUMAN;
                section = Section.GALLERY;
                group = GalleryModel.Group.RACE;
                slot = Slot.EYES;
            }
            case MIMICRY -> section = Section.MIMICRY;
            case FACE -> section = Section.FACE;
        }
    }

    boolean selected(GalleryModel.FormRow row) {
        return switch (row.kind()) {
            case HUMAN -> section == Section.GALLERY && group != GalleryModel.Group.WEREWOLVES && form == Form.HUMAN;
            case TRUE -> section == Section.GALLERY && group != GalleryModel.Group.WEREWOLVES && form == Form.TRUE;
            case WEREWOLF -> section == Section.GALLERY && group == GalleryModel.Group.WEREWOLVES && wolf.equalsIgnoreCase(row.arg());
            case MIMICRY -> section == Section.MIMICRY;
            case FACE -> section == Section.FACE;
            case VAMPIRE -> false;
        };
    }

    void pick(GalleryModel.FormRow row) {
        apply(row.tab());
    }

    void pickGroup(GalleryModel.Group g, Ctx c) {
        section = Section.GALLERY;
        searching = false;
        group = g;
        if (g == GalleryModel.Group.WEREWOLVES && c.tabs().stream().noneMatch(t -> t.kind() == StudioTabs.Kind.WEREWOLF && t.arg().equalsIgnoreCase(wolf))) {
            c.tabs().stream().filter(t -> t.kind() == StudioTabs.Kind.WEREWOLF).findFirst().ifPresent(t -> wolf = t.arg());
        }
    }

    /** Works out the frame's data, keeps the selection on something that exists and tells the preview which form to draw. Null with no player. */
    @Nullable
    Ctx prepare(HubScreen.Frame f) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) {
            return null;
        }
        List<StudioTabs.Tab> tabs = tabsFor(p);
        if (pending != null) {
            apply(pending);
            pending = null;
        }
        List<GalleryModel.FormRow> forms = GalleryModel.formRows(tabs);
        wolfCount = (int) tabs.stream().filter(t -> t.kind() == StudioTabs.Kind.WEREWOLF).count();
        List<GalleryModel.GroupTab> groups = GalleryModel.groups(tabs, werewolvesThere());
        if (!forms.isEmpty() && forms.stream().noneMatch(this::selected)) {
            FormStatePayload state = FormClientView.get();
            GalleryModel.FormRow first = forms.stream().filter(r -> r.kind() == StudioTabs.Kind.HUMAN || r.kind() == StudioTabs.Kind.TRUE)
                    .filter(r -> (r.kind() == StudioTabs.Kind.HUMAN ? Form.HUMAN : Form.TRUE) == state.current()).findFirst().orElse(forms.get(0));
            pick(first);
        }
        if (groups.stream().noneMatch(g -> g.group() == group && g.available())) {
            group = GalleryModel.Group.RACE;
        }
        StudioHooks.RacePieces race = StudioHooks.racePieces();
        GalleryParts.labelRace = race.raceId();
        boolean oneForm = oneForm(form, race);
        List<Slot> slots = SlotOffer.tabs().stream().filter(s -> s != Slot.BODY || form == Form.TRUE || oneForm).toList();
        var saved = p.getData(AppearanceSaved.LOOKS).of(form);
        java.util.Optional<String> worn = bodyOn(form, race, saved);
        humanBody = oneForm(Form.HUMAN, race) ? java.util.Optional.empty() : bodyOn(Form.HUMAN, race, p.getData(AppearanceSaved.LOOKS).of(Form.HUMAN));
        draconic = worn.isPresent();
        oneFormBody = GalleryModel.oneFormBody(oneForm(Form.HUMAN, race), bodyOn(Form.HUMAN, race, p.getData(AppearanceSaved.LOOKS).of(Form.HUMAN)));
        boolean dragon = drakeTree(form, race);
        boolean drake = dragon && SlotOffer.chosenIn(saved, Slot.BODY).stream().anyMatch(ShowLooks.DRAKE.get(Slot.BODY)::contains);
        boolean vampire = vampirismThere() && (devVampire || VampireLook.wearsFace(p));
        boolean werewolf = !vampire && tabs.stream().anyMatch(t -> t.kind() == StudioTabs.Kind.WEREWOLF && t.arg().equals("HUMAN"));
        Set<Slot> kind = new java.util.HashSet<>(GalleryModel.kindSlots(vampire, werewolf));
        if (form == Form.HUMAN && wolfHuman(tabs)) {
            kind.addAll(GalleryModel.wolfHumanSlots(vampire));
        }
        List<Slot> open = dragon ? slots.stream().filter(s -> s == Slot.BODY || drake && ShowLooks.DRAKE.containsKey(s)).toList()
                : worn.isPresent() ? slots.stream().filter(s -> !ShowLooks.oneFormParts(worn.get(), s).isEmpty()).toList()
                : slots.stream().filter(s -> kind.contains(s) || SlotOffer.openTabs(race.tree(), saved).contains(s))
                        .filter(s -> s != Slot.BODY || oneForm || race.tree().stream().anyMatch(net.ofatech.supernaturalbloodlines.core.raceform.PieceNames.BODY_NAMES::contains)).toList();
        open = SlotOffer.drawable(open, form == Form.TRUE && !race.trueOnPlayer() && !dragon && worn.isEmpty());
        if (slot == null || !open.contains(slot)) {
            slot = open.isEmpty() ? null : open.get(0);
        }
        // a true form drawn as a creature has its slots greyed, but its Body slot is the one thing that is live: it swaps the creature for a body of ours
        boolean greyed = form == Form.TRUE && !race.trueOnPlayer() && slot != Slot.BODY && !drake;
        applyPreviewForm(p);
        if (!GalleryModel.wolfTabs(wolf).contains(wtab)) {
            wtab = GalleryModel.WolfTab.SKIN;
        }
        hoverNow = "";
        hoverTile = null;
        hoverVamp = null;
        hoverWolf = null;
        previewBox = null;
        Ctx ctx = new Ctx(p, FormClientView.get(), tabs, forms, groups, race, slots, open, greyed, vampire, werewolf,
                GalleryModel.rankEyes(vampire, VampireLook.isHybrid(p) && !devVampire, werewolf));
        raceEyes = slot == Slot.EYES ? raceIn(ctx) : List.of();
        return ctx;
    }

    /** The race's own eye pieces in the open Eyes slot: what the race tile stands for when the Glow (flare) box is added to it. */
    private List<String> raceEyes = List.of();

    private static Form previewForm(Section section, GalleryModel.Group group, Form form) {
        return GalleryModel.previewForm(section == Section.FACE, section == Section.GALLERY, group, form).orElse(null);
    }

    /** The preview is told which form to draw; only when it changes, because telling it settles the looks at once. */
    private void applyPreviewForm(LocalPlayer p) {
        Form want = previewForm(section, group, form);
        if (specForm != want) {
            specForm = want;
            if (want == null) {
                PreviewOverride.clear(p.getUUID());
                hoverKey = "";
            } else {
                PreviewOverride.set(p.getUUID(), PreviewOverride.Spec.form(want));
            }
        }
    }

    /** The tile under the pointer (or focused) is shown on the preview; nothing is sent. Only a change of tile tells the preview. */
    void syncHover(LocalPlayer p) {
        shownWolf = hoverWolf;
        if (!java.util.Objects.equals(hoverVamp, shownVamp)) {
            shownVamp = hoverVamp;
            if (hoverVamp == null) {
                PreviewOverride.clearVampireHover(p.getUUID());
            } else {
                PreviewOverride.hoverVampire(p.getUUID(), hoverVamp);
            }
        }
        if (hoverNow.isEmpty()) {
            if (!hoverKey.isEmpty()) {
                PreviewOverride.clearHover(p.getUUID());
                hoverKey = "";
            }
        } else if (!hoverNow.equals(hoverKey) && slot != null) {
            hoverKey = hoverNow;
            PreviewOverride.hover(p.getUUID(), choiceForm(slot), slot, hoverChoice);
        }
    }

    // ---- what a row says -----------------------------------------------------------------------------------------------------------------------

    /** The human-form bank's body when the race has no forms ({@link GalleryModel#oneFormBody}), set each frame. */
    private java.util.Optional<String> oneFormBody = java.util.Optional.empty();

    /** A form's name: "Human form" and "True form", but a race with no forms has one form, named after its body ("Draconic form") or "Race form". */
    Component formName(Form f) {
        if (f == Form.HUMAN && oneFormBody.isPresent()) {
            return oneFormBody.get().isEmpty() ? Component.translatable(KEY + "form.one")
                    : Component.translatable(KEY + "form.body", GalleryParts.pieceName(oneFormBody.get()));
        }
        if (f == Form.HUMAN && humanBody.isPresent()) {
            // the human form wears a body of ours (a True Dragonewt's draconic body): say so, the picture is that body, not the true form
            return Component.translatable(KEY + "form.human_body", Component.translatable(HUB + "form.human"), GalleryParts.pieceName(humanBody.get()));
        }
        return Component.translatable(HUB + (f == Form.HUMAN ? "form.human" : "form.true"));
    }

    /** The body of ours the human form wears, set each frame (empty: the player's own body). */
    private java.util.Optional<String> humanBody = java.util.Optional.empty();

    Component formLabel(GalleryModel.FormRow row) {
        return switch (row.kind()) {
            case HUMAN -> formName(Form.HUMAN);
            case TRUE -> Component.translatable(HUB + "form.true");
            case WEREWOLF -> wolfCount > 1 ? Component.translatable(KEY + "wolf." + row.arg().toLowerCase(Locale.ROOT)) : Component.translatable(KEY + "wolf.one");
            case MIMICRY -> Component.translatable(HUB + "mimicry.title");
            case FACE -> Component.translatable(STUDIO + "tab.face");
            case VAMPIRE -> Component.translatable(STUDIO + "tab.vampire");
        };
    }

    /** The state of a form row: what the player wears, what the true form is, how many shapes, whether the face is fitted by hand. */
    Component formValue(Ctx c, GalleryModel.FormRow row) {
        return switch (row.kind()) {
            case HUMAN -> c.state().current() == Form.HUMAN ? Component.translatable(KEY + "form.wearing") : Component.empty();
            case TRUE -> c.state().current() == Form.TRUE ? Component.translatable(KEY + "form.wearing")
                    : c.race().bodyName().getString().isEmpty() ? Component.literal(c.state().family()) : c.race().bodyName();
            case WEREWOLF -> WolfLook.current(c.p()).filter(row.arg()::equalsIgnoreCase).isPresent() ? Component.translatable(KEY + "form.wearing") : Component.empty();
            case MIMICRY -> Component.translatable(KEY + "form.shapes", MimicClientView.get().forms().size());
            case FACE -> Component.translatable(KEY + (c.p().getData(AppearanceSaved.FACE_FIT).equals(FaceFit.AUTO) ? "form.auto" : "form.custom"));
            case VAMPIRE -> Component.empty();
        };
    }

    // ---- the saved looks -----------------------------------------------------------------------------------------------------------------------

    PresetBook book(LocalPlayer p) {
        return p.getData(AppearanceSaved.PRESETS);
    }

    LookPreset savedLook(LocalPlayer p) {
        look = Math.max(0, Math.min(PresetBook.SLOTS - 1, look));
        return book(p).slot(look);
    }

    int savedCount(LocalPlayer p) {
        PresetBook b = book(p);
        int n = 0;
        for (int i = 0; i < PresetBook.SLOTS; i++) {
            n += b.slot(i).isEmpty() ? 0 : 1;
        }
        return n;
    }

    void cycleLook(int by) {
        look = Math.floorMod(look + by, PresetBook.SLOTS);
    }

    /** Saves the look as it is now into the next empty of the ten, or into the chosen one when all are full. */
    void saveNew(LocalPlayer p) {
        PresetBook b = book(p);
        int target = look;
        for (int i = 0; i < PresetBook.SLOTS; i++) {
            if (b.slot(i).isEmpty()) {
                target = i;
                break;
            }
        }
        String name = Component.translatable(KEY + "look.name", target + 1).getString();
        send(new AppearanceNet.Preset(AppearanceNet.OP_SAVE, target, name.length() > LookPreset.MAX_NAME ? name.substring(0, LookPreset.MAX_NAME) : name));
        look = target;
    }

    void applyLook(LocalPlayer p) {
        if (!savedLook(p).isEmpty()) {
            send(new AppearanceNet.Preset(AppearanceNet.OP_APPLY, look, ""));
        }
    }

    Component lookName(LocalPlayer p) {
        LookPreset saved = savedLook(p);
        return saved.isEmpty() ? Component.translatable(KEY + "look.empty") : Component.literal(saved.name());
    }

    // ---- the chosen slot -----------------------------------------------------------------------------------------------------------------------

    Form choiceForm(Slot s) {
        return draconic && s != Slot.BODY ? Form.TRUE : form;
    }

    /** The open slot's choice: in Eyes the tile and the calm picks, without the Glow (flare) box ({@link #flareOn}). */
    SlotChoice choice(LocalPlayer p) {
        return slot == null ? SlotChoice.DEFAULT : net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.calm(rawChoice(p));
    }

    private SlotChoice rawChoice(LocalPlayer p) {
        return p.getData(AppearanceSaved.LOOKS).of(choiceForm(slot)).of(slot).cleaned(slot);
    }

    /** Whether the open Eyes slot has the Glow (flare) box ticked in its choice. */
    boolean flareOn(LocalPlayer p) {
        return slot == Slot.EYES && net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.flare(rawChoice(p));
    }

    /** The Eyes choice with the Glow (flare) box as it is now (tiles keep it); any other choice as it is. */
    SlotChoice keepFlare(LocalPlayer p, SlotChoice choice) {
        return flareOn(p) ? net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.withFlare(choice, true, raceEyes) : choice;
    }

    /** Ticks or unticks the Glow (flare) box of the open Eyes slot, the tile and the calm picks kept (owner 2026-12-18). */
    void setFlare(LocalPlayer p, boolean on) {
        if (slot == Slot.EYES) {
            send(new AppearanceNet.Choose(choiceForm(slot).key(), slot.key(), net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.withFlare(rawChoice(p), on, raceEyes)));
        }
    }

    List<String> raceIn(Ctx c) {
        return slot == null ? List.of() : GalleryModel.raceInSlot(slot, c.race().names(), form == Form.HUMAN, c.race().humanBodied());
    }

    /**
     * The drake's gallery: the true form of a dragon whose tree reaches a True Dragon. Only the dragon family is drawn as the drake, so a Lizardman whose tree reaches
     * Divine Dragon keeps its own gallery.
     */
    static boolean drakeTree(Form form, StudioHooks.RacePieces race) {
        return form == Form.TRUE && ShowLooks.dragonTree(race.raceId(), race.tree()) && ShowLooks.drakeFamily(FormClientView.get().family());
    }

    /** Whether this is the one form of a race with no forms whose show has a body of ours for it (the Dragonewt: draconic or humanoid). */
    static boolean oneForm(Form form, StudioHooks.RacePieces race) {
        return form == Form.HUMAN && ShowLooks.hasOneFormBody(race.raceId());
    }

    /** The body of ours worn on that one form now, if one is chosen: its own parts are then the slots' choices. */
    static java.util.Optional<String> bodyOn(Form form, StudioHooks.RacePieces race, net.ofatech.supernaturalbloodlines.core.appearance.FormChoices saved) {
        return oneForm(form, race) ? ShowLooks.oneFormBody(race.raceId(), SlotOffer.chosenIn(saved, Slot.BODY)) : java.util.Optional.empty();
    }

    java.util.Optional<String> bodyOn(Ctx c) {
        return bodyOn(form, c.race(), c.p().getData(AppearanceSaved.LOOKS).of(form));
    }

    /** The pieces the chosen slot offers: those the race's whole evolution tree wears, and any the player still has chosen there. */
    /**
     * One tile per type (owner 2026-12-13): the offered pieces with each colour group ({@link net.ofatech.supernaturalbloodlines.core.appearance.ColourGroups}) shown
     * once, as the member worn, else the race's own, else the first offered; the other members are swatches of the palette ({@link #members}).
     */
    List<String> variants(Ctx c) {
        if (slot == null) {
            return List.of();
        }
        List<String> prefer = new java.util.ArrayList<>(p(c).of(choiceForm(slot)).of(slot).pieces().orElse(List.of()));
        prefer.add(ShowLooks.star(c.race().raceId(), form, slot));
        bodyOn(c).map(b -> ShowLooks.oneFormParts(b, slot)).filter(l -> !l.isEmpty()).ifPresent(l -> prefer.add(l.getFirst()));
        return net.ofatech.supernaturalbloodlines.core.appearance.ColourGroups.collapse(members(c), prefer);
    }

    /** Every piece the chosen slot offers, the colours of one type included: what a swatch may pick. */
    List<String> members(Ctx c) {
        return slot == null ? List.of() : offered(c);
    }

    private static net.ofatech.supernaturalbloodlines.core.appearance.LookChoices p(Ctx c) {
        return c.p().getData(AppearanceSaved.LOOKS);
    }

    private List<String> offered(Ctx c) {
        java.util.Optional<String> worn = bodyOn(c);
        if (slot != null && worn.isPresent() && slot != Slot.BODY) {
            return ShowLooks.oneFormParts(worn.get(), slot);
        }
        if (slot != null && drakeTree(form, c.race())) {
            return ShowLooks.DRAKE.getOrDefault(slot, List.of());
        }
        if (slot == Slot.BODY) {
            if (oneForm(form, c.race())) {
                return ShowLooks.pieces(c.race().raceId()).stream().filter(n -> SlotCatalog.slotOf(n).orElse(null) == Slot.BODY).toList();
            }
            return SlotOffer.variants(slot, c.race().tree(), SlotOffer.chosenIn(c.p().getData(AppearanceSaved.LOOKS).of(form), slot)).stream()
                    .filter(net.ofatech.supernaturalbloodlines.core.raceform.PieceNames.BODY_NAMES::contains).toList();
        }
        if (slot == Slot.EYES) {
            // #1925: Natural for everyone, in place of the old colour-only types; the flare is the Glow (flare) box under the tiles (owner 2026-12-18)
            return net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.offer(SlotOffer.variants(slot, c.race().tree(), SlotOffer.chosenIn(c.p().getData(AppearanceSaved.LOOKS).of(form), slot)));
        }
        if (slot == null) {
            return List.of();
        }
        List<String> wolf = wolfSlot(c, slot) ? net.ofatech.supernaturalbloodlines.core.raceform.WolfHumanPieces.offered(slot, c.vampire()) : List.of();
        // a werewolf piece still chosen but not offered now (a hybrid's fangs are Vampirism's; no longer a werewolf) gets no tile: it is not drawn
        List<String> race = SlotOffer.variants(slot, c.race().tree(), SlotOffer.chosenIn(c.p().getData(AppearanceSaved.LOOKS).of(form), slot)).stream()
                .filter(n -> !net.ofatech.supernaturalbloodlines.core.raceform.WolfHumanPieces.ALL.contains(n) || wolf.contains(n)).toList();
        if (wolf.isEmpty()) {
            return race;
        }
        // the race's own pieces first, then the werewolf's (worn only in Werewolves' human form); each once
        return java.util.stream.Stream.concat(race.stream(), wolf.stream()).distinct().toList();
    }

    /** Whether the player has Werewolves' human form, which we draw: their Human Form then offers its ears, claws and Teen Wolf shift. */
    static boolean wolfHuman(List<StudioTabs.Tab> tabs) {
        return tabs.stream().anyMatch(t -> t.kind() == StudioTabs.Kind.WEREWOLF && "HUMAN".equals(t.arg()));
    }

    /** A Human Form slot that offers werewolf pieces to this player. */
    boolean wolfSlot(Ctx c, Slot s) {
        return form == Form.HUMAN && s != null && wolfHuman(c.tabs()) && GalleryModel.wolfHumanSlots(c.vampire()).contains(s);
    }

    String star(Ctx c) {
        java.util.Optional<String> worn = bodyOn(c);
        String own = slot != null && worn.isPresent() && slot != Slot.BODY && !ShowLooks.oneFormParts(worn.get(), slot).isEmpty() ? ShowLooks.oneFormParts(worn.get(), slot).getFirst()
                : slot == null ? "" : ShowLooks.star(c.race().raceId(), form, slot);
        if (own.isEmpty() && wolfSlot(c, slot) && c.race().names().stream().noneMatch(n -> SlotCatalog.slotOf(n).filter(slot::equals).isPresent())) {
            // a slot the race leaves bare: the werewolf's default there (its ears, its claws) is the look the first tile stands for
            own = net.ofatech.supernaturalbloodlines.core.raceform.WolfHumanPieces.defaultIn(slot);
        }
        // the race's piece stands for its type: the tile of that type (in the colour worn) is the starred one, so no type has two tiles
        return net.ofatech.supernaturalbloodlines.core.appearance.ColourGroups.of(own)
                .flatMap(g -> variants(c).stream().filter(g.members()::contains).findFirst()).orElse(own);
    }

    /** With no default in the chosen slot: the first piece the race's show offers there (the character's own look), starred; empty otherwise. */
    String showStar(Ctx c) {
        return slot == null ? "" : ShowLooks.showStar(c.race().raceId(), slot, star(c), variants(c));
    }

    /** Whether the gallery stars this piece: a show character's own feature ({@link ShowLooks#starred}) or the show's first piece in a slot with no default. */
    boolean starredHere(Ctx c, String piece) {
        return ShowLooks.starred(piece) || !piece.isEmpty() && piece.equals(showStar(c));
    }

    /**
     * Whether the race's look in the chosen slot is nothing: the daemons' claws are usually hidden (unless a show character's option is there), and a slot the race's
     * defaults clear is empty after a Reset. None is then the starred, first tile, and no tile claims the old look's piece is the race's.
     */
    boolean noneIsLook(Ctx c) {
        return slot != null && star(c).isEmpty() && !variants(c).isEmpty()
                && (slot == Slot.CLAWS && showStar(c).isEmpty() || ShowLooks.resetsToNone(c.race().raceId(), form, slot));
    }

    /** The tiles of the chosen slot: the race's own look first, then the starred pieces (a show character's own features), each piece it offers, then None. */
    List<SlotLooks.Tile> tiles(Ctx c) {
        var tiles = raceTiles(c);
        java.util.function.Predicate<String> starred = n -> starredHere(c, n);
        if (tiles.isEmpty() || tiles.getFirst().kind() == SlotLooks.Kind.PIECE && starred.test(tiles.getFirst().piece())) {
            return ShowLooks.starredFirst(tiles, starred);
        }
        // the race's own look stays first: the characters' features come after it
        var out = new java.util.ArrayList<SlotLooks.Tile>(List.of(tiles.getFirst()));
        out.addAll(ShowLooks.starredFirst(tiles.subList(1, tiles.size()), starred));
        return out;
    }

    /** Whether the race gives the chosen slot a look (so the tip may call the first tile the race's): not for a slot it neither wears nor resets. */
    boolean givesLook(Ctx c) {
        return slot != null && SlotLooks.givesLook(raceTiles(c), star(c), noneIsLook(c));
    }

    private List<SlotLooks.Tile> raceTiles(Ctx c) {
        if (slot == null) {
            return List.of();
        }
        boolean worn = bodyOn(c).isPresent();
        var tiles = new java.util.ArrayList<>(SlotLooks.raceTiles(slot, drakeTree(form, c.race()) || worn, star(c), noneIsLook(c), raceIn(c), variants(c)));
        // the one form's Body slot has no race tile (the race's look is the humanoid), and a worn body of ours has no None in any slot
        tiles.removeIf(t -> !star(c).isEmpty() && (slot == Slot.BODY && form != Form.TRUE && t.kind() == SlotLooks.Kind.RACE || worn && t.kind() == SlotLooks.Kind.NONE));
        return tiles;
    }

    void choose(SlotChoice choice) {
        if (slot != null) {
            send(new AppearanceNet.Choose(choiceForm(slot).key(), slot.key(), choice));
        }
    }

    static Set<String> wolfForms(Ctx c) {
        return c.tabs().stream().filter(t -> t.kind() == StudioTabs.Kind.WEREWOLF).map(StudioTabs.Tab::arg).collect(java.util.stream.Collectors.toCollection(java.util.LinkedHashSet::new));
    }

    boolean dragPreview(double mx, double my, double dx) {
        if (previewBox != null && previewBox.contains(mx, my)) {
            yaw += (float) dx * 1.5f;
            return true;
        }
        return false;
    }
}
