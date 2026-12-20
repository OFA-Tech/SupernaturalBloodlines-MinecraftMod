package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.ofatech.supernaturalbloodlines.shared.hub.HubTheme;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.Narration;
import net.ofatech.supernaturalbloodlines.shared.hub.HubLayout;
import net.ofatech.supernaturalbloodlines.shared.hub.Rect;
import net.ofatech.supernaturalbloodlines.shared.hub.HubPage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.neoforged.neoforge.network.PacketDistributor;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.HubKeybinds;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.theme.GrimoireTheme;
import net.ofatech.supernaturalbloodlines.parts.supernatural.net.ClaimTaskPayload;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalState;
import net.ofatech.supernaturalbloodlines.shared.hub.HubHooks;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.ConfirmLayout;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.ConfirmModel;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.Detail;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.FocusOrder;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.Counters;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.EmblemData;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.ModelDrag;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.client.KitDraw;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.client.UiContext;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * The hub: one screen model (the page, the selected task, the keyboard focus by target id, the scroll of each named region) drawn by a
 * {@link HubTheme}, which also picks the view of each page. A theme change in the client config swaps the theme on the next tick and
 * keeps the page. Every action is a server-validated packet.
 */
public final class HubScreen extends Screen {
    /**
     * Something on screen that has a tooltip and may be pressed. {@code region} is where it scrolls (null for fixed ones like tabs);
     * {@code shown} is false while it is scrolled out of view: it can still take the keyboard focus, which scrolls it back.
     * {@code tipRedundant}: the tooltip only repeats the label the target draws whole, so it is narrated but no box is drawn over its neighbours.
     */
    public record Target(String id, Rect rect, @Nullable String region, boolean shown, List<Component> tooltip, @Nullable Runnable action, boolean tipRedundant) {
        public Target(String id, Rect rect, @Nullable String region, boolean shown, List<Component> tooltip, @Nullable Runnable action) {
            this(id, rect, region, shown, tooltip, action, false);
        }
    }

    /** A person's Profile is a route, not a page: the origin page stays lit in the nav and Esc or Backspace goes back to it. */
    public record ProfileRoute(java.util.UUID id, String name, boolean op, HubPage origin) {
    }

    private HubPage page;
    @Nullable
    private ProfileRoute profile;
    /** The moon calendar is a route over the page it was opened from, like a Profile: Esc goes back (R140). */
    private boolean moon;

    /** The Appearance panel is a route over the Profile it was opened from: Esc goes back to that Profile. */
    private boolean appearance;
    private String selectedTask;
    private String focus;
    private boolean scrollToFocus;
    private boolean keyboard;
    private final Map<String, Integer> scroll = new HashMap<>();
    private final Map<String, Integer> maxScroll = new HashMap<>();
    private HubClientConfig.ThemeId themeId;
    private HubTheme theme;
    private List<Target> targets = List.of();
    private List<HubPage> visible = List.of(HubPage.PATH);
    private HubLayout layout;
    @Nullable
    private ConfirmModel dialog;
    private Component dialogTitle = Component.empty();
    private Component dialogBody = Component.empty();
    private Component dialogYes = Component.empty();
    private Component dialogSafe = Component.empty();
    /** The emblem's turn, owned here so it survives a theme or page change and every theme's model answers the same drag. */
    private final ModelDrag modelDrag = new ModelDrag();
    @Nullable
    private Rect emblemRect;
    private boolean dragEmblem;
    private Runnable dialogAction = () -> { };

    // the layout is worked out again only when the size or the number of tabs changes
    private int lastLayoutWidth;
    private int lastLayoutHeight;
    private int lastVisibleCount;
    @Nullable
    private HubLayout cachedLayout;

    // the view is built again only when the bloodline, the group or the operator level changes
    @Nullable
    private HubView cachedView;
    private long cachedBloodlineVersion;
    private long cachedGroupVersion;
    private boolean cachedOp;

    // one tooltip list per tab slot, cleared and reused every frame
    private static final int MAX_TAB_SLOTS = 16;
    @SuppressWarnings("unchecked")
    private final ArrayList<Component>[] pooledTooltips = new ArrayList[MAX_TAB_SLOTS];
    {
        for (int i = 0; i < MAX_TAB_SLOTS; i++) {
            pooledTooltips[i] = new ArrayList<>(4);
        }
    }

    HubScreen(HubPage page) {
        super(Component.translatable("supernaturalbloodlines.hub.title"));
        this.page = page;
        applyTheme();
    }

    private void applyTheme() {
        themeId = HubClientConfig.theme();
        // the themes are registered by the parts that bring them (HubHooks.addTheme); a missing one, or one of the wrong type, is the Grimoire
        theme = HubClient.themeFor(themeId.id()).orElseThrow();
        cachedLayout = null;
        cachedView = null;
    }

    /** Get a pooled tooltip list for the given tab index, cleared and ready for use. */
    private ArrayList<Component> getTooltipPool(int index) {
        if (index < 0 || index >= MAX_TAB_SLOTS) {
            return new ArrayList<>(4);
        }
        ArrayList<Component> pool = pooledTooltips[index];
        pool.clear();
        return pool;
    }

    /** Build or retrieve the cached HubView, invalidated on bloodline/group/permission/version change. */
    private HubView getCachedView() {
        if (minecraft == null || minecraft.player == null) {
            return null;
        }
        long bv = net.ofatech.supernaturalbloodlines.core.BloodlineAccess.version(minecraft.player);
        long gv = net.ofatech.supernaturalbloodlines.parts.supernatural.client.GroupClient.version();
        boolean op = minecraft.player.hasPermissions(2);
        if (cachedView == null || cachedBloodlineVersion != bv || cachedGroupVersion != gv || cachedOp != op) {
            cachedView = HubView.of(minecraft.player);
            cachedBloodlineVersion = bv;
            cachedGroupVersion = gv;
            cachedOp = op;
        }
        return cachedView;
    }

    /** Build or retrieve the cached layout, invalidating when dimensions or content counts change. */
    private HubLayout getCachedLayout(int width, int height, List<HubPage> visible) {
        if (cachedLayout != null && lastLayoutWidth == width && lastLayoutHeight == height && lastVisibleCount == visible.size()) {
            return cachedLayout;
        }
        cachedLayout = theme.layout(width, height, visible);
        lastLayoutWidth = width;
        lastLayoutHeight = height;
        lastVisibleCount = visible.size();
        return cachedLayout;
    }

    @Override
    public void tick() {
        // an open hub tells the server so now and then, or the server stops counting it as open
        if (minecraft != null && minecraft.player != null && minecraft.player.tickCount % 400 == 0) {
            HubClient.keepAlive();
        }
        if (HubClientConfig.theme() != themeId) {
            applyTheme();
            resetScroll();
        }
    }

