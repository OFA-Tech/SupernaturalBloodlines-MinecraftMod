package net.ofatech.supernaturalbloodlines.parts.vampirismenchanted;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.player.actions.IActionHandler;
import de.teamlapen.vampirism.api.entity.player.actions.ILastingAction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Enchanted's garlic hurts a vampire standing in it as Vampirism's own garlic crop does ({@code GarlicBlock.entityInside}: a crop in its last two growth
 * stages gives a vampire the weak direct garlic hit). Vampirism hardcodes that to its block, so this polls: every {@link #PERIOD} ticks, the block at a
 * living entity's feet. The hit lasts 400 ticks, so the poll never lets it lapse.
 */
public final class EnchantedGarlic {
    static final ResourceLocation GARLIC = ResourceLocation.fromNamespaceAndPath("enchanted", "garlic");
    static final int PERIOD = 20;
    private static final ResourceLocation GARLIC_EFFECT = net.ofatech.supernaturalbloodlines.shared.vampirism.VampirismIds.GARLIC_EFFECT;
    private static final ResourceLocation DISGUISE = ResourceLocation.fromNamespaceAndPath("vampirism", "disguise_vampire");
    private static final int HIT_TICKS = 20 * 20;

    private EnchantedGarlic() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((EntityTickEvent.Post e) -> {
            if (e.getEntity() instanceof LivingEntity living && !living.level().isClientSide && living.tickCount % PERIOD == 0) {
                touch(living);
            }
        });
    }

    /**
     * Gives {@code entity} the garlic hit when it is a vampire standing in a grown Enchanted garlic crop: what Vampirism's
     * {@code DamageHandler.affectVampireGarlicDirect(vampire, WEAK)} does (not in its API): the garlic effect, level I, 400 ticks, and a vampire
     * player's Disguise ends. @return whether it did
     */
    public static boolean touch(LivingEntity entity) {
        if (!grown(entity.level().getBlockState(inside(entity))) || !VampirismSupernatural.isVampire(entity)) {
            return false;
        }
        hit(entity, HIT_TICKS);
        return true;
    }

    /**
     * The garlic hit itself, for {@code ticks}: Vampirism's garlic effect, level I, and a vampire player's Disguise ends once the effect is on them (an Augustine
     * with Garlic Ward is denied the effect, so keeps it). Also used by a held garlic (R554).
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void hit(LivingEntity entity, int ticks) {
        boolean on = BuiltInRegistries.MOB_EFFECT.getHolder(GARLIC_EFFECT)
                .map(garlic -> entity.addEffect(new MobEffectInstance(garlic, ticks, 0, false, true)) || entity.hasEffect(garlic)).orElse(false);
        if (on && entity instanceof Player p) {
            if (VampirismRegistries.ACTION.get().get(DISGUISE) instanceof ILastingAction disguise) {
                VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().ifPresent(fp -> ((IActionHandler) fp.getActionHandler()).deactivateAction(disguise));
            }
        }
    }

    /**
     * The block the entity's feet stand in. A crop grows on farmland, which is 15/16 high, so {@code blockPosition()} of someone in the crop is the
     * farmland below it: look a little above the feet.
     */
    public static net.minecraft.core.BlockPos inside(LivingEntity entity) {
        return net.minecraft.core.BlockPos.containing(entity.getX(), entity.getY() + 0.2, entity.getZ());
    }

    /** Enchanted's garlic in its last two growth stages (Vampirism's: age above 5 of 7). */
    static boolean grown(BlockState state) {
        return state.getBlock() instanceof CropBlock crop && BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(GARLIC) && crop.getAge(state) >= crop.getMaxAge() - 1;
    }
}
