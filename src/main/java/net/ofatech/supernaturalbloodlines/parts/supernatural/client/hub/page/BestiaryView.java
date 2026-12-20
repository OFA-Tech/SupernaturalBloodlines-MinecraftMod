package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.BestiaryTiles;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideNav;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideSections.Entry;
import net.ofatech.supernaturalbloodlines.shared.factionguide.Bestiary;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.ModelDrag;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.NumberText;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.ReduceMotion;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.TextCache;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.client.BestiaryModels;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.client.KitDraw;

/**
 * The Bestiary's own pieces (design doc 8, 10): the grid of creature tiles of the Grimoire, the Blood Moon and Tensura, and an entry's head (the model,
 * its tier chip, the facts and where it lives). The plain Guide lists the same entries with their icons instead of a grid.
 */
final class BestiaryView {
    /** A theme's tile: its width and its least height (the model box and the 10 px label under it). */
    enum Look {
        BOOK(44, 56), STAGE(48, 58), TENSURA(56, 60);

        final int tile;
        final int base;

        Look(int tile, int base) {
            this.tile = tile;
            this.base = base;
        }
    }

    private static final String KEY = GuideModel.KEY;
    private static final int GAP = 4;
    private static final int HEAD = 96;
    private static final ModelDrag DRAG = new ModelDrag();
    private static String dragFor;
    /** The entry head's model box as last drawn, where a drag turns the model; null when none is shown. */
    private static Rect modelBox;

    private BestiaryView() {
    }

    static boolean isBestiary(GuideCodex.View v) {
        return v.section() != null && v.section().id().equals("bestiary");
    }

    /** The open section's grid: each group's heading (the Bosses with their note), then its tiles, only whole ones drawn. Returns the y under it. */
    static int grid(HubScreen.Frame f, GuideCodex.View v, int x, int y, int w, Look look, GuideCodex.Style style) {
        int clipH = f.clipBottom() - f.clipTop();
        int per = BestiaryTiles.fit(w, clipH, look.tile, look.base, GAP, 12);
        // fewer than fit at the theme's width: they share the row's width instead
        int tw = per < BestiaryTiles.perRow(w, look.tile, GAP) ? BestiaryTiles.width(w, per, GAP) : look.tile;
        int pitch = BestiaryTiles.pitch(clipH, per, look.base, GAP);
        int ox = x + Math.max(0, w - (per * (tw + GAP) - GAP)) / 2;
        int col = 0;
        List<GuideCodex.Line> lines = GuideCodex.lines(v);
        if (lines.isEmpty()) {
            return GuideCodex.rows(f, List.of(GuideCodex.Row.note(Component.translatable(KEY + "filter.none"))), x, y, w, style, false);
        }
        for (GuideCodex.Line l : lines) {
            if (l.entry() == null) {
                // a mod's heading, which folds its tiles away
                if (col > 0) {
                    y += pitch;
                    col = 0;
                }
                y = GuideCodex.rows(f, List.of(GuideCodex.foldRow(v, l.group())), x, y, w, style, false) + 2;
                continue;
            }
            Entry e = l.entry();
            tile(f, e, new Rect(ox + col * (tw + GAP), y, tw, pitch - GAP), look);
            if (++col == per) {
                col = 0;
                y += pitch;
            }
        }
        return col > 0 ? y + pitch : y;
    }

    private static void tile(HubScreen.Frame f, Entry e, Rect r, Look look) {
        String id = "guide:entry:" + e.id();
        f.target(id, r, GuideModel.beastTip(e), () -> GuideNav.openEntry(e.section(), e.id()));
        if (!f.whole(r.y(), r.h()) || r.y() < f.clipTop()) {
            return; // whole tiles only: a cut one is not drawn
        }
        HubTheme t = f.theme();
        Bestiary.Entry b = GuideModel.beast(e);
        Bestiary.Tier tier = GuideModel.tier(e);
        boolean unknown = tier == Bestiary.Tier.UNKNOWN;
        boolean hot = f.hovered(r) || f.focused(id);
        int frame = switch (look) {
            case BOOK -> t.ink();
            case STAGE -> b.boss() ? BestiaryTiles.BOSS_FRAME : BestiaryTiles.CREATURE_FRAME;
            case TENSURA -> BestiaryTiles.CYAN_FRAME;
        };
        if (hot) {
            f.g.fill(r.x(), r.y(), r.right(), r.bottom(), (t.accent() & 0xFFFFFF) | 0x22000000);
        }
        border(f, r, hot ? t.accent() : frame);
        Rect box = new Rect(r.x() + 2, r.y() + 2, r.w() - 4, r.h() - 14);
        // a fixed three-quarter pose; only the tile under the mouse or the focus follows it, and not with reduced motion
        boolean follow = hot && !ReduceMotion.on();
        float cx = box.x() + box.w() / 2f;
        float lx = follow ? f.mouseX : cx - 20;
        float ly = follow ? f.mouseY : box.y() + box.h() * 0.4f;
        if (!BestiaryModels.draw(f.g, b.id(), box, lx, ly, unknown)) {
            GuideModel.icon(f, null, e, (int) cx - 8, box.y() + (box.h() - 16) / 2, 16);
        }
        if (unknown && look == Look.STAGE) {
            padlock(f, r.right() - 9, r.y() + 3, t.muted());
        }
        if (tier == Bestiary.Tier.DEFEATED) {
            check(f, r.right() - 10, r.y() + 3, t.good());
        }
        String cut = TextCache.cut(f.font(), GuideModel.title(e).getString(), r.w() - 2, f.font()::width);
        // the Grimoire writes the unknown "???" in italics
        FormattedCharSequence label = Language.getInstance().getVisualOrder(FormattedText.of(cut, Style.EMPTY.withItalic(unknown && look == Look.BOOK)));
        f.g.drawString(f.font(), label, r.x() + (r.w() - f.font().width(label)) / 2, r.bottom() - 10, unknown ? t.muted() : t.ink(), false);
        if (f.focused(id)) {
            KitDraw.focusRing(f.g, BookGuidePage.ring(r), t.focusColor());
        }
    }

