package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.neoforge.network.PacketDistributor;
import net.ofatech.supernaturalbloodlines.core.appearance.LookPreset;
import net.ofatech.supernaturalbloodlines.core.appearance.PresetBook;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotCatalog;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotLooks;
import net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubPageView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubThemeViews;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.studio.AppearanceStudioScreen;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.studio.PreviewPane;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceNet;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.appearance.PreviewOverride;
import net.ofatech.supernaturalbloodlines.shared.appearance.StudioHooks;
import net.ofatech.supernaturalbloodlines.shared.hub.HubLayout;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.KitSprites;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.TextCache;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.client.UiKit;
import net.ofatech.supernaturalbloodlines.shared.hub.profile.AppearanceModel;
import net.ofatech.supernaturalbloodlines.shared.raceform.FormClientView;
import net.ofatech.supernaturalbloodlines.shared.raceform.FormStatePayload;

/**
 * The Appearance gallery, a route of the hub (opened from the Profile's Appearance button and the Mimicry key), drawn the same way in every theme: the left
 * column holds the form tabs, the preview of the player and the list of slots, the right column the variants of the chosen slot, its colour, fit and
 * armour setting, and the saved looks. Every change is a request to the server ({@link AppearanceNet}); the answers come back as the synced attachments, and
 * hovering a variant only previews it on the client ({@link PreviewOverride}). The tabs for the other forms (Face fit, Mimicry, Vampire, Werewolf) open the
 * Appearance Studio on that tab. Every decision is {@link GalleryModel}'s or the core's; this only draws and asks.
 */
public final class GalleryPanel implements HubPageView {
    static final String KEY = "supernaturalbloodlines.studio.gallery.";
    private static final String HUB = PageKit.HUB + "appearance.";
    private static final int PREVIEW_H = 84;
    private static final int ROW = 16;
    private static final int SWATCH = 11;
    private static final int OP_SAVE_NAME_MAX = LookPreset.MAX_NAME;

    /** What the preview is told, shared by the one view the themes use: the form it is drawn in and the tile under the pointer. */
    private static Form specForm;
    private static String hoverKey = "";

    private Form form;
    private Slot slot;
    private int look;
    private boolean armour = true;
    private float yaw = 20f;
    private Rect previewBox;
    private String hoverNow = "";

    /** Development only (the dev screenshots): the form tab and the first slot the gallery opens on. */
    public void select(Form f) {
        form = f;
        slot = null;
    }

