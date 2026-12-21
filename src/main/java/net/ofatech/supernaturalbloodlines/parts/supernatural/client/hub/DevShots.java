package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.tutorial.TutorialSteps;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.DevShotsGate;
import net.ofatech.supernaturalbloodlines.shared.hub.HubPage;
import org.lwjgl.glfw.GLFW;

/**
 * A development-only screenshot driver, so the hub can be looked at without anyone clicking. It exists only when the JVM is started with
 * {@code -Dsupernaturalbloodlines.devshots=<theme>:<page>,...} (themes grimoire, blood_moon, tensura; pages by name or all); it is not registered
 * otherwise, the server never touches it, and nothing here is reachable in a normal run.
 * <p>
 * Other properties: {@code .scales=2,4} (GUI scales, default the current one), {@code .size=1920x1080} (the window, default 1920x1080: GUI
 * scale 4 is then the 480 x 270 GUI the design is checked at), {@code .world=New World} (a world to open from the title screen) and
 * {@code .demo=true} (fill the hub with demo data: a pack, a family, learned skills, rite items; see {@link DevDemo}) and
 * {@code .quit=true} (leave the game when done). It sets the tutorial off, opens each hub page, waits some frames and grabs the frame with vanilla's
 * {@code Screenshot.grab} into {@code run/screenshots/devshots/<theme>-<page>-s<scale>.png}.
 */
public final class DevShots {
    public static final String PROPERTY = "supernaturalbloodlines.devshots";
    private static final int SETTLE_TICKS = 12;
    private static final int WORLD_TICKS = 100;

    /** @param hud null for a hub page; otherwise "normal", "alt", "idle", "human" (Tensura mode, with mastery bars) "humanalt", "ready" and "humanready" (a slot that just became ready glows), "toast" and "humantoast" (the request toast): the ability HUD in game with demo slots, in the look of {@code theme} */
    private record Shot(String theme, HubPage page, int scale, boolean menu, String hud, String variant) {
        Shot(String theme, HubPage page, int scale, boolean menu) {
            this(theme, page, scale, menu, null, null);
        }

        Shot(String theme, HubPage page, int scale, boolean menu, String hud) {
            this(theme, page, scale, menu, hud, null);
        }
    }

    private final List<Shot> shots;
    private final boolean quit;
    private final String world;
    private final int width;
    private final int height;
    private int index;
    private int wait;
    private int idleTicks;
    private int worldTicks;
    private boolean sized;
    private boolean lunarSet;
    private boolean opened;
    private boolean done;

    /** The demo mode: "true" (a populated hub), or "ghoul", "two" (two ladders) or "empty"; null when off. */
    static String demo() {
        String v = System.getProperty(PROPERTY + ".demo");
        return v == null || v.equalsIgnoreCase("false") ? null : v.toLowerCase(Locale.ROOT);
    }

    /** Set by a {@code bloodline_<state>} shot, so one run photographs every line state. */
    private static volatile String originOverride;

    static String origin() {
        if (originOverride != null) {
            return originOverride;
        }
        String v = System.getProperty(PROPERTY + ".origin");
        return v == null || v.isBlank() ? null : v.toLowerCase(Locale.ROOT);
    }

    private DevShots(List<Shot> shots, String world, boolean quit, int width, int height) {
        this.shots = shots;
        this.world = world;
        this.quit = quit;
        this.width = width;
        this.height = height;
    }

    /** Registers the driver when the property is set; a no-op otherwise. A bad flag is logged and the driver stays off: it must never stop the game from starting. */
    public static void registerIfRequested() {
        String spec = System.getProperty(PROPERTY);
        if (spec == null || spec.isBlank()) {
            return;
        }
        try {
            register(spec);
        } catch (RuntimeException bad) {
            SupernaturalBloodlines.LOGGER.error("DEVSHOTS: cannot read -D{}={} ({}); the screenshot driver is off", PROPERTY, spec, bad.toString());
        }
    }

