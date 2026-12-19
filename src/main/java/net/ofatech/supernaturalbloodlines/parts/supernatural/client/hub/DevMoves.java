package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import java.lang.reflect.Field;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * Development only: plays other mods' player moves on the dev player for a shot, by name (neither mod is linked): Better Combat's one-handed slash and Bosses'Rise's
 * ({@code block_factorys_bosses}) forward dodge roll. A mod that is absent or not as expected leaves the shot as it is, with one warning.
 */
final class DevMoves {
    private static boolean warned;

    private DevMoves() {
    }

    static void replay(Player p, boolean swing, boolean roll) {
        try {
            if (swing && ModList.get().isLoaded("bettercombat")) {
                Class<?> hand = Class.forName("net.bettercombat.logic.AnimatedHand");
                Class.forName("net.bettercombat.client.animation.PlayerAttackAnimatable").getMethod("playAttackAnimation", String.class, hand, float.class, float.class)
                        .invoke(p, "bettercombat:one_handed_slash_horizontal_right", hand.getField("MAIN_HAND").get(null), 20f, 0.5f);
            }
            if (roll && ModList.get().isLoaded("block_factorys_bosses")) {
                Class<?> handler = Class.forName("net.unusual.block_factorys_bosses.attachment.entity.PlayerAnimationHandler");
                Class<?> animation = Class.forName("net.unusual.block_factorys_bosses.attachment.entity.PlayerAnimationHandler$PlayerAnimation");
                Field forward = Class.forName("net.unusual.block_factorys_bosses.attachment.entity.RollAttachment").getDeclaredField("FORWARD_ROLL");
                forward.setAccessible(true);
                Object own = handler.getMethod("fromPlayer", Player.class).invoke(null, p);
                handler.getMethod("startAnimation", Player.class, animation, int.class).invoke(own, p, forward.get(null), 12);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            if (!warned) {
                warned = true;
                SupernaturalBloodlines.LOGGER.warn("DEVSCENE moves: could not play a move ({})", e.toString());
            }
        }
    }
}
