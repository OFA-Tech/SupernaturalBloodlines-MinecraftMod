package net.ofatech.supernaturalbloodlines.parts.supernatural.client.studio;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.shared.appearance.StudioHooks;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The player as this mod draws them, turned to a dragged angle: the Appearance Studio's big preview and the hub gallery's. */
public final class PreviewPane {
    private static final EquipmentSlot[] ARMOUR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private PreviewPane() {
    }

    /**
     * The player standing in the box ({@code x0..x1}, {@code y0..y1}), sized to fit it and cut at its edges. {@code armour} false draws them with no armour on (a client-side
     * look at the pieces only: the armour is put back before this returns).
     */
    public static void draw(GuiGraphics g, int x0, int y0, int x1, int y1, float yaw, Player p, boolean armour) {
        LivingEntity shown = StudioHooks.bodyOf(p.getUUID()).orElse(p);
        float size = Math.max(0.5f, Math.max(shown.getBbHeight(), shown.getBbWidth()));
        int scale = Math.max(10, Math.min(120, (int) ((y1 - y0 - 24) / size)));
        drawAt(g, x0, y0, x1, y1, (x0 + x1) / 2, y1 - 12, scale, yaw, p, armour);
    }

    /** The player with their feet at ({@code footX}, {@code footY}) at {@code scale} pixels a block, cut at the box; {@link #draw} fits it, a thumbnail frames a part of it. */
    public static void drawAt(GuiGraphics g, int x0, int y0, int x1, int y1, int footX, int footY, int scale, float yaw, Player p, boolean armour) {
        g.enableScissor(x0, y0, x1, y1);
        Map<EquipmentSlot, ItemStack> worn = new EnumMap<>(EquipmentSlot.class);
        if (!armour) {
            for (EquipmentSlot s : ARMOUR) {
                worn.put(s, p.getItemBySlot(s));
                p.getInventory().armor.set(s.getIndex(), ItemStack.EMPTY);
            }
        }
        try {
            drawEntity(g, footX, footY, scale, yaw, p);
        } finally {
            worn.forEach((s, stack) -> p.getInventory().armor.set(s.getIndex(), stack));
            g.disableScissor();
        }
    }

    /** The entity turned to the dragged angle, drawn through the ordinary renderer (so through {@code RenderPlayerEvent}, our body and our pieces). */
    public static void drawEntity(GuiGraphics g, int x, int y, int scale, float yaw, LivingEntity e) {
        float oBody = e.yBodyRot;
        float oYRot = e.getYRot();
        float oXRot = e.getXRot();
        float oHeadO = e.yHeadRotO;
        float oHead = e.yHeadRot;
        e.yBodyRot = 180.0F + yaw;
        e.setYRot(180.0F + yaw);
        e.setXRot(0.0F);
        e.yHeadRot = e.getYRot();
        e.yHeadRotO = e.getYRot();
        try {
            // vanilla puts the middle of the body at (x, y), so the feet this is asked to stand on are half a body (and the shadow's 1/16) lower
            int middleY = y - Math.round((e.getBbHeight() / 2.0F + 0.0625F) * scale);
            InventoryScreen.renderEntityInInventory(g, x, middleY, scale, new Vector3f(0.0F, e.getBbHeight() / 2.0F + 0.0625F, 0.0F), new Quaternionf().rotateZ((float) Math.PI), null, e);
        } finally {
            e.yBodyRot = oBody;
            e.setYRot(oYRot);
            e.setXRot(oXRot);
            e.yHeadRotO = oHeadO;
            e.yHeadRot = oHead;
        }
    }
}
