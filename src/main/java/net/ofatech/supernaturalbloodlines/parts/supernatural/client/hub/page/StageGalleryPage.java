package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import static net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryState.HUB;
import static net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryState.KEY;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotLooks;
import net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubPageView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.KitSprites.Part;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.LabelFit;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.client.KitDraw;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.client.UiKit;

/**
 * The Appearance gallery in the Blood Moon, as its Figma frame draws it: the forms as pills over the stage, a left card with the list of what can be changed
 * (slots, Vampirism, Werewolves) and Your Fit, the player standing in front of the moon in the middle, a right card with the slot's tiles (two to a row, a
 * thumbnail each) and the colour row, with one compact row at its foot holding "Apply", "Save as a new look" and the saved count (no floating bar: the cards and
 * the stage reach the foot of the screen).
 */
public final class StageGalleryPage implements HubPageView {
    /** The name of the left card column, {@code BloodMoonLayout.LEFT}. */
    private static final String LEFT = "left";
    private static final String RIGHT = "rightTall";
    private static final String MOON = "moon";
    private static final String HEAD = "head";
    private final GalleryState st = GalleryState.get();

    @Override
    public void render(HubScreen.Frame f) {
        GalleryState.Ctx c = st.prepare(f);
        HubTheme t = f.theme();
        Component title = Component.translatable(KEY + "title");
        if (c == null) {
            BookKit.moonHead(f, title, null);
            return;
        }
        var races = f.view.races();
        Component form = c.forms().stream().filter(st::selected).findFirst().map(st::formLabel).orElse(Component.translatable(HUB + "form.human"));
        String lineKey = f.region(HEAD).w() >= 400 ? "line.seen" : "line";
        BookKit.moonHead(f, title, races.isEmpty() ? form : Component.translatable(KEY + lineKey, PageKit.race(f.view, races.get(0)), form));
        lookSelector(f, c);

        Rect lc = f.region(LEFT).inset(-5);
        Rect rc = f.region(RIGHT).inset(-5);
        UiKit.draw(f.g, t, Part.PANEL, lc);
        UiKit.draw(f.g, t, Part.PANEL, rc);
        Rect stage = f.region(MOON);
        int midX = lc.right() + 6;
        int midW = rc.x() - 6 - midX;
        int below = pills(f, c, midX, stage.y() + 2, midW) + 4;
        middle(f, c, new Rect(midX, below, midW, stage.bottom() - below));
        leftCard(f, c);
        rightCard(f, c);
        st.syncHover(c.p());
    }

    private void lookSelector(HubScreen.Frame f, GalleryState.Ctx c) {
        HubTheme t = f.theme();
        Rect h = f.region(HEAD);
        Component name = st.lookName(c.p());
        Component text = Component.translatable(KEY + "look.line", name, st.look + 1);
        if (f.font().width(text) + 10 > h.w() / 2) {
            // too narrow for the name: only the number, the name is in the tooltip
            text = Component.literal((st.look + 1) + "/10 \u25BC");
        }
        int w = f.font().width(text) + 10;
        Rect sel = new Rect(h.right() - w, h.y(), w, 12);
        f.g.drawString(f.font(), text, sel.x() + 2, sel.y() + 3, f.hovered(sel) ? t.ink() : t.accent(), false);
        f.target("gallery:look", sel, List.of(Component.translatable(KEY + "look.next"), name), () -> st.cycleLook(1));
        if (f.focused("gallery:look")) {
            t.drawFocus(f.g, sel);
        }
    }

