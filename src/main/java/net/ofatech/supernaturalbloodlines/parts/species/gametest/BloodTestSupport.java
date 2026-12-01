package net.ofatech.supernaturalbloodlines.parts.species.gametest;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.blood.BloodKind;
import net.ofatech.supernaturalbloodlines.core.blood.BloodSource;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import net.ofatech.supernaturalbloodlines.parts.species.item.BloodStamp;

/** Bottles and marks as the blood tests need them. Vampirism's bottles go through the fluid handler only (no Vampirism class): an empty bottle is not human blood (R365). */
public final class BloodTestSupport {
    private BloodTestSupport() {
    }

    /** {@code count} blood bottles that each hold blood. */
    public static ItemStack bloodBottle(int count) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("vampirism:blood_bottle")));
        var blood = BuiltInRegistries.FLUID.get(ResourceLocation.parse("vampirism:blood"));
        FluidUtil.getFluidHandler(stack).ifPresent(h -> h.fill(new FluidStack(blood, 900), IFluidHandler.FluidAction.EXECUTE));
        stack.setCount(count);
        return stack;
    }

    /** A blood bottle with nothing in it. */
    public static ItemStack emptyBloodBottle() {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("vampirism:blood_bottle")));
    }

    /** The old tooltip label (R363): no stack carries one any more; saved data may. */
    public static String labelOf(ItemStack stack) {
        return stack.get(SpeciesRegistries.BLOOD_LABEL_COMPONENT.get());
    }

    /** A Vampire Blood sealed with a source of {@code kind}. */
    public static ItemStack vampireBlood(BloodKind kind, java.util.UUID id, String name) {
        ItemStack stack = new ItemStack(SpeciesRegistries.VAMPIRE_BLOOD.get());
        BloodStamp.write(stack, new BloodSource(id, name, false, kind));
        return stack;
    }

    /** What one drink of {@code source} would do to {@code p}, without doing it (a probe for tests). */
    public static net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Effect decide(ServerPlayer p, net.ofatech.supernaturalbloodlines.core.blood.BloodSource source) {
        return net.ofatech.supernaturalbloodlines.parts.species.item.BloodBottles.decide(p, net.ofatech.supernaturalbloodlines.parts.species.item.BloodBottles.drink(p.server, source));
    }

    /**
     * Two drinks in one game tick leave a marked human exactly as marked as before, so the second one would find nothing to mark (R364's canMark): a test that
     * drinks twice calls this in between, as the game time passing would.
     */
    public static void aTickLater(ServerPlayer p) {
        BloodlineState s = BloodlineAccess.get(p);
        if (s.vampireBloodUntil() != 0) {
            BloodlineAccess.set(p, s.toBuilder().vampireBloodUntil(s.vampireBloodUntil() - 1).build());
        }
    }
}