package net.ofatech.supernaturalbloodlines.shared.appearance;

import java.lang.reflect.Method;
import java.util.Optional;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.appearance.HybridFace;
import net.ofatech.supernaturalbloodlines.core.appearance.LookPreset;

/**
 * A vampire's fangs, eyes and glowing eyes, read and written through Vampirism's own player ({@code VampirePlayer}). Only Vampirism's API jar is on the compile
 * classpath and {@code VampirePlayer} is not in it, so the class is reached by name: any failure ends in one warning and "no vampire look" (the studio has no
 * Vampire tab, a preset skips it). Its setters validate the number and, on the server, sync the player themselves.
 */
public final class VampireLook {
    private static final String CLASS = "de.teamlapen.vampirism.entity.player.vampire.VampirePlayer";

    private record Handles(Method get, Method level, Method fang, Method eye, Method glowing, Method setFang, Method setEye, Method setGlowing) {
    }

    private static Handles handles;
    private static boolean failed;

    private VampireLook() {
    }

    private static synchronized Handles handles() {
        if (handles == null && !failed) {
            try {
                Class<?> c = Class.forName(CLASS);
                handles = new Handles(c.getMethod("get", Player.class), c.getMethod("getLevel"), c.getMethod("getFangType"), c.getMethod("getEyeType"),
                        c.getMethod("getGlowingEyes"), c.getMethod("setFangType", int.class), c.getMethod("setEyeType", int.class), c.getMethod("setGlowingEyes", boolean.class));
            } catch (ReflectiveOperationException | LinkageError e) {
                failed = true;
                SupernaturalBloodlines.LOGGER.warn("Appearance studio: Vampirism's player class is not as expected ({}); no Vampire tab", e.toString());
            }
        }
        return handles;
    }

    private static Optional<Object> player(Player p) {
        if (!ModList.get().isLoaded("vampirism") || handles() == null) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable(handles.get.invoke(null, p));
        } catch (ReflectiveOperationException | RuntimeException e) {
            return Optional.empty();
        }
    }

    /** Vampirism is there and the player is a vampire type (a faction level above zero). */
    public static boolean isVampire(Player p) {
        return player(p).map(vp -> {
            try {
                return (Integer) handles.level.invoke(vp) > 0;
            } catch (ReflectiveOperationException | RuntimeException e) {
                return false;
            }
        }).orElse(false);
    }

    /** Vampirism is there and the player is a hybrid kind: no Vampirism vampire, so the eyes and fangs are kept in {@link AppearanceSaved#HYBRID_FACE}. */
    public static boolean isHybrid(Player p) {
        return ModList.get().isLoaded("vampirism") && HybridFace.wears(BloodlineAccess.get(p).species());
    }

    /** A Vampirism vampire or a hybrid kind: the players with Vampirism eyes and fangs to choose. */
    public static boolean wearsFace(Player p) {
        return isHybrid(p) || isVampire(p);
    }

    public static Optional<LookPreset.Vampire> read(Player p) {
        if (isHybrid(p)) {
            return Optional.of(p.getData(AppearanceSaved.HYBRID_FACE));
        }
        return player(p).flatMap(vp -> {
            try {
                return Optional.of(new LookPreset.Vampire((Integer) handles.fang.invoke(vp), (Integer) handles.eye.invoke(vp), (Boolean) handles.glowing.invoke(vp)));
            } catch (ReflectiveOperationException | RuntimeException e) {
                return Optional.empty();
            }
        });
    }

    /** Sets all three; false when Vampirism is absent, the player is no vampire, or a number is outside what Vampirism has (that one is left as it was). */
    public static boolean write(Player p, LookPreset.Vampire v) {
        if (isHybrid(p)) {
            if (!HybridFace.valid(v)) {
                return false;
            }
            if (!v.equals(p.getData(AppearanceSaved.HYBRID_FACE))) {
                p.setData(AppearanceSaved.HYBRID_FACE, v);
            }
            return true;
        }
        if (!isVampire(p)) {
            return false;
        }
        return player(p).map(vp -> {
            try {
                boolean fang = (Boolean) handles.setFang.invoke(vp, v.fang());
                boolean eye = (Boolean) handles.setEye.invoke(vp, v.eye());
                handles.setGlowing.invoke(vp, v.glowing());
                return fang && eye;
            } catch (ReflectiveOperationException | RuntimeException e) {
                return false;
            }
        }).orElse(false);
    }
}