    public HubPage page() {
        return page;
    }

    @Nullable
    public ProfileRoute profile() {
        return profile;
    }

    /** Opens the Profile of a person from the page the player is on; the server answers with what this player may know of them. */
    public void openProfile(java.util.UUID id, String name) {
        openProfile(id, name, false);
    }

    /** {@code op}: the OP view, reached only from Admin; the server answers it only to permission level 2. */
    public void openProfile(java.util.UUID id, String name, boolean op) {
        HubPage origin = profile != null ? profile.origin() : page == HubPage.LOADOUT ? HubPage.SKILLS : page;
        moon = false;
        leaveAppearance();
        profile = new ProfileRoute(id, name, op, origin);
        resetScroll();
        net.ofatech.supernaturalbloodlines.parts.supernatural.client.ProfileClient.clear();
        HubClient.requestProfile(id, op);
        triggerImmediateNarration(true);
    }

    public boolean appearanceOpen() {
        return appearance;
    }

    /** Out of the gallery: the preview goes back to how the player really looks. */
    private void leaveAppearance() {
        appearance = false;
        net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryState.release();
    }

    /** Opens the Appearance gallery over the page or the Profile the player is on. */
    public void openAppearance() {
        if (!appearance) {
            appearance = true;
            moon = false;
            resetScroll();
            triggerImmediateNarration(true);
        }
    }

    public boolean moonOpen() {
        return moon;
    }

    /** Opens the moon calendar over the current page. */
    public void openMoon() {
        if (!moon) {
            moon = true;
            profile = null;
            resetScroll();
            triggerImmediateNarration(true);
        }
    }

    /** One step back: the moon calendar or a Profile to its origin, the Loadout to Skills. False when there is nothing to go back to (Esc then closes the hub). */
    public boolean back() {
        if (appearance) {
            leaveAppearance();
            resetScroll();
            triggerImmediateNarration(true);
            return true;
        }
        if (moon) {
            moon = false;
            resetScroll();
            triggerImmediateNarration(true);
            return true;
        }
        if (profile != null) {
            HubPage origin = profile.origin();
            profile = null;
            resetScroll();
            if (origin != page) {
                setPage(origin);
            }
            triggerImmediateNarration(true);
            return true;
        }
        if (page == HubPage.LOADOUT) {
            setPage(HubPage.SKILLS);
            return true;
        }
        return false;
    }

    /** A page's content changed: its scroll is not the old one's, and neither is whether it overflowed (that decides how much room its viewport keeps for the marker). */
    private void resetScroll() {
        scroll.clear();
        scrollKeys.clear();
        overflowed.clear();
        dragBar = null;
    }

