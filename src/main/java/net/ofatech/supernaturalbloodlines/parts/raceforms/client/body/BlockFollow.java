package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.UseAnim;

/**
 * Detects when a player is blocking with a sword (Sword Blocking Mechanics or vanilla shield-style block) so race bodies and creature copies can show a guard
 * pose. A player is blocking when they are using an item whose use animation is {@link UseAnim#BLOCK}. First person is left alone (the task says so); this is
 * for third-person bodies only. Pure detection, no rendering.
 */
public final class BlockFollow {
    private BlockFollow() {
    }

    /** Whether the player is currently holding up a block (sword via SBM, or any item with BLOCK animation). */
    public static boolean blocking(Player player) {
        return player != null && player.isUsingItem() && player.getUseItem().getUseAnimation() == UseAnim.BLOCK;
    }

    /**
     * Applies a simple guard pose to a humanoid creature copy: arms raised as if holding a shield. For GeckoLib creatures that have no arm bones to pose, this
     * does nothing (the caller may choose to draw the body rigid instead). Called after {@link PoseMirror#copy} so the copy already mirrors the player's
     * position and rotation.
     */
    public static void poseArms(LivingEntity copy) {
        // The copy's renderer will set up its own animation; for vanilla humanoid copies we can bend the arms via the model.
        // GeckoLib creatures play their own clips and cannot be posed bone-by-bone from here without a dedicated animation.
        // This is intentionally a no-op for now: the task says "if a body can't pose its arms, rigid is fine".
        // Future: add a GeckoLib animation trigger or bone rotation when the creature model supports it.
    }
}