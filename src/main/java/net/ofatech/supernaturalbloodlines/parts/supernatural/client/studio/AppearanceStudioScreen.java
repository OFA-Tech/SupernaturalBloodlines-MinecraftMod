package net.ofatech.supernaturalbloodlines.parts.supernatural.client.studio;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.network.PacketDistributor;
import net.ofatech.supernaturalbloodlines.core.appearance.FaceFit;
import net.ofatech.supernaturalbloodlines.core.appearance.LookPreset;
import net.ofatech.supernaturalbloodlines.core.appearance.PresetBook;
import net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs;
import net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Kind;
import net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Tab;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicKey;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicVariants;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMap;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceNet;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.appearance.PreviewOverride;
import net.ofatech.supernaturalbloodlines.shared.appearance.StudioHooks;
import net.ofatech.supernaturalbloodlines.shared.appearance.VampireLook;
import net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook;
import net.ofatech.supernaturalbloodlines.shared.hub.profile.AppearanceModel;
import net.ofatech.supernaturalbloodlines.shared.hub.profile.MimicryModel;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicClientView;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicStatePayload;
import net.ofatech.supernaturalbloodlines.shared.raceform.FormClientView;
import net.ofatech.supernaturalbloodlines.shared.raceform.FormStatePayload;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The Appearance Studio (hub Profile, Appearance button): a large preview of the player as this mod draws them, turned by dragging, and one tab per form the
 * player owns ({@link StudioTabs}): Human and True form (the switch, and the pieces to hide in a human-like form), a tab per Werewolves form, Mimicry (a tile
 * per creature), Vampire; and three saved looks at the bottom. Every change is asked of the server ({@link AppearanceNet}, the mods' own syncs bring the
 * answer back); nothing here decides a rule. The layout was not seen in a client.
 */
public final class AppearanceStudioScreen extends Screen {
    private static final String KEY = "supernaturalbloodlines.studio.";
    private static final String OLD = "supernaturalbloodlines.hub.appearance.";
    private static final int TILE_W = 58;
    private static final int TILE_H = 74;
    private static final int PRESET_ROWS_H = 3 * 22 + 4;

    private final Screen parent;
    private List<Tab> tabs = List.of();
    private int selected;
    private float yaw = 20f;
    private int previewX;
    private int previewW;
    private int contentX;
    private int contentW;
    private int bodyTop;
    private int presetTop;
    private double scroll;
    private EditBox search;
    private EditBox presetName;
    private final List<Runnable> drawers = new ArrayList<>();
    private final Map<String, LivingEntity> tileEntities = new LinkedHashMap<>();
    private final Map<String, Integer> variantIndex = new LinkedHashMap<>();
    private List<Tile> tiles = List.of();

    /** A button whose text is read every frame, so it follows what the server last synced. */
    private static final class LiveButton extends Button {
        private final Supplier<Component> text;

        LiveButton(int x, int y, int w, int h, Supplier<Component> text, OnPress press) {
            super(x, y, w, h, Component.empty(), press, DEFAULT_NARRATION);
            this.text = text;
        }

        @Override
        public Component getMessage() {
            return text.get();
        }
    }

    private record Tile(String type, List<MimicryModel.Row> rows, int x, int y) {
    }

    private Tab want;

    public AppearanceStudioScreen(Screen parent) {
        this(parent, null);
    }

    /** @param want the tab to open on (a redirect from Vampirism's or Werewolves' own screen); null for the first. A Werewolf tab with no form is the one the player is in. */
    public AppearanceStudioScreen(Screen parent, Tab want) {
        super(Component.translatable(KEY + "title"));
        this.parent = parent;
        this.want = want;
    }

    private void openWanted(LocalPlayer p) {
        if (want == null) {
            return;
        }
        String arg = want.kind() == Kind.WEREWOLF && want.arg().isEmpty() ? WolfLook.current(p).orElse("") : want.arg();
        int first = -1;
        for (int i = 0; i < tabs.size(); i++) {
            Tab t = tabs.get(i);
            if (t.kind() != want.kind()) {
                continue;
            }
            first = first < 0 ? i : first;
            if (arg.isEmpty() || t.arg().equals(arg)) {
                selected = i;
                want = null;
                return;
            }
        }
        if (first >= 0) {
            selected = first;
        }
        want = null;
    }

    private LocalPlayer player() {
        return Minecraft.getInstance().player;
    }