    /** The forms as pills across the middle, wrapped to its width (the value after the name when everything fits with it). Returns the y under them. */
    private int pills(HubScreen.Frame f, GalleryState.Ctx c, int x, int y, int w) {
        HubTheme t = f.theme();
        List<String> labels = new ArrayList<>();
        int n = c.forms().size();
        String[] names = new String[n];
        String[] values = new String[n];
        int[] full = new int[n];
        int[] min = new int[n];
        for (int k = 0; k < n; k++) {
            names[k] = st.formLabel(c.forms().get(k)).getString();
            values[k] = st.formValue(c, c.forms().get(k)).getString();
            full[k] = Math.min(w, f.font().width(GalleryParts.tabText(f.font(), names[k], values[k], Integer.MAX_VALUE)) + 14);
            min[k] = Math.min(full[k], f.font().width(names[k]) + 14);
        }
        // one centred row when the values can be shortened (cut with an ellipsis) to make it fit; else the values go and the pills wrap
        int[] fit = LabelFit.fitRow(full, min, w, 4);
        if (fit != null) {
            int rowW = java.util.Arrays.stream(fit).sum() + 4 * (n - 1);
            int cx = x + Math.max(0, (w - rowW) / 2);
            for (int k = 0; k < n; k++) {
                String label = GalleryParts.tabText(f.font(), names[k], values[k], fit[k] - 14);
                pill(f, t, c, k, new Rect(cx, y, fit[k], 14), label);
                cx += fit[k] + 4;
            }
            return y + 17;
        }
        for (boolean withValue : new boolean[] {true, false}) {
            labels.clear();
            int total = 0;
            for (GalleryModel.FormRow row : c.forms()) {
                Component value = st.formValue(c, row);
                String label = st.formLabel(row).getString() + (!withValue || value.getString().isEmpty() ? "" : " \u00b7 " + value.getString());
                labels.add(label);
                total += f.font().width(label) + 18;
            }
            if (total <= w) {
                break;
            }
        }
        int i = 0;
        while (i < labels.size()) {
            int j = i;
            int rowW = 0;
            while (j < labels.size() && (j == i || rowW + f.font().width(labels.get(j)) + 18 <= w)) {
                rowW += f.font().width(labels.get(j)) + 18;
                j++;
            }
            int cx = x + Math.max(0, (w - rowW + 4) / 2);
            for (int k = i; k < j; k++) {
                String label = labels.get(k);
                int pw = Math.min(w, f.font().width(label) + 14);
                pill(f, t, c, k, new Rect(cx, y, pw, 14), label);
                cx += pw + 4;
            }
            y += 17;
            i = j;
        }
        return y;
    }

    private void pill(HubScreen.Frame f, HubTheme t, GalleryState.Ctx c, int k, Rect pill, String label) {
        int ink = BookKit.chip(f, pill, st.selected(c.forms().get(k)), f.hovered(pill));
        String shown = LabelFit.cut(label, pill.w() - 6, f.font()::width);
        f.g.drawString(f.font(), shown, pill.x() + (pill.w() - f.font().width(shown)) / 2, pill.y() + 3, ink, false);
        GalleryModel.FormRow row = c.forms().get(k);
        String id = "gallery:form:" + row.key();
        f.target(id, pill, List.of(st.formLabel(row)), () -> st.pick(row));
        if (f.focused(id)) {
            t.drawFocus(f.g, pill);
        }
    }

    /** The player in front of a moon: a soft disc and the ring of ticks in the theme's accent, then the live model. */
    private void middle(HubScreen.Frame f, GalleryState.Ctx c, Rect mid) {
        HubTheme t = f.theme();
        int cx = mid.x() + mid.w() / 2;
        int cy = mid.y() + mid.h() / 2 - 4;
        int radius = Math.max(16, Math.min(mid.w(), mid.h()) * 36 / 100);
        int disc = (t.accent() & 0xFFFFFF) | 0x38000000;
        KitDraw.batch(f.g, () -> {
            for (int dy = -radius; dy <= radius; dy++) {
                int half = (int) Math.sqrt((double) radius * radius - dy * dy);
                f.g.fill(cx - half, cy + dy, cx + half, cy + dy + 1, disc);
            }
        });
        KitDraw.tickRing(f.g, cx, cy, radius + 8, 48, 1f, t.accent(), t.muted());
        Rect box = new Rect(mid.x(), mid.y(), mid.w(), mid.h() - 4);
        GalleryParts.preview(f, st, c, box, t.muted(), false);
    }

