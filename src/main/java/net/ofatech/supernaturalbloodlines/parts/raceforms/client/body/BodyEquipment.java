package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * What a copy wears. A copy drawn by a humanoid renderer (a zombie, a skeleton, a piglin) is given the player's armor every frame, so its own layers draw
 * it; any other copy has none. Its hand items are {@link CopyHands}'. The player's armor protects either way: nothing here is the player's real equipment.
 */
public final class BodyEquipment {
    private BodyEquipment() {
    }

    /** Whether the copy's renderer draws armor and hands, for this entity. */
    static boolean humanoid(LivingEntity copy) {
        return Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(copy) instanceof HumanoidMobRenderer<?, ?>;
    }

    /** Dresses or strips the copy's armor; true when its renderer draws armor. */
    public static boolean mirror(Player player, LivingEntity copy) {
        boolean dressed = humanoid(copy);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot == EquipmentSlot.BODY || slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND) {
                continue;
            }
            ItemStack want = dressed ? player.getItemBySlot(slot) : ItemStack.EMPTY;
            if (!ItemStack.matches(copy.getItemBySlot(slot), want)) {
                copy.setItemSlot(slot, want.copy());
            }
        }
        return dressed;
    }
}
