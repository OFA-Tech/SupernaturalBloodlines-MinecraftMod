package net.ofatech.supernaturalbloodlines.parts.supernatural.skill;

import net.ofatech.supernaturalbloodlines.shared.supernatural.BiteProtection;
import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.event.BloodDrinkEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.parts.supernatural.SupernaturalConfig;
import net.ofatech.supernaturalbloodlines.shared.supernatural.HumanLikeBlood;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineRules;
import net.ofatech.supernaturalbloodlines.core.bloodline.FeedChain;
import net.ofatech.supernaturalbloodlines.core.bloodline.FeedWindow;
import net.ofatech.supernaturalbloodlines.shared.supernatural.LadderQuery;

/**
 * The BLOOD skills: what a player gets when they feed, in Vampirism's own {@link BloodDrinkEvent.PlayerDrinkBloodEvent} (its amount is
 * settable and is what the vampire's blood level receives). Both run at LOW, after the Vervain rule (a protected victim's amount is 0).
 * <ul>
 * <li><b>Keen Fangs (S-VAM-1):</b> a feed from a human-like victim gives {@code extra_blood} more, once per feed (see
 * {@link #firstBiteOfThisFeed}).</li>
 * <li><b>Predator's Thirst (S-VAM-6):</b> a bite on a vampire feeds the biter and drains the victim. The species part's refusal of
 * that bite (plan 11) steps aside for an owner of the skill. The biter gets the amount Vampirism gives for that victim (its
 * {@code entity_blood} value), else {@code vampire_feed_blood}. A vampire player victim loses the same amount of Vampirism blood; a
 * mob takes 2 damage and Weakness I for 10 s. The drain never kills: the damage stops one health short, and a player loses only blood
 * (so an Original, who only white oak kills, is safe).</li>
 * </ul>
 * A hybrid's human-form bite (our Bite) does not post that event: {@link #hybridBite} runs the same two skills for it (R613).
 */
public final class BloodEffects {
    private static final FeedChain FEEDS = new FeedChain();
    private static final float DRAIN_DAMAGE = 2f;
    private static final int DRAIN_WEAKNESS_TICKS = 10 * 20;

    private BloodEffects() {
    }

    public static void register() {
        if (net.neoforged.fml.ModList.get().isLoaded("vampirism")) { // the BLOOD skills only exist on Vampirism's feed event
            NeoForge.EVENT_BUS.addListener(EventPriority.LOW, BloodEffects::onDrinkBlood);
            net.ofatech.supernaturalbloodlines.shared.supernatural.HybridBiteSkills.set(BloodEffects::hybridBite);
            // a single-player JVM outlives its server: a world opened next must not inherit this one's last bites
            NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> FEEDS.clear());
        }
    }

    private static void onDrinkBlood(BloodDrinkEvent.PlayerDrinkBloodEvent e) {
        LivingEntity source = e.getBloodSource().getEntity().orElse(null);
        if (source == null || !(e.getVampire().getRepresentingEntity() instanceof ServerPlayer p)) {
            return;
        }
        e.setAmount(keenFangs(p, source, e.getAmount()));
        // a bite that something emptied on purpose (a desiccated biter, a vervain victim) stays empty: no fallback blood, no drain
        if (predatorsThirstApplies(p, source)) {
            e.setAmount(predatorsThirst(source, e.getAmount()));
        }
    }

    /**
     * R613: a hybrid's human-form bite (our Bite, not Vampirism's feeding) runs the same two skills on the blood it took: the blood it counts for. The victim and the
     * hybrid's own rules are the ones a Vampirism feed has.
     */
    private static int hybridBite(ServerPlayer p, LivingEntity victim, int taken) {
        int blood = keenFangs(p, victim, taken);
        return predatorsThirstApplies(p, victim) ? predatorsThirst(victim, blood) : blood;
    }

    /** Keen Fangs: the amount of a feed from a human-like victim, plus {@code extra_blood} once per feed. */
    private static int keenFangs(ServerPlayer p, LivingEntity source, int amount) {
        int extra = (int) LadderQuery.value(p, "S-VAM-1", "extra_blood", 0);
        return extra > 0 && amount > 0 && HumanLikeBlood.test(source) && firstBiteOfThisFeed(p, source) ? amount + extra : amount;
    }

    private static boolean predatorsThirstApplies(ServerPlayer p, LivingEntity source) {
        return source != p && VampirismAPI.factionRegistry().getFaction(source) == VReference.VAMPIRE_FACTION
                && (LadderQuery.owns(p, "S-VAM-6") || BloodlineRules.liftsVampireBiteRefusal(BloodlineAccess.get(p).species())) // an Augustine drains vampires without the skill (R203)
                && !BiteProtection.protectedBite(p, source);
    }

    /**
     * Keen Fangs is +1 per feed, not per bite: a victim bitten again within {@link FeedWindow#CHAIN_TICKS} of the last bite by the same biter is
     * the same feed. Each bite renews the window, so a bite chain counts once and a new feed starts after a pause. (Server thread only.)
     */
    static boolean firstBiteOfThisFeed(ServerPlayer biter, LivingEntity victim) {
        return FEEDS.firstBite(biter.getUUID(), victim.getUUID(), biter.level().getGameTime());
    }

    @org.jetbrains.annotations.VisibleForTesting
    public static void forgetBitesForTest() {
        FEEDS.clear();
    }

    /** Predator's Thirst: the blood the biter gets (the amount, else {@code vampire_feed_blood}), and the drain on the victim. */
    private static int predatorsThirst(LivingEntity victim, int amount) {
        int blood = amount > 0 ? amount : SupernaturalConfig.vampireFeedBlood();
        if (victim instanceof Player v) {
            VampirismAPI.vampirePlayer(v).useBlood(blood, true);
        } else {
            float damage = Math.min(DRAIN_DAMAGE, victim.getHealth() - 1f);
            if (damage > 0) {
                victim.hurt(victim.damageSources().magic(), damage);
            }
            victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, DRAIN_WEAKNESS_TICKS, 0));
        }
        return blood;
    }
}