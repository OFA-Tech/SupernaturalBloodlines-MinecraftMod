package net.ofatech.supernaturalbloodlines.parts.species.item;

import de.teamlapen.vampirism.api.VampirismAPI;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules;
import net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Body;
import net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Drink;
import net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Drinker;
import net.ofatech.supernaturalbloodlines.core.blood.BloodBottleRules.Effect;
import net.ofatech.supernaturalbloodlines.core.blood.BloodKind;
import net.ofatech.supernaturalbloodlines.core.blood.BloodSource;
import net.ofatech.supernaturalbloodlines.core.blood.ForceFeedRules;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.NpcOriginal;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesConfig;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import net.ofatech.supernaturalbloodlines.parts.species.hybrid.BloodThirst;
import net.ofatech.supernaturalbloodlines.parts.species.hybrid.TransitionBlood;
import net.ofatech.supernaturalbloodlines.parts.species.hybrid.TransitionHandler;
import net.ofatech.supernaturalbloodlines.parts.species.line.LineIndex;
import net.ofatech.supernaturalbloodlines.parts.species.line.Lines;
import net.ofatech.supernaturalbloodlines.parts.species.sireline.SireCall;
import net.ofatech.supernaturalbloodlines.parts.species.turning.TurningHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Drinking a bottle of blood applies the rules of its kind (R210, {@link BloodBottleRules}): the one place that decides, for every drinkable blood
 * (our Vampire Blood, Vampirism's vampire blood bottle and its blood bottle). A bottle with no readable source counts as common vampire blood.
 */
public final class BloodBottles {
    public static final String NO_EFFECT = "supernaturalbloodlines.bottle.no_effect";
    public static final String REFUSED = "supernaturalbloodlines.bottle.refused";
    public static final String MARKED = "supernaturalbloodlines.bottle.marked";
    public static final String TURNING_HAS_YOU = "supernaturalbloodlines.bottle.turning_has_you";
    public static final String DEAD_LINE = "supernaturalbloodlines.blood.dead_line";
    public static final String CURED = "supernaturalbloodlines.bottle.cured";
    /** What a bottle with no readable source counts as. */
    public static final BloodSource UNSTAMPED = new BloodSource(BloodSource.NOBODY, "", true, BloodKind.COMMON_VAMPIRE);

    private BloodBottles() {
    }

    /** Game ticks in which a refusal is not written to chat again (holding the use key repeats a refused click every few ticks). */
    public static final int REFUSAL_CHAT_TICKS = 40;

    /** Per player, the last refusal written to chat: memory only, one small entry per player online, dropped at logout. */
    private static final java.util.Map<java.util.UUID, LastRefusal> LAST_REFUSAL = new java.util.HashMap<>();

    private record LastRefusal(String key, long tick) {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(BloodBottles::onRightClick);
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> LAST_REFUSAL.remove(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> LAST_REFUSAL.clear());
        // bottles made before sealing: the player's own are sealed at login (the rest, when used)
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                sealOld(p);
            }
        });
    }

    /** Seals the old plain sources on the stacks a player carries, in the inventory and the ender chest. @return how many stacks changed */
    public static int sealOld(ServerPlayer p) {
        int changed = 0;
        for (var list : java.util.List.of(p.getInventory().items, p.getInventory().armor, p.getInventory().offhand, p.getEnderChestInventory().getItems())) {
            for (ItemStack s : list) {
                if (BloodStamp.migrate(s)) {
                    changed++;
                }
            }
        }
        return changed;
    }

    public static int vampireBloodMinutes() {
        return (int) Math.ceil(SpeciesConfig.vampireBloodTicks() / 1200.0);
    }

    /**
     * The source of a bottle as the drink sees it. A sealed Original-kind bottle (one that names the drinker's sire) only counts while its source is still
     * that Original: an NPC Original of that kind, or a player who is one now (online, the exact species; offline, an Original). A cured Original's old
     * bottle, or a forged one, is unstamped. A bottle still in the old plain form is sealed in place first (so it is never saved or sent in the clear
     * again) and then judged the same way: an old Original's bottle counts while that Original still is one.
     */
    public static BloodSource sourceOf(MinecraftServer server, ItemStack stack) {
        BloodStamp.migrate(stack); // an old bottle found anywhere (a chest, the ground) is sealed the moment it is used
        Optional<BloodSource> read = BloodStamp.read(stack);
        if (read.isEmpty()) {
            return UNSTAMPED;
        }
        BloodSource s = read.get();
        return s.kind().namesSire() && !stillThatOriginal(server, s) ? UNSTAMPED : s;
    }

    private static boolean stillThatOriginal(MinecraftServer server, BloodSource s) {
        Optional<NpcOriginal> npc = NpcOriginal.byUuid(s.id());
        if (npc.isPresent()) {
            return s.kind() == BloodKind.ofNpc(npc.get());
        }
        ServerPlayer online = SireCall.player(server, s.id());
        if (online != null) {
            return BloodKind.of(BloodlineAccess.get(online).species()) == s.kind();
        }
        return Lines.isOriginalId(server, s.id());
    }

    public static Drinker drinkerOf(ServerPlayer p) {
        var faction = VampirismAPI.factionPlayerHandler(p).getCurrentFaction();
        BloodlineState s = BloodlineAccess.get(p);
        if (faction != null && TurningHandler.WEREWOLF_ID.equals(faction.getID())) {
            return s.inTransition() ? Drinker.WEREWOLF_IN_TRANSITION : Drinker.WEREWOLF;
        }
        return faction == null || s.ghoul() || s.inTurning() ? (s.inTurning() ? Drinker.HUMAN_IN_TURNING : Drinker.HUMAN) : Drinker.OTHER;
    }

    /** What the drinker is, as the table sees it, built in this one place for every route (R364). */
    public static Body body(ServerPlayer p) {
        Drinker d = drinkerOf(p);
        BloodlineState s = BloodlineAccess.get(p);
        return new Body(d, TurningHandler.wouldMark(p), d == Drinker.HUMAN_IN_TURNING && TurningHandler.wouldComplete(p), s.unstable(), BloodThirst.canBeFed(p),
                p.hasEffect(SpeciesRegistries.HYBRID_VENOM));
    }

    /** One drink of {@code source}: {@code lineDead} when it names a sire whose line is dead. */
    public static Drink drink(MinecraftServer server, BloodSource source) {
        return drink(source, source.kind().namesSire() && LineIndex.get(server).isDead(source.id()));
    }

    private static Drink drink(BloodSource source, boolean lineDead) {
        return new Drink(source.kind(), TransitionBlood.accepts(SpeciesConfig.transitionBloodAnyOriginal(), source.kind().speciesName()), lineDead);
    }

    private record Held(@Nullable BloodSource source, Drink drink) {
    }

    private static Optional<Held> held(ServerPlayer p, ItemStack stack) {
        if (stack.is(SpeciesRegistries.VAMPIRE_BLOOD.get()) || stack.is(TurningHandler.VAMPIRISM_VAMPIRE_BLOOD)
                || stack.is(SpeciesRegistries.SIRES_BLOOD.get()) && SiresBloodItem.isDrinkable(stack)) {
            BloodSource source = sourceOf(p.server, stack);
            return Optional.of(new Held(source, drink(p.server, source)));
        }
        if (stack.is(TransitionHandler.BLOOD_DRINKS) && holdsBlood(stack)) {
            return Optional.of(new Held(null, Drink.HUMAN_BLOOD));
        }
        return Optional.empty();
    }

    /** An item with no fluid handler (a datapack's) counts as holding blood; Vampirism's bottle only when it is not empty. */
    private static boolean holdsBlood(ItemStack stack) {
        ItemStack one = stack.copyWithCount(1);
        return FluidUtil.getFluidHandler(one).isEmpty() || FluidUtil.getFluidContained(one).filter(fluid -> fluid.getAmount() > 0).isPresent();
    }

    /** What one drink of {@code drink} would do to {@code p}, without doing it. */
    public static Effect decide(ServerPlayer p, Drink drink) {
        return BloodBottleRules.decide(body(p), drink);
    }

    /** {@link #decide} and, when the table keeps the bottle, tells the drinker why (the same line for every kind, R364). */
    /**
     * Owner 2026-12-10: every bottle of blood can be drunk by anyone, always. A drink the table would keep the bottle for (a refusal, or one it leaves to
     * Vampirism that Vampirism would refuse: anyone below vampire level 1) is drunk and does nothing. Only a Vampirism vampire's PASS stays Vampirism's.
     */
    public static Effect forDrink(ServerPlayer p, Effect effect) {
        if (effect == Effect.REFUSED || effect == Effect.PASS && VampirismAPI.vampirePlayer(p).getLevel() <= 0) {
            return Effect.NO_EFFECT;
        }
        return effect;
    }

    /** The blood a vampire who may drink vampires (Predator's Thirst, an Augustine) gets from a bottle of vampire blood; the Augustine diet triples it. */
    public static final int VAMPIRE_BOTTLE_BLOOD = 4;

    /** A Vampirism vampire drinking a bottle of vampire blood: fed only with Predator's Thirst (S-VAM-6) or as an Augustine (R20f), as by a bite. */
    private static boolean feedsOnVampireBlood(ServerPlayer p, @Nullable BloodSource source) {
        if (source == null || VampirismAPI.vampirePlayer(p).getLevel() <= 0) {
            return false;
        }
        boolean augustine = net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineRules.liftsVampireBiteRefusal(BloodlineAccess.get(p).species());
        if (!augustine && !net.ofatech.supernaturalbloodlines.shared.supernatural.LadderQuery.owns(p, "S-VAM-6")) {
            return false;
        }
        // through Vampirism's own drink with a vampire as the source, so the Augustine diet (x3 blood, x2 saturation) is the one that already runs on a bite
        VampirismAPI.vampirePlayer(p).drinkBlood(VAMPIRE_BOTTLE_BLOOD, 1f, new de.teamlapen.vampirism.api.entity.player.vampire.IDrinkBloodContext() {
            @Override
            public Optional<net.minecraft.world.entity.LivingEntity> getEntity() {
                return Optional.of(p);
            }

            @Override
            public Optional<ItemStack> getStack() {
                return Optional.empty();
            }

            @Override
            public Optional<net.minecraft.world.level.block.state.BlockState> getBlockState() {
                return Optional.empty();
            }

            @Override
            public Optional<net.minecraft.core.BlockPos> getBlockPos() {
                return Optional.empty();
            }
        });
        return true;
    }

    public static Effect decideOrRefuse(ServerPlayer p, Drink drink) {
        Effect effect = decide(p, drink);
        if (effect == Effect.REFUSED) {
            tellRefusal(p);
        }
        return effect;
    }

    /**
     * Tells the drinker the bottle is kept: the same line for every kind (R364), only the turning has its own. The action bar every time, the chat copy only if
     * the same line was not written to this player in the last {@value #REFUSAL_CHAT_TICKS} ticks. The one place a refusal is sent, for a click and for a force-feed.
     */
    public static void tellRefusal(ServerPlayer p) {
        String key = refusalKey(p);
        long now = p.level().getGameTime();
        LastRefusal last = LAST_REFUSAL.get(p.getUUID());
        if (last == null || !last.key().equals(key) || now - last.tick() >= REFUSAL_CHAT_TICKS) {
            tell(p, key);
            LAST_REFUSAL.put(p.getUUID(), new LastRefusal(key, now));
        } else {
            p.displayClientMessage(Component.translatable(key), true);
        }
    }

    private static String refusalKey(ServerPlayer p) {
        return drinkerOf(p) == Drinker.HUMAN_IN_TURNING ? TURNING_HAS_YOU : REFUSED;
    }

    /**
     * Applies one drink of {@code source} to {@code target}; does not touch an item. The giver is alive, so the line is never dead.
     * @return the effect applied (REFUSED: nothing happened, keep the bottle)
     */
    public static Effect apply(ServerPlayer target, BloodSource source) {
        Drink drink = drink(source, false);
        Effect effect = decide(target, drink);
        run(target, source, drink, effect);
        return effect;
    }

    /**
     * One drink forced on a player who did not accept it: the effect is what {@link ForceFeedRules#withoutConsent} leaves of the one the rules chose, so it never
     * names a sire or starts a transition. The giver is alive, so the line is never dead. @return the effect applied
     */
    public static Effect applyWithoutConsent(ServerPlayer target, BloodSource source) {
        Drink drink = drink(source, false);
        Effect effect = ForceFeedRules.withoutConsent(decide(target, drink));
        run(target, source, drink, effect);
        return effect;
    }

    /** The action bar, and chat too: the action bar fades in 3 seconds. */
    private static void tell(ServerPlayer p, String key) {
        p.displayClientMessage(Component.translatable(key), true);
        p.sendSystemMessage(Component.translatable(key));
    }

    /**
     * The one executor of an effect (R364); {@code source} is null for human blood. A consumed drink of a kind that cures venom also takes the venom (R366).
     * Using the bottle up is the caller's.
     */
    public static void run(ServerPlayer p, @Nullable BloodSource source, Drink drink, Effect effect) {
        boolean cures = BloodBottleRules.cures(body(p), drink, effect);
        boolean warn = !BloodlineAccess.get(p).inTurning();
        switch (effect) {
            case MARK -> {
                TurningHandler.drankVampireBlood(p);
                if (warn) {
                    p.sendSystemMessage(Component.translatable(MARKED, vampireBloodMinutes()));
                }
            }
            case MARK_AND_NAME_SIRE -> {
                BloodDrink.drank(p, source.id(), source.kind().speciesName(), warn);
                TurningHandler.drankVampireBlood(p);
            }
            case TRANSITION_BLOOD -> BloodDrink.drankForTransition(p, source.id(), source.kind().speciesName());
            case UNSTABLE -> TransitionHandler.drankOtherBlood(p);
            case FEED_TURNING -> TurningHandler.drankHumanBlood(p);
            case THIRST -> BloodThirst.addThirst(p, BloodThirst.GAIN);
            case DEAD_LINE -> tell(p, DEAD_LINE);
            case NO_EFFECT -> {
                if (!cures && !feedsOnVampireBlood(p, source)) { // the cure line says what happened: "does nothing" next to it would be false
                    tell(p, NO_EFFECT);
                }
            }
            case CURE_VENOM, REFUSED, PASS -> {
            }
        }
        if (cures) {
            // whatever the main effect was, the venom leaving is told (once): a drinker who loses it silently learns the kind from it
            p.removeEffect(SpeciesRegistries.HYBRID_VENOM);
            tell(p, CURED);
        }
    }

    /**
     * Drinks a held stack: decides, tells a refused drinker why (the bottle is kept), uses one bottle up and runs the effect. {@link Effect#PASS}: nothing was
     * touched (not a drink, or one the table leaves to Vampirism). A refusal is told here too, so every route says the same.
     */
    public static Effect drinkStack(ServerPlayer p, ItemStack stack) {
        Optional<Held> held = held(p, stack);
        if (held.isEmpty()) {
            return Effect.PASS;
        }
        Effect effect = forDrink(p, decide(p, held.get().drink()));
        if (BloodBottleRules.usesUpBottle(effect)) {
            TransitionHandler.useUpBottle(p, stack);
            run(p, held.get().source(), held.get().drink(), effect);
        }
        return effect;
    }

    /**
     * The one click takeover of every bottle (R364). Vampirism's blood bottle refuses to start a drink below vampire level 1 and its vampire blood bottle is not
     * drinkable at all, so for a drink the table does not pass the click is taken over: one bottle is used up and the drink applied, unless the rules refuse
     * (then nothing is cancelled, the bottle is kept and the player is told). A bottle that starts a drink of its own (ours) goes through its item's use.
     */
    private static void onRightClick(PlayerInteractEvent.RightClickItem e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) {
            return;
        }
        ItemStack stack = e.getItemStack();
        if (!stack.is(TransitionHandler.BLOOD_DRINKS) && stack.getUseDuration(p) > 0) {
            return;
        }
        Effect effect = drinkStack(p, stack);
        if (BloodBottleRules.usesUpBottle(effect)) {
            e.setCancellationResult(InteractionResult.CONSUME);
            e.setCanceled(true);
        }
    }
}