    private static void register(String spec) {
        List<Integer> scales = new ArrayList<>();
        for (String s : System.getProperty(PROPERTY + ".scales", "0").split(",")) {
            scales.add(Integer.parseInt(s.trim()));
        }
        List<Shot> shots = new ArrayList<>();
        for (String item : spec.split(",")) {
            boolean menuShots = false;
            String[] parts = item.trim().split(":");
            if (parts[0].equalsIgnoreCase("boss")) {
                // boss:<look>:<bar>, for example boss:grimoire:klaus_shifting or boss:tensura:stack3 (see the bosses part's BossBarDemo)
                DevShotsSpec.Boss boss = DevShotsSpec.boss(parts);
                for (int scale : scales) {
                    shots.add(new Shot(boss.look(), HubPage.PATH, scale, false, null, "boss_" + boss.bar()));
                }
                continue;
            }
            if (parts[0].equalsIgnoreCase("scene")) {
                // scene:<look>:<name>: the dev player in the world from the front, no GUI (see DevScene); parts[0] is "scene" and a look is parts[1]
                for (int scale : scales) {
                    shots.add(new Shot(parts[1].toLowerCase(Locale.ROOT), HubPage.PATH, scale, false, null, "scene_" + parts[2].toLowerCase(Locale.ROOT).replace('+', '-')));
                }
                continue;
            }
            if (parts[0].equalsIgnoreCase("wheel")) {
                // wheel:<look>:<state>, states open, alt, page, picker, aim, closed: the skill wheel with demo powers (the HUD part's DevWheel)
                for (int scale : scales) {
                    shots.add(new Shot(parts[1].toLowerCase(Locale.ROOT), HubPage.PATH, scale, false, null, "wheel_" + (parts.length > 2 ? parts[2].toLowerCase(Locale.ROOT) : "open")));
                }
                continue;
            }
            if (parts[0].equalsIgnoreCase("hud")) {
                // hud:<look>[:alt|idle], for example hud:blood_moon:alt
                for (int scale : scales) {
                    shots.add(new Shot(parts[1].toLowerCase(Locale.ROOT), HubPage.PATH, scale, false, parts.length > 2 ? parts[2].toLowerCase(Locale.ROOT) : "normal"));
                }
                continue;
            }
            if (parts[0].equalsIgnoreCase("relang")) {
                // relang:<look>:<page>:<lang>: the hub page open, then the game language switched under it (a resource reload), then the shot
                for (int scale : scales) {
                    shots.add(new Shot(parts[1].toLowerCase(Locale.ROOT), HubPage.valueOf(parts[2].toUpperCase(Locale.ROOT)), scale, false, null, "relang_" + parts[3]));
                }
                continue;
            }
            if (parts[0].equalsIgnoreCase("book")) {
                // book:<rite path>[:last]: Enchanted's book on that rite's entry (its first spread, or the last one with the circle)
                for (int scale : scales) {
                    shots.add(new Shot("grimoire", HubPage.PATH, scale, false, null, "book_" + parts[1] + (parts.length > 2 ? "_" + parts[2] : "")));
                }
                continue;
            }
            String theme = parts[0].toLowerCase(Locale.ROOT);
            HubClientConfig.ThemeId.valueOf(theme.toUpperCase(Locale.ROOT)); // a look that does not exist is a bad flag now, not a crash in the middle of the run
            List<HubPage> pages = new ArrayList<>();
            String variant = null;
            if (parts.length > 1 && (parts[1].toLowerCase(Locale.ROOT).startsWith("profile") || parts[1].equalsIgnoreCase("true_alpha_dialog") || parts[1].equalsIgnoreCase("trial_warn") || parts[1].equalsIgnoreCase("pack_invite") || parts[1].toLowerCase(Locale.ROOT).startsWith("pack_wolf") || parts[1].equalsIgnoreCase("moon") || parts[1].toLowerCase(Locale.ROOT).startsWith("appearance") || parts[1].toLowerCase(Locale.ROOT).startsWith("admin_") || parts[1].toLowerCase(Locale.ROOT).startsWith("guide_") || parts[1].toLowerCase(Locale.ROOT).startsWith("quests_"))) {
                // a route or a section of a page: profile, profile_beta, profile_stranger, profile_op, admin_debug, admin_speciesTensura, admin_search_max, quests_vmp, quests_ww, quests_ten ...
                variant = parts[1].toLowerCase(Locale.ROOT).equals(parts[1]) ? parts[1] : parts[1];
                pages.add(variant.startsWith("guide_") ? HubPage.GUIDE : variant.startsWith("admin_") ? HubPage.ADMIN : variant.startsWith("quests_") ? HubPage.QUESTS : variant.equals("moon") || variant.startsWith("appearance") ? HubPage.PATH : variant.equals("trial_warn") ? HubPage.HOME : HubPage.PACK);
            } else if (parts.length > 1 && parts[1].toLowerCase(Locale.ROOT).startsWith("line_")) {
                // the Bloodline page in one line state: line_original, line_none, line_unknown, line_inline, line_inline_unknown, line_free, line_free_unknown
                variant = parts[1].toLowerCase(Locale.ROOT);
                pages.add(HubPage.BLOODLINE);
            } else if (parts.length < 2 || parts[1].equalsIgnoreCase("all")) {
                pages.addAll(List.of(HubPage.values()));
            } else if (parts[1].equalsIgnoreCase("menu")) {
                pages.add(HubPage.PATH); // the look menu open over the Path
                menuShots = true;
            } else {
                pages.add(HubPage.valueOf(parts[1].toUpperCase(Locale.ROOT)));
            }
            for (int scale : scales) {
                for (HubPage p : pages) {
                    shots.add(new Shot(theme, p, scale, menuShots, null, variant));
                }
            }
        }
        String[] size = System.getProperty(PROPERTY + ".size", "1920x1080").split("x");
        DevShots d = new DevShots(shots, System.getProperty(PROPERTY + ".world", "New World"), Boolean.getBoolean(PROPERTY + ".quit"),
                Integer.parseInt(size[0].trim()), Integer.parseInt(size[1].trim()));
        if (demo() != null) {
            HubDev.view(DevDemo::apply);
            HubDev.handsFull(true);
        }
        HubDev.noTensura(Boolean.getBoolean(PROPERTY + ".noTensura"));
        String phase = System.getProperty(PROPERTY + ".phase");
        if (phase != null && !phase.isBlank()) {
            HubDev.phase(Math.floorMod(Integer.parseInt(phase.trim()), 8));
        }
        HubDev.quiet(true);
        NeoForge.EVENT_BUS.addListener(d::tick);
        SupernaturalBloodlines.LOGGER.warn("DEVSHOTS on: {} shots queued (development only)", shots.size());
    }

