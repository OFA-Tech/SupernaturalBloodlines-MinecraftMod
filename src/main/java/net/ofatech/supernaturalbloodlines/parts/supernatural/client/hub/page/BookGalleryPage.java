package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import static net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryState.HUB;
import static net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryState.KEY;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubPageView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.shared.hub.HubLayout;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.LabelFit;

/**
 * The Appearance gallery in the Grimoire, as its Figma frame draws it: the left page holds the title, the saved look, the player in a large card beside the
 * Forms list and "Preview with", and under a rule Your Fit with dotted leaders; the right page holds the group tabs, the slot tabs, the slot's tiles with a
 * thumbnail each, the colour row and, pinned at the foot, the wax seal that applies the saved look beside "Save as a new look".
 */
public final class BookGalleryPage implements HubPageView {
    private final GalleryState st = GalleryState.get();

    @Override
    public void render(HubScreen.Frame f) {
        GalleryState.Ctx c = st.prepare(f);
        if (c == null) {
            f.begin(HubLayout.MAIN);
            f.end(f.region(HubLayout.MAIN).y());
            f.begin(HubLayout.SIDE);
            f.end(f.region(HubLayout.SIDE).y());
            return;
        }
        left(f, c);
        right(f, c);
        st.syncHover(c.p());
    }

    private boolean raceGallery() {
        return st.section == GalleryState.Section.GALLERY && st.group == GalleryModel.Group.RACE;
    }

    private void left(HubScreen.Frame f, GalleryState.Ctx c) {
        HubTheme t = f.theme();
        Rect r = f.region(HubLayout.MAIN);
        int x = r.x();
        int w = r.w();
        // the head (fixed: it does not scroll with the page):
        int y = r.y();
        int top = y;
        // the head: the title, the race and form, and at the right the saved look that is chosen
        Component title = Component.translatable(KEY + "title");
        Component name = st.lookName(c.p());
        Component sub = subtitle(f, c);
        int lookW = Math.max(f.font().width(name), f.font().width(lookLine(c)));
        // the saved look sits at the right of the title with its two lines only while the subtitle (which starts under the title) clears it; otherwise it takes its own line
        boolean lookBeside = f.font().width(sub) + lookW + 10 <= w;
        Rect sel;
        if (lookBeside) {
            y = PageKit.title(f, title, x, y, Math.max(40, w - lookW - 8), t.accent());
            sel = new Rect(r.right() - lookW - 2, top - 1, lookW + 4, 21);
            if (f.whole(sel.y(), sel.h())) {
                f.g.drawString(f.font(), name, r.right() - f.font().width(name), top, t.accent(), false);
                Component line = Component.literal(lookLine(c));
                f.g.drawString(f.font(), line, r.right() - f.font().width(line), top + 10, t.muted(), false);
            }
        } else {
            y = PageKit.title(f, title, x, y, w, t.accent());
            String line = LabelFit.cut(name.getString() + "  \u00b7  " + lookLine(c), w, f.font()::width);
            sel = new Rect(x - 2, y - 1, f.font().width(line) + 4, 11);
            if (f.whole(sel.y(), sel.h())) {
                f.g.drawString(f.font(), line, x, y, f.hovered(sel) ? t.ink() : t.accent(), false);
            }
            y += 11;
        }
        f.target("gallery:look", sel, List.of(Component.translatable(KEY + "look.next")), () -> st.cycleLook(1));
        if (f.focused("gallery:look")) {
            t.drawFocus(f.g, sel);
        }
        y = BookKit.small(f, sub, x, y, w, t.muted());
        t.drawRule(f.g, x, y + 2, w);
        y += 8;
        f.reserveTop(HubLayout.MAIN, y - r.y());
        y = f.begin(HubLayout.MAIN);

        boolean fit = raceGallery() && st.slot != null;
        int fitH = fit ? 11 + 12 * 4 + 22 : 18;
        int previewW = Math.max(72, Math.min(112, w * 46 / 100));
        boolean beside = w - previewW - 8 >= 76;
        int avail = r.bottom() - y - fitH - 14;
        int previewH = Math.max(72, Math.min(beside ? 150 : 100, avail));
        Rect box = new Rect(x, y, beside ? previewW : w, previewH);
        GalleryParts.preview(f, st, c, box, GalleryParts.cardInk(t), true);
        int fx = beside ? box.right() + 8 : x;
        int fw = beside ? r.right() - fx : w;
        int fy = beside ? y + 1 : box.bottom() + 5;
        fy = GalleryParts.caps(f, Component.translatable(KEY + "forms"), fx, fy, t.accent());
        fy = GalleryParts.formsList(f, st, c, fx + (beside ? 3 : 0), fy, fw - (beside ? 3 : 0), t.ink(), true);
        fy = GalleryParts.take(f, st, c, fx, fy + 3, fw);
        fy = GalleryParts.caps(f, Component.translatable(KEY + "preview_with"), fx, fy + 3, t.accent());
        fy = GalleryParts.checkRow(f, "gallery:armour", Component.translatable(KEY + "preview.armour.short"), st.armour, fx, fy, fw, t.ink(), () -> st.armour = !st.armour);
        if (r.h() >= 230) { // a small window keeps the room for Your Fit
            fy = PageKit.wrapped(f, Component.translatable(KEY + "seen.short"), fx, fy + 2, fw, t.muted());
        }
        y = Math.max(box.bottom(), fy) + 5;

        t.drawRule(f.g, x, y, w);
        y += 5;
        if (fit) {
            y = GalleryParts.caps(f, Component.translatable(KEY + "fit"), x, y, t.accent());
            y = GalleryParts.fit(f, st, c, x, y, w, t.ink(), true);
            y += 4;
        }
        Component reset = Component.translatable(KEY + "reset");
        if (fit) {
            BookKit.link(f, "gallery:reset", reset, x, y, List.of(reset), GalleryParts.reset(st));
        }
        Component back = f.screen().profile() != null ? Component.translatable(HUB + "back") : Component.translatable(KEY + "back");
        int bw = f.font().width(back);
        BookKit.link(f, "gallery:back", back, r.right() - bw, y, List.of(back), f.screen()::back);
        y += 14;
        f.end(y);
    }

