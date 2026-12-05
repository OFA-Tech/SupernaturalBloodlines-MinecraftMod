package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.List;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.core.mimicry.MimicKey;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubModel;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubPageView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.shared.hub.HubLayout;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.hub.profile.AppearanceModel;
import net.ofatech.supernaturalbloodlines.shared.hub.profile.MimicryModel;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicClientView;
import net.ofatech.supernaturalbloodlines.shared.mimicry.MimicStatePayload;
import net.ofatech.supernaturalbloodlines.shared.raceform.FormClientView;
import net.ofatech.supernaturalbloodlines.shared.raceform.FormStatePayload;

/**
 * The hub's own Appearance panel, opened from the Appearance button of the viewer's Profile when they have race forms: the Race form section (the true
 * and the human form as two cards, what the server last said about each, the route to a form that is not open, the switch) and, where the mods are
 * there, the way on to Vampirism's and Werewolves' appearance screens. A route over the Profile like the moon calendar: Esc or Back return. Every decision
 * is {@link AppearanceModel}'s; this only draws it and sends the request. The layout was not seen in a client.
 */
public final class AppearancePanel implements HubPageView {
    static final String KEY = PageKit.HUB + "appearance.";

    @Override
    public void render(HubScreen.Frame f) {
        HubTheme t = f.theme();
        FormStatePayload state = FormClientView.get();
        Rect r = f.region(HubLayout.MAIN);
        int y = f.begin(HubLayout.MAIN);
        Component back = Component.translatable(KEY + "back");
        Rect b = new Rect(r.x(), y, Math.min(r.w(), PageWidgets.widthOf(f.font(), back)), PageWidgets.H);
        PageWidgets.button(f, "stage:appearance:back", b, back, true, false, null, f.screen()::back);
        y = b.bottom() + 4;
        y = PageKit.title(f, Component.translatable(KEY + "title"), r.x(), y, r.w(), t.accent());
        t.drawRule(f.g, r.x(), y + 2, r.w());
        y += 8;
        List<AppearanceModel.Card> cards = AppearanceModel.cards(state, FormClientView.cooldownLeftTicks());
        MimicStatePayload mimic = MimicClientView.get();
        if (cards.isEmpty() && !mimic.available()) {
            y = PageKit.wrapped(f, Component.translatable(KEY + "no_forms"), r.x(), y, r.w(), t.muted());
        } else if (!cards.isEmpty()) {
            y = PageKit.title(f, Component.translatable(KEY + "section"), r.x(), y, r.w(), t.accent());
            Component family = Component.translatableWithFallback("supernaturalbloodlines.raceform.family." + state.family(), HubModel.pretty(state.family()));
            y = PageKit.wrapped(f, Component.translatable(KEY + "kind", family), r.x(), y + 2, r.w(), t.muted());
            y += 4;
            for (AppearanceModel.Card card : cards) {
                y = card(f, r, y, card);
            }
            y = PageKit.wrapped(f, Component.translatable(KEY + "how"), r.x(), y + 2, r.w(), t.muted());
        }
        if (mimic.available()) {
            y = mimicry(f, r, y + 6, mimic);
        }
        f.end(y);

        Rect s = f.region(HubLayout.SIDE);
        int sy = f.begin(HubLayout.SIDE);
        sy = side(f, s, sy);
        f.end(sy);
    }

    private static final int MAX_ROWS = 40;
    private static final int BACKSPACE = 259;
    private final StringBuilder query = new StringBuilder();

    /** Typed text goes to the Mimicry search while the section is there. */
    @Override
    public boolean charTyped(char c, int modifiers) {
        if (!MimicClientView.get().available() || c < 32 || c == 127 || query.length() >= 32) {
            return false;
        }
        query.append(c);
        return true;
    }

    /** Backspace edits the search; digits are the search's too, not the hub's page keys. */
    @Override
    public boolean keyPressed(int key, int modifiers) {
        if (!MimicClientView.get().available()) {
            return false;
        }
        if (key == BACKSPACE) {
            if (query.length() > 0) {
                query.setLength(query.length() - 1);
            }
            return true;
        }
        return (key >= 48 && key <= 57) || (key >= 320 && key <= 329);
    }

