package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import static net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryState.HUB;
import static net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryState.KEY;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotLooks;
import net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubPageView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubThemeViews;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.LabelFit;

/**
 * The Appearance gallery in the Tensura status window, as its Figma frame draws it: the forms as tabs across the stage, the player in a framed card at the left with
 * the list of what can be changed under it, the slot's tiles (a thumbnail each) filling the middle, and the info pane at the right with the slot, where it
 * comes from, Your Fit, the colour and the two buttons at the foot. The window's title bar says "Status · Appearance" (the theme draws it from the title this
 * page gives).
 */
public final class TensuraGalleryPage implements HubPageView {
    private static final String FULL = "full";
    private final GalleryState st = GalleryState.get();
    private int listH;
    private int gridH;

    @Override
    public void render(HubScreen.Frame f) {
        GalleryState.Ctx c = st.prepare(f);
        HubTheme t = f.theme();
        Component title = Component.translatable(KEY + "title");
        if (t instanceof HubThemeViews v) {
            var races = f.view.races();
            Component form = c == null ? null : c.forms().stream().filter(st::selected).findFirst().map(st::formLabel).orElse(null);
            v.takesHead(title, form == null ? null : races.isEmpty() ? form : Component.translatable(KEY + "line", PageKit.race(f.view, races.get(0)), form));
            v.takesPane();
        }
        Rect r = f.region(FULL);
        if (c == null) {
            f.end(f.begin(FULL));
            return;
        }
        int x = r.x();
        int w = r.w();
        // the form tabs and the title of what is open stay at the top; the preview, the list and the tiles scroll under them
        int y = tabs(f, c, x, r.y(), w);
        int leftW = Math.max(96, Math.min(190, w * 40 / 100));
        int gx = x + leftW + 8;
        int gw = r.right() - gx;
        int headBottom = head(f, c, gx + 6, y + 2, gw - 12);
        f.reserveTop(FULL, headBottom - r.y());
        y = f.begin(FULL);
        int left = left(f, c, x, y + 2, leftW, r);
        int right = right(f, c, gx, y + 2, gw, left - 16);
        f.end(Math.max(left, right));
        pane(f, c);
        st.syncHover(c.p());
    }

    /** The forms as tabs across the top of the stage; the chosen one lit. */
    private int tabs(HubScreen.Frame f, GalleryState.Ctx c, int x, int y, int w) {
        int cx = x;
        for (GalleryModel.FormRow row : c.forms()) {
            Component value = st.formValue(c, row);
            String label = st.formLabel(row).getString() + (value.getString().isEmpty() || w < 300 ? "" : " \u00b7 " + value.getString());
            int tw = Math.min(w, f.font().width(label) + 14);
            if (cx > x && cx + tw > x + w) {
                cx = x;
                y += PageWidgets.H + 3;
            }
            Rect chip = new Rect(cx, y, tw, PageWidgets.H);
            boolean on = st.selected(row);
            if (f.whole(chip.y(), chip.h())) {
                int ink = BookKit.chip(f, chip, on, f.hovered(chip));
                String shown = LabelFit.cut(label, tw - 6, f.font()::width);
                f.g.drawString(f.font(), shown, chip.x() + (tw - f.font().width(shown)) / 2, chip.y() + 3, ink, false);
            }
            String id = "gallery:form:" + row.key();
            f.target(id, chip, List.of(st.formLabel(row)), () -> st.pick(row));
            if (f.focused(id)) {
                f.theme().drawFocus(f.g, chip);
            }
            cx += tw + 4;
        }
        return y + PageWidgets.H + 3;
    }

    /** The preview card and, under it, the list of what can be changed in a card of its own. */
    private int left(HubScreen.Frame f, GalleryState.Ctx c, int x, int y, int w, Rect region) {
        HubTheme t = f.theme();
        int ph = Math.max(80, Math.min(w * 72 / 100, Math.min(140, region.h() * 34 / 100)));
        Rect box = new Rect(x, y, w, ph);
        GalleryParts.preview(f, st, c, box, GalleryParts.cardInk(t), true);
        int ly = GalleryParts.take(f, st, c, x, box.bottom() + 4, w);
        int top = ly;
        // the card behind the list is as tall as the list was last frame (it is not known before the rows are laid out)
        if (listH > 0) {
            BookKit.card(f, new Rect(x, top, w, listH), 0);
        }
        ly = GalleryParts.greyNote(f, c, x + 4, ly + 4, w - 8, t.muted());
        ly = GalleryParts.optionList(f, st, c, x + 4, ly + 2, w - 8, t.ink(), t.muted());
        listH = ly - top + 2;
        Component back = f.screen().profile() != null ? Component.translatable(HUB + "back") : Component.translatable(KEY + "back");
        BookKit.link(f, "gallery:back", back, x + 2, ly + 4, List.of(back), f.screen()::back);
        return ly + 18;
    }