    private static String lookLine(GalleryState.Ctx c) {
        return Component.translatable(KEY + "look", GalleryState.get().look + 1).getString() + " \u25BC";
    }

    private Component subtitle(HubScreen.Frame f, GalleryState.Ctx c) {
        Component formName = st.section == GalleryState.Section.GALLERY && st.group == GalleryModel.Group.RACE
                ? Component.translatable(HUB + (st.form == Form.HUMAN ? "form.human" : "form.true"))
                : c.forms().stream().filter(st::selected).findFirst().map(st::formLabel).orElse(Component.translatable(HUB + "form.human"));
        var races = f.view.races();
        return races.isEmpty() ? formName : Component.translatable(KEY + "line", PageKit.race(f.view, races.get(0)), formName);
    }

    /**
     * The right page: the group tabs, the slot tabs and the slot's title stay at the top, the wax seal and "Save as a new look" at the foot; only what is between them
     * (the tiles, the colour row and the description) scrolls, and the scroll bar covers just that.
     */
    private void right(HubScreen.Frame f, GalleryState.Ctx c) {
        HubTheme t = f.theme();
        Rect r = f.region(HubLayout.SIDE);
        f.reserve(HubLayout.SIDE, BookKit.SEAL + 4);
        int x = r.x();
        int w = r.w();
        if (c.forms().isEmpty()) {
            f.reserveTop(HubLayout.SIDE, 0);
            int y = f.begin(HubLayout.SIDE);
            y = PageKit.wrapped(f, Component.translatable(HUB + "no_forms"), x, y, w, t.muted());
            f.end(y);
            seal(f, r, c);
            return;
        }
        int top = r.y();
        top = GalleryParts.textTabs(f, GalleryParts.groupTabs(st, c), x, top, w, 16);
        if (raceGallery()) {
            top = GalleryParts.textTabs(f, GalleryParts.slotTabs(st, c), x, top, w, 10);
            top = GalleryParts.greyNote(f, c, x, top, w, t.muted());
            if (st.slot != null) {
                top = sectionTitle(f, GalleryParts.slotName(st.slot), Component.translatable(KEY + "variants", variants(c)), x, top + 1, w);
            }
        } else {
            top = otherTitle(f, x, top + 3, w);
            if (st.section == GalleryState.Section.GALLERY && st.group == GalleryModel.Group.VAMPIRISM) {
                top = GalleryParts.textTabs(f, GalleryParts.vampireTabs(st), x, top, w, 10);
            } else if (GalleryParts.wolfOpen(st)) {
                top = GalleryParts.wolfHeader(f, st, c, x, top, w);
            }
        }
        f.reserveTop(HubLayout.SIDE, top - r.y());
        int y = f.begin(HubLayout.SIDE);
        if (raceGallery()) {
            if (st.slot != null) {
                y = GalleryParts.tiles(f, st, c, x, y + 1, w, GalleryParts.columns(w));
                y = GalleryParts.colour(f, st, c, x, y + 2, w);
                y = BookKit.small(f, Component.literal(LabelFit.cut(describe(c).getString(), w, f.font()::width)), x, y + 2, w, t.ink());
            } else {
                y = PageKit.wrapped(f, Component.translatable(KEY + "nothing"), x, y + 3, w, t.muted());
            }
        } else {
            y = otherBody(f, c, x, y + 2, w);
        }
        f.end(y);
        seal(f, r, c);
    }
    private int variants(GalleryState.Ctx c) {
        return st.tiles(c).size();
    }

