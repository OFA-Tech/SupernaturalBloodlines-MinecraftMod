package net.ofatech.supernaturalbloodlines.compat.smouldered;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.BodyRender;

/**
 * Smouldered (client side only) with our two client sights: the sun char of a vampire, and the char on the hidden body copy. Everything is behind
 * {@code isLoaded("smouldered")}; without it these handlers return at once and no Smouldered class is loaded.
 */
@EventBusSubscriber(modid = SupernaturalBloodlines.MODID, value = Dist.CLIENT)
public final class SmoulderedClient {
    private static final SunHits SEEN = new SunHits();
    private static Burns burns;

    private SmoulderedClient() {
    }

    private static boolean loaded() {
        return ModList.get().isLoaded("smouldered");
    }

    /** Smouldered's own state, made on first use; null while Smouldered is not loaded. */
    private static Burns burns() {
        if (!loaded()) {
            return null;
        }
        Burns made = burns;
        if (made == null) {
            made = new TrackerBurns();
            burns = made;
        }
        return made;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post e) {
        if (!loaded()) {
            return;
        }
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            SEEN.clear();
            return;
        }
        Burns smouldered = burns();
        Set<Integer> present = new HashSet<>();
        for (AbstractClientPlayer player : level.players()) {
            present.add(player.getId());
            SunChar.apply(player, SEEN, smouldered);
        }
        SEEN.retainOnly(present);
    }

    /** Before {@code BodyRenderEvents} draws the copy at normal priority. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderPlayer(RenderPlayerEvent.Pre e) {
        if (!loaded()) {
            return;
        }
        Burns smouldered = burns();
        BodyRender.copyOf(e.getEntity().getUUID()).ifPresent(copy -> BodyChar.mirror(e.getEntity(), copy, smouldered));
    }
}
