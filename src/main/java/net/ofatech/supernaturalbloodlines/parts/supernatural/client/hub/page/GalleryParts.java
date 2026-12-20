package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import static net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryState.HUB;
import static net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryState.KEY;
import static net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryState.STUDIO;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.ofatech.supernaturalbloodlines.core.appearance.ColourGroups;
import net.ofatech.supernaturalbloodlines.core.appearance.FaceFit;
import net.ofatech.supernaturalbloodlines.core.appearance.FurColours;
import net.ofatech.supernaturalbloodlines.core.appearance.WolfFur;
import net.ofatech.supernaturalbloodlines.core.appearance.LookPreset;
import net.ofatech.supernaturalbloodlines.core.appearance.Slot;
import net.ofatech.supernaturalbloodlines.core.raceform.WolfHumanPieces;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotCatalog;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotChoice;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotLooks;
import net.ofatech.supernaturalbloodlines.core.appearance.SlotOffer;
import net.ofatech.supernaturalbloodlines.core.appearance.TileFilter;
import net.ofatech.supernaturalbloodlines.core.raceform.PieceNames;
import net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicKey;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicVariants;
import net.ofatech.supernaturalbloodlines.core.raceform.EyeStyle;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceMap;
import net.ofatech.supernaturalbloodlines.core.raceform.FaceView;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.studio.PreviewPane;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceNet;
import net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved;
import net.ofatech.supernaturalbloodlines.shared.appearance.StudioHooks;
import net.ofatech.supernaturalbloodlines.shared.appearance.VampireLook;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.KitSprites;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.LabelFit;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.client.KitDraw;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.client.UiKit;
import net.ofatech.supernaturalbloodlines.shared.hub.profile.AppearanceModel;
import net.ofatech.supernaturalbloodlines.shared.hub.profile.MimicryModel;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicClientView;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicStatePayload;
import net.ofatech.supernaturalbloodlines.shared.raceform.FormClientView;
import org.jetbrains.annotations.Nullable;

/**
 * What the three gallery views share, drawn with each theme's own kit (cards, chips, buttons, insets: nothing here picks a colour): rows with a value on the right
 * (with dotted leaders in the book), steppers, the tile grid with a live thumbnail on each tile, the colour row, the Your Fit block, the forms list, the slot
 * list, and the sections for the Face fit, Mimicry, Vampirism and Werewolves. Every function takes the frame and where to draw, and returns the y under what it drew.
 */
final class GalleryParts {
    static final int SWATCH = 10;
    private static final int ROW = 12;
    private static final int TILE_GAP = 4;

    private GalleryParts() {
    }

    /** The race the open gallery is for, set when its context is built: its show may name a slot its own way (an elder vampire's Claws slot holds rings, "Hands"). */
    static volatile String labelRace = "";

    static Component slotName(Slot s) {
        return Component.translatable(KEY + "slot." + net.ofatech.supernaturalbloodlines.core.appearance.ShowLooks.slotLabel(labelRace, s));
    }

    static Component pieceName(String piece) {
        return Component.translatableWithFallback("supernaturalbloodlines.raceform.piece." + piece, piece.replace('_', ' '));
    }

    /** A tile's name: the type's (a colour group's own name, owner 2026-12-13: tiles are types), else the piece's. */
    static Component typeName(String piece) {
        // a type of one piece may have a type name too, when its piece is named for its colour (the draconic "Yellow-green eyes" is the solid eye type)
        // a group whose head Natural replaced (#1925) names its kept members by the first of them (Diablo's eyes, not "Round eyes")
        String key = "supernaturalbloodlines.raceform.type." + ColourGroups.of(piece).map(g -> g.members().stream().filter(m -> !net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.replaced(m)).findFirst().orElse(piece)).orElse(piece);
        return Language.getInstance().has(key) ? Component.translatable(key) : pieceName(piece);
    }

    /** The race tile's name: its one piece, or every piece it draws together ("Crown + Halo"), so it never reads as a copy of one piece's own tile. */
    static Component raceName(List<String> raceIn) {
        net.minecraft.network.chat.MutableComponent out = Component.empty();
        List<String> own = raceIn.stream().distinct().toList();
        for (int i = 0; i < own.size(); i++) {
            out.append(i == 0 ? Component.empty() : Component.literal(" + ")).append(pieceName(own.get(i)));
        }
        return out;
    }

    static int cardInk(HubTheme t) {
        return UiKit.label(t, KitSprites.CARD);
    }

    // ---- rows ----------------------------------------------------------------------------------------------------------------------------------

    private static void dots(HubScreen.Frame f, int from, int to, int y, int color) {
        int dot = f.theme().muted() & 0x80FFFFFF | 0x80000000;
        KitDraw.batch(f.g, () -> {
            for (int dx = from; dx < to; dx += 3) {
                f.g.fill(dx, y + 7, dx + 1, y + 8, dot);
            }
        });
    }

    /** "Label ...... value", the value on the right: with dotted leaders in the book, plain in the others. */
    static int valueRow(HubScreen.Frame f, Component label, Component value, int x, int y, int w, int ink, int valueColor, boolean dots) {
        return valueRow(f, label.getString(), value, x, y, w, ink, valueColor, dots);
    }

    private static int valueRow(HubScreen.Frame f, String label, Component value, int x, int y, int w, int ink, int valueColor, boolean dots) {
        Font font = f.font();
        String v = LabelFit.cut(value.getString(), Math.max(w / 3, w - font.width(label) - 8), font::width);
        int room = w - font.width(v) - 8;
        String l = font.width(label) > room ? LabelFit.cut(label, Math.max(8, room), font::width) : label;
        if (f.whole(y, 10)) {
            f.g.drawString(font, l, x, y, ink, false);
            f.g.drawString(font, v, x + w - font.width(v), y, valueColor, false);
            if (dots) {
                dots(f, x + font.width(l) + 3, x + w - font.width(v) - 3, y, ink);
            }
        }
        return y + ROW;
    }

    /** A row whose value is "< 3 >": the two arrows are the buttons. */
    static int stepRow(HubScreen.Frame f, String id, Component label, String shown, boolean canLess, boolean canMore, Runnable less, Runnable more, int x, int y, int w, int ink,
            boolean dots) {
        Font font = f.font();
        HubTheme t = f.theme();
        int aw = font.width("<");
        int vw = font.width(shown);
        int total = aw * 2 + vw + 8;
        int vx = x + w - total;
        if (f.whole(y, 10)) {
            String l = LabelFit.cut(label.getString(), Math.max(8, vx - x - 6), font::width);
            f.g.drawString(font, l, x, y, ink, false);
            if (dots) {
                dots(f, x + font.width(l) + 3, vx - 3, y, ink);
            }
            f.g.drawString(font, "<", vx, y, canLess ? t.accent() : t.muted(), false);
            f.g.drawString(font, shown, vx + aw + 4, y, ink, false);
            f.g.drawString(font, ">", x + w - aw, y, canMore ? t.accent() : t.muted(), false);
        }
        Rect lr = new Rect(vx - 2, y - 2, aw + 6, ROW + 1);
        Rect mr = new Rect(x + w - aw - 4, y - 2, aw + 6, ROW + 1);
        f.target(id + ":less", lr, List.of(Component.translatable(KEY + "fit.less", label)), canLess ? less : null);
        f.target(id + ":more", mr, List.of(Component.translatable(KEY + "fit.more", label)), canMore ? more : null);
        if (f.focused(id + ":less")) {
            t.drawFocus(f.g, lr);
        }
        if (f.focused(id + ":more")) {
            t.drawFocus(f.g, mr);
        }
        return y + ROW;
    }

    /** A form tab's text in {@code room}: "Name · value", the value cut with an ellipsis when it does not fit, the name alone when no part of the value does. */
    static String tabText(Font font, String name, String value, int room) {
        if (value.isEmpty()) {
            return name;
        }
        String whole = name + " \u00b7 " + value;
        if (font.width(whole) <= room) {
            return whole;
        }
        String v = LabelFit.cut(value, room - font.width(name + " \u00b7 "), font::width);
        return v.length() <= 1 ? name : name + " \u00b7 " + v;
    }

    /** "Label ...... yes/no": one press flips it. A label too long for its row goes on two lines, the value beside the second. */
    static int toggleRow(HubScreen.Frame f, String id, Component label, boolean on, int x, int y, int w, int ink, boolean dots, Runnable flip) {
        HubTheme t = f.theme();
        Font font = f.font();
        Component value = Component.translatable(KEY + (on ? "yes" : "no"));
        int room = w - font.width(value) - 8;
        List<String> lines = font.width(label) > room ? LabelFit.wrap(label.getString(), room, 2, font::width) : List.of(label.getString());
        int extra = (lines.size() - 1) * 10;
        if (lines.size() == 1) {
            valueRow(f, label, value, x, y, w, ink, on ? t.accent() : t.muted(), dots);
        } else if (f.whole(y, 10 + extra)) {
            f.g.drawString(font, lines.get(0), x, y, ink, false);
            valueRow(f, lines.get(1), value, x, y + extra, w, ink, on ? t.accent() : t.muted(), dots);
        }
        Rect r = new Rect(x, y - 2, w, ROW + 1 + extra);
        f.target(id, r, List.of(PageWidgets.toggleName(label, on)), flip);
        if (f.focused(id)) {
            t.drawFocus(f.g, r);
        }
        return y + ROW + extra;
    }

    /** A small box that is ticked and a label: the preview's armour. */
    static int checkRow(HubScreen.Frame f, String id, Component label, boolean on, int x, int y, int w, int ink, Runnable flip) {
        HubTheme t = f.theme();
        if (f.whole(y, 10)) {
            f.g.renderOutline(x, y, 8, 8, ink);
            if (on) {
                f.g.fill(x + 2, y + 2, x + 6, y + 6, t.accent());
            }
            f.g.drawString(f.font(), LabelFit.cut(label.getString(), w - 12, f.font()::width), x + 12, y, ink, false);
        }
        Rect r = new Rect(x, y - 2, w, ROW + 1);
        f.target(id, r, List.of(PageWidgets.toggleName(label, on)), flip);
        if (f.focused(id)) {
            t.drawFocus(f.g, r);
        }
        return y + ROW + 1;
    }

    /** A small muted heading in capitals. */
    static int caps(HubScreen.Frame f, Component text, int x, int y, int color) {
        if (f.whole(y, 9)) {
            f.g.drawString(f.font(), text.getString().toUpperCase(java.util.Locale.ROOT), x, y, color, false);
        }
        return y + 11;
    }

    // ---- tabs of text --------------------------------------------------------------------------------------------------------------------------

    record Tab(String id, Component label, boolean on, boolean enabled, @Nullable Component why, Runnable pick) {
    }

    /** Words in a row, the chosen one in the accent and underlined, the unavailable one grey; a row that is full wraps. Returns the y under them. */
    static int textTabs(HubScreen.Frame f, List<Tab> tabs, int x, int y, int w, int gap) {
        HubTheme t = f.theme();
        Font font = f.font();
        int cx = x;
        for (Tab tab : tabs) {
            int tw = font.width(tab.label());
            if (cx > x && cx + tw > x + w) {
                cx = x;
                y += 12;
            }
            int color = !tab.enabled() ? (t.muted() & 0xFFFFFF) | 0x66000000 : tab.on() ? t.accent() : t.ink(); // a locked tab is faded, not only the muted ink
            Rect hit = new Rect(cx - 2, y - 2, tw + 4, 12);
            boolean hot = tab.enabled() && f.hovered(hit);
            if (f.whole(y, 10)) {
                f.g.drawString(font, tab.label(), cx, y, hot && !tab.on() ? t.accent() : color, false);
                if (tab.on()) {
                    f.g.fill(cx, y + 9, cx + tw, y + 10, color);
                }
            }
            List<Component> tip = tab.why() != null && !tab.enabled() ? List.of(tab.label(), tab.why()) : List.of(tab.label());
            f.target(tab.id(), hit, tip, tab.enabled() ? tab.pick() : null);
            if (f.focused(tab.id())) {
                t.drawFocus(f.g, hit);
            }
            cx += tw + gap;
        }
        return y + 12;
    }

    static List<Tab> groupTabs(GalleryState st, GalleryState.Ctx c) {
        List<Tab> out = new ArrayList<>();
        for (GalleryModel.GroupTab g : c.groups()) {
            Component label = Component.translatable(KEY + "group." + g.group().name().toLowerCase(java.util.Locale.ROOT));
            out.add(new Tab("gallery:group:" + g.group(), label, st.group == g.group() && st.section == GalleryState.Section.GALLERY, g.available(),
                    Component.translatable(KEY + "group.off"), () -> st.pickGroup(g.group(), c)));
        }
        return out;
    }

    /** A slot icon's box: the 12 px icon and a pixel of room round it for the chip it sits on when chosen or pointed at. */
    static final int ICON_BOX = SlotIcons.SIZE + 4;

    /**
     * The race's slots as a row of pixel icons (owner 2026-12-13: the compact gallery), wrapping when full: the chosen one on a lit chip, a locked one greyed; the
     * slot's name, what is worn there (or why it is locked) and its tile count are the tooltip. Returns the y under them.
     */
    static int iconTabs(HubScreen.Frame f, GalleryState st, GalleryState.Ctx c, int x, int y, int w) {
        HubTheme t = f.theme();
        int cx = x;
        for (Slot s : c.slots()) {
            if (cx > x && cx + ICON_BOX > x + w) {
                cx = x;
                y += ICON_BOX + 2;
            }
            Rect box = new Rect(cx, y, ICON_BOX, ICON_BOX);
            boolean locked = !c.open().contains(s);
            boolean on = st.section == GalleryState.Section.GALLERY && st.group == GalleryModel.Group.RACE && st.slot == s;
            boolean hot = !locked && f.hovered(box);
            if (f.whole(y, ICON_BOX)) {
                if (on || hot) {
                    BookKit.chip(f, box, on, hot);
                }
                SlotIcons.draw(f.g, s, box.x() + 2, box.y() + 2, locked);
                if (on) {
                    // the chosen slot also gets a bar under its chip, so it reads as chosen whatever the chip's colour is in the theme
                    f.g.fill(box.x() + 2, box.bottom() - 1, box.right() - 2, box.bottom(), t.accent());
                }
            }
            String id = "gallery:slot:" + s.key();
            f.target(id, box, iconTip(st, c, s, locked), locked ? null : () -> {
                st.section = GalleryState.Section.GALLERY;
                st.group = GalleryModel.Group.RACE;
                st.slot = s;
            });
            if (f.focused(id)) {
                t.drawFocus(f.g, box);
            }
            cx += ICON_BOX + 2;
        }
        return y + ICON_BOX + 2;
    }

    private static List<Component> iconTip(GalleryState st, GalleryState.Ctx c, Slot s, boolean locked) {
        if (locked) {
            return List.of(slotName(s), Component.translatable(KEY + "slot.locked", slotName(s)));
        }
        SlotChoice cur = c.p().getData(AppearanceSaved.LOOKS).of(st.choiceForm(s)).of(s).cleaned(s);
        Component value = !raceOpen(st, c, s) && c.vampireTab(s).isPresent()
                ? vampireValue(c.vampireTab(s).get(), vampireNow(c.p())) : valueText(cur, s, c, st.form);
        List<Component> tip = new ArrayList<>(List.of(slotName(s), value));
        if (s == st.slot) {
            tip.add(variantCount(tileTotal(st, c)));
        }
        return tip;
    }

