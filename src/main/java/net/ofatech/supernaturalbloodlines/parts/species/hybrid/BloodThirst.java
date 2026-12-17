package net.ofatech.supernaturalbloodlines.parts.species.hybrid;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.Tags;
import net.ofatech.supernaturalbloodlines.core.blood.HybridHunger;
import net.ofatech.supernaturalbloodlines.shared.supernatural.HybridFeed;
import net.ofatech.supernaturalbloodlines.shared.supernatural.LadderQuery;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.ofatech.supernaturalbloodlines.core.blood.RawMeatBlood;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;

/**
 * Blood thirst of a hybrid type (R42): {@link BloodlineState#thirst()}, 0 to 20. Drinking a blood bottle raises it by
 * {@link #GAIN}; it falls only through exhaustion, which spends the blood saturation first, as Vampirism's blood does (owner 2026-12-09: no timer). Human-like
 * blood gives more saturation than an animal's. Weakness I at 0 and Strength I from 15. Only the thirst field
 * changes, so no species listener runs; the value is synced when it changes, about once a minute.
 * A bite of the HUD's Bite action is a source too ({@link #addThirst}, R110 row 3), and so is a raw meal ({@link #eatRaw}, R545).
 * The HUD shows this value as blood drops in place of the food bar (R544), and it is also the hunger: the food level mirrors it ({@link #syncHunger}, R546).
 */
public final class BloodThirst {
    public static final int GAIN = 5;
    public static final int STRONG_FROM = 15;

