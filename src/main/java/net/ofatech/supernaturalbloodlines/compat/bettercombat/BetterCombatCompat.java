package net.ofatech.supernaturalbloodlines.compat.bettercombat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.raceform.FirstPass;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.BodyRender;
import net.ofatech.supernaturalbloodlines.parts.raceforms.client.body.PoseMirror;

/**
 * Better Combat (optional, never required; its licence forbids linking, so it is reached by name through reflection and only behind
 * {@code isLoaded("bettercombat")}). It plays its swings as PlayerAnimator animations on the player model, which a creature form hides:
 * <ul>
 * <li>its "first person animations" setting (auto: on) makes PlayerAnimator draw the whole player model in the first-person view during a swing; while the
 * player is a creature copy that setting is turned off in memory (the arm is then the creature's, moved by the vanilla swing) and put back after;</li>
 * <li>its attack-start event starts the creature copy's own attack clip (the vanilla swing fields do not show Better Combat's swings). Local player only.</li>
 * </ul>
 * Client only, render thread and client tick. Any failure ends in one warning and the compat is off.
 */
public final class BetterCombatCompat {
    private static Field config;
    private static Field setting;
    private static Object original;
    private static Object off;
    private static boolean turnedOffByUs;
    private static boolean failed;

    private BetterCombatCompat() {
    }

    public static void register() {
        if (!ModList.get().isLoaded("bettercombat")) {
            return;
        }
        try {
            Class<?> mod = Class.forName("net.bettercombat.client.BetterCombatClientMod");
            config = mod.getField("config");
            setting = Class.forName("net.bettercombat.config.ClientConfig").getField("firstPersonAnimations");
            off = Enum.valueOf(Class.forName("net.bettercombat.config.TriStateAuto").asSubclass(Enum.class), "NO");
            Class<?> start = Class.forName("net.bettercombat.api.client.BetterCombatClientEvents$PlayerAttackStart");
            Object publisher = Class.forName("net.bettercombat.api.client.BetterCombatClientEvents").getField("ATTACK_START").get(null);
            Method register = publisher.getClass().getMethod("register", Object.class);
            register.invoke(publisher, Proxy.newProxyInstance(start.getClassLoader(), new Class<?>[] {start}, (proxy, method, args) -> {
                if (method.getName().equals("onPlayerAttackStart")) {
                    PoseMirror.requestSwing();
                }
                return null;
            }));
            NeoForge.EVENT_BUS.addListener(BetterCombatCompat::onTick);
            NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> put(true));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            failed = true;
            SupernaturalBloodlines.LOGGER.warn("Better Combat compat: not available ({}); its first-person swing may draw over a creature form", e.toString());
        }
    }

    private static void onTick(ClientTickEvent.Post e) {
        if (failed) {
            return;
        }
        var player = Minecraft.getInstance().player;
        boolean creature = player != null && BodyRender.copyOf(player.getUUID()).isPresent();
        switch (FirstPass.betterCombatStep(creature, turnedOffByUs)) {
            case DISABLE -> put(false);
            case RESTORE -> put(true);
            case NONE -> {
            }
        }
    }

    /** @param restore true to give Better Combat's own setting back, false to turn its first-person model off (keeping the value to give back) */
    private static void put(boolean restore) {
        if (failed || restore && !turnedOffByUs) {
            return;
        }
        try {
            Object cfg = config.get(null);
            if (cfg == null) {
                return;
            }
            if (restore) {
                setting.set(cfg, original);
                turnedOffByUs = false;
            } else {
                original = setting.get(cfg);
                setting.set(cfg, off);
                turnedOffByUs = true;
            }
        } catch (ReflectiveOperationException | RuntimeException ex) {
            failed = true;
            SupernaturalBloodlines.LOGGER.warn("Better Combat compat: changing its first-person setting failed ({})", ex.toString());
        }
    }
}
