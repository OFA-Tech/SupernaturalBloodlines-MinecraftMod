package net.ofatech.supernaturalbloodlines.shared.supernatural;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiPredicate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * "This player is not fed this food": the rules that say what a player may eat when the action is not theirs to start (R662). A desiccated or downed player
 * can do nothing, and a hybrid type's hunger is blood, so only raw meat feeds it. They already stop the player's own meal (the use-item start event); a feeding
 * upgrade in a backpack starts the meal itself and ignores that denial, so it asks here. Each part adds its rule; nothing here knows a mod.
 */
public final class EatingVeto {
    private static final List<BiPredicate<Player, ItemStack>> VETOES = new CopyOnWriteArrayList<>();

    private EatingVeto() {
    }

    public static void register(BiPredicate<Player, ItemStack> veto) {
        VETOES.add(veto);
    }

    /** Whether {@code who} must not be fed {@code food} by something that feeds on its own (never for a creature that is not a player). */
    public static boolean denied(LivingEntity who, ItemStack food) {
        return who instanceof Player p && VETOES.stream().anyMatch(v -> v.test(p, food));
    }
}
