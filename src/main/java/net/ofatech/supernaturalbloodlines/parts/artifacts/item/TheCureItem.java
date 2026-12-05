package net.ofatech.supernaturalbloodlines.parts.artifacts.item;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.rite.FactionHelpers;

import de.teamlapen.vampirism.api.VampirismAPI;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineEvent;
import net.ofatech.supernaturalbloodlines.core.bloodline.Outcome;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.rite.FactionRiteFactory;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.rite.FactionRiteHooks;
import net.ofatech.supernaturalbloodlines.shared.rite.RiteTell;

/**
 * One drink removes every vampire, werewolf and species layer ({@code DRANK_THE_CURE}). The faction side of the
 * outcome goes through {@link FactionRiteHooks}, like the rites: the species part's runner when it is on, the plain
 * one otherwise. That runner is the only place the faction is left.
 */
public class TheCureItem extends Item {
    public static final String NEEDS_ENCHANTED = "supernaturalbloodlines.the_cure.needs_enchanted";

    public TheCureItem() {
        this(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).food(new FoodProperties.Builder()
                .nutrition(0).saturationModifier(0f).alwaysEdible().usingConvertsTo(Items.GLASS_BOTTLE).build()));
    }

    /** For a cure with its own properties (The True Cure). */
    protected TheCureItem(Item.Properties properties) {
        super(properties);
    }

    /** What drinking it does to the drinker: the bloodline event. */
    protected BloodlineEvent event() {
        return BloodlineEvent.DRANK_THE_CURE;
    }

    /** The faction side runs through the Enchanted rites' code, so without Enchanted the Cure does nothing and cannot be drunk. */
    public static boolean usable() {
        return ModList.get().isLoaded("enchanted");
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!usable()) {
            RiteTell.refuse(player, NEEDS_ENCHANTED); // the action bar and chat, from the server
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        return super.use(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack left = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide && entity instanceof ServerPlayer p) {
            apply(p, event());
        }
        return left;
    }

    /** What the drink does to {@code p}, whoever held the bottle; false (nothing done, nothing to use up) without Enchanted. */
    public static boolean cure(ServerPlayer p) {
        return apply(p, BloodlineEvent.DRANK_THE_CURE);
    }

    /** The one place the Enchanted rule holds for the effect: without Enchanted the faction side cannot run, so nothing happens. */
    protected static boolean apply(ServerPlayer p, BloodlineEvent event) {
        if (!usable()) {
            return false;
        }
        var ctx = FactionRiteHooks.context(p, FactionHelpers.baseFaction(VampirismAPI.factionPlayerHandler(p)), p.level().getGameTime());
        Outcome out = BloodlineAccess.applyEvent(p, event, ctx);
        FactionRiteHooks.run(p, out);
        return true;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public SoundEvent getDrinkingSound() {
        return SoundEvents.GENERIC_DRINK;
    }

    @Override
    public SoundEvent getEatingSound() {
        return SoundEvents.GENERIC_DRINK;
    }
}
