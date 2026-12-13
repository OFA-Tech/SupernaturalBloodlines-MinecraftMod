package net.ofatech.supernaturalbloodlines.parts.bosses.gametest;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.werewolves.api.WReference;
import de.teamlapen.werewolves.api.entities.werewolf.WerewolfForm;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.boss.MemoryClawsRules;
import net.ofatech.supernaturalbloodlines.gametest.TestPlayers;
import net.ofatech.supernaturalbloodlines.parts.bosses.BossItems;
import net.ofatech.supernaturalbloodlines.parts.bosses.item.MemoryReading;
import net.ofatech.supernaturalbloodlines.parts.species.gametest.LineTestPlayer;
import net.ofatech.supernaturalbloodlines.parts.species.sireline.SireCall;
import net.ofatech.supernaturalbloodlines.shared.hud.ExtraActions;

/** The Memory Claws as an accessory (owner 2026-12-13): the Memory Reading skill, only for a werewolf-like in human form wearing them. Links Werewolves. */
@PrefixGameTestTemplate(false)
public final class MemoryReadingGameTests {
    private static final String NS = SupernaturalBloodlines.MODID;

    private MemoryReadingGameTests() {
    }

    private static void wolf(GameTestHelper helper, ServerPlayer p) {
        helper.assertTrue(VampirismAPI.factionPlayerHandler(p).setFactionAndLevel(WReference.WEREWOLF_FACTION, 5), "could not make a werewolf");
        form(p, WerewolfForm.HUMAN);
    }

    private static void form(ServerPlayer p, WerewolfForm form) {
        Object wolf = VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().orElseThrow();
        try {
            MethodHandles.publicLookup().findVirtual(wolf.getClass(), "switchForm", MethodType.methodType(void.class, WerewolfForm.class)).invoke(wolf, form);
        } catch (Throwable e) {
            throw new IllegalStateException("cannot switch the form", e);
        }
    }

    private static void wear(ServerPlayer p) {
        p.getInventory().items.set(5, new ItemStack(BossItems.MEMORY_CLAWS.get()));
    }

    private static boolean hasSkill(ServerPlayer p) {
        return ExtraActions.get(MemoryReading.ID).filter(a -> a.available(p)).isPresent();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void aWerewolfInHumanFormWearingTheClawsHasMemoryReading(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createVulnerable(helper);
        wolf(helper, p);
        helper.assertTrue(!hasSkill(p), "a werewolf without the claws has the skill");
        wear(p);
        helper.assertTrue(hasSkill(p), "a werewolf in human form wearing the claws has no Memory Reading");
        helper.assertTrue(!ExtraActions.get(MemoryReading.ID).orElseThrow().placedByDefault() && ExtraActions.get(MemoryReading.ID).orElseThrow().aimed(), "the skill is put in a slot by itself, or is not aimed");
        // anyone may wear them, but they do nothing for a player who is no werewolf-like
        ServerPlayer human = TestPlayers.createVulnerable(helper);
        wear(human);
        helper.assertTrue(!MemoryReading.werewolfLike(human) && !hasSkill(human), "the claws gave a plain human the skill");
        helper.succeed();
    }

    @GameTest(template = "empty", templateNamespace = NS)
    public static void outOfHumanFormOrWithoutTheClawsTheSkillIsGone(GameTestHelper helper) {
        ServerPlayer p = TestPlayers.createVulnerable(helper);
        wolf(helper, p);
        wear(p);
        helper.assertTrue(hasSkill(p), "setup: no skill in human form");
        form(p, WerewolfForm.BEAST);
        helper.assertTrue(!hasSkill(p), "the skill stayed in the beast form");
        helper.assertTrue(ExtraActions.get(MemoryReading.ID).orElseThrow().trigger(p, null) != null, "the skill worked out of human form");
        form(p, WerewolfForm.HUMAN);
        helper.assertTrue(hasSkill(p), "the skill did not come back in human form");
        p.getInventory().items.set(5, ItemStack.EMPTY);
        helper.assertTrue(!hasSkill(p), "taking the claws off did not take the skill away");
        helper.succeed();
    }

    @GameTest(template = "tall", templateNamespace = NS)
    public static void memoryReadingStillAsksForConsent(GameTestHelper helper) {
        LineTestPlayer user = LineTestPlayer.create(helper);
        LineTestPlayer target = LineTestPlayer.create(helper);
        wolf(helper, user);
        wear(user);
        Boolean pvp = helper.getLevel().getServer().isPvpAllowed();
        Map<UUID, ServerPlayer> known = new HashMap<>(Map.of(user.getUUID(), user, target.getUUID(), target));
        SireCall.overridePlayerLookup(known::get);
        helper.getLevel().getServer().setPvpAllowed(true);
        Vec3 at = helper.absoluteVec(new Vec3(3.5, 1.0, 2.5));
        target.setPos(at);
        target.setYRot(0F);
        target.setXRot(0F);
        user.setPos(at.add(0.0, 0.0, 2.0));
        try {
            LineTestPlayer.useRealHarm(true);
            var skill = ExtraActions.get(MemoryReading.ID).orElseThrow();
            helper.assertTrue(skill.available(user), "setup: the user has no Memory Reading");
            skill.trigger(user, target);
            helper.assertTrue(user.received(MemoryClawsRules.REFUSED) && !user.received(MemoryReading.LEARNED) && target.received() == 0, "a player who did not agree was read: " + user.heard());
            target.setShiftKeyDown(true);
            target.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LEAD));
            skill.trigger(user, target);
            helper.assertTrue(user.received(MemoryReading.LEARNED) && target.received(MemoryReading.USED_ON), "a player who agreed was not read: " + user.heard());
            helper.assertTrue(skill.cooldownLeft(user) > 0 && skill.cooldownLeft(user) <= MemoryClawsRules.COOLDOWN_TICKS, "no 30 second wait after a read: " + skill.cooldownLeft(user));
        } finally {
            LineTestPlayer.useRealHarm(false);
            SireCall.overridePlayerLookup(null);
            helper.getLevel().getServer().setPvpAllowed(pvp);
        }
        helper.succeed();
    }
}
