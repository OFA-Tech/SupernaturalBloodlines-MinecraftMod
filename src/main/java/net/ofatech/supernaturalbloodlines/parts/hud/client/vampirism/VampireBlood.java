package net.ofatech.supernaturalbloodlines.parts.hud.client.vampirism;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.client.VIngameOverlays;
import de.teamlapen.vampirism.api.entity.factions.IPlayableFaction;
import java.util.Set;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.hud.SunVignetteRule;
import net.ofatech.supernaturalbloodlines.parts.artifacts.SunRing;

/**
 * The one blood value, read from Vampirism, and the hiding of Vampirism's own HUD overlays while they are shown in our Hub.
 * Linked to Vampirism: reached only after {@code ModList.isLoaded("vampirism")}.
 */
public final class VampireBlood {
    private static final ResourceLocation VAMPIRE = ResourceLocation.parse("vampirism:vampire");

    /** All Vampirism HUD overlay IDs to suppress (redirected to our Hub). */
    private static final Set<ResourceLocation> HIDDEN_OVERLAYS = Set.of(
            VIngameOverlays.BLOOD_BAR_ID,
            VIngameOverlays.FACTION_LEVEL_ID,
            VIngameOverlays.ACTION_COOLDOWN_ID,
            VIngameOverlays.ACTION_DURATION_ID,
            VIngameOverlays.RAGE,
            VIngameOverlays.BAT,
            VIngameOverlays.DISGUISE,
            VIngameOverlays.NEARBY_VAMPIRE
    );

    private VampireBlood() {
    }

    public static boolean isVampire(Player p) {
        IPlayableFaction<?> f = VampirismAPI.factionPlayerHandler(p).getCurrentFaction();
        return f != null && VAMPIRE.equals(f.getID());
    }

    /** The player has a Vampirism faction (vampire, werewolf or hunter). */
    public static boolean hasFaction(Player p) {
        return VampirismAPI.factionPlayerHandler(p).getCurrentFaction() != null;
    }

    /** Vampirism's blood level of this player (0 to 20). */
    public static int level(Player p) {
        return VampirismAPI.vampirePlayer(p).getBloodStats().getBloodLevel();
    }

    /**
     * Cancels Vampirism's blood bar layer while {@code hideBar} says so (the layer is a NeoForge GUI layer, so no mixin).
     * It is never removed, only skipped.
     */
    public static void registerBarHiding(BooleanSupplier hideBar) {
        NeoForge.EVENT_BUS.addListener((RenderGuiLayerEvent.Pre e) -> {
            if (VIngameOverlays.BLOOD_BAR_ID.equals(e.getName()) && hideBar.getAsBoolean()) {
                e.setCanceled(true);
            }
        });
    }

    /**
     * Suppresses the Vampirism HUD overlays in {@link #HIDDEN_OVERLAYS} (faction level, rage, nearby vampire,
     * action cooldown/duration, disguise, bat) — these are redirected to our Hub's Other Mods tab.
     */
    public static void registerAllOverlayHiding() {
        NeoForge.EVENT_BUS.addListener((RenderGuiLayerEvent.Pre e) -> {
            if (HIDDEN_OVERLAYS.contains(e.getName())) {
                e.setCanceled(true);
            }
        });
    }

    /**
     * Skips Vampirism's yellow sun vignette (the {@code vampirism:sun} layer, the only thing that draws it) as {@link SunVignetteRule} says:
     * a Sun Ring worn in any slot, a hybrid or a tribrid. Needs only Vampirism (Tensura is not involved).
     */
    public static void registerSunVignetteHiding() {
        NeoForge.EVENT_BUS.addListener((RenderGuiLayerEvent.Pre e) -> {
            if (!VIngameOverlays.SUN.equals(e.getName())) {
                return;
            }
            Player p = Minecraft.getInstance().player;
            // the ring is looked for only when the species alone does not hide it: it scans the worn slots every frame
            if (p != null && (SunVignetteRule.hidden(BloodlineAccess.get(p).species(), false) || SunRing.wornBy(p))) {
                e.setCanceled(true);
            }
        });
    }
}