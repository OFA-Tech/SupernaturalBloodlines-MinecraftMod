package net.ofatech.supernaturalbloodlines.compat.bookofdragons;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.SbTabs;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineRules;
import net.ofatech.supernaturalbloodlines.parts.hud.bite.BiteService;
import net.ofatech.supernaturalbloodlines.shared.appearance.VampireLook;

/**
 * Book of Dragons (owner 2026-12-09): a glass bottle used on one of its dragons fills with Dragon Blood. In Legacies dragons breathe fire and have tough
 * skin, so the blood gives anyone fire resistance and Resistance for a while, and a vampire kind's bites set the victim on fire for as long. No dragon
 * hybrid. Registered only with Book of Dragons; its dragons are a tag of ours ({@link #DRAGONS}), so no class of that mod is named.
 */
public final class DragonBlood {
    public static final TagKey<EntityType<?>> DRAGONS = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "book_of_dragons_dragons"));
    public static final int EFFECT_TICKS = 2400;
    public static final int RESISTANCE_TICKS = 1200;
    /** A dragon can be bled once in this many ticks (five minutes). */
    public static final int BLEED_COOLDOWN = 6000;
    public static final float BLEED_DAMAGE = 2f;
    public static final int FIRE_BITE_SECONDS = 4;
    static final String BLED_AT = "sb_dragon_bled_at";
    static final String FIRE_BITE_UNTIL = "sb_dragon_fire_bite_until";

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SupernaturalBloodlines.MODID);
    public static final DeferredItem<DragonBloodItem> ITEM = ITEMS.register("dragon_blood", DragonBloodItem::new);

    private DragonBlood() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == SbTabs.BLOOD_AND_CURES) {
                e.accept(ITEM);
            }
        });
        NeoForge.EVENT_BUS.addListener(DragonBlood::onInteract);
        BiteService.afterBite((p, action, target) -> {
            if (fireBite(p)) {
                target.igniteForSeconds(FIRE_BITE_SECONDS);
            }
        });
    }

    private static void onInteract(PlayerInteractEvent.EntityInteract e) {
        if (!e.getItemStack().is(Items.GLASS_BOTTLE) || !(e.getTarget() instanceof LivingEntity dragon) || !dragon.getType().is(DRAGONS)) {
            return;
        }
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide()));
        if (e.getEntity() instanceof ServerPlayer p) {
            String refusal = bleed(p, dragon, e.getItemStack());
            if (refusal != null) {
                p.displayClientMessage(Component.translatable(refusal), true);
            }
        }
    }

    /** Fills one bottle from the dragon; the lang key of why not, or null. Public for the GameTests. */
    public static String bleed(ServerPlayer p, LivingEntity dragon, ItemStack bottle) {
        long now = p.serverLevel().getGameTime();
        long last = dragon.getPersistentData().getLong(BLED_AT);
        if (dragon.getPersistentData().contains(BLED_AT) && now - last < BLEED_COOLDOWN) {
            return "supernaturalbloodlines.dragon_blood.recently_bled";
        }
        // claim and PvP mods answer to the attack event; a dragon they protect is not cut
        if (!CommonHooks.onPlayerAttackTarget(p, dragon) || !dragon.hurt(p.damageSources().playerAttack(p), BLEED_DAMAGE)) {
            return "supernaturalbloodlines.dragon_blood.cannot_bleed";
        }
        dragon.getPersistentData().putLong(BLED_AT, now);
        p.setItemInHand(p.getUsedItemHand(), ItemUtils.createFilledResult(bottle, p, new ItemStack(ITEM.get())));
        p.level().playSound(null, dragon.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 1f, 0.8f);
        return null;
    }

    /** Drinking: fire resistance and Resistance for anyone, and a vampire kind's bites burn for as long. */
    public static void drink(Player p) {
        p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, EFFECT_TICKS));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, RESISTANCE_TICKS));
        if (vampireKind(p)) {
            p.getPersistentData().putLong(FIRE_BITE_UNTIL, p.level().getGameTime() + EFFECT_TICKS);
            p.displayClientMessage(Component.translatable("supernaturalbloodlines.dragon_blood.fire_bite"), true);
        }
    }

    static boolean vampireKind(Player p) {
        return BloodlineRules.isVampireSpecies(BloodlineAccess.get(p).species()) || VampireLook.isVampire(p);
    }

    public static boolean fireBite(Player p) {
        return p.getPersistentData().getLong(FIRE_BITE_UNTIL) > p.level().getGameTime();
    }
}