    private Tab tab() {
        return tabs.isEmpty() ? null : tabs.get(Math.min(selected, tabs.size() - 1));
    }

    @Override
    protected void init() {
        LocalPlayer p = player();
        if (p == null) {
            return;
        }
        ModList mods = ModList.get();
        StudioTabs.Gates gates = new StudioTabs.Gates(true, true, mods.isLoaded("vampirism"), mods.isLoaded("werewolves"));
        StudioTabs.Owned owned = new StudioTabs.Owned(FormClientView.get().hasForms(), WolfLook.owned(p), MimicClientView.get().available(), VampireLook.isVampire(p));
        tabs = StudioTabs.of(owned, gates);
        selected = Math.min(selected, Math.max(0, tabs.size() - 1));
        openWanted(p);
        previewW = Math.min(200, width * 2 / 5);
        previewX = 8;
        contentX = previewX + previewW + 10;
        contentW = Math.max(120, width - contentX - 8);
        presetTop = height - PRESET_ROWS_H - 30;
        rebuild();
    }

    private String keptSearch = "";
    private String keptName = "";

    private void rebuild() {
        keptSearch = search == null ? keptSearch : search.getValue();
        keptName = presetName == null ? keptName : presetName.getValue();
        clearWidgets();
        drawers.clear();
        tiles = List.of();
        search = null;
        applyPreviewOverride();
        addRenderableWidget(Button.builder(Component.translatable(OLD + "back"), b -> onClose()).bounds(8, height - 24, 90, 20).build());
        int x = contentX;
        int y = 24;
        for (int i = 0; i < tabs.size(); i++) {
            Component label = tabLabel(tabs.get(i));
            int w = font.width(label) + 12;
            if (x + w > contentX + contentW) {
                x = contentX;
                y += 22;
            }
            int index = i;
            Button b = Button.builder(label, btn -> {
                selected = index;
                scroll = 0;
                rebuild();
            }).bounds(x, y, w, 20).build();
            b.active = i != selected;
            addRenderableWidget(b);
            x += w + 3;
        }
        bodyTop = y + 28;
        Tab t = tab();
        if (t != null) {
            switch (t.kind()) {
                case HUMAN, TRUE -> buildForm(t.kind() == Kind.HUMAN ? Form.HUMAN : Form.TRUE);
                case WEREWOLF -> buildWolf(t.arg());
                case MIMICRY -> buildMimicry();
                case VAMPIRE -> buildVampire();
                case FACE -> buildFace();
            }
        }
        buildPresets();
    }

    private Component tabLabel(Tab t) {
        return switch (t.kind()) {
            case HUMAN -> Component.translatable(OLD + "form.human");
            case TRUE -> Component.translatable(OLD + "form.true");
            case WEREWOLF -> Component.translatable(KEY + "tab.werewolf." + t.arg().toLowerCase(Locale.ROOT));
            case MIMICRY -> Component.translatable(OLD + "mimicry.title");
            case VAMPIRE -> Component.translatable(KEY + "tab.vampire");
            case FACE -> Component.translatable(KEY + "tab.face");
        };
    }

    private void applyPreviewOverride() {
        LocalPlayer p = player();
        if (p == null) {
            return;
        }
        Tab t = tab();
        if (t != null && (t.kind() == Kind.HUMAN || t.kind() == Kind.TRUE)) {
            PreviewOverride.set(p.getUUID(), PreviewOverride.Spec.form(t.kind() == Kind.HUMAN ? Form.HUMAN : Form.TRUE));
        } else {
            PreviewOverride.clear(p.getUUID());
        }
    }

