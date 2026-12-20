package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.HubLayout;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import java.util.List;
import java.util.Set;
import net.ofatech.supernaturalbloodlines.shared.supernatural.HubSocial;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.core.bloodline.Genes;
import net.ofatech.supernaturalbloodlines.core.spirit.ContractMask;
import net.ofatech.supernaturalbloodlines.core.spirit.Spirit;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalRace;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubPageView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.parts.supernatural.net.HubSnapshotPayload;
import net.ofatech.supernaturalbloodlines.shared.hub.HubHooks;

/**
 * Bloodline: the sire (and whether the bond is severed), the sired, the Five for a hunter, on the left; the genes on the right, as the
 * server lets this client know them under {@code gene_visibility} (Unknown until discovered, or always shown), and Tensura's live EP.
 */
public final class BloodlinePage implements HubPageView {
    private static final String KEY = PageKit.HUB + "bloodline.";

    @Override
    public void render(HubScreen.Frame f) {
        HubTheme t = f.theme();
        HubSnapshotPayload snap = f.view.snapshot();
        Rect r = f.region(HubLayout.MAIN);
        int y = f.begin(HubLayout.MAIN);
        y = PageKit.title(f, Component.translatable(KEY + "title"), r.x(), y, r.w(), t.accent());
        t.drawRule(f.g, r.x(), y + 2, r.w());
        y = tree(f, r, y + 6, snap);
        if (MAY_CALL.contains(f.view.races().get(0)) && !snap.sired().isEmpty()) {
            // sent as the command itself: the server checks it as it checks a typed one (who may call, the cooldown, who answers)
            y = SkillsPage.stamp(f, r, y + 2, "bloodline:call", Component.translatable(KEY + "call"), () -> command("bloodline call"));
        }
        if (f.view.races().get(0) == SupernaturalRace.HUNTER) {
            y = heading(f, r, y + 4, KEY + "five");
            y = PageKit.wrapped(f, Component.translatable(KEY + "five_count", snap.fiveCount()), r.x() + 4, y, r.w() - 4, t.ink());
        }
        net.ofatech.supernaturalbloodlines.core.bloodline.WolfState wolf = f.view.bloodline().wolf();
        int sparks = BookPackPage.ownSparks(f);
        if (sparks > 1 && (wolf.rank() == net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Rank.ALPHA || wolf.rank() == net.ofatech.supernaturalbloodlines.core.bloodline.WolfState.Rank.TRUE_ALPHA)) {
            y = heading(f, r, y + 4, KEY + "sparks");
            y = PageKit.wrapped(f, Component.translatable(KEY + "sparks_count", sparks), r.x() + 4, y, r.w() - 4, t.ink());
        }
        y = contracts(f, r, y + 4);
        f.end(y);

        Rect s = f.region(HubLayout.SIDE);
        int sy = f.begin(HubLayout.SIDE);
        sy = PageKit.title(f, Component.translatable(KEY + "genes"), s.x(), sy, s.w(), t.accent());
        t.drawRule(f.g, s.x(), sy + 2, s.w());
        sy += 6;
        for (String gene : Genes.ALL) {
            Genes.Knowledge k = snap.genes().getOrDefault(gene, Genes.Knowledge.UNKNOWN);
            Component name = Component.translatable(KEY + "gene." + gene);
            Component value = Component.translatable(KEY + "gene_value." + k.name().toLowerCase(Locale.ROOT));
            int vw = f.font().width(value);
            f.g.drawString(f.font(), name, s.x(), sy, t.ink(), false);
            f.g.drawString(f.font(), value, s.right() - vw, sy, k == Genes.Knowledge.TRUE ? t.good() : k == Genes.Knowledge.FALSE ? t.ink() : t.muted(), false);
            Rect hit = new Rect(s.x() - 1, sy - 1, s.w() + 2, PageKit.LINE + 1);
            String id = "gene:" + gene;
            f.target(id, hit, List.of(name.copy().append(": ").append(value), Component.translatable(KEY + "gene_hint").withStyle(ChatFormatting.GRAY)), null);
            if (f.focused(id)) {
                t.drawFocus(f.g, hit);
            }
            sy += PageKit.LINE + 1;
        }
        sy = PageKit.wrapped(f, Component.translatable(KEY + "gene_hint"), s.x(), sy + 3, s.w(), t.muted());
        HubHooks.TensuraInfo info = HubHooks.tensura().orElse(null);
        if (info != null) {
            t.drawRule(f.g, s.x(), sy + 3, s.w());
            sy = PageKit.wrapped(f, Component.translatable(KEY + "tensura", info.race()), s.x(), sy + 7, s.w(), t.ink());
            sy = PageKit.wrapped(f, Component.translatable(KEY + "ep", net.ofatech.supernaturalbloodlines.shared.hub.kit.NumberText.grouped((long) info.ep()), net.ofatech.supernaturalbloodlines.shared.hub.kit.NumberText.grouped((long) info.magicule())),
                    s.x(), sy, s.w(), t.ink());
        }
        f.end(sy);
    }

    private static final int SLOT = 20;
    private static final int GOLD = 0xFFE0B040;

