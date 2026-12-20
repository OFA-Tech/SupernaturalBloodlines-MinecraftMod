package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import net.ofatech.supernaturalbloodlines.client.Toasts;
import net.ofatech.supernaturalbloodlines.shared.hub.HubPage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.theme.BloodMoonTheme;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.theme.GrimoireTheme;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.supernatural.net.HubSnapshotPayload;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.RequestsClient;
import net.ofatech.supernaturalbloodlines.parts.supernatural.net.HubOpenPayload;
import net.ofatech.supernaturalbloodlines.parts.supernatural.net.HubSnapshotRequestPayload;
import net.ofatech.supernaturalbloodlines.shared.hub.HubHooks;
import net.ofatech.supernaturalbloodlines.shared.hub.OtherMods;

/**
 * Client only: opens the hub and keeps the last snapshot the server sent (asked for on every open, never kept in sync).
 */
public final class HubClient {
    private static volatile HubSnapshotPayload snapshot = HubSnapshotPayload.EMPTY;
    private static HubPage lastPage = HubPage.HOME;
    static final String RITES_MOVED = "supernaturalbloodlines.rites.moved";

    private HubClient() {
    }

    /**
     * The Alpha Trial was refused for an open True Alpha path (R147): the hub opens on Home and shows the warning; "take the spark" answers the
     * server, which then lets the rite start. The screen is the same one the profile uses ({@link HubScreen#warnTrueAlpha}).
     */
    static void onTrialWarning() {
        open(HubPage.HOME);
        if (Minecraft.getInstance().screen instanceof HubScreen s) {
            // the answer goes to the server, and the hub closes: the server's reply is a chat line, which a screen would hide
            s.warnTrueAlpha(() -> {
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(net.ofatech.supernaturalbloodlines.core.network.TrialConfirmPayload.INSTANCE);
                Minecraft.getInstance().setScreen(null);
            });
        }
    }

