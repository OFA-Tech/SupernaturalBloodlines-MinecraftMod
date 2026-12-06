package net.ofatech.supernaturalbloodlines.parts.species.item;

import java.util.List;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcOriginal;
import net.minecraft.world.item.TooltipFlag;
import net.ofatech.supernaturalbloodlines.core.blood.BloodKind;
import net.ofatech.supernaturalbloodlines.core.blood.BloodSource;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * R101b, R475: a bottle of blood taken from a creature or player with a silver blade ({@code SiresBlood}). It remembers whose blood it is
 * (the sealed source and the {@code blood_source_name}); the Rite of Severance only accepts the blood of the sired's own sire.
 * One taken from a vampire is sealed with that source's real kind and is drunk exactly like Vampire Blood ({@link BloodBottles}); one from anyone else
 * is not drinkable.
 */
public final class SiresBloodItem extends BloodDrinkItem {
    public SiresBloodItem(Properties properties) {
        super(properties);
    }

    /** The blood of an NPC Original (their stable id, kind from {@link BloodKind#ofNpc}: drinkable), else of someone of no known kind (not drinkable). */
    public static ItemStack of(UUID source, String name) {
        java.util.Optional<NpcOriginal> npc = NpcOriginal.byUuid(source);
        return of(new BloodSource(source, name, npc.isPresent(), npc.map(BloodKind::ofNpc).orElse(BloodKind.COMMON_VAMPIRE)), npc.isPresent());
    }

    /** @param drinkable the source is a vampire: its blood is drunk like Vampire Blood */
    public static ItemStack of(BloodSource source, boolean drinkable) {
        ItemStack stack = new ItemStack(SpeciesRegistries.SIRES_BLOOD.get());
        // sealed like every bottle (R210); its own public name stays: the taker took it from their own sire
        BloodStamp.write(stack, source);
        stack.set(SpeciesRegistries.BLOOD_SOURCE_NAME_COMPONENT, source.name());
        if (drinkable) {
            stack.set(SpeciesRegistries.SIRES_BLOOD_DRINKABLE_COMPONENT, true);
        }
        return stack;
    }

    @Override
    protected BloodSource sourceOf(MinecraftServer server, ItemStack stack) {
        return BloodBottles.sourceOf(server, stack);
    }

    @Override
    protected boolean drinkable(ItemStack stack) {
        return isDrinkable(stack);
    }

    public static boolean isDrinkable(ItemStack stack) {
        return Boolean.TRUE.equals(stack.get(SpeciesRegistries.SIRES_BLOOD_DRINKABLE_COMPONENT));
    }

    @Nullable
    public static UUID sourceOf(ItemStack stack) {
        BloodStamp.migrate(stack); // an old Sire's Blood is sealed the moment a rite reads it
        return BloodStamp.read(stack).map(BloodSource::id).orElse(null);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        String name = stack.get(SpeciesRegistries.BLOOD_SOURCE_NAME_COMPONENT);
        lines.add(name == null ? Component.translatable("tooltip.supernaturalbloodlines.sires_blood.nobody")
                : Component.translatable("tooltip.supernaturalbloodlines.sires_blood", name));
    }
}
