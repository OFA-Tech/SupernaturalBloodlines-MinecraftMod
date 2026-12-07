package net.ofatech.supernaturalbloodlines.compat.entityculling;

import java.lang.reflect.Method;
import java.util.function.Function;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.client.HunterSenseClient;

/**
 * Entity Culling (tr7zw, Protective licence: reached by name through reflection, behind {@code isLoaded("entityculling")}). It hides entities behind blocks and asks
 * {@code Minecraft.shouldEntityAppearGlowing} once per tick; the Hunter's sense writes the glow flag every frame (R683), so a server flag update between two frames
 * could read as "not glowing" and a culled outline would blink. Its public {@code EntityCullingModBase.addDynamicEntityWhitelist(Function)} is given the sense's own list,
 * so an outlined entity is never culled. A real glowing effect (the Night Watch rite, a spectral arrow) is already kept by the mod itself. More Culling culls block faces
 * only; Astran Optimisation culls by distance and view angle with no hook (documented). Client only.
 */
@EventBusSubscriber(modid = SupernaturalBloodlines.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EntityCullingCompat {
    private static boolean done;

    private EntityCullingCompat() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent e) {
        if (!ModList.get().isLoaded("entityculling")) {
            return;
        }
        e.enqueueWork(EntityCullingCompat::tryRegister);
        // if the mod's instance is not there yet at setup, the first client ticks ask again
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post t) -> tryRegister());
    }

    private static void tryRegister() {
        if (done) {
            return;
        }
        try {
            Object base = Class.forName("dev.tr7zw.entityculling.EntityCullingModBase").getField("instance").get(null);
            if (base != null) {
                done = true;
                if (!whitelist(base, EntityCullingCompat::outlined)) {
                    SupernaturalBloodlines.LOGGER.warn("Entity Culling compat: its whitelist method is missing; a culled entity may lose the Hunter's sense outline");
                }
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            done = true;
            SupernaturalBloodlines.LOGGER.warn("Entity Culling compat: not available ({}); a culled entity may lose the Hunter's sense outline", ex.toString());
        }
    }

    private static Boolean outlined(Object entity) {
        return entity instanceof Entity e && HunterSenseClient.outlines(e);
    }

    /** Hands {@code test} to {@code base.addDynamicEntityWhitelist(Function)}; false when there is no such method. */
    static boolean whitelist(Object base, Function<Object, Boolean> test) {
        if (base == null) {
            return false;
        }
        for (Method m : base.getClass().getMethods()) {
            if (m.getName().equals("addDynamicEntityWhitelist") && m.getParameterCount() == 1) {
                try {
                    m.invoke(base, test);
                    return true;
                } catch (ReflectiveOperationException | RuntimeException ex) {
                    return false;
                }
            }
        }
        return false;
    }
}