    /**
     * The open entry's head: the model (turned by a drag, following the mouse unless motion is reduced), the tier chip and, once seen, the facts the tier
     * shows and where the creature lives. Returns the y under it.
     */
    static int head(HubScreen.Frame f, Entry e, int x, int y, int w) {
        HubTheme t = f.theme();
        Bestiary.Entry b = GuideModel.beast(e);
        Bestiary.Tier tier = GuideModel.tier(e);
        if (!e.id().equals(dragFor)) {
            DRAG.reset();
            dragFor = e.id();
        }
        int bw = Math.min(w, HEAD);
        Rect box = new Rect(x + (w - bw) / 2, y, bw, HEAD);
        modelBox = null;
        if (f.whole(box.y(), box.h()) && box.y() >= f.clipTop()) {
            modelBox = box;
            border(f, box, (t.muted() & 0xFFFFFF) | 0x80000000);
            float cx = box.x() + box.w() / 2f;
            boolean follow = f.hovered(box) && !ReduceMotion.on();
            float lx = follow ? f.mouseX - DRAG.offset() : DRAG.lookX(cx);
            float ly = follow ? f.mouseY : box.y() + box.h() * 0.4f;
            if (!BestiaryModels.draw(f.g, b.id(), new Rect(box.x() + 1, box.y() + 1, box.w() - 2, box.h() - 2), lx, ly, tier == Bestiary.Tier.UNKNOWN)) {
                GuideModel.icon(f, null, e, (int) cx - 12, box.y() + HEAD / 2 - 12, 24);
            }
        }
        y += HEAD + 4;
        y = chip(f, tier, x, y) + 4;
        if (tier == Bestiary.Tier.UNKNOWN) {
            return y;
        }
        if (!b.curated()) {
            // another mod's creature: its kind at Seen, its stats once Defeated; no "where" (spawn biomes are not sent to the client)
            y = fact(f, KEY + "facts.kind", kind(b).getString(), x, y, w);
            return Bestiary.complete(b, tier) ? facts(f, b, x, y, w) : y + 2;
        }
        if (Bestiary.complete(b, tier)) {
            y = facts(f, b, x, y, w);
        }
        y = line(f, Component.translatable(KEY + "facts.where"), x, y, w, t.muted());
        return PageKit.wrapped(f, Component.translatable(Bestiary.key(b.id(), "where")), x, y, w, t.ink()) + 2;
    }

    /** A drag on the head's model turns it (with reduced motion too). Mouse only, by design: the model is decoration beside the facts, which the keyboard reaches. */
    static boolean mouseDragged(double mouseX, double mouseY, double dx, int button) {
        if (button != 0 || modelBox == null || !modelBox.contains((int) mouseX, (int) mouseY)) {
            return false;
        }
        DRAG.drag(dx);
        return true;
    }

    /** The page is not showing a head this frame (the drag must not hit a stale box). */
    static void noHead() {
        modelBox = null;
    }

    private static int chip(HubScreen.Frame f, Bestiary.Tier tier, int x, int y) {
        Component word = GuideModel.tierWord(tier);
        int w = f.font().width(word) + 6;
        if (f.whole(y, 11) && y >= f.clipTop()) {
            int fill = switch (tier) {
                case UNKNOWN -> BestiaryTiles.CHIP_UNKNOWN;
                case SEEN -> BestiaryTiles.CHIP_SEEN;
                case DEFEATED -> BestiaryTiles.CHIP_DEFEATED;
            };
            f.g.fill(x, y, x + w, y + 11, fill);
            f.g.drawString(f.font(), word, x + 3, y + 2, BestiaryTiles.CHIP_TEXT, false);
        }
        return y + 11;
    }