    /** The title of what is open (the slot and its count, Vampirism's tabs): fixed above the card. Returns the y under it. */
    private int head(HubScreen.Frame f, GalleryState.Ctx c, int ix, int y, int iw) {
        if (st.section == GalleryState.Section.FACE) {
            return headLine(f, Component.translatable(GalleryState.STUDIO + "tab.face"), Component.empty(), ix, y, iw);
        }
        if (st.section == GalleryState.Section.MIMICRY) {
            return headLine(f, Component.translatable(HUB + "mimicry.title"), Component.empty(), ix, y, iw);
        }
        if (st.group == GalleryModel.Group.VAMPIRISM) {
            y = headLine(f, Component.translatable(KEY + "group.vampirism"), Component.empty(), ix, y, iw);
            return GalleryParts.textTabs(f, GalleryParts.vampireTabs(st), ix, y, iw, 10) + 2;
        }
        if (st.group == GalleryModel.Group.WEREWOLVES) {
            y = headLine(f, st.formLabel(new GalleryModel.FormRow("", StudioTabs.Kind.WEREWOLF, st.wolf)), Component.empty(), ix, y, iw);
            return GalleryParts.wolfHeader(f, st, c, ix, y, iw) + 2;
        }
        if (st.slot == null) {
            return y;
        }
        return headLine(f, GalleryParts.slotName(st.slot), GalleryParts.variantCount(st.tiles(c).size()), ix, y, iw);
    }

    /** The middle of the stage: the tiles of the slot (or the section that is open) in a card, and a line of tip under them. */
    private int right(HubScreen.Frame f, GalleryState.Ctx c, int x, int y, int w, int minBottom) {
        HubTheme t = f.theme();
        int top = y;
        int ix = x + 6;
        int iw = w - 12;
        if (gridH > 0) {
            BookKit.card(f, new Rect(x, top, w, gridH), 0);
        }
        y += 6;
        if (st.section == GalleryState.Section.FACE) {
            y = GalleryParts.face(f, c, ix, y, iw, t.ink(), t.muted(), false);
        } else if (st.section == GalleryState.Section.MIMICRY) {
            y = GalleryParts.mimicry(f, st, c, ix, y, iw, t.ink(), t.muted());
        } else if (st.group == GalleryModel.Group.VAMPIRISM) {
            y = GalleryParts.vampire(f, st, c, ix, y + 1, iw, GalleryParts.columns(iw));
        } else if (st.group == GalleryModel.Group.WEREWOLVES) {
            y = GalleryParts.wolf(f, st, c, ix, y + 1, iw, GalleryParts.columns(iw));
        } else if (st.slot == null) {
            y = PageKit.wrapped(f, Component.translatable(KEY + "nothing"), ix, y, iw, t.muted());
        } else {
            y = GalleryParts.tiles(f, st, c, ix, y, iw, GalleryParts.columns(iw));
            y = PageKit.wrapped(f, Component.translatable(KEY + "tip"), ix, y + 2, iw, t.muted());
        }
        y = Math.max(y + 6, minBottom);
        gridH = y - top;
        return y;
    }