    private static void send(CustomPacketPayload payload) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection != null && connection.hasChannel(payload.type())) {
            PacketDistributor.sendToServer(payload);
        }
    }

    private static String pretty(String name) {
        String s = name.replace('_', ' ');
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private void line(int x, int[] y, Component text, int color, int width) {
        for (var l : font.split(text, width)) {
            final int fy = y[0];
            drawers.add(() -> pendingGraphics.drawString(font, l, x, fy, color, false));
            y[0] += 10;
        }
    }
    private GuiGraphics pendingGraphics;

    // ---- Human and true form -------------------------------------------------------------------------------------------------------------------

    private void buildForm(Form form) {
        int[] y = {bodyTop};
        FormStatePayload state = FormClientView.get();
        AppearanceModel.Card card = AppearanceModel.cards(state, FormClientView.cooldownLeftTicks()).stream().filter(c -> c.form() == form).findFirst().orElse(null);
        if (card != null) {
            Component text = switch (card.state()) {
                case CURRENT -> Component.translatable(OLD + "state.current");
                case AVAILABLE -> Component.translatable(OLD + "state.available");
                case LOCKED -> Component.translatable(OLD + "state.locked");
                case COOLDOWN -> Component.translatable(OLD + "state.cooldown", card.secondsLeft());
                case MOON -> Component.translatable(OLD + "state.moon");
                case GOLEM -> Component.translatable(OLD + "state.golem");
            };
            line(contentX, y, text, 0xFFFFFF, contentW);
            boolean closed = card.state() == AppearanceModel.State.LOCKED || card.state() == AppearanceModel.State.GOLEM;
            if (form == Form.HUMAN && !card.routeKey().isEmpty() && closed) {
                line(contentX, y, Component.translatable(OLD + "route." + card.routeKey()), 0xBBBBBB, contentW);
            }
            if (card.state() != AppearanceModel.State.CURRENT) {
                Button take = Button.builder(Component.translatable(OLD + "take"), b -> FormClientView.requestSwitch(form)).bounds(contentX, y[0] + 2, Math.min(contentW, 130), 20).build();
                take.active = card.state() == AppearanceModel.State.AVAILABLE;
                addRenderableWidget(take);
                y[0] += 26;
            }
        }
        y[0] += 4;
        if (form == Form.TRUE) {
            line(contentX, y, Component.translatable(KEY + "pieces.true_form"), 0xBBBBBB, contentW);
            return;
        }
        List<String> pieces = StudioHooks.hideablePieces();
        if (pieces.isEmpty()) {
            line(contentX, y, Component.translatable(KEY + "pieces.none"), 0xBBBBBB, contentW);
            return;
        }
        line(contentX, y, Component.translatable(KEY + "pieces.about"), 0xBBBBBB, contentW);
        y[0] += 2;
        int px = contentX;
        for (String name : pieces) {
            Component label = Component.translatableWithFallback("supernaturalbloodlines.piece." + name, pretty(name));
            int w = Math.min(contentW, font.width(label) + 40);
            if (px + w > contentX + contentW) {
                px = contentX;
                y[0] += 22;
            }
            final String piece = name;
            Button toggle = new LiveButton(px, y[0], w, 20, () -> Component.translatable(KEY + (worn(piece) ? "pieces.shown" : "pieces.hidden"), label), b -> flip(piece));
            addRenderableWidget(toggle);
            px += w + 3;
        }
    }

    private boolean hidden(String piece) {
        LocalPlayer p = player();
        return p != null && p.getData(AppearanceSaved.HIDDEN).names().contains(piece);
    }

    private boolean shown(String piece) {
        LocalPlayer p = player();
        return p != null && p.getData(AppearanceSaved.SHOWN).names().contains(piece);
    }

    /** Worn in Human Form: a catch unless hidden; any other true-form piece only when shown (and not hidden). */
    private boolean worn(String piece) {
        return !hidden(piece) && (net.ofatech.supernaturalbloodlines.core.raceform.PieceNames.CATCH.contains(piece) || shown(piece));
    }

    private void flip(String piece) {
        boolean wear = !worn(piece);
        if (net.ofatech.supernaturalbloodlines.core.raceform.PieceNames.CATCH.contains(piece)) {
            send(new AppearanceNet.Hide(piece, !wear));
            return;
        }
        if (wear && hidden(piece)) {
            send(new AppearanceNet.Hide(piece, false));
        }
        send(new AppearanceNet.Show(piece, wear));
    }

    // ---- Vampire and Werewolves ----------------------------------------------------------------------------------------------------------------

    private void stepper(int y, Component label, IntSupplier value, IntConsumer change) {
        stepperAt(contentX, contentW, y, label, value, change);
    }

    /** A label on the left, a number and two arrows on the right of the column {@code x} wide {@code w}. */
    private void stepperAt(int x, int w, int y, Component label, IntSupplier value, IntConsumer change) {
        drawers.add(() -> {
            pendingGraphics.drawString(font, font.plainSubstrByWidth(label.getString(), w - 60), x, y + 6, 0xFFFFFF, false);
            String v = String.valueOf(value.getAsInt());
            pendingGraphics.drawString(font, v, x + w - 28 - font.width(v) / 2, y + 6, 0xFFFFFF, false);
        });
        addRenderableWidget(Button.builder(Component.literal("<"), b -> change.accept(value.getAsInt() - 1)).bounds(x + w - 52, y, 16, 20).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> change.accept(value.getAsInt() + 1)).bounds(x + w - 20, y, 16, 20).build());
    }

    private void toggleRow(int y, Component label, Supplier<Boolean> value, Runnable flip) {
        Button b = new LiveButton(contentX, y, Math.min(contentW, 150), 20, () -> Component.translatable(KEY + (value.get() ? "on" : "off"), label), btn -> flip.run());
        addRenderableWidget(b);
    }

    private void buildVampire() {
        int y = bodyTop;
        int[] cursor = {y};
        line(contentX, cursor, Component.translatable(KEY + "vampire.about"), 0xBBBBBB, contentW);
        y = cursor[0] + 4;
        Supplier<LookPreset.Vampire> now = () -> VampireLook.read(player()).orElse(new LookPreset.Vampire(0, 0, false));
        stepper(y, Component.translatable(KEY + "vampire.fangs"), () -> now.get().fang(), v -> send(new AppearanceNet.Vampire(Math.max(0, v), now.get().eye(), now.get().glowing())));
        stepper(y + 24, Component.translatable(KEY + "vampire.eyes"), () -> now.get().eye(), v -> send(new AppearanceNet.Vampire(now.get().fang(), Math.max(0, v), now.get().glowing())));
        toggleRow(y + 48, Component.translatable(KEY + "vampire.glow"), () -> now.get().glowing(), () -> send(new AppearanceNet.Vampire(now.get().fang(), now.get().eye(), !now.get().glowing())));
    }

    // ---- Face fit ------------------------------------------------------------------------------------------------------------------------------

    private FaceFit faceFit() {
        LocalPlayer p = player();
        return p == null ? FaceFit.AUTO : p.getData(AppearanceSaved.FACE_FIT);
    }

    private void faceStep(int x, int w, int y, String key, int index) {
        stepperAt(x, w, y, Component.translatable(KEY + "face." + key), () -> faceFit().value(index), v -> send(new AppearanceNet.Face(faceFit().with(index, v))));
    }

    private void buildFace() {
        int[] cursor = {bodyTop};
        line(contentX, cursor, Component.translatable(KEY + "face.about"), 0xBBBBBB, contentW);
        int top = cursor[0] + 4;
        boolean twoColumns = contentW >= 300;
        int colW = twoColumns ? (contentW - 10) / 2 : contentW;
        int leftY = top;
        drawers.add(() -> pendingGraphics.drawString(font, Component.translatable(KEY + "face.eyes"), contentX, top, 0xFFD060, false));
        leftY += 12;
        faceStep(contentX, colW, leftY, "eye_row", FaceFit.EYE_ROW);
        faceStep(contentX, colW, leftY + 22, "gap", FaceFit.GAP);
        faceStep(contentX, colW, leftY + 44, "width", FaceFit.WIDTH);
        faceStep(contentX, colW, leftY + 66, "left_x", FaceFit.LEFT_X);
        faceStep(contentX, colW, leftY + 88, "right_x", FaceFit.RIGHT_X);
        int rx = twoColumns ? contentX + colW + 10 : contentX;
        int ry = twoColumns ? top : leftY + 112;
        drawers.add(() -> pendingGraphics.drawString(font, Component.translatable(KEY + "face.mouth"), rx, ry, 0xFFD060, false));
        faceStep(rx, colW, ry + 12, "mouth_row", FaceFit.MOUTH_ROW);
        faceStep(rx, colW, ry + 34, "mouth_x", FaceFit.MOUTH_X);
        faceStep(rx, colW, ry + 56, "hair_row", FaceFit.HAIR_ROW);
        Button auto = new LiveButton(rx, ry + 82, Math.min(colW, 150), 20, () -> Component.translatable(KEY + "face.auto"), b -> send(new AppearanceNet.Face(FaceFit.AUTO)));
        addRenderableWidget(auto);
        int textY = ry + 108;
        drawers.add(() -> {
            LocalPlayer p = player();
            Optional<FaceMap> found = p == null ? Optional.empty() : StudioHooks.faceOf(p.getUUID());
            Component text = found.map(m -> m.eyes().found()
                    ? Component.translatable(KEY + "face.found", m.eyes().row() + 1, m.mouth().row() + 1, m.hairLine() < 0 ? Component.translatable(KEY + "face.found_none") : Component.literal(String.valueOf(m.hairLine() + 1)))
                    : Component.translatable(KEY + "face.not_found")).orElse(Component.translatable(KEY + "face.unread"));
            int ty = textY;
            for (var l : font.split(text, colW)) {
                pendingGraphics.drawString(font, l, rx, ty, 0xBBBBBB, false);
                ty += 10;
            }
        });
    }

    private boolean wolfPreviewLive(String form) {
        return WolfLook.current(player()).filter(form::equals).isPresent();
    }

    private void buildWolf(String form) {
        int[] cursor = {bodyTop};
        line(contentX, cursor, Component.translatable(KEY + "wolf.about"), 0xBBBBBB, contentW);
        int y = cursor[0] + 4;
        Supplier<LookPreset.Wolf> now = () -> WolfLook.read(player(), form).orElse(new LookPreset.Wolf(0, 0, false));
        stepper(y, Component.translatable(KEY + "wolf.skin"), () -> now.get().skin(), v -> send(new AppearanceNet.Wolf(form, Math.max(0, v), now.get().eye(), now.get().glowing())));
        stepper(y + 24, Component.translatable(KEY + "wolf.eyes"), () -> now.get().eye(), v -> send(new AppearanceNet.Wolf(form, now.get().skin(), Math.max(0, v), now.get().glowing())));
        toggleRow(y + 48, Component.translatable(KEY + "wolf.glow"), () -> now.get().glowing(), () -> send(new AppearanceNet.Wolf(form, now.get().skin(), now.get().eye(), !now.get().glowing())));
        if (!wolfPreviewLive(form)) {
            // the spike: Werewolves picks its renderer from the player's real form, so a form the player is not in cannot be previewed here without a mixin
            addRenderableWidget(Button.builder(Component.translatable(KEY + "wolf.open"), b -> openOther("werewolves", "de.teamlapen.werewolves.client.gui.WerewolfPlayerAppearanceScreen"))
                    .bounds(previewX + 10, bodyTop + 60, previewW - 20, 20).build());
        }
    }

    private void openOther(String mod, String className) {
        if (!ModList.get().isLoaded(mod)) {
            return;
        }
        try {
            Object screen = Class.forName(className).getDeclaredConstructor(Screen.class).newInstance(this);
            // the redirect takes the mod's screen for ours: this open is the one it lets through
            AppearanceRedirect.through(() -> Minecraft.getInstance().setScreen((Screen) screen));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            // the mod's screen is not what we expect: the button does nothing
        }
    }

    // ---- Mimicry -------------------------------------------------------------------------------------------------------------------------------

    private String typeName(MimicKey key) {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(key.type()).map(t -> t.getDescription().getString()).orElse(key.type().toString());
    }

    private void buildMimicry() {
        MimicStatePayload m = MimicClientView.get();
        int[] cursor = {bodyTop};
        int cooldown = MimicClientView.cooldownLeftTicks();
        MimicryModel.Summary summary = MimicryModel.summary(m, cooldown);
        Component text = switch (summary) {
            case HOLDING -> Component.translatable(OLD + "mimicry.holding", MimicKey.parse(m.current().orElse("")).map(k -> MimicryModel.label(k, id -> typeName(k))).orElse("?"), m.shield());
            case COOLING -> Component.translatable(OLD + "mimicry.cooling", (cooldown + 19) / 20);
            case OWN -> Component.translatable(OLD + "mimicry.own");
            case EMPTY -> Component.translatable(OLD + "mimicry.empty");
        };
        line(contentX, cursor, text, 0xFFFFFF, contentW);
        if (summary == MimicryModel.Summary.EMPTY) {
            return;
        }
        int y = cursor[0] + 2;
        if (summary == MimicryModel.Summary.HOLDING) {
            addRenderableWidget(Button.builder(Component.translatable(OLD + "mimicry.return"), b -> MimicClientView.request("")).bounds(contentX, y, Math.min(contentW, 140), 20).build());
            y += 24;
        }
        search = new EditBox(font, contentX, y, Math.min(contentW, 180), 16, Component.translatable(OLD + "mimicry.search_hint"));
        search.setHint(Component.translatable(OLD + "mimicry.search_hint"));
        search.setMaxLength(32);
        search.setValue(keptSearch);
        search.setResponder(s -> scroll = 0);
        addRenderableWidget(search);
        gridTop = y + 22;
    }

    private int gridTop;

    private List<MimicryModel.Row> rows() {
        MimicStatePayload m = MimicClientView.get();
        String q = search == null ? "" : search.getValue();
        return MimicryModel.rows(m, q, MimicClientView.cooldownLeftTicks(), k -> MimicryModel.label(k, id -> typeName(k)));
    }

    /** The forms grouped by creature, in the order of the rows: one tile each, the variants of it on the palette button. */
    private List<Tile> layoutTiles() {
        Map<String, List<MimicryModel.Row>> byType = new LinkedHashMap<>();
        for (MimicryModel.Row row : rows()) {
            MimicKey.parse(row.key()).ifPresent(k -> byType.computeIfAbsent(k.type().toString(), t -> new ArrayList<>()).add(row));
        }
        int cols = Math.max(1, contentW / (TILE_W + 4));
        List<Tile> out = new ArrayList<>();
        int i = 0;
        for (var e : byType.entrySet()) {
            out.add(new Tile(e.getKey(), e.getValue(), contentX + (i % cols) * (TILE_W + 4), gridTop + (i / cols) * (TILE_H + 4)));
            i++;
        }
        return out;
    }

    private MimicryModel.Row shown(Tile t) {
        int idx = Math.floorMod(variantIndex.getOrDefault(t.type(), 0), t.rows().size());
        return t.rows().get(idx);
    }

    /** The creature of a tile, with the variant of the form shown on it applied (the Consumer a palette press changes). */
    private LivingEntity entityFor(MimicryModel.Row row) {
        return tileEntities.computeIfAbsent(row.key(), key -> {
            Optional<MimicKey> parsed = MimicKey.parse(key);
            var level = Minecraft.getInstance().level;
            if (parsed.isEmpty() || level == null) {
                return null;
            }
            try {
                Entity e = BuiltInRegistries.ENTITY_TYPE.getOptional(parsed.get().type()).map(t -> t.create(level)).orElse(null);
                if (e instanceof LivingEntity living) {
                    java.util.function.Consumer<LivingEntity> variant = l -> {
                        CompoundTag tag = MimicVariants.tag(parsed.get().variant());
                        if (!tag.isEmpty()) {
                            l.load(tag);
                        }
                    };
                    variant.accept(living);
                    return living;
                }
            } catch (RuntimeException | LinkageError ignored) {
                // a creature that cannot be built has an empty tile
            }
            return null;
        });
    }

    private int viewportBottom() {
        return presetTop - 4;
    }

    private void renderTiles(GuiGraphics g, int mx, int my) {
        tiles = layoutTiles();
        int bottom = viewportBottom();
        g.enableScissor(contentX, gridTop, contentX + contentW, bottom);
        for (Tile t : tiles) {
            int x = t.x();
            int y = t.y() - (int) scroll;
            if (y + TILE_H < gridTop || y > bottom) {
                continue;
            }
            MimicryModel.Row row = shown(t);
            boolean hover = mx >= x && mx < x + TILE_W && my >= Math.max(y, gridTop) && my < Math.min(y + TILE_H, bottom);
            boolean current = row.state() == MimicryModel.State.CURRENT;
            g.fill(x, y, x + TILE_W, y + TILE_H, current ? 0xC0406040 : 0x90000000);
            if (hover) {
                g.fill(x, y, x + TILE_W, y + TILE_H, 0x30FFFFFF);
            }
            g.renderOutline(x, y, TILE_W, TILE_H, current ? 0xFF80E080 : 0xFF404040);
            LivingEntity e = entityFor(row);
            if (e != null) {
                float size = Math.max(0.3f, Math.max(e.getBbHeight(), e.getBbWidth()));
                g.enableScissor(Math.max(x, contentX), Math.max(y, gridTop), Math.min(x + TILE_W, contentX + contentW), Math.min(y + TILE_H, bottom));
                InventoryScreen.renderEntityInInventoryFollowsMouse(g, x, y + 2, x + TILE_W, y + 48, (int) (35 / size), 0.0625F, mx, my, e);
                g.disableScissor();
            }
            String name = font.plainSubstrByWidth(row.label(), TILE_W - 4);
            g.drawString(font, name, x + 2, y + 52, 0xFFFFFF, false);
            Component state = Component.translatable(OLD + "mimicry.state." + row.state().name().toLowerCase(Locale.ROOT), row.secondsLeft());
            g.drawString(font, font.plainSubstrByWidth(state.getString(), TILE_W - 4), x + 2, y + 63, row.state() == MimicryModel.State.AVAILABLE ? 0x80E080 : 0x999999, false);
            if (t.rows().size() > 1) {
                boolean overPalette = mx >= x + TILE_W - 12 && mx < x + TILE_W - 2 && my >= y + 2 && my < y + 12;
                g.fill(x + TILE_W - 12, y + 2, x + TILE_W - 2, y + 12, overPalette ? 0xFFB070D0 : 0xFF6040A0);
                g.drawString(font, "~", x + TILE_W - 9, y + 3, 0xFFFFFF, false);
            }
        }
        g.disableScissor();
        int total = tiles.isEmpty() ? 0 : tiles.get(tiles.size() - 1).y() + TILE_H - gridTop;
        if (total <= bottom - gridTop && scroll != 0) {
            scroll = 0;
        }
    }

    private boolean tileClick(double mx, double my) {
        if (tab() == null || tab().kind() != Kind.MIMICRY || my < gridTop || my >= viewportBottom()) {
            return false;
        }
        for (Tile t : tiles) {
            int x = t.x();
            int y = t.y() - (int) scroll;
            if (mx >= x && mx < x + TILE_W && my >= y && my < y + TILE_H) {
                if (t.rows().size() > 1 && mx >= x + TILE_W - 12 && my < y + 12) {
                    variantIndex.merge(t.type(), 1, Integer::sum);
                    return true;
                }
                MimicryModel.Row row = shown(t);
                if (row.state() == MimicryModel.State.AVAILABLE) {
                    MimicClientView.request(row.key());
                }
                return true;
            }
        }
        return false;
    }

    // ---- Presets -------------------------------------------------------------------------------------------------------------------------------

    private void buildPresets() {
        presetName = new EditBox(font, contentX, presetTop - 20, Math.min(contentW, 150), 16, Component.translatable(KEY + "preset.name"));
        presetName.setHint(Component.translatable(KEY + "preset.name"));
        presetName.setMaxLength(LookPreset.MAX_NAME);
        presetName.setValue(keptName);
        addRenderableWidget(presetName);
        PresetBook book = player() == null ? PresetBook.EMPTY : player().getData(AppearanceSaved.PRESETS);
        for (int i = 0; i < PresetBook.SLOTS; i++) {
            int slot = i;
            int y = presetTop + i * 22;
            LookPreset p = book.slot(i);
            Component name = p.isEmpty() ? Component.translatable(KEY + "preset.empty", i + 1) : Component.literal(p.name());
            drawers.add(() -> pendingGraphics.drawString(font, name, contentX, y + 6, p.isEmpty() ? 0x999999 : 0xFFFFFF, false));
            int bx = contentX + Math.max(110, Math.min(contentW - 190, 150));
            Button apply = Button.builder(Component.translatable(KEY + "preset.apply"), b -> send(new AppearanceNet.Preset(AppearanceNet.OP_APPLY, slot, ""))).bounds(bx, y, 56, 20).build();
            apply.active = !p.isEmpty();
            addRenderableWidget(apply);
            addRenderableWidget(Button.builder(Component.translatable(KEY + "preset.save"), b -> {
                send(new AppearanceNet.Preset(AppearanceNet.OP_SAVE, slot, presetName.getValue()));
                presetName.setValue("");
            }).bounds(bx + 58, y, 56, 20).build());
            Button clear = Button.builder(Component.translatable(KEY + "preset.clear"), b -> send(new AppearanceNet.Preset(AppearanceNet.OP_CLEAR, slot, ""))).bounds(bx + 116, y, 56, 20).build();
            clear.active = !p.isEmpty();
            addRenderableWidget(clear);
        }
    }

    // ---- Drawing -------------------------------------------------------------------------------------------------------------------------------

    private int lastPresetStamp = -1;

    @Override
    public void tick() {
        super.tick();
        // the server's answers (a preset saved, a form taken) arrive as synced data: rebuild when what the buttons say has changed
        LocalPlayer p = player();
        if (p != null) {
            int stamp = p.getData(AppearanceSaved.PRESETS).hashCode() * 31 + p.getData(AppearanceSaved.HIDDEN).hashCode() + FormClientView.get().hashCode() + MimicClientView.get().steady().hashCode();
            if (stamp != lastPresetStamp) {
                lastPresetStamp = stamp;
                if (!tabs.isEmpty() && !(tab() != null && tab().kind() == Kind.MIMICRY && search != null && search.isFocused())) {
                    rebuild();
                }
            }
        }
    }

    /** Nothing: Screen.render calls this again after our own panels are drawn, and a blur pass then blurs them too. The one dim is drawn in {@link #render}. */
    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderTransparentBackground(g);
        pendingGraphics = g;
        g.drawString(font, title, 8, 8, 0xFFFFFF, false);
        drawPreview(g, mx, my);
        super.render(g, mx, my, partial);
        drawers.forEach(Runnable::run);
        Tab t = tab();
        if (t == null) {
            g.drawString(font, Component.translatable(OLD + "no_forms"), contentX, 40, 0xBBBBBB, false);
        } else if (t.kind() == Kind.MIMICRY && search != null) {
            renderTiles(g, mx, my);
        }
    }

    private void drawPreview(GuiGraphics g, int mx, int my) {
        int top = 24;
        int bottom = height - 30;
        g.fill(previewX, top, previewX + previewW, bottom, 0x90000000);
        g.renderOutline(previewX, top, previewW, bottom - top, 0xFF404040);
        LocalPlayer p = player();
        Tab t = tab();
        if (p == null) {
            return;
        }
        if (t != null && t.kind() == Kind.WEREWOLF && !wolfPreviewLive(t.arg())) {
            var lines = font.split(Component.translatable(KEY + "wolf.no_preview"), previewW - 20);
            int y = top + 10;
            for (var l : lines) {
                g.drawString(font, l, previewX + 10, y, 0xBBBBBB, false);
                y += 10;
            }
            return;
        }
        LivingEntity shown = StudioHooks.bodyOf(p.getUUID()).orElse(p);
        float size = Math.max(0.5f, Math.max(shown.getBbHeight(), shown.getBbWidth()));
        int scale = Math.max(10, Math.min(120, (int) ((bottom - top - 24) / size)));
        g.enableScissor(previewX, top, previewX + previewW, bottom);
        drawEntity(g, previewX + previewW / 2, bottom - 12, scale, p);
        g.disableScissor();
        g.drawCenteredString(font, Component.translatable(KEY + "drag"), previewX + previewW / 2, bottom - 10, 0x888888);
    }

    /** The entity turned to the dragged angle, drawn through the ordinary renderer (so through {@code RenderPlayerEvent}, our body and our pieces). */
    private void drawEntity(GuiGraphics g, int x, int y, int scale, LivingEntity e) {
        float oBody = e.yBodyRot;
        float oYRot = e.getYRot();
        float oXRot = e.getXRot();
        float oHeadO = e.yHeadRotO;
        float oHead = e.yHeadRot;
        e.yBodyRot = 180.0F + yaw;
        e.setYRot(180.0F + yaw);
        e.setXRot(0.0F);
        e.yHeadRot = e.getYRot();
        e.yHeadRotO = e.getYRot();
        try {
            InventoryScreen.renderEntityInInventory(g, x, y, scale, new Vector3f(0.0F, e.getBbHeight() / 2.0F + 0.0625F, 0.0F), new Quaternionf().rotateZ((float) Math.PI), null, e);
        } finally {
            e.yBodyRot = oBody;
            e.setYRot(oYRot);
            e.setXRot(oXRot);
            e.yHeadRotO = oHeadO;
            e.yHeadRot = oHead;
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && tileClick(mx, my)) {
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (button == 0 && mx >= previewX && mx < previewX + previewW && my >= 24 && my < height - 30 && getFocused() == null) {
            yaw += (float) dx * 1.5f;
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (tab() != null && tab().kind() == Kind.MIMICRY && !tiles.isEmpty()) {
            int total = tiles.get(tiles.size() - 1).y() + TILE_H - gridTop;
            scroll = Math.max(0, Math.min(Math.max(0, total - (viewportBottom() - gridTop)), scroll - sy * 20));
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public void removed() {
        LocalPlayer p = player();
        if (p != null) {
            PreviewOverride.clear(p.getUUID());
        }
        tileEntities.clear();
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
