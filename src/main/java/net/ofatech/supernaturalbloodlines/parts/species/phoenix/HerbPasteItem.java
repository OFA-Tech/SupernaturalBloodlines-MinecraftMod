package net.ofatech.supernaturalbloodlines.parts.species.phoenix;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.ofatech.supernaturalbloodlines.core.hunter.PhoenixRules;

/** Vervain and clay, rubbed into the scar (R821): the mark is hidden for 10 minutes. With no mark on you it is not used up. */
public final class HerbPasteItem extends Item {
    public static final String NO_MARK = "supernaturalbloodlines.phoenix.paste.no_mark";
    public static final String HIDDEN = "supernaturalbloodlines.phoenix.paste.hidden";

    public HerbPasteItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(player instanceof ServerPlayer p)) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (!apply(p)) {
            p.displayClientMessage(Component.translatable(NO_MARK), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!p.getAbilities().instabuild) {
            stack.shrink(1);
        }
        p.displayClientMessage(Component.translatable(HIDDEN, PhoenixRules.HIDE_TICKS / 1200), true);
        return InteractionResultHolder.consume(stack);
    }

    /** Hides the player's own mark; false when they carry none. */
    public static boolean apply(ServerPlayer p) {
        long now = p.server.overworld().getGameTime();
        boolean done = PhoenixData.get(p.server).hide(p.getUUID(), now + PhoenixRules.HIDE_TICKS);
        if (done) {
            PhoenixSword.refreshScar(p);
        }
        return done;
    }
}
