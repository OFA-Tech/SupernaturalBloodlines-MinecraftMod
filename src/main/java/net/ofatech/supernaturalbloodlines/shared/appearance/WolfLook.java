package net.ofatech.supernaturalbloodlines.shared.appearance;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.player.skills.ISkill;
import de.teamlapen.werewolves.api.entities.player.IWerewolfPlayer;
import de.teamlapen.werewolves.api.entities.werewolf.WerewolfForm;
import java.lang.reflect.Method;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.appearance.LookPreset;
import net.ofatech.supernaturalbloodlines.core.appearance.StudioTabs;

/**
 * A werewolf's skin, eyes and glowing eyes per form, through Werewolves' own player (its setters sync on the server). Only Werewolves' API is on the compile
 * classpath ({@code WerewolfPlayer} extends a Vampirism class that is not), so the customisation calls are made by name; a failure ends in one warning and "no
 * Werewolves look". The forms are the ones Werewolves' own screen offers: human, beast (the four-legged beast uses it) and survivalist. Every use sits behind
 * {@link #loaded()}.
 */
public final class WolfLook {
    private WolfLook() {
    }

    public static boolean loaded() {
        return ModList.get().isLoaded("werewolves");
    }

    /** Faction membership includes Werewolves' untransformed NONE form. */
    public static boolean isWerewolf(Player p) {
        return loaded() && Impl.wolf(p).isPresent();
    }

    /** The form names (of {@link StudioTabs#WOLF_FORMS}) this player has a tab for; empty when Werewolves is absent or they are no werewolf. */
    public static Set<String> owned(Player p) {
        return loaded() ? Impl.owned(p) : Set.of();
    }

    /** The name of the form the player is in now ({@code BEAST4L} reads as {@code BEAST}); empty when absent or not in a known one. */
    public static Optional<String> current(Player p) {
        return loaded() ? Impl.current(p) : Optional.empty();
    }

    public static Optional<LookPreset.Wolf> read(Player p, String form) {
        return loaded() ? Impl.read(p, form) : Optional.empty();
    }

    /** False when absent, not a werewolf, the form is not owned, or a number is outside what Werewolves has. */
    public static boolean write(Player p, String form, LookPreset.Wolf w) {
        return loaded() && Impl.write(p, form, w);
    }

    /** How many skins Werewolves has for this form (3 ears-and-claws for the human form, 11 for a wolf); 0 when absent or not a form it has. */
    public static int skinTypes(String form) {
        return loaded() ? Impl.skinTypes(form) : 0;
    }

    /** Own class so Werewolves is only linked when it is installed. */
    private static final class Impl {
        static int skinTypes(String name) {
            WerewolfForm f = form(name);
            return f == null ? 0 : f.getSkinTypes();
        }

        private static Class<?> impl;
        private static Method get;
        private static Method getSkin;
        private static Method getEye;
        private static Method hasGlow;
        private static Method setSkin;
        private static Method setEye;
        private static Method setGlow;
        private static ISkill<?> beast;
        private static ISkill<?> survival;
        private static boolean failed;

        private static synchronized boolean ready() {
            if (impl == null && !failed) {
                try {
                    impl = Class.forName("de.teamlapen.werewolves.entities.player.werewolf.WerewolfPlayer");
                    get = impl.getMethod("get", Player.class);
                    getSkin = impl.getMethod("getSkinType", WerewolfForm.class);
                    getEye = impl.getMethod("getEyeType", WerewolfForm.class);
                    hasGlow = impl.getMethod("hasGlowingEyes", WerewolfForm.class);
                    setSkin = impl.getMethod("setSkinType", WerewolfForm.class, int.class);
                    setEye = impl.getMethod("setEyeType", WerewolfForm.class, int.class);
                    setGlow = impl.getMethod("setGlowingEyes", WerewolfForm.class, boolean.class);
                    Class<?> skins = Class.forName("de.teamlapen.werewolves.core.ModSkills");
                    beast = (ISkill<?>) ((java.util.function.Supplier<?>) skins.getField("BEAST_FORM").get(null)).get();
                    survival = (ISkill<?>) ((java.util.function.Supplier<?>) skins.getField("SURVIVAL_FORM").get(null)).get();
                } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                    failed = true;
                    impl = null;
                    SupernaturalBloodlines.LOGGER.warn("Appearance studio: Werewolves' player class is not as expected ({}); no Werewolf tabs", e.toString());
                }
            }
            return impl != null;
        }

        private static Optional<IWerewolfPlayer> wolf(Player p) {
            return VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().filter(f -> f instanceof IWerewolfPlayer).map(f -> (IWerewolfPlayer) f);
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private static boolean skill(IWerewolfPlayer w, ISkill<?> s) {
            return w.getSkillHandler().isSkillEnabled((ISkill) s);
        }

        static Set<String> owned(Player p) {
            Set<String> out = new LinkedHashSet<>();
            Optional<IWerewolfPlayer> w = wolf(p);
            if (w.isEmpty() || !ready()) {
                return out;
            }
            out.add("HUMAN");
            if (skill(w.get(), beast)) {
                out.add("BEAST");
            }
            if (skill(w.get(), survival)) {
                out.add("SURVIVALIST");
            }
            return out;
        }

        static Optional<String> current(Player p) {
            return wolf(p).map(IWerewolfPlayer::getForm).flatMap(f -> {
                if (f == WerewolfForm.BEAST4L || f == WerewolfForm.BEAST) {
                    return Optional.of("BEAST");
                }
                return f == WerewolfForm.HUMAN ? Optional.of("HUMAN") : f == WerewolfForm.SURVIVALIST ? Optional.of("SURVIVALIST") : Optional.<String>empty();
            });
        }

        private static WerewolfForm form(String name) {
            return switch (name) {
                case "HUMAN" -> WerewolfForm.HUMAN;
                case "BEAST" -> WerewolfForm.BEAST;
                case "SURVIVALIST" -> WerewolfForm.SURVIVALIST;
                default -> null;
            };
        }

        static Optional<LookPreset.Wolf> read(Player p, String name) {
            WerewolfForm f = form(name);
            if (f == null || !owned(p).contains(name)) {
                return Optional.empty();
            }
            try {
                Object w = get.invoke(null, p);
                return Optional.of(new LookPreset.Wolf((Integer) getSkin.invoke(w, f), (Integer) getEye.invoke(w, f), (Boolean) hasGlow.invoke(w, f)));
            } catch (ReflectiveOperationException | RuntimeException e) {
                return Optional.empty();
            }
        }

        static boolean write(Player p, String name, LookPreset.Wolf v) {
            WerewolfForm f = form(name);
            if (f == null || !owned(p).contains(name)) {
                return false;
            }
            try {
                Object w = get.invoke(null, p);
                boolean skin = (Boolean) setSkin.invoke(w, f, v.skin());
                boolean eye = (Boolean) setEye.invoke(w, f, v.eye());
                setGlow.invoke(w, f, v.glowing());
                return skin && eye;
            } catch (ReflectiveOperationException | RuntimeException e) {
                return false;
            }
        }
    }
}