    /** Health and attack from the type's default attributes (a boss's labelled as base health, with the note that a server may scale it), then the drops. */
    private static int facts(HubScreen.Frame f, Bestiary.Entry b, int x, int y, int w) {
        HubTheme t = f.theme();
        AttributeSupplier a = attributes(b.id());
        if (a != null && a.hasAttribute(Attributes.MAX_HEALTH)) {
            y = fact(f, KEY + (b.boss() ? "facts.health_base" : "facts.health"), stat(a, Attributes.MAX_HEALTH), x, y, w);
            if (b.boss()) {
                y = PageKit.wrapped(f, Component.translatable(KEY + "facts.scaled"), x, y, w, t.muted());
            }
        }
        if (a != null && a.hasAttribute(Attributes.ATTACK_DAMAGE)) {
            y = fact(f, KEY + "facts.attack", stat(a, Attributes.ATTACK_DAMAGE), x, y, w);
        }
        if (a != null && a.hasAttribute(Attributes.ARMOR) && a.getBaseValue(Attributes.ARMOR) > 0) {
            y = fact(f, KEY + "facts.armor", stat(a, Attributes.ARMOR), x, y, w);
        }
        List<ItemStack> drops = b.drops().stream().map(ResourceLocation::tryParse)
                .filter(id -> id != null && BuiltInRegistries.ITEM.containsKey(id)).map(id -> new ItemStack(BuiltInRegistries.ITEM.get(id))).toList();
        if (drops.isEmpty()) {
            return y + 2;
        }
        y = line(f, Component.translatable(KEY + (b.boss() ? "facts.reward" : "facts.drops")), x, y + 2, w, t.muted());
        for (ItemStack s : drops) {
            if (f.whole(y, 12) && y >= f.clipTop()) {
                var pose = f.g.pose();
                pose.pushPose();
                pose.translate(x, y, 0);
                pose.scale(0.75f, 0.75f, 1f);
                f.g.renderItem(s, 0, 0);
                pose.popPose();
                f.g.drawString(f.font(), TextCache.cut(f.font(), s.getHoverName().getString(), w - 15, f.font()::width), x + 15, y + 2, t.ink(), false);
            }
            y += 13;
        }
        return y + 2;
    }

    /** A registry-made entry's kind: a boss, else its spawn category (monster, creature, water creature, ambient...). */
    static Component kind(Bestiary.Entry b) {
        if (b.boss()) {
            return Component.translatable(KEY + "group.bosses");
        }
        ResourceLocation rl = ResourceLocation.tryParse(b.id());
        String cat = rl == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(rl) ? "misc"
                : BuiltInRegistries.ENTITY_TYPE.get(rl).getCategory().getName();
        return Component.translatable(KEY + "kind." + cat);
    }

    private static AttributeSupplier attributes(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(rl)) {
            return null;
        }
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(rl);
        @SuppressWarnings("unchecked")
        AttributeSupplier a = DefaultAttributes.hasSupplier(type) ? DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) type) : null;
        return a;
    }

    private static String stat(AttributeSupplier a, Holder<Attribute> attr) {
        return NumberText.stat(a.getBaseValue(attr));
    }

    /** "Label ....... value", one line. Returns the y under it. */
    private static int fact(HubScreen.Frame f, String labelKey, String value, int x, int y, int w) {
        if (f.whole(y, 10) && y >= f.clipTop()) {
            HubTheme t = f.theme();
            int vw = f.font().width(value);
            f.g.drawString(f.font(), TextCache.cut(f.font(), Component.translatable(labelKey).getString(), w - vw - 6, f.font()::width), x, y, t.muted(), false);
            f.g.drawString(f.font(), value, x + w - vw, y, t.ink(), false);
        }
        return y + 11;
    }

    private static int line(HubScreen.Frame f, Component c, int x, int y, int w, int color) {
        if (f.whole(y, 10) && y >= f.clipTop()) {
            f.g.drawString(f.font(), TextCache.cut(f.font(), c.getString(), w, f.font()::width), x, y, color, false);
        }
        return y + 11;
    }

    private static void border(HubScreen.Frame f, Rect r, int color) {
        KitDraw.batch(f.g, () -> {
            f.g.fill(r.x(), r.y(), r.right(), r.y() + 1, color);
            f.g.fill(r.x(), r.bottom() - 1, r.right(), r.bottom(), color);
            f.g.fill(r.x(), r.y() + 1, r.x() + 1, r.bottom() - 1, color);
            f.g.fill(r.right() - 1, r.y() + 1, r.right(), r.bottom() - 1, color);
        });
    }

    /** A 7 × 8 padlock of fills: the shackle over the body. */
    private static void padlock(HubScreen.Frame f, int x, int y, int color) {
        KitDraw.batch(f.g, () -> {
            f.g.fill(x + 1, y, x + 6, y + 1, color);
            f.g.fill(x + 1, y + 1, x + 2, y + 4, color);
            f.g.fill(x + 5, y + 1, x + 6, y + 4, color);
            f.g.fill(x, y + 4, x + 7, y + 8, color);
        });
    }

    /** An 8 × 6 check mark of fills, two pixels thick. */
    private static void check(HubScreen.Frame f, int x, int y, int color) {
        int[][] px = {{0, 3}, {1, 4}, {2, 5}, {3, 4}, {4, 3}, {5, 2}, {6, 1}, {7, 0}};
        KitDraw.batch(f.g, () -> {
            for (int[] p : px) {
                f.g.fill(x + p[0], y + p[1], x + p[0] + 1, y + p[1] + 2, color);
            }
        });
    }
}