    /** Moves the pointer only in a focused window, and never in hidden mode (the owner's real cursor must not move). */
    private static void parkCursor(Minecraft mc, double x, double y) {
        long window = mc.getWindow().getWindow();
        boolean focused = GLFW.glfwGetWindowAttrib(window, GLFW.GLFW_FOCUSED) == GLFW.GLFW_TRUE;
        if (DevShotsGate.mayMoveCursor(DevShotsGate.hidden(), focused)) {
            GLFW.glfwSetCursorPos(window, x, y);
        }
    }

    /** {@code .species=AUGUSTINE}: the single-player player is made a vampire of that species on the integrated server (the pictures then show the real server state). */
    /** {@code .command=a;b}: server commands run as the player (operator), so a shot shows the state a player would make by typing them. */
    private static void asCommands(Minecraft mc, String commands) {
        var server = mc.getSingleplayerServer();
        if (server == null) {
            return;
        }
        server.execute(() -> {
            var p = server.getPlayerList().getPlayers().get(0);
            for (String c : commands.split(";")) {
                server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4), c.trim());
            }
        });
    }

    /** The kind the server and the client see, side by side in the log (plan 23 Task 4). */
    private static void logKind(Minecraft mc) {
        if (!ModList.get().isLoaded("vampirism")) {
            return;
        }
        var server = mc.getSingleplayerServer();
        var client = mc.player;
        var cf = de.teamlapen.vampirism.api.VampirismAPI.factionPlayerHandler(client);
        SupernaturalBloodlines.LOGGER.info("DEVSHOTS kind client: faction={} level={} bloodline={} races={}", cf.getCurrentFaction() == null ? null : cf.getCurrentFaction().getID(),
                cf.getCurrentLevel(), net.ofatech.supernaturalbloodlines.core.BloodlineAccess.get(client),
                net.ofatech.supernaturalbloodlines.shared.supernatural.PlayerRaces.of(client));
        if (server != null) {
            server.execute(() -> {
                var p = server.getPlayerList().getPlayers().get(0);
                var sf = de.teamlapen.vampirism.api.VampirismAPI.factionPlayerHandler(p);
                SupernaturalBloodlines.LOGGER.info("DEVSHOTS kind server: faction={} level={} bloodline={} races={}", sf.getCurrentFaction() == null ? null : sf.getCurrentFaction().getID(),
                        sf.getCurrentLevel(), net.ofatech.supernaturalbloodlines.core.BloodlineAccess.get(p),
                        net.ofatech.supernaturalbloodlines.shared.supernatural.PlayerRaces.of(p));
            });
        }
    }

    private static void asSpecies(Minecraft mc, String name) {
        var server = mc.getSingleplayerServer();
        if (server == null) {
            return;
        }
        server.execute(() -> {
            var p = server.getPlayerList().getPlayers().get(0);
            if (ModList.get().isLoaded("vampirism")) {
                // Vampirism's names stay inline: an import is a use of the whole file for the gate scan (ModRefsSourceTest), and this file loads without it
                de.teamlapen.vampirism.api.VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(de.teamlapen.vampirism.api.VReference.VAMPIRE_FACTION, 5);
            }
            net.ofatech.supernaturalbloodlines.core.BloodlineAccess.set(p, net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState.NONE.toBuilder()
                    .species(net.ofatech.supernaturalbloodlines.core.bloodline.Species.valueOf(name)).build());
            String skills = System.getProperty(PROPERTY + ".skills");
            if (skills != null && !skills.isBlank()) {
                // {@code .skills=S-VAM-8,S-VAM-9}: bought, so the Loadout tab lists the actions they unlock
                net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalAccess.set(p, net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalAccess.get(p).toBuilder()
                        .skills(java.util.Set.of(skills.split(","))).build());
            }
        });
    }

    private void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (done) {
            return;
        }
        if (!lunarSet && Boolean.getBoolean(PROPERTY + ".lunar")) {
            lunarSet = true;
            DevDemo.lunar(); // not at registration: the celestials part installs its (empty) source after it
        }
        if (!sized && mc.getWindow() != null) {
            if (DevShotsGate.mayResizeWindow(DevShotsGate.hidden())) {
                GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), width, height);
            }
            sized = true;
        }
        if (mc.player == null || mc.level == null) {
            if (++idleTicks % 200 == 0) {
                SupernaturalBloodlines.LOGGER.warn("DEVSHOTS waiting: screen={} sized={} opened={}", mc.screen == null ? "none" : mc.screen.getClass().getName(), sized, opened);
            }
            if (mc.screen instanceof TitleScreen && !opened && sized) {
                opened = true;
                mc.createWorldOpenFlows().openWorld(world, () -> mc.setScreen(new TitleScreen()));
            }
            return;
        }
        mc.options.tutorialStep = TutorialSteps.NONE;
        mc.getTutorial().setStep(TutorialSteps.NONE);
        if (shots.stream().anyMatch(sh -> sh.hud() != null || sh.variant() != null && (sh.variant().startsWith("boss_") || sh.variant().startsWith("wheel_")))) {
            // the HUD shots are of the HUD: the demo player's aura (big yellow squares of particles) would cover it
            mc.options.particles().set(net.minecraft.client.ParticleStatus.MINIMAL);
            mc.particleEngine.setLevel(mc.level); // clears the live particles
        }
        if (worldTicks == 1 && System.getProperty(PROPERTY + ".species") != null) {
            asSpecies(mc, System.getProperty(PROPERTY + ".species"));
        }
        if (worldTicks == 1 && System.getProperty(PROPERTY + ".tensuraRace") != null && ModList.get().isLoaded("tensura") && mc.getSingleplayerServer() != null) {
            // {@code .tensuraRace=tensura:lizardman}: the player's real Tensura race on the integrated server, so the TEN tab shows Tensura's own rows for it
            var server = mc.getSingleplayerServer();
            server.execute(() -> {
                var sp = server.getPlayerList().getPlayers().get(0);
                io.github.manasmods.manascore.race.api.RaceAPI.getRaceFrom(sp).setRace(net.minecraft.resources.ResourceLocation.parse(System.getProperty(PROPERTY + ".tensuraRace")), false);
                // {@code .tensuraEp=300000}: EP paid the way a rung pays it; {@code .itemUsed=tensura:dragon_essence=6}: the "used" count Tensura's consume requirement reads
                long ep = Long.getLong(PROPERTY + ".tensuraEp", 0L);
                if (ep > 0) {
                    net.ofatech.supernaturalbloodlines.shared.supernatural.EpReward.pay(sp, ep);
                }
                String used = System.getProperty(PROPERTY + ".itemUsed");
                if (used != null && used.lastIndexOf('=') > 0) {
                    var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(used.substring(0, used.lastIndexOf('='))));
                    sp.getStats().setValue(sp, net.minecraft.stats.Stats.ITEM_USED.get(item), Integer.parseInt(used.substring(used.lastIndexOf('=') + 1)));
                }
            });
        }
        if (worldTicks == 2 && System.getProperty(PROPERTY + ".command") != null) {
            asCommands(mc, System.getProperty(PROPERTY + ".command"));
        }
        if (worldTicks == WORLD_TICKS - 1) {
            logKind(mc);
        }
        if (worldTicks++ < WORLD_TICKS) {
            return;
        }
        if (index >= shots.size()) {
            done = true;
            net.ofatech.supernaturalbloodlines.shared.hud.DevHud.on = false;
            net.ofatech.supernaturalbloodlines.shared.hud.DevHud.toast = false;
            net.ofatech.supernaturalbloodlines.shared.hud.DevHud.glow = false;
            net.ofatech.supernaturalbloodlines.shared.hud.DevHud.detail = false;
            net.ofatech.supernaturalbloodlines.shared.hud.DevBossBars.demo = null;
            SupernaturalBloodlines.LOGGER.warn("DEVSHOTS done");
            if (quit) {
                mc.stop();
            }
            return;
        }
        Shot s = shots.get(index);
        if (wait == 0) {
            if (s.scale() > 0 && mc.options.guiScale().get() != s.scale()) {
                mc.options.guiScale().set(s.scale());
                mc.resizeDisplay();
            }
            HubClientConfig.ThemeId theme = HubClientConfig.ThemeId.valueOf(s.theme().toUpperCase(Locale.ROOT));
            HubClientConfig.setTheme(theme);
            mc.setScreen(null);
            net.ofatech.supernaturalbloodlines.shared.hud.DevHud.on = s.hud() != null;
            net.ofatech.supernaturalbloodlines.shared.hud.DevHud.alt = "alt".equals(s.hud()) || "humanalt".equals(s.hud()) || "altheld".equals(s.hud()) || "humanaltheld".equals(s.hud());
            net.ofatech.supernaturalbloodlines.shared.hud.DevHud.glow = s.hud() != null && s.hud().endsWith("ready");
            net.ofatech.supernaturalbloodlines.shared.hud.DevHud.detail = s.hud() != null && s.hud().endsWith("held");
            net.ofatech.supernaturalbloodlines.shared.hud.DevHud.toast = s.hud() != null && s.hud().endsWith("toast");
            net.ofatech.supernaturalbloodlines.shared.hud.DevHud.idle = "idle".equals(s.hud());
            net.ofatech.supernaturalbloodlines.shared.hud.DevHud.switched = "switched".equals(s.hud());
            net.ofatech.supernaturalbloodlines.shared.hud.DevHud.human = s.hud() != null && (s.hud().startsWith("human") || "cooldown".equals(s.hud()));
            net.ofatech.supernaturalbloodlines.shared.hud.DevHud.cooldown = "cooldown".equals(s.hud());
            net.ofatech.supernaturalbloodlines.shared.hud.DevHud.output = "humanoutput".equals(s.hud()) ? 1 : "humanoutputscrolled".equals(s.hud()) ? 2 : 0;
            net.ofatech.supernaturalbloodlines.shared.hud.DevHud.moon = s.hud() != null && s.hud().startsWith("moon_") ? s.hud().substring(5) : null;
            boolean bossShot = s.variant() != null && s.variant().startsWith("boss_");
            net.ofatech.supernaturalbloodlines.shared.hud.DevBossBars.demo = bossShot ? s.variant().substring(5) : null;
            if (s.variant() != null && s.variant().startsWith("wheel_") && net.ofatech.supernaturalbloodlines.shared.hud.DevHud.wheelShow != null) {
                mc.gui.getChat().clearMessages(false);
                parkCursor(mc, 1, 1);
                net.ofatech.supernaturalbloodlines.shared.hud.DevHud.wheelShow.accept(s.variant().substring(6));
                wait = 1;
                return;
            }
            if (s.variant() != null && s.variant().startsWith("scene_")) {
                mc.gui.getChat().clearMessages(false);
                DevScene.apply(s.variant().substring(6));
                wait = 1;
                return;
            }
            if (bossShot) {
                mc.gui.getChat().clearMessages(false);
                parkCursor(mc, 1, 1);
                wait = 1;
                return;
            }
            if (s.hud() != null) {
                mc.gui.getChat().clearMessages(false); // the world's welcome messages would sit over the slots
                parkCursor(mc, 1, 1);
                wait = 1;
                return;
            }
            parkCursor(mc, 1, 1); // a hover tooltip would cover the page
            mc.getToasts().clear(); // the advancements a state set at the start earns (EP, a race) would sit over the page
            mc.gui.getChat().clearMessages(false);
            if (s.variant() != null && s.variant().startsWith("book_")) {
                DevBook.open(s.variant().substring(5));
                wait = 1;
                return;
            }
            originOverride = s.variant() != null && s.variant().startsWith("line_") ? s.variant().substring(5) : null;
            DevDemo.second = "profile_leader".equals(s.variant());
            HubClient.remember(s.page());
            HubClient.open(s.page());
            if (s.menu() && mc.screen instanceof HubScreen hs) {
                hs.devOpenMenu();
            }
            if (s.variant() != null && !s.variant().startsWith("relang_") && mc.screen instanceof HubScreen hs) {
                hs.devVariant(s.variant());
            }
            wait = 1;
            return;
        }
        if (wait == SETTLE_TICKS - 8 && "book_modlist".equals(s.variant())) {
            DevModList.select();
        }
        if (wait == SETTLE_TICKS - 6 && s.variant() != null && s.variant().endsWith("_last")) {
            DevBook.turnToTheEnd();
        }
        // the pointer in the screen's corner, so no stray tooltip is in the picture
        parkCursor(mc, 0, 0);
        boolean relang = s.variant() != null && s.variant().startsWith("relang_");
        if (relang && wait == 4) {
            String lang = s.variant().substring(7);
            mc.getLanguageManager().setSelected(lang);
            mc.options.languageCode = lang;
            mc.reloadResourcePacks();
        }
        boolean toggleRankGlow = s.variant() != null && s.variant().startsWith("appearance_real_eyes_") && s.variant().contains("@race_form-toggle");
        if (toggleRankGlow && mc.screen instanceof HubScreen hs) {
            if (wait == 2) {
                hs.focusOn("gallery:glow");
            } else if (wait == 7) {
                hs.keyPressed(GLFW.GLFW_KEY_ENTER, 0, 0);
            }
        }
        // "…~click=fur.swatch.2": the gallery target gallery:fur:swatch:2 clicked at its drawn place (the real click path), then left to settle before the shot
        String click = s.variant() != null && s.variant().contains("~click=") ? "gallery:" + s.variant().substring(s.variant().indexOf("~click=") + 7).replace('.', ':') : null;
        if (click != null && wait == 4 && mc.screen instanceof HubScreen hs && mc.player != null) {
            var p = mc.player;
            SupernaturalBloodlines.LOGGER.warn("DEVSHOTS click {} before: fur={} human={}", click, p.getData(net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved.FUR),
                    net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook.read(p, "HUMAN"));
            SupernaturalBloodlines.LOGGER.warn("DEVSHOTS click {} hit={}", click, hs.devClick(click));
        }
        if (click != null && wait == SETTLE_TICKS + 38 && mc.player != null) {
            var p = mc.player;
            SupernaturalBloodlines.LOGGER.warn("DEVSHOTS click {} after: fur={} human={}", click, p.getData(net.ofatech.supernaturalbloodlines.shared.appearance.AppearanceSaved.FUR),
                    net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook.read(p, "HUMAN"));
        }
        // Dev only: the bottom (.scroll=true), a percent down (.scrollAt=50), or a focused target.
        if (wait == SETTLE_TICKS - 6 && mc.screen instanceof HubScreen hs) {
            int defaultScroll = Boolean.getBoolean(PROPERTY + ".scroll") ? 100 : 0;
            int scrollAt = Integer.getInteger(PROPERTY + ".scrollAt", defaultScroll);
            if (scrollAt > 0) {
                hs.devScroll(Math.min(100, scrollAt));
            }
            String focusId = System.getProperty(PROPERTY + ".focus");
            if (focusId != null && !focusId.isBlank()) {
                hs.focusOn(focusId);
            }
        }
        // guide_<a>~then=<b>: chapter a scrolled to its end, then b opened the way a click does; guide_<a>~list=<percent>: the contents list scrolled that far
        String guide = s.variant() != null && s.variant().startsWith("guide_") ? s.variant() : "";
        if (guide.contains("~then=") && mc.screen instanceof HubScreen hs) {
            if (wait == SETTLE_TICKS - 6) {
                hs.devScrollRegion(net.ofatech.supernaturalbloodlines.shared.hub.HubLayout.SIDE, 100);
            } else if (wait == SETTLE_TICKS - 3) {
                net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GuideLinks.devChapter(guide.substring(guide.indexOf("~then=") + 6), null);
            }
        }
        if (guide.contains("~list=") && wait == SETTLE_TICKS - 6 && mc.screen instanceof HubScreen hs) {
            hs.devScrollRegion(net.ofatech.supernaturalbloodlines.shared.hub.HubLayout.MAIN, Integer.parseInt(guide.substring(guide.indexOf("~list=") + 6)));
        }
        // .open=<section/group>,...: the Guide groups open in the shot (written to the shots' own hub client config); empty closes them all
        String open = System.getProperty(PROPERTY + ".open");
        if (open != null && wait == SETTLE_TICKS - 8) {
            HubClientConfig.setGuideOpenGroups(open.isBlank() ? List.of() : List.of(open.split(",")));
        }
        // guide_<section>~filter=<found>.<kind>.<sort>.<mod or all>[.pick]: that section's filters set (enum names, lower case), with the mod picker open on .pick
        if (guide.contains("~filter=") && wait == SETTLE_TICKS - 8) {
            String spec = guide.substring(guide.indexOf("~filter=") + 8).split("~")[0];
            net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page.GuideLinks.devFilter(guide.substring(6).split("~")[0], spec);
        }
        // guide_<a>~side=<percent>: the side region scrolled that far (the Grimoire's right page, where its Bestiary grid is)
        if (guide.contains("~side=") && wait == SETTLE_TICKS - 6 && mc.screen instanceof HubScreen hs) {
            hs.devScrollRegion(net.ofatech.supernaturalbloodlines.shared.hub.HubLayout.SIDE, Integer.parseInt(guide.substring(guide.indexOf("~side=") + 6)));
        }
        // .key=<GLFW code>: that key pressed and released in the world (no screen), through the real keyboard handler, so other mods' key hooks see it
        Integer key = Integer.getInteger(PROPERTY + ".key");
        if (key != null && mc.screen == null && (wait == SETTLE_TICKS - 6 || wait == SETTLE_TICKS - 5)) {
            mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), key, 0, wait == SETTLE_TICKS - 6 ? GLFW.GLFW_PRESS : GLFW.GLFW_RELEASE, 0);
        }
        if (key != null && wait == SETTLE_TICKS - 1) {
            SupernaturalBloodlines.LOGGER.warn("DEVSHOTS key {} pressed and released; screen now: {}", key, mc.screen == null ? "none" : mc.screen.getClass().getName());
        }
        // .press=true: Enter on the focused target, so the shot is of what it opens (an Other mods badge's screen) through the real path
        if (wait == SETTLE_TICKS - 4 && Boolean.getBoolean(PROPERTY + ".press") && mc.screen instanceof HubScreen hs) {
            hs.keyPressed(GLFW.GLFW_KEY_ENTER, 0, 0);
        }
        // a world scene needs the form to sync (every ten ticks), the copy to be made and the weather to clear
        boolean scene = s.variant() != null && s.variant().startsWith("scene_");
        // an eyes scene waits out its picks (set again up to 120 ticks in) and the 5-second flare the scene's own Werewolves form action lights
        // the burning tree's later shots: about 30 s and 90 s after the fire was put on it
        int settle = scene && s.variant().equals("scene_fire_tree_30") ? 600 : scene && s.variant().equals("scene_fire_tree_90") ? 1200
                : relang ? 400 : scene && s.variant().equals("scene_fire_tree") ? 8 : scene ? (index == 0 ? 400 : s.variant().contains("restart_cmd") ? 500 : s.variant().contains("shiftback") ? 360 : s.variant().startsWith("scene_eyes-") ? 220 : s.variant().matches("scene_(storm|ogre|kijin|wicked|gabiru|souka|daemon|milim|bug_).*") ? 8 : 80) : toggleRankGlow ? 30 : click != null ? 40 : 0;
        if (++wait < SETTLE_TICKS + settle) {
            return;
        }
        File dir = new File(mc.gameDirectory, "screenshots/devshots");
        dir.mkdirs();
        String tag = (demo() == null || demo().equals("true") ? "" : "-" + demo()) + (Boolean.getBoolean(PROPERTY + ".scroll") ? "-scrolled" : "") + (Integer.getInteger(PROPERTY + ".scrollAt", 0) > 0 ? "-at" + Integer.getInteger(PROPERTY + ".scrollAt", 0) : "") + (System.getProperty(PROPERTY + ".focus") != null ? "-focus" : "") + (Boolean.getBoolean(PROPERTY + ".press") ? "-pressed" : "") + (Integer.getInteger(PROPERTY + ".key") != null ? "-key" + Integer.getInteger(PROPERTY + ".key") : "");
        String name = "devshots/" + (s.hud() != null ? "hud-" : "") + s.theme() + "-" + (s.hud() != null ? s.hud() : s.menu() ? "menu" : s.variant() != null ? s.variant() : s.page().name().toLowerCase(Locale.ROOT)) + tag + "-s" + mc.options.guiScale().get() + ".png";
        Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), c -> { });
        if (mc.player != null && s.variant() != null && s.variant().contains("race_form")) {
            var p = mc.player;
            SupernaturalBloodlines.LOGGER.warn("DEVSHOTS race-form eyes: angry={} wolfForm={} flare={} glowBox={}", net.ofatech.supernaturalbloodlines.client.EyeColorClient.angry(p),
                    net.ofatech.supernaturalbloodlines.client.EyeColorClient.inWerewolfForm(p), net.ofatech.supernaturalbloodlines.shared.appearance.FlareState.on(p.getId()),
                    net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.EyeMood.glowBox(p));
            SupernaturalBloodlines.LOGGER.warn("DEVSHOTS race-form eyes: race={} view={} form={} toggle={} picks={} kind={} ranked={}",
                    net.ofatech.supernaturalbloodlines.shared.appearance.StudioHooks.racePieces().raceId(),
                    p.getData(net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved.VIEW),
                    net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook.current(p),
                    net.ofatech.supernaturalbloodlines.shared.appearance.WolfLook.read(p, "HUMAN"),
                    net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.EyeMood.picks(p),
                    net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.EyeMood.kind(p),
                    net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.EyeMood.ranked(p));
        }
        SupernaturalBloodlines.LOGGER.warn("DEVSHOTS {}", name);
        if (mc.player != null && mc.player.isUsingItem()) {
            SupernaturalBloodlines.LOGGER.warn("DEVSHOTS using {} ({}), blocking for the bodies: {}", mc.player.getUseItem().getItem(), mc.player.getUseItem().getUseAnimation(),
                    net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.BlockFollow.blocking(mc.player));
        }
        index++;
        wait = 0;
    }
}