    /** The name of a form as the player reads it: the type's own name and, in brackets, the variant's words. */
    private static String formName(MimicKey key) {
        return MimicryModel.label(key, id -> BuiltInRegistries.ENTITY_TYPE.getOptional(id).map(t -> t.getDescription().getString()).orElse(id.toString()));
    }

    /** The Mimicry section: what is held, the mist and the cooldown, a search field, and one button per form that matches. The layout was not seen in a client. */
    private int mimicry(HubScreen.Frame f, Rect r, int y, MimicStatePayload m) {
        HubTheme t = f.theme();
        int cooldown = MimicClientView.cooldownLeftTicks();
        y = PageKit.title(f, Component.translatable(KEY + "mimicry.title"), r.x(), y, r.w(), t.accent());
        y = PageKit.wrapped(f, Component.translatable(KEY + "mimicry.about"), r.x(), y + 2, r.w(), t.muted()) + 2;
        MimicryModel.Summary summary = MimicryModel.summary(m, cooldown);
        Component line = switch (summary) {
            case HOLDING -> Component.translatable(KEY + "mimicry.holding", MimicKey.parse(m.current().orElse("")).map(AppearancePanel::formName).orElse("?"), m.shield());
            case COOLING -> Component.translatable(KEY + "mimicry.cooling", (cooldown + 19) / 20);
            case OWN -> Component.translatable(KEY + "mimicry.own");
            case EMPTY -> Component.translatable(KEY + "mimicry.empty");
        };
        y = PageKit.wrapped(f, line, r.x(), y, r.w(), t.ink());
        if (summary == MimicryModel.Summary.EMPTY) {
            return y;
        }
        if (summary == MimicryModel.Summary.HOLDING) {
            Component back = Component.translatable(KEY + "mimicry.return");
            Rect b = new Rect(r.x(), y + 2, Math.min(r.w(), PageWidgets.widthOf(f.font(), back)), PageWidgets.H);
            PageWidgets.button(f, "stage:appearance:mimic_return", b, back, true, true, null, () -> MimicClientView.request(""));
            y = b.bottom() + 4;
        }
        Component hint = query.length() == 0 ? Component.translatable(KEY + "mimicry.search_hint") : Component.literal(query.toString() + "_");
        Rect box = new Rect(r.x(), y + 2, r.w(), 14);
        BookKit.card(f, box, t.muted());
        f.g.drawString(f.font(), hint, box.x() + 4, box.y() + 3, query.length() == 0 ? t.muted() : t.ink(), false);
        y = box.bottom() + 4;
        List<MimicryModel.Row> rows = MimicryModel.rows(m, query.toString(), cooldown, AppearancePanel::formName);
        if (rows.isEmpty()) {
            return PageKit.wrapped(f, Component.translatable(KEY + "mimicry.no_match"), r.x(), y, r.w(), t.muted());
        }
        for (MimicryModel.Row row : rows.subList(0, Math.min(MAX_ROWS, rows.size()))) {
            boolean open = row.state() == MimicryModel.State.AVAILABLE;
            Component label = Component.literal(row.label());
            Component why = Component.translatable(KEY + "mimicry.state." + row.state().name().toLowerCase(java.util.Locale.ROOT), row.secondsLeft());
            Rect btn = new Rect(r.x(), y, Math.min(r.w(), PageWidgets.widthOf(f.font(), label) + 12), PageWidgets.H);
            PageWidgets.button(f, "stage:appearance:mimic:" + row.key(), btn, label, open, row.state() == MimicryModel.State.CURRENT, open ? null : why, () -> MimicClientView.request(row.key()));
            if (!open) {
                f.g.drawString(f.font(), why, btn.right() + 6, y + 3, t.muted(), false);
            }
            y = btn.bottom() + 2;
        }
        if (rows.size() > MAX_ROWS) {
            y = PageKit.wrapped(f, Component.translatable(KEY + "mimicry.more", rows.size() - MAX_ROWS), r.x(), y, r.w(), t.muted());
        }
        return y;
    }