    private static final int EFFECT_STEP = 20;
    private static final int EFFECT_TICKS = 100;
    private static final int RENEW_BELOW = 40;
    /** The old common tag some mods still fill (Alex's Mobs): {@code Tags.Items.FOODS_RAW_MEAT} is {@code c:foods/raw_meat}. */
    private static final TagKey<Item> LEGACY_RAW_MEAT = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "raw_meat"));

    /** The food level written for each hybrid type last tick, so a blood change from outside can be told from vanilla spending it. Server thread only. */
    private static final Map<UUID, Integer> MIRRORED = new HashMap<>();
    /** The saturation written last tick: food that raised it is taken back. Server thread only. */
    private static final Map<UUID, Float> MIRRORED_SAT = new HashMap<>();
    /** The exhaustion seen last tick, so Steady Thirst can cut what was added since. Server thread only. */
    private static final Map<UUID, Float> LAST_EXHAUSTION = new HashMap<>();

    private BloodThirst() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                syncHunger(p);
                if (p.tickCount % EFFECT_STEP == 0) {
                    refreshEffects(p);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> forget(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((LivingEntityUseItemEvent.Finish e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                eatRaw(p, e.getItem());
            }
        });
        // R662: hunger is blood, so something that feeds on its own (a feeding upgrade) feeds a hybrid type only what fills blood
        net.ofatech.supernaturalbloodlines.shared.supernatural.EatingVeto.register((p, food) -> p instanceof ServerPlayer sp && applies(sp) && drops(food) == 0);
    }

    /** The blood a food fills: our raw meats, and any item another mod tags as raw meat (R705). */
    private static int drops(ItemStack food) {
        return RawMeatBlood.drops(BuiltInRegistries.ITEM.getKey(food.getItem()).toString(),
                food.is(Tags.Items.FOODS_RAW_MEAT) || food.is(LEGACY_RAW_MEAT) || food.is(net.ofatech.supernaturalbloodlines.shared.tags.OurTags.RAW_MEATS),
                food.is(net.ofatech.supernaturalbloodlines.shared.tags.OurTags.LIVERS));
    }

    /** A hybrid type finished eating this food: a raw meat (the liver best) adds a little blood on top of its food value, a heart a vampire's share, anything else none (R545). */
    public static void eatRaw(ServerPlayer p, ItemStack food) {
        int drops = drops(food);
        if (drops > 0 && applies(p)) {
            addThirst(p, drops, RawMeatBlood.HEARTS.containsKey(BuiltInRegistries.ITEM.getKey(food.getItem()).toString()));
        }
    }

    /** The share of exhaustion a hybrid type pays: 1, or half with Steady Thirst (S-HYB-1). */
    public static double exhaustionFactor(ServerPlayer p) {
        return LadderQuery.value(p, "S-HYB-1", "exhaustion_factor", 1.0);
    }

    private static void forget(UUID id) {
        MIRRORED.remove(id);
        MIRRORED_SAT.remove(id);
        LAST_EXHAUSTION.remove(id);
    }

    /** A hybrid type whose thirst is not full, with Werewolves loaded: blood from a bottle would feed it. */
    public static boolean canBeFed(ServerPlayer p) {
        return applies(p) && BloodlineAccess.get(p).thirst() < HybridFeed.MAX_THIRST && net.neoforged.fml.ModList.get().isLoaded("werewolves");
    }

    private static boolean applies(ServerPlayer p) {
        return HybridTraits.isHybrid(BloodlineAccess.get(p).species());
    }

    private static void setThirst(ServerPlayer p, int wanted) {
        setThirst(p, wanted, HybridHunger.saturation(MIRRORED_SAT.getOrDefault(p.getUUID(), (float) HybridHunger.UNKNOWN), p.getFoodData().getSaturationLevel(), Math.max(0, wanted)));
    }

    private static void setThirst(ServerPlayer p, int wanted, float saturation) {
        int thirst = Math.max(0, wanted);
        BloodlineState s = BloodlineAccess.get(p);
        if (s.thirst() != thirst) {
            BloodlineAccess.set(p, s.toBuilder().thirst(thirst).build());
        }
        mirror(p, thirst, Math.min(saturation, thirst));
    }

    private static void mirror(ServerPlayer p, int blood, float saturation) {
        FoodData food = p.getFoodData();
        if (food.getFoodLevel() != blood) {
            food.setFoodLevel(blood);
        }
        if (food.getSaturationLevel() != saturation) {
            food.setSaturation(saturation);
        }
        MIRRORED.put(p.getUUID(), blood);
        MIRRORED_SAT.put(p.getUUID(), saturation);
    }

    /**
     * Hunger is blood (R546): the food level is a mirror of the thirst. Vanilla lowers it (exhaustion, starvation), which spends blood; food that was eaten
     * raises it and is taken back; a blood change from a bottle, a bite or raw meat is written to it at once ({@link #setThirst}).
     */
    public static void syncHunger(ServerPlayer p) {
        if (!applies(p)) {
            forget(p.getUUID());
            return;
        }
        // Steady Thirst: only a share of the exhaustion added since last tick is paid
        FoodData fd = p.getFoodData();
        float exhaustion = fd.getExhaustionLevel();
        Float before = LAST_EXHAUSTION.get(p.getUUID());
        double factor = exhaustionFactor(p);
        if (before != null && exhaustion > before && factor < 1.0) {
            fd.addExhaustion((float) ((factor - 1.0) * (exhaustion - before)));
            exhaustion = fd.getExhaustionLevel();
        }
        LAST_EXHAUSTION.put(p.getUUID(), exhaustion);
        int thirst = BloodlineAccess.get(p).thirst();
        int blood = HybridHunger.blood(MIRRORED.getOrDefault(p.getUUID(), HybridHunger.UNKNOWN), thirst, p.getFoodData().getFoodLevel());
        setThirst(p, blood);
    }

    /** Animal-grade blood fed this hybrid: thirst up by {@code amount}, capped at 20. */
    public static void addThirst(ServerPlayer p, int amount) {
        addThirst(p, amount, false);
    }

    /** Blood fed this hybrid: thirst up by {@code amount}, capped at 20, and its saturation by what that blood carries (human-like more). */
    public static void addThirst(ServerPlayer p, int amount, boolean human) {
        int blood = Math.min(HybridFeed.MAX_THIRST, BloodlineAccess.get(p).thirst() + amount);
        float now = HybridHunger.saturation(MIRRORED_SAT.getOrDefault(p.getUUID(), (float) HybridHunger.UNKNOWN), p.getFoodData().getSaturationLevel(), blood);
        setThirst(p, blood, HybridHunger.fed(now, Math.max(0, blood - BloodlineAccess.get(p).thirst()), human, blood));
    }

    /** A hybrid type paid {@code amount} blood on purpose (bottling it, R830): thirst down, never below 0, and the food mirror follows at once. */
    public static void spend(ServerPlayer p, int amount) {
        setThirst(p, Math.max(0, BloodlineAccess.get(p).thirst() - amount));
    }

    /** One drop spent (tests, and anything that takes a single drop). */
    public static void decay(ServerPlayer p) {
        if (applies(p)) {
            setThirst(p, BloodlineAccess.get(p).thirst() - 1);
        }
    }

    /** Short effects, renewed every second, so they fade by themselves when the species or the thirst changes. */
    public static void refreshEffects(ServerPlayer p) {
        if (!applies(p)) {
            return;
        }
        int thirst = BloodlineAccess.get(p).thirst();
        if (thirst == 0) {
            renew(p, MobEffects.WEAKNESS);
        } else if (thirst >= STRONG_FROM) {
            renew(p, MobEffects.DAMAGE_BOOST);
        }
    }

    /** Re-adding an effect sends a packet; only do it once the running one is about to end. */
    private static void renew(ServerPlayer p, Holder<MobEffect> effect) {
        MobEffectInstance running = p.getEffect(effect);
        if (running == null || running.getDuration() < RENEW_BELOW) {
            p.addEffect(new MobEffectInstance(effect, EFFECT_TICKS, 0, true, false, true));
        }
    }
}
