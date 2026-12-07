package net.ofatech.supernaturalbloodlines.parts.artifacts.item;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.ofatech.supernaturalbloodlines.parts.artifacts.ArtifactItems;
import net.ofatech.supernaturalbloodlines.parts.artifacts.MountainAsh;
import net.ofatech.supernaturalbloodlines.parts.artifacts.touch.Touch;

/**
 * The Jar of Mountain Ash (R552): 16 uses. Used on a block it lays ash exactly as the dust does (it hands the dust item's own placement a stand-in dust stack,
 * so walls, ceilings and joining are the dust's), and each placed ash block costs one use; the last one leaves a glass bottle. A creature mountain ash holds
 * cannot pour it ({@link Touch#refusesPour}); carrying it weakens such a creature ({@link Touch}).
 */
public final class MountainAshJarItem extends Item {
    public static final String REFUSED = "item.supernaturalbloodlines.mountain_ash_jar.refused";

    public MountainAshJarItem() {
        super(new Item.Properties().stacksTo(1).component(ArtifactItems.ashUsesType(), ArtifactItems.JAR_USES));
    }

    public static int uses(ItemStack jar) {
        return jar.getOrDefault(ArtifactItems.ashUsesType(), ArtifactItems.JAR_USES);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player p = ctx.getPlayer();
        ItemStack jar = ctx.getItemInHand();
        int uses = uses(jar);
        if (uses <= 0) {
            return InteractionResult.PASS;
        }
        if (p != null && Touch.refusesPour(p)) {
            if (!ctx.getLevel().isClientSide) {
                p.displayClientMessage(Component.translatable(REFUSED), true);
            }
            return InteractionResult.FAIL;
        }
        Item dust = MountainAsh.DUST.get();
        BlockHitResult hit = new BlockHitResult(ctx.getClickLocation(), ctx.getClickedFace(), ctx.getClickedPos(), ctx.isInside());
        InteractionResult result = dust.useOn(new UseOnContext(ctx.getLevel(), p, ctx.getHand(), new ItemStack(dust), hit));
        if (result.consumesAction() && (p == null || !p.hasInfiniteMaterials())) {
            if (uses <= 1) {
                if (p != null) {
                    p.setItemInHand(ctx.getHand(), new ItemStack(Items.GLASS_BOTTLE));
                } else {
                    jar.shrink(1);
                }
            } else {
                jar.set(ArtifactItems.ashUsesType(), uses - 1);
            }
        }
        return result;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return uses(stack) < ArtifactItems.JAR_USES;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13f * uses(stack) / ArtifactItems.JAR_USES);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x9A9BA8;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.supernaturalbloodlines.mountain_ash_jar.uses", uses(stack), ArtifactItems.JAR_USES));
    }
}
