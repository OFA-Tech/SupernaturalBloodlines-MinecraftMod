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
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;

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
            VIngameOverlays.NEARBY_VAMPIRE,
            VIngameOverlays.SUN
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
     * Suppresses all Vampirism HUD overlays (sun vignette, faction level, rage, nearby vampire,
     * action cooldown/duration, disguise, bat) — these are redirected to our Hub's Other Mods tab.
     * The sun overlay is additionally suppressed when the player has the Sun Ring equipped or is Hybrid/Tribrid.
     */
    public static void registerAllOverlayHiding() {
        NeoForge.EVENT_BUS.addListener((RenderGuiLayerEvent.Pre e) -> {
            ResourceLocation name = e.getName();
            if (!HIDDEN_OVERLAYS.contains(name)) return;

            // Sun overlay: only suppress when Sun Ring is equipped or player is Hybrid/Tribrid;
            // otherwise let Vampirism render it normally (vampire without protection sees the vignette)
            if (VIngameOverlays.SUN.equals(name)) {
                Player p = Minecraft.getInstance().player;
                if (p != null) {
                    Species species = BloodlineAccess.get(p).species();
                    boolean isHybridOrTribrid = species == Species.HYBRID || species == Species.TRIBRID
                            || species == Species.ORIGINAL_HYBRID;
                    // the species first: the ring check scans the worn slots every frame (unbound when the artifacts part is off or failed to start)
                    if (isHybridOrTribrid || ArtifactItems.SUN_RING.isBound() && ArtifactItems.isBoundWorn(p, ArtifactItems.SUN_RING.get())) {
                        e.setCanceled(true);
                    }
                }
                return; // never unconditionally cancel the sun overlay
            }

            // All other Vampirism overlays: always suppress (redirected to Hub)
            e.setCanceled(true);
        });
    }
}