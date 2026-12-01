package net.ofatech.supernaturalbloodlines.parts.species.item;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.EnabledParts;
import net.ofatech.supernaturalbloodlines.core.Part;
import net.ofatech.supernaturalbloodlines.core.blood.BloodKind;
import net.ofatech.supernaturalbloodlines.core.blood.BloodSource;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcOriginal;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;

/**
 * Klaus's blood as Vampire Blood (R367, R369): a bottle sealed with Klaus, an Original hybrid. The legacy {@code klaus_blood} item of the bosses part turns into
 * one the first time it is touched on a server with the species part on: in a player's inventory (its {@code inventoryTick}), in a container when its menu
 * opens, as a dropped item or in an item frame when it joins a level, and when it is used. The item is found by its id, so this class never needs the bosses part.
 */
public final class BloodMigration {
    private static final ResourceLocation KLAUS_BLOOD = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "klaus_blood");

    private BloodMigration() {
    }

    /** {@code count} Vampire Blood bottles taken from Klaus (one seal on the stack). */
    public static ItemStack klaus(int count) {
        ItemStack stack = new ItemStack(SpeciesRegistries.VAMPIRE_BLOOD.get(), count);
        BloodStamp.write(stack, new BloodSource(NpcOriginal.KLAUS.uuid(), "Klaus", true, BloodKind.ORIGINAL_HYBRID));
        return stack;
    }

    /** Whether the old Klaus's Blood turns into Vampire Blood on this server: the species part is on. */
    public static boolean active() {
        return EnabledParts.snapshot().contains(Part.SPECIES);
    }

    /** A {@code klaus_blood} stack becomes Vampire Blood sealed with Klaus (the same count); anything else, or a world with no key to seal with, is returned as it is. */
    public static ItemStack convert(ItemStack stack) {
        if (!active() || stack.isEmpty() || !BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(KLAUS_BLOOD)) {
            return stack;
        }
        ItemStack converted = klaus(stack.getCount());
        return BloodStamp.sealed(converted) ? converted : stack;
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerContainerEvent.Open e) -> {
            if (e.getEntity().level().isClientSide || !active()) {
                return;
            }
            for (Slot slot : e.getContainer().slots) {
                ItemStack held = slot.getItem();
                ItemStack converted = convert(held);
                if (converted != held) {
                    slot.set(converted);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent e) -> {
            if (e.getLevel().isClientSide || !active()) {
                return;
            }
            if (e.getEntity() instanceof ItemEntity drop) {
                ItemStack converted = convert(drop.getItem());
                if (converted != drop.getItem()) {
                    drop.setItem(converted);
                }
            } else if (e.getEntity() instanceof ItemFrame frame) {
                ItemStack converted = convert(frame.getItem());
                if (converted != frame.getItem()) {
                    frame.setItem(converted, false);
                }
            }
        });
    }
}