    private void leftCard(HubScreen.Frame f, GalleryState.Ctx c) {
        HubTheme t = f.theme();
        Rect r = f.region(LEFT);
        int y = f.begin(LEFT);
        int ink = t.ink();
        y = GalleryParts.greyNote(f, c, r.x(), y, r.w(), t.muted());
        y = GalleryParts.optionList(f, st, c, r.x(), y, r.w(), ink, t.muted());
        boolean fit = st.section == GalleryState.Section.GALLERY && st.group == GalleryModel.Group.RACE && st.slot != null;
        if (fit) {
            y = GalleryParts.caps(f, Component.translatable(KEY + "fit"), r.x(), y + 2, t.muted());
            y = GalleryParts.fit(f, st, c, r.x(), y, r.w(), ink, false);
            Component reset = Component.translatable(KEY + "reset");
            BookKit.link(f, "gallery:reset", reset, r.x(), y + 3, List.of(reset), GalleryParts.reset(st));
            y += 16;
        }
        Component back = f.screen().profile() != null ? Component.translatable(HUB + "back") : Component.translatable(KEY + "back");
        BookKit.link(f, "gallery:back", back, r.x(), y + 2, List.of(back), f.screen()::back);
        f.end(y + 16);
    }

    /** The right card: its title (and Vampirism's tabs) stay at the top; the tiles, the colour and the rest scroll under it. */
    private void rightCard(HubScreen.Frame f, GalleryState.Ctx c) {
        HubTheme t = f.theme();
        Rect r = f.region(RIGHT);
        int x = r.x();
        int w = r.w();
        boolean tiles = st.section == GalleryState.Section.GALLERY && st.group == GalleryModel.Group.RACE && st.slot != null;
        f.reserve(RIGHT, PageWidgets.H + 4);
        int top = r.y();
        if (st.section == GalleryState.Section.FACE) {
            top = title(f, Component.translatable(GalleryState.STUDIO + "tab.face"), Component.empty(), x, top, w);
        } else if (st.section == GalleryState.Section.MIMICRY) {
            top = title(f, Component.translatable(HUB + "mimicry.title"), Component.empty(), x, top, w);
        } else if (st.group == GalleryModel.Group.WEREWOLVES) {
            top = title(f, st.formLabel(new GalleryModel.FormRow("", StudioTabs.Kind.WEREWOLF, st.wolf)), Component.empty(), x, top, w);
            top = GalleryParts.wolfHeader(f, st, c, x, top, w);
        } else if (tiles) {
            // the slot's name is in its icon's tooltip and the search's hint; the count is beside the search
            GalleryParts.search(f, st, c, new Rect(x, top, w, PageWidgets.H));
            top += PageWidgets.H + 3;
        }
        f.reserveTop(RIGHT, top - r.y());
        int y = f.begin(RIGHT);
        if (st.section == GalleryState.Section.FACE) {
            y = GalleryParts.face(f, c, x, y, w, t.ink(), t.muted(), false);
        } else if (st.section == GalleryState.Section.MIMICRY) {
            y = GalleryParts.mimicry(f, st, c, x, y, w, t.ink(), t.muted());
        } else if (st.group == GalleryModel.Group.WEREWOLVES) {
            y = GalleryParts.wolf(f, st, c, x, y + 1, w, w >= 100 ? 2 : 1);
        } else if (st.slot == null) {
            y = PageKit.wrapped(f, Component.translatable(KEY + "nothing"), x, y, w, t.muted());
        } else {
            y = GalleryParts.tiles(f, st, c, x, y + 1, w, w >= 100 ? 2 : 1);
            y = GalleryParts.colour(f, st, c, x, y + 2, w);
            y = GalleryParts.glow(f, st, c, x, y + 2, w);
        }
        f.end(y);
        GalleryParts.footer(f, st, c, x, r.bottom() - PageWidgets.H, w);
    }
    private int title(HubScreen.Frame f, Component title, Component right, int x, int y, int w) {
        HubTheme t = f.theme();
        int next = PageKit.title(f, title, x, y, Math.max(40, w - f.font().width(right) - 6), t.ink());
        if (f.whole(y, 10)) {
            f.g.drawString(f.font(), right, x + w - f.font().width(right), y + 4, t.muted(), false);
        }
        return next + 2;
    }

    @Override
    public boolean typing() {
        return st.searching;
    }

    @Override
    public boolean keyPressed(int key, int modifiers) {
        return GalleryParts.searchKey(st, key);
    }

    @Override
    public boolean charTyped(char ch, int modifiers) {
        return GalleryParts.searchChar(st, ch);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, double dx, double dy, int button) {
        return button == 0 && st.dragPreview(mouseX, mouseY, dx);
    }
}