    /**
     * The six Spirit Contracts of the Rite of Elemental Communion (R377), two rows of three: the ones held lit, the others dimmed. Drawn only where the
     * part that has the rite has said what is held ({@link HubHooks#contracts}); with every contract held the grid has a gold border and says what to do.
     */
    private static int contracts(HubScreen.Frame f, Rect r, int y) {
        java.util.OptionalInt held = HubHooks.contracts();
        if (held.isEmpty()) {
            return y;
        }
        HubTheme t = f.theme();
        int mask = held.getAsInt();
        y = heading(f, r, y, KEY + "contracts");
        boolean all = ContractMask.complete(mask);
        int cols = 3;
        int rows = 2;
        int gap = 4;
        Rect box = new Rect(r.x() + 4, y, cols * SLOT + (cols - 1) * gap, rows * SLOT + (rows - 1) * gap);
        for (Spirit sp : Spirit.values()) {
            int col = sp.ordinal() % cols;
            int row = sp.ordinal() / cols;
            int x = box.x() + col * (SLOT + gap);
            int sy = box.y() + row * (SLOT + gap);
            boolean has = ContractMask.has(mask, sp);
            Component name = Component.translatable("supernaturalbloodlines.spirit." + sp.id());
            f.g.fill(x, sy, x + SLOT, sy + SLOT, has ? (t.accent() & 0x00FFFFFF) | 0x40000000 : 0x40000000);
            f.g.renderOutline(x, sy, SLOT, SLOT, all ? GOLD : t.muted());
            f.g.renderItem(new net.minecraft.world.item.ItemStack(net.ofatech.supernaturalbloodlines.shared.spirit.SpiritSaved.contract(sp).get()), x + 2, sy + 2);
            if (!has) {
                f.g.fill(x + 1, sy + 1, x + SLOT - 1, sy + SLOT - 1, 0xB0101010);
            }
            Rect hit = new Rect(x, sy, SLOT, SLOT);
            String id = "contract:" + sp.id();
            f.target(id, hit, List.of(has ? Component.translatable(KEY + "contract_held", name) : Component.translatable(KEY + "contract_missing", name)
                    .withStyle(ChatFormatting.GRAY)), null);
            if (f.focused(id)) {
                t.drawFocus(f.g, hit);
            }
        }
        y = box.y() + box.h() + 3;
        if (all) {
            y = PageKit.wrapped(f, Component.translatable(KEY + "contracts_ready"), r.x() + 4, y, r.w() - 4, GOLD);
        }
        return y;
    }

    /** The species that may call their sired (R43); the server decides, this only hides a button that would always be refused. */
    static final Set<SupernaturalRace> MAY_CALL = Set.of(SupernaturalRace.ORIGINAL, SupernaturalRace.ORIGINAL_HYBRID,
            SupernaturalRace.HYBRID, SupernaturalRace.TRIBRID);

    /** The family tree: the sire's line above (farthest first), you, and everyone you sired below, indented by depth. */
    private static int tree(HubScreen.Frame f, Rect r, int y, HubSnapshotPayload snap) {
        HubTheme t = f.theme();
        y = heading(f, r, y, KEY + "tree");
        boolean hasSire = snap.hasSire();
        List<String> above = snap.family().ancestors();
        for (int i = above.size() - 1; i >= 0; i--) {
            y = PageKit.wrapped(f, name(above.get(i)), r.x() + 4, y, r.w() - 4, t.muted());
            y = arrow(f, r, y);
        }
        if (hasSire) {
            Component sire = Component.translatable(KEY + "sire_line", snap.sire().filter(n -> !n.isEmpty()).map(n -> name(n)).orElse(Component.translatable(KEY + "sire_unknown")));
            y = PageKit.wrapped(f, sire, r.x() + 4, y, r.w() - 4, t.ink());
            if (snap.severed()) {
                y = PageKit.wrapped(f, Component.translatable(KEY + "severed"), r.x() + 8, y, r.w() - 8, t.muted());
            }
            y = arrow(f, r, y);
        } else {
            y = PageKit.wrapped(f, Component.translatable(KEY + "no_sire"), r.x() + 4, y, r.w() - 4, t.muted());
        }
        y = PageKit.wrapped(f, f.view.player().getName().copy().withStyle(ChatFormatting.BOLD), r.x() + 4, y, r.w() - 4, t.accent());
        for (HubSocial.Kin k : snap.family().line()) {
            int indent = 4 + Math.min(k.depth(), 6) * 6;
            y = PageKit.wrapped(f, Component.literal("\u2514 ").append(name(k.name())), r.x() + indent, y, r.w() - indent, t.ink());
        }
        if (snap.family().line().isEmpty()) {
            y = PageKit.wrapped(f, Component.translatable(KEY + "none_sired"), r.x() + 10, y, r.w() - 10, t.muted());
        }
        return y;
    }

    private static int arrow(HubScreen.Frame f, Rect r, int y) {
        f.g.drawString(f.font(), "\u2193", r.x() + 6, y - 1, f.theme().muted(), false);
        return y + 8;
    }

    static Component name(String n) {
        return n.isEmpty() ? Component.translatable(KEY + "name_lost") : LinePageSupport.display(n, false);
    }

    static void command(String command) {
        var player = net.minecraft.client.Minecraft.getInstance().player;
        if (player != null) {
            player.connection.sendCommand(net.ofatech.supernaturalbloodlines.core.command.ModCommands.typed(command));
        }
    }

    private static int heading(HubScreen.Frame f, Rect r, int y, String key) {
        return PageKit.wrapped(f, Component.translatable(key).withStyle(ChatFormatting.BOLD), r.x(), y, r.w(), f.theme().accent());
    }
}