    /** Takes the preview back to the player's real look: the route was left or the hub closed. */
    public static void release() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null && (specForm != null || !hoverKey.isEmpty())) {
            PreviewOverride.clear(p.getUUID());
        }
        specForm = null;
        hoverKey = "";
    }

    private static void send(CustomPacketPayload payload) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection != null && connection.hasChannel(payload.type())) {
            PacketDistributor.sendToServer(payload);
        }
    }

    private static Component slotName(Slot s) {
        return Component.translatable(KEY + "slot." + s.key());
    }

    private static Component pieceName(String piece) {
        return Component.translatableWithFallback("supernaturalbloodlines.raceform.piece." + piece, piece.replace('_', ' '));
    }

    private static Component tabLabel(StudioTabs.Tab t) {
        return switch (t.kind()) {
            case HUMAN -> Component.translatable(HUB + "form.human");
            case TRUE -> Component.translatable(HUB + "form.true");
            case WEREWOLF -> Component.translatable("supernaturalbloodlines.studio.tab.werewolf." + t.arg().toLowerCase(Locale.ROOT));
            case MIMICRY -> Component.translatable(HUB + "mimicry.title");
            case VAMPIRE -> Component.translatable("supernaturalbloodlines.studio.tab.vampire");
            case FACE -> Component.translatable("supernaturalbloodlines.studio.tab.face");
        };
    }

    private static Form formOf(StudioTabs.Kind kind) {
        return kind == StudioTabs.Kind.HUMAN ? Form.HUMAN : Form.TRUE;
    }

    @Override
    public void render(HubScreen.Frame f) {
        hoverNow = "";
        previewBox = null;
        LocalPlayer p = Minecraft.getInstance().player;
        HubTheme t = f.theme();
        Rect r = f.region(HubLayout.MAIN);
        int y = f.begin(HubLayout.MAIN);
        if (p == null) {
            f.end(y);
            f.begin(HubLayout.SIDE);
            f.end(f.region(HubLayout.SIDE).y());
            return;
        }
        FormStatePayload state = FormClientView.get();
        List<GalleryModel.TabRow> rows = GalleryModel.tabs(AppearanceStudioScreen.tabsFor(p));
        List<GalleryModel.TabRow> inGallery = rows.stream().filter(GalleryModel.TabRow::inGallery).toList();
        if (!inGallery.isEmpty() && inGallery.stream().noneMatch(row -> formOf(row.tab().kind()) == form)) {
            form = inGallery.stream().map(row -> formOf(row.tab().kind())).filter(state.current()::equals).findFirst().orElse(formOf(inGallery.get(0).tab().kind()));
        }
        boolean gallery = !inGallery.isEmpty();

        Component back = f.screen().profile() != null ? Component.translatable(HUB + "back")
                : Component.translatable(ProfilePage.KEY + "back", Component.translatable(f.screen().page().langKey()));
        Rect b = new Rect(r.x(), y, Math.min(r.w(), PageWidgets.widthOf(f.font(), back)), PageWidgets.H);
        PageWidgets.button(f, "stage:appearance:back", b, back, true, false, null, f.screen()::back);
        y = b.bottom() + 4;
        Component title = Component.translatable(KEY + "title");
        Component subtitle = gallery ? subtitle(f) : null;
        if (!(t instanceof HubThemeViews v && v.takesHead(title, subtitle))) {
            y = PageKit.title(f, title, r.x(), y, r.w(), t.accent());
            t.drawRule(f.g, r.x(), y + 2, r.w());
            y += 8;
            if (subtitle != null) {
                y = PageKit.wrapped(f, subtitle, r.x(), y, r.w(), t.muted()) + 2;
            }
        }
        if (!gallery) {
            y = PageKit.wrapped(f, Component.translatable(HUB + "no_forms"), r.x(), y, r.w(), t.muted()) + 2;
        }
        y = tabs(f, r, y, rows);
        Set<Slot> offered = Set.of();
        StudioHooks.RacePieces race = StudioHooks.racePieces();
        if (gallery) {
            offered = SlotLooks.offered(race.names(), Function.identity(), form == Form.HUMAN, race.humanBodied());
            List<Slot> slots = GalleryModel.slots(offered);
            if (slot == null || !slots.contains(slot)) {
                slot = slots.isEmpty() ? null : slots.get(0);
            }
            applyPreviewForm(p);
            y = take(f, r, y + 2, state);
            y = preview(f, r, y + 4, p);
            y = slotList(f, r, y + 4, p, slots);
        }
        f.end(y);
        PageWidgets.info(f, title, Component.translatable(KEY + "seen"));

        Rect s = f.region(HubLayout.SIDE);
        int sy = f.begin(HubLayout.SIDE);
        sy = gallery && slot != null ? side(f, s, sy, p, race) : sideEmpty(f, s, sy, gallery);
        f.end(sy);
        syncHover(p);
    }

    private Component subtitle(HubScreen.Frame f) {
        Component formName = Component.translatable(HUB + (form == Form.HUMAN ? "form.human" : "form.true"));
        var races = f.view.races();
        return races.isEmpty() ? formName : Component.translatable(KEY + "line", PageKit.race(f.view, races.get(0)), formName);
    }

    /** The form tabs as chips, wrapped to the column: the gallery's own two pick the form here, the others open the studio on their tab. */
    private int tabs(HubScreen.Frame f, Rect r, int y, List<GalleryModel.TabRow> rows) {
        int x = r.x();
        for (GalleryModel.TabRow row : rows) {
            Component label = tabLabel(row.tab());
            int w = Math.min(r.w(), f.font().width(label) + 12);
            if (x > r.x() && x + w > r.right()) {
                x = r.x();
                y += PageWidgets.H + 3;
            }
            Rect c = new Rect(x, y, w, PageWidgets.H);
            boolean on = row.inGallery() && formOf(row.tab().kind()) == form;
            boolean drawn = f.whole(c.y(), c.h());
            if (drawn) {
                int ink = BookKit.chip(f, c, on, f.hovered(c));
                String shown = TextCache.cut(f.font(), label.getString(), c.w() - 6, f.font()::width);
                f.g.drawString(f.font(), shown, c.x() + (c.w() - f.font().width(shown)) / 2, c.y() + (c.h() - 8) / 2, ink, false);
            }
            String id = "gallery:tab:" + row.key();
            Runnable open = row.inGallery() ? () -> form = formOf(row.tab().kind())
                    : () -> Minecraft.getInstance().setScreen(new AppearanceStudioScreen(Minecraft.getInstance().screen, row.tab()));
            f.target(id, c, List.of(label), open);
            if (drawn && f.focused(id)) {
                f.theme().drawFocus(f.g, c);
            }
            x += w + 3;
        }
        return y + PageWidgets.H + 2;
    }

    /** The preview is told which form to draw; only when it changes, because telling it settles the looks at once. */
    private void applyPreviewForm(LocalPlayer p) {
        if (specForm != form) {
            specForm = form;
            PreviewOverride.set(p.getUUID(), PreviewOverride.Spec.form(form));
        }
    }

    /** The way into a form that is not the one the player is in: the switch the old panel had, off with its reason when it cannot be taken now. */
    private int take(HubScreen.Frame f, Rect r, int y, FormStatePayload state) {
        AppearanceModel.Card card = AppearanceModel.cards(state, FormClientView.cooldownLeftTicks()).stream().filter(c -> c.form() == form).findFirst().orElse(null);
        if (card == null || card.state() == AppearanceModel.State.CURRENT) {
            return y;
        }
        boolean ready = card.state() == AppearanceModel.State.AVAILABLE;
        Component label = Component.translatable(HUB + "take");
        Rect btn = new Rect(r.x(), y, Math.min(r.w(), PageWidgets.widthOf(f.font(), label)), PageWidgets.H);
        PageWidgets.button(f, "gallery:take", btn, label, ready, ready, ready ? null : stateText(card), () -> FormClientView.requestSwitch(card.form()));
        return btn.bottom() + 2;
    }

    private static Component stateText(AppearanceModel.Card card) {
        return switch (card.state()) {
            case CURRENT -> Component.translatable(HUB + "state.current");
            case AVAILABLE -> Component.translatable(HUB + "state.available");
            case LOCKED -> Component.translatable(HUB + "state.locked");
            case COOLDOWN -> Component.translatable(HUB + "state.cooldown", card.secondsLeft());
            case MOON -> Component.translatable(HUB + "state.moon");
            case GOLEM -> Component.translatable(HUB + "state.golem");
        };
    }

    /** The player in a card, turned by dragging, and under it whether the armour is on the preview (it only changes the preview). */
    private int preview(HubScreen.Frame f, Rect r, int y, LocalPlayer p) {
        HubTheme t = f.theme();
        Rect box = new Rect(r.x(), y, r.w(), Math.max(56, Math.min(PREVIEW_H, r.h() / 3)));
        previewBox = box;
        if (f.whole(box.y(), box.h())) {
            BookKit.card(f, box, 0);
            PreviewPane.draw(f.g, box.x() + 2, box.y() + 2, box.right() - 2, box.bottom() - 2, yaw, p, armour);
        }
        y = box.bottom() + 3;
        Component label = Component.translatable(KEY + "preview.armour");
        int end = PageKit.wrapped(f, label, r.x(), y + 3, Math.max(20, r.w() - 40), t.ink());
        Rect toggle = PageWidgets.rightBox(r, y, 30);
        PageWidgets.toggle(f, "gallery:armour", toggle, armour, label, () -> armour = !armour);
        return Math.max(end + 1, y + PageWidgets.H + 2);
    }

    private int slotList(HubScreen.Frame f, Rect r, int y, LocalPlayer p, List<Slot> slots) {
        HubTheme t = f.theme();
        if (slots.isEmpty()) {
            return PageKit.wrapped(f, Component.translatable(KEY + "nothing"), r.x(), y, r.w(), t.muted());
        }
        int ink = UiKit.label(t, KitSprites.CARD);
        for (Slot s : slots) {
            SlotChoice c = p.getData(AppearanceSaved.LOOKS).of(form).of(s).cleaned(s);
            Rect row = new Rect(r.x(), y, r.w(), ROW);
            boolean on = s == slot;
            boolean drawn = f.whole(row.y(), row.h());
            Component value = valueText(c);
            if (drawn) {
                BookKit.card(f, row, on ? t.accent() : 0);
                f.g.drawString(f.font(), slotName(s), row.x() + 5, row.y() + (ROW - 8) / 2, ink, false);
                String shown = TextCache.cut(f.font(), value.getString(), Math.max(10, row.w() - f.font().width(slotName(s)) - 18), f.font()::width);
                f.g.drawString(f.font(), shown, row.right() - 5 - f.font().width(shown), row.y() + (ROW - 8) / 2, ink, false);
            }
            String id = "gallery:slot:" + s.key();
            f.target(id, row, List.of(slotName(s), value), () -> slot = s);
            if (drawn && f.focused(id)) {
                t.drawFocus(f.g, row);
            }
            y += ROW + 2;
        }
        return y;
    }

    private static Component valueText(SlotChoice c) {
        return switch (GalleryModel.valueLabel(c)) {
            case "piece" -> pieceName(c.pieces().orElseThrow().get(0));
            case "none" -> Component.translatable(KEY + "value.none");
            case "mixed" -> Component.translatable(KEY + "value.mixed");
            default -> Component.translatable(KEY + "value.race");
        };
    }

    private int sideEmpty(HubScreen.Frame f, Rect s, int y, boolean gallery) {
        return gallery ? PageKit.wrapped(f, Component.translatable(KEY + "nothing"), s.x(), y, s.w(), f.theme().muted()) : y;
    }

    // ---- the chosen slot -----------------------------------------------------------------------------------------------------------------------

    private int side(HubScreen.Frame f, Rect s, int y, LocalPlayer p, StudioHooks.RacePieces race) {
        HubTheme t = f.theme();
        SlotChoice cur = p.getData(AppearanceSaved.LOOKS).of(form).of(slot).cleaned(slot);
        List<String> raceIn = GalleryModel.raceInSlot(slot, race.names(), form == Form.HUMAN, race.humanBodied());
        List<SlotLooks.Tile> tiles = SlotLooks.tiles(slot, raceIn);

        y = PageKit.title(f, slotName(slot), s.x(), y, s.w(), t.accent());
        y = PageKit.wrapped(f, Component.translatable(KEY + "variants", tiles.size()), s.x(), y, s.w(), t.muted());
        t.drawRule(f.g, s.x(), y + 2, s.w());
        y += 8;
        y = tiles(f, s, y, tiles, cur);
        y = colour(f, s, y + 4, cur);
        y = fit(f, s, y + 4, cur);
        y = armourSetting(f, s, y + 4, cur);
        t.drawRule(f.g, s.x(), y + 2, s.w());
        y += 8;
        Component reset = Component.translatable(KEY + "reset");
        Rect rb = new Rect(s.x(), y, Math.min(s.w(), PageWidgets.widthOf(f.font(), reset)), PageWidgets.H);
        PageWidgets.button(f, "gallery:reset", rb, reset, true, false, null, () -> send(new AppearanceNet.Reset(form.key())));
        y = looks(f, s, rb.bottom() + 6, p);
        Rect pane = f.layout().chrome().detail();
        if (pane == null || pane.h() < 60) {
            y = PageKit.wrapped(f, Component.translatable(KEY + "seen"), s.x(), y + 4, s.w(), t.muted());
        }
        return y;
    }

    private static boolean chosen(SlotLooks.Tile tile, SlotChoice c) {
        return switch (tile.kind()) {
            case RACE -> c.pieces().isEmpty();
            case NONE -> c.pieces().filter(List::isEmpty).isPresent();
            case PIECE -> c.pieces().filter(l -> l.size() == 1 && l.get(0).equals(tile.piece())).isPresent();
        };
    }

    private int tiles(HubScreen.Frame f, Rect s, int y, List<SlotLooks.Tile> tiles, SlotChoice cur) {
        HubTheme t = f.theme();
        int ink = UiKit.label(t, KitSprites.CARD);
        int cols = s.w() >= 120 ? 2 : 1;
        int gap = 3;
        int w = (s.w() - (cols - 1) * gap) / cols;
        int n = 0;
        for (SlotLooks.Tile tile : tiles) {
            Rect tr = new Rect(s.x() + (n % cols) * (w + gap), y + (n / cols) * (ROW + gap), w, ROW);
            Component label = switch (tile.kind()) {
                case RACE -> Component.literal("* ").append(Component.translatable(KEY + "value.race"));
                case NONE -> Component.translatable(KEY + "value.none");
                case PIECE -> pieceName(tile.piece());
            };
            SlotChoice picked = SlotLooks.choiceFor(tile, cur);
            boolean drawn = f.whole(tr.y(), tr.h());
            if (drawn) {
                BookKit.card(f, tr, chosen(tile, cur) ? t.accent() : 0);
                String shown = TextCache.cut(f.font(), label.getString(), tr.w() - 8, f.font()::width);
                f.g.drawString(f.font(), shown, tr.x() + 4, tr.y() + (ROW - 8) / 2, ink, false);
            }
            String id = "gallery:tile:" + n;
            f.target(id, tr, List.of(label), () -> send(new AppearanceNet.Choose(form.key(), slot.key(), picked)));
            if (drawn && f.focused(id)) {
                t.drawFocus(f.g, tr);
            }
            if (f.hovered(tr) || f.focused(id)) {
                hoverNow = form.key() + ":" + slot.key() + ":" + tile.kind() + ":" + tile.piece();
                hoverChoice = picked;
            }
            n++;
        }
        return y + ((n + cols - 1) / cols) * (ROW + gap);
    }

    private SlotChoice hoverChoice = SlotChoice.DEFAULT;

    /** The tile under the pointer (or focused) is shown on the preview; nothing is sent. Only a change of tile tells the preview. */
    private void syncHover(LocalPlayer p) {
        if (hoverNow.isEmpty()) {
            if (!hoverKey.isEmpty()) {
                PreviewOverride.clearHover(p.getUUID());
                hoverKey = "";
            }
        } else if (!hoverNow.equals(hoverKey)) {
            hoverKey = hoverNow;
            PreviewOverride.hover(p.getUUID(), form, slot, hoverChoice);
        }
    }

    private static SlotChoice with(SlotChoice c, int tint, int up, int forward, int size, boolean hide) {
        return new SlotChoice(c.pieces(), tint, up, forward, size, hide);
    }

    private int colour(HubScreen.Frame f, Rect s, int y, SlotChoice cur) {
        HubTheme t = f.theme();
        y = PageKit.wrapped(f, Component.translatable(KEY + "colour"), s.x(), y, s.w(), t.accent());
        int perRow = Math.max(1, (s.w() + 2) / (SWATCH + 2));
        List<Integer> palette = SlotCatalog.PALETTE;
        for (int i = 0; i < palette.size(); i++) {
            Rect sw = new Rect(s.x() + (i % perRow) * (SWATCH + 2), y + 1 + (i / perRow) * (SWATCH + 2), SWATCH, SWATCH);
            boolean drawn = f.whole(sw.y(), sw.h());
            int rgb = palette.get(i);
            if (drawn) {
                f.g.fill(sw.x(), sw.y(), sw.right(), sw.bottom(), 0xFF000000 | rgb);
                f.g.renderOutline(sw.x(), sw.y(), sw.w(), sw.h(), cur.tint() == i || f.hovered(sw) ? t.accent() : t.muted());
                if (cur.tint() == i) {
                    f.g.renderOutline(sw.x() - 1, sw.y() - 1, sw.w() + 2, sw.h() + 2, t.accent());
                }
            }
            int index = i;
            String id = "gallery:swatch:" + i;
            f.target(id, sw, List.of(Component.translatable(KEY + "colour"), Component.literal(String.format("#%06X", rgb))),
                    () -> send(new AppearanceNet.Choose(form.key(), slot.key(), with(cur, index, cur.up(), cur.forward(), cur.size(), cur.hideArmour()))));
            if (drawn && f.focused(id)) {
                t.drawFocus(f.g, sw);
            }
        }
        y += 1 + ((palette.size() + perRow - 1) / perRow) * (SWATCH + 2) + 1;
        Component own = Component.translatable(KEY + "colour.own");
        Rect ob = new Rect(s.x(), y, Math.min(s.w(), PageWidgets.widthOf(f.font(), own)), PageWidgets.H);
        PageWidgets.button(f, "gallery:swatch:own", ob, own, true, cur.tint() < 0, null,
                () -> send(new AppearanceNet.Choose(form.key(), slot.key(), with(cur, -1, cur.up(), cur.forward(), cur.size(), cur.hideArmour()))));
        return ob.bottom() + 2;
    }

    private int fit(HubScreen.Frame f, Rect s, int y, SlotChoice cur) {
        HubTheme t = f.theme();
        y = PageKit.wrapped(f, Component.translatable(KEY + "fit"), s.x(), y, s.w(), t.accent());
        y = stepRow(f, s, y + 1, "up", cur.up(), Integer.toString(cur.up()), -SlotChoice.MAX_SHIFT, SlotChoice.MAX_SHIFT, 1,
                v -> with(cur, cur.tint(), v, cur.forward(), cur.size(), cur.hideArmour()));
        y = stepRow(f, s, y, "forward", cur.forward(), Integer.toString(cur.forward()), -SlotChoice.MAX_SHIFT, SlotChoice.MAX_SHIFT, 1,
                v -> with(cur, cur.tint(), cur.up(), v, cur.size(), cur.hideArmour()));
        return stepRow(f, s, y, "size", cur.size(), cur.size() + "%", SlotChoice.MIN_SIZE, SlotChoice.MAX_SIZE, 10,
                v -> with(cur, cur.tint(), cur.up(), cur.forward(), v, cur.hideArmour()));
    }

    /** A label on the left, a number between two small buttons on the right. */
    private int stepRow(HubScreen.Frame f, Rect s, int y, String name, int value, String shown, int min, int max, int step, Function<Integer, SlotChoice> make) {
        HubTheme t = f.theme();
        Component label = Component.translatable(KEY + "fit." + name);
        int bw = 14;
        Rect plus = PageWidgets.rightBox(s, y, bw);
        int valueW = 34;
        Rect minus = new Rect(plus.x() - valueW - bw - 2, y, bw, PageWidgets.H);
        if (f.whole(y, PageWidgets.H)) {
            f.g.drawString(f.font(), TextCache.cut(f.font(), label.getString(), Math.max(10, minus.x() - s.x() - 2), f.font()::width), s.x(), y + 3, t.ink(), false);
            f.g.drawString(f.font(), shown, minus.right() + 1 + (valueW - f.font().width(shown)) / 2, y + 3, t.ink(), false);
        }
        PageWidgets.stepper(f, "gallery:fit:" + name + ":less", minus, Component.literal("-"), value > min, Component.translatable(KEY + "fit.less", label),
                () -> send(new AppearanceNet.Choose(form.key(), slot.key(), make.apply(Math.max(min, value - step)))));
        PageWidgets.stepper(f, "gallery:fit:" + name + ":more", plus, Component.literal("+"), value < max, Component.translatable(KEY + "fit.more", label),
                () -> send(new AppearanceNet.Choose(form.key(), slot.key(), make.apply(Math.min(max, value + step)))));
        return y + PageWidgets.H + 2;
    }

    /** "Hide the helmet under it" where the slot sits on a piece of armour. */
    private int armourSetting(HubScreen.Frame f, Rect s, int y, SlotChoice cur) {
        Optional<EquipmentSlot> armourSlot = slot.armour();
        if (armourSlot.isEmpty()) {
            return y;
        }
        Component label = Component.translatable(KEY + "hide." + switch (armourSlot.get()) {
            case HEAD -> "head";
            case CHEST -> "chest";
            default -> "legs";
        });
        int end = PageKit.wrapped(f, label, s.x(), y + 3, Math.max(20, s.w() - 40), f.theme().ink());
        Rect toggle = PageWidgets.rightBox(s, y, 30);
        PageWidgets.toggle(f, "gallery:hide", toggle, cur.hideArmour(), label,
                () -> send(new AppearanceNet.Choose(form.key(), slot.key(), with(cur, cur.tint(), cur.up(), cur.forward(), cur.size(), !cur.hideArmour()))));
        return Math.max(end + 1, toggle.bottom() + 2);
    }

    /** The saved looks: which of the ten is chosen, what is in it, and saving the player's look as it is now into it or applying it. */
    private int looks(HubScreen.Frame f, Rect s, int y, LocalPlayer p) {
        HubTheme t = f.theme();
        PresetBook book = p.getData(AppearanceSaved.PRESETS);
        look = Math.max(0, Math.min(PresetBook.SLOTS - 1, look));
        LookPreset saved = book.slot(look);
        Component label = Component.translatable(KEY + "look", look + 1);
        int bw = 14;
        Rect next = PageWidgets.rightBox(s, y, bw);
        Rect prev = new Rect(next.x() - bw - 2, y, bw, PageWidgets.H);
        if (f.whole(y, PageWidgets.H)) {
            f.g.drawString(f.font(), TextCache.cut(f.font(), label.getString(), Math.max(10, prev.x() - s.x() - 2), f.font()::width), s.x(), y + 3, t.ink(), false);
        }
        PageWidgets.stepper(f, "gallery:look:prev", prev, Component.literal("<"), true, Component.translatable(KEY + "look.prev"), () -> look = Math.floorMod(look - 1, PresetBook.SLOTS));
        PageWidgets.stepper(f, "gallery:look:next", next, Component.literal(">"), true, Component.translatable(KEY + "look.next"), () -> look = Math.floorMod(look + 1, PresetBook.SLOTS));
        y += PageWidgets.H + 1;
        y = PageKit.wrapped(f, saved.isEmpty() ? Component.translatable(KEY + "look.empty") : Component.literal(saved.name()), s.x(), y, s.w(), t.muted());
        int slotIndex = look;
        String name = saved.isEmpty() ? Component.translatable(KEY + "look.name", look + 1).getString() : saved.name();
        Component save = Component.translatable(KEY + "save");
        Component apply = Component.translatable(KEY + "apply");
        int sw = PageWidgets.widthOf(f.font(), save);
        int aw = PageWidgets.widthOf(f.font(), apply);
        boolean sideBySide = sw + aw + 4 <= s.w();
        Rect sb = new Rect(s.x(), y + 2, Math.min(s.w(), sw), PageWidgets.H);
        PageWidgets.button(f, "gallery:save", sb, save, true, false, null,
                () -> send(new AppearanceNet.Preset(AppearanceNet.OP_SAVE, slotIndex, name.length() > OP_SAVE_NAME_MAX ? name.substring(0, OP_SAVE_NAME_MAX) : name)));
        Rect ab = sideBySide ? new Rect(sb.right() + 4, sb.y(), aw, PageWidgets.H) : new Rect(s.x(), sb.bottom() + 2, Math.min(s.w(), aw), PageWidgets.H);
        PageWidgets.button(f, "gallery:apply", ab, apply, !saved.isEmpty(), !saved.isEmpty(), null, () -> send(new AppearanceNet.Preset(AppearanceNet.OP_APPLY, slotIndex, "")));
        return ab.bottom() + 2;
    }

    // ---- the preview's own mouse ---------------------------------------------------------------------------------------------------------------

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, double dx, double dy, int button) {
        if (button == 0 && previewBox != null && previewBox.contains(mouseX, mouseY)) {
            yaw += (float) dx * 1.5f;
            return true;
        }
        return false;
    }
}
