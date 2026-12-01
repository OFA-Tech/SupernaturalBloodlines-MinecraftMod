package net.ofatech.supernaturalbloodlines.parts.species.item;

import net.minecraft.world.Container;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.ofatech.supernaturalbloodlines.core.blood.BloodSource;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcOriginal;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;

/**
 * Old blood in saved worlds (R367). The legacy items (Klaus's Blood, the first release's Hybrid's Blood: {@link LegacyBloodItem}) turn into Vampire Blood the
 * first time they are touched on a server: in a player's inventory (their {@code inventoryTick}), in a container when its menu opens, as a dropped item or in an
 * item frame when it joins a level, and when used. The same places strip the old tooltip label from any bottle (it is network-synced). Only real containers are
 * touched: a menu's virtual slots (another mod's) are not ours to change.
 */
public final class BloodMigration {
    /** Klaus, an Original hybrid: the source of the Vampire Blood he drops and of an old Klaus's Blood. */
    public static final BloodSource KLAUS = new BloodSource(NpcOriginal.KLAUS.uuid(), "Klaus", true, NpcOriginal.KLAUS.bloodKind());

    private BloodMigration() {
    }

    /** {@code count} Vampire Blood bottles taken from Klaus (one seal on the stack). */
    public static ItemStack klaus(int count) {
        ItemStack stack = new ItemStack(SpeciesRegistries.VAMPIRE_BLOOD.get(), count);
        BloodStamp.write(stack, KLAUS);
        stack.set(net.minecraft.core.component.DataComponents.FIRE_RESISTANT, net.minecraft.util.Unit.INSTANCE); // his reward does not burn, as klaus_blood did; plain bottles do
        return stack;
    }

    /**
     * A legacy stack becomes Vampire Blood (the same count): with the seal it carries, or with its item's own source if it has none. Anything else, or a
     * world with no key to seal with, is returned as it is.
     */
    public static ItemStack convert(ItemStack stack) {
        if (!(stack.getItem() instanceof LegacyBloodItem legacy)) {
            return stack;
        }
        BloodStamp.migrate(stack);
        ItemStack out = new ItemStack(SpeciesRegistries.VAMPIRE_BLOOD.get(), stack.getCount());
        if (stack.has(net.minecraft.core.component.DataComponents.FIRE_RESISTANT)) {
            out.set(net.minecraft.core.component.DataComponents.FIRE_RESISTANT, net.minecraft.util.Unit.INSTANCE); // Klaus's Blood did not burn
        }
        String seal = stack.get(SpeciesRegistries.BLOOD_SEAL_COMPONENT.get());
        if (seal != null) {
            out.set(SpeciesRegistries.BLOOD_SEAL_COMPONENT.get(), seal);
            return out;
        }
        return BloodStamp.write(out, legacy.legacySource(stack)) ? out : stack;
    }

    /** {@link #convert} and, for any other stack, the old label stripped from a copy. @return the same stack when nothing changed */
    private static ItemStack touched(ItemStack stack) {
        ItemStack converted = convert(stack);
        if (converted != stack) {
            return converted;
        }
        if (!stack.has(SpeciesRegistries.BLOOD_LABEL_COMPONENT.get()) && !stack.has(SpeciesRegistries.BLOOD_SOURCE_COMPONENT.get())) {
            return stack; // nothing to strip or seal: no copy
        }
        ItemStack copy = stack.copy();
        return BloodStamp.migrate(copy) ? copy : stack;
    }

    /** A container a player can open whose slots are the world's, not another mod's virtual ones. */
    private static boolean real(Container c) {
        return c instanceof BaseContainerBlockEntity || c instanceof Inventory || c instanceof PlayerEnderChestContainer || c instanceof CompoundContainer || c instanceof Entity;
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerContainerEvent.Open e) -> {
            if (e.getEntity().level().isClientSide) {
                return;
            }
            for (Slot slot : e.getContainer().slots) {
                if (!real(slot.container)) {
                    continue;
                }
                ItemStack held = slot.getItem();
                ItemStack now = touched(held);
                if (now != held) {
                    slot.set(now);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            if (e.getLevel().isClientSide) {
                return;
            }
            if (e.getEntity() instanceof ItemEntity drop) {
                ItemStack now = touched(drop.getItem());
                if (now != drop.getItem()) {
                    drop.setItem(now);
                }
            } else if (e.getEntity() instanceof ItemFrame frame) {
                ItemStack now = touched(frame.getItem());
                if (now != frame.getItem()) {
                    frame.setItem(now, false);
                }
            }
        });
    }
}