    private Component describe(GalleryState.Ctx c) {
        Component text = GalleryParts.describeText(st, c);
        return text.getString().isEmpty() ? GalleryParts.describeName(st, c) : Component.empty().append(GalleryParts.describeName(st, c)).append(": ").append(text);
    }

    /** The title of what the right page shows and, at its right, the count (or a short line). */
    private int sectionTitle(HubScreen.Frame f, Component title, Component right, int x, int y, int w) {
        HubTheme t = f.theme();
        int ry = y;
        int next = PageKit.title(f, title, x, y, Math.max(40, w - f.font().width(right) - 6), t.accent());
        if (f.whole(ry, 10)) {
            f.g.drawString(f.font(), right, x + w - f.font().width(right), ry + 4, t.muted(), false);
        }
        return next + 1;
    }

    /** The title of the Face fit, Mimicry, Vampirism or Werewolves section: it stays with the tabs. */
    private int otherTitle(HubScreen.Frame f, int x, int y, int w) {
        if (st.section == GalleryState.Section.FACE) {
            return sectionTitle(f, Component.translatable(GalleryState.STUDIO + "tab.face"), Component.empty(), x, y, w);
        }
        if (st.section == GalleryState.Section.MIMICRY) {
            return sectionTitle(f, Component.translatable(HUB + "mimicry.title"), Component.empty(), x, y, w);
        }
        if (st.group == GalleryModel.Group.VAMPIRISM) {
            return sectionTitle(f, Component.translatable(KEY + "group.vampirism"), Component.empty(), x, y, w);
        }
        return sectionTitle(f, st.formLabel(new GalleryModel.FormRow("", net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs.Kind.WEREWOLF, st.wolf)), Component.empty(), x, y, w);
    }

    private int otherBody(HubScreen.Frame f, GalleryState.Ctx c, int x, int y, int w) {
        HubTheme t = f.theme();
        if (st.section == GalleryState.Section.FACE) {
            return GalleryParts.face(f, c, x, y, w, t.ink(), t.muted(), true);
        }
        if (st.section == GalleryState.Section.MIMICRY) {
            return GalleryParts.mimicry(f, st, c, x, y, w, t.ink(), t.muted());
        }
        if (st.group == GalleryModel.Group.VAMPIRISM) {
            return GalleryParts.vampire(f, st, c, x, y + 1, w, GalleryParts.columns(w));
        }
        return GalleryParts.wolf(f, st, c, x, y + 1, w, GalleryParts.columns(w));
    }
    /** The wax seal that applies the saved look, pinned at the foot, with "Save as a new look" and how many of the ten are used beside it. */
    private void seal(HubScreen.Frame f, Rect r, GalleryState.Ctx c) {
        HubTheme t = f.theme();
        int sy = r.bottom() - BookKit.SEAL;
        boolean ready = !st.savedLook(c.p()).isEmpty();
        Component apply = Component.translatable(KEY + "apply");
        Rect seal = BookKit.seal(f, "gallery:apply", apply, ready, r.x(), sy, () -> st.applyLook(c.p()),
                List.of(apply, ready ? Component.translatable(KEY + "apply.tip", st.lookName(c.p())) : Component.translatable(KEY + "apply.empty")));
        int tx = seal.right() + 10;
        Component save = Component.translatable(KEY + "save");
        BookKit.link(f, "gallery:save", save, tx, sy + 12, List.of(save, Component.translatable(KEY + "save.tip")), () -> st.saveNew(c.p()));
        f.g.drawString(f.font(), Component.translatable(KEY + "saved_count", st.savedCount(c.p())), tx, sy + 26, t.muted(), false);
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