    public void setPage(HubPage p) {
        if (p != page || profile != null || moon || appearance) {
            profile = null;
            moon = false;
            leaveAppearance();
            page = p;
            GuideNav.typing(false); // the Guide's search field lets go of the keyboard when the page changes
            resetScroll();
            HubClient.remember(p);
            triggerImmediateNarration(true);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (HubDev.quiet()) {
            mouseX = -1000;
            mouseY = -1000;
        }
        super.render(g, mouseX, mouseY, partialTick);
        if (minecraft == null || minecraft.player == null) {
            return;
        }
        // the view is built again only when the bloodline, the group or the operator level changes
        HubView view = getCachedView();
        lastView = view; // the key and click handlers between two frames read this one, not a rebuild
        visible = HubPage.visiblePages(view.context());
        if (page != HubPage.LOADOUT || !view.context().loadout()) {
            HubPage shown = HubPage.orFirst(page, view.context());
            if (shown != page) {
                setPage(shown);
            }
        }
        HubPage navPage = profile != null ? profile.origin() : page == HubPage.LOADOUT ? HubPage.SKILLS : page;
        // the layout is worked out again only when the size or the number of tabs changes
        layout = getCachedLayout(width, height, visible);
        theme.drawFrame(g, layout);
        maxScroll.clear();
        reserved.clear();
        reservedTop.clear();
        emblemRect = null;
        Frame f = new Frame(g, mouseX, mouseY, view);
        List<net.ofatech.supernaturalbloodlines.shared.supernatural.HubRequests.Request> requests = net.ofatech.supernaturalbloodlines.parts.supernatural.client.RequestsClient.requests();
        for (int i = 0; i < visible.size(); i++) {
            HubPage p = visible.get(i);
            Rect r = layout.tabs().get(i);
            boolean locked = p.locked(view.context());
            // one tooltip list per tab slot, cleared and reused every frame
 List<Component> tabTip = getTooltipPool(i);
            tabTip.add(Component.translatable(p.langKey()));
            if (p.group() != HubPage.Group.NONE) {
                tabTip.add(Component.translatable(p.group().langKey()).withStyle(net.minecraft.ChatFormatting.GRAY));
            }
            if (p == HubPage.PACK) {
                tabTip.addAll(net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GroupLabels.tabTooltip());
            }
            if (p == HubPage.HOME && !requests.isEmpty()) {
                tabTip.add(Component.translatable("supernaturalbloodlines.hub.home.waiting", requests.size()).withStyle(net.minecraft.ChatFormatting.GOLD));
            }
            if (locked) {
                tabTip.add(Component.translatable("supernaturalbloodlines.hub.locked.tab"));
            }
            f.targets.add(new Target("tab:" + p.name(), r, null, true, tabTip, () -> setPage(p)));
            theme.drawTab(g, r, p, p == navPage, f.focused("tab:" + p.name()));
            if (p == HubPage.HOME && !requests.isEmpty()) {
                badge(g, r, requests.size());
            }
            if (locked) {
                // dimmed, with a lock over it: the page opens (to say what it needs) but the tab reads as shut
                g.fill(r.x(), r.y(), r.right(), r.bottom(), (theme.paper() & 0xFFFFFF) | 0x99000000);
                boolean row = r.w() > 2 * r.h(); // a wide list row gets its lock at the end, a round or square button in the middle
                KitDraw.icon(g, net.ofatech.supernaturalbloodlines.shared.hub.kit.Icons.LOCK, row ? r.right() - 13 : r.x() + (r.w() - 10) / 2, r.y() + (r.h() - 10) / 2, 10, theme.muted());
            }
        }
        var headings = net.ofatech.supernaturalbloodlines.shared.hub.NavGroups.headings(visible);
        for (int i = 0; i < Math.min(headings.size(), layout.headings().size()); i++) {
            theme.drawGroupHeading(g, layout.headings().get(i), headings.get(i).group());
        }
        chrome(f, mouseX, mouseY);
        HubThemeViews views = theme instanceof HubThemeViews v ? v : null;
        if (views != null && !moon && !appearance) { // the moon calendar and the gallery are drawn the same in every theme: not over the origin page's own furniture
            views.drawOverlay(f, page);
        }
        viewOf(page, view).render(f);
        if (views != null && dialog == null && !menu) { // a flag above the page would show through the scrim and the menu
            views.drawAfterPage(g);
        }
        targets = f.targets;
        for (Map.Entry<String, Integer> e : maxScroll.entrySet()) {
            if (e.getValue() > 0 && layout.regions().containsKey(e.getKey())) {
                Rect vp = viewport(e.getKey());
                int offset = scroll.getOrDefault(e.getKey(), 0);
                theme.drawScrollbar(g, vp, offset, e.getValue());
                if (net.ofatech.supernaturalbloodlines.shared.hub.ScrollHint.moreBelow(offset, e.getValue())) {
                    // in the strip the content was clipped above (ScrollHint.GUTTER): it never covers text
                    Component more = Component.literal("\u25BC ").append(Component.translatable("supernaturalbloodlines.hub.scroll_more"));
                    g.drawString(font, more, vp.right() - font.width(more) - 4, vp.bottom() + 1, theme.muted(), false);
                }
            }
        }
        theme.drawFooter(f, layout, page);
        followFocus();
        if (menu) {
            drawThemeMenu(g, mouseX, mouseY);
            return; // no tooltip behind an open menu
        }
        if (dialog != null) {
            KitDraw.confirm(f, theme, width, height, dialogTitle, dialogBody, dialogSafe, dialogYes, dialog.confirmFocused(), dialogLayout());
            return;
        }
        tooltip(g, mouseX, mouseY);
    }

    /** The red dot with a number over a nav entry: how many requests wait. */
    private void badge(GuiGraphics g, Rect r, int count) {
        String n = count > 9 ? "9+" : String.valueOf(count);
        int w = Math.max(10, font.width(n) + 4);
        int x = Math.min(r.right() - w, width - w - 1);
        int y = Math.max(1, r.y() - 3);
        g.fill(x, y, x + w, y + 10, BADGE);
        g.drawString(font, n, x + (w - font.width(n)) / 2, y + 1, BADGE_TEXT, false);
    }

    /** White on this red is 5.1:1 (checked by a test). */
    public static final int BADGE = 0xFFB3261E;
    public static final int BADGE_TEXT = 0xFFFFFFFF;

    /** Pixels at the bottom of a region that a page keeps for something pinned (a wax seal), set by {@link Frame#reserve} before {@link Frame#begin}. */
    private final Map<String, Integer> reserved = new java.util.HashMap<>();

    /** Pixels at the top of a region that a page keeps for a header drawn before {@link Frame#begin} (tabs, a title): it does not scroll and the scroll bar does not cover it. */
    private final Map<String, Integer> reservedTop = new java.util.HashMap<>();

    /** The part of a region that scrolls: the region less what the page reserved at its top (a fixed header) and at its bottom (a seal). */
    private Rect viewport(String name) {
        Rect r = layout.region(name);
        int top = Math.min(r.h(), Math.max(0, reservedTop.getOrDefault(name, 0)));
        int full = Math.max(0, r.h() - top - Math.max(0, reserved.getOrDefault(name, 0)));
        return new Rect(r.x(), r.y() + top, r.w(), net.ofatech.supernaturalbloodlines.shared.hub.ScrollHint.clipHeight(full, overflowed.getOrDefault(name, false)));
    }

    /** What each region shows (a chapter, a book, a task): see {@link Frame#shows}. */
    private final net.ofatech.supernaturalbloodlines.shared.hub.ScrollKeys scrollKeys = new net.ofatech.supernaturalbloodlines.shared.hub.ScrollKeys();

    /** The regions whose content did not fit last frame: each keeps a strip under it for the "more below" marker. */
    private final Map<String, Boolean> overflowed = new HashMap<>();

    /** The view of a page in the current theme; the page answers keys and drags first, see {@link #keyPressed}. */
    private HubPageView viewOf(HubPage p, HubView view) {
        HubThemeViews views = theme instanceof HubThemeViews v ? v : null;
        if (appearance) {
            return views != null ? views.appearance() : HubPages.appearance();
        }
        if (moon) {
            return HubPages.moon();
        }
        if (profile != null) {
            return HubPages.profile();
        }
        return p.locked(view.context()) ? HubPages.locked() : views != null ? views.view(p) : HubPages.shared(p);
    }

    /** The view the last frame was drawn from: building one reads a dozen things off the player, and an input event needs only the page it belongs to. */
    @Nullable
    private HubView lastView;

    @Nullable
    private HubPageView currentView() {
        if (minecraft == null || minecraft.player == null) {
            return null;
        }
        return viewOf(page, lastView != null ? lastView : HubView.of(minecraft.player));
    }

    private ConfirmLayout dialogLayout() {
        return ConfirmLayout.of(width, height, font.split(dialogBody, ConfirmLayout.textWidth(width)).size());
    }

    /** The theme's own chrome: the theme switch, the close button and the counters, when its layout has them. */
    private void chrome(Frame f, int mouseX, int mouseY) {
        Rect cr = layout.chrome().counters();
        if (cr != null) {
            SupernaturalState st = f.view.state();
            theme.drawCounters(f, cr, new Counters(st.sp(), HubHooks.tensura().map(t -> (long) t.ep()).orElse(null)));
        }
        Rect tb = layout.chrome().themeButton();
        if (tb != null) {
            f.targets.add(new Target("theme", tb, null, true, List.of(Component.translatable("supernaturalbloodlines.hub.theme.switch")), () -> openThemeMenu()));
            theme.drawThemeButton(f.g, tb, tb.contains(mouseX, mouseY), f.focused("theme"));
        }
        Rect cb = layout.chrome().close();
        if (cb != null) {
            f.targets.add(new Target("close", cb, null, true, List.of(Component.translatable("supernaturalbloodlines.hub.close")), this::onClose));
            theme.drawClose(f.g, cb, cb.contains(mouseX, mouseY), f.focused("close"));
        }
    }

    /**
     * Asks before something that cannot be undone. Esc and a click outside cancel, Enter on the safe button cancels, so only a deliberate move
     * to {@code yes} confirms.
     */
    private boolean menu;
    private int menuIndex;
    private int ladderChoice;

    /** Which ladder of several the Path shows (0 with one). */
    public int ladderIndex(int count) {
        return Math.max(0, Math.min(count - 1, ladderChoice));
    }

    public void setLadder(int index) {
        ladderChoice = index;
    }

    /**
     * The hook for the warning before a spark would end the path to True Alpha: asks first, Stay is the safe answer, and {@code proceed} runs only on a
     * deliberate yes. The caller decides with {@code TrueAlphaWarning.applies} whether to ask at all.
     */
    public void warnTrueAlpha(Runnable proceed) {
        confirm(Component.translatable("supernaturalbloodlines.hub.true_alpha.title"), Component.translatable("supernaturalbloodlines.hub.true_alpha.body"),
                Component.translatable("supernaturalbloodlines.hub.true_alpha.keep"), Component.translatable("supernaturalbloodlines.hub.true_alpha.yes"), proceed);
    }

    /** Development only (the dev screenshots): puts the screen in a route or section no click is needed for. */
    void devVariant(String variant) {
        if (variant.startsWith("appearance_real_")) {
            DevDemo.real(variant.substring("appearance_real_".length()));
            openAppearance();
            return;
        }
        if (variant.startsWith("appearance_show_")) {
            String[] parts = variant.substring("appearance_show_".length()).split("-");
            DevScene.show(parts[0], java.util.List.of(parts[1]), true);
            openAppearance();
            return;
        }
        if (variant.startsWith("line_")) {
            return; // only the line state (DevShots sets it before the screen opens)
        }
        switch (variant.contains("@") ? variant.substring(0, variant.indexOf('@')) : variant) {
            case "moon" -> openMoon();
            case "appearance", "appearance_hair", "appearance_slime_body", "appearance_true", "appearance_face", "appearance_face_fit", "appearance_face_iris", "appearance_vampire", "appearance_vampire_dark", "appearance_vampire_eyes", "appearance_vampire_glow", "appearance_wolf", "appearance_wolf_eyes", "appearance_wolf_glow",
                    "appearance_wolf_survival", "appearance_wolf_survival_eyes", "appearance_wolf_human", "appearance_wolf_human_glow", "appearance_wolf_human_glow_fit", "appearance_wolf_human_wolf_ears", "appearance_wolf_human_wolf_claws", "appearance_wolf_human_wolf_mouth", "appearance_wolf_human_wolf_head", "appearance_wolf_human_wolf_marks", "appearance_wolf_fur", "appearance_wolf_survival_fur", "appearance_mimicry", "appearance_lizard", "appearance_lizard_human", "appearance_tail", "appearance_skin", "appearance_bone", "appearance_vampire_lizard", "appearance_hybrid", "appearance_hybrid_eyes", "appearance_hybrid_eyes_dark", "appearance_hybrid_glow", "appearance_hybrid_face", "appearance_hybrid_face_mouth", "appearance_hybrid_face_mouth_x", "appearance_hybrid_fangs", "appearance_hybrid_fangs_low", "appearance_hybrid_fangs_far", "appearance_wolf_rank", "appearance_vampire_eyes_style", "appearance_vampire_eyes_slit", "appearance_vampire_eyes_empty", "appearance_vampire_horns" -> {
                DevDemo.appearance(variant);
                openAppearance();
            }
            case "profile" -> openProfile(DevDemo.id("Derek"), "Derek");
            case "profile_beta" -> openProfile(DevDemo.id("Liam"), "Liam");
            case "profile_stranger" -> openProfile(DevDemo.id("Stranger"), "Stranger");
            case "profile_sire" -> openProfile(DevDemo.id("Klaus"), "Klaus");
            case "profile_sired" -> openProfile(DevDemo.id("Tyler"), "Tyler");
            case "profile_self" -> {
                if (minecraft != null && minecraft.player != null) {
                    openProfile(minecraft.player.getUUID(), minecraft.player.getGameProfile().getName());
                }
            }
            case "profile_leader" -> {
                openProfile(DevDemo.id("Derek|lead"), "Derek");
            }
            case "profile_op" -> openProfile(DevDemo.id("Derek|op"), "Derek", true);
            case "profile_group" -> openProfile(DevDemo.id("Group|mate"), "Rowan");
            case "true_alpha_dialog" -> warnTrueAlpha(() -> { });
            // the real flow: the server's warning packet fires this hook, which opens Home and the dialog (the answer packet goes nowhere in a screenshot run)
            case "trial_warn" -> net.ofatech.supernaturalbloodlines.shared.hub.TrialWarnHook.fire();
            case "pack_wolf" -> net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.PackWolves.devSelect(1);
            case "pack_wolf_tensura" -> net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.PackWolves.devSelect(3);
            case "pack_wolf_other" -> net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.PackWolves.devSelect(4);
            case "pack_invite" -> net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.PackInvite.devOpen();
            case "profile_dialog" -> {
                openProfile(DevDemo.id("Derek"), "Derek");
                confirm(Component.translatable("supernaturalbloodlines.hub.profile.action.heal"), Component.translatable("supernaturalbloodlines.hub.profile.confirm.heal", "Derek"),
                        Component.translatable("supernaturalbloodlines.hub.confirm.stay"), Component.translatable("supernaturalbloodlines.hub.profile.action.heal"), () -> { });
            }
            default -> {
                if (variant.startsWith("quests_")) {
                    // quests_all, quests_sb, quests_vmp, quests_ww, quests_enc, quests_ten: the tab the Quests page is drawn on
                    net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.StageQuestsPage.devSetQuestFilter(variant.substring(7));
                } else if (variant.startsWith("guide_")) {
                    // guide_<section or entry>, guide_search=<text>, guide_diaries.<group>.<book> with that book open; a ':' splits the shot list and
                    // names no file, so guide_boss.<boss>, guide_rule.<rule> and guide_beast.<ns>.<path> stand for supernaturalbloodlines:<boss>, rule:<rule>
                    // and the Bestiary entry <ns>:<path>
                    String[] g = variant.substring(6).split("~")[0].split("\\.", 3);
                    boolean beast = g.length == 3 && g[0].equals("beast");
                    String id = beast ? g[1] + ":" + g[2] : g.length == 2 && g[0].equals("boss") ? "supernaturalbloodlines:" + g[1] : g.length == 2 && g[0].equals("rule") ? "rule:" + g[1] : g[0];
                    net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GuideLinks.devChapter(id, g.length == 3 && !beast ? net.ofatech.supernaturalbloodlines.shared.factionguide.LoreBooks.id(g[1], g[2]) : null);
                }
                if (variant.startsWith("admin_")) {
                    net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.AdminPage.devSection(variant.substring(6));
                }
            }
        }
    }

    /** Development only (the dev screenshots): opens the look menu. */
    void devOpenMenu() {
        openThemeMenu();
    }

    private void openThemeMenu() {
        menu = true;
        menuIndex = themeId.ordinal();
    }

    private boolean themeAvailable(HubClientConfig.ThemeId id) {
        return id == HubClientConfig.ThemeId.GRIMOIRE || (HubHooks.theme(id.id()).isPresent() && !(HubDev.noTensura() && id == HubClientConfig.ThemeId.TENSURA));
    }

    /** The menu's rows, under the theme button and right-aligned to it, kept on the screen. */
    private List<Rect> menuRows() {
        Rect tb = layout.chrome().themeButton();
        int n = HubClientConfig.ThemeId.values().length;
        int w = 176;
        int x = tb == null ? width - w - 6 : Math.max(4, Math.min(width - w - 4, tb.right() - w));
        int y = tb == null ? 24 : tb.bottom() + 3;
        List<Rect> rows = new java.util.ArrayList<>();
        for (int i = 0; i < n; i++) {
            rows.add(new Rect(x + 3, Math.min(y + 3 + i * 18, height - 21 * (n - i)), w - 6, 16));
        }
        return rows;
    }

    private void chooseTheme(int index) {
        HubClientConfig.ThemeId id = HubClientConfig.ThemeId.values()[index];
        if (themeAvailable(id)) {
            HubClientConfig.setTheme(id);
        }
        menu = false;
    }

    /** The look menu: every theme, the one in use ticked, one that cannot be drawn greyed with what it needs. */
    private void drawThemeMenu(GuiGraphics g, int mouseX, int mouseY) {
        List<Rect> rows = menuRows();
        Rect first = rows.get(0);
        Rect last = rows.get(rows.size() - 1);
        Rect box = new Rect(first.x() - 3, first.y() - 3, first.w() + 6, last.bottom() - first.y() + 6);
        g.fill(box.x(), box.y(), box.right(), box.bottom(), 0xFF000000 | theme.paper());
        g.renderOutline(box.x(), box.y(), box.w(), box.h(), theme.accent());
        HubClientConfig.ThemeId[] all = HubClientConfig.ThemeId.values();
        for (int i = 0; i < all.length; i++) {
            Rect r = rows.get(i);
            boolean ok = themeAvailable(all[i]);
            boolean hot = i == menuIndex || r.contains(mouseX, mouseY);
            if (hot) {
                g.fill(r.x(), r.y(), r.right(), r.bottom(), (theme.accent() & 0xFFFFFF) | 0x33000000);
                if (i == menuIndex) {
                    g.renderOutline(r.x(), r.y(), r.w(), r.h(), theme.focusColor());
                }
            }
            Component name = Component.translatable("supernaturalbloodlines.hub.theme." + all[i].id());
            g.drawString(font, name, r.x() + 6, r.y() + 4, ok ? theme.ink() : theme.muted(), false);
            if (!ok) {
                Component need = Component.translatable("supernaturalbloodlines.hub.theme.needs." + all[i].id());
                g.drawString(font, need, r.right() - font.width(need) - 5, r.y() + 4, theme.muted(), false);
            } else if (all[i] == themeId) {
                g.drawString(font, "\u2713", r.right() - 12, r.y() + 4, theme.accent(), false);
            }
        }
    }
    public void confirm(Component title, Component body, Component safe, Component yes, Runnable action) {
        dialog = new ConfirmModel();
        dialogSafe = safe;
        dialogTitle = title;
        dialogBody = body;
        dialogYes = yes;
        dialogAction = action;
        triggerImmediateNarration(true);
    }

    private void dialogResult(ConfirmModel.Result r) {
        if (r == ConfirmModel.Result.NONE) {
            return;
        }
        Runnable action = dialogAction;
        dialog = null;
        dialogAction = () -> { };
        if (r == ConfirmModel.Result.CONFIRM) {
            action.run();
        }
    }

    /** After a keyboard move, scrolls the focused target's region so it shows (it is drawn there from the next frame). */
    private void followFocus() {
        if (!scrollToFocus) {
            return;
        }
        scrollToFocus = false;
        Target t = target(focus);
        if (t != null && t.region() != null && layout.regions().containsKey(t.region())) {
            int now = scroll.getOrDefault(t.region(), 0);
            int next = Math.min(maxScroll.getOrDefault(t.region(), 0), HubFocus.scrollToShow(now, viewport(t.region()), t.rect()));
            scroll.put(t.region(), next);
        }
    }

    /** Whether the pointer is on a target that can be seen there: on its rectangle and, for one in a scrolling region, inside that region's viewport (a tile half under a fixed header is not there above the header). */
    private boolean under(Target t, double x, double y) {
        if (!t.shown() || !t.rect().contains(x, y)) {
            return false;
        }
        return t.region() == null || !layout.regions().containsKey(t.region()) || viewport(t.region()).contains(x, y);
    }

    private void tooltip(GuiGraphics g, int mouseX, int mouseY) {
        Target hovered = null;
        for (Target t : targets) {
            if (under(t, mouseX, mouseY)) {
                hovered = t;
            }
        }
        if (hovered != null) {
            if (!hovered.tipRedundant()) {
                g.renderComponentTooltip(font, hovered.tooltip(), mouseX, mouseY);
            }
            return;
        }
        Target focused = keyboard ? target(focus) : null;
        if (focused != null && focused.shown() && !focused.tipRedundant()) {
            // above the row, so it never covers the row below (the next one keyboard focus moves to); below it only where no room is left above
            int h = focused.tooltip().size() * 10 + 6;
            int top = focused.rect().y() - 2 - h;
            g.renderComponentTooltip(font, focused.tooltip(), focused.rect().x(), (top >= 4 ? top + 3 : focused.rect().bottom() + 3) + 12);
        }
    }

    @Nullable
    private Target target(@Nullable String id) {
        if (id == null) {
            return null;
        }
        for (Target t : targets) {
            if (t.id().equals(id)) {
                return t;
            }
        }
        return null;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(g); // no blur: the book is the screen, and blur makes its pixel art muddy
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (menu && dialog == null) {
            List<Rect> rows = menuRows();
            for (int i = 0; i < rows.size(); i++) {
                if (button == 0 && rows.get(i).contains(mouseX, mouseY)) {
                    chooseTheme(i);
                    return true;
                }
            }
            menu = false; // a click anywhere else closes it
            return true;
        }
        if (dialog != null) {
            if (button != 0) {
                return true; // only the left mouse button answers a dialog: a right click on Leave pack does not leave
            }
            ConfirmLayout cl = dialogLayout();
            if (cl.panel().contains(mouseX, mouseY) && !cl.safe().contains(mouseX, mouseY) && !cl.confirm().contains(mouseX, mouseY)) {
                return true;
            }
            dialogResult(ConfirmModel.click(cl.confirm().contains(mouseX, mouseY)));
            return true;
        }
        if (button == 0 && pressBar(mouseX, mouseY)) {
            return true;
        }
        dragEmblem = button == 0 && emblemRect != null && emblemRect.contains(mouseX, mouseY);
        HubPageView pv = currentView();
        if (pv != null && pv.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button == 0) {
            for (Target t : targets) {
                if (t.action() != null && under(t, mouseX, mouseY)) {
                    focus = t.id();
                    t.action().run();
                    keyboard = false; // the mouse moved the focus (an action may move it on with focusOn): no tooltip pinned to it
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (dialog != null) {
            return true;
        }
        if (dragBar != null && button == 0) {
            dragBarTo(mouseY);
            return true;
        }
        HubPageView v = currentView();
        if (v != null && v.mouseDragged(mouseX, mouseY, dx, dy, button)) {
            return true;
        }
        if (dragEmblem && button == 0) {
            modelDrag.drag(dx);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragEmblem = false;
        if (dragBar != null && button == 0) {
            dragBar = null;
            return true;
        }
        HubPageView pv = dialog == null && !menu ? currentView() : null;
        if (pv != null && pv.mouseReleased(mouseX, mouseY, button)) {
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (dialog != null) {
            return true; // nothing scrolls behind a dialog
        }
        if (!menu) {
            HubPageView pv = currentView();
            if (pv != null && pv.mouseScrolled(mouseX, mouseY, scrollY)) {
                return true;
            }
        }
        String region = regionAt(mouseX, mouseY);
        if (region == null) {
            return false;
        }
        scroll.put(region, Math.max(0, Math.min(maxScroll.getOrDefault(region, 0), scroll.getOrDefault(region, 0) - (int) Math.signum(scrollY) * 10)));
        return true;
    }

    @Nullable
    private String regionAt(double x, double y) {
        if (layout == null) {
            return null;
        }
        for (Map.Entry<String, Rect> e : layout.regions().entrySet()) {
            if (e.getValue().contains(x, y)) {
                return e.getKey();
            }
        }
        return barAt(x, y);
    }

    /** The region whose scroll bar (drawn only when it overflows, a pixel right of its viewport) is under the mouse. */
    @Nullable
    private String barAt(double x, double y) {
        if (layout == null) {
            return null;
        }
        for (Map.Entry<String, Integer> e : maxScroll.entrySet()) {
            if (e.getValue() > 0 && layout.regions().containsKey(e.getKey())) {
                Rect vp = viewport(e.getKey());
                if (new Rect(vp.right() + 1, vp.y(), net.ofatech.supernaturalbloodlines.shared.hub.kit.KitMetrics.SCROLL_W, vp.h()).contains(x, y)) {
                    return e.getKey();
                }
            }
        }
        return null;
    }

    /** The region whose thumb is held, and where on the thumb it was grabbed. */
    @Nullable
    private String dragBar;
    private int dragGrab;

    /** A press on a scroll bar: on the thumb it grabs it, on the track it jumps so the thumb centres there and grabs it. */
    private boolean pressBar(double mouseX, double mouseY) {
        String region = barAt(mouseX, mouseY);
        if (region == null) {
            return false;
        }
        Rect vp = viewport(region);
        int max = maxScroll.getOrDefault(region, 0);
        var t = net.ofatech.supernaturalbloodlines.shared.hub.kit.KitMetrics.thumb(vp.h(), scroll.getOrDefault(region, 0), max);
        int at = (int) mouseY - vp.y();
        if (at < t.top() || at >= t.top() + t.length()) {
            scroll.put(region, net.ofatech.supernaturalbloodlines.shared.hub.kit.KitMetrics.offsetFor(vp.h(), at - t.length() / 2, max));
            dragGrab = t.length() / 2;
        } else {
            dragGrab = at - t.top();
        }
        dragBar = region;
        return true;
    }

    private void dragBarTo(double mouseY) {
        Rect vp = viewport(dragBar);
        scroll.put(dragBar, net.ofatech.supernaturalbloodlines.shared.hub.kit.KitMetrics.offsetFor(vp.h(), (int) mouseY - vp.y() - dragGrab, maxScroll.getOrDefault(dragBar, 0)));
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (menu && dialog == null) {
            if (HubKeybinds.HUB.matches(key, scanCode)) {
                onClose(); // the hub key closes the hub even with the look menu open
                return true;
            }
            int n = HubClientConfig.ThemeId.values().length;
            switch (key) {
                case GLFW.GLFW_KEY_ESCAPE -> menu = false;
                case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_TAB -> menuIndex = (menuIndex + 1) % n;
                case GLFW.GLFW_KEY_UP -> menuIndex = (menuIndex + n - 1) % n;
                case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> chooseTheme(menuIndex);
                default -> { }
            }
            return true; // the menu takes every key while it is open
        }
        if (dialog != null) {
            // the hub key cancels, like Escape: the dialog never traps a player who pressed the key that opened the hub
            ConfirmModel.Key k = HubKeybinds.HUB.matches(key, scanCode) ? ConfirmModel.Key.ESCAPE : switch (key) {
                case GLFW.GLFW_KEY_ESCAPE -> ConfirmModel.Key.ESCAPE;
                case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> ConfirmModel.Key.ENTER;
                case GLFW.GLFW_KEY_TAB -> ConfirmModel.Key.TAB;
                case GLFW.GLFW_KEY_LEFT -> ConfirmModel.Key.LEFT;
                case GLFW.GLFW_KEY_RIGHT -> ConfirmModel.Key.RIGHT;
                default -> null;
            };
            if (k != null) {
                dialogResult(dialog.press(k));
                if (dialog != null) {
                    triggerImmediateNarration(false); // the focus moved to the other button
                }
            }
            return true; // a dialog takes every key: nothing behind it moves
        }
        HubPageView typing = currentView();
        if (typing != null && typing.typing()) {
            typing.keyPressed(key, modifiers); // a search box has the keyboard: no key reaches the hub's hotkeys, not even the hub key
            return true;
        }
        if (HubKeybinds.HUB.matches(key, scanCode)) {
            onClose(); // the hub key always wins, even bound to a digit
            return true;
        }
        // the page asks first: a radial tree or a ring uses the arrows, a list may use Enter; what it leaves goes to the hub
        HubPageView v = currentView();
        if (v != null && v.keyPressed(key, modifiers)) {
            return true;
        }
        boolean plain = (modifiers & (GLFW.GLFW_MOD_SHIFT | GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT | GLFW.GLFW_MOD_SUPER)) == 0;
        if (plain && FocusOrder.isHomeKey(key)) {
            setPage(HubPage.HOME);
            return true;
        }
        List<HubPage> numbered = visible.stream().filter(p -> p != HubPage.HOME).toList();
        var jump = plain ? FocusOrder.pageForKey(key, numbered.size()) : java.util.OptionalInt.empty();
        if (jump.isPresent()) {
            setPage(numbered.get(jump.getAsInt()));
            return true;
        }
        boolean shift = (modifiers & GLFW.GLFW_MOD_SHIFT) != 0;
        switch (key) {
            case GLFW.GLFW_KEY_TAB -> moveFocus(shift ? -1 : 1);
            case GLFW.GLFW_KEY_DOWN -> moveFocus(1);
            case GLFW.GLFW_KEY_UP -> moveFocus(-1);
            case GLFW.GLFW_KEY_LEFT -> setPage(HubFocus.page(visible, page, -1));
            case GLFW.GLFW_KEY_RIGHT -> setPage(HubFocus.page(visible, page, 1));
            case GLFW.GLFW_KEY_ESCAPE -> {
                if (!back()) {
                    return super.keyPressed(key, scanCode, modifiers);
                }
            }
            case GLFW.GLFW_KEY_BACKSPACE -> back();
            case GLFW.GLFW_KEY_PAGE_DOWN -> pageScroll(1);
            case GLFW.GLFW_KEY_PAGE_UP -> pageScroll(-1);
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> {
                Target t = target(focus);
                if (t != null && t.action() != null) {
                    t.action().run();
                }
            }
            default -> {
                return super.keyPressed(key, scanCode, modifiers);
            }
        }
        return true;
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        HubPageView v = dialog == null && !menu ? currentView() : null;
        return v != null && v.charTyped(c, modifiers) || super.charTyped(c, modifiers);
    }

    /** Development screenshots only: scroll every region by the same fraction of its available travel. */
    void devScroll(int percent) {
        maxScroll.forEach((region, max) -> scroll.put(region, Math.round(max * percent / 100f)));
    }

    /** Development screenshots only: scroll one region by a fraction of its travel. */
    void devScrollRegion(String region, int percent) {
        scroll.put(region, Math.round(maxScroll.getOrDefault(region, 0) * percent / 100f));
    }

    /** The id of the target that has the keyboard focus, or null. */
    @Nullable
    public String focusId() {
        return focus;
    }

    /** Development only: a left click at the centre of where this frame drew the target, through the real click path; false when the target is not there. */
    public boolean devClick(String id) {
        Target t = target(id);
        if (t == null) {
            return false;
        }
        Rect r = t.rect();
        return mouseClicked(r.x() + r.w() / 2.0, r.y() + r.h() / 2.0, 0);
    }

    /** Puts the keyboard focus on a target of this frame by id: a page that walks its own tree with the arrows moves it this way. */
    public void focusOn(String id) {
        keyboard = true;
        focus = id;
        scrollToFocus = true;
        triggerImmediateNarration(false);
    }

    private void moveFocus(int delta) {
        keyboard = true;
        focus = HubFocus.move(FocusOrder.order(targets.stream().map(Target::id).toList()), focus, delta);
        scrollToFocus = true;
        triggerImmediateNarration(false);
    }

    /** What a screen reader says: the page and the focused target, or, over a confirm dialog, the dialog and its focused button (see {@link Narration}). */
    @Override
    protected void updateNarrationState(NarrationElementOutput output) {
        Target t = target(focus);
        List<String> tip = t == null ? null : t.tooltip().stream().map(Component::getString).toList();
        String focused = dialog == null ? null : (dialog.confirmFocused() ? dialogYes : dialogSafe).getString();
        String where = appearance ? Component.translatable("supernaturalbloodlines.hub.appearance.title").getString()
                : moon ? Component.translatable("supernaturalbloodlines.hub.moon.title").getString()
                : profile != null ? Component.translatable("supernaturalbloodlines.hub.profile.narration", profile.name()).getString()
                : Component.translatable(page.langKey()).getString();
        for (String line : Narration.lines(where, tip,
                dialog == null ? null : dialogTitle.getString(), dialog == null ? null : dialogBody.getString(), focused)) {
            output.add(NarratedElementType.TITLE, line);
        }
    }

    /** PgUp / PgDn: the focused target's region, else the main one. */
    private void pageScroll(int direction) {
        Target t = target(focus);
        String region = t != null && t.region() != null ? t.region() : HubLayout.MAIN;
        if (layout != null && layout.regions().containsKey(region)) {
            scroll.put(region, HubFocus.pageScroll(scroll.getOrDefault(region, 0), maxScroll.getOrDefault(region, 0), viewport(region), direction));
        }
    }

    @Override
    protected void init() {
        super.init();
        net.ofatech.supernaturalbloodlines.shared.hub.kit.TextCache.clear(); // a resize or a reload starts the cache again
        net.ofatech.supernaturalbloodlines.shared.hud.LoadoutAccess.hubOpened(); // the Loadout page lists what the server sends the wheel
    }

    @Override
    public void removed() {
        super.removed();
        net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GalleryState.hubClosed();
        GuideNav.hubClosed();
        net.ofatech.supernaturalbloodlines.shared.hub.kit.TextCache.clear();
        lastView = null;
        net.ofatech.supernaturalbloodlines.shared.hub.kit.client.UiMotion.clear();
        KitDraw.activeTheme(null);
        net.ofatech.supernaturalbloodlines.shared.hub.AdminHandoff.take(); // an offer nobody took must not preselect a person in a later session
        net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.PackInvite.reset();
        HubClient.sendOpen(false);
        net.ofatech.supernaturalbloodlines.shared.hud.LoadoutAccess.hubClosed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** What a page draws with during one frame: the theme, the named regions, and the targets it registers. */
    public final class Frame implements UiContext {
        public final GuiGraphics g;
        public final int mouseX;
        public final int mouseY;
        public final HubView view;
        final List<Target> targets = new ArrayList<>();
        @Nullable
        private String region;
        @Nullable
        private Rect clip;

        Frame(GuiGraphics g, int mouseX, int mouseY, HubView view) {
            this.g = g;
            this.mouseX = mouseX;
            this.mouseY = mouseY;
            this.view = view;
        }

        @Override
        public GuiGraphics g() {
            return g;
        }

        public HubTheme theme() {
            return theme;
        }

        /**
         * Hands the selection's detail to the theme: it draws it in its own place (the opposite page, a bottom bar, an info pane). The current
         * region and its clip are set aside while it draws and put back after, so a place outside MAIN is seen and clickable.
         */
        public void detail(Detail d) {
            Rect r = layout.chrome().detail() != null ? layout.chrome().detail() : layout.region(HubLayout.SIDE);
            String savedRegion = region;
            Rect savedClip = clip;
            if (savedClip != null) {
                g.disableScissor();
            }
            region = null;
            clip = null;
            theme.drawDetail(this, r, d);
            region = savedRegion;
            clip = savedClip;
            if (savedClip != null) {
                g.enableScissor(savedClip.x(), savedClip.y(), savedClip.right(), savedClip.bottom());
            }
        }

        /** The emblem in {@code r} (a page picks the place; {@code Chrome.emblem} is the theme's default): the live model, turned by dragging. */
        public void emblem(Rect r) {
            List<HubModel.LadderView> ladders = view.ladders();
            float progress = ladders.isEmpty() ? 0f : HubModel.progress(ladders.get(ladderIndex(ladders.size())));
            List<EmblemData.Rung> rungs = ladders.isEmpty() ? List.of()
                    : ladders.get(ladderIndex(ladders.size())).rungs().stream().map(rr -> new EmblemData.Rung(net.ofatech.supernaturalbloodlines.shared.i18n.DataText.of("rung", rr.id(), "name", rr.name()).getString(), rr.status())).toList();
            emblemRect = r;
            theme.drawEmblem(this, r, new EmblemData(progress, rungs, view.player(), modelDrag));
        }

        public void emblem() {
            Rect r = layout.chrome().emblem();
            if (r != null) {
                emblem(r);
            }
        }

        @Override
        public void confirm(Component title, Component body, Component safe, Component yes, Runnable action) {
            HubScreen.this.confirm(title, body, safe, yes, action);
        }

        /** Asks first with the standard "Stay" as the safe button. */
        public void confirm(Component title, Component body, Component yes, Runnable action) {
            HubScreen.this.confirm(title, body, Component.translatable("supernaturalbloodlines.hub.confirm.stay"), yes, action);
        }

        public HubScreen screen() {
            return HubScreen.this;
        }

        @Override
        public Font font() {
            return font;
        }

        public HubLayout layout() {
            return layout;
        }

        public Rect region(String name) {
            return layout.region(name);
        }

        /** Keeps {@code pixels} at the bottom of a region out of its scrolling content, so something pinned there (a seal) is never cut; call before {@link #begin}. */
        public void reserve(String name, int pixels) {
            reserved.put(name, pixels);
        }

        /** Keeps {@code pixels} at the top of a region out of its scrolling content: draw the header there (from {@code region(name).y()}) before {@link #begin}; call this first. */
        public void reserveTop(String name, int pixels) {
            reservedTop.put(name, pixels);
        }

        /**
         * Says what region {@code name} shows now (a chapter, an open book, the chosen task): when that changes, the region starts at its top, so a short chapter
         * opened after a long one is not shown scrolled past its end. Call before {@link #begin}.
         */
        public void shows(String name, Object key) {
            if (scrollKeys.opened(name, key)) {
                scroll.put(name, 0);
                overflowed.remove(name);
            }
        }

        /** The foot of the region being drawn, in the coordinates the page draws in (moved by its scroll): where a short page pins its bottom and ends. */
        public int floor() {
            return net.ofatech.supernaturalbloodlines.shared.hub.ScrollHint.floor(clip.bottom(), scroll.getOrDefault(region, 0));
        }

        /** Starts drawing into a region: clips to it and returns the top y, moved by its scroll. */
        public int begin(String name) {
            region = name;
            clip = viewport(name);
            g.enableScissor(clip.x(), clip.y(), clip.right(), clip.bottom());
            return clip.y() - scroll.getOrDefault(name, 0);
        }

        /** Where the clip of the region being drawn ends (no limit outside a region): a row that would cross it is not drawn, see {@link net.ofatech.supernaturalbloodlines.shared.hub.ScrollHint#rowFits}. */
        public int clipBottom() {
            return clip == null ? Integer.MAX_VALUE : clip.bottom();
        }

        /** Where the clip of the region being drawn starts: a line of text that begins above it is half cut, so it is not drawn. */
        public int clipTop() {
            return clip == null ? Integer.MIN_VALUE : clip.y();
        }

        /** Whether any of {@code r} is inside the clip being drawn into: a tile that is, even half, is drawn and the scissor cuts it; one that is not is neither drawn nor pointed at. */
        public boolean visible(Rect r) {
            return clip == null || r.overlaps(clip);
        }

        /** Whether a row {@code h} tall at {@code y} is whole above the clip: the pages draw only such rows (their targets are registered either way). */
        public boolean whole(int y, int h) {
            return net.ofatech.supernaturalbloodlines.shared.hub.ScrollHint.rowFits(y, h, clipBottom());
        }

        /**
         * Draws {@code body} clipped to {@code box} outside any region (a fixed pane): what crosses its bottom is not drawn and cannot be pointed at, so a tall section
         * never spills over the buttons under it. Returns what {@code body} returns.
         */
        public int within(Rect box, java.util.function.IntSupplier body) {
            Rect saved = clip;
            clip = box;
            g.enableScissor(box.x(), box.y(), box.right(), box.bottom());
            try {
                return body.getAsInt();
            } finally {
                g.disableScissor();
                clip = saved;
            }
        }

        /** Ends the region; {@code bottom} is where its content ended, which bounds its scroll. */
        public void end(int bottom) {
            g.disableScissor();
            int now = scroll.getOrDefault(region, 0);
            int full = layout.region(region).h() - Math.max(0, reservedTop.getOrDefault(region, 0)) - Math.max(0, reserved.getOrDefault(region, 0));
            overflowed.put(region, net.ofatech.supernaturalbloodlines.shared.hub.ScrollHint.overflows(bottom + now - clip.y(), full));
            int max = net.ofatech.supernaturalbloodlines.shared.hub.ScrollHint.maxScroll(bottom, now, clip.bottom());
            maxScroll.put(region, max);
            scroll.put(region, Math.min(now, max));
            region = null;
            clip = null;
        }

        /** Registers a target; one scrolled out of its region can take the focus but not the mouse. Ids are unique within a frame. */
        @Override
        public void target(String id, Rect r, List<Component> tooltip, @Nullable Runnable action) {
            targets.add(new Target(id, r, region, clip == null || r.overlaps(clip), tooltip, action));
        }

        /**
         * A list row's target: one not {@code drawn} (half under an edge) takes the focus, which scrolls it in, but not the mouse; with {@code labelWhole}
         * its tooltip, the label it draws uncut, is narrated but not drawn over the rows beside it.
         */
        public void row(String id, Rect r, Component label, boolean drawn, boolean labelWhole, @Nullable Runnable action) {
            targets.add(new Target(id, r, region, drawn && (clip == null || r.overlaps(clip)), List.of(label), action, labelWhole));
        }

        @Override
        public boolean hovered(Rect r) {
            return r.contains(mouseX, mouseY) && (clip == null || clip.contains(mouseX, mouseY));
        }

        @Override
        public boolean focused(String id) {
            return id.equals(focus);
        }

        public String selectedTask() {
            return selectedTask;
        }

        public void select(String taskId) {
            selectedTask = taskId;
        }

        /** Asks the server to claim; it re-checks everything and answers with the sync (and a message on a refusal). */
        public void claim(String taskId) {
            PacketDistributor.sendToServer(new ClaimTaskPayload(taskId));
        }
    }
}
