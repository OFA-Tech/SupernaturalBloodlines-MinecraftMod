package net.ofatech.supernaturalbloodlines.parts.artifacts.curios;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.parts.artifacts.RingPose;
import net.ofatech.supernaturalbloodlines.parts.artifacts.client.FirstPersonRings;
import net.ofatech.supernaturalbloodlines.parts.artifacts.client.RingDraw;
import top.theillusivec4.curios.api.CuriosApi;

/** Which ring a wearer shows on a hand, from the Curios ring slot and its eye toggles. Links Curios: call it only behind {@code isLoaded("curios")}. */
public final class CuriosRingSource implements FirstPersonRings.Source {
    @Override
    public Optional<ItemStack> shown(LivingEntity wearer, boolean left) {
        return CuriosApi.getCuriosInventory(wearer).flatMap(h -> h.getStacksHandler("ring")).flatMap(slots -> {
            var real = slots.getStacks();
            var cosmetic = slots.getCosmeticStacks();
            var renders = slots.getRenders();
            Map<Integer, ItemStack> drawn = new HashMap<>();
            for (int i = 0; i < real.getSlots(); i++) {
                ItemStack dressed = i < cosmetic.getSlots() ? cosmetic.getStackInSlot(i) : ItemStack.EMPTY;
                boolean on = i >= renders.size() || renders.get(i);
                ItemStack stack = switch (RingPose.show(dressed.isEmpty(), on, false)) {
                    case NONE -> ItemStack.EMPTY;
                    case REAL -> real.getStackInSlot(i);
                    case COSMETIC -> dressed;
                };
                if (RingDraw.ringOf(stack) != null) {
                    drawn.put(i, stack);
                }
            }
            int index = RingPose.drawnIndex(List.copyOf(drawn.keySet()), left);
            return index < 0 ? Optional.empty() : Optional.of(drawn.get(index));
        });
    }
}
