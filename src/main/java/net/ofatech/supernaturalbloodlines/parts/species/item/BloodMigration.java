package net.ofatech.supernaturalbloodlines.parts.species.item;

import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.core.blood.BloodKind;
import net.ofatech.supernaturalbloodlines.core.blood.BloodSource;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcOriginal;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;

/** Klaus's blood as Vampire Blood (R367, R369): a bottle sealed with Klaus, an Original hybrid, the same as the legacy Klaus's Blood item turns into. */
public final class BloodMigration {
    private BloodMigration() {
    }

    /** {@code count} Vampire Blood bottles taken from Klaus (one seal on the stack). */
    public static ItemStack klaus(int count) {
        ItemStack stack = new ItemStack(SpeciesRegistries.VAMPIRE_BLOOD.get(), count);
        BloodStamp.write(stack, new BloodSource(NpcOriginal.KLAUS.uuid(), "Klaus", true, BloodKind.ORIGINAL_HYBRID));
        return stack;
    }
}