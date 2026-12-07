package net.ofatech.supernaturalbloodlines.parts.hud.gametest;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.player.actions.IAction;
import de.teamlapen.vampirism.api.entity.player.actions.IActionHandler;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.BloodlineAccess;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.bloodline.Species;
import net.ofatech.supernaturalbloodlines.parts.hud.action.ActionService;
import net.ofatech.supernaturalbloodlines.parts.hud.action.FactionActions;
import net.ofatech.supernaturalbloodlines.parts.hud.action.LoadoutService;
import net.ofatech.supernaturalbloodlines.parts.hud.action.VampireSideActions;
import net.ofatech.supernaturalbloodlines.parts.hud.net.WheelEntry;
import net.ofatech.supernaturalbloodlines.parts.hud.wheel.FactionProvider;

/**
 * R524: the Vampirism actions a hybrid type unlocked on its VampirePlayer (R520-R523) are usable from our slots and listed on the wheel, served by that handler,
 * which our upkeep ticks (Vampirism does not, below vampire level 1). The tests unlock the action on the VampirePlayer handler the way the skill does, and call the
 * upkeep by hand (the mock players do not tick). Needs Vampirism and Werewolves.
 */
@PrefixGameTestTemplate(false)
public final class VampireSideActionGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;
    private static final ResourceLocation REGEN = ResourceLocation.parse("vampirism:regen");
    private static final ResourceLocation HISSING = ResourceLocation.parse("vampirism:hissing");

    private VampireSideActionGameTests() {
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static IActionHandler vampire(ServerPlayer p) {
        return (IActionHandler) VampirismAPI.vampirePlayer(p).getActionHandler();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void unlock(ServerPlayer p, ResourceLocation id) {
        vampire(p).unlockActions(List.of((IAction) FactionActions.byId(id)));
    }

    private static ServerPlayer hybridWith(GameTestHelper helper, Species species, ResourceLocation... unlocked) {
        ServerPlayer p = BiteHybridGameTests.hybrid(helper, species, 0);
        for (ResourceLocation id : unlocked) {
            unlock(p, id);
        }
        return p;
    }

    private static void upkeep(ServerPlayer p, int ticks) {
        for (int i = 0; i < ticks; i++) {
            p.tickCount++;
            VampireSideActions.tick(p);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static int cooldownOf(ServerPlayer p, ResourceLocation id) {
        IAction action = FactionActions.byId(id);
        return action.getCooldown(VampirismAPI.vampirePlayer(p));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static int durationOf(ServerPlayer p, ResourceLocation id) {
        return ((de.teamlapen.vampirism.api.entity.player.actions.ILastingAction) FactionActions.byId(id)).getDuration(VampirismAPI.vampirePlayer(p));
    }

    private static void tickEffects(ServerPlayer p) {
        try {
            java.lang.reflect.Method m = net.minecraft.world.entity.LivingEntity.class.getDeclaredMethod("tickEffects");
            m.setAccessible(true);
            m.invoke(p);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridUsesVampireRegenerationFromASlotAndItHeals(GameTestHelper helper) {
        for (Species s : new Species[] {Species.HYBRID, Species.ORIGINAL_HYBRID, Species.TRIBRID}) {
            ServerPlayer p = hybridWith(helper, s, REGEN);
            helper.assertTrue(FactionActions.unlocked(p, REGEN), s + " does not have the vampire action unlocked");
            helper.assertTrue(LoadoutService.set(p, 2, REGEN) == null, s + " was refused the vampire action in a slot");
            String refusal = ActionService.trigger(p, 2, -1, false);
            helper.assertTrue(refusal == null, s + ": the trigger was refused: " + refusal);
            helper.assertTrue(vampire(p).isActionActive(REGEN), s + ": regeneration is not active on the VampirePlayer handler");
            helper.assertTrue(p.hasEffect(MobEffects.REGENERATION), s + ": the regeneration effect is not on the player");
            p.setHealth(10f);
            for (int i = 0; i < 120 && p.getHealth() <= 10f; i++) {
                p.tickCount++;
                VampireSideActions.tick(p);
                tickEffects(p);
            }
            helper.assertTrue(p.getHealth() > 10f, s + ": it did not heal (health " + p.getHealth() + ")");
            helper.assertTrue(p.getHealth() <= 20f, s + ": health " + p.getHealth());
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theUpkeepRunsTheDurationOutAndThenTheCooldown(GameTestHelper helper) {
        ServerPlayer p = hybridWith(helper, Species.HYBRID, REGEN);
        helper.assertTrue(ActionService.triggerById(p, REGEN, -1, false) == null, "the wheel path was refused");
        helper.assertTrue(vampire(p).isActionActive(REGEN), "not active");
        upkeep(p, durationOf(p, REGEN) - 5);
        helper.assertTrue(vampire(p).isActionActive(REGEN), "the action ended early: the upkeep ticked too fast");
        upkeep(p, 10);
        helper.assertTrue(!vampire(p).isActionActive(REGEN), "the duration never ran out: nothing ticks the VampirePlayer handler");
        helper.assertTrue(!p.hasEffect(MobEffects.REGENERATION) || vampire(p).isActionOnCooldown(FactionActions.byId(REGEN)) , "it did not end cleanly");
        helper.assertTrue(vampire(p).isActionOnCooldown(FactionActions.byId(REGEN)), "no cooldown after the action ended");
        String again = ActionService.triggerById(p, REGEN, -1, false);
        helper.assertTrue(again != null && again.endsWith("cooldown"), "a second use during the cooldown was not refused as cooldown: " + again);
        upkeep(p, cooldownOf(p, REGEN) + 5);
        helper.assertTrue(!vampire(p).isActionOnCooldown(FactionActions.byId(REGEN)), "the cooldown never ran out");
        helper.assertTrue(ActionService.triggerById(p, REGEN, -1, false) == null, "it could not be used again after the cooldown");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void anInstantVampireActionTakesItsCooldownAndTheWheelShowsIt(GameTestHelper helper) {
        ServerPlayer p = hybridWith(helper, Species.HYBRID, HISSING);
        helper.assertTrue(ActionService.triggerById(p, HISSING, -1, false) == null, "hissing was refused");
        helper.assertTrue(vampire(p).isActionOnCooldown(FactionActions.byId(HISSING)), "hissing has no cooldown");
        WheelEntry entry = new FactionProvider().list(p).stream().filter(e -> e.ref().id().equals(HISSING)).findFirst().orElse(null);
        helper.assertTrue(entry != null, "the wheel does not list hissing for a hybrid");
        helper.assertTrue(entry.state().cooldownEnd() > 0 && entry.state().cooldownTotal() > 0, "the wheel shows no cooldown for hissing");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void theWheelListsAHybridsUnlockedVampireActionsOnly(GameTestHelper helper) {
        ServerPlayer p = hybridWith(helper, Species.HYBRID, REGEN);
        List<ResourceLocation> ids = new FactionProvider().list(p).stream().map(e -> e.ref().id()).toList();
        helper.assertTrue(ids.contains(REGEN), "regeneration is not on the wheel: " + ids);
        helper.assertTrue(!ids.contains(HISSING), "an action the hybrid did not unlock is listed: " + ids);
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aHybridWhoDidNotUnlockItCannotUseIt(GameTestHelper helper) {
        ServerPlayer p = hybridWith(helper, Species.HYBRID);
        helper.assertTrue(!FactionActions.unlocked(p, REGEN), "unlocked without the skill");
        helper.assertTrue(LoadoutService.set(p, 2, REGEN) != null, "a slot took an action the hybrid never unlocked");
        String refusal = ActionService.triggerById(p, REGEN, -1, false);
        helper.assertTrue(refusal != null && refusal.endsWith("not_unlocked"), "refusal: " + refusal);
        helper.assertTrue(!vampire(p).isActionActive(REGEN), "it ran anyway");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aPlainWerewolfCannotUseAVampireActionEvenIfItsHandlerHoldsOne(GameTestHelper helper) {
        ServerPlayer p = BiteWerewolfGameTests.wolf(helper);
        unlock(p, REGEN);
        helper.assertTrue(!FactionActions.unlocked(p, REGEN), "a plain werewolf has the vampire action");
        helper.assertTrue(LoadoutService.set(p, 2, REGEN) != null, "a slot took a vampire action for a plain werewolf");
        String refusal = ActionService.triggerById(p, REGEN, -1, false);
        helper.assertTrue(refusal != null && refusal.endsWith("not_unlocked"), "refusal: " + refusal);
        helper.assertTrue(!vampire(p).isActionActive(REGEN), "it ran for a plain werewolf");
        helper.assertTrue(new FactionProvider().list(p).stream().noneMatch(e -> e.ref().id().equals(REGEN)), "the wheel lists it for a plain werewolf");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void sunBloodAndFormActionsAreLeftOut(GameTestHelper helper) {
        ServerPlayer p = hybridWith(helper, Species.HYBRID);
        for (String path : List.of("sunscreen", "half_invulnerable", "bat", "summon_bat", "disguise_vampire", "jump_boost", "infect")) {
            ResourceLocation id = ResourceLocation.parse("vampirism:" + path);
            unlock(p, id);
            helper.assertTrue(!FactionActions.unlocked(p, id), path + " is usable for a hybrid");
            helper.assertTrue(FactionActions.toggleFor(p, id, -1) != null, path + " was toggled");
            helper.assertTrue(!FactionActions.unlockedIds(p).contains(id), path + " is offered");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aLastingVampireActionEndsOnDeathAndOnLogout(GameTestHelper helper) {
        ServerPlayer p = hybridWith(helper, Species.HYBRID, REGEN);
        helper.assertTrue(ActionService.triggerById(p, REGEN, -1, false) == null && vampire(p).isActionActive(REGEN), "could not start it");
        NeoForge.EVENT_BUS.post(new LivingDeathEvent(p, p.damageSources().generic()));
        helper.assertTrue(!vampire(p).isActionActive(REGEN), "the action survived the death");
        tickEffects(p); // Vampirism's removeEffect() only marks its source-tracked effect, the next effect tick drops it
        helper.assertTrue(!p.hasEffect(MobEffects.REGENERATION), "the effect survived the death");
        vampire(p).resetTimers();
        net.ofatech.supernaturalbloodlines.parts.species.original.Downed.clearForTest(p); // a hybrid's lethal blow downs it (R741): it got up
        helper.assertTrue(ActionService.triggerById(p, REGEN, -1, false) == null && vampire(p).isActionActive(REGEN), "could not start it again");
        NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedOutEvent(p));
        helper.assertTrue(!vampire(p).isActionActive(REGEN), "the action survived the logout");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aLastingVampireActionEndsWhenThePlayerStopsBeingAHybrid(GameTestHelper helper) {
        ServerPlayer p = hybridWith(helper, Species.HYBRID, REGEN);
        helper.assertTrue(ActionService.triggerById(p, REGEN, -1, false) == null && vampire(p).isActionActive(REGEN), "could not start it");
        BloodlineAccess.set(p, BloodlineState.NONE);
        p.tickCount = 39;
        upkeep(p, 1);
        helper.assertTrue(!vampire(p).isActionActive(REGEN), "the action went on for a player who is no hybrid");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aRealVampiresActionsAreStillVampirismsOwn(GameTestHelper helper) {
        ServerPlayer p = ActionGameTests.vampire(helper);
        ResourceLocation id = ActionGameTests.usableLasting(p, de.teamlapen.vampirism.api.VReference.VAMPIRE_FACTION);
        helper.assertTrue(!VampireSideActions.eligible(p), "a vampire is eligible for the hybrid vampire actions");
        helper.assertTrue(FactionActions.unlockedIds(p).contains(id) && FactionActions.toggleFor(p, id, -1) == null, "a vampire lost its own action path");
        helper.assertTrue(FactionActions.unlockedIds(p).stream().filter(id::equals).count() == 1, "a vampire's action is listed twice");
        helper.succeed();
    }
}