    /**
     * The search of the chosen slot's tiles, for the header row: the box (its hint names the slot) and "n of m" beside it. Typing is the page's (searchKey, searchChar).
     * Draws nothing outside the race gallery or with no slot open.
     */
    static void search(HubScreen.Frame f, GalleryState st, GalleryState.Ctx c, Rect area) {
        if (st.section != GalleryState.Section.GALLERY || st.group != GalleryModel.Group.RACE || st.slot == null) {
            return;
        }
        HubTheme t = f.theme();
        Optional<GalleryModel.VampireTab> vampire = c.vampireTab(st.slot);
        List<TileFilter.Entry> entries = filterEntries(st, c, raceOpen(st, c, st.slot) ? st.tiles(c) : List.of(), vampire);
        int kept = TileFilter.kept(entries, st.filter()).size();
        Component hint = Component.translatable(KEY + "filter.search.slot", slotName(st.slot));
        Component count = Component.translatable(KEY + "filter.count", kept, entries.size());
        int cw = f.font().width(count) + 4;
        Rect box = new Rect(area.x(), area.y(), Math.max(30, area.w() - cw), area.h());
        String text = st.filter().query();
        PageWidgets.field(f, "gallery:filter:search", box, text.isEmpty() && !st.searching ? LabelFit.cut(hint.getString(), box.w() - 9, f.font()::width) : text, text.length(), st.searching,
                false, hint, () -> st.searching = true);
        if (f.whole(area.y(), area.h())) {
            f.g.drawString(f.font(), count, area.right() - f.font().width(count), area.y() + (area.h() - 8) / 2, kept < entries.size() ? t.accent() : t.muted(), false);
        }
    }

    /** The one compact row at the foot: "Apply" (the saved look), "Save as a new look" and how many of the ten are used, cut to the width. Returns the y under it. */
    static int footer(HubScreen.Frame f, GalleryState st, GalleryState.Ctx c, int x, int y, int w) {
        HubTheme t = f.theme();
        boolean ready = !st.savedLook(c.p()).isEmpty();
        Component apply = Component.translatable(KEY + "apply");
        Component save = Component.translatable(KEY + "save");
        Component count = Component.translatable(KEY + "saved_short", st.savedCount(c.p()));
        int aw = PageWidgets.widthOf(f.font(), apply);
        int full = PageWidgets.widthOf(f.font(), save);
        // a narrow card keeps "Save as a new look" whole: the count then moves into its tooltip
        boolean countShown = aw + 4 + full + 8 + f.font().width(count) <= w;
        int cw = countShown ? f.font().width(count) : 0;
        int sw = Math.max(30, Math.min(full, w - aw - 4 - (countShown ? cw + 8 : 0)));
        if (sw < full) {
            save = Component.translatable(KEY + "save.short"); // the whole name stays in the tooltip
        }
        Rect applyBox = new Rect(x, y, aw, PageWidgets.H);
        Rect saveBox = new Rect(applyBox.right() + 4, y, sw, PageWidgets.H);
        Component savedCount = Component.translatable(KEY + "saved_count", st.savedCount(c.p()));
        PageWidgets.button(f, "gallery:apply", applyBox, apply, ready, true, ready ? null : Component.translatable(KEY + "apply.empty"), () -> st.applyLook(c.p()));
        Component saveTip = countShown ? null : sw < full ? Component.translatable(KEY + "save").append(" \u00b7 ").append(savedCount) : savedCount;
        PageWidgets.described(f, "gallery:save", saveBox, save, true, false, saveTip, () -> st.saveNew(c.p()));
        if (countShown) {
            if (f.whole(y, PageWidgets.H)) {
                f.g.drawString(f.font(), count, x + w - cw, y + (PageWidgets.H - 8) / 2, t.muted(), false);
            }
            f.target("gallery:saved", new Rect(x + w - cw, y, cw, PageWidgets.H), List.of(savedCount), null);
        }
        return y + PageWidgets.H;
    }

    // ---- the forms list and the slot list ------------------------------------------------------------------------------------------------------

    /** One row per form: the chosen one marked with the accent; value on the right. */
    static int formsList(HubScreen.Frame f, GalleryState st, GalleryState.Ctx c, int x, int y, int w, int ink, boolean dots) {
        HubTheme t = f.theme();
        for (GalleryModel.FormRow row : c.forms()) {
            boolean on = st.selected(row);
            Component label = st.formLabel(row);
            Component value = st.formValue(c, row);
            // a row whose value does not fit beside its name keeps both whole: the value goes under the name
            boolean stacked = !value.getString().isEmpty() && f.font().width(label) + f.font().width(value) + 14 > w;
            int rowH = stacked ? ROW + 9 : ROW;
            Rect hit = new Rect(x - 2, y - 2, w + 4, rowH + 1);
            if (on && f.whole(y, rowH - 2)) {
                f.g.fill(x - 4, y, x - 2, y + rowH - 3, t.accent());
            }
            if (stacked) {
                if (f.whole(y, 19)) {
                    f.g.drawString(f.font(), LabelFit.cut(label.getString(), w, f.font()::width), x, y, on ? t.accent() : ink, false);
                    f.g.drawString(f.font(), LabelFit.cut(value.getString(), w - 6, f.font()::width), x + 6, y + 10, t.muted(), false);
                }
            } else {
                valueRow(f, label, value, x, y, w, on ? t.accent() : ink, ink, dots);
            }
            String id = "gallery:form:" + row.key();
            f.target(id, hit, List.of(label), () -> st.pick(row));
            if (f.focused(id)) {
                t.drawFocus(f.g, hit);
            }
            y += rowH;
        }
        return y;
    }

