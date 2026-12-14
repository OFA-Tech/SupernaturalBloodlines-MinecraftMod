package net.ofatech.supernaturalbloodlines.parts.raceforms.client;

import com.mojang.authlib.GameProfile;
import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.tensura.client.screen.ReincarnationScreen;
import io.github.manasmods.tensura.menu.ReincarnationMenu;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.appearance.PreviewPlacement;
import net.ofatech.supernaturalbloodlines.core.appearance.RacePreviewPlan;
import net.ofatech.supernaturalbloodlines.core.appearance.SceneCardLayout;
import net.ofatech.supernaturalbloodlines.core.appearance.RacePreviewPlan.Shot;
import net.ofatech.supernaturalbloodlines.core.raceform.FamilyTable;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FamilyTables;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.BodyRender;
import net.ofatech.supernaturalbloodlines.shared.appearance.PreviewOverride;

/**
 * Beside Tensura's race picker ({@code ReincarnationScreen}, no mixin): a live model of the race on the page as this mod will draw it, the true form and the
 * human form when the race has one, each labelled. The model is a client-only dummy player standing for the race through {@link PreviewOverride}, so it goes
 * through exactly the draw a real player of that race goes through (a creature copy, a body of ours, or the pieces). Placed by {@link PreviewPlacement} in the
 * free strip around the screen, so it never covers Tensura's own picture. Kumodesu's accessor mixin on the same screen is not touched. When the Great Sage mod
 * replaces Tensura's screen with its race carousel (the owner's pack does), the look is drawn over the open card's model panel instead, which that mod fills
 * with the player's own skin ({@link GreatSageScene}, {@link SceneCardLayout}); an opaque panel colour is laid over it first. Never seen in a client.
 */
public final class RacePreview {
    private static final int BOX_W = 66;
    private static final int BOX_H = 112;
    private static final int PANEL = 0xFF04060A;
    private static final int LABEL_H = 12;

    private record Dummy(RemotePlayer player, Shot shot) {
    }

    /** The preview model: wears the local player's own skin and skin options, and shows no name tag (it would draw as a faint "preview" box over the panel). */
    private static final class Standin extends RemotePlayer {
        Standin(ClientLevel level) {
            super(level, new GameProfile(UUID.randomUUID(), ""));
            Options options = Minecraft.getInstance().options;
            int mask = 0;
            for (PlayerModelPart part : PlayerModelPart.values()) {
                if (options.isModelPartEnabled(part)) {
                    mask |= part.getMask();
                }
            }
            getEntityData().set(DATA_PLAYER_MODE_CUSTOMISATION, (byte) mask);
        }

        @Override
        public PlayerSkin getSkin() {
            Minecraft mc = Minecraft.getInstance();
            return mc.player != null ? mc.player.getSkin() : mc.getSkinManager().getInsecureSkin(mc.getGameProfile());
        }

        @Override
        public boolean isVehicle() {
            return true;
        }
    }

    private static boolean broken;
    private static String shownRace = "";
    private static final List<Dummy> DUMMIES = new ArrayList<>();