    private int headLine(HubScreen.Frame f, Component title, Component right, int x, int y, int w) {
        HubTheme t = f.theme();
        f.g.drawString(f.font(), LabelFit.cut(title.getString().toUpperCase(java.util.Locale.ROOT), Math.max(20, w - f.font().width(right) - 6), f.font()::width), x, y, t.muted(), false);
        f.g.drawString(f.font(), right, x + w - f.font().width(right), y, t.muted(), false);
        return y + 13;
    }
    /** The info pane: the slot, what the variant is, where it comes from, the saved look, Your Fit and the colour, and the two buttons at the foot. */
    private void pane(HubScreen.Frame f, GalleryState.Ctx c) {
        Rect d = f.layout().chrome().detail();
        if (d == null) {
            return;
        }
        HubTheme t = f.theme();
        int x = d.x() + 8;
        int w = d.w() - 16;
        boolean race = st.section == GalleryState.Section.GALLERY && st.group == GalleryModel.Group.RACE && st.slot != null;
        boolean ready = !st.savedLook(c.p()).isEmpty();
        Component apply = Component.translatable(KEY + "apply");
        Rect applyBox = new Rect(x, d.bottom() - 8 - 16, w, 16);
        Rect saveBox = new Rect(x, applyBox.y() - 4 - 16, w, 16);
        PageWidgets.button(f, "gallery:apply", applyBox, apply, ready, true, ready ? null : Component.translatable(KEY + "apply.empty"), () -> st.applyLook(c.p()));
        PageWidgets.button(f, "gallery:save", saveBox, Component.translatable(KEY + "save"), true, false, null, () -> st.saveNew(c.p()));
        int limit = saveBox.y() - 5;
        int y = d.y() + 7;
        y = GalleryParts.caps(f, Component.translatable(race ? KEY + "pane.slot" : KEY + "title"), x, y, t.muted());
        Component name = race ? GalleryParts.slotName(st.slot) : sectionName(c);
        var pose = f.g.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(1.4f, 1.4f, 1f);
        f.g.drawString(f.font(), LabelFit.cut(name.getString(), (int) (w / 1.4f), f.font()::width), 0, 0, t.accent(), false);
        pose.popPose();
        y += 15;
        if (race) {
            Component text = GalleryParts.describeText(st, c);
            Component line = text.getString().isEmpty() ? GalleryParts.describeName(st, c) : Component.empty().append(GalleryParts.describeName(st, c)).append(": ").append(text);
            int lines = Math.min(3, f.font().split(line, w).size());
            if (y + lines * 10 + 30 <= limit - 130) {
                y = PageKit.wrapped(f, line, x, y, w, t.ink()) + 3;
            }
            if (y + 26 <= limit - 100) {
                var races = f.view.races();
                Component from = !st.choice(c.p()).pieces().isEmpty() || races.isEmpty() ? Component.translatable(KEY + "pane.from.gallery") : PageKit.race(f.view, races.get(0));
                y = GalleryParts.valueRow(f, upper(KEY + "pane.from"), from, x, y, w, t.muted(), t.ink(), false);
                y = GalleryParts.valueRow(f, upper(KEY + "pane.seen"), Component.translatable(KEY + "pane.seen.all"), x, y, w, t.muted(), t.ink(), false);
            }
        } else {
            y = PageKit.wrapped(f, Component.translatable(KEY + "seen"), x, y, w, t.muted()) + 3;
        }
        y += 2;
        t.drawRule(f.g, x, y, w);
        y += 5;
        Component look = Component.translatable(KEY + "look.row");
        y = GalleryParts.stepRow(f, "gallery:look", look, (st.look + 1) + "/10", true, true, () -> st.cycleLook(-1), () -> st.cycleLook(1), x, y, w, t.ink(), false);
        if (race && y + 12 * 4 + 40 <= limit) {
            y += 2;
            y = GalleryParts.caps(f, Component.translatable(KEY + "fit.only_you"), x, y, t.muted());
            y = GalleryParts.fit(f, st, c, x, y, w, t.ink(), false);
            y += 2;
            if (y + 42 <= limit) {
                t.drawRule(f.g, x, y, w);
                y = GalleryParts.colour(f, st, c, x, y + 5, w);
            }
            if (y + 12 <= limit) {
                Component reset = Component.translatable(KEY + "reset");
                BookKit.link(f, "gallery:reset", reset, x, y + 1, List.of(reset), GalleryParts.reset(st));
            }
        }
    }

    private static Component upper(String key) {
        return Component.literal(Component.translatable(key).getString().toUpperCase(java.util.Locale.ROOT));
    }

    private Component sectionName(GalleryState.Ctx c) {
        return switch (GalleryModel.headingOf(st.section == GalleryState.Section.FACE, st.section == GalleryState.Section.MIMICRY, st.group)) {
            case FACE -> Component.translatable(GalleryState.STUDIO + "tab.face");
            case MIMICRY -> Component.translatable(HUB + "mimicry.title");
            case VAMPIRISM -> Component.translatable(KEY + "group.vampirism");
            case WEREWOLVES -> st.formLabel(new GalleryModel.FormRow("", StudioTabs.Kind.WEREWOLF, st.wolf));
            case RACE -> Component.translatable(KEY + "group.race");
        };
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