    public static void register() {
        net.ofatech.supernaturalbloodlines.shared.hub.TrialWarnHook.set(HubClient::onTrialWarning);
        net.ofatech.supernaturalbloodlines.shared.hub.kit.NumberText.language = () -> Minecraft.getInstance().getLanguageManager().getSelected();
        net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.TrackHud.register();
        net.ofatech.supernaturalbloodlines.shared.hud.HudStyle.install(() -> switch (HubClientConfig.theme()) {
            case BLOOD_MOON -> net.ofatech.supernaturalbloodlines.shared.hud.HudStyle.Style.BLOOD_MOON;
            case TENSURA -> net.ofatech.supernaturalbloodlines.shared.hud.HudStyle.Style.TENSURA;
            default -> net.ofatech.supernaturalbloodlines.shared.hud.HudStyle.Style.GRIMOIRE;
        });
        net.ofatech.supernaturalbloodlines.shared.hub.HubPage.useOtherMods(() -> !net.ofatech.supernaturalbloodlines.shared.hub.OtherMods.installed().isEmpty());
        net.ofatech.supernaturalbloodlines.shared.hub.HubPage.useGroups(() -> net.ofatech.supernaturalbloodlines.core.EnabledParts.isEnabled("species"));
        net.ofatech.supernaturalbloodlines.shared.hub.HubPage.usePackKey(() -> net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GroupLabels.tabKey(
                net.ofatech.supernaturalbloodlines.parts.supernatural.client.GroupClient.view()));
        DevShots.registerIfRequested(); // development only: a no-op unless the JVM property is set
        // forget the last snapshot when leaving a world, so another world never shows its names
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            snapshot = HubSnapshotPayload.EMPTY;
            RequestsClient.clear();
            net.ofatech.supernaturalbloodlines.parts.supernatural.client.WardClient.clear();
            net.ofatech.supernaturalbloodlines.parts.supernatural.client.TaskListClient.clear();
            net.ofatech.supernaturalbloodlines.parts.supernatural.client.GroupClient.clear();
            net.ofatech.supernaturalbloodlines.parts.supernatural.client.ClanClient.clear();
            net.ofatech.supernaturalbloodlines.parts.supernatural.client.BrotherhoodClient.clear();
        });
        // the one-time "rites moved" line comes at login, often while a screen (the book, the hub) hides the chat: it is shown as a toast too
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientChatReceivedEvent.System e) -> {
            if (Minecraft.getInstance().screen != null && e.getMessage().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tc
                    && tc.getKey().equals(RITES_MOVED)) {
                Toasts.tell(e.getMessage());
            }
        });
        // a name in a request message links here: the hub opens on that person (client only, the server is never asked to run it)
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RegisterClientCommandsEvent e) -> e.getDispatcher().register(
                net.ofatech.supernaturalbloodlines.core.command.ModCommands.root().then(net.minecraft.commands.Commands.literal(net.ofatech.supernaturalbloodlines.shared.supernatural.ProfileLink.COMMAND)
                        .then(net.minecraft.commands.Commands.argument("id", net.minecraft.commands.arguments.UuidArgument.uuid())
                                .then(net.minecraft.commands.Commands.argument("name", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                                        .executes(ctx -> {
                                            openProfile(net.minecraft.commands.arguments.UuidArgument.getUuid(ctx, "id"), com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "name"));
                                            return 1;
                                        }))))));
        HubHooks.setHubOpener(HubClient::open);
        HubHooks.setAppearanceOpener(HubClient::openAppearancePanel);
        net.ofatech.supernaturalbloodlines.parts.supernatural.client.studio.AppearanceRedirect.register();
        net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap.SkillMapRedirect.register();
        HubHooks.setSkillsOpener(HubClient::openOurSkills);
        HubHooks.setCurrentTheme(HubClient::themeFor);
        HubHooks.addTheme(new HubHooks.Theme(HubClientConfig.ThemeId.GRIMOIRE.id(), () -> true, GrimoireTheme::new));
        HubHooks.addTheme(new HubHooks.Theme(HubClientConfig.ThemeId.BLOOD_MOON.id(), () -> true, BloodMoonTheme::new));
        if (ModList.get().isLoaded("enchanted")) {
            HubModel.ritesCountWhen(() -> net.ofatech.supernaturalbloodlines.parts.supernatural.task.RiteSignal.countable());
        }
        if (RiteLinks.available()) {
            // Enchanted's book is a Modopedia book, opened the way its item opens it; without the book in the inventory (or worn) the badge says so and does nothing
            OtherMods.install(new OtherMods.Entry("enchanted_book", "enchanted", "", "supernaturalbloodlines.hub.other_mods.enchanted_book"), new OtherMods.Opener() {
                @Override
                public boolean works() {
                    return RiteLinks.available();
                }

                @Override
                public String blocked() {
                    return RiteLinks.hasBook() ? null : RiteLinks.NEEDS_BOOK;
                }

                @Override
                public void open() {
                    openEnchantedBook();
                }
            });
            net.ofatech.supernaturalbloodlines.parts.supernatural.client.book.EnchantedBook.register();
        }
    }

    /**
     * The theme the player has chosen (or the one named by {@code id}, for screenshots), as the hub itself shows it: a theme that is not there, or is of the
     * wrong type, is the Grimoire. Other parts' screens ask for it through {@link HubHooks#currentTheme}.
     */
    static java.util.Optional<net.ofatech.supernaturalbloodlines.shared.hub.HubTheme> themeFor(String id) {
        HubClientConfig.ThemeId wanted = id == null ? HubClientConfig.theme() : HubClientConfig.ThemeId.valueOf(id.toUpperCase(java.util.Locale.ROOT));
        HubClientConfig.ThemeId shown = HubClientConfig.resolve(wanted, other -> HubHooks.theme(other).isPresent());
        return java.util.Optional.of(HubHooks.theme(shown.id()).map(t -> t.factory().get()).orElseGet(GrimoireTheme::new));
    }

    /**
     * Enchanted's book, The Art of Witchcraft, is a Modopedia book: opened the way its item opens it.
     * shortcut: by reflection, because Modopedia is not on our compile classpath; add it as compileOnly if more of its API is needed.
     */
    public static void openEnchantedBook() {
        try {
            Class.forName("net.favouriteless.modopedia.client.BookOpenHandler").getMethod("tryOpenBook", ResourceLocation.class)
                    .invoke(null, ResourceLocation.fromNamespaceAndPath("enchanted", "art_of_witchcraft"));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Modopedia's BookOpenHandler.tryOpenBook is not there", e);
        }
    }

    public static void receive(HubSnapshotPayload payload) {
        snapshot = payload;
    }

    public static HubSnapshotPayload snapshot() {
        return snapshot;
    }

    static void remember(HubPage page) {
        lastPage = page;
    }

    private static boolean openedThisSession;

    /** Home the first time in a session and whenever a request waits, else the page the player left (the Settings option "open on" can force either). */
    public static void open() {
        boolean waiting = !RequestsClient.requests().isEmpty();
        boolean home = HubClientConfig.openOnHome() ? !openedThisSession || waiting : waiting;
        openedThisSession = true;
        open(home ? HubPage.HOME : lastPage);
    }

    /** The hub on Home, then on that person's Profile (from a chat name). */
    static void openProfile(java.util.UUID id, String name) {
        open(HubPage.HOME);
        if (Minecraft.getInstance().screen instanceof HubScreen s) {
            s.openProfile(id, name);
        }
    }

    /** The "answer request" key: Home, with the first request focused. */
    public static void openRequests() {
        openedThisSession = true;
        open(HubPage.HOME);
    }

    /** Back in the main menu: the next world starts a new session. */
    public static void newSession() {
        openedThisSession = false;
        lastPage = HubPage.HOME;
    }

    /** Asks for a snapshot again: the server takes that as "still open" (see {@code HubPresence}). */
    static void keepAlive() {
        var connection = Minecraft.getInstance().getConnection();
        if (connection != null && DevShots.demo() == null && connection.hasChannel(HubSnapshotRequestPayload.TYPE)) {
            PacketDistributor.sendToServer(HubSnapshotRequestPayload.INSTANCE);
        }
    }

    static void open(HubPage page) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getConnection() == null) {
            return;
        }
        if (mc.getConnection().hasChannel(HubSnapshotRequestPayload.TYPE)) {
            PacketDistributor.sendToServer(HubSnapshotRequestPayload.INSTANCE);
        }
        lastPage = page;
        mc.setScreen(new HubScreen(page));
        sendOpen(true);
    }

    /**
     * The skill map (R527, R532): Vampirism's skill key and badge and the Other mods badge open the hub on its Skills page, where the map is drawn in the page itself. The
     * standalone full-screen map only opens when the hub cannot show that page (no world, the page not shown to this player).
     */
    static void openOurSkills() {
        Minecraft mc = Minecraft.getInstance();
        Screen hub = skillsScreen();
        mc.setScreen(hub != null ? hub : new net.ofatech.supernaturalbloodlines.parts.supernatural.client.skillmap.SkillMapScreen(mc.screen, null));
    }

    /**
     * The hub on its Skills page, ready to be shown (what {@link #open} does, without showing it), or null when it cannot be: no world or connection, or a player the
     * Skills page is not open to. Used by the redirect of Vampirism's skill screen, which swaps the screen in its own event.
     */
    @org.jetbrains.annotations.Nullable
    public static Screen skillsScreen() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getConnection() == null) {
            return null;
        }
        var ctx = HubView.of(mc.player).context();
        if (!HubPage.visiblePages(ctx).contains(HubPage.SKILLS) || HubPage.SKILLS.locked(ctx)) {
            return null;
        }
        if (mc.getConnection().hasChannel(HubSnapshotRequestPayload.TYPE)) {
            PacketDistributor.sendToServer(HubSnapshotRequestPayload.INSTANCE);
        }
        lastPage = HubPage.SKILLS;
        sendOpen(true);
        return new HubScreen(HubPage.SKILLS);
    }

    /** The hub opened on its Appearance panel, over the viewer's own Profile (what the Mimicry key asks for when it has nothing to toggle). */
    static void openAppearancePanel() {
        open(lastPage);
        if (Minecraft.getInstance().screen instanceof HubScreen screen) {
            screen.openAppearance();
        }
    }

    /** Runs one of our commands by its row id (see {@code AdminCommands}); the server rebuilds the typed command, Brigadier checks it, and the reply comes back. */
    public static void runCommand(String rowId, java.util.List<String> args) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection != null && connection.hasChannel(net.ofatech.supernaturalbloodlines.parts.supernatural.net.HubCommandPayload.TYPE)) {
            PacketDistributor.sendToServer(new net.ofatech.supernaturalbloodlines.parts.supernatural.net.HubCommandPayload(rowId, args));
        }
    }

    /** Asks for a person's profile; the OP view only goes out from Admin and the server answers it only to permission level 2. */
    static void requestProfile(java.util.UUID id, boolean op) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection == null || DevShots.demo() != null) { // the dev screenshots show made-up people: nothing is asked of the server
            return;
        }
        if (op && connection.hasChannel(net.ofatech.supernaturalbloodlines.parts.supernatural.net.AdminProfileRequestPayload.TYPE)) {
            PacketDistributor.sendToServer(new net.ofatech.supernaturalbloodlines.parts.supernatural.net.AdminProfileRequestPayload(id));
        } else if (!op && connection.hasChannel(net.ofatech.supernaturalbloodlines.parts.supernatural.net.ProfileRequestPayload.TYPE)) {
            PacketDistributor.sendToServer(new net.ofatech.supernaturalbloodlines.parts.supernatural.net.ProfileRequestPayload(id));
        }
    }

    /** Tells the server whether the hub is open, so a request made to this player waits longer while they can answer it. */
    static void sendOpen(boolean open) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection != null && connection.hasChannel(HubOpenPayload.TYPE)) {
            PacketDistributor.sendToServer(new HubOpenPayload(open));
        }
    }
}
