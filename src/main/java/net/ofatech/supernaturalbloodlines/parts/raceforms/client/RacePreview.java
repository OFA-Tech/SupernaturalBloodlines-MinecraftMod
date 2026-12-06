package net.ofatech.supernaturalbloodlines.parts.raceforms.client;

import com.mojang.authlib.GameProfile;
import io.github.manasmods.manascore.race.api.ManasRace;
import io.github.manasmods.tensura.client.screen.ReincarnationScreen;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.appearance.PreviewPlacement;
import net.ofatech.supernaturalbloodlines.core.appearance.RacePreviewPlan;
import net.ofatech.supernaturalbloodlines.core.appearance.RacePreviewPlan.Shot;
import net.ofatech.supernaturalbloodlines.core.raceform.FamilyTable;
import net.ofatech.supernaturalbloodlines.core.raceform.Form;
import net.ofatech.supernaturalbloodlines.parts.raceforms.FamilyTables;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.BodyRender;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.look.LookAssets;
import net.ofatech.supernaturalbloodlines.shared.appearance.PreviewOverride;

/**
 * Beside Tensura's race picker ({@code ReincarnationScreen}, no mixin): a live model of the race on the page as this mod will draw it, the true form and the
 * human form when the race has one, each labelled. The model is a client-only dummy player standing for the race through {@link PreviewOverride}, so it goes
 * through exactly the draw a real player of that race goes through (a creature copy, a body of ours, or the pieces). Placed by {@link PreviewPlacement} in the
 * free strip around the screen, so it never covers Tensura's own picture. Kumodesu's accessor mixin on the same screen is not touched. Never seen in a client.
 */
public final class RacePreview {
    private static final int BOX_W = 66;
    private static final int BOX_H = 112;

    private record Dummy(RemotePlayer player, Shot shot) {
    }

    private static boolean broken;
    private static String shownRace = "";
    private static final List<Dummy> DUMMIES = new ArrayList<>();

    private RacePreview() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(RacePreview::onRender);
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Closing e) -> {
            if (e.getScreen() instanceof ReincarnationScreen) {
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
        if (broken || !(e.getScreen() instanceof ReincarnationScreen screen)) {
            return;
        }
        try {
            draw(e.getGuiGraphics(), screen, e.getMouseX(), e.getMouseY());
        } catch (RuntimeException | LinkageError ex) {
            release();
            SupernaturalBloodlines.LOGGER.warn("Race forms: the race preview failed ({}); it is not drawn", ex.toString());
            broken = true;
        }
    }

    private static void draw(GuiGraphics g, ReincarnationScreen screen, int mouseX, int mouseY) {
        ClientLevel level = Minecraft.getInstance().level;
        List<ManasRace> pool = screen.getMenu().getRacePool();
        int index = screen.getMenu().selectedManasRaceIndex.get();
        if (level == null || index < 0 || index >= pool.size()) {
            return;
        }
        String raceId = String.valueOf(pool.get(index).getRegistryName());
        if (!raceId.equals(shownRace)) {
            rebuild(level, raceId);
        }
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
            Dummy d = DUMMIES.get(i);
            g.drawCenteredString(Minecraft.getInstance().font, Component.translatable("supernaturalbloodlines.race_preview." + d.shot().name().toLowerCase(java.util.Locale.ROOT)), x + (BOX_W - 2) / 2, b.y() + 3, 0xFFFFFF);
            LivingEntity shown = BodyRender.copyOf(d.player().getUUID()).orElse(d.player());
            float size = Math.max(shown.getBbHeight(), shown.getBbWidth());
            int scale = Math.max(6, Math.min(60, (int) ((b.h() - 26) / Math.max(0.3f, size))));
            g.enableScissor(x, b.y(), x + BOX_W - 2, b.y() + b.h());
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, x, b.y() + 12, x + BOX_W - 2, b.y() + b.h(), scale, 0.0625F, mouseX, mouseY, d.player());
            g.disableScissor();
        }
    }

    private static void rebuild(ClientLevel level, String raceId) {
        release();
        shownRace = raceId;
        FamilyTable.Resolved resolved = FamilyTables.current().resolve(raceId).orElse(null);
        boolean marks = !LookAssets.worn(raceId).isEmpty();
        List<Shot> shots = RacePreviewPlan.of(resolved != null, resolved != null && resolved.family().unchanged(), resolved != null && resolved.family().rendersItself(), marks);
        for (Shot shot : shots) {
            RemotePlayer dummy = new RemotePlayer(level, new GameProfile(UUID.randomUUID(), "preview"));
            String family = resolved == null || shot == Shot.MARKS ? "" : resolved.family().id();
            PreviewOverride.track(dummy, new PreviewOverride.Spec(Optional.of(family), Optional.of(raceId), Optional.of(shot == Shot.HUMAN ? Form.HUMAN : Form.TRUE)));
            DUMMIES.add(new Dummy(dummy, shot));
        }
    }
}