    private RacePreview() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(RacePreview::onRender);
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Closing e) -> {
            if (e.getScreen() instanceof ReincarnationScreen || GreatSageScene.is(e.getScreen())) {
                release();
            }
        });
    }

    private static void release() {
        DUMMIES.forEach(d -> PreviewOverride.clear(d.player().getUUID()));
        DUMMIES.clear();
        shownRace = "";
    }

    private static void onRender(ScreenEvent.Render.Post e) {
        Screen shown = e.getScreen();
        boolean tensura = shown instanceof ReincarnationScreen;
        if (broken || !(tensura || GreatSageScene.is(shown))) {
            return;
        }
        try {
            if (tensura) {
                draw(e.getGuiGraphics(), (ReincarnationScreen) shown, e.getMouseX(), e.getMouseY());
            } else {
                drawOnCard(e.getGuiGraphics(), shown, e.getMouseX(), e.getMouseY());
            }
        } catch (RuntimeException | LinkageError | ReflectiveOperationException ex) {
            release();
            SupernaturalBloodlines.LOGGER.warn("Race forms: the race preview failed ({}); it is not drawn", ex.toString());
            broken = true;
        }
    }

    /**
     * The Great Sage carousel's open card draws the player's own skin in its tall left panel for every race. Draw the race's look over that panel instead (the
     * true form, with the human form small under it when the race has one). It is drawn above the panel's own model, which sits above the screen's plane.
     */
    private static void drawOnCard(GuiGraphics g, Screen scene, int mouseX, int mouseY) throws ReflectiveOperationException {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || Minecraft.getInstance().player == null || !(Minecraft.getInstance().player.containerMenu instanceof ReincarnationMenu menu)) {
            return;
        }
        Optional<GreatSageScene.Carousel> carousel = GreatSageScene.read(scene);
        List<ManasRace> pool = menu.getRacePool();
        if (carousel.isEmpty() || carousel.get().selected() < 0 || carousel.get().selected() >= pool.size()) {
            return;
        }
        Optional<PreviewPlacement.Box> panel = SceneCardLayout.modelPanel(scene.width, scene.height, carousel.get().position(), pool.size());
        if (panel.isEmpty()) {
            return;
        }
        sync(level, pool.get(carousel.get().selected()));
        if (DUMMIES.isEmpty()) {
            return;
        }
        PreviewPlacement.Box p = panel.get();
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        g.fill(p.x() + 1, p.y() + 1, p.x() + p.w() - 1, p.y() + p.h() - 1, PANEL);
        List<PreviewPlacement.Box> boxes = SceneCardLayout.split(p, DUMMIES.size());
        for (int i = 0; i < boxes.size(); i++) {
            PreviewPlacement.Box b = boxes.get(i);
            drawShot(g, DUMMIES.get(i), b.x() + 3, b.y() + 3, b.w() - 6, b.h() - 6, mouseX, mouseY);
        }
        g.pose().popPose();
    }

    private static void sync(ClientLevel level, ManasRace race) {
        String raceId = String.valueOf(race.getRegistryName());
        if (!raceId.equals(shownRace)) {
            rebuild(level, raceId);
        }
    }

    private static void drawShot(GuiGraphics g, Dummy d, int x, int y, int w, int h, int mouseX, int mouseY) {
        g.drawCenteredString(Minecraft.getInstance().font, Component.translatable(RacePreviewPlan.labelKey(d.shot())), x + w / 2, y, 0xFFFFFF);
        LivingEntity shown = BodyRender.copyOf(d.player().getUUID()).orElse(d.player());
        SceneCardLayout.Fit fit = SceneCardLayout.fit(w, h - LABEL_H, shown.getBbWidth(), shown.getBbHeight(), d.player().getBbHeight());
        // past a pack's entity culling, which hid a model left at 0,0,0 (GuiEntities); its creature copy follows it when drawn
        g.enableScissor(x, y, x + w, y + h);
        net.ofatech.supernaturalbloodlines.shared.hub.kit.client.GuiEntities.drawFollowingMouse(g, x, y + LABEL_H, x + w, y + h, fit.scale(), fit.yOffset(), mouseX, mouseY, d.player());
        g.disableScissor();
    }

    private static void draw(GuiGraphics g, ReincarnationScreen screen, int mouseX, int mouseY) {
        ClientLevel level = Minecraft.getInstance().level;
        List<ManasRace> pool = screen.getMenu().getRacePool();
        int index = screen.getMenu().selectedManasRaceIndex.get();
        if (level == null || index < 0 || index >= pool.size()) {
            return;
        }
        sync(level, pool.get(index));
        if (DUMMIES.isEmpty()) {
            return;
        }
        int shots = DUMMIES.size();
        Optional<PreviewPlacement.Box> box = PreviewPlacement.place(screen.width, screen.height, screen.getGuiLeft(), screen.getGuiTop(), screen.getXSize(), screen.getYSize(), BOX_W * shots, BOX_H);
        if (box.isEmpty() && shots > 1) {
            shots = 1;
            box = PreviewPlacement.place(screen.width, screen.height, screen.getGuiLeft(), screen.getGuiTop(), screen.getXSize(), screen.getYSize(), BOX_W, BOX_H);
        }
        if (box.isEmpty()) {
            return;
        }
        PreviewPlacement.Box b = box.get();
        for (int i = 0; i < shots; i++) {
            int x = b.x() + i * BOX_W;
            g.fill(x, b.y(), x + BOX_W - 2, b.y() + b.h(), 0x90000000);
            drawShot(g, DUMMIES.get(i), x, b.y() + 3, BOX_W - 2, b.h() - 3, mouseX, mouseY);
        }
    }

    private static void rebuild(ClientLevel level, String raceId) {
        release();
        shownRace = raceId;
        FamilyTable.Resolved resolved = FamilyTables.current().resolve(raceId).orElse(null);
        List<Shot> shots = RacePreviewPlan.of(resolved != null, resolved != null && resolved.family().unchanged(), resolved != null && resolved.family().rendersItself());
        for (Shot shot : shots) {
            RemotePlayer dummy = new Standin(level);
            String family = resolved == null || shot == Shot.MARKS ? "" : resolved.family().id();
            PreviewOverride.track(dummy, new PreviewOverride.Spec(Optional.of(family), Optional.of(raceId), Optional.of(shot == Shot.HUMAN ? Form.HUMAN : Form.TRUE)));
            DUMMIES.add(new Dummy(dummy, shot));
        }
    }
}