    /** The "take this form" button when the chosen form is not the one the player is in. */
    static int take(HubScreen.Frame f, GalleryState st, GalleryState.Ctx c, int x, int y, int w) {
        if (st.section != GalleryState.Section.GALLERY || st.group != GalleryModel.Group.RACE) {
            return y;
        }
        AppearanceModel.Card card = AppearanceModel.cards(c.state(), FormClientView.cooldownLeftTicks()).stream().filter(k -> k.form() == st.form).findFirst().orElse(null);
        if (card == null || card.state() == AppearanceModel.State.CURRENT) {
            return y;
        }
        boolean ready = card.state() == AppearanceModel.State.AVAILABLE;
        Component label = Component.translatable(HUB + "take");
        Rect btn = new Rect(x, y, Math.min(w, PageWidgets.widthOf(f.font(), label)), PageWidgets.H);
        PageWidgets.button(f, "gallery:take", btn, label, ready, ready, ready ? null : stateText(card), () -> FormClientView.requestSwitch(card.form()));
        return btn.bottom() + 3;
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

    static Component valueText(SlotChoice c, Slot s, GalleryState.Ctx ctx, Form form) {
        return switch (GalleryModel.valueLabel(c)) {
            case "piece" -> pieceName(c.pieces().orElseThrow().get(0));
            case "none" -> Component.translatable(KEY + "value.none");
            case "mixed" -> Component.translatable(KEY + "value.mixed");
            default -> {
                List<String> race = GalleryModel.raceInSlot(s, ctx.race().names(), form == Form.HUMAN, ctx.race().humanBodied());
                yield race.isEmpty() ? Component.translatable(KEY + "value.none") : pieceName(race.get(0));
            }
        };
    }

    /**
     * The list of what can be changed, in sections: Your race (the slots as pixel icons, {@link #iconTabs}), Vampirism and Werewolves (their options, greyed when the
     * player has no part in them). A row is a chip when it is chosen or pointed at.
     */
    static int optionList(HubScreen.Frame f, GalleryState st, GalleryState.Ctx c, int x, int y, int w, int ink, int muted) {
        HubTheme t = f.theme();
        for (GalleryModel.GroupTab g : c.groups()) {
            Component heading = Component.translatable(KEY + "group." + g.group().name().toLowerCase(java.util.Locale.ROOT));
            if (!g.available() || (g.group() == GalleryModel.Group.RACE && c.slots().isEmpty())) {
                continue; // a heading with no rows under it is not drawn
            }
            y = caps(f, heading, x, y, t.muted());
            switch (g.group()) {
                case RACE -> y = iconTabs(f, st, c, x, y + 1, w);
                case WEREWOLVES -> {
                    LookPreset.Wolf wv = GalleryState.wolfNow(c.p(), st.wolf);
                    for (GalleryModel.WolfTab tab : GalleryModel.wolfTabs(st.wolf)) {
                        Component value = switch (tab) {
                            case SKIN -> WolfFur.hasFur(st.wolf) && GalleryState.furNow(c.p(), st.wolf) >= 0 ? Component.literal(String.format("#%06X", GalleryState.furNow(c.p(), st.wolf)))
                                    : Component.literal(Integer.toString(wv.skin() + 1));
                            case EYES -> wolfTileName(st.wolf, tab, net.ofatech.supernaturalbloodlines.core.appearance.WolfEyeShapes.shape(wv.eye()));
                            case GLOW -> Component.translatable(KEY + (wv.glowing() ? "yes" : "no"));
                        };
                        boolean on = wolfOpen(st) && st.wtab == tab;
                        y = optionRow(f, "gallery:opt:w" + tab.key(), wolfTabName(st.wolf, tab), value, x, y, w, on, ink, false, () -> {
                            st.pickGroup(GalleryModel.Group.WEREWOLVES, c);
                            st.wtab = tab;
                        });
                    }
                }
            }
            y += 3;
        }
        return y;
    }

    private static int optionRow(HubScreen.Frame f, String id, Component label, Component value, int x, int y, int w, boolean on, int ink, boolean grey, Runnable pick) {
        HubTheme t = f.theme();
        Rect row = new Rect(x, y - 2, w, ROW + 2);
        boolean hot = !grey && f.hovered(row);
        int text = ink;
        if (on || hot) {
            text = BookKit.chip(f, row, on, hot);
        }
        if (grey && !on) {
            text = t.muted();
        }
        valueRow(f, label, value, x + 3, y, w - 6, text, text, false);
        f.target(id, row, List.of(label, value), grey ? null : pick);
        if (f.focused(id)) {
            t.drawFocus(f.g, row);
        }
        return y + ROW + 2;
    }

    // ---- the preview ---------------------------------------------------------------------------------------------------------------------------

    /** Whether the Werewolves group is open on one of the player's wolf forms. */
    static boolean wolfOpen(GalleryState st) {
        return st.section == GalleryState.Section.GALLERY && st.group == GalleryModel.Group.WEREWOLVES && !st.wolf.isEmpty();
    }

    /** The player in a card, turned by dragging. The Werewolves group draws the wolf form that is open wearing the tile under the pointer (or what they wear). */
    static void preview(HubScreen.Frame f, GalleryState st, GalleryState.Ctx c, Rect box, int ink, boolean card) {
        st.previewBox = box;
        if (!f.whole(box.y(), box.h())) {
            return;
        }
        if (card) {
            BookKit.card(f, box, 0);
        }
        if (wolfOpen(st)) {
            LookPreset.Wolf look = GalleryState.shownWolf != null ? GalleryState.shownWolf : GalleryState.wolfNow(c.p(), st.wolf);
            GalleryThumbs.drawWolfBig(f.g, box.x() + 2, box.y() + 2, box.right() - 2, box.bottom() - 14, st.yaw, c.p(), st.wolf, look, st.wtab != GalleryModel.WolfTab.GLOW || look.glowing(), st.wtab);
        } else {
            PreviewPane.draw(f.g, box.x() + 2, box.y() + 2, box.right() - 2, box.bottom() - 14, st.yaw, c.p(), st.armour);
        }
        Component drag = Component.translatable(STUDIO + "drag");
        String shown = LabelFit.cut(drag.getString(), box.w() - 4, f.font()::width);
        f.g.drawString(f.font(), shown, box.x() + (box.w() - f.font().width(shown)) / 2, box.bottom() - 11, ink, false);
    }

    // ---- Your Fit ------------------------------------------------------------------------------------------------------------------------------

    /** Up, Forward, Size and "Hide the helmet under it" for the chosen slot of the race; nothing when there is no slot or it is greyed. */
    static int fit(HubScreen.Frame f, GalleryState st, GalleryState.Ctx c, int x, int y, int w, int ink, boolean dots) {
        if (st.slot == null || st.section != GalleryState.Section.GALLERY || st.group != GalleryModel.Group.RACE
                || GalleryState.drakeTree(st.form, c.race()) || st.bodyOn(c).isPresent()) {
            return y;
        }
        SlotChoice cur = st.choice(c.p());
        boolean live = !c.greyed();
        y = stepRow(f, "gallery:fit:up", Component.translatable(KEY + "fit.up"), Integer.toString(cur.up()), live && cur.up() > -SlotChoice.MAX_SHIFT, live && cur.up() < SlotChoice.MAX_SHIFT,
                () -> st.choose(with(cur, cur.tint(), cur.up() - 1, cur.forward(), cur.size(), cur.hideArmour())),
                () -> st.choose(with(cur, cur.tint(), cur.up() + 1, cur.forward(), cur.size(), cur.hideArmour())), x, y, w, ink, dots);
        y = stepRow(f, "gallery:fit:forward", Component.translatable(KEY + "fit.forward"), (cur.forward() > 0 ? "+" : "") + cur.forward(), live && cur.forward() > -SlotChoice.MAX_SHIFT,
                live && cur.forward() < SlotChoice.MAX_SHIFT, () -> st.choose(with(cur, cur.tint(), cur.up(), cur.forward() - 1, cur.size(), cur.hideArmour())),
                () -> st.choose(with(cur, cur.tint(), cur.up(), cur.forward() + 1, cur.size(), cur.hideArmour())), x, y, w, ink, dots);
        y = stepRow(f, "gallery:fit:size", Component.translatable(KEY + "fit.size"), cur.size() + "%", live && cur.size() > SlotChoice.MIN_SIZE, live && cur.size() < SlotChoice.MAX_SIZE,
                () -> st.choose(with(cur, cur.tint(), cur.up(), cur.forward(), Math.max(SlotChoice.MIN_SIZE, cur.size() - 10), cur.hideArmour())),
                () -> st.choose(with(cur, cur.tint(), cur.up(), cur.forward(), Math.min(SlotChoice.MAX_SIZE, cur.size() + 10), cur.hideArmour())), x, y, w, ink, dots);
        Optional<EquipmentSlot> armourSlot = st.slot.armour();
        if (armourSlot.isPresent()) {
            Component label = Component.translatable(KEY + "hide." + switch (armourSlot.get()) {
                case HEAD -> "head";
                case CHEST -> "chest";
                default -> "legs";
            });
            y = toggleRow(f, "gallery:hide", label, cur.hideArmour(), x, y, w, ink, dots,
                    () -> st.choose(with(cur, cur.tint(), cur.up(), cur.forward(), cur.size(), !cur.hideArmour())));
        }
        return y;
    }

    static Runnable reset(GalleryState st) {
        return () -> GalleryState.send(new AppearanceNet.Reset(st.form.key()));
    }

    static SlotChoice with(SlotChoice c, int tint, int up, int forward, int size, boolean hide) {
        return new SlotChoice(c.pieces(), tint, up, forward, size, hide, c.sclera());
    }

    // ---- the tile grid and the colour ----------------------------------------------------------------------------------------------------------

    private static boolean chosen(SlotLooks.Tile tile, SlotChoice c) {
        return chosen(tile, c, false);
    }

    private static boolean chosen(SlotLooks.Tile tile, SlotChoice c, boolean noneIsLook) {
        return switch (tile.kind()) {
            case RACE -> c.pieces().isEmpty();
            case NONE -> c.pieces().filter(List::isEmpty).isPresent() || noneIsLook && c.pieces().isEmpty();
            case PIECE -> c.pieces().filter(l -> l.size() == 1 && l.get(0).equals(tile.piece())).isPresent();
        };
    }

    /**
     * Whether the tile is what the player wears now. An unset choice draws the old look's piece when the race has one there, so None is only "chosen" by default when there
     * is none; a player who never pressed Reset has the choice unset and still wears the old look's piece, and that tile shows as chosen.
     */
    private static boolean worn(SlotLooks.Tile tile, SlotChoice c, boolean noneIsLook, List<String> raceIn) {
        boolean wearingOld = noneIsLook && c.pieces().isEmpty() && tile.kind() == SlotLooks.Kind.PIECE && raceIn.contains(tile.piece());
        // the race tile stands for its one piece's own tile too (no copy is listed), so a pick of just that piece shows on it
        boolean ownPiece = tile.kind() == SlotLooks.Kind.RACE && raceIn.stream().distinct().count() == 1 && c.pieces().filter(l -> l.size() == 1 && l.get(0).equals(raceIn.get(0))).isPresent();
        return wearingOld || ownPiece || chosen(tile, c, noneIsLook && raceIn.isEmpty());
    }

    /** How many columns a width holds: four, three when narrow, two when more narrow. */
    static int columns(int w) {
        return w >= 170 ? 4 : w >= 120 ? 3 : 2;
    }

    /** The variants of the chosen slot as tiles, each with the player wearing it. Returns the y under the grid. */
    static int tiles(HubScreen.Frame f, GalleryState st, GalleryState.Ctx c, int x, int y, int w, int cols) {
        if (st.slot == null) {
            return PageKit.wrapped(f, Component.translatable(KEY + "nothing"), x, y, w, f.theme().muted());
        }
        Optional<GalleryModel.VampireTab> vampire = c.vampireTab(st.slot);
        // a slot opened only for the player's kind has no race tiles: only Vampirism's (or, for a werewolf's Eyes, only the rank glow under them)
        List<SlotLooks.Tile> race = raceOpen(st, c, st.slot) ? st.tiles(c) : List.of();
        int vampireCount = vampire.map(GalleryModel::vampireTileCount).orElse(0);
        List<TileFilter.Entry> entries = filterEntries(st, c, race, vampire);
        if (entries.isEmpty()) {
            return y;
        }
        TileFilter.State filter = st.filter();
        List<Integer> kept = TileFilter.kept(entries, filter);
        y = filterBar(f, st, entries, kept.size(), x, y, w);
        if (kept.isEmpty()) {
            return emptyFilter(f, st, x, y, w);
        }
        List<SlotLooks.Tile> raceKept = kept.stream().filter(i -> i < race.size()).map(race::get).toList();
        List<Integer> vampireKept = kept.stream().filter(i -> i >= race.size()).map(i -> i - race.size()).filter(i -> i < vampireCount).toList();
        if (!raceKept.isEmpty()) {
            y = raceTiles(f, st, c, raceKept, x, y, w, cols) + 2;
        }
        return vampireKept.isEmpty() ? y : vampireTiles(f, st, c, vampire.get(), vampireKept, !raceKept.isEmpty(), x, y, w, cols);
    }

    /**
     * Each tile of the slot as the filter sees it, the race's tiles then Vampirism's: its shown name and its chips. Race: the race's own look and the tree's pieces
     * that are not a show character's; Style: Vampirism's eye styles and fangs; Starred: a show character's pieces and the starred canon look; Worn: what is picked
     * now; Glows: a piece drawn with a glow layer.
     */
    static List<TileFilter.Entry> filterEntries(GalleryState st, GalleryState.Ctx c, List<SlotLooks.Tile> race, Optional<GalleryModel.VampireTab> vampire) {
        List<TileFilter.Entry> out = new ArrayList<>();
        SlotChoice cur = st.choice(c.p());
        List<String> raceIn = st.raceIn(c);
        String star = st.star(c);
        boolean noneIsLook = st.noneIsLook(c);
        var show = net.ofatech.supernaturalbloodlines.core.appearance.ShowData.get().pieces();
        for (SlotLooks.Tile tile : race) {
            boolean worn = worn(tile, cur, noneIsLook, raceIn);
            TileFilter.Entry e = switch (tile.kind()) {
                case RACE -> new TileFilter.Entry(raceName(raceIn).getString(),
                        TileFilter.flags(true, false, star.isEmpty(), worn, raceIn.stream().anyMatch(PieceNames.FACE_GLOW::contains)));
                case NONE -> new TileFilter.Entry(Component.translatable(KEY + "value.none").getString(), TileFilter.flags(false, false, noneIsLook, worn, false));
                case PIECE -> {
                    String p = tile.piece();
                    boolean showPiece = show.containsKey(p) || PieceNames.BODY_NAMES.contains(p) || PieceNames.DRAKE.contains(p);
                    yield new TileFilter.Entry(typeName(p).getString(), TileFilter.flags(!showPiece && st.slot != Slot.HAIR, false, showPiece || p.equals(star), worn,
                            PieceNames.FACE_GLOW.contains(p)));
                }
            };
            out.add(e);
        }
        if (vampire.isPresent()) {
            LookPreset.Vampire now = vampireNow(c.p());
            GalleryModel.VampireTab tab = vampire.get();
            for (int i = 0; i < GalleryModel.vampireTileCount(tab); i++) {
                out.add(new TileFilter.Entry(vampireTileName(tab, i).getString(), TileFilter.flags(false, true, false, GalleryModel.vampireChosen(tab, i, now), false)));
            }
        }
        return out;
    }

    /** A chip per kind of tile the slot has (the search box is in the page's header row, {@link #search}); a chip that is on is drawn pressed. Returns the y under them. */
    private static int filterBar(HubScreen.Frame f, GalleryState st, List<TileFilter.Entry> entries, int kept, int x, int y, int w) {
        TileFilter.State filter = st.filter();
        if (TileFilter.shown(entries, filter).isEmpty()) {
            return y;
        }
        int cx = x;
        for (TileFilter.Chip chip : TileFilter.shown(entries, filter)) {
            Component label = Component.translatable(KEY + "filter.chip." + chip.key());
            int cwid = PageWidgets.widthOf(f.font(), label);
            if (cx > x && cx + cwid > x + w) {
                cx = x;
                y += PageWidgets.H + 3;
            }
            Rect r = new Rect(cx, y, cwid, PageWidgets.H);
            PageWidgets.button(f, "gallery:filter:" + chip.key(), r, label, true, filter.chips().contains(chip), null, () -> st.setFilter(st.filter().toggle(chip)));
            cx += cwid + 3;
        }
        return y + PageWidgets.H + 5;
    }

    /** Nothing matches: says so, with a link that clears the slot's search and chips. */
    private static int emptyFilter(HubScreen.Frame f, GalleryState st, int x, int y, int w) {
        HubTheme t = f.theme();
        y = PageKit.wrapped(f, Component.translatable(KEY + "filter.none"), x, y + 2, w, t.muted()) + 2;
        Component clear = Component.translatable(KEY + "filter.clear");
        BookKit.link(f, "gallery:filter:clear", clear, x, y, List.of(clear), () -> {
            st.setFilter(TileFilter.State.EMPTY);
            st.searching = false;
        });
        return y + 14;
    }

    /** How many tiles the open slot has in all, the race's and Vampirism's: the "N variants" over the grid and the "of N" of the filter agree. */
    static int tileTotal(GalleryState st, GalleryState.Ctx c) {
        if (st.slot == null) {
            return 0;
        }
        int vampire = c.vampireTab(st.slot).map(GalleryModel::vampireTileCount).orElse(0);
        return (raceOpen(st, c, st.slot) ? st.tiles(c).size() : 0) + vampire;
    }

    /** Whether the race's own tree offers this slot (or the player still wears a piece there): its tiles are drawn. */
    static boolean raceOpen(GalleryState st, GalleryState.Ctx c, Slot s) {
        return SlotOffer.open(s, c.race().tree(), SlotOffer.chosenIn(c.p().getData(AppearanceSaved.LOOKS).of(st.form), s));
    }

    /** A tile's name, without the star (that is the corner badge): the race's pieces, None, or the piece. */
    private static Component tileLabel(SlotLooks.Tile tile, List<String> raceIn) {
        return switch (tile.kind()) {
            case RACE -> raceName(raceIn);
            case NONE -> Component.translatable(KEY + "value.none");
            case PIECE -> typeName(tile.piece());
        };
    }

    /** The star badge's size: a 7 x 7 pixel star. */
    static final int STAR = 7;
    private static final String[] STAR_ROWS = {"...#...", "..#+#..", "##+++##", "#+++++#", ".#+++#.", "#++#++#", "##...##"};

    /** The star badge in a tile's top-right corner (owner 2026-12-13): gold with a dark edge, so it reads on every theme and over any thumbnail. */
    static void starBadge(HubScreen.Frame f, int x, int y) {
        KitDraw.batch(f.g, () -> {
            for (int r = 0; r < STAR; r++) {
                for (int col = 0; col < STAR; col++) {
                    char ch = STAR_ROWS[r].charAt(col);
                    if (ch != '.') {
                        f.g.fill(x + col, y + r, x + col + 1, y + r + 1, ch == '#' ? 0xFF4A3010 : 0xFFF2C14A);
                    }
                }
            }
        });
    }

    private static int raceTiles(HubScreen.Frame f, GalleryState st, GalleryState.Ctx c, List<SlotLooks.Tile> tiles, int x, int y, int w, int cols) {
        HubTheme t = f.theme();
        int ink = cardInk(t);
        SlotChoice cur = st.choice(c.p());
        List<String> raceIn = st.raceIn(c);
        String star = st.star(c);
        String shown = st.showStar(c);
        boolean noneIsLook = st.noneIsLook(c);
        int tw = (w - (cols - 1) * TILE_GAP) / cols;
        int thumbH = Math.max(22, Math.min(tw - 6, 46));
        boolean hasRace = tiles.stream().anyMatch(k -> k.kind() == SlotLooks.Kind.RACE);
        int nameLines = 1;
        for (SlotLooks.Tile k : tiles) {
            nameLines = Math.max(nameLines, GalleryModel.tileText(tileLabel(k, raceIn).getString(), false, tw - 4, f.font()::width).lines().size());
        }
        int th = thumbH + 8 + 10 * nameLines + (hasRace || noneIsLook ? 10 : 0);
        int n = 0;
        for (SlotLooks.Tile tile : tiles) {
            Rect tr = new Rect(x + (n % cols) * (tw + TILE_GAP), y + (n / cols) * (th + TILE_GAP), tw, th);
            Component label = tileLabel(tile, raceIn);
            boolean starred = switch (tile.kind()) {
                case RACE -> star.isEmpty() && shown.isEmpty();
                case NONE -> noneIsLook;
                case PIECE -> tile.piece().equals(star) || st.starredHere(c, tile.piece());
            };
            GalleryModel.TileText text = GalleryModel.tileText(label.getString(), starred, tr.w() - 4, f.font()::width);
            boolean raceTile = noneIsLook ? tile.kind() == SlotLooks.Kind.NONE : hasRace && (star.isEmpty() ? tile.kind() == SlotLooks.Kind.RACE : tile.piece().equals(star));
            Component sub = raceTile ? Component.translatable(KEY + "value.race") : Component.empty();
            SlotChoice baseChoice = st.slot.colourOnly() && (tile.piece().equals("teal_true") || !star.isEmpty() && tile.piece().equals(star))
                    ? ShowLooks.choice(tile.piece()) : SlotLooks.choiceFor(tile, cur);
            // a tile keeps the Glow (flare) box as it is (owner 2026-12-18); its picture does not show it (GalleryThumbs)
            SlotChoice picked = st.keepFlare(c.p(), st.slot == Slot.EYES && tile.kind() == SlotLooks.Kind.NONE ? baseChoice.withTint(-1).withSclera(-1) : baseChoice);
            boolean on = worn(tile, cur, noneIsLook, raceIn);
            boolean drawn = f.visible(tr);
            if (drawn) {
                BookKit.card(f, tr, on ? t.accent() : 0);
                Rect thumb = new Rect(tr.x() + 3, tr.y() + 3, tr.w() - 6, thumbH);
                BookKit.inset(f, thumb);
                if (tile.kind() == SlotLooks.Kind.NONE) {
                    int r = Math.max(4, Math.min(thumb.w(), thumb.h()) / 4);
                    int cx = thumb.x() + thumb.w() / 2;
                    int cy = thumb.y() + thumb.h() / 2;
                    KitDraw.batch(f.g, () -> {
                        for (int a = 0; a < 48; a++) {
                            double ang = Math.PI * 2 * a / 48;
                            int px = cx + (int) Math.round(r * Math.cos(ang));
                            int py = cy + (int) Math.round(r * Math.sin(ang));
                            f.g.fill(px, py, px + 1, py + 1, ink);
                        }
                    });
                    KitDraw.line(f.g, cx - r * 7 / 10, cy + r * 7 / 10, cx + r * 7 / 10, cy - r * 7 / 10, ink);
                } else if (!c.greyed()) {
                    net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryThumbs.draw(f.g, thumb.x() + 1, thumb.y() + 1, thumb.right() - 1, thumb.bottom() - 1,
                            c.p(), st.choiceForm(st.slot), st.slot, picked);
                }
                if (text.badge()) {
                    starBadge(f, tr.right() - STAR - 2, tr.y() + 2);
                }
                int ly = thumb.bottom() + 3;
                for (String line : text.lines()) {
                    f.g.drawString(f.font(), line, tr.x() + (tr.w() - f.font().width(line)) / 2, ly, on ? t.accent() : ink, false);
                    ly += 10;
                }
                if (!sub.getString().isEmpty()) {
                    String s = LabelFit.cut(sub.getString(), tr.w() - 4, f.font()::width);
                    f.g.drawString(f.font(), s, tr.x() + (tr.w() - f.font().width(s)) / 2, thumb.bottom() + 3 + 10 * nameLines, ink, false);
                }
                if (c.greyed()) {
                    f.g.fill(tr.x() + 1, tr.y() + 1, tr.right() - 1, tr.bottom() - 1, (t.paper() & 0xFFFFFF) | 0x99000000);
                }
            }
            String id = "gallery:tile:" + n;
            f.target(id, tr, starred ? List.of(label, Component.translatable(KEY + "badge.star")) : List.of(label), c.greyed() ? null : () -> st.choose(picked));
            if (drawn && f.focused(id)) {
                t.drawFocus(f.g, tr);
            }
            if (!c.greyed() && (f.hovered(tr) || f.focused(id))) {
                st.hoverNow = st.form.key() + ":" + st.slot.key() + ":" + tile.kind() + ":" + tile.piece();
                st.hoverChoice = picked;
                st.hoverTile = tile;
            }
            n++;
        }
        return y + ((n + cols - 1) / cols) * (th + TILE_GAP);
    }

    /** The pointed-at (or else the chosen) variant of the slot. */
    @Nullable
    private static SlotLooks.Tile shownTile(GalleryState st, GalleryState.Ctx c) {
        if (st.slot == null) {
            return null;
        }
        SlotChoice cur = st.choice(c.p());
        return st.hoverTile != null ? st.hoverTile : st.tiles(c).stream().filter(k -> chosen(k, cur)).findFirst().orElse(null);
    }

    /** "Horns · Veldora": the slot and the pointed-at (or chosen) variant. */
    static Component describeName(GalleryState st, GalleryState.Ctx c) {
        SlotLooks.Tile tile = shownTile(st, c);
        if (tile == null) {
            return st.slot == null ? Component.empty() : slotName(st.slot);
        }
        Component name = switch (tile.kind()) {
            case RACE -> {
                List<String> raceIn = st.raceIn(c);
                yield raceIn.isEmpty() ? Component.translatable(KEY + "value.race") : raceName(raceIn);
            }
            case NONE -> Component.translatable(KEY + "value.none");
            case PIECE -> pieceName(tile.piece());
        };
        return Component.empty().append(slotName(st.slot)).append(" \u00b7 ").append(name);
    }

    /** The one sentence about that variant: the race look, nothing, or the piece's own line when it has one; empty otherwise. */
    static Component describeText(GalleryState st, GalleryState.Ctx c) {
        SlotLooks.Tile tile = shownTile(st, c);
        if (tile == null) {
            return Component.empty();
        }
        String key = switch (tile.kind()) {
            case RACE -> KEY + "desc.race";
            case NONE -> KEY + "desc.none";
            case PIECE -> "supernaturalbloodlines.raceform.piece." + tile.piece() + ".desc";
        };
        return Language.getInstance().has(key) ? Component.translatable(key) : Component.empty();
    }

    /** "1 variant" or "N variants". */
    static Component variantCount(int n) {
        return Component.translatable(KEY + (n == 1 ? "variant" : "variants"), n);
    }

    /** The eight colours and "own colour" (a crossed swatch), then Custom (owner 2026-12-13), on one line with their label when they fit and under it when not. */
    static int colour(HubScreen.Frame f, GalleryState st, GalleryState.Ctx c, int x, int y, int w) {
        if (st.slot == Slot.EYES && c.rankEyes()) {
            // a werewolf-like colours its own eyes even when its race offers no eye piece (owner 2026-12-13: Rank, the palette, Custom)
            return eyeColours(f, st, c, x, y, w);
        }
        if (st.slot == null || !raceOpen(st, c, st.slot)) {
            return y;
        }
        if (st.slot == Slot.EYES) {
            return eyeColours(f, st, c, x, y, w);
        }
        if (st.slot == Slot.BODY || (GalleryState.drakeTree(st.form, c.race()) || st.bodyOn(c).isPresent()) && !st.slot.colourOnly()) {
            // a body is picked whole (its colours are its own): a swatch would do nothing
            return y;
        }
        HubTheme t = f.theme();
        SlotChoice cur = st.choice(c.p());
        boolean live = !c.greyed();
        Component label = Component.translatable(KEY + "colour");
        // owner 2026-12-13 (round 3): one Colour row, the type's own colours first, then the palette, then Custom
        List<Swatch> types = typeSwatches(st, c, cur);
        if (st.slot == Slot.HAIR) {
            // the hair colours are the type's swatches, Custom included
            y = swatchRow(f, st, c, "gallery:type:", label, types, x, y, w);
            return SlotChoice.isCustom(cur.tint()) && live ? colourBars(f, st, x, y, w, cur.tint() & 0xFFFFFF, rgb -> st.choose(cur.withTint(SlotChoice.custom(rgb)))) : y;
        }
        if (types.size() < 2) {
            types = List.of();
        }
        if (cur.pieces().orElse(List.of()).stream().anyMatch(net.ofatech.supernaturalbloodlines.core.raceform.PieceNames.PAINTED_PIECES::contains)) {
            // painted in several real colours (a harpy's feathers and their gold tips): a swatch would multiply over all of them; only its own colours
            return swatchRow(f, st, c, "gallery:type:", label, types, x, y, w);
        }
        if (!st.slot.colourOnly()) {
            List<Integer> palette = SlotCatalog.palette(cur.pieces().orElse(List.of()).stream().findFirst().orElse(st.star(c)));
            boolean custom = SlotChoice.isCustom(cur.tint());
            List<Swatch> row = new ArrayList<>(types);
            if (row.isEmpty()) {
                row.add(new Swatch(-1, cur.tint() == -1, false, Component.translatable(KEY + "colour.own"), with(cur, -1, cur.up(), cur.forward(), cur.size(), cur.hideArmour())));
            }
            for (int i = 0; i < palette.size(); i++) {
                row.add(new Swatch(palette.get(i), cur.tint() == i, false, Component.literal(String.format("#%06X", palette.get(i))), with(cur, i, cur.up(), cur.forward(), cur.size(), cur.hideArmour())));
            }
            int start = custom ? cur.tint() & 0xFFFFFF : palette.isEmpty() ? 0x808080 : palette.getFirst();
            row.add(new Swatch(start, custom, true, Component.translatable(KEY + "colour.custom"), with(cur, SlotChoice.custom(start), cur.up(), cur.forward(), cur.size(), cur.hideArmour())));
            y = swatchRow(f, st, c, "gallery:swatch:", label, row, x, y, w);
            return custom && live ? colourBars(f, st, x, y, w, cur.tint() & 0xFFFFFF, rgb -> st.choose(cur.withTint(SlotChoice.custom(rgb)))) : y;
        }
        int lw = f.font().width(label) + 6;
        List<Integer> palette = SlotCatalog.palette(cur.pieces().orElse(List.of()).stream().findFirst().orElse(st.star(c)));
        int step = SWATCH + 3;
        boolean custom = !st.slot.colourOnly();
        int count = palette.size() + 1 + (custom ? 1 : 0);
        boolean inline = lw + count * step <= w;
        if (f.whole(y, 10)) {
            f.g.drawString(f.font(), label, x, y + (inline ? 1 : 0), t.accent(), false);
        }
        int sx = inline ? x + lw : x;
        int sy = inline ? y : y + 11;
        int perRow = Math.max(1, (w - (inline ? lw : 0) + 3) / step);
        for (int i = -1; i < palette.size() + (custom ? 1 : 0); i++) {
            int idx = i + 1;
            Rect sw = new Rect(sx + (idx % perRow) * step, sy + (idx / perRow) * step, SWATCH, SWATCH);
            boolean isCustom = custom && i == palette.size();
            int tint = isCustom ? (SlotChoice.isCustom(cur.tint()) ? cur.tint() : SlotChoice.custom(palette.getFirst())) : i >= 0 && st.slot.colourOnly() ? palette.get(i) : i;
            boolean on = isCustom ? SlotChoice.isCustom(cur.tint()) : cur.tint() == tint;
            if (f.whole(sw.y(), sw.h())) {
                if (isCustom) {
                    customSwatch(f, sw, SlotChoice.isCustom(cur.tint()) ? cur.tint() & 0xFFFFFF : -1);
                } else if (i < 0) {
                    BookKit.inset(f, sw);
                    KitDraw.line(f.g, sw.x() + 1, sw.bottom() - 2, sw.right() - 2, sw.y() + 1, t.muted());
                } else {
                    f.g.fill(sw.x(), sw.y(), sw.right(), sw.bottom(), 0xFF000000 | palette.get(i));
                }
                f.g.renderOutline(sw.x(), sw.y(), sw.w(), sw.h(), on || f.hovered(sw) ? t.accent() : t.muted());
                if (on) {
                    f.g.renderOutline(sw.x() - 1, sw.y() - 1, sw.w() + 2, sw.h() + 2, t.accent());
                }
            }
            String id = "gallery:swatch:" + i;
            Component name = isCustom ? Component.translatable(KEY + "colour.custom") : i < 0 ? Component.translatable(KEY + "colour.own") : Component.literal(String.format("#%06X", palette.get(i)));
            f.target(id, sw, List.of(label, name), live ? () -> st.choose(with(cur, tint, cur.up(), cur.forward(), cur.size(), cur.hideArmour())) : null);
            if (f.focused(id)) {
                t.drawFocus(f.g, sw);
            }
        }
        int rows = (count + perRow - 1) / perRow;
        int below = sy + rows * step + 2;
        if (st.slot.colourOnly()) {
            int tint = GalleryState.drakeTree(st.form, c.race()) ? ShowLooks.drakeTint(c.p().getData(AppearanceSaved.LOOKS).of(st.form), st.slot) : cur.tint();
            int rgb = tint >= 0 ? tint : st.bodyOn(c).isPresent() ? palette.getFirst() : ShowLooks.base(st.slot);
            f.g.drawString(f.font(), Component.translatable(KEY + "wolf.fur.custom_now", String.format("#%06X", rgb)), x, below, t.ink(), false);
            return colourBars(f, st, x, below + 14, w, rgb, value -> st.choose(with(cur, value, 0, 0, 100, false)));
        }
        if (SlotChoice.isCustom(cur.tint()) && live) {
            return colourBars(f, st, x, below, w, cur.tint() & 0xFFFFFF, rgb -> st.choose(cur.withTint(SlotChoice.custom(rgb))));
        }
        return below;
    }

    /** The Custom swatch: the colour chosen (or a hue strip when none yet) with a hue strip along its bottom edge, the picker's own mark, as the fur's. */
    static void customSwatch(HubScreen.Frame f, Rect sw, int rgb) {
        f.g.fill(sw.x(), sw.y(), sw.right(), sw.bottom(), 0xFF000000 | (rgb >= 0 ? rgb : 0x808080));
        for (int k = 0; k < sw.w(); k++) {
            f.g.fill(sw.x() + k, sw.bottom() - 3, sw.x() + k + 1, sw.bottom() - 1, 0xFF000000 | FurColours.fromHsb(k / (float) sw.w(), 1f, 1f));
        }
    }

    /** One swatch of a colour row: what it shows, whether it is the one worn, its tooltip, and what picking it chooses. */
    private record Swatch(int rgb, boolean on, boolean custom, Component name, SlotChoice picked) {
    }

    /** Draws a labelled row of swatches; returns the y under it. Pointing at a swatch shows it on the big picture. */
    private static int swatchRow(HubScreen.Frame f, GalleryState st, GalleryState.Ctx c, String idBase, Component label, List<Swatch> row, int x, int y, int w) {
        if (row.isEmpty()) {
            return y;
        }
        HubTheme t = f.theme();
        boolean live = !c.greyed();
        int lw = Math.max(f.font().width(Component.translatable(KEY + "type.sclera")), f.font().width(label)) + 6;
        if (f.whole(y, 10)) {
            f.g.drawString(f.font(), label, x, y + 1, t.accent(), false);
        }
        int step = SWATCH + 3;
        int perRow = Math.max(1, (w - lw + 3) / step);
        for (int i = 0; i < row.size(); i++) {
            Swatch s = row.get(i);
            Rect sw = new Rect(x + lw + (i % perRow) * step, y + (i / perRow) * step, SWATCH, SWATCH);
            if (f.whole(sw.y(), sw.h())) {
                if (s.custom()) {
                    customSwatch(f, sw, s.on() ? s.rgb() : -1);
                } else if (s.rgb() < 0) {
                    // the piece's own colour: a crossed swatch
                    BookKit.inset(f, sw);
                    KitDraw.line(f.g, sw.x() + 1, sw.bottom() - 2, sw.right() - 2, sw.y() + 1, t.muted());
                } else {
                    f.g.fill(sw.x(), sw.y(), sw.right(), sw.bottom(), 0xFF000000 | s.rgb());
                }
                f.g.renderOutline(sw.x(), sw.y(), sw.w(), sw.h(), s.on() || f.hovered(sw) ? t.accent() : t.muted());
                if (s.on()) {
                    f.g.renderOutline(sw.x() - 1, sw.y() - 1, sw.w() + 2, sw.h() + 2, t.accent());
                }
            }
            String id = idBase + i;
            f.target(id, sw, List.of(label, s.name()), live ? () -> {
                if (idBase.startsWith("gallery:eye:")) {
                    eyeColourPicked(st, c, s.picked());
                } else {
                    st.choose(s.picked());
                }
            } : null);
            if (f.focused(id)) {
                t.drawFocus(f.g, sw);
            }
            if (live && (f.hovered(sw) || f.focused(id))) {
                st.hoverNow = st.form.key() + ":" + st.slot.key() + ":" + id;
                st.hoverChoice = s.picked();
                st.hoverTile = s.picked().pieces().filter(l -> !l.isEmpty()).map(l -> new SlotLooks.Tile(SlotLooks.Kind.PIECE, l.getFirst())).orElse(null);
            }
        }
        return y + ((row.size() + perRow - 1) / perRow) * step + 2;
    }

    /**
     * The colours of the chosen type (owner 2026-12-13: the palette is colour) outside Eyes: one swatch per colour the type comes in (its members, picking which wears
     * that member) and, for hair, Custom. None for a piece that is a type of its own. The Colour row starts with them.
     */
    static List<Swatch> typeSwatches(GalleryState st, GalleryState.Ctx c, SlotChoice cur) {
        String worn = cur.pieces().orElse(List.of()).stream().findFirst().orElse(st.star(c));
        if (worn.isEmpty() && st.slot == Slot.HAIR) {
            // the hair colours are the slot's palette even before one is picked: the player's own hair has no tile of its own
            worn = st.variants(c).stream().filter(p -> ColourGroups.of(p).isPresent()).findFirst().orElse("");
        }
        var group = ColourGroups.of(worn);
        if (group.isEmpty()) {
            return List.of();
        }
        var g = group.get();
        List<String> offered = st.members(c).stream().filter(g.members()::contains).toList();
        boolean hair = st.slot == Slot.HAIR;
        boolean custom = SlotChoice.isCustom(cur.tint()) || !hair && cur.tint() >= 0;
        List<Swatch> row = new ArrayList<>();
        int at = g.members().indexOf(worn);
        for (String m : offered) {
            int rgb = g.iris().get(g.members().indexOf(m));
            if (rgb >= 0 && row.stream().noneMatch(s -> s.rgb() == rgb)) {
                SlotChoice picked = st.slot.colourOnly() ? ShowLooks.choice(m) : SlotLooks.choiceFor(new SlotLooks.Tile(SlotLooks.Kind.PIECE, m), cur).withTint(-1);
                boolean on = !custom && at >= 0 && cur.pieces().isPresent() && g.iris().get(at) == rgb;
                row.add(new Swatch(rgb, on, false, Component.literal(pieceName(m).getString() + String.format(" #%06X", rgb)), picked));
            }
        }
        if (hair) {
            String keep = at >= 0 ? worn : g.members().getFirst();
            int rgb = custom ? cur.tint() & 0xFFFFFF : g.iris().get(Math.max(0, at));
            row.add(new Swatch(rgb, custom, true, Component.translatable(KEY + "colour.custom"),
                    SlotLooks.choiceFor(new SlotLooks.Tile(SlotLooks.Kind.PIECE, keep), cur).withTint(SlotChoice.custom(rgb))));
        }
        return row;
    }

    /**
     * The Eyes slot's colours (owner 2026-12-13): an Iris row and a Sclera row for the eye type worn, each its members' colours, the slot's palette and Custom; on a
     * werewolf-like's or a vampire's own eyes (no eye piece) the first iris swatch is the default, the rank's colour ("Rank") or the skin's own. A pure vampire's own eyes
     * are coloured by the Vampire eyes pickers instead. Returns the y under them.
     */
    static int eyeColours(HubScreen.Frame f, GalleryState st, GalleryState.Ctx c, int x, int y, int w) {
        HubTheme t = f.theme();
        SlotChoice cur = st.choice(c.p());
        String worn = cur.pieces().map(pieces -> pieces.stream().findFirst().orElse("")).orElseGet(() -> st.star(c));
        boolean ownEyes = worn.isEmpty();
        boolean wolfOwnEyes = ownEyes && c.werewolf();
        if (ownEyes && !c.rankEyes()) {
            // no eye piece: a pure vampire's eyes are the Vampire eyes pickers'; anyone else has nothing to colour
            return y;
        }
        // the Glow (flare) box ticked: the rows show the flare's colours as chosen (owner 2026-12-18); the calm picks are kept underneath and come back unticked
        boolean box = glowBoxOn(st, c);
        SlotChoice shown = flareShown(c, cur, box, ownEyes);
        boolean natural = worn.equals(net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.NATURAL);
        boolean drake = GalleryState.drakeTree(st.form, c.race());
        var group = ColourGroups.of(worn);
        List<String> offered = group.map(g -> st.members(c).stream().filter(g.members()::contains).toList()).orElse(List.of());
        int[] own = ownEyeColours(worn);
        for (boolean irisRow : new boolean[] {true, false}) {
            int value = irisRow ? shown.tint() : shown.sclera();
            boolean custom = SlotChoice.isCustom(value);
            List<Swatch> row = new ArrayList<>();
            if (wolfOwnEyes) {
                if (irisRow) {
                    // Keep None (or the race default) selected when only its iris colour changes.
                    boolean rank = value == SlotChoice.RANK || value == -1;
                    row.add(new Swatch(rankRgb(c), rank, false, Component.translatable(KEY + "eyes.rank"), cur.withTint(SlotChoice.RANK)));
                }
            } else if (ownEyes) {
                // the default: the Rank swatch (the rank's colour now) for the iris, the kind's own sclera (a hybrid kind's dark one)
                int rgb = irisRow ? rankRgb(c) : VampireLook.isHybrid(c.p()) ? 0x0A0A0A : 0xEBEBEB;
                boolean bareHybrid = VampireLook.isHybrid(c.p()) && net.ofatech.supernaturalbloodlines.core.raceform.EyeLight.hybridUsesGalleryEyes(cur, box);
                SlotChoice picked = irisRow ? SlotLooks.choiceFor(new SlotLooks.Tile(SlotLooks.Kind.RACE, ""), cur).withTint(-1) : cur.withSclera(-1);
                row.add(new Swatch(rgb, !custom && !bareHybrid, false, Component.translatable(KEY + (irisRow ? "eyes.rank" : "eyes.default_sclera")), picked));
            } else if (group.isPresent()) {
                var g = group.get();
                if (irisRow && c.rankEyes()) {
                    // a werewolf-like's Iris row always starts with Rank (owner 2026-12-13): back to its own eyes in the rank's colour, the race's look
                    SlotChoice rank = new SlotChoice(java.util.Optional.empty(), -1, cur.up(), cur.forward(), cur.size(), cur.hideArmour(), cur.sclera());
                    row.add(new Swatch(rankRgb(c), value == SlotChoice.RANK || !custom && cur.pieces().isEmpty(), false, Component.translatable(KEY + "eyes.rank"), rank));
                }
                int at = g.members().indexOf(worn);
                for (String m : offered) {
                    int rgb = (irisRow ? g.iris() : g.sclera()).get(g.members().indexOf(m));
                    if (rgb < 0 || row.stream().anyMatch(s -> s.rgb() == rgb)) {
                        continue;
                    }
                    String member = ColourGroups.pick(g, irisRow ? rgb : (at >= 0 ? g.iris().get(at) : -2), irisRow ? (at >= 0 ? g.sclera().get(at) : -2) : rgb, offered);
                    SlotChoice base = SlotLooks.choiceFor(new SlotLooks.Tile(SlotLooks.Kind.PIECE, member.isEmpty() ? m : member), cur);
                    SlotChoice picked = irisRow ? base.withTint(-1) : base.withSclera(-1);
                    boolean on = value == -1 && at >= 0 && (!(irisRow && c.rankEyes()) || cur.pieces().isPresent()) && (irisRow ? g.iris() : g.sclera()).get(at) == rgb;
                    row.add(new Swatch(rgb, on, false, Component.literal(pieceName(member.isEmpty() ? m : member).getString() + String.format(" #%06X", rgb)), picked));
                }
            } else if (own[irisRow ? 0 : 1] >= 0) {
                SlotChoice picked = irisRow ? cur.withTint(-1) : cur.withSclera(-1);
                row.add(new Swatch(own[irisRow ? 0 : 1], value == -1, false, Component.translatable(KEY + "colour.own"), picked));
            }
            if (natural && irisRow && net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.rankSwatch(net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.EyeMood.kind(c.p()))) {
                // a werewolf-like's Natural (owner 2026-12-14): Rank keeps Natural, the iris in the rank's colour while calm
                row.add(new Swatch(rankRgb(c), value == SlotChoice.RANK, false, Component.translatable(KEY + "eyes.rank"), cur.withTint(SlotChoice.RANK)));
            }
            if (ownEyes || net.ofatech.supernaturalbloodlines.core.raceform.EyeLight.colourMark(worn)) {
                int skin = SlotChoice.SKIN_COLOUR;
                SlotChoice picked = irisRow ? cur.withTint(skin) : cur.withSclera(skin);
                // None on a hybrid already shows the bare skin, so its skin swatch reads as chosen
                boolean bare = ownEyes && VampireLook.isHybrid(c.p()) && !custom && cur.pieces().isPresent() && !box;
                // Natural with no colour of its own (-1) is the skin's too
                row.addFirst(new Swatch(-1, value == skin || bare || (natural || wolfOwnEyes && !irisRow) && value == -1, false, Component.translatable(KEY + "colour.skin"), picked));
            }
            if (!drake) {
                // the slot's palette and Custom: any colour, as a Custom value (drawn by the eye's mask, the body's ramps or the skin's own eyes)
                for (int rgb : SlotCatalog.PALETTE) {
                    if (row.stream().noneMatch(s -> s.rgb() == rgb)) {
                        SlotChoice picked = irisRow ? cur.withTint(SlotChoice.custom(rgb)) : cur.withSclera(SlotChoice.custom(rgb));
                        row.add(new Swatch(rgb, custom && (value & 0xFFFFFF) == rgb, false, Component.literal(String.format("#%06X", rgb)), picked));
                    }
                }
                int start = custom ? value & 0xFFFFFF : row.stream().mapToInt(Swatch::rgb).filter(rgb -> rgb >= 0).findFirst().orElse(0x808080);
                boolean customOn = custom && SlotCatalog.PALETTE.stream().noneMatch(p -> p == (value & 0xFFFFFF));
                row.add(new Swatch(start, customOn, true, Component.translatable(KEY + "colour.custom"),
                        irisRow ? cur.withTint(SlotChoice.custom(start)) : cur.withSclera(SlotChoice.custom(start))));
            }
            if (row.size() < 2) {
                continue;
            }
            y = swatchRow(f, st, c, "gallery:eye:" + (irisRow ? "iris:" : "sclera:"), Component.translatable(KEY + "type." + (irisRow ? "iris" : "sclera")), row, x, y, w);
            // the flare's colours shown while the box is ticked are not for editing: no bars for them
            if (custom && !c.greyed() && !(box && flareOwnsIris(c))) {
                y = colourBars(f, st, x, y, w, value & 0xFFFFFF, rgb -> eyeColourPicked(st, c, irisRow ? cur.withTint(SlotChoice.custom(rgb)) : cur.withSclera(SlotChoice.custom(rgb))));
            }
        }
        if (c.rankEyes()) {
            y = PageKit.wrapped(f, Component.translatable(KEY + (VampireLook.isHybrid(c.p()) ? "eyes.flare_hybrid" : "eyes.flare_wolf")), x, y + 1, w, t.muted()) + 3;
        }
        return y;
    }

    /** The colour of the player's rank now (the Rank swatch), a neutral gold without one. */
    private static int rankRgb(GalleryState.Ctx c) {
        return net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.WolfEyes.colourOf(c.p()).map(r -> r.core() & 0xFFFFFF).orElse(0xE6B422);
    }

    /** The iris and sclera colours (0xrrggbb, -1 none) an eye piece that is a type of its own paints. */
    private static int[] ownEyeColours(String piece) {
        if (!net.ofatech.supernaturalbloodlines.core.raceform.PieceNames.FACE.contains(piece)) {
            return new int[] {-1, -1};
        }
        int[] m = net.ofatech.supernaturalbloodlines.core.raceform.FaceMask.eyeColours(piece);
        return new int[] {m[0] >>> 24 == 0 ? -1 : m[0] & 0xFFFFFF, m[1] >>> 24 == 0 ? -1 : m[1] & 0xFFFFFF};
    }

    /** The note over a greyed list: the true form is a body of ours, its own variants come later. */
    static int greyNote(HubScreen.Frame f, GalleryState.Ctx c, int x, int y, int w, int color) {
        if (!c.greyed()) {
            return y;
        }
        Component name = c.race().bodyName().getString().isEmpty() ? Component.translatable(KEY + "body.unnamed") : c.race().bodyName();
        return PageKit.wrapped(f, Component.translatable(KEY + "body.note", name), x, y, w, color) + 3;
    }

    // ---- the other sections --------------------------------------------------------------------------------------------------------------------

    private static FaceFit faceFit(LocalPlayer p) {
        return p.getData(AppearanceSaved.FACE_FIT);
    }

    private static int faceStep(HubScreen.Frame f, GalleryState.Ctx c, String key, int index, int x, int y, int w, int ink, boolean dots) {
        FaceFit fit = faceFit(c.p());
        int v = fit.value(index);
        return stepRow(f, "gallery:face:" + key, Component.translatable(STUDIO + "face." + key), Integer.toString(v), true, true,
                () -> GalleryState.send(new AppearanceNet.Face(faceFit(c.p()).with(index, v - 1))), () -> GalleryState.send(new AppearanceNet.Face(faceFit(c.p()).with(index, v + 1))),
                x, y, w, ink, dots);
    }

    /** A Face fit setting with a few named values (0 is automatic): the stepper shows the name and stays inside {@code 0 .. count - 1}. */
    private static int faceChoice(HubScreen.Frame f, GalleryState.Ctx c, String key, int index, int count, int x, int y, int w, int ink, boolean dots) {
        int v = Math.max(0, Math.min(count - 1, faceFit(c.p()).value(index)));
        return stepRow(f, "gallery:face:" + key, Component.translatable(STUDIO + "face." + key), Component.translatable(STUDIO + "face." + key + "." + v).getString(), v > 0, v < count - 1,
                () -> GalleryState.send(new AppearanceNet.Face(faceFit(c.p()).with(index, v - 1))), () -> GalleryState.send(new AppearanceNet.Face(faceFit(c.p()).with(index, v + 1))),
                x, y, w, ink, dots);
    }

    /**
     * The player's head front, enlarged to fill a box of square pixels (nearest neighbour): the skin's face and hat layer with what is drawn on them now (our marks,
     * Vampirism's eyes and fangs, each at the player's fit), and thin outlines round the eyes, the mouth and the hair line the fit gives. It is built again when a
     * stepper changes. Returns the y under it and its legend; unchanged y when the race forms part gives no picture.
     */
    static int facePreview(HubScreen.Frame f, GalleryState.Ctx c, int x, int y, int w) {
        Optional<FaceView> shot = StudioHooks.faceView(c.p().getUUID());
        if (shot.isEmpty()) {
            return y;
        }
        HubTheme t = f.theme();
        FaceView view = shot.get();
        int s = Math.max(3, Math.min(10, (w - 10) / 8));
        int size = s * 8;
        int bx = x + (w - size) / 2;
        int by = y + 2;
        Rect frame = new Rect(bx - 3, by - 3, size + 6, size + 6);
        if (f.visible(frame)) {
            BookKit.inset(f, frame);
            KitDraw.batch(f.g, () -> {
                for (int py = 0; py < 8; py++) {
                    for (int px = 0; px < 8; px++) {
                        f.g.fill(bx + px * s, by + py * s, bx + (px + 1) * s, by + (py + 1) * s, view.pixels()[py * 8 + px]);
                    }
                }
            });
            // the outlines are bright hues of their own: the face under them can be any colour, dark red included
            FaceMap m = view.map();
            FaceMap.Eyes e = m.eyes();
            // the iris and the sclera of each eye in two colours
            for (boolean left : new boolean[] {true, false}) {
                outlineColumns(f, bx, by, s, e, e.scleraColumns(left), OUTLINE_SCLERA);
                outlineColumns(f, bx, by, s, e, e.irisColumns(left), OUTLINE_IRIS);
            }
            FaceMap.Mouth mo = m.mouth();
            outline(f, bx + mo.x0() * s - 1, by + mo.row() * s - 1, (mo.x1() - mo.x0() + 1) * s + 2, s + 2, OUTLINE_MOUTH);
            if (m.hairLine() >= 0) {
                int ly = by + (m.hairLine() + 1) * s;
                KitDraw.batch(f.g, () -> {
                    for (int dx = 0; dx < size; dx += 4) {
                        f.g.fill(bx + dx, ly, bx + Math.min(size, dx + 2), ly + 1, 0xFF000000);
                        f.g.fill(bx + dx, ly - 1, bx + Math.min(size, dx + 2), ly, OUTLINE_HAIR);
                    }
                });
            }
        }
        y = frame.bottom() + 4;
        Component[] words = {Component.translatable(STUDIO + "face.legend.iris"), Component.translatable(STUDIO + "face.legend.sclera"), Component.translatable(STUDIO + "face.legend.mouth"),
                Component.translatable(STUDIO + "face.legend.hair")};
        int[] colours = {OUTLINE_IRIS, OUTLINE_SCLERA, OUTLINE_MOUTH, OUTLINE_HAIR};
        int total = -8;
        for (Component word : words) {
            total += f.font().width(word) + 8 + 8;
        }
        if (total <= w && f.whole(y, 10)) {
            int wx = x + (w - total) / 2;
            for (int i = 0; i < words.length; i++) {
                f.g.fill(wx, y + 1, wx + 6, y + 7, 0xFF000000);
                f.g.fill(wx + 1, y + 2, wx + 5, y + 6, colours[i]);
                f.g.drawString(f.font(), words[i], wx + 9, y, t.ink(), false);
                wx += f.font().width(words[i]) + 8 + 8;
            }
        }
        return PageKit.wrapped(f, Component.translatable(STUDIO + "face.preview"), x, y + 11, w, t.muted()) + 3;
    }

    private static final int OUTLINE_IRIS = 0xFF35E0FF;
    private static final int OUTLINE_SCLERA = 0xFFFF5CF0;
    private static final int OUTLINE_MOUTH = 0xFFFFD23A;
    private static final int OUTLINE_HAIR = 0xFFFFFFFF;

    /** An outline round these face columns of an eye (one box over the run of columns, as tall as the eyes). */
    private static void outlineColumns(HubScreen.Frame f, int bx, int by, int s, FaceMap.Eyes e, int[] columns, int color) {
        if (columns.length == 0) {
            return;
        }
        int lo = Integer.MAX_VALUE;
        int hi = Integer.MIN_VALUE;
        for (int cx : columns) {
            lo = Math.min(lo, cx);
            hi = Math.max(hi, cx);
        }
        outline(f, bx + lo * s - 1, by + e.row() * s - 1, (hi - lo + 1) * s + 2, e.height() * s + 2, color);
    }

    /** A one-pixel outline with a dark edge outside it, so that it reads on a face of any colour. */
    private static void outline(HubScreen.Frame f, int x, int y, int w, int h, int color) {
        f.g.renderOutline(x - 1, y - 1, w + 2, h + 2, 0xFF000000);
        f.g.renderOutline(x, y, w, h, color);
    }

    /** The Face fit: where the marks sit on the face, a live picture of the head, nine steppers, "Back to automatic" and what was found on the skin. */
    static int face(HubScreen.Frame f, GalleryState.Ctx c, int x, int y, int w, int ink, int muted, boolean dots) {
        HubTheme t = f.theme();
        y = facePreview(f, c, x, y, w);
        y = PageKit.wrapped(f, Component.translatable(STUDIO + "face.about"), x, y, w, muted) + 3;
        y = caps(f, Component.translatable(STUDIO + "face.eyes"), x, y, t.accent());
        y = faceStep(f, c, "eye_row", FaceFit.EYE_ROW, x, y, w, ink, dots);
        y = faceStep(f, c, "gap", FaceFit.GAP, x, y, w, ink, dots);
        y = faceStep(f, c, "width", FaceFit.WIDTH, x, y, w, ink, dots);
        y = faceStep(f, c, "height", FaceFit.HEIGHT, x, y, w, ink, dots);
        y = faceChoice(f, c, "iris_side", FaceFit.IRIS_SIDE, 4, x, y, w, ink, dots);
        y = faceChoice(f, c, "iris_width", FaceFit.IRIS_WIDTH, 3, x, y, w, ink, dots);
        y = faceStep(f, c, "left_x", FaceFit.LEFT_X, x, y, w, ink, dots);
        y = faceStep(f, c, "right_x", FaceFit.RIGHT_X, x, y, w, ink, dots);
        y += 3;
        y = caps(f, Component.translatable(STUDIO + "face.mouth"), x, y, t.accent());
        y = faceStep(f, c, "mouth_row", FaceFit.MOUTH_ROW, x, y, w, ink, dots);
        y = faceStep(f, c, "mouth_x", FaceFit.MOUTH_X, x, y, w, ink, dots);
        y = faceStep(f, c, "hair_row", FaceFit.HAIR_ROW, x, y, w, ink, dots);
        y += 4;
        Component auto = Component.translatable(STUDIO + "face.auto");
        y += 1;
        BookKit.link(f, "gallery:face:auto", auto, x, y, List.of(auto), () -> GalleryState.send(new AppearanceNet.Face(FaceFit.AUTO)));
        y += 14;
        Optional<FaceMap> found = StudioHooks.faceOf(c.p().getUUID());
        Component text = found.map(m -> m.eyes().found()
                ? Component.translatable(STUDIO + "face.found", m.eyes().row() + 1, m.mouth().row() + 1,
                        m.hairLine() < 0 ? Component.translatable(STUDIO + "face.found_none") : Component.literal(String.valueOf(m.hairLine() + 1)))
                : Component.translatable(STUDIO + "face.not_found")).orElse(Component.translatable(STUDIO + "face.unread"));
        return PageKit.wrapped(f, text, x, y, w, muted);
    }

    private static int stepOption(HubScreen.Frame f, String id, Component label, int value, IntConsumer set, int x, int y, int w, int ink, boolean dots) {
        return stepRow(f, id, label, Integer.toString(value), value > 0, true, () -> set.accept(Math.max(0, value - 1)), () -> set.accept(value + 1), x, y, w, ink, dots);
    }

    static LookPreset.Vampire vampireNow(LocalPlayer p) {
        if (GalleryState.devVampire && GalleryState.devVampireLook != null) {
            return GalleryState.devVampireLook;
        }
        return VampireLook.read(p).orElse(new LookPreset.Vampire(0, 0, false));
    }

    static Component vampireTabName(GalleryModel.VampireTab tab) {
        return Component.translatable(KEY + "vampire." + tab.key());
    }

    /** What a Vampirism tile is called: "Eyes 3", "None" for Vampirism's own blank type, "Glowing" / "Not glowing". */
    static Component vampireTileName(GalleryModel.VampireTab tab, int index) {
        return switch (tab) {
            case FANGS -> index == GalleryModel.BLANK_FANGS ? Component.translatable(KEY + "value.none") : Component.translatable(KEY + "vampire.fangs_n", index + 1);
            case EYES -> Component.translatable(KEY + "vampire.style.one");
            case GLOW -> Component.translatable(KEY + (index == 0 ? "vampire.glow_on" : "vampire.glow_off"));
        };
    }

    /** What the slot row of Eyes or Mouth reads for a vampire kind whose race has nothing there: the eye style, or the fangs. */
    static Component vampireValue(GalleryModel.VampireTab tab, LookPreset.Vampire v) {
        return tab == GalleryModel.VampireTab.FANGS ? vampireTileName(tab, v.fang()) : vampireTileName(tab, EyeStyle.of(v.eye()).ordinal());
    }

    /**
     * Vampirism's tiles in a race slot of a vampire kind: the eye styles under Eyes (then their colour, own or dark) or the fangs under Mouth, one tile each, showing
     * the player's own face wearing it, fitted to their skin, the one they wear starred. {@code heading}: the race's own tiles are above, so these get a heading.
     * Choosing sends what Vampirism (or a hybrid's own record) keeps; hovering a tile shows it on the preview.
     */
    static int vampireTiles(HubScreen.Frame f, GalleryState st, GalleryState.Ctx c, GalleryModel.VampireTab tab, List<Integer> shown, boolean heading, int x, int y, int w, int cols) {
        HubTheme t = f.theme();
        int ink = cardInk(t);
        LookPreset.Vampire now = vampireNow(c.p());
        if (heading) {
            y = caps(f, Component.translatable(KEY + "vampire.heading." + tab.key()), x, y, t.accent());
        }
        int count = shown.size();
        // the eye styles have long names ("Iris colour, white sclera"): wider tiles, up to three lines
        int maxLines = tab == GalleryModel.VampireTab.EYES ? 3 : 2;
        cols = tab == GalleryModel.VampireTab.EYES ? Math.min(cols, 3) : cols;
        int tw = (w - (cols - 1) * TILE_GAP) / cols;
        int thumbH = Math.max(22, Math.min(tw - 6, 46));
        int nameLines = 1;
        for (int i : shown) {
            nameLines = Math.max(nameLines, LabelFit.wrap(vampireTileName(tab, i).getString(), tw - 4, maxLines, f.font()::width).size());
        }
        int th = thumbH + 8 + 10 * nameLines;
        y += 2;
        for (int k = 0; k < count; k++) {
            int n = shown.get(k);
            Rect tr = new Rect(x + (k % cols) * (tw + TILE_GAP), y + (k / cols) * (th + TILE_GAP), tw, th);
            // the eyes are one tile, the look worn now; its colours are the pickers under it
            boolean on = tab == GalleryModel.VampireTab.EYES || GalleryModel.vampireChosen(tab, n, now);
            LookPreset.Vampire picked = tab == GalleryModel.VampireTab.EYES ? now : GalleryModel.vampireWith(tab, n, now);
            Component name = vampireTileName(tab, n);
            Component label = name;
            boolean drawn = f.visible(tr);
            if (drawn) {
                BookKit.card(f, tr, on ? t.accent() : 0);
                Rect thumb = new Rect(tr.x() + 3, tr.y() + 3, tr.w() - 6, thumbH);
                BookKit.inset(f, thumb);
                // a tile's picture is neutral (#1930): never lit by the Glow (flare) box
                GalleryThumbs.drawVampire(f.g, thumb.x() + 1, thumb.y() + 1, thumb.right() - 1, thumb.bottom() - 1, c.p(), new LookPreset.Vampire(picked.fang(), picked.eye(), false));
                int ly = thumb.bottom() + 3;
                for (String line : LabelFit.wrap(label.getString(), tr.w() - 4, maxLines, f.font()::width)) {
                    f.g.drawString(f.font(), line, tr.x() + (tr.w() - f.font().width(line)) / 2, ly, on ? t.accent() : ink, false);
                    ly += 10;
                }
            }
            String id = "gallery:vtile:" + tab.key() + ":" + n;
            f.target(id, tr, List.of(vampireTabName(tab), name), () -> GalleryState.send(new AppearanceNet.Vampire(picked.fang(), picked.eye(), picked.glowing())));
            if (drawn && f.focused(id)) {
                t.drawFocus(f.g, tr);
            }
            if (f.hovered(tr) || f.focused(id)) {
                st.hoverVamp = picked;
            }
        }
        y += ((count + cols - 1) / cols) * (th + TILE_GAP);
        if (tab == GalleryModel.VampireTab.EYES) {
            y = vampireShades(f, st, c, now, x, y + 2, w);
        }
        return y;
    }

    /**
     * The Glow checkbox at the bottom of the Eyes slot, laid out like the Colour row (the label in the accent, the box after it): a vampire kind's glow (a werewolf-like
     * that glows shows its rank's colour), or a werewolf's rank glow in its human form. Nothing for anyone else or another slot.
     */
    static int glow(HubScreen.Frame f, GalleryState st, GalleryState.Ctx c, int x, int y, int w) {
        if (st.slot != Slot.EYES) {
            return y;
        }
        var kind = net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.EyeMood.kind(c.p());
        boolean witch = kind == net.ofatech.supernaturalbloodlines.core.raceform.EyeLight.Kind.WITCH;
        if (witch) {
            y = witchFlare(f, c, x, y, w);
        } else if (!(c.vampire() || c.werewolf())) {
            // a plain human or a hunter has no flare, so no box
            return y;
        }
        HubTheme t = f.theme();
        if (c.vampire() && !c.rankEyes()) {
            y = PageKit.wrapped(f, Component.translatable(KEY + "eyes.flare_vampire"), x, y, w, t.muted()) + 3;
        }
        // owner 2026-12-18: one box, the flare worn always (a werewolf-like's rank iris glowing, a hybrid kind's dark sclera, a pure vampire's own colour, the Witch flare)
        boolean on = glowBoxOn(st, c);
        Runnable flip = () -> setGlowBox(st, c, !on);
        Component label = Component.translatable(KEY + "eyes.glow");
        Component tip = Component.translatable(KEY + "eyes.glow." + (witch ? "tip_witch" : c.rankEyes() ? "tip_rank" : "tip_vampire"));
        int lw = f.font().width(label) + 6;
        Rect box = new Rect(x + lw, y, SWATCH, SWATCH);
        if (f.whole(y, 10)) {
            f.g.drawString(f.font(), label, x, y + 1, t.accent(), false);
            BookKit.inset(f, box);
            f.g.renderOutline(box.x(), box.y(), box.w(), box.h(), on || f.hovered(box) ? t.accent() : t.muted());
            if (on) {
                f.g.fill(box.x() + 2, box.y() + 2, box.right() - 2, box.bottom() - 2, t.accent());
            }
        }
        Rect hit = new Rect(x, y - 2, lw + SWATCH + 2, ROW + 2);
        f.target("gallery:glow", hit, List.of(PageWidgets.toggleName(label, on), tip), c.greyed() ? null : flip);
        if (f.focused("gallery:glow")) {
            t.drawFocus(f.g, hit);
        }
        return y + SWATCH + 4;
    }

    /** Whether the Glow (flare) box is ticked: in the Eyes choice, or a glow kept from before (Vampirism's Glowing, a hybrid's glow, Werewolves' human-form glow). */
    static boolean glowBoxOn(GalleryState st, GalleryState.Ctx c) {
        return st.flareOn(c.p()) || oldGlow(c);
    }

    private static boolean oldGlow(GalleryState.Ctx c) {
        return c.vampire() ? vampireNow(c.p()).glowing() : c.werewolf() && GalleryState.wolfNow(c.p(), "HUMAN").glowing();
    }

    /** Ticks or unticks the Glow (flare) box: the Eyes choice, and the old glow choice of the kind too so every draw agrees; the tile and the calm picks stay. */
    static void setGlowBox(GalleryState st, GalleryState.Ctx c, boolean on) {
        st.setFlare(c.p(), on);
        setOldGlow(c, on);
    }

    private static void setOldGlow(GalleryState.Ctx c, boolean on) {
        if (c.vampire() && vampireNow(c.p()).glowing() != on) {
            LookPreset.Vampire picked = GalleryModel.vampireWith(GalleryModel.VampireTab.GLOW, on ? 0 : 1, vampireNow(c.p()));
            GalleryState.send(new AppearanceNet.Vampire(picked.fang(), picked.eye(), picked.glowing()));
        } else if (!c.vampire() && c.werewolf() && GalleryState.wolfNow(c.p(), "HUMAN").glowing() != on) {
            LookPreset.Wolf picked = GalleryModel.wolfWith(GalleryModel.WolfTab.GLOW, on ? 0 : 1, GalleryState.wolfSkins("HUMAN"), GalleryState.wolfNow(c.p(), "HUMAN"));
            GalleryState.send(new AppearanceNet.Wolf("HUMAN", picked.skin(), picked.eye(), picked.glowing()));
        }
    }

    /** Whether the kind's flare paints over the iris (a werewolf-like's rank, a witch's flare): a pure vampire's flare is its own colour. */
    static boolean flareOwnsIris(GalleryState.Ctx c) {
        var kind = net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.EyeMood.kind(c.p());
        return kind == net.ofatech.supernaturalbloodlines.core.raceform.EyeLight.Kind.WOLF || kind == net.ofatech.supernaturalbloodlines.core.raceform.EyeLight.Kind.HYBRID
                || kind == net.ofatech.supernaturalbloodlines.core.raceform.EyeLight.Kind.WITCH;
    }

    /**
     * An Iris or Sclera swatch picked: a calm colour. Where the flare paints over the iris, picking one unticks the Glow (flare) box (otherwise the pick would not show);
     * a pure vampire's flare is its own colour, so its box stays.
     */
    static void eyeColourPicked(GalleryState st, GalleryState.Ctx c, SlotChoice calm) {
        if (flareOwnsIris(c) && glowBoxOn(st, c)) {
            setOldGlow(c, false);
            st.choose(net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.calm(calm));
        } else {
            st.choose(st.keepFlare(c.p(), calm));
        }
    }

    /**
     * What the Iris and Sclera rows show as chosen (owner 2026-12-18): with the box ticked, the flare's colours, the Rank swatch for a werewolf-like (a hybrid kind's dark
     * sclera too: its default on its own eyes, a dark Custom on a tile) and the Witch flare's colours for a witch; a pure vampire's flare is its own pick. Display only:
     * the calm picks stay saved underneath.
     */
    static SlotChoice flareShown(GalleryState.Ctx c, SlotChoice cur, boolean box, boolean ownEyes) {
        return box ? net.ofatech.supernaturalbloodlines.core.appearance.NaturalEyes.flareSwatches(net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.EyeMood.kind(c.p()),
                cur, ownEyes, c.p().getData(AppearanceSaved.WITCH_FLARE)) : cur;
    }

    /**
     * A pure witch's flare (owner 2026-12-14), at the bottom of the Eyes slot: "Witch flare" and two swatches, Violet iris (the default) and White eyes; the note says when
     * it shows. Her Glow (flare) box wears the same choice. Returns the y under it.
     */
    private static int witchFlare(HubScreen.Frame f, GalleryState.Ctx c, int x, int y, int w) {
        HubTheme t = f.theme();
        y = PageKit.wrapped(f, Component.translatable(KEY + "eyes.flare_witch"), x, y, w, t.muted()) + 3;
        var now = c.p().getData(AppearanceSaved.WITCH_FLARE);
        Component label = Component.translatable(KEY + "witch_flare");
        int lw = f.font().width(label) + 6;
        if (f.whole(y, 10)) {
            f.g.drawString(f.font(), label, x, y + 1, t.accent(), false);
        }
        int step = SWATCH + 3;
        boolean live = !c.greyed();
        for (var choice : net.ofatech.supernaturalbloodlines.core.appearance.WitchFlare.values()) {
            Rect sw = new Rect(x + lw + choice.ordinal() * step, y, SWATCH, SWATCH);
            boolean on = choice == now;
            if (f.whole(sw.y(), sw.h())) {
                // the iris colour as it glows
                f.g.fill(sw.x(), sw.y(), sw.right(), sw.bottom(), net.ofatech.supernaturalbloodlines.core.raceform.VampireEyes.glowColour(0xFF000000 | choice.iris()));
                f.g.renderOutline(sw.x(), sw.y(), sw.w(), sw.h(), on || f.hovered(sw) ? t.accent() : t.muted());
                if (on) {
                    f.g.renderOutline(sw.x() - 1, sw.y() - 1, sw.w() + 2, sw.h() + 2, t.accent());
                }
            }
            String id = "gallery:witch_flare:" + choice.ordinal();
            f.target(id, sw, List.of(label, Component.translatable(KEY + "witch_flare." + choice.name().toLowerCase(java.util.Locale.ROOT))),
                    live ? () -> GalleryState.send(new AppearanceNet.WitchFlareChoice(choice.ordinal())) : null);
            if (f.focused(id)) {
                t.drawFocus(f.g, sw);
            }
        }
        return y + SWATCH + 4;
    }

    /**
     * The iris and the sclera pickers under the one vampire eye tile (owner 2026-12-13): eye colour, dark, white or black for the iris; skin, white, black, eye colour or
     * dark for the sclera. Each pair is one of Vampirism's eye numbers. Pointing at one shows it on the big picture. Returns the y under them.
     */
    private static int vampireShades(HubScreen.Frame f, GalleryState st, GalleryState.Ctx c, LookPreset.Vampire now, int x, int y, int w) {
        HubTheme t = f.theme();
        GalleryModel.EyeShade[] worn = GalleryModel.vampireShades(now.eye());
        SlotChoice eyes = st.choice(c.p());
        for (boolean iris : new boolean[] {true, false}) {
            int value = iris ? eyes.tint() : eyes.sclera();
            boolean custom = SlotChoice.isCustom(value);
            y = caps(f, Component.translatable(KEY + (iris ? "vampire.iris" : "vampire.sclera")), x, y, t.accent());
            int cx = x;
            for (GalleryModel.EyeShade shade : iris ? GalleryModel.IRIS_SHADES : GalleryModel.SCLERA_SHADES) {
                Component label = Component.translatable(KEY + "vampire.shade." + shade.key());
                int cw = PageWidgets.widthOf(f.font(), label);
                if (cx > x && cx + cw > x + w) {
                    cx = x;
                    y += PageWidgets.H + 3;
                }
                int eye = GalleryModel.vampirePick(now.eye(), iris, shade);
                LookPreset.Vampire picked = new LookPreset.Vampire(now.fang(), eye, now.glowing());
                Rect chip = new Rect(cx, y, cw, PageWidgets.H);
                String id = "gallery:v" + (iris ? "iris:" : "sclera:") + shade.key();
                PageWidgets.button(f, id, chip, label, true, !custom && worn[iris ? 0 : 1] == shade, null, () -> {
                    GalleryState.send(new AppearanceNet.Vampire(picked.fang(), picked.eye(), picked.glowing()));
                    if (custom) {
                        st.choose(st.keepFlare(c.p(), iris ? eyes.withTint(-1) : eyes.withSclera(-1)));
                    }
                });
                if (f.hovered(chip) || f.focused(id)) {
                    st.hoverVamp = picked;
                }
                cx += cw + 3;
            }
            // Custom (owner 2026-12-13): any colour for the iris or the sclera, on top of the style; a shade chip takes it off again
            Rect sw = new Rect(cx, y + 1, SWATCH, SWATCH);
            if (cx > x && cx + SWATCH > x + w) {
                sw = new Rect(x, y + PageWidgets.H + 3, SWATCH, SWATCH);
                y += PageWidgets.H + 3;
            }
            int start = custom ? value & 0xFFFFFF : iris ? 0xB01830 : 0xEBEBEB;
            customSwatch(f, sw, custom ? start : -1);
            f.g.renderOutline(sw.x(), sw.y(), sw.w(), sw.h(), custom || f.hovered(sw) ? t.accent() : t.muted());
            String cid = "gallery:v" + (iris ? "iris:" : "sclera:") + "custom";
            SlotChoice picked = iris ? eyes.withTint(SlotChoice.custom(start)) : eyes.withSclera(SlotChoice.custom(start));
            f.target(cid, sw, List.of(Component.translatable(KEY + "colour.custom")), () -> st.choose(st.keepFlare(c.p(), picked)));
            y += PageWidgets.H + 4;
            if (custom) {
                y = colourBars(f, st, x, y, w, start, rgb -> st.choose(st.keepFlare(c.p(), iris ? eyes.withTint(SlotChoice.custom(rgb)) : eyes.withSclera(SlotChoice.custom(rgb)))));
            }
        }
        return y;
    }

    /** The form tabs of the Werewolves group (one per wolf form the player owns; none when there is only one). */
    static List<Tab> wolfFormTabs(GalleryState st, GalleryState.Ctx c) {
        List<Tab> out = new ArrayList<>();
        java.util.Set<String> forms = GalleryState.wolfForms(c);
        if (forms.size() < 2) {
            return out;
        }
        for (String form : forms) {
            out.add(new Tab("gallery:wform:" + form, Component.translatable(KEY + "wolf.form." + form.toLowerCase(java.util.Locale.ROOT)), st.wolf.equalsIgnoreCase(form), true, null, () -> st.wolf = form));
        }
        return out;
    }

    /** What a Werewolves tab is called: the colour of the human form's ears is "Ears", the rest by their key. */
    static Component wolfTabName(String form, GalleryModel.WolfTab tab) {
        return Component.translatable(KEY + "wolf.tab." + ("HUMAN".equals(form) && tab == GalleryModel.WolfTab.SKIN ? "ears" : tab.key()));
    }

    /**
     * Skin, Eyes and Glow of the wolf form that is open. The human form has a tab per shape slot instead of Skin (Ears, Claws, Fangs, Brow, Sideburns; no Fangs for a
     * vampire kind, whose fangs are Vampirism's), then Glow.
     */
    static List<Tab> wolfTabs(GalleryState st, GalleryState.Ctx c) {
        List<Tab> out = new ArrayList<>();
        for (GalleryModel.WolfTab tab : GalleryModel.wolfTabs(st.wolf)) {
            if ("HUMAN".equals(st.wolf) && tab == GalleryModel.WolfTab.SKIN) {
                for (Slot s : WolfHumanPieces.tabs(wolfVampire(c))) {
                    out.add(new Tab("gallery:wtab:" + s.key(), Component.translatable(KEY + "wolf.tab." + s.key()), st.wtab == tab && st.wslot == s, true, null, () -> {
                        st.wtab = GalleryModel.WolfTab.SKIN;
                        st.wslot = s;
                    }));
                }
                continue;
            }
            out.add(new Tab("gallery:wtab:" + tab.key(), wolfTabName(st.wolf, tab), st.wtab == tab, true, null, () -> st.wtab = tab));
        }
        return out;
    }

    /** The fixed tabs of the Werewolves group: a row for the forms (when there are several) and a row for Skin, Eyes and Glow. Returns the y under them. */
    static int wolfHeader(HubScreen.Frame f, GalleryState st, GalleryState.Ctx c, int x, int y, int w) {
        List<Tab> forms = wolfFormTabs(st, c);
        if (!forms.isEmpty()) {
            y = textTabs(f, forms, x, y, w, 12);
        }
        return textTabs(f, wolfTabs(st, c), x, y, w, 10);
    }

    private static void sendFur(String form, int rgb) {
        if (GalleryState.devWolf) {
            if (rgb < 0) {
                GalleryState.devFur.remove(form);
            } else {
                GalleryState.devFur.put(form, rgb);
            }
        } else {
            GalleryState.send(new AppearanceNet.Fur(form, rgb));
        }
    }

    /**
     * The colour of a wolf form's fur (or of the ears of the human form) as one row of swatches: one per preset Werewolves has for that form, each in that skin's own
     * colour, and "Custom" last. A preset draws Werewolves' own numbered texture (the exact original); pointing at one shows it on the big picture, a click sends it
     * and clears any custom colour. Custom recolours one pattern: choosing it starts from the colour of the skin you have, and its hue, saturation and brightness bars
     * open under the row (a click on a bar picks the colour there).
     */
    static int furPicker(HubScreen.Frame f, GalleryState st, GalleryState.Ctx c, int x, int y, int w) {
        HubTheme t = f.theme();
        String form = st.wolf;
        LookPreset.Wolf now = GalleryState.wolfNow(c.p(), form);
        int stored = GalleryState.furNow(c.p(), form);
        int presets = GalleryState.wolfSkins(form);
        int start = FurColours.customStart(form, now.skin());
        Component label = Component.translatable(KEY + ("HUMAN".equals(form) ? "wolf.fur.presets_ears" : "wolf.fur.presets"));
        y += 2;
        y = caps(f, label, x, y, t.accent());
        int step = SWATCH + 3;
        int perRow = Math.max(1, (w + 3) / step);
        int total = presets + 1;
        for (int i = 0; i < total; i++) {
            boolean custom = i == presets;
            Rect sw = new Rect(x + (i % perRow) * step, y + (i / perRow) * step, SWATCH, SWATCH);
            boolean on = custom ? stored >= 0 : GalleryModel.wolfSkinChosen(i, now, stored);
            int shown = custom ? (stored >= 0 ? stored : start) : FurColours.swatch(FurColours.closestColour(form, i));
            if (f.whole(sw.y(), sw.h())) {
                f.g.fill(sw.x(), sw.y(), sw.right(), sw.bottom(), 0xFF000000 | shown);
                if (custom) {
                    // the picker's own mark: a hue strip along the bottom edge says "any colour"
                    for (int k = 0; k < sw.w(); k++) {
                        f.g.fill(sw.x() + k, sw.bottom() - 3, sw.x() + k + 1, sw.bottom() - 1, 0xFF000000 | FurColours.fromHsb(k / (float) sw.w(), 1f, 1f));
                    }
                }
                f.g.renderOutline(sw.x(), sw.y(), sw.w(), sw.h(), on || f.hovered(sw) ? t.accent() : t.muted());
                if (on) {
                    f.g.renderOutline(sw.x() - 1, sw.y() - 1, sw.w() + 2, sw.h() + 2, t.accent());
                }
            }
            LookPreset.Wolf picked = custom ? now : GalleryModel.wolfWith(GalleryModel.WolfTab.SKIN, i, presets, now);
            Component name = custom ? Component.translatable(KEY + "wolf.fur.custom") : wolfTileName(form, GalleryModel.WolfTab.SKIN, i);
            String id = "gallery:fur:swatch:" + i;
            f.target(id, sw, List.of(label, name), () -> {
                if (custom) {
                    if (stored < 0) {
                        sendFur(form, start);
                    }
                } else {
                    sendFur(form, WolfFur.UNSET);
                    if (GalleryState.devWolf) {
                        GalleryState.devWolfLooks.put(form, picked);
                    } else {
                        GalleryState.send(new AppearanceNet.Wolf(form, picked.skin(), picked.eye(), picked.glowing()));
                    }
                }
            });
            if (f.focused(id)) {
                t.drawFocus(f.g, sw);
            }
            if (!custom && (f.hovered(sw) || f.focused(id))) {
                st.hoverWolf = picked;
            }
        }
        y += ((total + perRow - 1) / perRow) * step + 3;
        Component text = stored >= 0 ? Component.translatable(KEY + "wolf.fur.custom_now", String.format("#%06X", stored)) : wolfTileName(form, GalleryModel.WolfTab.SKIN, now.skin());
        f.g.drawString(f.font(), LabelFit.cut(text.getString(), w, f.font()::width), x, y, t.ink(), false);
        y += 13;
        if (stored >= 0) {
            y = colourBars(f, st, x, y, w, stored, rgb -> sendFur(form, rgb));
        }
        return PageKit.wrapped(f, Component.translatable(KEY + ("HUMAN".equals(form) ? "wolf.fur.about_ears" : "wolf.fur.about")), x, y + 3, w, t.muted());
    }

    private static int colourBars(HubScreen.Frame f, GalleryState st, int x, int y, int w, int stored, java.util.function.IntConsumer send) {
        float[] hsb = FurColours.toHsb(stored);
        if (hsb[1] < 0.02f || hsb[2] < 0.02f) {
            hsb[0] = st.furHue;
        } else {
            st.furHue = hsb[0];
        }
        y = furBar(f, st, send, "hue", x, y, w, hsb, 0);
        y = furBar(f, st, send, "saturation", x, y, w, hsb, 1);
        return furBar(f, st, send, "brightness", x, y, w, hsb, 2);
    }
    /** One bar of the picker: its name, a strip of the colours it can make with the other two as they are, a mark where the colour is; a click picks the colour under the pointer. */
    private static int furBar(HubScreen.Frame f, GalleryState st, java.util.function.IntConsumer send, String which, int x, int y, int w, float[] hsb, int part) {
        HubTheme t = f.theme();
        Component name = Component.translatable(KEY + "wolf.fur." + which);
        int lw = f.font().width(Component.translatable(KEY + "wolf.fur.brightness")) + 6;
        Rect bar = new Rect(x + lw, y, Math.max(24, w - lw), 9);
        if (f.whole(y, 10)) {
            f.g.drawString(f.font(), name, x, y + 1, t.ink(), false);
            int cells = bar.w() / 2;
            for (int i = 0; i < cells; i++) {
                float v = i / (float) (cells - 1);
                int rgb = switch (part) {
                    case 0 -> FurColours.fromHsb(v, 1f, 1f);
                    case 1 -> FurColours.fromHsb(hsb[0], v, Math.max(0.35f, hsb[2]));
                    default -> FurColours.fromHsb(hsb[0], Math.max(0.35f, hsb[1]), v);
                };
                f.g.fill(bar.x() + i * 2, bar.y(), bar.x() + i * 2 + 2, bar.bottom(), 0xFF000000 | rgb);
            }
            f.g.renderOutline(bar.x() - 1, bar.y() - 1, bar.w() + 2, bar.h() + 2, f.hovered(bar) ? t.accent() : t.muted());
            int markX = bar.x() + Math.round(hsb[part] * (bar.w() - 1));
            f.g.fill(markX - 1, bar.y() - 2, markX + 1, bar.bottom() + 2, 0xFF000000);
            f.g.fill(markX, bar.y() - 2, markX + 1, bar.bottom() + 2, 0xFFFFFFFF);
        }
        String id = "gallery:fur:" + which;
        f.target(id, new Rect(bar.x(), bar.y() - 2, bar.w(), bar.h() + 4), List.of(name), () -> {
            float v = (float) Math.max(0.0, Math.min(1.0, (f.mouseX - bar.x()) / (double) (bar.w() - 1)));
            float[] now = hsb.clone();
            now[part] = v;
            if (part == 0) {
                st.furHue = v;
            }
            send.accept(FurColours.fromHsb(now[0], now[1], now[2]));
        });
        if (f.focused(id)) {
            t.drawFocus(f.g, bar);
        }
        return y + 14;
    }

    /** What a Werewolves tile is called: "Skin 3" ("Ears and claws 3" for the human form), "Eyes 4", "Glowing" / "Not glowing". */
    static Component wolfTileName(String form, GalleryModel.WolfTab tab, int index) {
        return switch (tab) {
            case SKIN -> Component.translatable(KEY + ("HUMAN".equals(form) ? "wolf.skin_human_n" : "wolf.skin_n"), index + 1);
            case EYES -> Component.translatable(KEY + "wolf.eye_shape." + index);
            case GLOW -> Component.translatable(KEY + (index == 0 ? "wolf.glow_on" : "wolf.glow_off"));
        };
    }

    /**
     * A werewolf's skin, eyes and glow in the form that is open, as items like Vampirism's: one tile per skin or eye type Werewolves has for that form (or On and Off),
     * each the wolf of that form wearing it, the whole body for a skin and the head for eyes and glow, the one they wear starred. Choosing sends what Werewolves keeps;
     * hovering a tile shows it on the big picture.
     */
    static int wolf(HubScreen.Frame f, GalleryState st, GalleryState.Ctx c, int x, int y, int w, int cols) {
        HubTheme t = f.theme();
        int ink = cardInk(t);
        String form = st.wolf;
        LookPreset.Wolf now = GalleryState.wolfNow(c.p(), form);
        GalleryModel.WolfTab tab = st.wtab;
        if (tab == GalleryModel.WolfTab.SKIN && "HUMAN".equals(form)) {
            return wolfPieces(f, st, c, x, y, w, cols);
        }
        if (tab == GalleryModel.WolfTab.SKIN && WolfFur.hasFur(form)) {
            return furPicker(f, st, c, x, y, w);
        }
        int skins = GalleryState.wolfSkins(form);
        int count = GalleryModel.wolfTiles(tab, skins);
        int tw = (w - (cols - 1) * TILE_GAP) / cols;
        int thumbH = Math.max(22, Math.min(tw - 6, tab == GalleryModel.WolfTab.SKIN ? 56 : 46));
        int nameLines = 1;
        for (int i = 0; i < count; i++) {
            nameLines = Math.max(nameLines, LabelFit.wrap("\u2605 " + wolfTileName(form, tab, i).getString(), tw - 4, 2, f.font()::width).size());
        }
        int th = thumbH + 8 + 10 * nameLines;
        y += 2;
        for (int n = 0; n < count; n++) {
            Rect tr = new Rect(x + (n % cols) * (tw + TILE_GAP), y + (n / cols) * (th + TILE_GAP), tw, th);
            boolean on = GalleryModel.wolfChosen(tab, n, now);
            LookPreset.Wolf picked = GalleryModel.wolfWith(tab, n, skins, now);
            Component name = wolfTileName(form, tab, n);
            Component label = on ? Component.literal("\u2605 ").append(name) : name;
            boolean drawn = f.visible(tr);
            if (drawn) {
                BookKit.card(f, tr, on ? t.accent() : 0);
                Rect thumb = new Rect(tr.x() + 3, tr.y() + 3, tr.w() - 6, thumbH);
                BookKit.inset(f, thumb);
                if (!GalleryThumbs.drawWolf(f.g, thumb.x() + 1, thumb.y() + 1, thumb.right() - 1, thumb.bottom() - 1, c.p(), form, tab, picked)) {
                    String num = Integer.toString(n + 1);
                    f.g.drawString(f.font(), num, thumb.x() + (thumb.w() - f.font().width(num)) / 2, thumb.y() + (thumb.h() - 8) / 2, ink, false);
                }
                int ly = thumb.bottom() + 3;
                for (String line : LabelFit.wrap(label.getString(), tr.w() - 4, 2, f.font()::width)) {
                    f.g.drawString(f.font(), line, tr.x() + (tr.w() - f.font().width(line)) / 2, ly, on ? t.accent() : ink, false);
                    ly += 10;
                }
            }
            String id = "gallery:wtile:" + tab.key() + ":" + n;
            f.target(id, tr, List.of(Component.translatable(KEY + "wolf.tab." + tab.key()), name), () -> {
                if (GalleryState.devWolf) {
                    GalleryState.devWolfLooks.put(form, picked);
                } else {
                    GalleryState.send(new AppearanceNet.Wolf(form, picked.skin(), picked.eye(), picked.glowing()));
                }
            });
            if (drawn && f.focused(id)) {
                t.drawFocus(f.g, tr);
            }
            if (f.hovered(tr) || f.focused(id)) {
                st.hoverWolf = picked;
            }
        }
        y += ((count + cols - 1) / cols) * (th + TILE_GAP);
        return PageKit.wrapped(f, Component.translatable(KEY + ("HUMAN".equals(form) ? "wolf.about_human" : "wolf.about")), x, y + 1, w, t.muted());
    }

    /**
     * The open shape slot of Werewolves' human form: one tile per shape (Werewolves' own ears and claws first, the default; ours and the starred Teen Wolf shift after),
     * then None, each the player wearing it; then, for the ears, the claws and the sideburns, the colour row (Werewolves' presets and Custom) that colours whichever is
     * worn. The picks are saved in Human Form's wolf slots, apart from the race's own.
     */
    static int wolfPieces(HubScreen.Frame f, GalleryState st, GalleryState.Ctx c, int x, int y, int w, int cols) {
        HubTheme t = f.theme();
        int ink = cardInk(t);
        Slot slot = st.wslot;
        SlotChoice cur = c.p().getData(AppearanceSaved.LOOKS).of(Form.HUMAN).of(slot);
        Optional<String> worn = WolfHumanPieces.worn(slot, cur, wolfVampire(c));
        List<String> shapes = new ArrayList<>(WolfHumanPieces.offered(slot, wolfVampire(c)));
        shapes.add("");
        int tw = (w - (cols - 1) * TILE_GAP) / cols;
        int thumbH = Math.max(22, Math.min(tw - 6, 46));
        int nameLines = 1;
        for (String n : shapes) {
            nameLines = Math.max(nameLines, LabelFit.wrap(wolfPieceName(n).getString(), tw - 4, 2, f.font()::width).size());
        }
        int th = thumbH + 8 + 10 * nameLines;
        y += 2;
        for (int i = 0; i < shapes.size(); i++) {
            String piece = shapes.get(i);
            Rect tr = new Rect(x + (i % cols) * (tw + TILE_GAP), y + (i / cols) * (th + TILE_GAP), tw, th);
            // the default shape is saved as no choice at all, so an untouched look stays as it was
            SlotChoice picked = piece.equals(WolfHumanPieces.defaultIn(slot)) ? SlotChoice.DEFAULT
                    : new SlotChoice(Optional.of(piece.isEmpty() ? List.of() : List.of(piece)), -1, 0, 0, 100, false, -1);
            boolean on = worn.orElse("").equals(piece);
            boolean starred = !piece.isEmpty() && ShowLooks.starred(piece);
            Component name = wolfPieceName(piece);
            if (f.visible(tr)) {
                BookKit.card(f, tr, on ? t.accent() : 0);
                Rect thumb = new Rect(tr.x() + 3, tr.y() + 3, tr.w() - 6, thumbH);
                BookKit.inset(f, thumb);
                if (piece.isEmpty()) {
                    int r = Math.max(4, Math.min(thumb.w(), thumb.h()) / 4);
                    int cx = thumb.x() + thumb.w() / 2;
                    int cy = thumb.y() + thumb.h() / 2;
                    KitDraw.batch(f.g, () -> {
                        for (int a = 0; a < 48; a++) {
                            double ang = Math.PI * 2 * a / 48;
                            f.g.fill(cx + (int) Math.round(r * Math.cos(ang)), cy + (int) Math.round(r * Math.sin(ang)), cx + (int) Math.round(r * Math.cos(ang)) + 1,
                                    cy + (int) Math.round(r * Math.sin(ang)) + 1, ink);
                        }
                    });
                    KitDraw.line(f.g, cx - r * 7 / 10, cy + r * 7 / 10, cx + r * 7 / 10, cy - r * 7 / 10, ink);
                } else {
                    GalleryThumbs.draw(f.g, thumb.x() + 1, thumb.y() + 1, thumb.right() - 1, thumb.bottom() - 1, c.p(), Form.HUMAN, slot, picked);
                }
                if (starred) {
                    starBadge(f, tr.right() - STAR - 2, tr.y() + 2);
                }
                int ly = thumb.bottom() + 3;
                for (String line : LabelFit.wrap(name.getString(), tr.w() - 4, 2, f.font()::width)) {
                    f.g.drawString(f.font(), line, tr.x() + (tr.w() - f.font().width(line)) / 2, ly, on ? t.accent() : ink, false);
                    ly += 10;
                }
            }
            String id = "gallery:wpiece:" + slot.key() + ":" + i;
            f.target(id, tr, starred ? List.of(name, Component.translatable(KEY + "badge.star")) : List.of(name),
                    () -> GalleryState.send(new AppearanceNet.Choose(Form.HUMAN.key(), slot.key(), picked)));
            if (f.visible(tr) && f.focused(id)) {
                t.drawFocus(f.g, tr);
            }
            if (f.hovered(tr) || f.focused(id)) {
                net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.WolfHumanDraw.hover(slot, picked);
            }
        }
        y += ((shapes.size() + cols - 1) / cols) * (th + TILE_GAP);
        if (WolfHumanPieces.COLOURED.contains(slot)) {
            // the colour row changes nothing you can see here when nothing is worn, or on claws (Werewolves' three presets have the same black claws): say so
            if (worn.isEmpty()) {
                y = PageKit.wrapped(f, Component.translatable(KEY + "wolf.fur.none_worn"), x, y + 3, w, t.muted());
            } else if (slot == Slot.WOLF_CLAWS) {
                y = PageKit.wrapped(f, Component.translatable(KEY + "wolf.fur.claws_note"), x, y + 3, w, t.muted());
            }
            return furPicker(f, st, c, x, y, w);
        }
        return PageKit.wrapped(f, Component.translatable(KEY + "wolf.about_pieces"), x, y + 3, w, t.muted());
    }

    /** A vampire kind for the werewolf's fangs: the same test the world draw makes (one fang set: Vampirism's). */
    static boolean wolfVampire(GalleryState.Ctx c) {
        return c.vampire() || net.ofatech.supernaturalbloodlines.shared.appearance.VampireLook.wearsFace(c.p());
    }

    private static Component wolfPieceName(String piece) {
        return piece.isEmpty() ? Component.translatable(KEY + "wolf.none") : pieceName(piece);
    }

    // ---- Mimicry -------------------------------------------------------------------------------------------------------------------------------

    private static String mimicLabel(MimicKey k) {
        return MimicryModel.label(k, id -> typeName(k), w -> Component.translatable(HUB + "mimicry.baby").getString(),
                p -> Component.translatableWithFallback("entity.minecraft.villager." + p, p).getString());
    }

    private static String typeName(MimicKey key) {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(key.type()).map(t -> t.getDescription().getString()).orElse(key.type().toString());
    }

    private static LivingEntity entityFor(GalleryState st, MimicryModel.Row row) {
        return st.tileEntities.computeIfAbsent(row.key(), key -> {
            Optional<MimicKey> parsed = MimicKey.parse(key);
            var level = Minecraft.getInstance().level;
            if (parsed.isEmpty() || level == null) {
                return null;
            }
            try {
                Entity e = BuiltInRegistries.ENTITY_TYPE.getOptional(parsed.get().type()).map(t -> t.create(level)).orElse(null);
                if (e instanceof LivingEntity living) {
                    net.ofatech.supernaturalbloodlines.parts.raceforms.LookVariant.apply(living, MimicVariants.tag(parsed.get().variant()));
                    return living;
                }
            } catch (RuntimeException | LinkageError ignored) {
                // a creature that cannot be built has an empty tile
            }
            return null;
        });
    }

    /** What the player has eaten and analysed: the state, a way back to their own shape, a search box and a tile per creature (the variants on the "~" button). */
    static int mimicry(HubScreen.Frame f, GalleryState st, GalleryState.Ctx c, int x, int y, int w, int ink, int muted) {
        HubTheme t = f.theme();
        MimicStatePayload m = MimicClientView.get();
        int cooldown = MimicClientView.cooldownLeftTicks();
        MimicryModel.Summary summary = MimicryModel.summary(m, cooldown);
        Component text = switch (summary) {
            case HOLDING -> Component.translatable(HUB + "mimicry.holding", MimicKey.parse(m.current().orElse("")).map(k -> mimicLabel(k)).orElse("?"), m.shield());
            case COOLING -> Component.translatable(HUB + "mimicry.cooling", (cooldown + 19) / 20);
            case OWN -> Component.translatable(HUB + "mimicry.own");
            case EMPTY -> Component.translatable(HUB + "mimicry.empty");
        };
        y = PageKit.wrapped(f, text, x, y, w, ink) + 3;
        if (summary == MimicryModel.Summary.EMPTY) {
            return y;
        }
        if (summary == MimicryModel.Summary.HOLDING) {
            Component back = Component.translatable(HUB + "mimicry.return");
            Rect b = new Rect(x, y, Math.min(w, PageWidgets.widthOf(f.font(), back)), PageWidgets.H);
            PageWidgets.button(f, "gallery:mimic:return", b, back, true, false, null, () -> MimicClientView.request(""));
            y = b.bottom() + 4;
        }
        Component hint = Component.translatable(HUB + "mimicry.search_hint");
        Rect box = new Rect(x, y, Math.min(w, 160), PageWidgets.H);
        PageWidgets.field(f, "gallery:mimic:search", box, st.search.isEmpty() && !st.searching ? hint.getString() : st.search, st.search.length(), st.searching, false, hint,
                () -> st.searching = true);
        y = box.bottom() + 4;
        Map<String, List<MimicryModel.Row>> byType = new LinkedHashMap<>();
        for (MimicryModel.Row row : MimicryModel.rows(m, st.search, cooldown, k -> mimicLabel(k))) {
            MimicKey.parse(row.key()).ifPresent(k -> byType.computeIfAbsent(k.type().toString(), tt -> new ArrayList<>()).add(row));
        }
        if (byType.isEmpty()) {
            return PageKit.wrapped(f, Component.translatable(HUB + "mimicry.no_match"), x, y, w, muted);
        }
        int tw = 58;
        int th = 74;
        int cols = Math.max(1, (w + TILE_GAP) / (tw + TILE_GAP));
        int i = 0;
        for (var e : byType.entrySet()) {
            List<MimicryModel.Row> rows = e.getValue();
            int idx = Math.floorMod(st.variantIndex.getOrDefault(e.getKey(), 0), rows.size());
            MimicryModel.Row row = rows.get(idx);
            Rect r = new Rect(x + (i % cols) * (tw + TILE_GAP), y + (i / cols) * (th + TILE_GAP), tw, th);
            boolean current = row.state() == MimicryModel.State.CURRENT;
            boolean drawn = f.visible(r);
            int cardInk = cardInk(t);
            Rect pal = new Rect(r.right() - 13, r.y() + 3, 10, 10);
            if (rows.size() > 1) {
                String key = e.getKey();
                f.target("gallery:mimic:variant:" + i, pal, List.of(Component.translatable(KEY + "mimic.variant")), () -> st.variantIndex.merge(key, 1, Integer::sum));
            }
            if (drawn) {
                BookKit.card(f, r, current ? t.accent() : 0);
                LivingEntity entity = entityFor(st, row);
                if (entity != null) {
                    float size = Math.max(0.3f, Math.max(entity.getBbHeight(), entity.getBbWidth()));
                    f.g.enableScissor(r.x() + 1, r.y() + 1, r.right() - 1, r.y() + 48);
                    net.ofatech.supernaturalbloodlines.shared.hub.kit.client.GuiEntities.drawFollowingMouse(f.g, r.x(), r.y() + 2, r.right(), r.y() + 48, (int) (35 / size), 0.0625F, f.mouseX, f.mouseY, entity);
                    f.g.disableScissor();
                }
                f.g.drawString(f.font(), LabelFit.cut(row.label(), tw - 4, f.font()::width), r.x() + 3, r.y() + 52, cardInk, false);
                Component state = Component.translatable(HUB + "mimicry.state." + row.state().name().toLowerCase(java.util.Locale.ROOT), row.secondsLeft());
                f.g.drawString(f.font(), LabelFit.cut(state.getString(), tw - 4, f.font()::width), r.x() + 3, r.y() + 63, row.state() == MimicryModel.State.AVAILABLE ? t.accent() : cardInk, false);
                if (rows.size() > 1) {
                    BookKit.chip(f, pal, false, f.hovered(pal));
                    f.g.drawString(f.font(), "~", pal.x() + 3, pal.y() + 1, cardInk, false);
                }
            }
            String id = "gallery:mimic:" + i;
            f.target(id, r, List.of(Component.literal(row.label()), state(row)), row.state() == MimicryModel.State.AVAILABLE ? () -> MimicClientView.request(row.key()) : null);
            if (drawn && f.focused(id)) {
                t.drawFocus(f.g, r);
            }
            i++;
        }
        return y + ((i + cols - 1) / cols) * (th + TILE_GAP);
    }

    private static Component state(MimicryModel.Row row) {
        return Component.translatable(HUB + "mimicry.state." + row.state().name().toLowerCase(java.util.Locale.ROOT), row.secondsLeft());
    }

    /**
     * Gives the key to the search box that has the keyboard (Mimicry's, or the open slot's tile filter): Backspace deletes, Enter leaves the box, Escape empties it and
     * leaves it. Every other key is swallowed so it cannot reach the hub's hotkeys. False when no box has the keyboard.
     */
    static boolean searchKey(GalleryState st, int key) {
        if (!st.searching) {
            return false;
        }
        String text = st.typed();
        if (key == 259) { // backspace
            if (!text.isEmpty()) {
                st.type(text.substring(0, text.length() - 1));
            }
        } else if (key == 256) { // escape
            st.type("");
            st.searching = false;
        } else if (key == 257 || key == 335) { // enter
            st.searching = false;
        }
        return true;
    }

    static boolean searchChar(GalleryState st, char ch) {
        if (!st.searching || ch < 32 || st.typed().length() >= 32) {
            return st.searching;
        }
        st.type(st.typed() + ch);
        return true;
    }
}