    private static Component stateText(AppearanceModel.Card card) {
        return switch (card.state()) {
            case CURRENT -> Component.translatable(KEY + "state.current");
            case AVAILABLE -> Component.translatable(KEY + "state.available");
            case LOCKED -> Component.translatable(KEY + "state.locked");
            case COOLDOWN -> Component.translatable(KEY + "state.cooldown", card.secondsLeft());
            case MOON -> Component.translatable(KEY + "state.moon");
            case GOLEM -> Component.translatable(KEY + "state.golem");
        };
    }

    /** One form: its name, what it is now, the way to it when it is closed, and the button that takes it. */
    private int card(HubScreen.Frame f, Rect r, int y, AppearanceModel.Card card) {
        HubTheme t = f.theme();
        boolean human = card.form() == Form.HUMAN;
        Component title = Component.translatable(KEY + (human ? "form.human" : "form.true"));
        List<Component> body = new java.util.ArrayList<>();
        body.add(stateText(card));
        boolean closed = card.state() == AppearanceModel.State.LOCKED || card.state() == AppearanceModel.State.GOLEM;
        if (human && !card.routeKey().isEmpty() && closed) {
            body.add(Component.translatable(KEY + "route." + card.routeKey()));
        }
        int textW = r.w() - 10;
        int lines = 0;
        for (Component c : body) {
            lines += f.font().split(c, textW).size();
        }
        boolean button = card.state() == AppearanceModel.State.AVAILABLE || card.state() == AppearanceModel.State.COOLDOWN || card.state() == AppearanceModel.State.MOON;
        int h = 14 + lines * PageKit.LINE + (button ? PageWidgets.H + 3 : 0) + 4;
        Rect box = new Rect(r.x(), y, r.w(), h);
        BookKit.card(f, box, card.state() == AppearanceModel.State.CURRENT ? t.accent() : t.muted());
        f.g.drawString(f.font(), title, r.x() + 5, y + 4, t.accent(), false);
        int ly = y + 14;
        for (Component c : body) {
            for (var line : f.font().split(c, textW)) {
                f.g.drawString(f.font(), line, r.x() + 5, ly, t.ink(), false);
                ly += PageKit.LINE;
            }
        }
        if (button) {
            Component label = Component.translatable(KEY + "take");
            Rect btn = new Rect(r.x() + 5, ly + 1, Math.min(textW, PageWidgets.widthOf(f.font(), label)), PageWidgets.H);
            boolean ready = card.state() == AppearanceModel.State.AVAILABLE;
            PageWidgets.button(f, "stage:appearance:take:" + card.form().key(), btn, label, ready, ready, ready ? null : stateText(card), () -> FormClientView.requestSwitch(card.form()));
        }
        f.target("panel:appearance:" + card.form().key(), box, List.of(title, stateText(card)), null);
        return y + h + 2;
    }

    /** The preview of how the player looks now, and the way on to the Vampirism and Werewolves screens. */
    private int side(HubScreen.Frame f, Rect s, int y) {
        HubTheme t = f.theme();
        y = PageKit.title(f, Component.translatable(KEY + "preview"), s.x(), y, s.w(), t.accent());
        int w = Math.min(s.w(), 60);
        Rect box = new Rect(s.x(), y + 2, w, 80);
        BookKit.card(f, box, t.muted());
        if (f.view.player() != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(f.g, box.x(), box.y(), box.right(), box.bottom(), 30, 0.0625F, box.x() + w / 2f, box.y() + 20f, f.view.player());
        }
        y = box.bottom() + 6;
        if (ProfilePage.vampireAppearance(f)) {
            y = link(f, s, y, "vampire", () -> ProfilePage.openVampirism(f));
        }
        if (ProfilePage.werewolfAppearance(f)) {
            y = link(f, s, y, "werewolf", () -> ProfilePage.openWerewolf(f));
        }
        return y;
    }

    private int link(HubScreen.Frame f, Rect s, int y, String id, Runnable open) {
        Component label = Component.translatable(KEY + id);
        Rect btn = new Rect(s.x(), y, Math.min(s.w(), PageWidgets.widthOf(f.font(), label)), PageWidgets.H);
        PageWidgets.button(f, "stage:appearance:" + id, btn, label, true, false, null, open);
        return btn.bottom() + 4;
    }
}
